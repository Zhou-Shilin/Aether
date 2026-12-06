import AetherShared
import Charts
import Foundation
import SwiftUI
import UIKit
import UniformTypeIdentifiers
import QuickLook

struct NativeDeveloperSettingsView: View {
    @ObservedObject var model: NativeSettingsModel
    @State private var confirmExport = false
    @State private var confirmImport = false
    private var developerRoleFallbackProviders: [[String: Any]] {
        model.providers.filter { model.bool($0, "developerRoleUnsupported") }
    }
    var body: some View {
        Form {
            if !model.string(model.snapshot, "operationError").isEmpty {
                Section { Text(model.string(model.snapshot, "operationError")).foregroundStyle(.red) }
            } else if !model.string(model.snapshot, "operationMessage").isEmpty {
                Section { Text(model.string(model.snapshot, "operationMessage")).foregroundStyle(.secondary) }
            }
            Section {
                Button { confirmImport = true } label: { Label(model.text("Import app data", "导入应用数据"), systemImage: "square.and.arrow.down") }
                Button { confirmExport = true } label: { Label(model.text("Export app data", "导出应用数据"), systemImage: "square.and.arrow.up") }
            } header: {
                Text(model.text("App data", "应用数据"))
            } footer: {
                Text(model.text("Back up or restore settings, providers, skills, and conversations.", "备份或恢复设置、提供商、Skills 与对话。"))
            }
            Section(model.text("Setup previews", "设置预览")) {
                Button {
                    model.isPresented = false
                    model.perform("developer_replay_alpine")
                } label: { Label(model.text("Replay Alpine setup preview", "重放 Alpine 设置预览"), systemImage: "play") }
                Button {
                    model.isPresented = false
                    model.perform("developer_replay_follow_up")
                } label: { Label(model.text("Replay follow-up onboarding", "重放后续引导"), systemImage: "arrow.counterclockwise") }
            }
            Section {
                Button { model.perform("developer_export_logs") } label: { Label(model.text("Export logs", "导出日志"), systemImage: "doc.text") }
            } header: {
                Text(model.text("Diagnostics", "诊断"))
            } footer: {
                Text(model.text("The export redacts stored credentials and includes runtime diagnostics.", "导出内容会隐藏已存储的凭证，并包含运行时诊断信息。"))
            }
            if !developerRoleFallbackProviders.isEmpty {
                Section {
                    ForEach(developerRoleFallbackProviders, id: \.nativeID) { provider in
                        Toggle(
                            model.string(provider, "name"),
                            isOn: Binding(
                                get: { true },
                                set: { enabled in
                                    if !enabled {
                                        model.perform(
                                            "developer_clear_developer_role_fallback",
                                            ["providerConfigId": model.string(provider, "id")]
                                        )
                                    }
                                }
                            )
                        )
                    }
                } header: {
                    Text(model.text("Developer message fallbacks", "Developer 消息回退"))
                } footer: {
                    Text(model.text(
                        "These providers rejected the developer message role, so Aether uses system messages for them. Turn a provider off to try developer messages again.",
                        "这些提供商拒绝了 Developer 消息角色，因此 Aether 会对它们使用 System 消息。关闭提供商标记即可重新尝试 Developer 消息。"
                    ))
                }
            }
            Section(model.text("Command history", "命令历史")) {
                Toggle(model.text("Automatically clean old history", "自动清理旧历史"), isOn: Binding(
                    get: { model.settingBool("autoCleanOldCommandHistory", fallback: true) },
                    set: { model.patch(["autoCleanOldCommandHistory": $0]) }
                ))
                Stepper(value: Binding(
                    get: { model.settingInt("oldCommandHistoryRetentionHours", fallback: 6) },
                    set: { model.patch(["oldCommandHistoryRetentionHours": $0]) }
                ), in: 1...168) {
                    LabeledContent(
                        model.text("Retention", "保留时间"),
                        value: model.text(
                            "\(model.settingInt("oldCommandHistoryRetentionHours", fallback: 6)) hours",
                            "\(model.settingInt("oldCommandHistoryRetentionHours", fallback: 6)) 小时",
                            "\(model.settingInt("oldCommandHistoryRetentionHours", fallback: 6)) ساعت",
                            "\(model.settingInt("oldCommandHistoryRetentionHours", fallback: 6)) ч"
                        )
                    )
                }
            }
        }
        .navigationTitle(model.text("Developer", "开发者"))
        .navigationBarTitleDisplayMode(.inline)
        .task { model.perform("clear_operation_status") }
        .confirmationDialog(
            model.text("Import app data?", "导入应用数据？"),
            isPresented: $confirmImport,
            titleVisibility: .visible
        ) {
            Button(model.text("Choose backup", "选择备份")) { model.perform("developer_import_data") }
        } message: {
            Text(model.text("Existing local data will be replaced by the selected backup.", "现有本地数据将被所选备份替换。"))
        }
        .confirmationDialog(
            model.text("Export app data?", "导出应用数据？"),
            isPresented: $confirmExport,
            titleVisibility: .visible
        ) {
            Button(model.text("Export", "导出")) { model.perform("developer_export_data") }
        } message: {
            Text(model.text("The backup may contain conversation content and API credentials. Store it securely.", "备份可能包含对话内容和 API 凭证，请妥善保管。"))
        }
    }
}

struct NativeAboutSettingsView: View {
    @ObservedObject var model: NativeSettingsModel
    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                applicationIconView
                    .frame(width: 96, height: 96)
                    .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                    .padding(.top, 24)
                Text("Aether").font(.largeTitle.bold())
                Text(model.text("Release \(version)", "正式版 \(version)", "نسخه \(version)", "Версия \(version)"))
                    .font(.subheadline).foregroundStyle(.secondary)
                VStack(spacing: 0) {
                    aboutRow(model.text("Author", "作者"), "Zhou-Shilin")
                    Divider().padding(.leading, 16)
                    aboutRow(model.text("Version", "版本"), version)
                    Divider().padding(.leading, 16)
                    Link(destination: URL(string: "https://aether.baimoqilin.com")!) {
                        linkRow(model.text("Website", "网站"), "globe")
                    }
                    Divider().padding(.leading, 16)
                    Link(destination: URL(string: "https://github.com/Zhou-Shilin/Aether")!) {
                        linkRow("GitHub", "chevron.left.forwardslash.chevron.right")
                    }
                    Divider().padding(.leading, 16)
                    Link(destination: URL(string: "https://github.com/Zhou-Shilin/Aether/wiki/Privacy-Policy")!) {
                        linkRow(model.text("Privacy Policy", "隐私政策"), "hand.raised")
                    }
                }
                .background(
                    Color(uiColor: .secondarySystemGroupedBackground),
                    in: RoundedRectangle(cornerRadius: 12, style: .continuous)
                )
                Text("Copyright © Zhou-Shilin")
                    .font(.footnote).foregroundStyle(.tertiary).padding(.top, 4)
            }
            .padding(.horizontal, 20).padding(.bottom, 28)
        }
        .background(Color(uiColor: .systemGroupedBackground).ignoresSafeArea())
        .navigationTitle(model.text("About", "关于"))
        .navigationBarTitleDisplayMode(.inline)
    }
    private var version: String { model.string(model.snapshot, "appVersion") }
    @ViewBuilder private var applicationIconView: some View {
        if let icon = applicationIcon {
            Image(uiImage: icon).resizable().scaledToFit()
        } else {
            Image(systemName: "app.fill").resizable().scaledToFit().foregroundStyle(.tint)
        }
    }
    private var applicationIcon: UIImage? {
        let iconDictionaries = [
            Bundle.main.object(forInfoDictionaryKey: "CFBundleIcons") as? [String: Any],
            Bundle.main.object(forInfoDictionaryKey: "CFBundleIcons~ipad") as? [String: Any],
        ].compactMap { $0 }
        for icons in iconDictionaries {
            guard let primary = icons["CFBundlePrimaryIcon"] as? [String: Any],
                  let files = primary["CFBundleIconFiles"] as? [String] else { continue }
            for name in files.reversed() {
                if let image = UIImage(named: name) { return image }
                if let path = Bundle.main.path(forResource: name, ofType: "png"),
                   let image = UIImage(contentsOfFile: path) { return image }
            }
        }
        for path in Bundle.main.paths(forResourcesOfType: "png", inDirectory: nil)
        where URL(fileURLWithPath: path).lastPathComponent.hasPrefix("AppIcon") {
            if let image = UIImage(contentsOfFile: path) { return image }
        }
        return nil
    }
    private func aboutRow(_ label: String, _ value: String) -> some View {
        HStack { Text(label); Spacer(); Text(value).foregroundStyle(.secondary) }.padding(16)
    }
    private func linkRow(_ label: String, _ icon: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: icon).frame(width: 22).foregroundStyle(.tint)
            Text(label).foregroundStyle(.primary)
            Spacer()
            Image(systemName: "arrow.up.right").font(.caption).foregroundStyle(.tertiary)
        }.padding(16)
    }
}

struct NativeExtensionSettingsPage: View {
    @ObservedObject var model: NativeSettingsModel
    let page: [String: Any]

    var body: some View {
        Group {
            let categories = page["categories"] as? [[String: Any]] ?? []
            let visibleCategories = categories.filter { !model.bool($0, "hidden") }
            if categories.isEmpty {
                NativeExtensionForm(
                    model: model,
                    page: page,
                    sections: page["sections"] as? [[String: Any]] ?? [],
                    categories: categories
                )
            } else if !(page["sections"] as? [[String: Any]] ?? []).isEmpty {
                NativeExtensionForm(
                    model: model,
                    page: page,
                    sections: page["sections"] as? [[String: Any]] ?? [],
                    categories: categories,
                    showsCategoryNavigation: true
                )
            } else {
                List(visibleCategories, id: \.nativeID) { category in
                    NavigationLink {
                        NativeExtensionCategoryPage(model: model, page: page, category: category)
                    } label: {
                        VStack(alignment: .leading, spacing: 3) {
                            Text(model.string(category, "title"))
                            Text(model.string(category, "subtitle")).font(.caption).foregroundStyle(.secondary)
                        }
                    }
                }
            }
        }
        .navigationTitle(model.string(page, "title"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if let category = extensionCategory(page, id: model.string(page, "trailingCategory")) {
                ToolbarItem(placement: .primaryAction) {
                    NavigationLink {
                        NativeExtensionCategoryPage(model: model, page: page, category: category)
                    } label: {
                        Image(systemName: nativeSymbol(model.string(page, "trailingIcon"), fallback: "chevron.right"))
                    }
                }
            } else if !model.string(page, "trailingAction").isEmpty {
                ToolbarItem(placement: .primaryAction) {
                    Button {
                        model.perform("extension_action", [
                            "extension_id": model.string(page, "extensionId"),
                            "action": model.string(page, "trailingAction"),
                            "args": page["trailingArgs"] as? [String: Any] ?? [:],
                        ])
                    } label: { Image(systemName: nativeSymbol(model.string(page, "trailingIcon"), fallback: "checkmark")) }
                }
            }
        }
    }
}

private struct NativeExtensionCategoryPage: View {
    @ObservedObject var model: NativeSettingsModel
    let page: [String: Any]
    let category: [String: Any]

    var body: some View {
        NativeExtensionForm(
            model: model,
            page: page,
            sections: category["sections"] as? [[String: Any]] ?? [],
            categories: page["categories"] as? [[String: Any]] ?? []
        )
        .navigationTitle(model.string(category, "title"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            let trailingCategory = model.string(category, "trailingCategory")
            let trailingAction = model.string(category, "trailingAction")
            if let destination = extensionCategory(page, id: trailingCategory) {
                ToolbarItem(placement: .primaryAction) {
                    NavigationLink {
                        NativeExtensionCategoryPage(model: model, page: page, category: destination)
                    } label: {
                        Image(systemName: nativeSymbol(model.string(category, "trailingIcon"), fallback: "chevron.right"))
                    }
                }
            } else if !trailingAction.isEmpty {
                ToolbarItem(placement: .primaryAction) {
                    Button {
                        model.perform("extension_action", [
                            "extension_id": model.string(page, "extensionId"),
                            "action": trailingAction,
                            "args": category["trailingArgs"] as? [String: Any] ?? [:],
                        ])
                    } label: {
                        Image(systemName: nativeSymbol(model.string(category, "trailingIcon"), fallback: "checkmark"))
                    }
                }
            }
        }
    }
}

private struct NativeExtensionForm: View {
    @ObservedObject var model: NativeSettingsModel
    let page: [String: Any]
    let sections: [[String: Any]]
    let categories: [[String: Any]]
    var showsCategoryNavigation = false

    var body: some View {
        Form {
            ForEach(sections, id: \.nativeID) { section in
                Section {
                    ForEach(section["settings"] as? [[String: Any]] ?? [], id: \.nativeID) { setting in
                        NativeExtensionControl(
                            model: model,
                            page: page,
                            setting: setting,
                            categories: categories
                        )
                    }
                } header: {
                    Text(model.string(section, "title"))
                } footer: {
                    Text(model.string(section, "description"))
                }
            }
            if showsCategoryNavigation {
                Section {
                    ForEach(categories.filter { !model.bool($0, "hidden") }, id: \.nativeID) { category in
                        NavigationLink {
                            NativeExtensionCategoryPage(model: model, page: page, category: category)
                        } label: {
                            VStack(alignment: .leading, spacing: 3) {
                                Text(model.string(category, "title"))
                                let subtitle = model.string(category, "subtitle")
                                if !subtitle.isEmpty {
                                    Text(subtitle).font(.caption).foregroundStyle(.secondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private struct NativeExtensionControl: View {
    @ObservedObject var model: NativeSettingsModel
    let page: [String: Any]
    let setting: [String: Any]
    let categories: [[String: Any]]
    @State private var textValue = ""
    @State private var numberValue = 0.0

    var body: some View {
        let type = model.string(setting, "type", fallback: "text")
        switch type {
        case "toggle":
            Toggle(label, isOn: Binding(
                get: { model.bool(setting, "value") },
                set: { update($0) }
            ))
            .disabled(!model.bool(setting, "enabled", fallback: true))
        case "select", "dropdown":
            Picker(label, selection: Binding(
                get: { model.string(setting, "value") },
                set: { update($0) }
            )) {
                ForEach(options, id: \.nativeID) { option in
                    Text(model.string(option, "label", fallback: model.string(option, "value")))
                        .tag(model.string(option, "value"))
                }
            }
        case "segmented", "tab", "tabs":
            Picker(label, selection: Binding(
                get: { model.string(setting, "value") },
                set: { update($0) }
            )) {
                ForEach(options, id: \.nativeID) { option in
                    Text(model.string(option, "label", fallback: model.string(option, "value")))
                        .tag(model.string(option, "value"))
                }
            }.pickerStyle(.segmented)
        case "choice", "radio":
            Button {
                let selected = model.bool(setting, "selected") || model.bool(setting, "value")
                performAction(
                    setting,
                    fallback: "settings:\(model.string(page, "settingsId")):\(model.string(setting, "id"))",
                    fallbackArgs: ["setting": model.string(setting, "id"), "value": !selected]
                )
            } label: {
                HStack {
                    VStack(alignment: .leading, spacing: 3) {
                        Text(label).foregroundStyle(.primary)
                        if !subtitle.isEmpty { Text(subtitle).font(.caption).foregroundStyle(.secondary) }
                    }
                    Spacer()
                    if model.bool(setting, "selected") || model.bool(setting, "value") {
                        Image(systemName: "checkmark.circle.fill").foregroundStyle(.tint)
                    } else {
                        Image(systemName: "circle").foregroundStyle(.secondary)
                    }
                }
            }
            .disabled(!model.bool(setting, "enabled", fallback: true))
        case "slider":
            VStack(alignment: .leading) {
                LabeledContent(label, value: numberValue.formatted())
                Slider(value: $numberValue, in: minimum...maximum, step: step) { editing in
                    if !editing { update(numberValue) }
                }
            }
            .onAppear { numberValue = (setting["value"] as? NSNumber)?.doubleValue ?? minimum }
        case "button":
            categoryLinkOrButton(setting, label: label)
        case "link":
            if let category = category(for: setting) {
                NavigationLink(label) {
                    NativeExtensionCategoryPage(model: model, page: page, category: category)
                }
                .disabled(!model.bool(setting, "enabled", fallback: true))
            } else if let url = URL(string: model.string(setting, "url")), !model.string(setting, "url").isEmpty {
                Link(destination: url) { Label(label, systemImage: "link") }
                    .disabled(!model.bool(setting, "enabled", fallback: true))
            } else {
                Button(label) { action(setting) }
                    .disabled(!model.bool(setting, "enabled", fallback: true))
            }
        case "action-row", "chips":
            ForEach(setting["actions"] as? [[String: Any]] ?? [], id: \.nativeID) { item in
                categoryLinkOrButton(item, label: model.string(item, "label"))
            }
        case "item-card", "card":
            NativeExtensionItemCard(
                model: model,
                page: page,
                setting: setting,
                categories: categories
            )
        case "empty-state":
            VStack(alignment: .center, spacing: 10) {
                Image(systemName: nativeSymbol(model.string(setting, "icon"), fallback: "tray"))
                    .font(.title2)
                    .foregroundStyle(.secondary)
                if !label.isEmpty { Text(label).font(.headline) }
                if !subtitle.isEmpty {
                    Text(subtitle).font(.subheadline).foregroundStyle(.secondary).multilineTextAlignment(.center)
                }
                categoryLinkOrButton(
                    setting,
                    label: model.string(setting, "buttonLabel", fallback: model.text("Add", "添加"))
                )
                .buttonStyle(.borderedProminent)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 12)
        case "detail-line", "key-value":
            LabeledContent(label, value: model.string(setting, "value", fallback: subtitle))
        case "result-card", "callout":
            VStack(alignment: .leading, spacing: 4) {
                if !label.isEmpty { Text(label).font(.headline) }
                Text(model.string(setting, "text", fallback: model.string(setting, "value"))).foregroundStyle(.secondary)
            }
        case "divider":
            Divider()
        case "spacer":
            Color.clear.frame(height: CGFloat(model.int(setting, "size", fallback: 8)))
        case "label", "pill", "badge":
            Text(label).foregroundStyle(.secondary)
        default:
            VStack(alignment: .leading, spacing: 6) {
                if type == "password" || model.bool(setting, "secret") {
                    SecureField(label, text: $textValue)
                } else if type == "textarea" || model.bool(setting, "multiline") {
                    Text(label).font(.caption).foregroundStyle(.secondary)
                    TextEditor(text: $textValue).frame(minHeight: 110)
                } else {
                    TextField(label, text: $textValue)
                        .keyboardType(type == "number" ? .numberPad : .default)
                }
                if !subtitle.isEmpty { Text(subtitle).font(.caption).foregroundStyle(.secondary) }
            }
            .onAppear { textValue = model.string(setting, "value") }
            .onDisappear { update(type == "number" ? (Double(textValue) ?? 0) : textValue) }
        }
    }

    private var label: String { model.string(setting, "label", fallback: model.string(setting, "title")) }
    private var subtitle: String { model.string(setting, "description", fallback: model.string(setting, "subtitle")) }
    private var options: [[String: Any]] { setting["options"] as? [[String: Any]] ?? [] }
    private var minimum: Double { (setting["min"] as? NSNumber)?.doubleValue ?? 0 }
    private var maximum: Double { max((setting["max"] as? NSNumber)?.doubleValue ?? 1, minimum + 0.0001) }
    private var step: Double { max((setting["step"] as? NSNumber)?.doubleValue ?? 0.01, 0.0001) }

    private func update(_ value: Any) {
        model.perform("extension_setting", [
            "extension_id": model.string(page, "extensionId"),
            "settings_id": model.string(page, "settingsId"),
            "setting_id": model.string(setting, "id"),
            "value": value,
        ])
    }

    private func action(_ item: [String: Any]) {
        performAction(
            item,
            fallback: "settings:\(model.string(page, "settingsId")):\(model.string(setting, "id"))"
        )
    }

    private func performAction(
        _ item: [String: Any],
        fallback: String,
        fallbackArgs: [String: Any] = [:]
    ) {
        model.perform("extension_action", [
            "extension_id": model.string(page, "extensionId"),
            "action": model.string(item, "action", fallback: fallback),
            "args": item["args"] as? [String: Any] ?? fallbackArgs,
        ])
    }

    private func category(for item: [String: Any]) -> [String: Any]? {
        extensionCategory(page, id: model.string(item, "category"))
    }

    @ViewBuilder
    private func categoryLinkOrButton(_ item: [String: Any], label: String) -> some View {
        if let category = category(for: item) {
            NavigationLink(label) {
                NativeExtensionCategoryPage(model: model, page: page, category: category)
            }
            .disabled(!model.bool(item, "enabled", fallback: true))
        } else {
            Button(label) { action(item) }
                .disabled(!model.bool(item, "enabled", fallback: true))
        }
    }
}

private struct NativeExtensionItemCard: View {
    @ObservedObject var model: NativeSettingsModel
    let page: [String: Any]
    let setting: [String: Any]
    let categories: [[String: Any]]
    @State private var expanded: Bool

    init(
        model: NativeSettingsModel,
        page: [String: Any],
        setting: [String: Any],
        categories: [[String: Any]]
    ) {
        self.model = model
        self.page = page
        self.setting = setting
        self.categories = categories
        _expanded = State(initialValue: model.bool(setting, "expanded"))
    }

    var body: some View {
        DisclosureGroup(isExpanded: $expanded) {
            if hasToggle {
                Toggle(model.text("Enabled", "已启用"), isOn: Binding(
                    get: { model.bool(setting, "checked", fallback: model.bool(setting, "value", fallback: true)) },
                    set: { enabled in
                        perform(
                            model.string(setting, "toggleAction", fallback: defaultAction),
                            ["setting": settingID, "value": enabled, "checked": enabled]
                        )
                    }
                ))
            }
            ForEach(setting["actions"] as? [[String: Any]] ?? [], id: \.nativeID) { item in
                actionLinkOrButton(item)
            }
            ForEach(setting["details"] as? [[String: Any]] ?? [], id: \.nativeID) { detail in
                LabeledContent(model.string(detail, "label"), value: model.string(detail, "value"))
            }
            let result = model.string(
                setting,
                "resultText",
                fallback: model.string(setting, "result", fallback: model.string(setting, "status"))
            )
            if !result.isEmpty {
                Text(result).font(.caption).foregroundStyle(.secondary).textSelection(.enabled)
            }
            ForEach(setting["settings"] as? [[String: Any]] ?? [], id: \.nativeID) { child in
                NativeExtensionControl(model: model, page: page, setting: child, categories: categories)
            }
        } label: {
            VStack(alignment: .leading, spacing: 3) {
                Text(model.string(setting, "title", fallback: model.string(setting, "label")))
                let subtitle = model.string(setting, "subtitle", fallback: model.string(setting, "tag"))
                if !subtitle.isEmpty { Text(subtitle).font(.caption).foregroundStyle(.secondary) }
                let pill = model.string(setting, "pill", fallback: model.string(setting, "badge"))
                if !pill.isEmpty { Text(pill).font(.caption2).foregroundStyle(.secondary) }
            }
        }
        .swipeActions {
            if !model.string(setting, "deleteAction").isEmpty {
                Button(role: .destructive) {
                    perform(
                        model.string(setting, "deleteAction"),
                        setting["deleteArgs"] as? [String: Any] ?? [:]
                    )
                } label: {
                    Label(model.text("Delete", "删除"), systemImage: "trash")
                }
            }
            if let category = extensionCategory(page, id: model.string(setting, "editCategory")) {
                NavigationLink {
                    NativeExtensionCategoryPage(model: model, page: page, category: category)
                } label: {
                    Label(model.text("Edit", "编辑"), systemImage: "pencil")
                }
                .tint(.blue)
            } else if !model.string(setting, "editAction").isEmpty {
                Button {
                    perform(
                        model.string(setting, "editAction"),
                        setting["editArgs"] as? [String: Any] ?? [:]
                    )
                } label: {
                    Label(model.text("Edit", "编辑"), systemImage: "pencil")
                }
                .tint(.blue)
            }
        }
    }

    private var settingID: String { model.string(setting, "id") }
    private var defaultAction: String { "settings:\(model.string(page, "settingsId")):\(settingID)" }
    private var hasToggle: Bool { setting["checked"] != nil || !model.string(setting, "toggleAction").isEmpty }

    @ViewBuilder
    private func actionLinkOrButton(_ item: [String: Any]) -> some View {
        let label = model.string(item, "label")
        if let category = extensionCategory(page, id: model.string(item, "category")) {
            NavigationLink(label) {
                NativeExtensionCategoryPage(model: model, page: page, category: category)
            }
            .disabled(!model.bool(item, "enabled", fallback: true))
        } else {
            Button(label) {
                perform(
                    model.string(item, "action"),
                    item["args"] as? [String: Any] ?? [:]
                )
            }
            .disabled(!model.bool(item, "enabled", fallback: true))
        }
    }

    private func perform(_ action: String, _ args: [String: Any]) {
        guard !action.isEmpty else { return }
        model.perform("extension_action", [
            "extension_id": model.string(page, "extensionId"),
            "action": action,
            "args": args,
        ])
    }
}

extension Dictionary where Key == String, Value == Any {
    var nativeID: String {
        (self["id"] as? String)
            ?? (self["value"] as? String)
            ?? (self["title"] as? String)
            ?? (self["label"] as? String)
            ?? ((try? JSONSerialization.data(withJSONObject: self, options: [.sortedKeys]))
                .flatMap { String(data: $0, encoding: .utf8) })
            ?? "item"
    }
}

func extensionCategory(_ page: [String: Any], id: String) -> [String: Any]? {
    guard !id.isEmpty else { return nil }
    return (page["categories"] as? [[String: Any]] ?? []).first {
        ($0["id"] as? String) == id
    }
}

func nativeSymbol(_ value: String, fallback: String) -> String {
    switch value.lowercased() {
    case "settings", "tune": "slider.horizontal.3"
    case "search", "globe", "public": "globe"
    case "key", "lock": "key"
    case "database", "storage": "externaldrive"
    case "terminal", "code": "terminal"
    case "refresh", "reload": "arrow.clockwise"
    case "add", "plus", "new": "plus"
    case "delete", "remove", "trash": "trash"
    case "edit": "pencil"
    case "check", "save", "done": "checkmark"
    default: fallback
    }
}
