import AetherShared
import Runestone
import SwiftUI
import UIKit
import UniformTypeIdentifiers
import QuickLook

struct AlpineFileEntry: Identifiable, Hashable {
    var id: String { path }

    let name: String
    let path: String
    let isDirectory: Bool
    let isSymbolicLink: Bool
    let size: Int64
    let modifiedAt: Date
    let mode: UInt32

    var fileExtension: String {
        URL(fileURLWithPath: name).pathExtension.lowercased()
    }

    var iconName: String {
        if isDirectory { return "folder.fill" }
        if Self.imageExtensions.contains(fileExtension) { return "photo" }
        if Self.codeExtensions.contains(fileExtension) { return "chevron.left.forwardslash.chevron.right" }
        if Self.archiveExtensions.contains(fileExtension) { return "archivebox" }
        return "doc.text"
    }

    var iconColor: Color {
        if isDirectory { return .accentColor }
        if Self.imageExtensions.contains(fileExtension) { return .green }
        if Self.codeExtensions.contains(fileExtension) { return .orange }
        return .secondary
    }

    private static let imageExtensions: Set<String> = ["png", "jpg", "jpeg", "gif", "webp", "bmp", "heic"]
    private static let archiveExtensions: Set<String> = ["zip", "tar", "gz", "tgz", "bz2", "xz", "7z"]
    private static let codeExtensions: Set<String> = [
        "c", "cc", "cpp", "css", "go", "h", "hpp", "html", "java", "js", "json", "jsx", "kt",
        "kts", "md", "mjs", "py", "rb", "rs", "sh", "sql", "swift", "toml", "ts", "tsx", "xml",
        "yaml", "yml",
    ]
}

struct AlpineFileManagerView: View {
    @Environment(\.dismiss) private var dismiss
    let host: AetherRuntimeHost
    @ObservedObject var settings: NativeSettingsModel

    var body: some View {
        NavigationStack {
            AlpineDirectoryView(host: host, path: "/", settings: settings)
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button(settings.text("Done", "完成")) { dismiss() }
                    }
                }
        }
    }
}

struct DuoAlpineFileManagerView: View {
    @Environment(\.dismiss) private var dismiss
    @State private var selectedFile: AlpineFileEntry?
    @State private var preferredColumn = NavigationSplitViewColumn.sidebar
    @State private var fileModels: [String: AlpineFileModel] = [:]
    let host: AetherRuntimeHost
    @ObservedObject var settings: NativeSettingsModel

    private func open(_ entry: AlpineFileEntry) {
        if fileModels[entry.path] == nil { fileModels[entry.path] = AlpineFileModel(host: host, entry: entry) }
        selectedFile = entry
        preferredColumn = .detail
    }

    var body: some View {
        NavigationSplitView(preferredCompactColumn: $preferredColumn) {
            NavigationStack {
                AlpineDirectoryView(host: host, path: "/", settings: settings, onOpenFile: open)
                    .toolbar { ToolbarItem(placement: .cancellationAction) { Button(settings.text("Done", "完成")) { dismiss() } } }
            }
            .navigationSplitViewColumnWidth(min: 260, ideal: 300, max: 360)
        } detail: {
            NavigationStack {
                if let entry = selectedFile, let model = fileModels[entry.path] {
                    AlpineFileView(model: model, settings: settings).id(entry.path)
                } else {
                    ContentUnavailableView(settings.text("Select a file", "选择文件"), systemImage: "doc.text")
                }
            }
        }
        .navigationSplitViewStyle(.balanced)
    }
}

@MainActor
private final class AlpineDirectoryModel: ObservableObject {
    enum SortOrder: String, CaseIterable, Identifiable {
        case name = "Name"
        case date = "Date"
        case size = "Size"

        var id: String { rawValue }
    }

    @Published var entries: [AlpineFileEntry] = []
    @Published var isLoading = false
    @Published var errorMessage: String?
    @Published var sortOrder: SortOrder = .name
    @Published var isImporting = false
    @Published var isExporting = false

    let host: AetherRuntimeHost
    let path: String
    let settings: NativeSettingsModel

    init(host: AetherRuntimeHost, path: String, settings: NativeSettingsModel) {
        self.host = host
        self.path = path
        self.settings = settings
    }

    func load() {
        isLoading = true
        host.listGuestDirectory(path: path) { [weak self] result in
            guard let self else { return }
            self.isLoading = false
            switch result {
            case let .success(entries): self.entries = entries
            case let .failure(error): self.errorMessage = error.localizedDescription
            }
        }
    }

    func visibleEntries(matching query: String) -> [AlpineFileEntry] {
        entries
            .filter { query.isEmpty || $0.name.localizedCaseInsensitiveContains(query) }
            .sorted { lhs, rhs in
                if lhs.isDirectory != rhs.isDirectory { return lhs.isDirectory }
                switch sortOrder {
                case .name:
                    return lhs.name.localizedStandardCompare(rhs.name) == .orderedAscending
                case .date:
                    return lhs.modifiedAt > rhs.modifiedAt
                case .size:
                    if lhs.size == rhs.size {
                        return lhs.name.localizedStandardCompare(rhs.name) == .orderedAscending
                    }
                    return lhs.size > rhs.size
                }
            }
    }

    func create(name: String, directory: Bool) {
        let target = childPath(name)
        let completion: (Result<Void, Error>) -> Void = { [weak self] result in
            switch result {
            case .success: self?.load()
            case let .failure(error): self?.errorMessage = error.localizedDescription
            }
        }
        if directory {
            host.createGuestDirectory(path: target, completion: completion)
        } else {
            host.createGuestFile(path: target, completion: completion)
        }
    }

    func rename(_ entry: AlpineFileEntry, to name: String) {
        host.moveGuestPath(from: entry.path, to: childPath(name)) { [weak self] result in
            switch result {
            case .success: self?.load()
            case let .failure(error): self?.errorMessage = error.localizedDescription
            }
        }
    }

    func delete(_ entry: AlpineFileEntry) {
        host.removeGuestPath(path: entry.path, recursive: entry.isDirectory) { [weak self] result in
            switch result {
            case .success: self?.load()
            case let .failure(error): self?.errorMessage = error.localizedDescription
            }
        }
    }

    func download(_ entry: AlpineFileEntry, openWithOtherApp: Bool = false) {
        guard !entry.isDirectory, !isExporting else { return }
        isExporting = true
        host.exportGuestFile(path: entry.path, openWithOtherApp: openWithOtherApp) { [weak self] result in
            guard let self else { return }
            self.isExporting = false
            if case let .failure(error) = result {
                self.errorMessage = error.localizedDescription
            }
        }
    }

    func importItems(_ urls: [URL]) {
        guard !urls.isEmpty else { return }
        isImporting = true
        host.importGuestItems(urls: urls, destinationDirectory: path) { [weak self] result in
            guard let self else { return }
            self.isImporting = false
            switch result {
            case .success: self.load()
            case let .failure(error): self.errorMessage = error.localizedDescription
            }
        }
    }

    func validateName(_ name: String, excluding entry: AlpineFileEntry? = nil) -> String? {
        let value = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !value.isEmpty, value != ".", value != "..", !value.contains("/") else { return nil }
        guard !entries.contains(where: { $0.name == value && $0.id != entry?.id }) else {
            errorMessage = settings.text("An item named %@ already exists.", "已存在名为 %@ 的项目。")
                .replacingOccurrences(of: "%@", with: value)
            return nil
        }
        return value
    }

    private func childPath(_ name: String) -> String {
        path == "/" ? "/\(name)" : "\(path)/\(name)"
    }
}

private struct AlpineDirectoryView: View {
    private enum NewItemKind { case file, folder }
    private enum ImportKind { case files, folder }

    private let onOpenFile: ((AlpineFileEntry) -> Void)?
    @ObservedObject private var settings: NativeSettingsModel
    @StateObject private var model: AlpineDirectoryModel
    @State private var query = ""
    @State private var newItemKind: NewItemKind?
    @State private var draftName = ""
    @State private var renamedEntry: AlpineFileEntry?
    @State private var pendingDeletion: AlpineFileEntry?
    @State private var importKind: ImportKind?

    init(host: AetherRuntimeHost, path: String, settings: NativeSettingsModel, onOpenFile: ((AlpineFileEntry) -> Void)? = nil) {
        self.onOpenFile = onOpenFile
        self.settings = settings
        _model = StateObject(wrappedValue: AlpineDirectoryModel(host: host, path: path, settings: settings))
    }

    var body: some View {
        Group {
            if model.isLoading && model.entries.isEmpty {
                ProgressView()
            } else if model.visibleEntries(matching: query).isEmpty {
                ContentUnavailableView(
                    query.isEmpty ? settings.text("Empty Folder", "文件夹为空") : settings.text("No Results", "没有结果"),
                    systemImage: query.isEmpty ? "folder" : "magnifyingglass",
                    description: query.isEmpty ? nil : Text(
                        settings.text("No files match \"%@\".", "没有与“%@”匹配的文件。")
                            .replacingOccurrences(of: "%@", with: query)
                    )
                )
            } else {
                List(model.visibleEntries(matching: query)) { entry in
                    Group {
                        if !entry.isDirectory, let onOpenFile {
                            Button { onOpenFile(entry) } label: { AlpineFileRow(entry: entry) }.buttonStyle(.plain)
                        } else {
                            NavigationLink {
                                if entry.isDirectory {
                                    AlpineDirectoryView(host: model.host, path: entry.path, settings: settings, onOpenFile: onOpenFile)
                                } else { AlpineFileView(host: model.host, entry: entry, settings: settings) }
                            } label: { AlpineFileRow(entry: entry) }
                        }
                    }
                    .contextMenu {
                        if !entry.isDirectory, let onOpenFile {
                            Button { onOpenFile(entry) } label: { Label(settings.text("Open", "打开"), systemImage: "doc") }
                        } else {
                            NavigationLink {
                                if entry.isDirectory {
                                    AlpineDirectoryView(host: model.host, path: entry.path, settings: settings, onOpenFile: onOpenFile)
                                } else { AlpineFileView(host: model.host, entry: entry, settings: settings) }
                            } label: { Label(settings.text("Open", "打开"), systemImage: entry.isDirectory ? "folder" : "doc") }
                        }
                        if !entry.isDirectory {
                            Button {
                                model.download(entry, openWithOtherApp: true)
                            } label: {
                                Label(settings.text("Open with Another App", "用其他应用打开"), systemImage: "square.and.arrow.up")
                            }
                            .disabled(model.isExporting)
                        }
                        Button {
                            renamedEntry = entry
                            draftName = entry.name
                        } label: {
                            Label(settings.text("Rename", "重命名"), systemImage: "pencil")
                        }
                        if !entry.isDirectory {
                            Button {
                                model.download(entry)
                            } label: {
                                Label(settings.text("Download", "下载"), systemImage: "arrow.down.circle")
                            }
                            .disabled(model.isExporting)
                        }
                        Button(role: .destructive) {
                            pendingDeletion = entry
                        } label: {
                            Label(settings.text("Delete", "删除"), systemImage: "trash")
                        }
                    }
                    .swipeActions(edge: .trailing, allowsFullSwipe: false) {
                        Button(role: .destructive) { pendingDeletion = entry } label: {
                            Label(settings.text("Delete", "删除"), systemImage: "trash")
                        }
                        Button {
                            renamedEntry = entry
                            draftName = entry.name
                        } label: {
                            Label(settings.text("Rename", "重命名"), systemImage: "pencil")
                        }
                        .tint(.orange)
                    }
                }
                .listStyle(.plain)
                .refreshable { model.load() }
            }
        }
        .navigationTitle(model.path == "/" ? settings.text("Alpine", "Alpine") : URL(fileURLWithPath: model.path).lastPathComponent)
        .navigationBarTitleDisplayMode(.inline)
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .automatic), prompt: settings.text("Search this folder", "搜索此文件夹"))
        .toolbar {
            ToolbarItemGroup(placement: .primaryAction) {
                Menu {
                    Picker(settings.text("Sort", "排序"), selection: $model.sortOrder) {
                        ForEach(AlpineDirectoryModel.SortOrder.allCases) { order in
                            Text(settings.text(order.rawValue, order.rawValue == "Name" ? "名称" : order.rawValue == "Date" ? "日期" : "大小")).tag(order)
                        }
                    }
                    Button { model.load() } label: {
                        Label(settings.text("Refresh", "刷新"), systemImage: "arrow.clockwise")
                    }
                } label: {
                    Image(systemName: "line.3.horizontal.decrease.circle")
                }
                .accessibilityLabel(settings.text("View options", "视图选项"))

                if model.isImporting {
                    ProgressView()
                        .controlSize(.small)
                } else {
                    Menu {
                        Button {
                            draftName = ""
                            newItemKind = .file
                        } label: {
                            Label(settings.text("New File", "新建文件"), systemImage: "doc.badge.plus")
                        }
                        Button {
                            draftName = ""
                            newItemKind = .folder
                        } label: {
                            Label(settings.text("New Folder", "新建文件夹"), systemImage: "folder.badge.plus")
                        }
                        Button {
                            importKind = .files
                        } label: {
                            Label(settings.text("Import Files", "导入文件"), systemImage: "square.and.arrow.down")
                        }
                        Button {
                            importKind = .folder
                        } label: {
                            Label(settings.text("Import Folder", "导入文件夹"), systemImage: "square.and.arrow.down")
                        }
                    } label: {
                        Image(systemName: "plus")
                    }
                    .accessibilityLabel(settings.text("Create", "新建"))
                }
            }
        }
        .task { if model.entries.isEmpty { model.load() } }
        .fileImporter(
            isPresented: Binding(
                get: { importKind != nil },
                set: { if !$0 { importKind = nil } }
            ),
            allowedContentTypes: importKind == .folder ? [.folder] : [.item],
            allowsMultipleSelection: true
        ) { result in
            defer { importKind = nil }
            switch result {
            case let .success(urls): model.importItems(urls)
            case let .failure(error): model.errorMessage = error.localizedDescription
            }
        }
        .alert(newItemKind == .folder ? settings.text("New Folder", "新建文件夹") : settings.text("New File", "新建文件"), isPresented: Binding(
            get: { newItemKind != nil },
            set: { if !$0 { newItemKind = nil } }
        )) {
            TextField(settings.text("Name", "名称"), text: $draftName)
            Button(settings.text("Create", "新建")) {
                guard let kind = newItemKind, let name = model.validateName(draftName) else { return }
                model.create(name: name, directory: kind == .folder)
                newItemKind = nil
            }
            Button(settings.text("Cancel", "取消"), role: .cancel) { newItemKind = nil }
        }
        .alert(settings.text("Rename", "重命名"), isPresented: Binding(
            get: { renamedEntry != nil },
            set: { if !$0 { renamedEntry = nil } }
        )) {
            TextField(settings.text("Name", "名称"), text: $draftName)
            Button(settings.text("Rename", "重命名")) {
                guard let entry = renamedEntry, let name = model.validateName(draftName, excluding: entry) else { return }
                if name != entry.name { model.rename(entry, to: name) }
                renamedEntry = nil
            }
            Button(settings.text("Cancel", "取消"), role: .cancel) { renamedEntry = nil }
        }
        .confirmationDialog(
            settings.text("Delete %@?", "删除 %@？")
                .replacingOccurrences(of: "%@", with: pendingDeletion?.name ?? settings.text("item", "项目")),
            isPresented: Binding(
                get: { pendingDeletion != nil },
                set: { if !$0 { pendingDeletion = nil } }
            ),
            titleVisibility: .visible
        ) {
            Button(settings.text("Delete", "删除"), role: .destructive) {
                if let entry = pendingDeletion { model.delete(entry) }
                pendingDeletion = nil
            }
            Button(settings.text("Cancel", "取消"), role: .cancel) { pendingDeletion = nil }
        } message: {
            if pendingDeletion?.isDirectory == true {
                Text(settings.text("The folder and all of its contents will be permanently deleted.", "此文件夹及其中所有内容都将被永久删除。"))
            }
        }
        .alert(settings.text("File Operation Failed", "文件操作失败"), isPresented: Binding(
            get: { model.errorMessage != nil },
            set: { if !$0 { model.errorMessage = nil } }
        )) {
            Button(settings.text("OK", "确定")) { model.errorMessage = nil }
        } message: {
            Text(model.errorMessage ?? settings.text("Unknown error", "未知错误"))
        }
    }
}

private struct AlpineFileRow: View {
    let entry: AlpineFileEntry

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: entry.iconName)
                .font(.title3)
                .foregroundStyle(entry.iconColor)
                .frame(width: 28)
            VStack(alignment: .leading, spacing: 3) {
                HStack(spacing: 5) {
                    Text(entry.name).lineLimit(1)
                    if entry.isSymbolicLink {
                        Image(systemName: "arrow.trianglehead.branch").font(.caption2).foregroundStyle(.secondary)
                    }
                }
                Text(entry.isDirectory ? entry.modifiedAt.formatted(date: .abbreviated, time: .shortened) : ByteCountFormatter.string(fromByteCount: entry.size, countStyle: .file))
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
        .padding(.vertical, 3)
    }
}

private func shouldPreviewAlpineFile(name: String, data: Data) -> Bool {
    let extensionName = URL(fileURLWithPath: name).pathExtension.lowercased()
    let type = UTType(filenameExtension: extensionName)
    let isPDF = extensionName == "pdf" || data.prefix(1024).range(of: Data("%PDF-".utf8)) != nil
    let documentExtensions: Set<String> = ["doc", "docx", "xls", "xlsx", "ppt", "pptx", "rtf", "odt", "ods", "odp", "pages", "numbers", "key", "usdz"]
    return isPDF || type?.conforms(to: .image) == true || type?.conforms(to: .audio) == true ||
        type?.conforms(to: .movie) == true || documentExtensions.contains(extensionName)
}

@MainActor
private final class AlpineFileModel: ObservableObject {
    @Published var draftText: String?
    @Published var wrapsLines = false
    @Published var data: Data?
    @Published var previewURL: URL?
    @Published var isLoading = false
    @Published var errorMessage: String?
    @Published var isSaving = false
    @Published var isOpeningExternally = false

    let host: AetherRuntimeHost
    let entry: AlpineFileEntry
    private var previewDirectory: URL?
    var allowsTextEditing: Bool {
        guard let data else { return false }
        return data.count <= 8 * 1024 * 1024 && !shouldPreviewAlpineFile(name: entry.name, data: data)
    }

    init(host: AetherRuntimeHost, entry: AlpineFileEntry) {
        self.host = host
        self.entry = entry
    }

    func load() {
        isLoading = true
        host.readGuestFile(path: entry.path, maximumBytes: 128 * 1024 * 1024) { [weak self] result in
            guard let self else { return }
            switch result {
            case let .success(data):
                let name = self.entry.name
                Task { [weak self] in
                    let staged = await Task.detached(priority: .userInitiated) { () -> (URL, URL)? in
                        let extensionName = URL(fileURLWithPath: name).pathExtension.lowercased()
                        let isPDF = data.prefix(1024).range(of: Data("%PDF-".utf8)) != nil
                        guard shouldPreviewAlpineFile(name: name, data: data) else { return nil }
                        let directory = FileManager.default.temporaryDirectory.appendingPathComponent("alpine-preview-\(UUID().uuidString)", isDirectory: true)
                        let filename = isPDF && extensionName != "pdf" ? name + ".pdf" : name
                        let url = directory.appendingPathComponent(filename)
                        do {
                            try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
                            try data.write(to: url, options: .atomic)
                            return (directory, url)
                        } catch {
                            try? FileManager.default.removeItem(at: directory)
                            return nil
                        }
                    }.value
                    guard let self else {
                        if let staged { try? FileManager.default.removeItem(at: staged.0) }
                        return
                    }
                    if let staged {
                        self.previewDirectory = staged.0
                        if QLPreviewController.canPreview(staged.1 as NSURL) {
                            self.previewURL = staged.1
                        }
                    }
                    self.data = data
                    self.isLoading = false
                }
            case let .failure(error):
                self.isLoading = false
                self.errorMessage = error.localizedDescription
            }
        }
    }

    deinit {
        if let previewDirectory { try? FileManager.default.removeItem(at: previewDirectory) }
    }

    func save(text: String, completion: @escaping (Bool) -> Void) {
        isSaving = true
        host.writeGuestFile(path: entry.path, data: Data(text.utf8)) { [weak self] result in
            self?.isSaving = false
            switch result {
            case .success:
                self?.data = Data(text.utf8)
                completion(true)
            case let .failure(error):
                self?.errorMessage = error.localizedDescription
                completion(false)
            }
        }
    }

    func openWithOtherApp() {
        guard !isOpeningExternally else { return }
        isOpeningExternally = true
        host.exportGuestFile(path: entry.path, openWithOtherApp: true) { [weak self] result in
            self?.isOpeningExternally = false
            if case let .failure(error) = result { self?.errorMessage = error.localizedDescription }
        }
    }
}

private struct AlpineFileView: View {
    @StateObject private var model: AlpineFileModel
    @ObservedObject private var settings: NativeSettingsModel

    init(model: AlpineFileModel, settings: NativeSettingsModel) {
        _model = StateObject(wrappedValue: model)
        self.settings = settings
    }

    init(host: AetherRuntimeHost, entry: AlpineFileEntry, settings: NativeSettingsModel) {
        _model = StateObject(wrappedValue: AlpineFileModel(host: host, entry: entry))
        self.settings = settings
    }

    var body: some View {
        Group {
            if model.isLoading || model.data == nil && model.errorMessage == nil {
                ProgressView()
            } else if let url = model.previewURL {
                AlpineQuickLookPreview(url: url)
            } else if let data = model.data, let image = UIImage(data: data) {
                ScrollView([.horizontal, .vertical]) {
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFit()
                        .padding()
                }
                .background(Color(uiColor: .systemBackground))
            } else if let data = model.data, !data.contains(0),
                      model.allowsTextEditing, let text = String(data: data, encoding: .utf8) {
                if IosWorkspaceHost.shared.duoEnabled {
                    DuoRunestoneEditorScreen(model: model, initialText: text, settings: settings)
                } else {
                    RunestoneEditorScreen(model: model, initialText: text, settings: settings)
                }
            } else {
                ContentUnavailableView(
                    settings.text("Preview Unavailable", "无法预览"),
                    systemImage: "doc.questionmark",
                    description: Text(settings.text(
                        "This format cannot be previewed on this device. You can download it from the file menu.",
                        "此设备无法预览该格式。你可以从文件菜单下载它。"
                    ))
                )
            }
        }
        .navigationTitle(model.entry.name)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Button { model.openWithOtherApp() } label: {
                    Image(systemName: "square.and.arrow.up")
                }
                .accessibilityLabel(settings.text("Open with Another App", "用其他应用打开"))
                .disabled(model.isOpeningExternally)
            }
        }
        .task { if model.data == nil { model.load() } }
        .alert(settings.text("Unable to Open File", "无法打开文件"), isPresented: Binding(
            get: { model.errorMessage != nil },
            set: { if !$0 { model.errorMessage = nil } }
        )) {
            Button(settings.text("OK", "确定")) { model.errorMessage = nil }
        } message: {
            Text(model.errorMessage ?? settings.text("Unknown error", "未知错误"))
        }
    }
}

private struct AlpineQuickLookPreview: UIViewControllerRepresentable {
    let url: URL

    func makeCoordinator() -> Coordinator { Coordinator(url: url) }

    func makeUIViewController(context: Context) -> QLPreviewController {
        let controller = QLPreviewController()
        controller.dataSource = context.coordinator
        return controller
    }

    func updateUIViewController(_ controller: QLPreviewController, context: Context) {
        if context.coordinator.url != url {
            context.coordinator.url = url
            controller.reloadData()
        }
    }

    final class Coordinator: NSObject, QLPreviewControllerDataSource {
        var url: URL
        init(url: URL) { self.url = url }
        func numberOfPreviewItems(in controller: QLPreviewController) -> Int { 1 }
        func previewController(_ controller: QLPreviewController, previewItemAt index: Int) -> QLPreviewItem {
            url as NSURL
        }
    }
}

private struct RunestoneEditorScreen: View {
    @ObservedObject var model: AlpineFileModel
    @ObservedObject var settings: NativeSettingsModel
    @State private var text: String
    @State private var savedText: String
    @State private var wrapsLines = false

    init(model: AlpineFileModel, initialText: String, settings: NativeSettingsModel) {
        self.model = model
        self.settings = settings
        _text = State(initialValue: initialText)
        _savedText = State(initialValue: initialText)
    }

    var body: some View {
        RunestoneEditor(text: $text, wrapsLines: wrapsLines)
            .ignoresSafeArea(.keyboard, edges: .bottom)
            .toolbar {
                ToolbarItemGroup(placement: .primaryAction) {
                    Button { wrapsLines.toggle() } label: {
                        Image(systemName: wrapsLines ? "text.word.spacing" : "arrow.left.and.right.text.vertical")
                    }
                    .accessibilityLabel(settings.text(wrapsLines ? "Disable line wrapping" : "Enable line wrapping", wrapsLines ? "关闭自动换行" : "开启自动换行"))

                    Button {
                        model.save(text: text) { saved in
                            if saved { savedText = text }
                        }
                    } label: {
                        if model.isSaving {
                            ProgressView()
                        } else {
                            Image(systemName: "square.and.arrow.down")
                        }
                    }
                    .disabled(model.isSaving || text == savedText)
                    .accessibilityLabel(settings.text("Save", "保存"))
                }
            }
    }
}

private struct DuoRunestoneEditorScreen: View {
    @ObservedObject var model: AlpineFileModel
    @ObservedObject var settings: NativeSettingsModel
    private var text: String { model.draftText ?? String(data: model.data ?? Data(), encoding: .utf8) ?? "" }
    private var textBinding: Binding<String> { Binding(get: { text }, set: { model.draftText = $0 }) }
    private var savedText: String { String(data: model.data ?? Data(), encoding: .utf8) ?? "" }

    init(model: AlpineFileModel, initialText: String, settings: NativeSettingsModel) {
        self.model = model
        self.settings = settings

    }

    var body: some View {
        RunestoneEditor(text: textBinding, wrapsLines: model.wrapsLines)
            .ignoresSafeArea(.keyboard, edges: .bottom)
            .toolbar {
                ToolbarItemGroup(placement: .primaryAction) {
                    Button { model.wrapsLines.toggle() } label: {
                        Image(systemName: model.wrapsLines ? "text.word.spacing" : "arrow.left.and.right.text.vertical")
                    }
                    .accessibilityLabel(settings.text(model.wrapsLines ? "Disable line wrapping" : "Enable line wrapping", model.wrapsLines ? "关闭自动换行" : "开启自动换行"))

                    Button {
                        let snapshot = text
                        model.save(text: snapshot) { saved in
                            if saved, model.draftText == snapshot { model.draftText = nil }
                        }
                    } label: {
                        if model.isSaving {
                            ProgressView()
                        } else {
                            Image(systemName: "square.and.arrow.down")
                        }
                    }
                    .disabled(model.isSaving || text == savedText)
                    .accessibilityLabel(settings.text("Save", "保存"))
                }
            }
    }
}

private struct RunestoneEditor: UIViewRepresentable {
    @Binding var text: String
    let wrapsLines: Bool

    func makeCoordinator() -> Coordinator { Coordinator(self) }

    func makeUIView(context: Context) -> TextView {
        let view = TextView()
        view.editorDelegate = context.coordinator
        view.text = text
        view.showLineNumbers = true
        view.isLineWrappingEnabled = wrapsLines
        view.autocorrectionType = .no
        view.autocapitalizationType = .none
        view.spellCheckingType = .no
        view.smartQuotesType = .no
        view.smartDashesType = .no
        view.backgroundColor = .systemBackground
        return view
    }

    func updateUIView(_ view: TextView, context: Context) {
        context.coordinator.parent = self
        view.isLineWrappingEnabled = wrapsLines
        if view.text != text && !context.coordinator.isApplyingEditorChange {
            view.text = text
        }
    }

    final class Coordinator: NSObject, TextViewDelegate {
        var parent: RunestoneEditor
        var isApplyingEditorChange = false

        init(_ parent: RunestoneEditor) {
            self.parent = parent
        }

        func textViewDidChange(_ textView: TextView) {
            isApplyingEditorChange = true
            parent.text = textView.text
            isApplyingEditorChange = false
        }
    }
}
