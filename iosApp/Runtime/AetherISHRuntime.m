#import "AetherISHRuntime.h"

@import FileProvider;
@import QuartzCore;

#include <arpa/inet.h>
#include <fcntl.h>
#include <netdb.h>
#include <resolv.h>
#include <signal.h>
#include <sqlite3.h>
#include <string.h>
#include <sys/stat.h>
#include <sys/wait.h>
#include <TargetConditionals.h>
#include <unistd.h>

#define ISH_INTERNAL 1
#include "kernel/init.h"
#include "kernel/calls.h"
#include "kernel/task.h"
#include "kernel/fs.h"
#include "kernel/errno.h"
#include "kernel/signal.h"
#include "fs/devices.h"
#include "fs/fake.h"
#include "fs/fd.h"
#include "fs/path.h"
#include "fs/tty.h"
#include "fs/real.h"
#include "tools/fakefs.h"

static NSString *const AetherISHErrorDomain = @"com.baimoqilin.aether.ish";
static NSString *const AetherFileProviderDomainIdentifier = @"com.baimoqilin.aether";
static NSString *const AetherFileProviderEventDatabaseName = @"file-provider-events.sqlite";

static void AetherSignalFileProviderWorkingSet(void) {
    static BOOL signalPending = NO;
    dispatch_async(dispatch_get_main_queue(), ^{
        if (signalPending) return;
        signalPending = YES;
        dispatch_after(dispatch_time(DISPATCH_TIME_NOW, 500 * NSEC_PER_MSEC), dispatch_get_main_queue(), ^{
            signalPending = NO;
            NSFileProviderDomain *domain = [[NSFileProviderDomain alloc]
                initWithIdentifier:AetherFileProviderDomainIdentifier
                displayName:@"Aether"];
            NSFileProviderManager *manager = [NSFileProviderManager managerForDomain:domain];
            [manager signalEnumeratorForContainerItemIdentifier:NSFileProviderWorkingSetContainerItemIdentifier
                                               completionHandler:^(NSError *error) {
                if (error) NSLog(@"Aether File Provider change signal failed: %@", error);
            }];
        });
    });
}

static void AetherRecordFileProviderEvents(
    NSURL *rootURL,
    const struct fakefs_change_event *batch,
    int count,
    uint64_t *lastDroppedCount
) {
    NSURL *databaseURL = [rootURL URLByAppendingPathComponent:AetherFileProviderEventDatabaseName];
    sqlite3 *database = NULL;
    if (sqlite3_open_v2(databaseURL.fileSystemRepresentation, &database,
                        SQLITE_OPEN_READWRITE | SQLITE_OPEN_CREATE | SQLITE_OPEN_FULLMUTEX, NULL) != SQLITE_OK) {
        if (database) sqlite3_close(database);
        return;
    }
    sqlite3_busy_timeout(database, 5000);
    sqlite3_exec(database, "pragma journal_mode=wal", NULL, NULL, NULL);
    sqlite3_exec(database,
                 "create table if not exists events ("
                 "sequence integer primary key autoincrement, path text not null, operation integer not null)",
                 NULL, NULL, NULL);
    sqlite3_exec(database, "begin immediate", NULL, NULL, NULL);
    sqlite3_stmt *insert = NULL;
    if (sqlite3_prepare_v2(database, "insert into events(path, operation) values(?, ?)", -1, &insert, NULL) == SQLITE_OK) {
        for (int index = 0; index < count; index++) {
            sqlite3_bind_text(insert, 1, batch[index].linux_path, -1, SQLITE_TRANSIENT);
            sqlite3_bind_int(insert, 2, batch[index].op);
            sqlite3_step(insert);
            sqlite3_reset(insert);
            sqlite3_clear_bindings(insert);
        }
        uint64_t droppedCount = fakefs_change_dropped_count();
        if (droppedCount != *lastDroppedCount) {
            sqlite3_bind_text(insert, 1, "", 0, SQLITE_STATIC);
            sqlite3_bind_int(insert, 2, 99);
            sqlite3_step(insert);
            *lastDroppedCount = droppedCount;
        }
    }
    if (insert) sqlite3_finalize(insert);
    sqlite3_exec(database, "commit", NULL, NULL, NULL);
    sqlite3_close(database);
    AetherSignalFileProviderWorkingSet();
}

@interface AetherISHProcess : NSObject
@property(nonatomic) int processId;
@property(nonatomic) int stdinWrite;
@property(nonatomic) int stdoutRead;
@property(nonatomic) int stderrRead;
@property(nonatomic) BOOL pseudoTerminal;
@property(nonatomic) struct tty *terminal;
@property(nonatomic, copy) AetherISHOutputBlock stdoutBlock;
@property(nonatomic, copy) AetherISHOutputBlock stderrBlock;
@property(nonatomic, copy) AetherISHExitBlock exitBlock;
@property(atomic) BOOL completed;
@property(atomic) BOOL exitDelivered;
@property(nonatomic) dispatch_group_t readerGroup;
@end

static int AetherISHTTYInitialize(struct tty *tty) {
    return 0;
}

static int AetherISHTTYWrite(struct tty *tty, const void *buffer, size_t length, bool blocking) {
    AetherISHProcess *process = (__bridge AetherISHProcess *)tty->data;
    if (!process || process.completed || length == 0) return (int)length;
    NSData *data = [NSData dataWithBytes:buffer length:length];
    AetherISHOutputBlock output = process.stdoutBlock;
    dispatch_async(dispatch_get_main_queue(), ^{ output(data); });
    return (int)length;
}

static void AetherISHTTYCleanup(struct tty *tty) {
    if (!tty->data) return;
    AetherISHProcess *process = CFBridgingRelease(tty->data);
    tty->data = NULL;
    process.terminal = NULL;
}

static void AetherISHReleaseTerminal(struct tty *tty) {
    if (!tty) return;
    AetherISHTTYCleanup(tty);
    lock(&ttys_lock);
    tty_release(tty);
    unlock(&ttys_lock);
}

static struct tty_driver_ops AetherISHTTYOperations = {
    .init = AetherISHTTYInitialize,
    .write = AetherISHTTYWrite,
    .cleanup = AetherISHTTYCleanup,
};

static struct tty_driver AetherISHPTYDriver = {.ops = &AetherISHTTYOperations};

@implementation AetherISHProcess
- (instancetype)init {
    self = [super init];
    if (self) {
        _stdinWrite = -1;
        _stdoutRead = -1;
        _stderrRead = -1;
    }
    return self;
}
- (void)dealloc {
    if (_stdinWrite >= 0) close(_stdinWrite);
    if (_stdoutRead >= 0) close(_stdoutRead);
    if (_stderrRead >= 0) close(_stderrRead);
}
@end

@interface AetherISHRuntime ()
@property(nonatomic) dispatch_queue_t queue;
@property(nonatomic) dispatch_queue_t outputQueue;
@property(nonatomic) NSMutableDictionary<NSNumber *, AetherISHProcess *> *processes;
@property(nonatomic, readwrite, getter=isInitialized) BOOL initialized;
@property(nonatomic) struct task *initTask;
- (void)processExited:(int)processId code:(int)code signal:(int)signal;
- (BOOL)performGuestOperation:(dispatch_block_t)operation;
- (void)closePipe:(int[2])pipeDescriptors;
- (int)changeGuestDirectory:(const char *)path;
- (void)assignHostFd:(int)hostFd toGuestFd:(int)guestFd task:(struct task *)task;
- (void)installHostFd:(int)hostFd expectedGuestFd:(int)guestFd task:(struct task *)task;
- (int)removeSingleGuestPath:(const char *)path;
- (int)removeGuestPathRecursively:(const char *)path;
@end

static __weak AetherISHRuntime *activeRuntime;
static void *AetherISHQueueKey = &AetherISHQueueKey;

static NSError *AetherISHError(NSInteger code, NSString *message) {
    return [NSError errorWithDomain:AetherISHErrorDomain
                               code:code
                           userInfo:@{NSLocalizedDescriptionKey: message}];
}

static NSError *AetherISHNotInitializedError(void) {
    return AetherISHError(_ENODEV, @"Alpine runtime is not initialized.");
}

static void AetherISHProcessExited(struct task *task, int code) {
    struct task *leader = task->group != NULL ? task->group->leader : task;
    if (leader->parent != NULL && leader->parent->parent != NULL) return;
    int processId = leader->pid;
    int exitCode = WIFEXITED(code) ? WEXITSTATUS(code) : 1;
    int exitSignal = WIFSIGNALED(code) ? WTERMSIG(code) : 0;
    dispatch_async(dispatch_get_main_queue(), ^{
        [activeRuntime processExited:processId code:exitCode signal:exitSignal];
    });
}

static void AetherISHDie(const char *message) {
    NSLog(@"Aether iSH fatal error: %s", message ?: "unknown");
}

@implementation AetherISHRuntime

+ (instancetype)sharedRuntime {
    static AetherISHRuntime *runtime;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        runtime = [[self alloc] initPrivate];
    });
    return runtime;
}

- (instancetype)initPrivate {
    self = [super init];
    if (self) {
        _queue = dispatch_queue_create("com.baimoqilin.aether.ish", DISPATCH_QUEUE_SERIAL);
        dispatch_queue_set_specific(_queue, AetherISHQueueKey, AetherISHQueueKey, NULL);
        _outputQueue = dispatch_queue_create("com.baimoqilin.aether.ish.output", DISPATCH_QUEUE_CONCURRENT);
        _processes = [NSMutableDictionary dictionary];
        activeRuntime = self;
    }
    return self;
}

- (instancetype)init {
    return [AetherISHRuntime sharedRuntime];
}

- (void)initializeWithProgress:(AetherISHProgressBlock)progress
                    completion:(AetherISHCompletionBlock)completion {
    dispatch_async(self.queue, ^{
        if (self.initialized) {
            dispatch_async(dispatch_get_main_queue(), ^{ completion(nil); });
            return;
        }
        progress(@"rootfs", @"Preparing Alpine root filesystem", 0.05);
        NSError *error = nil;
        NSURL *rootURL = [self prepareRootFileSystemWithProgress:progress error:&error];
        if (!rootURL) {
            dispatch_async(dispatch_get_main_queue(), ^{ completion(error); });
            return;
        }
        progress(@"kernel", @"Starting Alpine", 0.72);
        int bootError = [self bootRootAtURL:rootURL];
        if (bootError < 0) {
            error = AetherISHError(bootError, [NSString stringWithFormat:@"Alpine boot failed (%d).", bootError]);
            dispatch_async(dispatch_get_main_queue(), ^{ completion(error); });
            return;
        }
        self.initialized = YES;
        progress(@"kernel", @"Alpine started", 0.78);
        dispatch_async(dispatch_get_main_queue(), ^{ completion(nil); });
    });
}

- (NSURL *)prepareRootFileSystemWithProgress:(AetherISHProgressBlock)progress
                                       error:(NSError **)error {
    NSURL *container = [NSFileManager.defaultManager containerURLForSecurityApplicationGroupIdentifier:@"group.com.baimoqilin.aether"];
    NSURL *legacySupport = [NSFileManager.defaultManager URLForDirectory:NSApplicationSupportDirectory inDomain:NSUserDomainMask appropriateForURL:nil create:YES error:nil];
    NSURL *rootURL = container ? [container URLByAppendingPathComponent:@"AetherAlpine" isDirectory:YES] : (legacySupport ? [legacySupport URLByAppendingPathComponent:@"AetherAlpine" isDirectory:YES] : nil);
    if (!rootURL) { if (error) *error = AetherISHError(2, @"Storage unavailable."); return nil; }
    if (container && legacySupport) {
        NSURL *legacyRoot = [legacySupport URLByAppendingPathComponent:@"AetherAlpine" isDirectory:YES];
        if (![NSFileManager.defaultManager fileExistsAtPath:rootURL.path] && [NSFileManager.defaultManager fileExistsAtPath:legacyRoot.path]) {
            [NSFileManager.defaultManager moveItemAtURL:legacyRoot toURL:rootURL error:nil];
        }
    }
    NSURL *dataURL = [rootURL URLByAppendingPathComponent:@"data" isDirectory:YES];
    NSURL *databaseURL = [rootURL URLByAppendingPathComponent:@"meta.db"];
    if ([NSFileManager.defaultManager fileExistsAtPath:dataURL.path] &&
        [NSFileManager.defaultManager fileExistsAtPath:databaseURL.path]) {
        return rootURL;
    }

    NSURL *archiveURL = [NSBundle.mainBundle URLForResource:@"root" withExtension:@"tar.gz"];
    if (!archiveURL) {
        if (error) *error = AetherISHError(1, @"Bundled Alpine rootfs is missing.");
        return nil;
    }
    [NSFileManager.defaultManager removeItemAtURL:rootURL error:nil];
    NSURL *temporaryURL = [NSFileManager.defaultManager.temporaryDirectory
        URLByAppendingPathComponent:NSProcessInfo.processInfo.globallyUniqueString isDirectory:YES];
    struct fakefsify_error importError = {0};
    progress(@"rootfs", @"Extracting Alpine", 0.18);
    bool imported = fakefs_import(archiveURL.fileSystemRepresentation,
                                  temporaryURL.fileSystemRepresentation,
                                  &importError,
                                  (struct progress){0});
    if (!imported) {
        NSString *message = importError.message
            ? [NSString stringWithUTF8String:importError.message]
            : @"Unable to import Alpine rootfs.";
        if (error) *error = AetherISHError(importError.code, message);
        free(importError.message);
        [NSFileManager.defaultManager removeItemAtURL:temporaryURL error:nil];
        return nil;
    }
    if (![NSFileManager.defaultManager moveItemAtURL:temporaryURL toURL:rootURL error:error]) return nil;
    return rootURL;
}

- (int)bootRootAtURL:(NSURL *)rootURL {
    NSURL *dataURL = [rootURL URLByAppendingPathComponent:@"data" isDirectory:YES];
    fakefs_set_rootfs_data_path(dataURL.fileSystemRepresentation);
    int error = mount_root(&fakefs, dataURL.fileSystemRepresentation);
    if (error < 0) return error;
    error = become_first_process();
    if (error < 0) return error;
    self.initTask = current;

    generic_mkdirat(AT_PWD, "/dev", 0755);
    generic_mkdirat(AT_PWD, "/dev/pts", 0755);
    generic_mknodat(AT_PWD, "/dev/null", S_IFCHR | 0666, dev_make(MEM_MAJOR, DEV_NULL_MINOR));
    generic_mknodat(AT_PWD, "/dev/zero", S_IFCHR | 0666, dev_make(MEM_MAJOR, DEV_ZERO_MINOR));
    generic_mknodat(AT_PWD, "/dev/random", S_IFCHR | 0666, dev_make(MEM_MAJOR, DEV_RANDOM_MINOR));
    generic_mknodat(AT_PWD, "/dev/urandom", S_IFCHR | 0666, dev_make(MEM_MAJOR, DEV_URANDOM_MINOR));
    do_mount(&procfs, "proc", "/proc", "", 0);
    do_mount(&devptsfs, "devpts", "/dev/pts", "", 0);

    exit_hook = AetherISHProcessExited;
    die_handler = AetherISHDie;
#if !TARGET_OS_SIMULATOR
    // Darwin sun_path is only 104 bytes, including the sandbox path and suffix.
    NSString *socketDirectory = NSTemporaryDirectory();
    // /var is the system alias of /private/var on iOS. Keep the sandbox location.
    if ([socketDirectory hasPrefix:@"/private/var/"]) {
        socketDirectory = [socketDirectory substringFromIndex:@"/private".length];
    }
    NSString *socketPrefix = [socketDirectory stringByAppendingPathComponent:@"s"];
    sock_tmp_prefix = strdup(socketPrefix.UTF8String);
#endif
    [self configureDNS];

    __block uint64_t lastDroppedCount = fakefs_change_dropped_count();
    fakefs_install_change_consumer(^(const struct fakefs_change_event *batch, int count) {
        AetherRecordFileProviderEvents(rootURL, batch, count, &lastDroppedCount);
    });

    const char *argv = "/bin/sh\0-c\0while :; do sleep 86400; done\0";
    const char *envp = "TERM=xterm-256color\0HOME=/root\0PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin\0PYTHONMALLOC=malloc\0";
    error = do_execve("/bin/sh", 3, argv, envp);
    if (error < 0) return error;
    task_start(current);
    return 0;
}

- (void)configureDNS {
    struct __res_state resolver;
    if (res_ninit(&resolver) != EXIT_SUCCESS) return;
    NSMutableString *contents = [NSMutableString string];
    union res_sockaddr_union servers[NI_MAXSERV];
    int count = res_getservers(&resolver, servers, NI_MAXSERV);
    for (int index = 0; index < count; index++) {
        union res_sockaddr_union server = servers[index];
        if (server.sin.sin_len == 0) continue;
        char address[NI_MAXHOST];
        getnameinfo((struct sockaddr *)&server.sin, server.sin.sin_len,
                    address, sizeof(address), NULL, 0, NI_NUMERICHOST);
        [contents appendFormat:@"nameserver %s\n", address];
    }
    if (contents.length == 0) [contents appendString:@"nameserver 1.1.1.1\n"];
    struct fd *fd = generic_open("/etc/resolv.conf", O_WRONLY_ | O_CREAT_ | O_TRUNC_, 0644);
    if (!IS_ERR(fd)) {
        NSData *data = [contents dataUsingEncoding:NSUTF8StringEncoding];
        fd->ops->write(fd, data.bytes, data.length);
        fd_close(fd);
    }
    res_nclose(&resolver);
}

- (int)startExecutable:(NSString *)executable
             arguments:(NSArray<NSString *> *)arguments
           environment:(NSDictionary<NSString *,NSString *> *)environment
      workingDirectory:(NSString *)workingDirectory
        pseudoTerminal:(BOOL)pseudoTerminal
    remoteDebuggingPipe:(BOOL)remoteDebuggingPipe
        standardOutput:(AetherISHOutputBlock)stdoutBlock
         standardError:(AetherISHOutputBlock)stderrBlock
                   exit:(AetherISHExitBlock)exitBlock {
    if (!self.initialized) return -1;
    __block int processId = -1;
    [self performGuestOperation:^{
        int stdinPipe[2] = {-1, -1};
        int stdoutPipe[2] = {-1, -1};
        int stderrPipe[2] = {-1, -1};
        if (!pseudoTerminal && (pipe(stdinPipe) || pipe(stdoutPipe) || pipe(stderrPipe))) {
            [self closePipe:stdinPipe];
            [self closePipe:stdoutPipe];
            [self closePipe:stderrPipe];
            return;
        }

        struct task *savedCurrent = current;
        int error = become_new_init_child();
        if (error < 0) {
            current = savedCurrent;
            [self closePipe:stdinPipe];
            [self closePipe:stdoutPipe];
            [self closePipe:stderrPipe];
            return;
        }
        struct task *task = current;
        AetherISHProcess *process = [AetherISHProcess new];
        process.pseudoTerminal = pseudoTerminal;
        process.stdoutBlock = stdoutBlock;
        process.stderrBlock = stderrBlock;
        process.exitBlock = exitBlock;
        process.readerGroup = dispatch_group_create();
        if (pseudoTerminal) {
            struct tty *terminal = pty_open_fake(&AetherISHPTYDriver);
            if (IS_ERR(terminal)) {
                current = savedCurrent;
                return;
            }
            process.terminal = terminal;
            terminal->data = (void *)CFBridgingRetain(process);
            tty_set_winsize(terminal, (struct winsize_){.row = 24, .col = 80});
            NSString *terminalPath = [NSString stringWithFormat:@"/dev/pts/%d", terminal->num];
            error = create_stdio(terminalPath.fileSystemRepresentation, TTY_PSEUDO_SLAVE_MAJOR, terminal->num);
            if (error < 0) {
                AetherISHReleaseTerminal(terminal);
                current = savedCurrent;
                return;
            }
        } else if (remoteDebuggingPipe) {
            [self assignHostFd:open("/dev/null", O_RDONLY) toGuestFd:0 task:task];
            [self assignHostFd:open("/dev/null", O_WRONLY) toGuestFd:1 task:task];
            [self assignHostFd:dup(stderrPipe[1]) toGuestFd:2 task:task];
            [self installHostFd:dup(stdinPipe[0]) expectedGuestFd:3 task:task];
            [self installHostFd:dup(stdoutPipe[1]) expectedGuestFd:4 task:task];
            close(stdinPipe[0]);
            stdinPipe[0] = -1;
            close(stdoutPipe[1]);
            stdoutPipe[1] = -1;
            close(stderrPipe[1]);
            stderrPipe[1] = -1;
        } else {
            [self assignHostFd:dup(stdinPipe[0]) toGuestFd:0 task:task];
            [self assignHostFd:dup(stdoutPipe[1]) toGuestFd:1 task:task];
            [self assignHostFd:dup(stderrPipe[1]) toGuestFd:2 task:task];
            close(stdinPipe[0]);
            stdinPipe[0] = -1;
            close(stdoutPipe[1]);
            stdoutPipe[1] = -1;
            close(stderrPipe[1]);
            stderrPipe[1] = -1;
        }

        NSMutableArray<NSString *> *allArguments = [NSMutableArray arrayWithObject:executable];
        [allArguments addObjectsFromArray:arguments ?: @[]];
        char argumentBuffer[16384] = {0};
        size_t argumentPosition = 0;
        for (NSString *argument in allArguments) {
            NSData *data = [argument dataUsingEncoding:NSUTF8StringEncoding];
            if (argumentPosition + data.length + 2 >= sizeof(argumentBuffer)) {
                AetherISHReleaseTerminal(process.terminal);
                current = savedCurrent;
                [self closePipe:stdinPipe];
                [self closePipe:stdoutPipe];
                [self closePipe:stderrPipe];
                return;
            }
            memcpy(argumentBuffer + argumentPosition, data.bytes, data.length);
            argumentPosition += data.length + 1;
        }

        NSMutableData *environmentData = [NSMutableData data];
        NSDictionary *defaults = @{
            @"TERM": @"xterm-256color",
            @"HOME": @"/root",
            @"PATH": @"/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
            @"PYTHONMALLOC": @"malloc",
        };
        NSMutableDictionary *mergedEnvironment = [defaults mutableCopy];
        [mergedEnvironment addEntriesFromDictionary:environment ?: @{}];
        [mergedEnvironment enumerateKeysAndObjectsUsingBlock:^(NSString *key, NSString *value, BOOL *stop) {
            NSData *entry = [[NSString stringWithFormat:@"%@=%@", key, value] dataUsingEncoding:NSUTF8StringEncoding];
            [environmentData appendData:entry];
            uint8_t zero = 0;
            [environmentData appendBytes:&zero length:1];
        }];
        uint8_t zero = 0;
        [environmentData appendBytes:&zero length:1];

        if (workingDirectory.length > 0) {
            error = [self changeGuestDirectory:workingDirectory.UTF8String];
            if (error < 0) {
                AetherISHReleaseTerminal(process.terminal);
                current = savedCurrent;
                [self closePipe:stdinPipe];
                [self closePipe:stdoutPipe];
                [self closePipe:stderrPipe];
                return;
            }
        }
        error = do_execve(executable.UTF8String, allArguments.count, argumentBuffer, environmentData.bytes);
        if (error < 0) {
            AetherISHReleaseTerminal(process.terminal);
            current = savedCurrent;
            [self closePipe:stdinPipe];
            [self closePipe:stdoutPipe];
            [self closePipe:stderrPipe];
            return;
        }

        process.processId = task->pid;
        process.stdinWrite = pseudoTerminal ? -1 : stdinPipe[1];
        process.stdoutRead = pseudoTerminal ? -1 : stdoutPipe[0];
        process.stderrRead = pseudoTerminal ? -1 : stderrPipe[0];
        if (process.stdoutRead >= 0) fcntl(process.stdoutRead, F_SETFL, O_NONBLOCK);
        if (process.stderrRead >= 0) fcntl(process.stderrRead, F_SETFL, O_NONBLOCK);
        @synchronized(self.processes) {
            self.processes[@(process.processId)] = process;
        }
        processId = process.processId;
        task_start(task);
        current = savedCurrent;
        if (process.stdoutRead >= 0) {
            [self readDescriptor:process.stdoutRead process:process block:stdoutBlock];
        }
        if (process.stderrRead >= 0) {
            [self readDescriptor:process.stderrRead process:process block:stderrBlock];
        }
    }];
    return processId;
}

- (BOOL)performGuestOperation:(dispatch_block_t)operation {
    __block BOOL performed = NO;
    dispatch_block_t guarded = ^{
        if (!self.initialized || self.initTask == NULL) return;
        struct task *savedCurrent = current;
        current = self.initTask;
        performed = YES;
        operation();
        current = savedCurrent;
    };
    if (dispatch_get_specific(AetherISHQueueKey)) {
        guarded();
    } else {
        dispatch_sync(self.queue, guarded);
    }
    return performed;
}

- (void)closePipe:(int[2])pipeDescriptors {
    if (pipeDescriptors[0] >= 0) close(pipeDescriptors[0]);
    if (pipeDescriptors[1] >= 0) close(pipeDescriptors[1]);
    pipeDescriptors[0] = pipeDescriptors[1] = -1;
}

- (int)changeGuestDirectory:(const char *)path {
    struct statbuf stat = {0};
    int result = generic_statat(AT_PWD, path, &stat, true);
    if (result < 0) return result;
    if (!S_ISDIR(stat.mode)) return _ENOTDIR;
    struct fd *directory = generic_open(path, O_RDONLY_, 0);
    if (IS_ERR(directory)) return PTR_ERR(directory);
    fs_chdir(current->fs, directory);
    return 0;
}

- (void)assignHostFd:(int)hostFd toGuestFd:(int)guestFd task:(struct task *)task {
    struct fd *fd = adhoc_fd_create(&realfs_fdops);
    fd->real_fd = hostFd;
    task->files->files[guestFd] = fd;
}

- (void)installHostFd:(int)hostFd expectedGuestFd:(int)guestFd task:(struct task *)task {
    struct fd *fd = adhoc_fd_create(&realfs_fdops);
    fd->real_fd = hostFd;
    int installed = f_install(fd, 0);
    NSAssert(installed == guestFd, @"Expected guest fd %d, got %d", guestFd, installed);
}

- (void)readDescriptor:(int)descriptor process:(AetherISHProcess *)process block:(AetherISHOutputBlock)block {
    dispatch_group_enter(process.readerGroup);
    dispatch_async(self.outputQueue, ^{
        uint8_t buffer[8192];
        NSMutableData *pendingOutput = [NSMutableData data];
        __block CFTimeInterval lastDelivery = CACurrentMediaTime();
        const CFTimeInterval deliveryInterval = 1.0 / 60.0;
        const NSUInteger maximumPendingBytes = 64 * 1024;
        void (^flushPendingOutput)(void) = ^{
            if (pendingOutput.length == 0) return;
            NSData *data = [pendingOutput copy];
            [pendingOutput setLength:0];
            lastDelivery = CACurrentMediaTime();
            dispatch_async(dispatch_get_main_queue(), ^{ block(data); });
        };
        int idleReadsAfterExit = 0;
        while (true) {
            ssize_t count = read(descriptor, buffer, sizeof(buffer));
            if (count > 0) {
                idleReadsAfterExit = 0;
                [pendingOutput appendBytes:buffer length:(NSUInteger)count];
                CFTimeInterval now = CACurrentMediaTime();
                if (pendingOutput.length >= maximumPendingBytes || now - lastDelivery >= deliveryInterval) {
                    flushPendingOutput();
                }
            } else if (count == 0) {
                break;
            } else if (errno == EAGAIN || errno == EWOULDBLOCK) {
                if (CACurrentMediaTime() - lastDelivery >= deliveryInterval) flushPendingOutput();
                if (process.completed && ++idleReadsAfterExit >= 2) break;
                usleep(10000);
            } else {
                break;
            }
        }
        flushPendingOutput();
        dispatch_group_leave(process.readerGroup);
    });
}

- (void)processExited:(int)processId code:(int)code signal:(int)signal {
    AetherISHProcess *process;
    @synchronized(self.processes) {
        process = self.processes[@(processId)];
        if (!process || process.completed) return;
        process.completed = YES;
        [self.processes removeObjectForKey:@(processId)];
    }
    if (process.stdinWrite >= 0) {
        close(process.stdinWrite);
        process.stdinWrite = -1;
    }
    if (process.terminal) {
        struct tty *terminal = process.terminal;
        lock(&terminal->lock);
        tty_hangup(terminal);
        unlock(&terminal->lock);
        AetherISHReleaseTerminal(terminal);
    }
    void (^deliverExit)(void) = ^{
        @synchronized(process) {
            if (process.exitDelivered) return;
            process.exitDelivered = YES;
        }
        process.exitBlock(code, signal);
    };
    dispatch_group_notify(process.readerGroup, dispatch_get_main_queue(), deliverExit);
    dispatch_after(
        dispatch_time(DISPATCH_TIME_NOW, (int64_t)NSEC_PER_SEC),
        dispatch_get_main_queue(),
        deliverExit
    );
}

- (BOOL)writeStdin:(NSData *)bytes processId:(int)processId {
    AetherISHProcess *process;
    @synchronized(self.processes) {
        process = self.processes[@(processId)];
    }
    if (!process) return NO;
    if (process.terminal) {
        return tty_input(process.terminal, bytes.bytes, bytes.length, false) >= 0;
    }
    if (process.stdinWrite < 0) return NO;
    const uint8_t *cursor = bytes.bytes;
    NSUInteger remaining = bytes.length;
    while (remaining > 0) {
        ssize_t written = write(process.stdinWrite, cursor, remaining);
        if (written < 0 && errno == EINTR) continue;
        if (written <= 0) return NO;
        cursor += written;
        remaining -= (NSUInteger)written;
    }
    return YES;
}

- (void)closeStdinForProcessId:(int)processId {
    @synchronized(self.processes) {
        AetherISHProcess *process = self.processes[@(processId)];
        if (process.terminal) {
            const char endOfFile = 0x04;
            tty_input(process.terminal, &endOfFile, 1, false);
            return;
        }
        if (process.stdinWrite >= 0) {
            close(process.stdinWrite);
            process.stdinWrite = -1;
        }
    }
}

- (void)signalProcessId:(int)processId signal:(int)signal {
    lock(&pids_lock);
    struct task *task = pid_get_task(processId);
    if (task) send_signal(task, signal, SIGINFO_NIL);
    unlock(&pids_lock);
}

- (void)resizeTerminalForProcessId:(int)processId columns:(int)columns rows:(int)rows {
    AetherISHProcess *process;
    @synchronized(self.processes) {
        process = self.processes[@(processId)];
    }
    if (!process || !process.terminal) return;
    lock(&process.terminal->lock);
    tty_set_winsize(process.terminal, (struct winsize_){
        .row = (unsigned short)MAX(rows, 1),
        .col = (unsigned short)MAX(columns, 1),
    });
    unlock(&process.terminal->lock);
}

- (BOOL)fileExists:(NSString *)path {
    __block BOOL exists = NO;
    [self performGuestOperation:^{
        struct statbuf stat = {0};
        exists = generic_statat(AT_PWD, path.UTF8String, &stat, true) == 0;
    }];
    return exists;
}

- (NSData *)readFile:(NSString *)path error:(NSError **)error {
    return [self readFile:path maximumBytes:NSUIntegerMax error:error];
}

- (NSData *)readFile:(NSString *)path maximumBytes:(NSUInteger)maximumBytes error:(NSError **)error {
    __block NSData *result = nil;
    __block NSError *operationError = nil;
    BOOL performed = [self performGuestOperation:^{
        struct fd *fd = generic_open(path.UTF8String, O_RDONLY_, 0);
        if (IS_ERR(fd)) {
            operationError = AetherISHError(PTR_ERR(fd), @"Unable to open guest file.");
            return;
        }
        NSMutableData *contents = [NSMutableData data];
        uint8_t buffer[8192];
        while (true) {
            ssize_t count = fd->ops->read(fd, buffer, sizeof(buffer));
            if (count < 0) {
                operationError = AetherISHError(count, @"Unable to read guest file.");
                break;
            }
            if (count == 0) break;
            if ((NSUInteger)count > maximumBytes - MIN(contents.length, maximumBytes)) {
                operationError = AetherISHError(_EFBIG, @"Guest file exceeds the allowed size.");
                break;
            }
            [contents appendBytes:buffer length:(NSUInteger)count];
        }
        fd_close(fd);
        if (!operationError) result = [contents copy];
    }];
    if (!performed && !operationError) operationError = AetherISHNotInitializedError();
    if (error) *error = operationError;
    return result;
}

- (NSData *)readFilePrefix:(NSString *)path maximumBytes:(NSUInteger)maximumBytes error:(NSError **)error {
    __block NSData *result = nil;
    __block NSError *operationError = nil;
    BOOL performed = [self performGuestOperation:^{
        struct fd *fd = generic_open(path.UTF8String, O_RDONLY_, 0);
        if (IS_ERR(fd)) {
            operationError = AetherISHError(PTR_ERR(fd), @"Unable to open guest file.");
            return;
        }
        NSMutableData *contents = [NSMutableData data];
        uint8_t buffer[8192];
        while (contents.length < maximumBytes) {
            size_t remaining = maximumBytes - contents.length;
            size_t requested = MIN(sizeof(buffer), remaining);
            ssize_t count = fd->ops->read(fd, buffer, requested);
            if (count < 0) {
                operationError = AetherISHError(count, @"Unable to read guest file.");
                break;
            }
            if (count == 0) break;
            [contents appendBytes:buffer length:(NSUInteger)count];
        }
        fd_close(fd);
        if (!operationError) result = [contents copy];
    }];
    if (!performed && !operationError) operationError = AetherISHNotInitializedError();
    if (error) *error = operationError;
    return result;
}

- (BOOL)exportFile:(NSString *)path toURL:(NSURL *)destinationURL error:(NSError **)error {
    __block BOOL succeeded = NO;
    __block NSError *operationError = nil;
    BOOL performed = [self performGuestOperation:^{
        struct fd *input = generic_open(path.UTF8String, O_RDONLY_, 0);
        if (IS_ERR(input)) {
            operationError = AetherISHError(PTR_ERR(input), @"Unable to open guest file for export.");
            return;
        }
        int output = open(destinationURL.fileSystemRepresentation, O_WRONLY | O_CREAT | O_TRUNC, 0600);
        if (output < 0) {
            operationError = AetherISHError(-errno, @"Unable to create the exported file.");
            fd_close(input);
            return;
        }

        uint8_t buffer[64 * 1024];
        while (true) {
            ssize_t count = input->ops->read(input, buffer, sizeof(buffer));
            if (count < 0) {
                operationError = AetherISHError(count, @"Unable to read guest file for export.");
                break;
            }
            if (count == 0) {
                succeeded = YES;
                break;
            }
            ssize_t written = 0;
            while (written < count) {
                ssize_t result = write(output, buffer + written, (size_t)(count - written));
                if (result < 0 && errno == EINTR) continue;
                if (result <= 0) {
                    operationError = AetherISHError(result < 0 ? -errno : _EIO, @"Unable to write the exported file.");
                    break;
                }
                written += result;
            }
            if (operationError) break;
        }
        close(output);
        fd_close(input);
    }];
    if (!performed && !operationError) operationError = AetherISHNotInitializedError();
    if (!succeeded) [NSFileManager.defaultManager removeItemAtURL:destinationURL error:nil];
    if (error) *error = operationError;
    return succeeded;
}

- (BOOL)writeFile:(NSString *)path data:(NSData *)data executable:(BOOL)executable error:(NSError **)error {
    return [self writeFile:path data:data executable:executable progress:nil error:error];
}

- (BOOL)writeFile:(NSString *)path
             data:(NSData *)data
       executable:(BOOL)executable
         progress:(AetherISHFileWriteProgressBlock)progress
            error:(NSError **)error {
    __block NSError *operationError = nil;
    BOOL performed = [self performGuestOperation:^{
        struct fd *fd = generic_open(path.UTF8String, O_WRONLY_ | O_CREAT_ | O_TRUNC_, executable ? 0755 : 0644);
        if (IS_ERR(fd)) {
            operationError = AetherISHError(PTR_ERR(fd), @"Unable to open guest file for writing.");
            return;
        }
        const uint8_t *cursor = data.bytes;
        NSUInteger remaining = data.length;
        NSUInteger bytesCopied = 0;
        while (remaining > 0) {
            size_t requested = MIN(remaining, (NSUInteger)(64 * 1024));
            ssize_t count = fd->ops->write(fd, cursor, requested);
            if (count <= 0) {
                operationError = AetherISHError(count, @"Unable to write complete guest file.");
                break;
            }
            cursor += count;
            remaining -= (NSUInteger)count;
            bytesCopied += (NSUInteger)count;
            if (progress) progress(bytesCopied);
        }
        fd_close(fd);
    }];
    if (!performed && !operationError) operationError = AetherISHNotInitializedError();
    if (error) *error = operationError;
    return operationError == nil;
}

- (BOOL)createDirectories:(NSString *)path error:(NSError **)error {
    __block NSError *operationError = nil;
    BOOL performed = [self performGuestOperation:^{
        NSArray<NSString *> *components = [path pathComponents];
        NSMutableString *currentPath = [NSMutableString string];
        for (NSString *component in components) {
            if ([component isEqualToString:@"/"]) continue;
            [currentPath appendFormat:@"/%@", component];
            int result = generic_mkdirat(AT_PWD, currentPath.UTF8String, 0755);
            if (result < 0 && result != _EEXIST) {
                operationError = AetherISHError(result, @"Unable to create guest directory.");
                break;
            }
        }
    }];
    if (!performed && !operationError) operationError = AetherISHNotInitializedError();
    if (error) *error = operationError;
    return operationError == nil;
}

- (NSArray<NSDictionary<NSString *, id> *> *)listDirectory:(NSString *)path
                                                       error:(NSError **)error {
    __block NSError *operationError = nil;
    __block NSMutableArray<NSDictionary<NSString *, id> *> *items = [NSMutableArray array];
    BOOL performed = [self performGuestOperation:^{
        struct fd *directory = generic_open(path.UTF8String, O_RDONLY_ | O_DIRECTORY_, 0);
        if (IS_ERR(directory)) {
            operationError = AetherISHError(PTR_ERR(directory), @"Unable to open guest directory.");
            return;
        }
        struct dir_entry entry;
        int result = 0;
        while ((result = directory->ops->readdir(directory, &entry)) > 0) {
            if (strcmp(entry.name, ".") == 0 || strcmp(entry.name, "..") == 0) continue;
            NSString *name = [NSString stringWithUTF8String:entry.name];
            if (!name) continue;
            NSString *childPath = [path isEqualToString:@"/"]
                ? [@"/" stringByAppendingString:name]
                : [path stringByAppendingPathComponent:name];
            struct statbuf stat = {0};
            int statResult = generic_statat(AT_PWD, childPath.UTF8String, &stat, false);
            if (statResult < 0) {
                operationError = AetherISHError(statResult, @"Unable to inspect guest directory entry.");
                break;
            }
            BOOL symbolicLink = S_ISLNK(stat.mode);
            struct statbuf followedStat = stat;
            if (symbolicLink) {
                int followedResult = generic_statat(AT_PWD, childPath.UTF8String, &followedStat, true);
                if (followedResult < 0) followedStat = stat;
            }
            [items addObject:@{
                @"name": name,
                @"directory": @(S_ISDIR(followedStat.mode) && !symbolicLink),
                @"symbolicLink": @(symbolicLink),
                @"size": @((unsigned long long)followedStat.size),
                @"modified": @((unsigned int)followedStat.mtime),
                @"mode": @((unsigned int)stat.mode),
            }];
        }
        fd_close(directory);
        if (result < 0 && !operationError) {
            operationError = AetherISHError(result, @"Unable to enumerate guest directory.");
        }
    }];
    if (!performed && !operationError) operationError = AetherISHNotInitializedError();
    if (error) *error = operationError;
    return operationError ? nil : [items copy];
}

- (BOOL)movePath:(NSString *)sourcePath toPath:(NSString *)destinationPath error:(NSError **)error {
    __block int result = _ENODEV;
    [self performGuestOperation:^{
        result = generic_renameat(AT_PWD, sourcePath.UTF8String, AT_PWD, destinationPath.UTF8String);
    }];
    if (result < 0 && error) *error = AetherISHError(result, @"Unable to move guest path.");
    return result >= 0;
}

- (BOOL)removePath:(NSString *)path recursive:(BOOL)recursive error:(NSError **)error {
    __block int result = _ENODEV;
    [self performGuestOperation:^{
        result = recursive
            ? [self removeGuestPathRecursively:path.UTF8String]
            : [self removeSingleGuestPath:path.UTF8String];
    }];
    if (result < 0 && error) *error = AetherISHError(result, @"Unable to remove guest path.");
    return result >= 0;
}

- (int)removeSingleGuestPath:(const char *)path {
    struct statbuf stat = {0};
    int result = generic_statat(AT_PWD, path, &stat, false);
    if (result < 0) return result;
    return S_ISDIR(stat.mode)
        ? generic_rmdirat(AT_PWD, path)
        : generic_unlinkat(AT_PWD, path);
}

- (int)removeGuestPathRecursively:(const char *)path {
    struct statbuf stat = {0};
    int result = generic_statat(AT_PWD, path, &stat, false);
    if (result < 0) return result;
    if (!S_ISDIR(stat.mode)) return generic_unlinkat(AT_PWD, path);

    struct fd *directory = generic_open(path, O_RDONLY_ | O_DIRECTORY_, 0);
    if (IS_ERR(directory)) return PTR_ERR(directory);
    struct dir_entry entry;
    while ((result = directory->ops->readdir(directory, &entry)) > 0) {
        if (strcmp(entry.name, ".") == 0 || strcmp(entry.name, "..") == 0) continue;
        NSString *child = [[NSString stringWithUTF8String:path]
            stringByAppendingPathComponent:[NSString stringWithUTF8String:entry.name]];
        result = [self removeGuestPathRecursively:child.UTF8String];
        if (result < 0) break;
    }
    fd_close(directory);
    if (result < 0) return result;
    return generic_rmdirat(AT_PWD, path);
}

- (BOOL)bindHostPath:(NSString *)hostPath guestPath:(NSString *)guestPath readOnly:(BOOL)readOnly error:(NSError **)error {
    if (![hostPath hasPrefix:NSHomeDirectory()]) {
        if (error) *error = AetherISHError(1, @"Bind mount must remain inside the application sandbox.");
        return NO;
    }
    __block int result = _ENODEV;
    [self performGuestOperation:^{
        result = fakefs_bind_mount(guestPath.UTF8String, hostPath.UTF8String, readOnly);
    }];
    if (result < 0 && error) *error = AetherISHError(result, @"Unable to create bind mount.");
    return result >= 0;
}

@end
