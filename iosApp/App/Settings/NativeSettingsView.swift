import AetherShared
import Charts
import Foundation
import SwiftUI
import UIKit

@MainActor
final class NativeSettingsModel: NSObject, ObservableObject, @preconcurrency IosNativeSettingsListener {
    @Published var snapshot: [String: Any] = [:]
    @Published var isPresented = false

    override init() {
        super.init()
        IosNativeSettingsHost.shared.setListener(listener: self)
    }

    deinit {
        IosNativeSettingsHost.shared.setListener(listener: nil)
    }

    func onPresentSettings() {
        DispatchQueue.main.async { [weak self] in self?.isPresented = true }
    }

    func onSnapshotChanged(snapshotJson: String) {
        guard
            let data = snapshotJson.data(using: .utf8),
            let value = try? JSONSerialization.jsonObject(with: data) as? [String: Any]
        else { return }
        DispatchQueue.main.async { [weak self] in self?.snapshot = value }
    }

    var settings: [String: Any] { snapshot["settings"] as? [String: Any] ?? [:] }
    var providers: [[String: Any]] { snapshot["providers"] as? [[String: Any]] ?? [] }
    var providerCatalog: [[String: Any]] { snapshot["providerCatalog"] as? [[String: Any]] ?? [] }
    var modelOptions: [[String: Any]] { snapshot["modelOptions"] as? [[String: Any]] ?? [] }
    var providerAuth: [String: Any] { snapshot["providerAuth"] as? [String: Any] ?? [:] }
    var skills: [[String: Any]] { snapshot["skills"] as? [[String: Any]] ?? [] }
    var extensionSettings: [[String: Any]] { snapshot["extensionSettings"] as? [[String: Any]] ?? [] }
    var capabilities: [String: Any] { snapshot["capabilities"] as? [String: Any] ?? [:] }
    var statistics: [String: Any] { snapshot["statistics"] as? [String: Any] ?? [:] }
    var piExtensions: [String: Any] { snapshot["piExtensions"] as? [String: Any] ?? [:] }
    var alpine: [String: Any] { snapshot["alpine"] as? [String: Any] ?? [:] }

    var language: String { string(settings, "language", fallback: "en") }
    var themeMode: String { string(settings, "themeMode", fallback: "system") }

    func text(_ english: String, _ chinese: String, _ persian: String? = nil, _ russian: String? = nil) -> String {
        switch language {
        case "zh-CN": chinese
        case "fa": persian ?? nativeSettingsTranslation(english, language: language) ?? english
        case "ru": russian ?? nativeSettingsTranslation(english, language: language) ?? english
        default: english
        }
    }

    func settingString(_ key: String, fallback: String = "") -> String {
        string(settings, key, fallback: fallback)
    }

    func settingBool(_ key: String, fallback: Bool = false) -> Bool {
        bool(settings, key, fallback: fallback)
    }

    func settingInt(_ key: String, fallback: Int = 0) -> Int {
        int(settings, key, fallback: fallback)
    }

    func patch(_ values: [String: Any]) {
        var updatedValues = values
        let titleKey = settingString("defaultTitleModelKey")
        let namingKey = settingString("defaultNamingModelKey")
        if titleKey.isEmpty, namingKey.isEmpty {
            if let selectedTitle = values["defaultTitleModelKey"] as? String,
               !selectedTitle.isEmpty, selectedTitle != "__none__" {
                updatedValues["defaultNamingModelKey"] = selectedTitle
            } else if let selectedNaming = values["defaultNamingModelKey"] as? String,
                      !selectedNaming.isEmpty, selectedNaming != "__none__" {
                updatedValues["defaultTitleModelKey"] = selectedNaming
            }
        }
        perform("update_settings", updatedValues)
    }

    func perform(_ command: String, _ payload: [String: Any] = [:]) {
        guard
            JSONSerialization.isValidJSONObject(payload),
            let data = try? JSONSerialization.data(withJSONObject: payload),
            let json = String(data: data, encoding: .utf8)
        else { return }
        IosNativeSettingsHost.shared.perform(command: command, payloadJson: json)
    }

    func string(_ object: [String: Any], _ key: String, fallback: String = "") -> String {
        object[key] as? String ?? fallback
    }

    func bool(_ object: [String: Any], _ key: String, fallback: Bool = false) -> Bool {
        object[key] as? Bool ?? (object[key] as? NSNumber)?.boolValue ?? fallback
    }

    func int(_ object: [String: Any], _ key: String, fallback: Int = 0) -> Int {
        object[key] as? Int ?? (object[key] as? NSNumber)?.intValue ?? fallback
    }
}

struct NativeSettingsView: View {
    @ObservedObject var model: NativeSettingsModel
    var usesDuoLayout = false
    @Environment(\.dismiss) private var dismiss
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    @State private var selection: SettingsPage? = .providers

    private enum SettingsPage: Hashable {
        case general, providers, personalization, reliability, skills, extensions
        case alpine, statistics, developer, about
        case extensionPage(String)
    }

    var body: some View {
        Group {
            if usesDuoLayout {
                NavigationSplitView {
                    settingsList
                        .navigationSplitViewColumnWidth(min: 260, ideal: 320, max: 360)
                } detail: {
                    NavigationStack {
                        if let selection {
                            settingsDestination(selection)
                                .toolbar {
                                    if horizontalSizeClass == .compact {
                                        ToolbarItem(placement: .bottomBar) {
                                            Button(model.text("Done", "完成")) { dismiss() }
                                        }
                                    }
                                }
                        }
                    }
                    .id(selection)
                }
                .navigationSplitViewStyle(.balanced)
            } else {
                NavigationStack { settingsList }
            }
        }
        .preferredColorScheme(preferredColorScheme)
        .environment(\.layoutDirection, model.language == "fa" ? .rightToLeft : .leftToRight)
    }

    private var settingsList: some View {
        List(selection: usesDuoLayout ? $selection : .constant(nil)) {
            Section {
                settingsLink(.general, "sparkles", model.text("General Settings", "通用设置"), generalSummary)
            }
            Section {
                settingsLink(.providers, "cloud", model.text("Model Providers", "模型提供商"), providerSummary)
                settingsLink(.personalization, "person", model.text("Personalization", "个性化"), personalizationSummary)
                settingsLink(.reliability, "arrow.clockwise", model.text("Reliability", "可靠性"), reliabilitySummary)
            }
            if !model.extensionSettings.isEmpty {
                Section {
                    ForEach(model.extensionSettings, id: \.nativeID) { page in
                        settingsLink(
                            .extensionPage(page.nativeID),
                            nativeSymbol(model.string(page, "icon"), fallback: "puzzlepiece.extension"),
                            model.string(page, "title"),
                            model.string(page, "subtitle", fallback: model.string(page, "extensionName"))
                        )
                    }
                }
            }
            Section {
                settingsLink(.skills, "puzzlepiece", model.text("Agent Skills", "Agent Skills"), "\(model.skills.count)")
                settingsLink(.extensions, "shippingbox", model.text("Pi Extensions", "Pi Extensions"), extensionSummary)
                settingsLink(.alpine, "terminal", "Alpine", alpineSummary)
            }
            Section {
                settingsLink(.statistics, "chart.bar", model.text("Usage Statistics", "使用统计"), model.text("Token and session activity", "Token 与会话活动"))
            }
            Section {
                settingsLink(.developer, "hammer", model.text("Developer", "开发者"), model.text("Data and diagnostics", "数据与诊断"))
                settingsLink(.about, "info.circle", model.text("About", "关于"), model.text("Version ", "版本 ") + model.string(model.snapshot, "appVersion"))
            }
        }
        .navigationTitle(model.text("Settings", "设置"))
        .toolbar {
            ToolbarItem(placement: .confirmationAction) {
                Button(model.text("Done", "完成")) { dismiss() }
            }
        }
    }

    @ViewBuilder
    private func settingsDestination(_ page: SettingsPage) -> some View {
        switch page {
        case .general: NativeGeneralSettingsView(model: model)
        case .providers: NativeProviderListView(model: model)
        case .personalization: NativePersonalizationSettingsView(model: model)
        case .reliability: NativeReliabilitySettingsView(model: model)
        case .skills: NativeSkillsSettingsView(model: model)
        case .extensions: NativeExtensionsOverview(model: model)
        case .alpine: NativeAlpineSettingsView(model: model)
        case .statistics: NativeStatisticsView(model: model)
        case .developer: NativeDeveloperSettingsView(model: model)
        case .about: NativeAboutSettingsView(model: model)
        case .extensionPage(let id):
            if let page = model.extensionSettings.first(where: { $0.nativeID == id }) {
                NativeExtensionSettingsPage(model: model, page: page)
            }
        }
    }

    private var preferredColorScheme: ColorScheme? {
        switch model.themeMode {
        case "light": .light
        case "dark": .dark
        default: nil
        }
    }

    private var generalSummary: String {
        "\(languageName(model.language)) · \(themeName(model.themeMode))"
    }

    private var providerSummary: String {
        let enabled = model.providers.filter { model.bool($0, "isEnabled", fallback: true) }
        if enabled.count == 1 { return model.string(enabled[0], "name") }
        return model.text("\(enabled.count) enabled", "已启用 \(enabled.count) 个", "\(enabled.count) فعال", "Включено: \(enabled.count)")
    }

    private var personalizationSummary: String {
        let prompt = model.settingString("systemPrompt").trimmingCharacters(in: .whitespacesAndNewlines)
        return prompt.isEmpty ? model.text("Custom instructions", "自定义指令") : String(prompt.prefix(60))
    }

    private var reliabilitySummary: String {
        model.text(
            "Reconnect after \(model.settingInt("llmInactivityReconnectTimeoutSeconds", fallback: 360)) seconds",
            "闲置 \(model.settingInt("llmInactivityReconnectTimeoutSeconds", fallback: 360)) 秒后重连",
            "اتصال مجدد پس از \(model.settingInt("llmInactivityReconnectTimeoutSeconds", fallback: 360)) ثانیه",
            "Переподключение через \(model.settingInt("llmInactivityReconnectTimeoutSeconds", fallback: 360)) с"
        )
    }

    private var extensionSummary: String {
        let count = (model.piExtensions["installed"] as? [[String: Any]] ?? []).count
        return model.text("\(count) installed", "已安装 \(count) 个", "\(count) نصب‌شده", "Установлено: \(count)")
    }

    private var alpineSummary: String {
        model.settingBool("alpineSetupCompleted")
            ? model.text("Ready", "已就绪")
            : model.text("Setup required", "需要设置")
    }

    @ViewBuilder
    private func settingsLink(
        _ page: SettingsPage,
        _ icon: String,
        _ title: String,
        _ subtitle: String
    ) -> some View {
        if usesDuoLayout {
            NavigationLink(value: page) { settingsLabel(icon, title, subtitle) }
                .accessibilityElement(children: .combine)
                .accessibilityLabel("\(title), \(subtitle)")
        } else {
            NavigationLink { settingsDestination(page) } label: { settingsLabel(icon, title, subtitle) }
                .accessibilityElement(children: .combine)
                .accessibilityLabel("\(title), \(subtitle)")
        }
    }

    private func settingsLabel(_ icon: String, _ title: String, _ subtitle: String) -> some View {
        Label {
            VStack(alignment: .leading, spacing: 3) {
                Text(title)
                if !subtitle.isEmpty {
                    Text(subtitle).font(.caption).foregroundStyle(.secondary).lineLimit(2)
                }
            }
        } icon: {
            Image(systemName: icon).foregroundStyle(.tint).frame(width: 24)
        }
    }

    private func languageName(_ value: String) -> String {
        switch value {
        case "zh-CN": "简体中文"
        case "fa": "فارسی"
        case "ru": "Русский"
        default: "English"
        }
    }

    private func themeName(_ value: String) -> String {
        switch value {
        case "light": model.text("Light", "浅色")
        case "dark": model.text("Dark", "深色")
        default: model.text("System", "跟随系统")
        }
    }
}

private struct NativeGeneralSettingsView: View {
    @ObservedObject var model: NativeSettingsModel

    var body: some View {
        Form {
            Section {
                Picker(model.text("Language", "语言"), selection: languageBinding) {
                    Text("English").tag("en")
                    Text("简体中文").tag("zh-CN")
                    Text("فارسی").tag("fa")
                    Text("Русский").tag("ru")
                }
                .accessibilityLabel("\(languageLabel), Language")
            } header: {
                Text(model.text("Language", "语言"))
            } footer: {
                Text(model.text("Choose the language used throughout Aether.", "选择 Aether 使用的界面语言。"))
            }
            Section {
                Picker(model.text("Theme", "主题"), selection: themeBinding) {
                    Text(model.text("System", "跟随系统")).tag("system")
                    Text(model.text("Light", "浅色")).tag("light")
                    Text(model.text("Dark", "深色")).tag("dark")
                }
                .accessibilityLabel("\(themeLabel), Theme")
            } header: {
                Text(model.text("Theme", "主题"))
            } footer: {
                Text(model.text("Use the system appearance or choose a fixed theme.", "跟随系统外观，或选择固定主题。"))
            }
            Section {
                Toggle(
                    model.text("Show bottom session stats", "显示聊天底部数据"),
                    isOn: showChatSessionStatsBinding
                )
            } header: {
                Text(model.text("Chat", "聊天"))
            } footer: {
                Text(model.text(
                    "Show turns, tokens, cache hit rate, and context usage below the composer. Per-message statistics remain available.",
                    "在输入框下方显示轮次、token、缓存命中率和上下文占用。关闭后不影响消息下方的统计按钮。"
                ))
            }
        }
        .navigationTitle(model.text("General Settings", "通用设置"))
        .navigationBarTitleDisplayMode(.inline)
    }

    private var languageBinding: Binding<String> {
        Binding(get: { model.language }, set: { model.patch(["language": $0]) })
    }

    private var themeBinding: Binding<String> {
        Binding(get: { model.themeMode }, set: { model.patch(["themeMode": $0]) })
    }

    private var showChatSessionStatsBinding: Binding<Bool> {
        Binding(
            get: { model.settingBool("showChatSessionStats", fallback: true) },
            set: { model.patch(["showChatSessionStats": $0]) }
        )
    }

    private var languageLabel: String {
        switch model.language { case "zh-CN": "简体中文"; case "fa": "فارسی"; case "ru": "Русский"; default: "English" }
    }

    private var themeLabel: String {
        switch model.themeMode {
        case "light": "Light"
        case "dark": "Dark"
        default: "System"
        }
    }
}

private struct NativePersonalizationSettingsView: View {
    @ObservedObject var model: NativeSettingsModel
    @Environment(\.dismiss) private var dismiss
    @State private var prompt = ""
    @State private var didSave = false

    var body: some View {
        Form {
            Section {
                TextEditor(text: $prompt).frame(minHeight: 220)
            } header: {
                Text(model.text("Custom instructions", "自定义指令"))
            } footer: {
                Text(model.text("These instructions are included when Aether starts an agent turn.", "这些指令会在 Aether 开始 Agent 任务时加入上下文。"))
            }
        }
        .navigationTitle(model.text("Personalization", "个性化"))
        .navigationBarTitleDisplayMode(.inline)
        .onAppear { prompt = model.settingString("systemPrompt") }
        .onChange(of: prompt) { _, _ in didSave = false }
        .onDisappear { model.patch(["systemPrompt": prompt]) }
        .toolbar {
            ToolbarItem(placement: .confirmationAction) {
                Button(didSave ? model.text("Saved", "已保存", "ذخیره شد", "Сохранено") : model.text("Save", "保存")) {
                    model.patch(["systemPrompt": prompt])
                    didSave = true
                    UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
                    dismiss()
                }
            }
        }
    }
}

private struct NativeReliabilitySettingsView: View {
    @ObservedObject var model: NativeSettingsModel

    var body: some View {
        Form {
            if model.bool(model.capabilities, "persistentBackground") {
                Section(model.text("Multitasking", "多任务")) {
                    Toggle(model.text("Keep tasks running in background", "在后台继续运行任务"), isOn: boolBinding("keepTasksRunningInBackground"))
                    if model.bool(model.capabilities, "localNotifications") {
                        Toggle(model.text("Notify when tasks finish", "任务完成时通知"), isOn: boolBinding("notifyOnTaskCompletion"))
                    }
                }
            }
            Section(model.text("Reconnect", "重连")) {
                Stepper(value: intBinding("llmInactivityReconnectTimeoutSeconds", 30...3600), in: 30...3600, step: 30) {
                    LabeledContent(
                        model.text("Idle timeout", "闲置超时"),
                        value: model.text(
                            "\(model.settingInt("llmInactivityReconnectTimeoutSeconds", fallback: 360)) sec",
                            "\(model.settingInt("llmInactivityReconnectTimeoutSeconds", fallback: 360)) 秒",
                            "\(model.settingInt("llmInactivityReconnectTimeoutSeconds", fallback: 360)) ثانیه",
                            "\(model.settingInt("llmInactivityReconnectTimeoutSeconds", fallback: 360)) с"
                        )
                    )
                }
            }
        }
        .navigationTitle(model.text("Reliability", "可靠性"))
        .navigationBarTitleDisplayMode(.inline)
    }

    private func boolBinding(_ key: String) -> Binding<Bool> {
        Binding(get: { model.settingBool(key) }, set: { model.patch([key: $0]) })
    }

    private func intBinding(_ key: String, _ range: ClosedRange<Int>) -> Binding<Int> {
        Binding(
            get: { model.settingInt(key, fallback: range.lowerBound) },
            set: { model.patch([key: min(max($0, range.lowerBound), range.upperBound)]) }
        )
    }
}
