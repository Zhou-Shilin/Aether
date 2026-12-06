package com.zhousl.aether.data

import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.put
import kotlin.system.exitProcess

internal actual object PlatformDiagnosticStorage {
    private val diagnosticsDirectory: File by lazy {
        File(System.getProperty("java.io.tmpdir"), "aether/diagnostics")
    }
    private val eventsFile: File by lazy { File(diagnosticsDirectory, "events.jsonl") }
    private val crashFile: File by lazy { File(diagnosticsDirectory, "last-crash.json") }
    private val crashHandlerInstalled = AtomicBoolean(false)
    private val prettyJson = Json { prettyPrint = true }

    actual suspend fun readEventsText(): String = withContext(Dispatchers.IO) {
        runCatching { eventsFile.takeIf(File::isFile)?.readText().orEmpty() }.getOrDefault("")
    }

    actual suspend fun writeEventsText(value: String) = withContext(Dispatchers.IO) {
        runCatching {
            diagnosticsDirectory.mkdirs()
            eventsFile.writeText(value)
        }
        Unit
    }

    actual suspend fun readLastCrashText(): String = withContext(Dispatchers.IO) {
        runCatching { crashFile.takeIf(File::isFile)?.readText().orEmpty() }.getOrDefault("")
    }

    actual fun installCrashHandler() {
        if (!crashHandlerInstalled.compareAndSet(false, true)) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val timestampMillis = platformCurrentTimeMillis()
                val crash = buildJsonObject {
                    put("timestamp", sharedIsoTimestamp(timestampMillis))
                    put("timestampMillis", timestampMillis)
                    put("thread", thread.name)
                    put("exceptionType", throwable::class.qualifiedName.orEmpty())
                    put("message", SharedDiagnosticRedactor.sanitizeString(throwable.message.orEmpty()))
                    put("stackTrace", SharedDiagnosticRedactor.sanitizeString(throwable.stackTraceToString(), 5_000))
                }
                diagnosticsDirectory.mkdirs()
                crashFile.writeText(prettyJson.encodeToString(crash))
            }
            if (previous != null) previous.uncaughtException(thread, throwable) else exitProcess(10)
        }
    }
}
