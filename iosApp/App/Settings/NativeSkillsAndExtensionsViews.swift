import AetherShared
import Charts
import Foundation
import SwiftUI
import UIKit
import UniformTypeIdentifiers
import QuickLook

struct NativeSkillsSettingsView: View {
    @ObservedObject var model: NativeSettingsModel

    var body: some View {
        List {
            operationStatus
            if model.skills.isEmpty {
                ContentUnavailableView(model.text("No skills installed", "尚未安装 Skill"), systemImage: "puzzlepiece")
            }
            ForEach(model.skills, id: \.nativeID) { skill in
                DisclosureGroup {
                    LabeledContent("ID", value: model.string(skill, "id"))
                    LabeledContent(model.text("Files", "文件"), value: "\(model.int(skill, "resourceCount"))")
                    let tools = skill["allowedTools"] as? [String] ?? []
                    LabeledContent(model.text("Allowed tools", "允许的工具"), value: tools.isEmpty ? model.text("Any", "任意") : tools.joined(separator: ", "))
                    if !model.string(skill, "compatibility").isEmpty {
                        LabeledContent(model.text("Compatibility", "兼容性"), value: model.string(skill, "compatibility"))
                    }
                    if !model.string(skill, "source").isEmpty {
                        LabeledContent(model.text("Source", "来源"), value: model.string(skill, "source"))
                    }
                    LabeledContent(model.text("Path", "路径"), value: model.string(skill, "guestPath"))
                    Button(role: .destructive) {
                        model.perform("skill_remove", ["id": model.string(skill, "id")])
                    } label: { Label(model.text("Remove Skill", "移除 Skill"), systemImage: "trash") }
                } label: {
                    HStack(spacing: 10) {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(model.string(skill, "name"))
                            Text(model.string(skill, "description"))
                                .font(.caption).foregroundStyle(.secondary).lineLimit(2)
                        }
                        Spacer()
                        Toggle("", isOn: Binding(
                            get: { model.bool(skill, "enabled") },
                            set: { model.perform("skill_enabled", ["id": model.string(skill, "id"), "enabled": $0]) }
                        )).labelsHidden()
                    }
                }
            }
        }
        .navigationTitle(model.text("Agent Skills", "Agent Skills"))
        .navigationBarTitleDisplayMode(.inline)
        .task { model.perform("clear_operation_status") }
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                NavigationLink { NativeSkillInstaller(model: model) } label: { Image(systemName: "plus") }
                    .accessibilityLabel(model.text("Add Skill", "添加 Skill"))
            }
        }
    }

    @ViewBuilder private var operationStatus: some View {
        if model.string(model.snapshot, "operation").hasPrefix("skill_") {
            HStack { ProgressView(); Text(model.text("Updating skills...", "正在更新 Skills...")) }
        }
        if !model.string(model.snapshot, "operationError").isEmpty {
            Text(model.string(model.snapshot, "operationError")).foregroundStyle(.red)
        } else if !model.string(model.snapshot, "operationMessage").isEmpty {
            Text(model.string(model.snapshot, "operationMessage")).foregroundStyle(.secondary)
        }
    }
}

private struct NativeSkillInstaller: View {
    @ObservedObject var model: NativeSettingsModel
    @Environment(\.dismiss) private var dismiss
    @State private var remoteURL = ""

    var body: some View {
        Form {
            Section(model.text("Local", "本地")) {
                Button {
                    model.perform("skill_install_directory")
                } label: {
                    Label(model.text("Choose Folder", "选择文件夹"), systemImage: "folder")
                }
                Button {
                    model.perform("skill_install_zip")
                } label: {
                    Label(model.text("Choose Zip", "选择 Zip"), systemImage: "doc.zipper")
                }
            }
            Section(model.text("Remote", "远程")) {
                TextField("URL", text: $remoteURL)
                    .keyboardType(.URL)
                    .textInputAutocapitalization(.never)
                Button(model.text("Install from URL", "从 URL 安装")) {
                    let url = remoteURL.trimmingCharacters(in: .whitespacesAndNewlines)
                    model.perform("skill_install_url", ["url": url])
                }
                .disabled(remoteURL.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }
            if model.string(model.snapshot, "operation") == "skill_install" {
                Section { HStack { ProgressView(); Text(model.text("Installing...", "正在安装...")) } }
            }
            if !model.string(model.snapshot, "operationError").isEmpty {
                Section { Text(model.string(model.snapshot, "operationError")).foregroundStyle(.red) }
            }
        }
        .navigationTitle(model.text("Add Skill", "添加 Skill"))
        .navigationBarTitleDisplayMode(.inline)
    }
}

struct NativeExtensionsOverview: View {
    @ObservedObject var model: NativeSettingsModel
    @State private var tab = 0
    @State private var search = ""
    @State private var pendingEnabled: [String: Bool] = [:]

    var body: some View {
        List {
            Section {
                Picker(model.text("View", "视图"), selection: $tab) {
                    Text(model.text("Installed", "已安装")).tag(0)
                    Text(model.text("Discover", "发现")).tag(1)
                }.pickerStyle(.segmented)
            }
            statusSection
            if tab == 0 {
                if installed.isEmpty && operation.isEmpty && model.string(model.piExtensions, "installedError").isEmpty {
                    ContentUnavailableView(model.text("No Pi extensions installed", "尚未安装 Pi Extension"), systemImage: "shippingbox")
                }
                ForEach(installed, id: \.nativeID) { item in
                    Section {
                        HStack {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(model.string(item, "name"))
                                if !model.string(item, "version").isEmpty { Text("v\(model.string(item, "version"))").font(.caption).foregroundStyle(.secondary) }
                            }
                            Spacer()
                            let extensionID = model.string(item, "id")
                            Toggle("", isOn: Binding(
                                get: { pendingEnabled[extensionID] ?? model.bool(item, "isEnabled") },
                                set: { enabled in
                                    pendingEnabled[extensionID] = enabled
                                    model.perform("pi_extension_enabled", ["id": extensionID, "enabled": enabled])
                                }
                            )).labelsHidden().disabled(!operation.isEmpty)
                        }
                        if !model.string(item, "description").isEmpty { Text(model.string(item, "description")).font(.caption).foregroundStyle(.secondary) }
                        Text(resources(item)).font(.caption).foregroundStyle(.secondary)
                        HStack {
                            if model.string(item, "kind") == "package" {
                                Button { model.perform("pi_extension_update", ["id": model.string(item, "id")]) } label: { Label(model.text("Update", "更新"), systemImage: "arrow.clockwise") }
                            }
                            Spacer()
                            Button(role: .destructive) { model.perform("pi_extension_remove", ["id": model.string(item, "id")]) } label: { Label(model.text("Remove", "移除"), systemImage: "trash") }
                        }.disabled(!operation.isEmpty)
                    }
                }
            } else {
                if catalog.isEmpty && catalogError.isEmpty {
                    HStack { Spacer(); ProgressView(); Text(model.text("Loading extensions...", "正在加载 Extensions...")); Spacer() }
                } else if !catalogError.isEmpty && catalog.isEmpty {
                    Section {
                        Text(catalogError).foregroundStyle(.secondary)
                        Button(model.text("Retry", "重试")) { model.perform("pi_extensions_discover") }
                    }
                } else if filteredCatalog.isEmpty {
                    ContentUnavailableView(model.text("No extensions found", "未找到 Extension"), systemImage: "magnifyingglass")
                } else {
                    ForEach(Array(filteredCatalog.prefix(40)), id: \.nativeID) { item in
                        NavigationLink {
                            NativePiPackageDetailsView(model: model, entry: item)
                        } label: {
                            VStack(alignment: .leading, spacing: 5) {
                                Text(model.string(item, "name"))
                                Text(model.string(item, "description")).font(.caption).foregroundStyle(.secondary).lineLimit(3)
                                HStack { Text(model.string(item, "author")); Spacer(); Text(downloads(item)) }.font(.caption2).foregroundStyle(.secondary)
                                if !model.string(item, "compatibilityIssue").isEmpty { Label(model.text("Compatibility warning", "兼容性警告"), systemImage: "exclamationmark.triangle").font(.caption).foregroundStyle(.orange) }
                            }
                        }
                    }
                }
            }
        }
        .searchable(text: $search)
        .navigationTitle(model.text("Pi Extensions", "Pi Extensions"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItemGroup(placement: .primaryAction) {
                Button { model.perform("pi_extension_import") } label: { Image(systemName: "square.and.arrow.down") }
                    .accessibilityLabel(model.text("Import Extension", "导入 Extension"))
                Button { model.perform("pi_extensions_refresh") } label: { Image(systemName: "arrow.clockwise") }
                    .accessibilityLabel(model.text("Refresh", "刷新"))
            }
        }
        .task(id: tab) {
            if tab == 1 && catalog.isEmpty && operation.isEmpty {
                model.perform("pi_extensions_discover")
            }
        }
        .onReceive(model.$snapshot) { snapshot in
            let state = snapshot["piExtensions"] as? [String: Any] ?? [:]
            if model.string(state, "operation").isEmpty {
                pendingEnabled.removeAll()
            }
        }
    }

    private var installed: [[String: Any]] { model.piExtensions["installed"] as? [[String: Any]] ?? [] }
    private var catalog: [[String: Any]] { model.piExtensions["catalog"] as? [[String: Any]] ?? [] }
    private var operation: String { model.string(model.piExtensions, "operation") }
    private var catalogError: String { model.string(model.piExtensions, "catalogError") }
    private var filteredCatalog: [[String: Any]] {
        let query = search.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !query.isEmpty else { return catalog }
        return catalog.filter { item in
            ["name", "description", "author", "source"].contains { key in
                model.string(item, key).localizedCaseInsensitiveContains(query)
            }
        }
    }
    @ViewBuilder private var statusSection: some View {
        if !operation.isEmpty { Section { NativeExtensionProgressView(model: model) } }
        if tab == 0 && !model.string(model.piExtensions, "installedError").isEmpty { Section { Text(model.string(model.piExtensions, "installedError")).foregroundStyle(.red) } }
        else if !model.string(model.piExtensions, "error").isEmpty { Section { Text(model.string(model.piExtensions, "error")).foregroundStyle(.red) } }
        else if !model.string(model.piExtensions, "message").isEmpty { Section { Text(model.string(model.piExtensions, "message")).foregroundStyle(.secondary) } }
    }
    private func resources(_ item: [String: Any]) -> String {
        [model.text("\(model.int(item, "extensionCount")) extensions", "\(model.int(item, "extensionCount")) 个 Extension", "\(model.int(item, "extensionCount")) افزونه", "Расширения: \(model.int(item, "extensionCount"))"),
         model.text("\(model.int(item, "skillCount")) skills", "\(model.int(item, "skillCount")) 个 Skill", "\(model.int(item, "skillCount")) مهارت", "Навыки: \(model.int(item, "skillCount"))"),
         model.text("\(model.int(item, "promptCount")) prompts", "\(model.int(item, "promptCount")) 个 Prompt", "\(model.int(item, "promptCount")) پرامپت", "Запросы: \(model.int(item, "promptCount"))")].joined(separator: " · ")
    }
    private func downloads(_ item: [String: Any]) -> String {
        let value = (item["monthlyDownloads"] as? NSNumber)?.int64Value ?? 0
        return model.text("\(value) monthly", "每月 \(value) 次", "ماهانه \(value)", "За месяц: \(value)")
    }
}

private struct NativeExtensionProgressView: View {
    @ObservedObject var model: NativeSettingsModel
    @State private var startedAt = Date()

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                ProgressView()
                Text(phaseLabel)
            }
            TimelineView(.periodic(from: startedAt, by: 1)) { context in
                let seconds = max(0, Int(context.date.timeIntervalSince(startedAt)))
                Text(model.text(
                    "Elapsed: \(seconds) s. Large packages may take several minutes.",
                    "已用时 \(seconds) 秒。较大的软件包可能需要几分钟。",
                    "زمان سپری‌شده: \(seconds) ثانیه. بسته‌های بزرگ ممکن است چند دقیقه طول بکشند.",
                    "Прошло: \(seconds) с. Установка больших пакетов может занять несколько минут."
                )).font(.caption).foregroundStyle(.secondary)
            }
        }
    }

    private var phaseLabel: String {
        switch model.string(model.piExtensions, "operationPhase") {
        case "installing": model.text("Downloading package and installing dependencies…", "正在下载软件包并安装依赖…", "دریافت بسته و نصب وابستگی‌ها…", "Загрузка пакета и установка зависимостей…")
        case "saving": model.text("Saving installed package…", "正在保存已安装软件包…", "ذخیره بسته نصب‌شده…", "Сохранение установленного пакета…")
        case "reloading": model.text("Reloading extensions…", "正在重新加载扩展…", "بارگذاری مجدد افزونه‌ها…", "Перезагрузка расширений…")
        case "refreshing": model.text("Refreshing installed extensions…", "正在刷新已安装扩展…", "به‌روزرسانی فهرست افزونه‌ها…", "Обновление списка расширений…")
        default: model.text("Preparing extension runtime…", "正在准备扩展运行环境…", "آماده‌سازی محیط افزونه…", "Подготовка среды расширений…")
        }
    }
}

private struct NativePiPackageDetailsView: View {
    @ObservedObject var model: NativeSettingsModel
    let entry: [String: Any]
    @State private var didRequestDetails = false
    @State private var requestPending = false

    var body: some View {
        List {
            Section {
                Text(model.string(entry, "name"))
                    .font(.title3.weight(.semibold))
                if !summaryDescription.isEmpty {
                    Text(summaryDescription).foregroundStyle(.secondary)
                }
                LabeledContent(model.text("Source", "来源"), value: model.string(entry, "source"))
                if !model.string(entry, "author").isEmpty {
                    LabeledContent(model.text("Author", "作者"), value: model.string(entry, "author"))
                }
                if !compatibilityIssue.isEmpty {
                    Label(compatibilityMessage, systemImage: "exclamationmark.triangle")
                        .foregroundStyle(.orange)
                }
            }

            if isLoading {
                Section {
                    HStack {
                        Spacer()
                        ProgressView()
                        Text(model.text("Loading package...", "正在加载软件包..."))
                        Spacer()
                    }
                }
            } else if details.isEmpty {
                Section {
                    ContentUnavailableView(
                        model.text("Package details unavailable", "无法获取软件包详情"),
                        systemImage: "doc.text.magnifyingglass",
                        description: Text(detailsError)
                    )
                    Button(model.text("Retry", "重试"), action: requestDetails)
                }
            } else {
                Section(model.text("Package Information", "软件包信息")) {
                    detail(model.text("Version", "版本"), "version")
                    detail(model.text("Published", "发布时间"), "published")
                    detail(model.text("Downloads", "下载量"), "downloads")
                    detail(model.text("Author", "作者"), "author")
                    detail(model.text("License", "许可证"), "license")
                    detail(model.text("Types", "类型"), value: detailTypes)
                    detail(model.text("Size", "大小"), "size")
                    detail(model.text("Dependencies", "依赖"), "dependencies")
                }
                Section {
                    if isInstalling { NativeExtensionProgressView(model: model) }
                    if !model.string(model.piExtensions, "error").isEmpty {
                        Text(model.string(model.piExtensions, "error")).foregroundStyle(.red)
                    } else if !model.string(model.piExtensions, "message").isEmpty {
                        Text(model.string(model.piExtensions, "message")).foregroundStyle(.secondary)
                    }
                    Button { model.perform("pi_extension_install", ["source": model.string(entry, "source")]) } label: {
                        if isInstalling {
                            HStack { ProgressView(); Text(model.text("Installing...", "正在安装...")) }
                        } else {
                            Label(installed ? model.text("Reinstall", "重新安装") : model.text("Install", "安装"), systemImage: "square.and.arrow.down")
                        }
                    }
                    .disabled(!model.string(model.piExtensions, "operation").isEmpty)
                    if let url = URL(string: model.string(details, "npmUrl")), !url.absoluteString.isEmpty { Link("npm", destination: url) }
                    if let url = URL(string: model.string(details, "repositoryUrl")), !url.absoluteString.isEmpty { Link(model.text("Repository", "代码仓库"), destination: url) }
                }
                if !model.string(details, "readmeMarkdown").isEmpty {
                    Section("README") {
                        NativeMarkdownView(markdown: model.string(details, "readmeMarkdown"))
                            .textSelection(.enabled)
                    }
                }
            }
        }
        .navigationTitle(model.string(entry, "name"))
        .navigationBarTitleDisplayMode(.inline)
        .task { requestDetails() }
        .onReceive(model.$snapshot) { snapshot in
            guard didRequestDetails else { return }
            let state = snapshot["piExtensions"] as? [String: Any] ?? [:]
            let operation = model.string(state, "operation")
            let response = state["details"] as? [String: Any] ?? [:]
            let matches = model.string(response, "source") == model.string(entry, "source")
            if operation != "details" && (matches || !model.string(state, "error").isEmpty) {
                requestPending = false
            }
        }
    }

    private var details: [String: Any] {
        let value = model.piExtensions["details"] as? [String: Any] ?? [:]
        return model.string(value, "source") == model.string(entry, "source") ? value : [:]
    }
    private var installed: Bool { (model.piExtensions["installed"] as? [[String: Any]] ?? []).contains { model.string($0, "source") == model.string(entry, "source") } }
    private var isLoading: Bool {
        !didRequestDetails || requestPending || model.string(model.piExtensions, "operation") == "details"
    }
    private var isInstalling: Bool { model.string(model.piExtensions, "operation") == "install" }
    private var detailsError: String {
        model.string(model.piExtensions, "error").isEmpty
            ? model.text("Check your connection and try again.", "请检查网络连接后重试。")
            : model.string(model.piExtensions, "error")
    }
    private var summaryDescription: String {
        model.string(details, "description", fallback: model.string(entry, "description"))
    }
    private var compatibilityIssue: String {
        model.string(details, "compatibilityIssue", fallback: model.string(entry, "compatibilityIssue"))
    }
    private var compatibilityMessage: String {
        switch compatibilityIssue {
        case "interactiveui", "interactive_ui": model.text("This extension requires interactive terminal UI features.", "此 Extension 依赖交互式终端 UI。")
        case "theme": model.text("Theme extensions are not supported here.", "此处不支持主题 Extension。")
        case "prompt": model.text("Prompt extensions may not work in this environment.", "提示词 Extension 可能无法在此环境中工作。")
        default: model.text("This extension may not be compatible with the current platform.", "此 Extension 可能与当前平台不兼容。")
        }
    }
    private var detailTypes: String {
        (details["types"] as? [String] ?? []).joined(separator: ", ")
    }

    private func requestDetails() {
        didRequestDetails = true
        requestPending = true
        model.perform("pi_extension_details", ["source": model.string(entry, "source")])
    }

    @ViewBuilder private func detail(_ label: String, _ key: String) -> some View {
        detail(label, value: model.string(details, key))
    }

    @ViewBuilder private func detail(_ label: String, value: String) -> some View {
        if !value.isEmpty { LabeledContent(label, value: value) }
    }
}

private struct NativeMarkdownView: View {
    let markdown: String

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            ForEach(Array(blocks.enumerated()), id: \.offset) { _, block in
                blockView(block)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder
    private func blockView(_ block: Block) -> some View {
        switch block {
        case let .heading(level, text):
            inlineText(text)
                .font(headingFont(level))
                .fontWeight(.semibold)
        case let .paragraph(text):
            inlineText(text).font(.body)
        case let .bullet(text):
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text("\u{2022}")
                inlineText(text).frame(maxWidth: .infinity, alignment: .leading)
            }
        case let .numbered(number, text):
            HStack(alignment: .firstTextBaseline, spacing: 8) {
                Text("\(number).")
                inlineText(text).frame(maxWidth: .infinity, alignment: .leading)
            }
        case let .quote(text):
            HStack(alignment: .top, spacing: 10) {
                Rectangle().fill(.tint).frame(width: 3)
                inlineText(text).foregroundStyle(.secondary)
            }
        case let .code(text):
            ScrollView(.horizontal) {
                Text(text)
                    .font(.system(.callout, design: .monospaced))
                    .fixedSize(horizontal: true, vertical: false)
                    .padding(12)
            }
            .background(Color(uiColor: .tertiarySystemGroupedBackground))
            .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
        case let .image(url, description):
            AsyncImage(url: url) { phase in
                switch phase {
                case let .success(image): image.resizable().scaledToFit()
                case .failure: Label(description, systemImage: "photo.badge.exclamationmark").foregroundStyle(.secondary)
                default: ProgressView().frame(maxWidth: .infinity)
                }
            }
            .frame(maxWidth: .infinity)
        case .rule:
            Divider()
        }
    }

    private func inlineText(_ source: String) -> Text {
        let options = AttributedString.MarkdownParsingOptions(interpretedSyntax: .inlineOnlyPreservingWhitespace)
        return (try? AttributedString(markdown: source, options: options)).map(Text.init) ?? Text(source)
    }

    private func headingFont(_ level: Int) -> Font {
        switch level {
        case 1: .title2
        case 2: .title3
        default: .headline
        }
    }

    private var blocks: [Block] { Block.parse(markdown) }

    private enum Block {
        case heading(Int, String)
        case paragraph(String)
        case bullet(String)
        case numbered(Int, String)
        case quote(String)
        case code(String)
        case image(URL, String)
        case rule

        static func parse(_ markdown: String) -> [Block] {
            let lines = markdown.replacingOccurrences(of: "\r\n", with: "\n").components(separatedBy: "\n")
            var result: [Block] = []
            var paragraph: [String] = []
            var code: [String] = []
            var insideCode = false

            func flushParagraph() {
                guard !paragraph.isEmpty else { return }
                result.append(.paragraph(paragraph.joined(separator: " ")))
                paragraph.removeAll()
            }

            for line in lines {
                let trimmed = line.trimmingCharacters(in: .whitespaces)
                if trimmed.hasPrefix("```") {
                    flushParagraph()
                    if insideCode {
                        result.append(.code(code.joined(separator: "\n")))
                        code.removeAll()
                    }
                    insideCode.toggle()
                    continue
                }
                if insideCode {
                    code.append(line)
                    continue
                }
                if trimmed.isEmpty {
                    flushParagraph()
                    continue
                }
                if let image = markdownImage(trimmed) {
                    flushParagraph()
                    result.append(.image(image.url, image.description))
                    continue
                }
                let headingLevel = trimmed.prefix { $0 == "#" }.count
                if (1...6).contains(headingLevel), trimmed.dropFirst(headingLevel).first == " " {
                    flushParagraph()
                    result.append(.heading(headingLevel, String(trimmed.dropFirst(headingLevel + 1))))
                } else if trimmed == "---" || trimmed == "***" || trimmed == "___" {
                    flushParagraph()
                    result.append(.rule)
                } else if ["- ", "* ", "+ "].contains(where: trimmed.hasPrefix) {
                    flushParagraph()
                    result.append(.bullet(String(trimmed.dropFirst(2))))
                } else if let numbered = numberedItem(trimmed) {
                    flushParagraph()
                    result.append(.numbered(numbered.number, numbered.text))
                } else if trimmed.hasPrefix("> ") {
                    flushParagraph()
                    result.append(.quote(String(trimmed.dropFirst(2))))
                } else {
                    paragraph.append(trimmed)
                }
            }
            flushParagraph()
            if !code.isEmpty { result.append(.code(code.joined(separator: "\n"))) }
            return result
        }

        private static func numberedItem(_ line: String) -> (number: Int, text: String)? {
            guard let marker = line.firstIndex(of: "."), marker < line.endIndex else { return nil }
            let numberText = String(line[..<marker])
            let contentStart = line.index(after: marker)
            guard let number = Int(numberText), contentStart < line.endIndex, line[contentStart] == " " else { return nil }
            return (number, String(line[line.index(after: contentStart)...]))
        }

        private static func markdownImage(_ line: String) -> (url: URL, description: String)? {
            guard line.hasPrefix("!["), let separator = line.range(of: "](") , line.hasSuffix(")") else { return nil }
            let description = String(line[line.index(line.startIndex, offsetBy: 2)..<separator.lowerBound])
            let urlText = String(line[separator.upperBound..<line.index(before: line.endIndex)])
            guard let url = URL(string: urlText) else { return nil }
            return (url, description)
        }
    }
}
