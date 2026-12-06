import AetherShared
import Charts
import Foundation
import SwiftUI
import UIKit
import UniformTypeIdentifiers
import QuickLook

struct NativeProviderListView: View {
    @ObservedObject var model: NativeSettingsModel
    @State private var addingProvider = false

    var body: some View {
        List {
            Section {
                NavigationLink {
                    NativeDefaultModelsView(model: model)
                } label: {
                    Label(model.text("Default Models", "默认模型"), systemImage: "slider.horizontal.3")
                }
            }
            if model.providers.isEmpty {
                ContentUnavailableView(
                    model.text("No providers", "尚无提供商"),
                    systemImage: "cloud",
                    description: Text(model.text("Add a provider to choose models for Aether.", "添加提供商以便为 Aether 选择模型。"))
                )
            }
            ForEach(model.providers, id: \.nativeID) { provider in
                HStack(spacing: 12) {
                    NavigationLink {
                        NativeProviderEditor(model: model, provider: provider)
                    } label: {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(model.string(provider, "name", fallback: model.string(provider, "providerId")))
                            Text(modelSummary(provider)).font(.caption).foregroundStyle(.secondary)
                        }
                    }
                    Toggle("", isOn: Binding(
                        get: { model.bool(provider, "isEnabled", fallback: true) },
                        set: { model.perform("provider_enabled", ["id": model.string(provider, "id"), "enabled": $0]) }
                    )).labelsHidden()
                }
                .swipeActions { deleteButton(provider) }
            }
        }
        .navigationTitle(model.text("Model Providers", "模型提供商"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Button { addingProvider = true } label: { Image(systemName: "plus") }
                    .accessibilityLabel(model.text("Add provider", "添加提供商"))
            }
        }
        .sheet(isPresented: $addingProvider) {
            NavigationStack { NativeProviderEditor(model: model, provider: nil) }
        }
    }

    private func modelSummary(_ provider: [String: Any]) -> String {
        let available = Set(((provider["cachedModels"] as? [String]) ?? []) + ((provider["manualModelIds"] as? [String]) ?? []))
        let enabled = (provider["enabledModelIds"] as? [String] ?? []).filter(available.contains).count
        return model.text(
            "\(enabled) of \(available.count) models enabled",
            "已启用 \(enabled)/\(available.count) 个模型",
            "\(enabled) مدل از \(available.count) مدل فعال است",
            "Включено моделей: \(enabled) из \(available.count)"
        )
    }

    private func deleteButton(_ provider: [String: Any]) -> some View {
        Button(role: .destructive) {
            model.perform("provider_remove", ["id": model.string(provider, "id")])
        } label: { Label(model.text("Delete", "删除"), systemImage: "trash") }
    }
}

struct NativeDefaultModelsView: View {
    @ObservedObject var model: NativeSettingsModel
    private let rows = [
        ("defaultChatModelKey", "Chat", "对话", "chat"),
        ("defaultTitleModelKey", "Title generation", "标题生成", "title"),
        ("defaultSummarizingModelKey", "Summarizing", "总结", "summarizing"),
        ("defaultNamingModelKey", "Naming", "命名", "naming"),
        ("defaultCompactingModelKey", "Compacting", "上下文压缩", "compacting"),
    ]

    var body: some View {
        List(rows, id: \.0) { row in
            NavigationLink {
                NativeModelSelector(model: model, settingKey: row.0, title: model.text(row.1, row.2), purpose: row.3)
            } label: {
                LabeledContent(model.text(row.1, row.2), value: selectedLabel(row.0, row.3))
            }
        }
        .navigationTitle(model.text("Default Models", "默认模型"))
        .navigationBarTitleDisplayMode(.inline)
    }

    private func selectedLabel(_ key: String, _ purpose: String) -> String {
        let selected = model.settingString(key)
        if selected == "__none__" { return model.text("None", "无") }
        if selected.isEmpty {
            let automatic = model.snapshot["automaticModels"] as? [String: Any] ?? [:]
            let resolved = automatic[purpose == "summarizing" ? "title" : purpose] as? [String: Any] ?? [:]
            let label = model.string(resolved, "label")
            return label.isEmpty
                ? model.text("Automatic", "自动")
                : model.text("Automatic: \(label)", "自动：\(label)", "خودکار: \(label)", "Автоматически: \(label)")
        }
        return model.modelOptions.first { model.string($0, "key") == selected }.map { model.string($0, "fullLabel") }
            ?? model.text("Unavailable", "不可用")
    }
}

private struct NativeModelSelector: View {
    @ObservedObject var model: NativeSettingsModel
    let settingKey: String
    let title: String
    let purpose: String
    @State private var search = ""

    var body: some View {
        List {
            if purpose == "title" || purpose == "summarizing" || purpose == "naming" {
                Button { model.patch([settingKey: "__none__"]) } label: {
                    modelRow(model.text("None", "无"), subtitle: model.text("Do not summarize.", "不进行总结。"), key: "__none__")
                }
            }
            Button { model.patch([settingKey: ""]) } label: {
                modelRow(model.text("Automatic", "自动"), subtitle: automaticSubtitle, key: "")
            }
            ForEach(filtered, id: \.nativeID) { option in
                Button { model.patch([settingKey: model.string(option, "key")]) } label: {
                    modelRow(model.string(option, "fullLabel"), key: model.string(option, "key"))
                }
            }
        }
        .searchable(text: $search)
        .navigationTitle(title)
        .navigationBarTitleDisplayMode(.inline)
    }

    private var filtered: [[String: Any]] {
        let query = search.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !query.isEmpty else { return model.modelOptions }
        return model.modelOptions.filter { model.string($0, "fullLabel").localizedCaseInsensitiveContains(query) }
    }

    private var automaticSubtitle: String {
        guard purpose == "title" || purpose == "summarizing" || purpose == "naming" else { return "" }
        let automatic = model.snapshot["automaticModels"] as? [String: Any] ?? [:]
        let resolved = automatic[purpose == "summarizing" ? "title" : purpose] as? [String: Any] ?? [:]
        let label = model.string(resolved, "label")
        if !label.isEmpty { return label }
        let fallback = automatic["chat"] as? [String: Any] ?? [:]
        return model.string(fallback, "label")
    }

    private func modelRow(_ label: String, subtitle: String = "", key: String) -> some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text(label).foregroundStyle(.primary)
                if !subtitle.isEmpty {
                    Text(subtitle).font(.subheadline).foregroundStyle(.secondary)
                }
            }
            Spacer()
            if model.settingString(settingKey) == key { Image(systemName: "checkmark").foregroundStyle(.tint) }
        }
    }
}

struct NativeProviderPair: Identifiable {
    var id = UUID()
    var name: String
    var value: String
}

struct NativeProviderDraft {
    var id: String
    var providerId: String
    var name: String
    var piProviderId: String
    var authMethod: String
    var apiKey: String
    var oauthCredentialJson: String
    var environment: [NativeProviderPair]
    var baseURL: String
    var modelIDs: String
    var serviceTier: String
    var userAgent: String
    var headers: [NativeProviderPair]
    var compatibilityMode: Bool
    var cachedModels: [String]
    var enabledModels: Set<String>
    var isEnabled: Bool
    var createdAt: Int64

    var manualModels: [String] {
        Array(Set(modelIDs.split(whereSeparator: \.isNewline).map {
            $0.trimmingCharacters(in: .whitespacesAndNewlines)
        }.filter { !$0.isEmpty })).sorted()
    }

    var allModels: [String] { Array(Set(cachedModels + manualModels)).sorted() }

    mutating func applyFetchedModels(_ models: [String], error: String = "") {
        guard error.isEmpty || !models.isEmpty else { return }
        let previous = Set(allModels)
        cachedModels = Array(Set(models.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { !$0.isEmpty })).sorted()
        enabledModels.formUnion(Set(cachedModels).subtracting(previous))
        enabledModels.formIntersection(allModels)
    }

    static func availableProviderID(_ base: String, existing: Set<String>) -> String {
        var candidate = base
        var suffix = 2
        while existing.contains(candidate) {
            candidate = "\(base)_\(suffix)"
            suffix += 1
        }
        return candidate
    }
}

private struct NativeProviderEditor: View {
    @ObservedObject var model: NativeSettingsModel
    @Environment(\.dismiss) private var dismiss
    private let original: [String: Any]?
    @State private var draft: NativeProviderDraft
    @State private var showingPrompt = false
    @State private var openedAuthorizationURL = ""
    @State private var wizardStage = 0
    @State private var providerSearch = ""
    @State private var showAdvanced = false
    @State private var waitingForWizardModels = false
    @State private var wizardAuthMethod = "api_key"
    @State private var fetchRequestID = ""
    @State private var fetchError = ""
    @State private var authSessionID = ""
    @State private var appliedCredential = ""
    @State private var presentedPromptID = ""

    init(model: NativeSettingsModel, provider: [String: Any]?) {
        self.model = model
        original = provider
        let now = Int64(Date().timeIntervalSince1970 * 1_000)
        let defaultDefinition = model.providerCatalog.first { model.string($0, "id") == "openai" } ?? [:]
        let modelIDs = provider?["manualModelIds"] as? [String] ?? []
        _draft = State(initialValue: NativeProviderDraft(
            id: provider?["id"] as? String ?? UUID().uuidString.lowercased(),
            providerId: provider?["providerId"] as? String ?? "openai",
            name: provider?["name"] as? String ?? model.string(defaultDefinition, "displayName", fallback: "OpenAI"),
            piProviderId: provider?["piProviderId"] as? String ?? "openai",
            authMethod: provider?["authMethod"] as? String ?? "api_key",
            apiKey: provider?["apiKey"] as? String ?? "",
            oauthCredentialJson: provider?["oauthCredentialJson"] as? String ?? "",
            environment: Self.pairs(provider?["providerEnvironmentVariables"]),
            baseURL: provider?["baseUrl"] as? String ?? model.string(defaultDefinition, "defaultBaseUrl", fallback: "https://api.openai.com/v1"),
            modelIDs: modelIDs.joined(separator: "\n"),
            serviceTier: provider?["serviceTier"] as? String ?? "",
            userAgent: provider?["userAgent"] as? String ?? "Aether/1.0",
            headers: Self.pairs(provider?["customHeaders"]),
            compatibilityMode: provider?["compatibilityMode"] as? Bool ?? false,
            cachedModels: provider?["cachedModels"] as? [String] ?? [],
            enabledModels: Set(provider?["enabledModelIds"] as? [String] ?? modelIDs),
            isEnabled: provider?["isEnabled"] as? Bool ?? true,
            createdAt: (provider?["createdAtMillis"] as? NSNumber)?.int64Value ?? now
        ))
    }

    var body: some View {
        Group {
            if original == nil { wizard } else { editorForm }
        }
        .navigationTitle(original == nil ? model.text("Add Provider", "添加提供商") : model.text("Edit Provider", "编辑提供商"))
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if original == nil {
                ToolbarItem(placement: .cancellationAction) { Button(model.text("Cancel", "取消")) { dismiss() } }
            } else {
                ToolbarItem(placement: .confirmationAction) { Button(model.text("Save", "保存"), action: save).disabled(!isValid) }
            }
        }
        .onReceive(model.$snapshot.receive(on: RunLoop.main)) { snapshot in applyResults(snapshot) }
        .onChange(of: draft.authMethod) { _, _ in clearAuth() }
        .onChange(of: draft.modelIDs) { old, _ in
            let previous = Set(old.split(whereSeparator: \.isNewline).map { $0.trimmingCharacters(in: .whitespaces) })
            draft.enabledModels.formUnion(Set(manualModels).subtracting(previous))
            draft.enabledModels.formIntersection(allModels)
        }
        .onDisappear { clearAuth() }
        .sheet(isPresented: $showingPrompt) { NativeProviderAuthPromptView(model: model) }
    }

    private var editorForm: some View {
        Form {
            Section(model.text("Provider", "提供商")) {
                Picker(model.text("Type", "类型"), selection: $draft.piProviderId) {
                    ForEach(model.providerCatalog, id: \.nativeID) { item in
                        Text(model.string(item, "displayName")).tag(model.string(item, "id"))
                    }
                }
                .onChange(of: draft.piProviderId) { _, value in applyDefaults(value) }
                TextField(model.text("Name", "名称"), text: $draft.name)
                TextField(model.text("Provider ID", "提供商 ID"), text: $draft.providerId)
                    .textInputAutocapitalization(.never).autocorrectionDisabled()
                if !providerIDError.isEmpty { Text(providerIDError).font(.caption).foregroundStyle(.red) }
            }
            Section(model.text("Authentication", "认证")) {
                Picker(model.text("Method", "方式"), selection: $draft.authMethod) {
                    ForEach(authMethods, id: \.self) { method in Text(authLabel(method)).tag(method) }
                }
                if draft.authMethod == "api_key" {
                    apiKeyContent
                } else if draft.authMethod == "oauth" {
                    Text("\(model.string(definition, "displayName")) OAuth")
                        .font(.caption).foregroundStyle(.secondary)
                    Text(oauthConnectionStatus)
                        .foregroundStyle(model.string(relevantAuth, "errorMessage").isEmpty ? Color.primary : Color.red)
                    oauthDeviceCodeRow
                    oauthActionRows
                    if !draft.oauthCredentialJson.isEmpty {
                        wizardActionRow("trash", model.text("Disconnect", "断开连接"), destructive: true) {
                            draft.oauthCredentialJson = ""
                            clearAuth()
                        }
                    }
                } else {
                    Text(model.text("Credentials are read from the provider environment.", "凭证从提供商环境变量读取。"))
                        .font(.caption).foregroundStyle(.secondary)
                }
                authStatus
            }
            Section(model.text("Connection", "连接")) {
                TextField(model.text("Base URL", "基础 URL"), text: $draft.baseURL)
                    .textInputAutocapitalization(.never).keyboardType(.URL)
                TextField(model.text("Service tier (e.g. fast / ultrafast)", "速度档位（如 fast / ultrafast）"), text: $draft.serviceTier)
                    .textInputAutocapitalization(.never).autocorrectionDisabled()
                Text(model.text("Leave blank to use the provider default.", "留空使用提供商默认档位。"))
                    .font(.caption).foregroundStyle(.secondary)
                TextField(model.text("User agent", "User Agent"), text: $draft.userAgent)
                pairEditor(model.text("Custom headers", "自定义请求头"), pairs: $draft.headers)
                pairEditor(model.text("Environment variables", "环境变量"), pairs: $draft.environment)
            }
            if draft.piProviderId == "openai-compatible" {
                compatibilityModeToggle
            }
            Section(model.text("Models", "模型")) {
                VStack(alignment: .leading, spacing: 6) {
                    Text(model.text("Manual model IDs, one per line", "手动模型 ID，每行一个")).font(.caption).foregroundStyle(.secondary)
                    TextEditor(text: $draft.modelIDs).frame(minHeight: 80)
                        .textInputAutocapitalization(.never).autocorrectionDisabled()
                }
                Button { fetchModels() } label: {
                    if isFetching { ProgressView() } else { Label(model.text("Fetch models", "获取模型"), systemImage: "arrow.clockwise") }
                }.disabled(isFetching || !connectionIsValid)
                if !fetchError.isEmpty {
                    Text(fetchError).foregroundStyle(.red).font(.caption)
                }
                modelSelectionActions
                ForEach(allModels, id: \.self) { modelID in
                    Toggle(modelID, isOn: Binding(
                        get: { draft.enabledModels.contains(modelID) },
                        set: { enabled in if enabled { draft.enabledModels.insert(modelID) } else { draft.enabledModels.remove(modelID) } }
                    ))
                }
            }
        }
    }

    private var wizard: some View {
        Group {
            switch wizardStage {
            case 0: authenticationChoices
            case 1: providerChoices
            case 2: credentialsStep
            default: modelsStep
            }
        }
        .background(Color(uiColor: .systemGroupedBackground).ignoresSafeArea())
    }

    private var authenticationChoices: some View {
        List {
            Section {
                wizardChoice("checkmark.shield", model.text("Subscription", "订阅账号"), model.text("Sign in with an account or subscription.", "使用账号或订阅登录。")) { selectAuth("oauth") }
                wizardChoice("key", model.text("API key", "API 密钥"), model.text("Use a provider-issued API key.", "使用提供商签发的 API 密钥。")) { selectAuth("api_key") }
                wizardChoice("cloud", model.text("Environment", "环境"), model.text("Use credentials already available in the runtime.", "使用运行环境中已有的凭证。")) { selectAuth("ambient") }
            } header: { wizardHeader(0) }
        }
        .listStyle(.insetGrouped)
    }

    private var providerChoices: some View {
        List {
            Section {
                HStack(spacing: 10) {
                    Image(systemName: "magnifyingglass").foregroundStyle(.secondary)
                    TextField(model.text("Search providers", "搜索提供商"), text: $providerSearch)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                }
                ForEach(filteredProviders, id: \.nativeID) { item in
                    wizardChoice(
                        "cloud",
                        model.string(item, "displayName"),
                        model.string(item, "category")
                    ) {
                        draft.piProviderId = model.string(item, "id")
                        applyDefaults(draft.piProviderId)
                        draft.authMethod = wizardAuthMethod
                        navigateWizard(to: 2)
                    }
                }
                if filteredProviders.isEmpty {
                    Text(model.text("No providers found", "未找到提供商", "ارائه‌دهنده‌ای یافت نشد"))
                        .foregroundStyle(.secondary)
                }
            } header: { wizardHeader(1) }
            Section {
                Button { navigateWizard(to: 0) } label: { Label(model.text("Back", "返回"), systemImage: "chevron.left") }
            }
        }
        .listStyle(.insetGrouped)
    }

    private var credentialsStep: some View {
        List {
            Section {
                Text(model.string(definition, "displayName")).font(.headline)
                if draft.authMethod == "api_key" {
                    apiKeyContent
                    authStatus
                } else if draft.authMethod == "oauth" {
                    oauthContent
                } else {
                    Text(model.text("Credentials are read from the provider environment.", "凭证从提供商环境变量读取。"))
                        .foregroundStyle(.secondary)
                    pairEditor(model.text("Environment variables", "环境变量"), pairs: $draft.environment)
                }
            } header: { wizardHeader(2) }
            if definitionBool("requiresBaseUrl") || definitionBool("supportsCustomBaseUrl") || !definitionBool("isBuiltIn") {
                Section(model.text("Connection", "连接")) {
                    TextField(model.text("Base URL", "基础 URL"), text: $draft.baseURL)
                        .textInputAutocapitalization(.never).keyboardType(.URL)
                }
            }
            if draft.piProviderId == "openai-compatible" {
                compatibilityModeToggle
            }
            Section {
                HStack {
                    Button { clearAuth(); waitingForWizardModels = false; fetchRequestID = ""; navigateWizard(to: 1) } label: { Text(model.text("Back", "返回")) }
                        .buttonStyle(.borderless)
                    Spacer()
                    Button {
                        waitingForWizardModels = true
                        fetchModels()
                    } label: {
                        if isFetching { ProgressView() } else { Text(model.text("Continue", "继续")) }
                    }
                    .buttonStyle(.borderedProminent)
                    .disabled(!connectionIsValid || isFetching || waitingForWizardModels || model.bool(relevantAuth, "isRunning"))
                }
            }
        }
        .listStyle(.insetGrouped)
    }

    private var modelsStep: some View {
        List {
            Section {
                VStack(alignment: .leading, spacing: 8) {
                    Text(model.text("Manual model IDs, one per line", "手动模型 ID，每行一个")).font(.caption).foregroundStyle(.secondary)
                    TextEditor(text: $draft.modelIDs).frame(minHeight: 80)
                        .textInputAutocapitalization(.never).autocorrectionDisabled()
                }
            } header: { wizardHeader(3) } footer: {
                Text(model.text(
                    "Select the models Aether can use with \(model.string(definition, "displayName")).",
                    "选择 Aether 可通过 \(model.string(definition, "displayName")) 使用的模型。",
                    "مدل‌هایی را انتخاب کنید که Aether می‌تواند با \(model.string(definition, "displayName")) استفاده کند.",
                    "Выберите модели, которые Aether может использовать с \(model.string(definition, "displayName"))."
                ))
            }
            Section(model.text("Available Models", "可用模型")) {
                Button { fetchModels() } label: {
                    if isFetching { ProgressView() } else { Label(model.text("Fetch models", "获取模型"), systemImage: "arrow.clockwise") }
                }.disabled(isFetching || !connectionIsValid)
                if !fetchError.isEmpty {
                    Text(fetchError).foregroundStyle(.red).font(.caption)
                }
                if allModels.isEmpty {
                    Text(model.text("No models were returned. Add a model ID above or try again.", "未获取到模型。请在上方添加模型 ID，或重试。"))
                        .font(.callout).foregroundStyle(.secondary)
                }
                modelSelectionActions
                ForEach(allModels, id: \.self) { modelID in
                    Toggle(modelID, isOn: Binding(
                        get: { draft.enabledModels.contains(modelID) },
                        set: { enabled in if enabled { draft.enabledModels.insert(modelID) } else { draft.enabledModels.remove(modelID) } }
                    ))
                }
            }
            Section {
                DisclosureGroup(model.text("Advanced settings", "高级设置"), isExpanded: $showAdvanced) {
                    TextField(model.text("Name", "名称"), text: $draft.name)
                    TextField(model.text("Provider ID", "提供商 ID"), text: $draft.providerId)
                        .textInputAutocapitalization(.never).autocorrectionDisabled()
                    if !providerIDError.isEmpty { Text(providerIDError).font(.caption).foregroundStyle(.red) }
                    TextField(model.text("Base URL", "基础 URL"), text: $draft.baseURL)
                        .textInputAutocapitalization(.never).autocorrectionDisabled().keyboardType(.URL)
                    TextField(model.text("Service tier (e.g. fast / ultrafast)", "速度档位（如 fast / ultrafast）"), text: $draft.serviceTier)
                        .textInputAutocapitalization(.never).autocorrectionDisabled()
                    Text(model.text("Leave blank to use the provider default.", "留空使用提供商默认档位。"))
                        .font(.caption).foregroundStyle(.secondary)
                    TextField(model.text("User agent", "User Agent"), text: $draft.userAgent)
                    pairEditor(model.text("Environment variables", "环境变量"), pairs: $draft.environment)
                    pairEditor(model.text("Custom headers", "自定义请求头"), pairs: $draft.headers)
                }
            }
            Section {
                HStack {
                    Button { navigateWizard(to: 2) } label: { Text(model.text("Back", "返回")) }
                        .buttonStyle(.borderless)
                    Spacer()
                    Button(model.text("Save", "保存"), action: save).buttonStyle(.borderedProminent).disabled(!isValid)
                }
            }
        }
        .listStyle(.insetGrouped)
    }

    @ViewBuilder
    private var modelSelectionActions: some View {
        if !allModels.isEmpty {
            HStack {
                Button(model.text("Select all", "全选", "همه را انتخاب کنید", "Выбрать все")) {
                    draft.enabledModels = Set(allModels)
                }
                .disabled(Set(allModels).isSubset(of: draft.enabledModels))
                Spacer()
                Button(model.text("Clear all", "取消全选", "پاک کردن همه", "Очистить все")) {
                    draft.enabledModels.removeAll()
                }
                .disabled(draft.enabledModels.isEmpty)
            }
            .buttonStyle(.borderless)
        }
    }

    private var filteredProviders: [[String: Any]] {
        let query = providerSearch.trimmingCharacters(in: .whitespacesAndNewlines)
        return model.providerCatalog.filter { item in
            let supported = wizardAuthMethod == "oauth" ? model.bool(item, "supportsOAuth")
                : wizardAuthMethod == "ambient" ? model.bool(item, "supportsAmbientAuth")
                : model.bool(item, "supportsInteractiveApiKey")
            return supported && (query.isEmpty || model.string(item, "displayName").localizedCaseInsensitiveContains(query)
                || model.string(item, "id").localizedCaseInsensitiveContains(query)
                || model.string(item, "category").localizedCaseInsensitiveContains(query))
        }
    }
    private var compatibilityModeToggle: some View {
        Section {
            Toggle(isOn: $draft.compatibilityMode) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(model.text("Compatibility mode", "兼容模式", "حالت سازگاری"))
                    Text(model.text(
                        "Sends system and developer instructions as user messages for endpoints with limited role support.",
                        "将 System 和 Developer 指令作为 User 消息发送，以兼容角色支持有限的端点。",
                        "دستورهای system و developer را برای نقاط پایانی با پشتیبانی محدود از نقش‌ها به‌صورت پیام user ارسال می‌کند."
                    ))
                    .font(.caption)
                    .foregroundStyle(.secondary)
                }
            }
        }
    }
    private func selectAuth(_ auth: String) {
        wizardAuthMethod = auth
        draft.authMethod = auth
        providerSearch = ""
        navigateWizard(to: 1)
    }
    private func navigateWizard(to stage: Int) {
        guard stage != wizardStage else { return }
        withAnimation(.snappy(duration: 0.38, extraBounce: 0)) {
            wizardStage = stage
        }
    }

    private func wizardHeader(_ stage: Int) -> some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(model.text("Step \(stage + 1) of 4", "第 \(stage + 1) 步，共 4 步", "مرحله \(stage + 1) از ۴", "Шаг \(stage + 1) из 4"))
                .font(.subheadline)
                .foregroundStyle(.secondary)
                .textCase(nil)
            Text(wizardTitle(for: stage))
                .font(.title2.bold())
                .foregroundStyle(.primary)
                .textCase(nil)
        }
        .padding(.bottom, 8)
    }

    private func wizardTitle(for stage: Int) -> String {
        switch stage {
        case 0: model.text("How do you want to authenticate?", "选择认证方式")
        case 1: model.text("Choose a provider", "选择提供商")
        case 2: model.text("Connect your provider", "连接提供商")
        default: model.text("Choose models", "选择模型")
        }
    }
    private func wizardChoice(_ icon: String, _ title: String, _ subtitle: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 14) {
                Image(systemName: icon).font(.title3).frame(width: 28).foregroundStyle(.tint)
                VStack(alignment: .leading, spacing: 4) {
                    Text(title).font(.headline).foregroundStyle(.primary)
                    Text(subtitle).font(.subheadline).foregroundStyle(.secondary).multilineTextAlignment(.leading)
                }
                Spacer()
                Image(systemName: "chevron.right").foregroundStyle(.tertiary)
            }
            .padding(.vertical, 4)
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("provider-wizard-choice:\(title)")
    }

    private var definition: [String: Any] { model.providerCatalog.first { model.string($0, "id") == draft.piProviderId } ?? [:] }
    private var authMethods: [String] {
        var methods: [String] = []
        if definitionBool("supportsInteractiveApiKey") { methods.append("api_key") }
        if definitionBool("supportsOAuth") { methods.append("oauth") }
        if definitionBool("supportsAmbientAuth") { methods.append("ambient") }
        return methods.isEmpty ? ["api_key"] : methods
    }
    private var manualModels: [String] { draft.manualModels }
    private var allModels: [String] { draft.allModels }
    private var isFetching: Bool { !fetchRequestID.isEmpty }
    private var connectionIsValid: Bool {
        authenticationIsValid && (!(definitionBool("requiresBaseUrl") || !definitionBool("isBuiltIn")) ||
            !draft.baseURL.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
    }
    private var isValid: Bool {
        let providerID = draft.providerId.trimmingCharacters(in: .whitespacesAndNewlines)
        let validProviderID = providerID.range(of: "^[a-z0-9_]+$", options: .regularExpression) != nil
        let duplicateProviderID = model.providers.contains { provider in
            model.string(provider, "providerId") == providerID && model.string(provider, "id") != draft.id
        }
        return !draft.name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
        validProviderID && !duplicateProviderID &&
        (!definitionBool("requiresBaseUrl") || !draft.baseURL.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty) &&
        connectionIsValid && !isFetching && !model.bool(relevantAuth, "isRunning")
    }
    private var authenticationIsValid: Bool {
        if draft.authMethod == "oauth" { return definitionBool("supportsOAuth") && !draft.oauthCredentialJson.isEmpty }
        if draft.authMethod == "ambient" { return definitionBool("supportsAmbientAuth") }
        return !definitionBool("supportsApiKey") || !definitionBool("isBuiltIn") || !draft.apiKey.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }
    private var providerIDError: String {
        let providerID = draft.providerId.trimmingCharacters(in: .whitespacesAndNewlines)
        if providerID.isEmpty { return model.text("Provider ID is required.", "必须填写提供商 ID。") }
        if providerID.range(of: "^[a-z0-9_]+$", options: .regularExpression) == nil {
            return model.text("Use lowercase letters, numbers, and underscores only.", "只能使用小写字母、数字和下划线。")
        }
        if model.providers.contains(where: { model.string($0, "providerId") == providerID && model.string($0, "id") != draft.id }) {
            return model.text("This provider ID is already in use.", "该提供商 ID 已被使用。")
        }
        return ""
    }
    private func definitionBool(_ key: String) -> Bool { model.bool(definition, key) }
    private func authLabel(_ method: String) -> String { method == "oauth" ? "OAuth" : method == "ambient" ? model.text("Environment", "环境") : model.text("API key", "API 密钥") }

    private var relevantAuth: [String: Any] {
        let auth = model.providerAuth
        guard !authSessionID.isEmpty, model.string(auth, "sessionId") == authSessionID,
              model.string(auth, "providerId") == draft.piProviderId,
              model.string(auth, "authMethod") == draft.authMethod else { return [:] }
        return auth
    }

    private var oauthConnectionStatus: String {
        if !model.string(relevantAuth, "errorMessage").isEmpty {
            return model.string(relevantAuth, "errorMessage")
        }
        if model.bool(relevantAuth, "isRunning"), !model.string(relevantAuth, "statusMessage").isEmpty {
            return model.string(relevantAuth, "statusMessage")
        }
        if let account = oauthAccountLabel {
            return model.text("Connected as \(account)", "已授权账号：\(account)", "متصل به‌عنوان \(account)", "Учётная запись: \(account)")
        }
        return draft.oauthCredentialJson.isEmpty
            ? model.text("Connect your subscription account to continue.", "连接订阅账户后继续。")
            : model.text("Account authorized.", "账户授权成功。")
    }

    private var oauthAccountLabel: String? {
        guard let data = draft.oauthCredentialJson.data(using: .utf8),
              let value = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return nil }
        for key in ["email", "accountName", "username", "login", "accountId"] {
            if let label = value[key] as? String, !label.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                return label
            }
        }
        return nil
    }

    private var oauthContent: some View {
        Group {
            Text("\(model.string(definition, "displayName")) OAuth")
                .font(.caption)
                .foregroundStyle(.secondary)
            Text(oauthConnectionStatus)
                .font(.body)
                .foregroundStyle(model.string(relevantAuth, "errorMessage").isEmpty ? Color.primary : Color.red)
            oauthDeviceCodeRow
            oauthActionRows
            authStatus
            if !draft.oauthCredentialJson.isEmpty {
                wizardActionRow("trash", model.text("Disconnect", "断开连接"), destructive: true) {
                    draft.oauthCredentialJson = ""
                    clearAuth()
                }
            }
        }
    }

    @ViewBuilder private var oauthDeviceCodeRow: some View {
        if model.bool(relevantAuth, "isRunning"), !model.string(relevantAuth, "deviceCode").isEmpty {
            Button {
                UIPasteboard.general.string = model.string(relevantAuth, "deviceCode")
            } label: {
                HStack {
                    Text(model.string(relevantAuth, "deviceCode")).font(.headline.monospaced())
                    Spacer()
                    Text(model.text("Copy", "复制")).font(.subheadline).foregroundStyle(.tint)
                }
                .padding(12)
                .background { providerCardBackground(Color(uiColor: .tertiarySystemGroupedBackground), minimumRadius: 10) }
            }
            .buttonStyle(.plain)
        }
    }

    @ViewBuilder private var oauthActionRows: some View {
        if model.bool(relevantAuth, "isRunning") {
            ProgressView()
            Button(model.text("Cancel", "取消")) { clearAuth() }
        }
        if draft.piProviderId == "openai-codex" {
            wizardActionRow("safari", model.text("Browser login", "浏览器登录")) { authenticate(flow: "browser") }
            Divider()
            wizardActionRow("number", model.text("Device code login", "设备代码登录")) { authenticate(flow: "device_code") }
        } else if draft.piProviderId == "github-copilot" {
            wizardActionRow("number", model.text("Device code login", "设备代码登录")) { authenticate(flow: "device_code") }
        } else {
            wizardActionRow("safari", model.text("Browser login", "浏览器登录")) { authenticate(flow: "browser") }
        }
    }

    @ViewBuilder
    private func providerCardBackground(_ color: Color, minimumRadius: CGFloat) -> some View {
        if #available(iOS 26.0, *) {
            ConcentricRectangle(
                corners: .concentric(minimum: .fixed(minimumRadius)),
                isUniform: true
            )
            .fill(color)
        } else {
            RoundedRectangle(cornerRadius: minimumRadius, style: .continuous)
                .fill(color)
        }
    }

    private func wizardActionRow(
        _ icon: String,
        _ title: String,
        destructive: Bool = false,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: 12) {
                Image(systemName: icon).frame(width: 24)
                Text(title).font(.body.weight(.medium))
                Spacer()
                if !destructive { Image(systemName: "chevron.right").font(.caption).foregroundStyle(.tertiary) }
            }
            .foregroundStyle(destructive ? Color.red : Color.primary)
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(model.bool(relevantAuth, "isRunning"))
    }

    @ViewBuilder private var apiKeyContent: some View {
        if ["cloudflare-ai-gateway", "cloudflare-workers-ai"].contains(draft.piProviderId) {
            if model.bool(relevantAuth, "isRunning") {
                ProgressView()
                Button(model.text("Cancel", "取消")) { clearAuth() }
            } else if !draft.apiKey.isEmpty {
                Label(model.text("Credentials configured", "凭证已配置", "اطلاعات ورود تنظیم شد"), systemImage: "checkmark.shield")
                Button(model.text("Disconnect", "断开连接"), role: .destructive) {
                    clearAuth()
                    draft.apiKey = ""
                    draft.environment = []
                }
            } else {
                Button { authenticate(flow: "") } label: {
                    Label(model.text("Configure credentials", "配置凭证", "تنظیم اطلاعات ورود"), systemImage: "key")
                }
            }
        } else {
            SecureField(model.text("API key", "API 密钥"), text: $draft.apiKey)
                .textInputAutocapitalization(.never).autocorrectionDisabled()
        }
    }

    private func authenticate(flow: String) {
        clearAuth()
        authSessionID = UUID().uuidString
        model.perform("provider_login", ["id": draft.id, "providerId": draft.piProviderId, "authMethod": draft.authMethod, "oauthFlow": flow, "sessionId": authSessionID])
    }

    private func clearAuth() {
        if !authSessionID.isEmpty { model.perform("provider_clear_auth", ["sessionId": authSessionID]) }
        authSessionID = ""
        appliedCredential = ""
        openedAuthorizationURL = ""
        presentedPromptID = ""
        showingPrompt = false
    }

    @ViewBuilder private var authStatus: some View {
        let auth = relevantAuth
        if draft.authMethod != "oauth", !model.string(auth, "statusMessage").isEmpty {
            Text(model.string(auth, "statusMessage")).font(.caption).foregroundStyle(.secondary)
        }
        if model.bool(auth, "isRunning"), !model.string(auth, "authorizationUrl").isEmpty {
            Button { model.perform("provider_open_auth_url") } label: {
                Label(model.text("Open authorization page", "打开认证页面"), systemImage: "safari")
            }
        }
        if model.bool(auth, "isRunning"), let url = URL(string: model.string(auth, "verificationUrl")), !url.absoluteString.isEmpty {
            Link(model.text("Open verification page", "打开验证页面"), destination: url)
        }
        if auth["prompt"] is [String: Any] { Button(model.text("Continue authentication", "继续认证")) { showingPrompt = true } }
        if draft.authMethod != "oauth", !model.string(auth, "errorMessage").isEmpty {
            Text(model.string(auth, "errorMessage")).foregroundStyle(.red).font(.caption)
        }
    }

    private func pairEditor(_ title: String, pairs: Binding<[NativeProviderPair]>) -> some View {
        DisclosureGroup(title) {
            ForEach(pairs) { pair in
                HStack {
                    TextField(model.text("Name", "名称"), text: pair.name)
                    SecureField(model.text("Value", "值"), text: pair.value)
                    Button(role: .destructive) { pairs.wrappedValue.removeAll { $0.id == pair.wrappedValue.id } } label: { Image(systemName: "minus.circle") }
                        .buttonStyle(.borderless)
                }
                .textInputAutocapitalization(.never).autocorrectionDisabled()
            }
            Button { pairs.wrappedValue.append(.init(name: "", value: "")) } label: { Label(model.text("Add", "添加"), systemImage: "plus") }
        }
    }

    private func applyDefaults(_ id: String) {
        guard let item = model.providerCatalog.first(where: { model.string($0, "id") == id }) else { return }
        clearAuth()
        fetchRequestID = ""
        fetchError = ""
        waitingForWizardModels = false
        draft.name = model.string(item, "displayName")
        draft.providerId = NativeProviderDraft.availableProviderID(id.replacingOccurrences(of: "-", with: "_"),
            existing: Set(model.providers.filter { model.string($0, "id") != draft.id }.map { model.string($0, "providerId") }))
        draft.baseURL = model.string(item, "defaultBaseUrl")
        draft.modelIDs = ""
        draft.authMethod = model.bool(item, "supportsInteractiveApiKey") ? "api_key" : model.bool(item, "supportsOAuth") ? "oauth" : "ambient"
        draft.apiKey = ""; draft.oauthCredentialJson = ""; draft.compatibilityMode = false; draft.cachedModels = []; draft.enabledModels = Set(manualModels)
        draft.serviceTier = ""; draft.environment = []; draft.headers = []; draft.userAgent = "Aether/1.0"
    }

    private func fetchModels() {
        guard connectionIsValid, !isFetching else { return }
        fetchRequestID = UUID().uuidString
        fetchError = ""
        var request = payload()
        request["requestId"] = fetchRequestID
        model.perform("provider_fetch_models", request)
    }

    private func applyResults(_ snapshot: [String: Any]) {
        // Model results belong to a fetch request, not to an authentication session.
        if !fetchRequestID.isEmpty, model.string(snapshot, "providerCompletedRequestId") == fetchRequestID {
            let fetched = (snapshot["providerModels"] as? [String: Any])?[draft.id] as? [String] ?? []
            fetchError = model.string(snapshot, "providerError")
            draft.applyFetchedModels(fetched, error: fetchError)
            fetchRequestID = ""
            if waitingForWizardModels {
                waitingForWizardModels = false
                navigateWizard(to: 3)
            }
        }
        let auth = snapshot["providerAuth"] as? [String: Any] ?? [:]
        guard !authSessionID.isEmpty, model.string(auth, "sessionId") == authSessionID,
              model.string(auth, "providerId") == draft.piProviderId,
              model.string(auth, "authMethod") == draft.authMethod else { return }
        let authorizationURL = model.string(auth, "authorizationUrl")
        if model.bool(auth, "isRunning"), !authorizationURL.isEmpty && authorizationURL != openedAuthorizationURL {
            openedAuthorizationURL = authorizationURL
            model.perform("provider_open_auth_url")
        }
        let promptID = model.string(auth["prompt"] as? [String: Any] ?? [:], "id")
        if promptID.isEmpty {
            showingPrompt = false
        } else if promptID != presentedPromptID {
            presentedPromptID = promptID
            showingPrompt = true
        }
        let apiKey = model.string(auth, "apiKey")
        let credential = model.string(auth, "oauthCredentialJson")
        let result = apiKey + credential
        guard !result.isEmpty, result != appliedCredential else { return }
        appliedCredential = result
        if !apiKey.isEmpty { draft.apiKey = apiKey }
        if !credential.isEmpty { draft.oauthCredentialJson = credential }
        if let values = auth["providerEnvironmentVariables"] as? [[String: Any]], !values.isEmpty { draft.environment = Self.pairs(values) }
    }

    private func payload() -> [String: Any] {
        let orderedEnabledModels = allModels.filter(draft.enabledModels.contains)
        let originalModel = original?["modelId"] as? String ?? ""
        let primaryModel = orderedEnabledModels.contains(originalModel) ? originalModel : orderedEnabledModels.first ?? ""
        return ["id": draft.id, "providerId": draft.providerId.trimmingCharacters(in: .whitespacesAndNewlines), "name": draft.name.trimmingCharacters(in: .whitespacesAndNewlines),
         "piProviderId": draft.piProviderId, "authMethod": draft.authMethod, "apiKey": draft.apiKey.trimmingCharacters(in: .whitespacesAndNewlines), "oauthCredentialJson": draft.oauthCredentialJson,
         "providerEnvironmentVariables": draft.environment.filter { !$0.name.isEmpty }.map { ["name": $0.name, "value": $0.value] }, "baseUrl": draft.baseURL,
         "serviceTier": draft.serviceTier.trimmingCharacters(in: .whitespacesAndNewlines),
         "modelId": primaryModel, "manualModelIds": manualModels, "userAgent": draft.userAgent,
         "customHeaders": draft.headers.filter { !$0.name.isEmpty }.map { ["name": $0.name, "value": $0.value] },
         "compatibilityMode": draft.piProviderId == "openai-compatible" && draft.compatibilityMode, "cachedModels": draft.cachedModels,
         "enabledModelIds": orderedEnabledModels, "isEnabled": draft.isEnabled, "createdAtMillis": draft.createdAt, "updatedAtMillis": Int64(Date().timeIntervalSince1970 * 1_000)]
    }
    private func save() {
        guard isValid else { return }
        model.perform("provider_upsert", payload())
        dismiss()
    }

    private static func pairs(_ value: Any?) -> [NativeProviderPair] {
        (value as? [[String: Any]] ?? []).map { .init(name: $0["name"] as? String ?? "", value: $0["value"] as? String ?? "") }
    }
}

private struct NativeProviderAuthPromptView: View {
    @ObservedObject var model: NativeSettingsModel
    @Environment(\.dismiss) private var dismiss
    @State private var value = ""
    var body: some View {
        NavigationStack {
            Form {
                let prompt = model.providerAuth["prompt"] as? [String: Any] ?? [:]
                Section { Text(model.string(prompt, "message")) }
                if let options = prompt["options"] as? [[String: Any]], !options.isEmpty {
                    Section { ForEach(options, id: \.nativeID) { option in Button(model.string(option, "label")) { submit(model.string(option, "id")) } } }
                } else {
                    if ["password", "secret"].contains(model.string(prompt, "type")) {
                        SecureField(model.string(prompt, "placeholder"), text: $value)
                            .textInputAutocapitalization(.never).autocorrectionDisabled()
                    } else {
                        TextField(model.string(prompt, "placeholder"), text: $value)
                            .textInputAutocapitalization(.never).autocorrectionDisabled()
                    }
                    Button(model.text("Submit", "提交")) { submit(value) }
                }
            }
            .navigationTitle(model.text("Authentication", "认证"))
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button(model.text("Cancel", "取消")) { cancel() } } }
            .interactiveDismissDisabled()
            .onChange(of: model.string(model.providerAuth["prompt"] as? [String: Any] ?? [:], "id")) { _, _ in value = "" }
        }
    }
    private func submit(_ answer: String) { send(answer, false) }
    private func cancel() { send("", true) }
    private func send(_ answer: String, _ cancelled: Bool) {
        let prompt = model.providerAuth["prompt"] as? [String: Any] ?? [:]
        model.perform("provider_auth_prompt", ["promptId": model.string(prompt, "id"), "sessionId": model.string(model.providerAuth, "sessionId"), "value": answer, "cancelled": cancelled])
        dismiss()
    }
}
