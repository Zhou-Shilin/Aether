package com.zhousl.aether.ui

import android.app.Application
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.view.Surface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zhousl.aether.BuildConfig
import com.zhousl.aether.R
import com.zhousl.aether.aetherRuntime
import com.zhousl.aether.data.ActiveSkillContext
import com.zhousl.aether.data.AetherAnalytics
import com.zhousl.aether.data.AetherModOperationDecision
import com.zhousl.aether.data.AetherModServiceMethod
import com.zhousl.aether.data.AppUpdateManager
import com.zhousl.aether.data.AutomaticModelPurpose
import com.zhousl.aether.phoneuse.PhoneUseAccessibilityService
import com.zhousl.aether.data.PhoneUsePermissionRequestPolicy
import com.zhousl.aether.data.phoneUseSelectionAfterMenuClick
import com.zhousl.aether.data.PhoneUseInputStrategy
import com.zhousl.aether.data.PhoneUseOutputStrategy
import com.zhousl.aether.data.phoneUseAuthorizationMethod
import com.zhousl.aether.data.AgentModeDisplayOrientation
import com.zhousl.aether.data.AgentModeAuthorizationMethod
import com.zhousl.aether.data.AgentWorkspaceMode
import com.zhousl.aether.data.AlpineEnvironmentVariable
import com.zhousl.aether.data.AppLanguage
import com.zhousl.aether.data.AppSettings
import com.zhousl.aether.data.normalizeReasoningEffort
import com.zhousl.aether.data.AppThemeMode
import com.zhousl.aether.data.CurrentOnboardingVersion
import com.zhousl.aether.data.DiagnosticRedactor
import com.zhousl.aether.data.InstalledSkill
import com.zhousl.aether.data.InstalledPiExtension
import com.zhousl.aether.data.PiExtensionInstallKind
import com.zhousl.aether.data.PiExtensionCatalogEntry
import com.zhousl.aether.data.writeExportDocument
import com.zhousl.aether.data.PiDiscoveredSkillSource
import com.zhousl.aether.data.ProviderModelCatalogClient
import com.zhousl.aether.data.PublicCatalogThinkingResult
import com.zhousl.aether.data.thinkingCatalogKey
import com.zhousl.aether.data.LlmProviderConfig
import com.zhousl.aether.data.LlmTokenUsage
import com.zhousl.aether.data.ModelCatalogClient
import com.zhousl.aether.data.LocalRuntimeId
import com.zhousl.aether.data.ProviderModelOption
import com.zhousl.aether.data.PersistedChatState
import com.zhousl.aether.data.PersistedChatWriteIntent
import com.zhousl.aether.data.withModelOption
import com.zhousl.aether.data.availableModelOptions
import com.zhousl.aether.data.McpServerConfig
import com.zhousl.aether.data.normalizeLlmInactivityReconnectTimeoutSeconds
import com.zhousl.aether.data.normalizeLlmUserAgent
import com.zhousl.aether.data.normalizeOldCommandHistoryRetentionHours
import com.zhousl.aether.data.OnboardingStarterPrompt
import com.zhousl.aether.data.PackageProfileState
import com.zhousl.aether.data.RootSetupIssue
import com.zhousl.aether.data.RootSetupState
import com.zhousl.aether.data.ScheduledTask
import com.zhousl.aether.data.ScheduledTaskCreator
import com.zhousl.aether.data.ScheduledTaskSchedule
import com.zhousl.aether.data.TermuxEnvironmentVariable
import com.zhousl.aether.data.normalizeTermuxEnvironmentVariables
import com.zhousl.aether.data.normalizeAlpineEnvironmentVariables
import com.zhousl.aether.data.SessionFollowUpMode
import com.zhousl.aether.data.SessionExecutionState
import com.zhousl.aether.data.SessionTurnEvent
import com.zhousl.aether.data.SessionTurnOutcome
import com.zhousl.aether.data.SessionTurnRequest
import com.zhousl.aether.data.parseChatSessionsForRestore
import com.zhousl.aether.data.parseCustomHeaders
import com.zhousl.aether.data.parseProviderConfigs
import com.zhousl.aether.data.serializeProviderConfigs
import com.zhousl.aether.data.toJson
import com.zhousl.aether.data.toJsonArray
import com.zhousl.aether.data.withExplicitDefaultChatModel
import com.zhousl.aether.data.LlmMessage
import com.zhousl.aether.data.LlmTextPart
import com.zhousl.aether.data.ProviderAuthMethod
import com.zhousl.aether.data.pi.PiCompletionClient
import com.zhousl.aether.data.pi.PiKernelBridge
import com.zhousl.aether.data.pi.PiModelConfig
import com.zhousl.aether.data.pi.PiCoreSetupActivity
import com.zhousl.aether.data.pi.PiCoreSetupPhase
import com.zhousl.aether.data.pi.PiCoreSetupState
import com.zhousl.aether.data.pi.PiCoreSetupUpdate
import com.zhousl.aether.data.pi.PiProviderAuthState
import com.zhousl.aether.data.pi.toProviderPayloadJson
import com.zhousl.aether.data.pi.toPiOAuthPrompt
import com.zhousl.aether.data.pi.toPiProviderEnvironmentVariables
import com.zhousl.aether.data.pi.toPiModelConfig
import com.zhousl.aether.data.isProviderSetupValid
import com.zhousl.aether.data.isNightlyUpdateNewer
import com.zhousl.aether.data.isVersionNewer
import com.zhousl.aether.data.isOnboardingComplete
import com.zhousl.aether.data.shouldMarkOnboardingCompleted
import com.zhousl.aether.data.shouldLaunchOnboarding
import com.zhousl.aether.data.shouldRevealFollowUpTourCard
import com.zhousl.aether.data.resolveDefaultChatModelKey
import com.zhousl.aether.data.runCatchingPreservingCancellation
import com.zhousl.aether.data.lowestAvailableReasoningEffort
import com.zhousl.aether.data.resolveAutomaticModelKey
import com.zhousl.aether.data.resolveModelSettings
import com.zhousl.aether.data.resolveStoredOrAutomaticModelKey
import com.zhousl.aether.termux.TermuxSetupIssue
import com.zhousl.aether.termux.TermuxSetupState
import com.zhousl.aether.runtime.AlpineSetupProgress
import com.zhousl.aether.runtime.AlpineTerminalLaunchSpec
import com.zhousl.aether.runtime.AlpineSetupActivity
import com.zhousl.aether.runtime.LocalRuntimeIssue
import com.zhousl.aether.runtime.LocalRuntimeSetupState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.Base64
import java.util.Locale
import java.util.UUID

internal const val FollowUpTourAutoOpenDelayMillis = 2_500L
private const val AppUpdateCheckIntervalMillis = 3L * 24L * 60L * 60L * 1000L
private const val UpdateChannelNightly = "nightly"
internal const val LogcatReadTimeoutSeconds = 4L
private const val MaxSetupOutputChars = 48_000
internal const val SessionTitleSystemPrompt =
    "Generate a concise chat title for this conversation. Return only the title, in the user's language when possible, with no quotes, no emoji, and at most 6 words."
internal const val CompactCommand = "/compact"
// Pi Coding Agent defaults: compact before the model loses the 16K response reserve.
private const val ContextWindowTokens = 128_000L
private const val AutoCompactionReserveTokens = 16_384L
internal const val MaxInlineImageAttachmentBytes = 5 * 1024 * 1024

internal fun shouldAutoCompactContext(
    usage: LlmTokenUsage?,
    tokenUsageSource: String,
    assistantText: String,
    contextWindow: Long = ContextWindowTokens,
    reserveTokens: Long = AutoCompactionReserveTokens,
): Boolean {
    val totalTokens = usage?.withMissingTotalResolved()?.totalTokens ?: return false
    if (contextWindow <= reserveTokens) return false
    val trailingEstimate = if (tokenUsageSource == "estimated") {
        (assistantText.length + 3L) / 4L
    } else {
        0L
    }
    return totalTokens + trailingEstimate > contextWindow - reserveTokens
}

internal fun mergeImportedPiExtensions(
    current: List<InstalledPiExtension>,
    imported: List<InstalledPiExtension>,
): List<InstalledPiExtension> =
    (current.filter { it.kind != PiExtensionInstallKind.Imported } + imported)
        .distinctBy(InstalledPiExtension::id)
        .sortedBy { it.name.lowercase(Locale.US) }


class AetherViewModel(
    application: Application,
) : AndroidViewModel(application) {
    internal val runtime = application.aetherRuntime
    internal val diagnosticLogger = runtime.diagnosticLogger
    internal val settingsRepository = runtime.settingsRepository
    private val modKernel = runtime.modKernel
    internal val chatStateStore = runtime.chatStateStore
    internal val extensionsRepository = runtime.extensionsRepository
    internal val sessionExecutionManager = runtime.sessionExecutionManager
    internal val piCompletionClient: PiCompletionClient = runtime.piCompletionClient
    internal val piKernelBridge: PiKernelBridge = runtime.piKernelBridge
    private val bashTool = runtime.bashTool
    private val rootSetupController = runtime.rootSetupController
    internal val workspaceFileBridge = runtime.workspaceFileBridge
    internal val runtimeWorkspaceFileBridge = runtime.runtimeWorkspaceFileBridge
    private val agentModeController = runtime.agentModeController
    internal val skillManager = runtime.skillManager
    internal val piExtensionManager = runtime.piExtensionManager
    internal val aetherAppExtensionManager = runtime.aetherAppExtensionManager
    internal val scheduledTaskManager = runtime.scheduledTaskManager
    private val appUpdateManager = AppUpdateManager(application.applicationContext)
    private var didEvaluateStartupUpdateCheck = false
    internal var lastTrackedTermuxDetectedIssue: TermuxSetupIssue? = null
    internal var pendingTermuxSetupSource: String? = null
    private var lastModelCatalogRequestKey: String = ""
    private var didInitializeStartupDraftModel = false
    private var didInitializeStartupDraftSkills = false
    private var didReceiveInitialChatState = false
    internal val _uiState = MutableStateFlow(AetherUiState())
    private val _transientMessages = MutableSharedFlow<UiText>(extraBufferCapacity = 4)
    private var didEvaluateWorkspaceMode = false
    private val _chatLoadFailure = MutableStateFlow<ChatLoadFailure?>(null)
    internal val chatLoadFailure = _chatLoadFailure.asStateFlow()
    private val sessionSelection = SessionSelection()
    private var pickingAttachmentFor: String? = null
    private var loadOlderMessagesJob: Job? = null
    private var providerAuthJob: Job? = null
    private var extensionSendHookJob: Job? = null
    private var settingsSaveJob: Job? = null
    private var developerAlpineSetupPreviewJob: Job? = null
    private var piExtensionRefreshGeneration: Long = 0
    private var piExtensionCatalogRefreshGeneration: Long = 0
    private var piExtensionOperationJob: Job? = null
    private var didRefreshAlpineAfterSettingsLoad = false

    val uiState: StateFlow<AetherUiState> = _uiState.asStateFlow()
    val transientMessages = _transientMessages.asSharedFlow()
    val showcaseStates = sessionExecutionManager.showcaseStates

    fun replayShowcase(restoreOnly: Boolean = false) {
        sessionExecutionManager.replayShowcase(_uiState.value.currentSessionId, restoreOnly)
    }

    fun pauseShowcase() = sessionExecutionManager.toggleShowcasePause(_uiState.value.currentSessionId)
    fun setShowcaseSpeed(speed: Float) = sessionExecutionManager.setShowcaseSpeed(_uiState.value.currentSessionId, speed)

    private var pendingVirtualDisplayMethod: AgentModeAuthorizationMethod? = null
    private val phoneUsePermissionPolicy = PhoneUsePermissionRequestPolicy()

    private val coreServiceReleases = mutableListOf<() -> Unit>()

    init {
        registerCoreModServices()
        if (!com.zhousl.aether.BuildConfig.SHOWCASE_MODE) {
            refreshTermuxSetup()
            refreshImportedPiExtensions()
        }

        viewModelScope.launch {
            settingsRepository.initializePhoneUseIfNeeded()
            settingsRepository.initializeLanguageIfNeeded()
            settingsRepository.settings.collect { settings ->
                if (settings.privacyPolicyAccepted) {
                    runtime.initializePostHog()
                }
                _uiState.update { current ->
                    if (!current.isStartupRouteResolved) {
                        current.copy(
                            settings = settings,
                            currentScreen = if (!com.zhousl.aether.BuildConfig.SHOWCASE_MODE && settings.shouldLaunchOnboarding()) {
                                AppScreen.Onboarding
                            } else {
                                AppScreen.Chat
                            },
                            isStartupRouteResolved = true,
                            isOnboardingReplay = false,
                            onboardingStep = OnboardingStep.Landing,
                            onboardingReturnScreen = AppScreen.Chat,
                        )
                    } else {
                        current.copy(settings = settings)
                    }
                }
                initializeStartupDraftModelIfReady()
                initializeStartupDraftSkillsIfReady()
                syncTermuxSettings()
                bashTool.setEnvironmentVariables(settings.termuxEnvironmentVariables)
                bashTool.setManagedBashRunCleanupPolicy(
                    enabled = settings.autoCleanOldCommandHistory,
                    retentionHours = settings.oldCommandHistoryRetentionHours,
                )
                runtime.alpineRuntime.setEnvironmentVariables(settings.alpineEnvironmentVariables)
                if (!didRefreshAlpineAfterSettingsLoad) {
                    didRefreshAlpineAfterSettingsLoad = true
                    refreshAlpineSetup(startPiIfReady = false)
                }
                if (!didEvaluateStartupUpdateCheck && settings.privacyPolicyAccepted) {
                    didEvaluateStartupUpdateCheck = true
                    maybeCheckForUpdates(settings)
                }
                agentModeController.refreshAuthorization(settings)
                maybeInitializeWorkspaceMode(settings)
            }
        }

        viewModelScope.launch {
            chatStateStore.failure.collect { failure ->
                if (failure != null || _chatLoadFailure.value == ChatLoadFailure.Save) {
                    _chatLoadFailure.value = failure
                }
            }
        }

        viewModelScope.launch {
            chatStateStore.ready.first { it }
            chatStateStore.state.collect { persisted ->
                _uiState.update { current ->
                    val currentSessionId = persisted.currentSessionId.ifBlank { DraftSessionId }
                    val currentExecution = current.sessionExecutionStates[currentSessionId]
                    current.copy(
                        sessions = persisted.sessions,
                        currentSessionId = currentSessionId,
                        isSending = currentExecution?.isRunning == true,
                        pendingResponseSessionId = currentExecution?.sessionId,
                        pendingToolInvocations = currentExecution?.pendingToolInvocations.orEmpty(),
                        pendingResponseBlocks = currentExecution?.pendingResponseBlocks.orEmpty(),
                        pendingAssistantText = currentExecution?.pendingAssistantText.orEmpty(),
                        pendingStatusText = currentExecution?.pendingStatusText.orEmpty(),
                        pendingStatusDetail = currentExecution?.pendingStatusDetail.orEmpty(),
                    )
                }
                didReceiveInitialChatState = true
                initializeStartupDraftModelIfReady()
            }
        }

        viewModelScope.launch {
            sessionExecutionManager.executionStates.collect { executionStates ->
                _uiState.update { current ->
                    val currentExecution = executionStates[current.currentSessionId]
                    current.copy(
                        sessionExecutionStates = executionStates,
                        isSending = currentExecution?.isRunning == true,
                        pendingResponseSessionId = currentExecution?.sessionId,
                        pendingToolInvocations = currentExecution?.pendingToolInvocations.orEmpty(),
                        pendingResponseBlocks = currentExecution?.pendingResponseBlocks.orEmpty(),
                        pendingAssistantText = currentExecution?.pendingAssistantText.orEmpty(),
                        pendingStatusText = currentExecution?.pendingStatusText.orEmpty(),
                        pendingStatusDetail = currentExecution?.pendingStatusDetail.orEmpty(),
                    )
                }
            }
        }

        viewModelScope.launch {
            sessionExecutionManager.turnEvents.collect { event ->
                handleTurnEvent(event)
            }
        }

        viewModelScope.launch {
            extensionsRepository.extensionState.collect { extensionState ->
                var didPruneSelections = false
                val enabledSkillIds = extensionState.installedSkills
                    .filter { it.isEnabled }
                    .map { it.id }
                    .toSet()
                val enabledMcpServerIds = emptySet<String>()
                _uiState.update { current ->
                    val updatedSessions = current.sessions.map { session ->
                        val updatedSelectedSkillIds = session.selectedSkillIds.filter(enabledSkillIds::contains)
                        val updatedActiveSkills = session.activeSkills.filter { activeSkill ->
                            updatedSelectedSkillIds.contains(activeSkill.skillId)
                        }
                        val updatedActiveMcpServerIds = session.activeMcpServerIds.filter(enabledMcpServerIds::contains)
                        if (
                            updatedSelectedSkillIds != session.selectedSkillIds ||
                            updatedActiveSkills != session.activeSkills ||
                            updatedActiveMcpServerIds != session.activeMcpServerIds
                        ) {
                            didPruneSelections = true
                            session.copy(
                                selectedSkillIds = updatedSelectedSkillIds,
                                activeSkills = updatedActiveSkills,
                                activeMcpServerIds = updatedActiveMcpServerIds,
                            )
                        } else {
                            session
                        }
                    }
                    val updatedDraftSelectedSkillIds = current.draftSelectedSkillIds.filter(enabledSkillIds::contains)
                    val updatedDraftSelectedMcpServerIds = current.draftSelectedMcpServerIds.filter(enabledMcpServerIds::contains)
                    if (
                        updatedDraftSelectedSkillIds != current.draftSelectedSkillIds ||
                        updatedDraftSelectedMcpServerIds != current.draftSelectedMcpServerIds
                    ) {
                        didPruneSelections = true
                    }
                    current.copy(
                        sessions = updatedSessions,
                        draftSelectedSkillIds = updatedDraftSelectedSkillIds,
                        draftSelectedMcpServerIds = updatedDraftSelectedMcpServerIds,
                        installedSkills = extensionState.installedSkills,
                        mcpServers = emptyList(),
                    )
                }
                if (didPruneSelections) {
                    persistPrunedSessionSelections(
                        enabledSkillIds = enabledSkillIds,
                        enabledMcpServerIds = enabledMcpServerIds,
                    )
                }
                initializeStartupDraftSkillsIfReady()
            }
        }

        viewModelScope.launch {
            settingsRepository.providerConfigs.collect { configs ->
                _uiState.update { current -> current.copy(providerConfigs = configs) }
                initializeStartupDraftModelIfReady()
                refreshModelCatalogInfo(configs)
            }
        }
        viewModelScope.launch {
            scheduledTaskManager.scheduledTasks.collect { tasks ->
                _uiState.update { current -> current.copy(scheduledTasks = tasks) }
            }
        }
        viewModelScope.launch {
            agentModeController.displayState.collect { displayState ->
                _uiState.update { current -> current.copy(agentModeDisplayState = displayState) }
            }
        }
        viewModelScope.launch {
            runtime.alpineChromeController.displayState.collect { displayState ->
                _uiState.update { current -> current.copy(chromeDisplayState = displayState) }
            }
        }
        viewModelScope.launch {
            PhoneUseAccessibilityService.connected.collect { connected ->
                if (connected) dismissPhoneUsePermissionDialog()
                agentModeController.refreshAuthorization(_uiState.value.settings)
            }
        }
        viewModelScope.launch {
            agentModeController.virtualDisplayAuthorizationState.collect { state ->
                _uiState.update { it.copy(virtualDisplayAuthorizationState = state) }
                completeVirtualDisplayAuthorizationIfReady()

            }
        }
        viewModelScope.launch {
            agentModeController.authorizationState.collect { authorizationState ->
                _uiState.update { current -> current.copy(agentModeAuthorizationState = authorizationState) }
            }
        }
    }

    private fun refreshModelCatalogInfo(configs: List<LlmProviderConfig>) {
        val options = configs.availableModelOptions()
        val requestKey = options.joinToString("|") { "${it.key}:${it.fullLabel}" }
        if (requestKey == lastModelCatalogRequestKey) return
        lastModelCatalogRequestKey = requestKey
        if (options.isEmpty()) {
            _uiState.update { current -> current.copy(modelCatalogInfo = emptyMap()) }
            return
        }
        viewModelScope.launch {
            if (_uiState.value.modelCatalogInfo.isEmpty()) {
                val cached = settingsRepository.loadModelCatalogCache()
                    .filterKeys(options.mapTo(mutableSetOf(), ProviderModelOption::key)::contains)
                if (cached.isNotEmpty() && requestKey == lastModelCatalogRequestKey) {
                    _uiState.update { current -> current.copy(modelCatalogInfo = cached) }
                }
            }
            val thinkingCacheKeys = options.mapTo(mutableSetOf()) { option ->
                thinkingCatalogKey(option.piProviderId, option.modelId)
            }
            val cachedThinkingLevels = settingsRepository.loadThinkingCatalogCache()
                .filterKeys(thinkingCacheKeys::contains)
            val cachedThinkingLevelMaps = settingsRepository.loadThinkingLevelMapsCache()
                .filterKeys(thinkingCacheKeys::contains)
            val cachedReasoningModels = settingsRepository.loadReasoningModelsCache()
                .filterTo(mutableSetOf(), thinkingCacheKeys::contains)
            val cachedModelLimits = settingsRepository.loadModelLimitsCache()
                .filterKeys(thinkingCacheKeys::contains)
            if (cachedThinkingLevels.isNotEmpty() && requestKey == lastModelCatalogRequestKey) {
                _uiState.update { current ->
                    current.copy(
                        thinkingLevelsByProviderModel = current.thinkingLevelsByProviderModel + cachedThinkingLevels,
                        thinkingLevelClampsByProviderModel = current.thinkingLevelClampsByProviderModel + cachedThinkingLevelMaps,
                        reasoningModels = current.reasoningModels + cachedReasoningModels,
                        modelLimitsByProviderModel = current.modelLimitsByProviderModel + cachedModelLimits,
                    )
                }
            }
            val modelInfo = ModelCatalogClient.fetchModelInfo(options)
            if (modelInfo.isNotEmpty()) {
                settingsRepository.saveModelCatalogCache(modelInfo)
            }
            if (modelInfo.isNotEmpty() && requestKey == lastModelCatalogRequestKey) {
                _uiState.update { current -> current.copy(modelCatalogInfo = modelInfo) }
            }

            // Populate the effort cache during startup as well as when the model
            // picker is opened. Cached values are already applied above, so an
            // unavailable network never delays the initial picker state.
            val catalogResult = ProviderModelCatalogClient.fetchPublicThinkingCatalog(options)
            applyThinkingCatalog(catalogResult, updateState = requestKey == lastModelCatalogRequestKey)
        }
    }

    /** App requests reuse the visible session/draft selection, falling back to persisted
     * settings on cold start before UI state finishes hydrating. No second login or fallback model. */
    suspend fun selectedExtensionModel(preference: org.json.JSONObject = org.json.JSONObject()): com.zhousl.aether.data.SelectedAiConfiguration {
        val state = _uiState.value
        val providerConfigs = state.providerConfigs.ifEmpty { settingsRepository.providerConfigs.first() }
        val baseSettings = if (state.providerConfigs.isEmpty()) settingsRepository.settings.first() else state.settings
        val preferred = state.sessions.firstOrNull { it.id == state.currentSessionId }
            ?.selectedModelKey?.ifBlank { state.draftSelectedModelKey }
            ?: state.draftSelectedModelKey.ifBlank { baseSettings.defaultChatModelKey }
        val options = providerConfigs.availableModelOptions()
        val wanted = preference.optString("modelKey").ifBlank { preferred.ifBlank { baseSettings.defaultChatModelKey } }
        val option = options.firstOrNull { it.key == wanted }
            ?: options.firstOrNull { wanted.isBlank() && it.providerConfigId == baseSettings.providerConfigId && it.modelId == baseSettings.modelId }
            ?: error("Choose an available provider/model in Aether. Extension requests do not select a fallback.")
        var selected = baseSettings.withModelOption(option)
        val modelKey = thinkingCatalogKey(option.piProviderId, option.modelId)
        val thinkingLevelsMap = state.thinkingLevelsByProviderModel.ifEmpty { settingsRepository.loadThinkingCatalogCache() }
        val thinkingLevelClampsMap = state.thinkingLevelClampsByProviderModel.ifEmpty { settingsRepository.loadThinkingLevelMapsCache() }
        val reasoningModelsSet = state.reasoningModels.ifEmpty { settingsRepository.loadReasoningModelsCache() }
        val modelLimitsMap = state.modelLimitsByProviderModel.ifEmpty { settingsRepository.loadModelLimitsCache() }
        val effort = preference.optString("thinkingLevel")
        if (effort.isNotBlank()) {
            val levels = thinkingLevelsMap[modelKey]
            require(levels?.contains(effort) == true) { "This thinking level is not in Aether's known supported levels. Refresh its model catalog first." }
            selected = selected.copy(reasoningEffort = effort)
        }
        val piConfig = selected.toPiModelConfig(
            thinkingLevelMap = thinkingLevelClampsMap[modelKey].orEmpty(),
            isReasoningModel = modelKey in reasoningModelsSet,
            modelsDevThinkingLevels = thinkingLevelsMap[modelKey],
            modelsDevLimits = modelLimitsMap[modelKey],
        )
        return com.zhousl.aether.data.SelectedAiConfiguration(selected, piConfig)
    }

    suspend fun extensionModelCatalog(): org.json.JSONObject {
        val state = _uiState.value
        val providerConfigs = state.providerConfigs.ifEmpty { settingsRepository.providerConfigs.first() }
        val thinkingLevelsMap = state.thinkingLevelsByProviderModel.ifEmpty { settingsRepository.loadThinkingCatalogCache() }
        return org.json.JSONObject().put("models", org.json.JSONArray(providerConfigs.availableModelOptions().map { option ->
            org.json.JSONObject().put("key", option.key).put("label", option.providerName + " / " + option.modelId)
                .put("thinkingLevels", org.json.JSONArray(thinkingLevelsMap[thinkingCatalogKey(option.piProviderId, option.modelId)].orEmpty()))
        }))
    }

    /** Pi model config carrying the models.dev capabilities currently known for this model. */
    internal fun AppSettings.toCatalogPiModelConfig(): PiModelConfig {
        val state = _uiState.value
        val modelKey = thinkingCatalogKey(piProviderId, modelId)
        return toPiModelConfig(
            thinkingLevelMap = state.thinkingLevelClampsByProviderModel[modelKey].orEmpty(),
            isReasoningModel = modelKey in state.reasoningModels,
            modelsDevThinkingLevels = state.thinkingLevelsByProviderModel[modelKey],
            modelsDevLimits = state.modelLimitsByProviderModel[modelKey],
        )
    }

    private suspend fun applyThinkingCatalog(
        catalogResult: PublicCatalogThinkingResult,
        updateState: Boolean = true,
    ) {
        if (catalogResult.levelsByProviderModel.isEmpty()) return
        settingsRepository.saveThinkingCatalogCache(
            catalogResult.levelsByProviderModel,
            catalogResult.levelMapsByProviderModel,
            catalogResult.reasoningModels,
            catalogResult.limitsByProviderModel,
        )
        if (!updateState) return
        val resolvedKeys = catalogResult.levelsByProviderModel.keys
        _uiState.update { state ->
            state.copy(
                thinkingLevelsByProviderModel =
                    state.thinkingLevelsByProviderModel + catalogResult.levelsByProviderModel,
                thinkingLevelClampsByProviderModel =
                    (state.thinkingLevelClampsByProviderModel - resolvedKeys) +
                        catalogResult.levelMapsByProviderModel,
                reasoningModels = (state.reasoningModels - resolvedKeys) + catalogResult.reasoningModels,
                modelLimitsByProviderModel =
                    (state.modelLimitsByProviderModel - resolvedKeys) + catalogResult.limitsByProviderModel,
            )
        }
    }

    fun acceptPrivacyPolicy() {
        viewModelScope.launch {
            settingsRepository.updatePrivacyPolicyAccepted(true)
            runtime.initializePostHog()
        }
    }

    fun refreshTermuxSetup() {
        viewModelScope.launch {
            val inspectedSetupState = withContext(Dispatchers.IO) {
                inspectTermuxSetupWithRootRepair()
            }
            val setupState = rememberTermuxSetupCompleted(inspectedSetupState)
            trackTermuxSetupState(setupState, source = "refresh")
            _uiState.update { current -> current.copy(termuxSetupState = setupState) }
        }
    }

    fun refreshRootSetup() {
        viewModelScope.launch {
            val inspectedRootState = rootSetupController.inspect()
            _uiState.update { current ->
                val rootState = if (current.rootSetupState.isReady && inspectedRootState.rootAvailable) {
                    current.rootSetupState.copy(
                        rootAvailable = true,
                        suPath = inspectedRootState.suPath,
                        lastUpdatedMillis = inspectedRootState.lastUpdatedMillis,
                    )
                } else {
                    inspectedRootState
                }
                current.copy(rootSetupState = rootState)
            }
            syncTermuxSettings()
        }
    }

    private suspend fun inspectTermuxSetupWithRootRepair(): TermuxSetupState {
        syncTermuxSettings()
        val setupState = bashTool.inspectSetup()
        if (setupState.isReady) return rememberTermuxSetupCompleted(setupState)
        return setupState.withRememberedTermuxConfiguration()
    }

    private suspend fun rememberTermuxSetupCompleted(setupState: TermuxSetupState): TermuxSetupState {
        val settings = _uiState.value.settings
        if (setupState.isReady && !settings.termuxSetupCompleted) {
            settingsRepository.updateSettings(settings.withRuntimeEnabled(LocalRuntimeId.Termux))
        }
        return setupState.copy(
            previouslyConfigured = setupState.previouslyConfigured ||
                settings.termuxSetupCompleted ||
                setupState.isReady,
        )
    }

    private fun TermuxSetupState.withRememberedTermuxConfiguration(): TermuxSetupState =
        if (_uiState.value.settings.termuxSetupCompleted &&
            issue == TermuxSetupIssue.ExternalAppsDisabled
        ) {
            copy(
                issue = TermuxSetupIssue.DispatchFailed,
                detail = "",
                previouslyConfigured = true,
            )
        } else {
            copy(previouslyConfigured = previouslyConfigured || _uiState.value.settings.termuxSetupCompleted)
        }

    private fun syncTermuxSettings() {
        val snapshot = _uiState.value
        bashTool.setRootBackgroundLaunchEnabled(
            snapshot.rootSetupState.isReady ||
                (
                    snapshot.settings.agentModeAuthorizationEnabled &&
                        snapshot.settings.phoneUseAuthorizationMethod == AgentModeAuthorizationMethod.Root
                    ),
        )
        bashTool.setEnvironmentVariables(snapshot.settings.termuxEnvironmentVariables)
    }

    fun refreshAlpineSetup(startPiIfReady: Boolean = false) {
        viewModelScope.launch {
            val setupState = withContext(Dispatchers.IO) {
                runtime.alpineRuntime.inspectSetup()
            }
            _uiState.update { current ->
                current.copy(
                    alpineSetupState = setupState,
                    piCoreSetupState = if (setupState.isReady) {
                        current.piCoreSetupState.copy(
                            isChecking = false,
                            activity = PiCoreSetupActivity.None,
                            bytesPerSecond = 0L,
                        )
                    } else {
                        current.piCoreSetupState
                    },
                )
            }
            if (setupState.isReady) {
                val storedSettings = _uiState.value.settings
                val settings = storedSettings.copy(
                    alpineSetupCompleted = true,
                    enabledRuntimeIds = storedSettings.enabledRuntimeIds + LocalRuntimeId.Alpine,
                )
                if (settings != storedSettings) settingsRepository.updateSettings(settings)
                val verifiedProfiles = withContext(Dispatchers.IO) {
                    settings.alpinePackageProfiles.mapValues { (profileId, profileState) ->
                        if (
                            profileState.installed &&
                            !runtime.alpineRuntime.isPackageProfileInstalled(profileId)
                        ) {
                            profileState.copy(
                                installed = false,
                                installedAtMillis = 0L,
                                lastError = "",
                            )
                        } else {
                            profileState
                        }
                    }
                }
                if (verifiedProfiles != settings.alpinePackageProfiles) {
                    settingsRepository.updateSettings(
                        settings.copy(alpinePackageProfiles = verifiedProfiles)
                    )
                    if (verifiedProfiles["chrome"]?.installed != true) {
                        _uiState.update { current ->
                            current.copy(
                                draftChromeEnabled = false,
                                sessions = current.sessions.map { it.copy(chromeEnabled = false) },
                            )
                        }
                        chatStateStore.updateIf { persisted ->
                            if (persisted.sessions.none { it.chromeEnabled }) return@updateIf null
                            persisted.copy(
                                sessions = persisted.sessions.map { it.copy(chromeEnabled = false) },
                            )
                        }
                    }
                }
                if (startPiIfReady) {
                    refreshPiCoreSetup()
                } else {
                    viewModelScope.launch { syncPiDiscoveredSkills() }
                }
            } else {
                _uiState.update {
                    it.copy(
                        piCoreSetupState = PiCoreSetupState(
                            detail = "Initialize Alpine before starting the agent runtime.",
                        )
                    )
                }
            }
        }
    }

    fun initializeAlpineRuntime(makeDefault: Boolean = true) {
        viewModelScope.launch {
            initializeAlpineRuntimeAfterReset(makeDefault)
        }
    }

    fun retryAlpineRuntimeSetup(makeDefault: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    alpineSetupState = LocalRuntimeSetupState(
                        runtimeId = LocalRuntimeId.Alpine,
                        issue = LocalRuntimeIssue.NotInstalled,
                    ),
                    piCoreSetupState = PiCoreSetupState(
                        isChecking = true,
                        phase = PiCoreSetupPhase.CheckingAlpine,
                        output = "Starting Alpine setup...\n",
                    ),
                )
            }
            val resetFailure = try {
                withContext(Dispatchers.IO) {
                    runtime.alpineChromeController.stop()
                    runtime.piKernelBridge.stop()
                    runtime.alpineRuntime.reset()
                }
                null
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                error
            }
            if (resetFailure != null) {
                val detail = resetFailure.userFacingMessage()
                _uiState.update { current ->
                    current.copy(
                        alpineSetupState = LocalRuntimeSetupState(
                            runtimeId = LocalRuntimeId.Alpine,
                            issue = LocalRuntimeIssue.Failed,
                            detail = detail,
                        ),
                        piCoreSetupState = current.piCoreSetupState.copy(
                            isChecking = false,
                            phase = PiCoreSetupPhase.Failed,
                            failedAtPhase = PiCoreSetupPhase.CheckingAlpine,
                            detail = detail,
                            output = appendSetupOutput(
                                current.piCoreSetupState.output,
                                "Setup failed: $detail\n",
                            ),
                        ),
                    )
                }
                emitTransientMessage(UiText.Raw(detail))
                return@launch
            }
            val settings = _uiState.value.settings
            val remainingRuntimeIds = settings.enabledRuntimeIds - LocalRuntimeId.Alpine
            settingsRepository.updateSettings(
                settings.copy(
                    alpineSetupCompleted = false,
                    alpinePackageProfiles = emptyMap(),
                    enabledRuntimeIds = remainingRuntimeIds,
                    defaultRuntimeId = if (settings.defaultRuntimeId == LocalRuntimeId.Alpine) {
                        remainingRuntimeIds.firstOrNull()
                    } else {
                        settings.defaultRuntimeId
                    },
                )
            )
            _uiState.update { current ->
                current.copy(
                    alpinePackageInstallProgress = emptyMap(),
                    draftChromeEnabled = false,
                    sessions = current.sessions.map { it.copy(chromeEnabled = false) },
                )
            }
            chatStateStore.updateIf { persisted ->
                if (persisted.sessions.none { it.chromeEnabled }) return@updateIf null
                persisted.copy(
                    sessions = persisted.sessions.map { it.copy(chromeEnabled = false) },
                )
            }
            initializeAlpineRuntimeAfterReset(makeDefault)
        }
    }

    private suspend fun initializeAlpineRuntimeAfterReset(makeDefault: Boolean) {
        _uiState.update { current ->
            current.copy(
                piCoreSetupState = PiCoreSetupState(
                    isChecking = true,
                    phase = PiCoreSetupPhase.CheckingAlpine,
                    output = "Starting Alpine setup...\n",
                )
            )
        }
        val setupState = withContext(Dispatchers.IO) {
            runtime.alpineRuntime.initialize { progress ->
                applyPiCoreSetupUpdate(
                    PiCoreSetupUpdate(
                        phase = PiCoreSetupPhase.CheckingAlpine,
                        activity = when (progress.activity) {
                            AlpineSetupActivity.Extracting -> PiCoreSetupActivity.Extracting
                            AlpineSetupActivity.Downloading -> PiCoreSetupActivity.Downloading
                            AlpineSetupActivity.Installing -> PiCoreSetupActivity.None
                            AlpineSetupActivity.None -> PiCoreSetupActivity.None
                        },
                        bytesPerSecond = progress.bytesPerSecond,
                        output = progress.output,
                    )
                )
            }
        }
        if (setupState.isReady) {
            settingsRepository.updateSettings(
                _uiState.value.settings.withRuntimeEnabled(
                    runtimeId = LocalRuntimeId.Alpine,
                    makeDefault = makeDefault,
                )
            )
        }
        _uiState.update { current -> current.copy(alpineSetupState = setupState) }
        if (setupState.isReady) {
            _uiState.update { current ->
                current.copy(
                    piCoreSetupState = current.piCoreSetupState.copy(
                        isChecking = false,
                        activity = PiCoreSetupActivity.None,
                        bytesPerSecond = 0L,
                    ),
                )
            }
            refreshPiCoreSetup()
        } else {
            _uiState.update { current ->
                current.copy(
                    piCoreSetupState = current.piCoreSetupState.copy(
                        isChecking = false,
                        phase = PiCoreSetupPhase.Failed,
                        failedAtPhase = PiCoreSetupPhase.CheckingAlpine,
                        detail = setupState.detail,
                        activity = PiCoreSetupActivity.None,
                        bytesPerSecond = 0L,
                        output = appendSetupOutput(
                            current.piCoreSetupState.output,
                            "Setup failed: ${setupState.detail}\n",
                        ),
                    )
                )
            }
        }
        emitTransientMessage(UiText.Raw(setupState.detail.ifBlank { "Alpine runtime status refreshed." }))
    }

    private suspend fun refreshPiCoreSetup() {
        if (_uiState.value.piCoreSetupState.isChecking) return
        _uiState.update {
            it.copy(
                piCoreSetupState = PiCoreSetupState(
                    isChecking = true,
                    phase = PiCoreSetupPhase.CheckingAlpine,
                    output = it.piCoreSetupState.output.ifBlank { "Starting agent runtime setup...\n" },
                )
            )
        }
        runCatchingPreservingCancellation {
            withContext(Dispatchers.IO) {
                runtime.piKernelBridge.ping(::applyPiCoreSetupUpdate)
            }
        }.fold(
            onSuccess = { payload ->
                _uiState.update {
                    it.copy(
                        piCoreSetupState = PiCoreSetupState(
                            isReady = true,
                            phase = PiCoreSetupPhase.Ready,
                            nodeVersion = payload.optString("node_version"),
                            bridgeVersion = payload.optString("bridge_version"),
                            output = appendSetupOutput(
                                it.piCoreSetupState.output,
                                "AI engine setup complete.\n",
                            ),
                        )
                    )
                }
                syncPiDiscoveredSkills()
            },
            onFailure = { throwable ->
                if (throwable is CancellationException) throw throwable
                _uiState.update { current ->
                    current.copy(
                        piCoreSetupState = PiCoreSetupState(
                            phase = PiCoreSetupPhase.Failed,
                            failedAtPhase = current.piCoreSetupState.phase,
                            detail = throwable.userFacingMessage(),
                            output = appendSetupOutput(
                                current.piCoreSetupState.output,
                                "Setup failed: ${throwable.userFacingMessage()}\n",
                            ),
                        )
                    )
                }
            },
        )
    }

    private suspend fun syncPiDiscoveredSkills() {
        runCatchingPreservingCancellation {
            val response = piKernelBridge.listDiscoveredSkills()
            val skills = response.optJSONArray("skills") ?: return@runCatchingPreservingCancellation
            val discovered = buildList {
                for (index in 0 until skills.length()) {
                    val item = skills.optJSONObject(index) ?: continue
                    val guestFilePath = item.optString("file_path").trim()
                    val guestBaseDir = item.optString("base_dir").trim()
                    if (guestFilePath.isBlank() || guestBaseDir.isBlank()) continue
                    val hostFile = runtime.alpineRuntime.resolveWorkspaceHostPath(guestFilePath)?.hostFile
                        ?: runtime.alpineRuntime.resolveGuestPath(guestFilePath)
                    val hostRoot = runtime.alpineRuntime.resolveWorkspaceHostPath(guestBaseDir)?.hostFile
                        ?: runtime.alpineRuntime.resolveGuestPath(guestBaseDir)
                    if (!hostFile.isFile || !hostRoot.isDirectory) continue
                    add(
                        PiDiscoveredSkillSource(
                            guestFilePath = guestFilePath,
                            guestBaseDir = guestBaseDir,
                            hostFile = hostFile,
                            hostRoot = hostRoot,
                        )
                    )
                }
            }
            skillManager.syncPiDiscoveredSkills(discovered).getOrThrow()
        }
    }

    fun resetAlpineRuntime() {
        viewModelScope.launch {
            val setupState = withContext(Dispatchers.IO) {
                runtime.alpineChromeController.stop()
                runtime.alpineRuntime.reset()
            }
            val settings = _uiState.value.settings
            settingsRepository.updateSettings(
                settings.copy(
                    enabledRuntimeIds = settings.enabledRuntimeIds - LocalRuntimeId.Alpine,
                    defaultRuntimeId = if (settings.defaultRuntimeId == LocalRuntimeId.Alpine) {
                        (settings.enabledRuntimeIds - LocalRuntimeId.Alpine).firstOrNull()
                    } else {
                        settings.defaultRuntimeId
                    },
                    alpineSetupCompleted = false,
                    alpinePackageProfiles = emptyMap(),
                )
            )
            _uiState.update { current ->
                current.copy(
                    alpineSetupState = setupState,
                    alpinePackageInstallProgress = emptyMap(),
                    draftChromeEnabled = false,
                    sessions = current.sessions.map { it.copy(chromeEnabled = false) },
                )
            }
            chatStateStore.updateIf { persisted ->
                if (persisted.sessions.none { it.chromeEnabled }) return@updateIf null
                persisted.copy(
                    sessions = persisted.sessions.map { it.copy(chromeEnabled = false) },
                )
            }
        }
    }

    fun installAlpinePackageProfile(profileId: String) {
        if (_uiState.value.alpinePackageInstallProgress.containsKey(profileId)) return
        viewModelScope.launch {
            _uiState.update { current ->
                current.copy(
                    alpinePackageInstallProgress = current.alpinePackageInstallProgress +
                        (
                            profileId to AlpineSetupProgress(
                                activity = AlpineSetupActivity.Downloading,
                            )
                            ),
                )
            }
            val installState = try {
                withContext(Dispatchers.IO) {
                    runtime.alpineRuntime.installPackageProfile(profileId) { progress ->
                        _uiState.update { current ->
                            val previous = current.alpinePackageInstallProgress[profileId]
                            val merged = progress.copy(
                                bytesPerSecond = progress.bytesPerSecond.takeIf { it > 0L }
                                    ?: previous?.bytesPerSecond
                                    ?: 0L,
                                progressPercent = progress.progressPercent
                                    ?: previous?.progressPercent,
                            )
                            current.copy(
                                alpinePackageInstallProgress =
                                    current.alpinePackageInstallProgress + (profileId to merged),
                            )
                        }
                    }
                }
            } catch (throwable: Throwable) {
                if (throwable is CancellationException) throw throwable
                LocalRuntimeSetupState(
                    runtimeId = LocalRuntimeId.Alpine,
                    issue = LocalRuntimeIssue.Failed,
                    detail = throwable.userFacingMessage(),
                )
            } finally {
                _uiState.update { current ->
                    current.copy(
                        alpinePackageInstallProgress =
                            current.alpinePackageInstallProgress - profileId,
                    )
                }
            }
            val profileState = if (installState.isReady) {
                PackageProfileState(
                    profileId = profileId,
                    installed = true,
                    installedAtMillis = System.currentTimeMillis(),
                    lastError = "",
                )
            } else {
                PackageProfileState(
                    profileId = profileId,
                    installed = false,
                    installedAtMillis = 0L,
                    lastError = installState.detail.ifBlank { "Install failed." },
                )
            }
            val settings = _uiState.value.settings
            settingsRepository.updateSettings(
                settings.copy(
                    alpinePackageProfiles = settings.alpinePackageProfiles + (profileId to profileState),
                )
            )
            val runtimeState = withContext(Dispatchers.IO) {
                runtime.alpineRuntime.inspectSetup()
            }
            _uiState.update { current -> current.copy(alpineSetupState = runtimeState) }
            emitTransientMessage(UiText.Raw(installState.detail.ifBlank { "Alpine package profile updated." }))
        }
    }

    suspend fun createAlpineTerminalLaunchSpec(): Result<AlpineTerminalLaunchSpec> =
        withContext(Dispatchers.IO) {
            runCatchingPreservingCancellation { runtime.alpineRuntime.createTerminalLaunchSpec() }
        }

    suspend fun startAlpineChrome(): Result<Unit> =
        runtime.alpineChromeController.startBrowser()

    suspend fun shouldShowAlpineChromeKeyboard(x: Int, y: Int): Result<Boolean> =
        runtime.alpineChromeController.shouldShowKeyboardAfterClick(x, y)

    fun setDefaultRuntime(runtimeId: LocalRuntimeId) {
        viewModelScope.launch {
            val settings = _uiState.value.settings
            settingsRepository.updateSettings(
                settings.copy(
                    enabledRuntimeIds = settings.enabledRuntimeIds + runtimeId,
                    defaultRuntimeId = runtimeId,
                )
            )
        }
    }

    fun refreshAgentModeAuthorization() {
        val settings = _uiState.value.settings
        refreshAgentModeAuthorization(
            enabled = settings.agentModeAuthorizationEnabled,
            method = settings.agentModeAuthorizationMethod,
        )
    }

    fun refreshAgentModeAuthorization(
        enabled: Boolean,
        method: AgentModeAuthorizationMethod,
    ) {
        viewModelScope.launch {
            agentModeController.refreshAuthorization(
                _uiState.value.settings.copy(
                    agentModeAuthorizationEnabled = enabled,
                    agentModeAuthorizationMethod = method,
                )
            )
        }
    }

    fun requestShizukuPermission() {
        _uiState.update { current ->
            current.copy(agentModeAuthorizationState = agentModeController.requestShizukuPermission())
        }
    }

    fun trackTermuxSetupStarted(source: String) {
        pendingTermuxSetupSource = source
        captureAnalyticsEvent(
            event = "termux setup started",
            properties = mapOf(
                "source" to source,
                "current_issue" to _uiState.value.termuxSetupState.issue.name.lowercase(),
                "is_ready" to _uiState.value.termuxSetupState.isReady,
            ),
        )
    }

    fun trackPermissionRequested(
        permission: String,
        source: String,
    ) {
        captureAnalyticsEvent(
            event = "permission requested",
            properties = mapOf(
                "permission" to permission,
                "source" to source,
            ),
        )
    }

    fun trackPermissionResult(
        permission: String,
        granted: Boolean,
        source: String,
        result: String = if (granted) "granted" else "denied",
    ) {
        captureAnalyticsEvent(
            event = "permission result",
            properties = mapOf(
                "permission" to permission,
                "source" to source,
                "granted" to granted,
                "result" to result,
            ),
        )
    }

    fun checkForUpdates() {
        checkForUpdates(manual = true, forceAvailable = false)
    }

    fun forceUpdateCheckForTesting() {
        checkForUpdates(manual = true, forceAvailable = true)
    }

    fun dismissUpdateAvailableDialog() {
        _uiState.update { current ->
            current.copy(
                appUpdate = current.appUpdate.copy(showAvailableDialog = false)
            )
        }
    }

    fun downloadAndInstallUpdate() {
        val release = _uiState.value.appUpdate.availableRelease ?: return
        if (_uiState.value.appUpdate.isDownloading) return

        _uiState.update { current ->
            current.copy(
                appUpdate = current.appUpdate.copy(
                    isDownloading = true,
                    downloadProgress = null,
                )
            )
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatchingPreservingCancellation {
                    appUpdateManager.downloadApk(release) { progress ->
                        _uiState.update { current ->
                            current.copy(
                                appUpdate = current.appUpdate.copy(downloadProgress = progress)
                            )
                        }
                    }
                }
            }
            result
                .onSuccess { installUri ->
                    _uiState.update { current ->
                        current.copy(
                            appUpdate = current.appUpdate.copy(
                                isDownloading = false,
                                downloadProgress = null,
                                pendingInstallUri = installUri.toString(),
                                showAvailableDialog = false,
                            )
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update { current ->
                        current.copy(
                            appUpdate = current.appUpdate.copy(
                                isDownloading = false,
                                downloadProgress = null,
                            )
                        )
                    }
                    emitTransientMessage(uiString(R.string.message_update_download_failed, throwable.userFacingMessage()))
                }
        }
    }

    fun consumePendingUpdateInstallUri() {
        _uiState.update { current ->
            current.copy(
                appUpdate = current.appUpdate.copy(pendingInstallUri = "")
            )
        }
    }

    fun stopAgentModeDisplay() {
        agentModeController.stopDisplay()
    }

    fun refreshAgentModeDisplays() {
        refreshAgentModeDisplays(_uiState.value.settings.agentModeAuthorizationMethod)
    }

    fun refreshAgentModeDisplays(method: AgentModeAuthorizationMethod) {
        viewModelScope.launch {
            agentModeController.refreshDisplays(
                _uiState.value.settings.copy(agentModeAuthorizationMethod = method)
            )
        }
    }

    fun attachAgentModePreviewSurface(surface: Surface) {
        viewModelScope.launch {
            agentModeController.attachPreviewSurface(_uiState.value.settings, surface)
        }
    }

    fun detachAgentModePreviewSurface(surface: Surface) {
        viewModelScope.launch {
            agentModeController.detachPreviewSurface(_uiState.value.settings, surface)
        }
    }

    fun updateDraftInput(value: String) {
        if (value != _uiState.value.draftInput) {
            sessionSelection.cancel()
            keepStartupDraft()
        }
        _uiState.update { current ->
            current.copy(
                draftInput = value,
                showStarterPromptHint = if (
                    current.showStarterPromptHint && value != current.draftInput
                ) {
                    false
                } else {
                    current.showStarterPromptHint
                },
            )
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            settingsRepository.updateOnboardingSeenVersion(CurrentOnboardingVersion)
            _uiState.update { current ->
                current.copy(
                    currentScreen = AppScreen.Chat,
                    isStartupRouteResolved = true,
                    isOnboardingReplay = false,
                    onboardingStep = OnboardingStep.Landing,
                    onboardingReturnScreen = AppScreen.Chat,
                )
            }
        }
    }

    fun openOnboardingFromSettings() {
        _uiState.update { current ->
            current.copy(
                currentScreen = AppScreen.Onboarding,
                isOnboardingReplay = true,
                onboardingStep = OnboardingStep.Landing,
                onboardingReturnScreen = AppScreen.Settings,
            )
        }
    }

    fun openFollowUpOnboardingFromSettings() {
        _uiState.update { current ->
            current.copy(
                currentScreen = AppScreen.Onboarding,
                isOnboardingReplay = true,
                onboardingStep = OnboardingStep.LocalRuntimeChoice,
                onboardingReturnScreen = AppScreen.Settings,
                awaitingFollowUpTour = false,
                showFollowUpTourCard = false,
            )
        }
    }

    fun openDeveloperAlpineSetupPreview() {
        developerAlpineSetupPreviewJob?.cancel()
        _uiState.update { current ->
            current.copy(
                currentScreen = AppScreen.Onboarding,
                isOnboardingReplay = true,
                onboardingStep = OnboardingStep.AlpineSetup,
                onboardingReturnScreen = AppScreen.Settings,
                developerAlpineSetupPreviewState = PiCoreSetupState(),
            )
        }
        restartDeveloperAlpineSetupPreview()
    }

    fun restartDeveloperAlpineSetupPreview() {
        developerAlpineSetupPreviewJob?.cancel()
        _uiState.update { current ->
            if (current.developerAlpineSetupPreviewState == null) {
                current
            } else {
                current.copy(developerAlpineSetupPreviewState = PiCoreSetupState())
            }
        }
        developerAlpineSetupPreviewJob = viewModelScope.launch {
            fun update(
                phase: PiCoreSetupPhase,
                activity: PiCoreSetupActivity = PiCoreSetupActivity.None,
                bytesPerSecond: Long = 0L,
                output: String = "",
            ) {
                _uiState.update { current ->
                    val preview = current.developerAlpineSetupPreviewState ?: return@update current
                    current.copy(
                        developerAlpineSetupPreviewState = preview.copy(
                            isChecking = phase != PiCoreSetupPhase.Ready && phase != PiCoreSetupPhase.Failed,
                            isReady = phase == PiCoreSetupPhase.Ready,
                            phase = phase,
                            activity = activity,
                            bytesPerSecond = bytesPerSecond,
                            output = appendSetupOutput(preview.output, output),
                            nodeVersion = if (phase == PiCoreSetupPhase.Ready) "22.21.1" else preview.nodeVersion,
                            bridgeVersion = if (phase == PiCoreSetupPhase.Ready) "2.0.0-alpha.0" else preview.bridgeVersion,
                        )
                    )
                }
            }

            update(PiCoreSetupPhase.CheckingAlpine, output = "Starting Alpine setup preview...\n")
            delay(700L)
            update(
                phase = PiCoreSetupPhase.CheckingAlpine,
                activity = PiCoreSetupActivity.Extracting,
                bytesPerSecond = 18L * 1024L * 1024L,
                output = "Preparing Alpine runtime files...\n",
            )
            delay(900L)
            val extractionEntries = listOf(
                "bin/busybox",
                "etc/alpine-release",
                "usr/lib/libcrypto.so.3",
                "usr/bin/env",
                "var/lib/apk/world",
            )
            extractionEntries.forEachIndexed { index, path ->
                update(
                    phase = PiCoreSetupPhase.CheckingAlpine,
                    activity = PiCoreSetupActivity.Extracting,
                    bytesPerSecond = (18L + index * 3L) * 1024L * 1024L,
                    output = "Extracting $path\n",
                )
                delay(1_600L)
            }
            update(
                phase = PiCoreSetupPhase.CheckingNode,
                output = "Alpine root filesystem ready.\nChecking node --version...\n",
            )
            delay(1_000L)
            val apkLines = listOf(
                "\$ apk add --no-cache --no-chown nodejs npm",
                "fetch https://dl-cdn.alpinelinux.org/alpine/v3.23/main/aarch64/APKINDEX.tar.gz",
                "(1/8) Installing ca-certificates",
                "(2/8) Installing libuv",
                "(7/8) Installing nodejs",
                "(8/8) Installing npm",
                "OK: 94 MiB in 32 packages",
            )
            apkLines.forEachIndexed { index, line ->
                update(
                    phase = PiCoreSetupPhase.InstallingNode,
                    activity = PiCoreSetupActivity.Downloading,
                    bytesPerSecond = (2_400L + index * 370L) * 1024L,
                    output = "$line\n",
                )
                delay(1_400L)
            }
            update(PiCoreSetupPhase.PreparingBridge, output = "Preparing the AI engine bridge...\n")
            delay(900L)
            update(PiCoreSetupPhase.StartingBridge, output = "Starting node bridge.mjs...\n")
            delay(900L)
            update(PiCoreSetupPhase.VerifyingBridge, output = "Verifying bridge response...\n")
            delay(900L)
            update(PiCoreSetupPhase.Ready, output = "AI engine setup complete.\n")
        }
    }

    fun resumeOnboarding() {
        _uiState.update { current ->
            current.copy(
                currentScreen = AppScreen.Onboarding,
                isOnboardingReplay = true,
                onboardingStep = OnboardingStep.ProviderSetup,
                onboardingReturnScreen = AppScreen.Chat,
            )
        }
    }

    fun closeOnboarding() {
        developerAlpineSetupPreviewJob?.cancel()
        developerAlpineSetupPreviewJob = null
        _uiState.update { current ->
            current.copy(
                currentScreen = current.onboardingReturnScreen,
                isOnboardingReplay = false,
                onboardingStep = OnboardingStep.Landing,
                onboardingReturnScreen = AppScreen.Chat,
                developerAlpineSetupPreviewState = null,
            )
        }
    }

    private fun applyPiCoreSetupUpdate(update: PiCoreSetupUpdate) {
        _uiState.update { current ->
            current.copy(
                piCoreSetupState = current.piCoreSetupState.copy(
                    isChecking = true,
                    phase = update.phase,
                    activity = update.activity,
                    bytesPerSecond = update.bytesPerSecond,
                    output = appendSetupOutput(current.piCoreSetupState.output, update.output),
                )
            )
        }
    }

    private fun appendSetupOutput(
        current: String,
        addition: String,
    ): String {
        if (addition.isEmpty()) return current
        val combined = current + addition
        return if (combined.length <= MaxSetupOutputChars) {
            combined
        } else {
            combined.takeLast(MaxSetupOutputChars)
        }
    }

    fun completeFollowUpOnboarding() {
        captureAnalyticsEvent(
            event = "onboarding follow up completed",
            properties = mapOf(
                "section" to "follow_up",
                "source" to if (_uiState.value.isOnboardingReplay) "replay" else "auto",
                "termux_ready" to _uiState.value.termuxSetupState.isReady,
                "agent_mode_authorized" to _uiState.value.agentModeAuthorizationState.isReady,
                "skill_count" to _uiState.value.installedSkills.size,
                "mcp_server_count" to _uiState.value.mcpServers.size,
            ),
        )
        closeOnboarding()
    }

    fun completeOnboardingProviderSetup(config: LlmProviderConfig) {
        viewModelScope.launch {
            val enabledConfig = config.copy(isEnabled = true)
            settingsRepository.upsertProviderConfig(enabledConfig)
            settingsRepository.setProviderEnabled(enabledConfig.id, true)
            val updatedSettings = _uiState.value.settings.withExplicitDefaultChatModel(enabledConfig)
            val defaultModelKey = updatedSettings.defaultChatModelKey
            settingsRepository.updateSettings(updatedSettings)
            settingsRepository.updateDefaultModelKeys(
                updatedSettings.defaultChatModelKey,
                updatedSettings.defaultTitleModelKey,
                updatedSettings.defaultSummarizingModelKey,
                updatedSettings.defaultNamingModelKey,
                updatedSettings.defaultCompactingModelKey,
            )
            settingsRepository.updateOnboardingSeenVersion(CurrentOnboardingVersion)
            _uiState.update { current ->
                current.copy(
                    currentScreen = AppScreen.Chat,
                    isStartupRouteResolved = true,
                    isOnboardingReplay = false,
                    onboardingStep = OnboardingStep.Landing,
                    onboardingReturnScreen = AppScreen.Chat,
                    currentSessionId = DraftSessionId,
                    draftInput = OnboardingStarterPrompt,
                    draftAttachments = emptyList(),
                    draftSelectedModelKey = defaultModelKey,
                    draftSelectedSkillIds = emptyList(),
                    draftSelectedMcpServerIds = emptyList(),
                    draftAgentModeEnabled = false,
                    draftChromeEnabled = false,
                    draftWorkspaceId = null,
                    editingSessionId = null,
                    editingMessageId = null,
                    showStarterPromptHint = true,
                    awaitingFollowUpTour = true,
                    showFollowUpTourCard = false,
                )
            }
            persistCurrentSessionId(DraftSessionId)
            captureAnalyticsEvent(
                event = "onboarding completed",
                properties = mapOf(
                    "section" to "initial",
                    "provider" to com.zhousl.aether.data.PiProviderCatalog
                        .resolve(enabledConfig.piProviderId).displayName,
                    "provider_id" to enabledConfig.id,
                ),
            )
            captureAnalyticsEvent(
                event = "onboarding initial completed",
                properties = mapOf(
                    "section" to "initial",
                    "provider" to com.zhousl.aether.data.PiProviderCatalog
                        .resolve(enabledConfig.piProviderId).displayName,
                    "provider_id" to enabledConfig.id,
                ),
            )
        }
    }

    fun dismissStarterPromptHint() {
        _uiState.update { current -> current.copy(showStarterPromptHint = false) }
    }

    fun dismissTermuxSetupNotice() {
        viewModelScope.launch {
            settingsRepository.updateSettings(
                _uiState.value.settings.copy(termuxSetupNoticeDismissed = true)
            )
        }
    }

    fun openFollowUpTour() {
        _uiState.update { current ->
            current.copy(
                currentScreen = AppScreen.Onboarding,
                isOnboardingReplay = true,
                onboardingStep = OnboardingStep.LocalRuntimeChoice,
                onboardingReturnScreen = AppScreen.Chat,
                awaitingFollowUpTour = false,
                showFollowUpTourCard = false,
            )
        }
    }


    fun beginDraftAttachmentPick() {
        sessionSelection.cancel()
        keepStartupDraft()
        pickingAttachmentFor = ensureDraftWorkspaceId()
    }

    fun appendDraftAttachments(uris: List<Uri>) {
        val targetSessionId = pickingAttachmentFor ?: return
        pickingAttachmentFor = null
        val owner = _uiState.value
        if (uris.isEmpty() || (owner.draftWorkspaceId != targetSessionId && owner.currentSessionId != targetSessionId)) return
        sessionSelection.cancel()

        viewModelScope.launch {
            val pendingAttachments = withContext(Dispatchers.IO) {
                uris
                    .mapNotNull { uri -> buildPendingDraftAttachment(uri) }
                    .distinctBy { it.uri }
                    .toList()
            }
            if (pendingAttachments.isEmpty() || _uiState.value.let {
                    it.draftWorkspaceId != targetSessionId && it.currentSessionId != targetSessionId
                }
            ) return@launch

            var attachmentsToImport = emptyList<ChatAttachment>()
            _uiState.update { current ->
                val newAttachments = pendingAttachments.filterNot { candidate ->
                    current.draftAttachments.any { existing -> existing.uri == candidate.uri }
                }
                attachmentsToImport = newAttachments
                if (newAttachments.isEmpty()) {
                    current
                } else {
                    current.copy(
                        draftAttachments = current.draftAttachments + newAttachments
                    )
                }
            }

            attachmentsToImport.forEach { attachment ->
                launch(Dispatchers.IO) {
                    importDraftAttachmentToWorkspace(
                        attachment = attachment,
                        sessionId = targetSessionId,
                    )
                }
            }
        }
    }

    fun removeDraftAttachment(attachmentId: String) {
        sessionSelection.cancel()
        _uiState.update { current ->
            current.copy(
                draftAttachments = current.draftAttachments.filterNot { it.id == attachmentId }
            )
        }
    }

    fun pauseGeneration() {
        val snapshot = _uiState.value
        val sessionId = sequenceOf(
            snapshot.currentSessionId,
            snapshot.pendingResponseSessionId,
        )
            .filterNotNull()
            .firstOrNull(sessionExecutionManager::isSessionRunning)
            ?: return
        val finalizedSession = sessionExecutionManager.pauseSession(sessionId) ?: return
        val executionStates = sessionExecutionManager.executionStates.value
        _uiState.update { current -> current.withFinalizedPausedSession(finalizedSession, executionStates) }
    }

    fun openSettings() {
        _uiState.update { it.copy(currentScreen = AppScreen.Settings) }
    }

    fun refreshUsageStatisticsSnapshots() {
        viewModelScope.launch {
            val snapshots = runCatchingPreservingCancellation {
                withContext(Dispatchers.IO) {
                    runtime.chatRepository.getUsageStatisticsSnapshot() + runtime.extensionUsageLedger.snapshots()
                }
            }.getOrElse {
                _chatLoadFailure.value = ChatLoadFailure.Session
                return@launch
            }
            _uiState.update { it.copy(usageStatisticsSnapshots = snapshots) }
        }
    }

    fun closeSettings() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.Chat,
            )
        }
    }

    fun startNewChat() {
        sessionSelection.cancel()
        val snapshot = _uiState.value
        val defaultSkillIds = enabledDefaultSkillIds(snapshot)
        val operation = "chat.new"
        if (
            !modKernel.operations.hasInterceptors(operation) &&
            "operation:$operation" !in aetherAppExtensionManager.state.value.snapshot.eventNames
        ) {
            startNewChatNow(defaultSkillIds)
            return
        }
        viewModelScope.launch {
            val result = dispatchAetherOperation(
                operation = operation,
                payload = JSONObject().put(
                    "selected_skill_ids",
                    JSONArray(defaultSkillIds),
                ),
            )
            if (result.cancelled) return@launch
            val selectedSkillIds = if (result.payload.has("selected_skill_ids")) {
                result.payload.optJSONArray("selected_skill_ids").toStringList()
            } else {
                defaultSkillIds
            }
            withContext(Dispatchers.Main.immediate) {
                startNewChatNow(selectedSkillIds)
            }
        }
    }

    private fun startNewChatNow(
        selectedSkillIds: List<String>,
    ) {
        sessionSelection.cancel()
        loadOlderMessagesJob?.cancel()
        _uiState.update {
            val inheritedModelKey = currentConversationModelKey(it)
            val enabledSkillIds = it.installedSkills
                .filter(InstalledSkill::isEnabled)
                .map(InstalledSkill::id)
                .toSet()
            it.copy(
                currentScreen = AppScreen.Chat,
                currentSessionId = DraftSessionId,
                draftInput = "",
                draftAttachments = emptyList(),
                draftSelectedModelKey = inheritedModelKey,
                draftSelectedSkillIds = selectedSkillIds.filter(enabledSkillIds::contains),
                draftSelectedMcpServerIds = emptyList(),
                draftAgentModeEnabled = false,
                draftChromeEnabled = false,
                draftWorkspaceId = null,
                editingSessionId = null,
                editingMessageId = null,
                unviewedCompletedSessionIds = it.unviewedCompletedSessionIds - DraftSessionId,
                showStarterPromptHint = false,
            )
        }
        persistCurrentSessionId(DraftSessionId)
        captureAnalyticsEvent(event = "conversation started")
    }

    private fun initializeStartupDraftModelIfReady() {
        if (didInitializeStartupDraftModel) return
        var sessionToPersist: Pair<String, String>? = null
        _uiState.update { current ->
            val options = current.providerConfigs.availableModelOptions()
            if (
                !current.isStartupRouteResolved ||
                !didReceiveInitialChatState ||
                options.isEmpty()
            ) return@update current
            didInitializeStartupDraftModel = true
            val defaultModelKey = resolveDefaultChatModelKey(current.settings, current.providerConfigs)
            if (current.currentSessionId == DraftSessionId) {
                current.copy(draftSelectedModelKey = defaultModelKey)
            } else {
                sessionToPersist = current.currentSessionId to defaultModelKey
                current.copy(
                    sessions = current.sessions.map { session ->
                        if (session.id == current.currentSessionId) {
                            session.copy(selectedModelKey = defaultModelKey)
                        } else {
                            session
                        }
                    },
                )
            }
        }
        sessionToPersist?.let { (sessionId, defaultModelKey) ->
            persistSessionMutation(sessionId) { session ->
                if (session.selectedModelKey == defaultModelKey) null
                else session.copy(selectedModelKey = defaultModelKey)
            }
        }
    }

    private fun initializeStartupDraftSkillsIfReady() {
        if (didInitializeStartupDraftSkills) return
        _uiState.update { current ->
            if (!current.isStartupRouteResolved) return@update current
            if (current.currentSessionId != DraftSessionId) {
                didInitializeStartupDraftSkills = true
                return@update current
            }
            if (current.draftSelectedSkillIds.isNotEmpty()) {
                didInitializeStartupDraftSkills = true
                return@update current
            }
            val enabledIds = current.installedSkills
                .filter(InstalledSkill::isEnabled)
                .map(InstalledSkill::id)
                .toSet()
            val selectedDefaults = current.settings.defaultSelectedSkillIds
                .filter(enabledIds::contains)
            if (
                current.settings.defaultSelectedSkillIds.isNotEmpty() &&
                selectedDefaults.isEmpty()
            ) {
                return@update current
            }
            didInitializeStartupDraftSkills = true
            current.copy(draftSelectedSkillIds = selectedDefaults)
        }
    }

    private fun currentConversationModelKey(state: AetherUiState): String {
        val options = state.providerConfigs.availableModelOptions()
        val selectedKey = state.sessions
            .firstOrNull { it.id == state.currentSessionId }
            ?.selectedModelKey
            ?: state.draftSelectedModelKey
        return selectedKey.takeIf { key -> options.any { it.key == key } }
            ?: resolveDefaultChatModelKey(state.settings, state.providerConfigs)
    }

    fun dismissChatLoadFailure() {
        chatStateStore.dismissFailure()
        _chatLoadFailure.value = null
    }

    fun retryChatHistory() {
        val failure = _chatLoadFailure.value
        dismissChatLoadFailure()
        viewModelScope.launch {
            when (failure) {
                ChatLoadFailure.Save -> runCatchingPreservingCancellation { chatStateStore.flush() }
                    .onFailure { _chatLoadFailure.value = ChatLoadFailure.Save }
                ChatLoadFailure.History -> {
                    if (!chatStateStore.retryInitialLoad()) _chatLoadFailure.value = ChatLoadFailure.History
                }
                else -> Unit
            }
        }
    }

    private fun keepStartupDraft() {
        if (!chatStateStore.ready.value && _uiState.value.currentSessionId == DraftSessionId) {
            persistCurrentSessionId(DraftSessionId)
        }
    }

    private suspend fun loadSessionForDisplay(sessionId: String, event: String): ChatSession? {
        val result = runCatchingPreservingCancellation {
            withContext(Dispatchers.IO) {
                chatStateStore.flush()
                runtime.chatRepository.getSessionTail(sessionId)
            }
        }
        currentCoroutineContext().ensureActive()
        val failure = result.chatLoadFailure() ?: return result.getOrNull()
        if (chatStateStore.failure.value == ChatLoadFailure.Save) {
            _chatLoadFailure.value = ChatLoadFailure.Save
            return null
        }
        result.exceptionOrNull()?.let { throwable ->
            diagnosticLogger.exception(
                category = "storage",
                event = event,
                throwable = throwable,
                level = "warn",
                sessionId = sessionId,
            )
        }
        _chatLoadFailure.value = failure
        return null
    }

    fun selectSession(sessionId: String) {
        viewModelScope.launch { selectSessionAndAwait(sessionId) }
    }

    private suspend fun selectSessionAndAwait(sessionId: String): Boolean =
        sessionSelection.select {
            val previous = _uiState.value
            val target = previous.sessions.firstOrNull { it.id == sessionId }
            if (sessionId != DraftSessionId && target == null) return@select false
            if (previous.currentSessionId == sessionId && target?.hasUnloadedHistory() != true) {
                _uiState.update { it.copy(currentScreen = AppScreen.Chat) }
                return@select true
            }
            // Keep the current conversation and its draft intact until the new one is ready.
            val loadedSession = when {
                target == null -> null
                !target.hasUnloadedHistory() -> target
                else -> loadSessionForDisplay(sessionId, "session_selection_hydration_failed") ?: return@select false
            }
            val latest = _uiState.value
            if (latest.currentSessionId != previous.currentSessionId || latest.draftInput != previous.draftInput ||
                latest.draftAttachments != previous.draftAttachments ||
                latest.editingMessageId != previous.editingMessageId ||
                (target != null && latest.sessions.none { it.id == sessionId })
            ) return@select false
            val selected = persistSessionSelection(sessionId, loadedSession) ?: return@select false
            loadOlderMessagesJob?.cancel()
            _uiState.update { current ->
                current.copy(
                    currentScreen = AppScreen.Chat,
                    sessions = selected.sessions,
                    loadingOlderMessagesSessionId = null,
                    olderMessagesFailedSessionId = null,
                    currentSessionId = sessionId,
                    draftInput = "",
                    draftAttachments = emptyList(),
                    draftSelectedModelKey = "",
                    draftSelectedSkillIds = emptyList(),
                    draftSelectedMcpServerIds = emptyList(),
                    draftAgentModeEnabled = false,
                    draftChromeEnabled = false,
                    draftWorkspaceId = null,
                    editingSessionId = null,
                    editingMessageId = null,
                    unviewedCompletedSessionIds = current.unviewedCompletedSessionIds - sessionId,
                    showStarterPromptHint = false,
                )
            }
            _uiState.value.currentSessionId == sessionId
        }

    fun loadOlderMessages(sessionId: String = _uiState.value.currentSessionId) {
        if (sessionId == DraftSessionId) return
        val snapshot = _uiState.value
        val session = snapshot.sessions.firstOrNull { it.id == sessionId } ?: return
        if (snapshot.currentSessionId != sessionId || !session.hasOlderMessages || session.hasUnloadedHistory()) return
        if (snapshot.loadingOlderMessagesSessionId == sessionId && loadOlderMessagesJob?.isActive == true) return
        val beforePosition = session.loadedFromPosition
        _uiState.update { current ->
            if (current.currentSessionId != sessionId) current
            else current.copy(loadingOlderMessagesSessionId = sessionId, olderMessagesFailedSessionId = null)
        }
        loadOlderMessagesJob = viewModelScope.launch {
            try {
                val (newLoadedFromPosition, olderMessages) = runCatchingPreservingCancellation {
                    withContext(Dispatchers.IO) {
                        runtime.chatRepository.loadOlderMessagesForSession(
                            sessionId = sessionId,
                            beforePosition = beforePosition,
                        )
                    }
                }.getOrElse { throwable ->
                    if (throwable is CancellationException) throw throwable
                    _uiState.update { current ->
                        if (current.currentSessionId == sessionId) current.copy(olderMessagesFailedSessionId = sessionId)
                        else current
                    }
                    diagnosticLogger.exception(
                        category = "storage",
                        event = "load_older_messages_failed",
                        throwable = throwable,
                        level = "warn",
                        sessionId = sessionId,
                    )
                    return@launch
                }
                val merged = chatStateStore.mergeLoadedOlderMessages(
                    sessionId = sessionId,
                    olderMessages = olderMessages,
                    newLoadedFromPosition = newLoadedFromPosition,
                )
                if (merged != null) {
                    _uiState.update { current ->
                        if (current.sessions.none { it.id == sessionId }) {
                            current
                        } else {
                            current.copy(
                                sessions = replaceOrPrependSession(current.sessions, merged),
                            )
                        }
                    }
                }
            } finally {
                _uiState.update { current ->
                    if (current.loadingOlderMessagesSessionId == sessionId) {
                        current.copy(loadingOlderMessagesSessionId = null)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun renameSession(
        sessionId: String,
        title: String,
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isBlank()) return
        updateSession(sessionId) { session ->
            if (session.title == trimmedTitle && session.hasCustomTitle) {
                null
            } else {
                session.copy(
                    title = trimmedTitle.take(80),
                    hasCustomTitle = true,
                )
            }
        }
    }

    fun deleteSession(sessionId: String) {
        if (sessionExecutionManager.isSessionRunning(sessionId)) {
            emitTransientMessage(uiString(R.string.message_pause_before_deleting_session))
            return
        }
        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        deleteChatHistory(session, trimFrom = null)
    }

    private fun deleteChatHistory(session: ChatSession, trimFrom: Int?) {
        sessionSelection.cancel()
        val sessionId = session.id
        val deletingSession = trimFrom == null || (trimFrom == 0 && !session.hasOlderMessages)
        val original = _uiState.value
        viewModelScope.launch {
            // Resolve file ownership first. A failed lookup leaves the conversation intact.
            val (paths, agentFile) = runCatchingPreservingCancellation {
                withContext(Dispatchers.IO) {
                    chatStateStore.flush()
                    val repository = runtime.chatRepository
                    if (deletingSession) {
                        repository.getUnreferencedWorkspaceFilePathsForDeletedSession(sessionId) to
                            repository.getAgentSessionMetadata(sessionId)?.jsonlPath.orEmpty()
                    } else {
                        val removedIds = session.messages.drop(checkNotNull(trimFrom)).map { it.id }
                        repository.getUnreferencedWorkspaceFilePathsForDeletedMessages(sessionId, removedIds) to ""
                    }
                }
            }.getOrElse {
                _chatLoadFailure.value = chatStateStore.failure.value ?: ChatLoadFailure.Delete
                return@launch
            }
            val intent = if (deletingSession) PersistedChatWriteIntent.DeleteSession else PersistedChatWriteIntent.SyncSnapshot
            val updated = chatStateStore.updateIf(intent) { persisted ->
                if (sessionExecutionManager.isSessionRunning(sessionId)) return@updateIf null
                persisted.afterHistoryDeletion(session, trimFrom)
            } ?: run {
                _chatLoadFailure.value = ChatLoadFailure.Delete
                return@launch
            }
            sessionSelection.cancel()
            _uiState.update { current ->
                val editing = current.editingSessionId == sessionId
                val clearDraft = editing && current.editingMessageId == original.editingMessageId &&
                    current.draftInput == original.draftInput && current.draftAttachments == original.draftAttachments
                val removedCurrent = deletingSession && original.currentSessionId == sessionId &&
                    updated.currentSessionId == DraftSessionId
                current.copy(
                    sessions = updated.sessions,
                    currentSessionId = updated.currentSessionId,
                    draftInput = if (clearDraft) "" else current.draftInput,
                    draftAttachments = if (clearDraft) emptyList() else current.draftAttachments,
                    draftWorkspaceId = if (clearDraft) null else current.draftWorkspaceId,
                    editingSessionId = if (editing) null else current.editingSessionId,
                    editingMessageId = if (editing) null else current.editingMessageId,
                    draftSelectedSkillIds = if (removedCurrent) emptyList() else current.draftSelectedSkillIds,
                    draftSelectedMcpServerIds = if (removedCurrent) emptyList() else current.draftSelectedMcpServerIds,
                    unviewedCompletedSessionIds = current.unviewedCompletedSessionIds - sessionId,
                    showStarterPromptHint = false,
                )
            }
            // The queue retains failed writes. Never delete a file while the database
            // still references it, even if a retry has already been scheduled.
            if (runCatchingPreservingCancellation { chatStateStore.flush() }.isFailure) return@launch
            if (deletingSession) {
                if (chatStateStore.state.value.sessions.any { it.id == sessionId }) return@launch
                cleanDeletedSession(sessionId, agentFile, paths)
                captureAnalyticsEvent(event = "conversation deleted")
            } else {
                if (trimFrom == 0) loadOlderMessages(sessionId)
                scheduleSessionRuntimeDataCleanup(
                    sessionIds = emptyList(),
                    sharedWorkspaceFilePaths = paths,
                    mode = _uiState.value.settings.agentWorkspaceMode,
                )
            }
        }
    }

    fun exportSessionToUri(
        sessionId: String,
        destinationUri: Uri,
    ) {
        viewModelScope.launch {
            val didExport = runDataExport {
                chatStateStore.flush()
                val session = runtime.chatRepository.getSessionWithMessages(sessionId) ?: return@runDataExport false
                val piSession = runCatchingPreservingCancellation { piKernelBridge.exportSessionJsonl(sessionId) }.getOrNull()
                val piPath = piSession?.optString("exported_path").orEmpty()
                val piJsonl = piPath.takeIf(String::isNotBlank)
                    ?.let { path -> runCatchingPreservingCancellation { runtime.alpineRuntime.resolveGuestPath(path).readText(Charsets.UTF_8) }.getOrNull() }
                writeTextToUri(
                    uri = destinationUri,
                    text = JSONObject().apply {
                        put("schemaVersion", 1)
                        put("exportType", "session")
                        put("exportedAtMillis", System.currentTimeMillis())
                        put("session", session.copy(messages = syncActiveBranches(session.messages)).toJson())
                        put("piSession", JSONObject().apply {
                            put("sessionId", sessionId)
                            put("jsonlPath", piPath)
                            put("jsonl", piJsonl ?: "")
                        })
                    }.toString(2),
                )
            }
            emitTransientMessage(uiString(if (didExport) R.string.message_session_exported else R.string.message_session_export_failed))
        }
    }

    fun exportAllDataToUri(destinationUri: Uri) {
        val snapshot = _uiState.value
        viewModelScope.launch {
            val didExport = runDataExport {
                chatStateStore.flush()
                val sessions = runtime.chatRepository.getSessionsWithMessages()
                writeTextToUri(
                    uri = destinationUri,
                    text = buildFullAppExportJson(snapshot, sessions).toString(2),
                )
            }
            emitTransientMessage(uiString(if (didExport) R.string.message_app_data_exported else R.string.message_app_data_export_failed))
        }
    }

    fun exportLogsToUri(destinationUri: Uri) {
        val snapshot = _uiState.value
        viewModelScope.launch {
            diagnosticLogger.event(
                category = "export",
                event = "diagnostic_export_start",
                details = mapOf(
                    "screen" to snapshot.currentScreen.name,
                    "session_count" to snapshot.sessions.size,
                ),
            )
            val didExport = runDataExport {
                writeTextToUri(
                    uri = destinationUri,
                    text = buildDiagnosticLogText(snapshot),
                )
            }
            diagnosticLogger.event(
                category = "export",
                event = if (didExport) "diagnostic_export_end" else "diagnostic_export_failed",
                level = if (didExport) "info" else "warn",
            )
            emitTransientMessage(uiString(if (didExport) R.string.message_logs_exported else R.string.message_logs_export_failed))
        }
    }

    fun importAllDataFromUri(sourceUri: Uri) {
        sessionSelection.cancel()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatchingPreservingCancellation {
                    val rawValue = readTextFromUri(sourceUri)
                    val json = JSONObject(rawValue)
                    val decodedSessions = parseChatSessionsForRestore(json)
                    chatStateStore.flush()
                    val importedSkills = skillManager.importSkillBundles(json.optJSONArray("skillBundles"))
                    json.optJSONObject("extensionArchive")?.let { archive ->
                        piExtensionManager.restoreArchive(archive)
                    }
                    parseFullAppImport(json, importedSkills, decodedSessions)
                }
            }
            result
                .mapCatching { imported ->
                    settingsRepository.replaceImportedSettings(
                        settings = imported.settings,
                        providerConfigs = imported.providerConfigs,
                    )
                    extensionsRepository.updateInstalledSkills(imported.installedSkills)
                    sessionSelection.cancel()
                    loadOlderMessagesJob?.cancel()
                    chatStateStore.updateAndFlush(
                        writeIntent = PersistedChatWriteIntent.ReplaceFromImport,
                    ) {
                        it.copy(
                            sessions = imported.sessions.map { session ->
                                session.copy(activeMcpServerIds = emptyList())
                            },
                            currentSessionId = imported.currentSessionId,
                        )
                    }
                    _uiState.update { current ->
                        current.copy(
                            sessions = imported.sessions.map { session ->
                                session.copy(activeMcpServerIds = emptyList())
                            },
                            currentSessionId = imported.currentSessionId,
                            draftInput = "",
                            draftAttachments = emptyList(),
                            draftSelectedModelKey = "",
                            draftSelectedSkillIds = emptyList(),
                            draftSelectedMcpServerIds = emptyList(),
                            draftAgentModeEnabled = false,
                            draftChromeEnabled = false,
                            draftWorkspaceId = null,
                            editingSessionId = null,
                            editingMessageId = null,
                            unviewedCompletedSessionIds = emptySet(),
                            mcpServers = emptyList(),
                        )
                    }
                    // Pi metadata has a foreign key to the restored conversation.
                    val restoredIds = imported.sessions.mapTo(hashSetOf()) { it.id }
                    imported.piSessions.forEach { (sessionId, jsonl) ->
                        if (sessionId !in restoredIds) return@forEach
                        runCatchingPreservingCancellation {
                            val importedPi = piKernelBridge.importSessionJsonl(sessionId, jsonl)
                            val path = importedPi.optString("session_file")
                            runtime.chatRepository.upsertAgentSessionMetadata(
                                chatSessionId = sessionId,
                                piSessionId = sessionId,
                                jsonlPath = path,
                                runtime = imported.settings.defaultRuntimeId?.storageValue.orEmpty(),
                                migrationVersion = 2,
                            )
                        }.onFailure { throwable ->
                            diagnosticLogger.exception(
                                category = "pi_bridge",
                                event = "import_session_jsonl_failed",
                                throwable = throwable,
                                level = "warn",
                                sessionId = sessionId,
                            )
                        }
                    }
                    refreshPiExtensionState(loadCatalog = false)
                    emitTransientMessage(uiString(R.string.message_app_data_imported))
                }
                .onFailure { throwable ->
                    if (throwable is CancellationException) throw throwable
                    emitTransientMessage(uiString(R.string.message_app_data_import_failed, throwable.userFacingMessage()))
                }
        }
    }

    fun startEditingUserMessage(
        sessionId: String,
        messageId: String,
    ) {
        sessionSelection.cancel()
        if (sessionExecutionManager.isSessionRunning(sessionId)) return

        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        val message = session.messages.firstOrNull {
            it.id == messageId && it.author == MessageAuthor.User
        } ?: return

        _uiState.update {
            it.copy(
                currentScreen = AppScreen.Chat,
                currentSessionId = sessionId,
                draftInput = message.text,
                draftAttachments = message.attachments.map(::normalizeDraftAttachmentForEditing),
                draftSelectedModelKey = if (sessionId == DraftSessionId) {
                    it.draftSelectedModelKey.ifBlank {
                        resolveDefaultChatModelKey(it.settings, it.providerConfigs)
                    }
                } else {
                    it.draftSelectedModelKey
                },
                draftWorkspaceId = sessionId,
                editingSessionId = sessionId,
                editingMessageId = messageId,
                showStarterPromptHint = false,
            )
        }
        persistCurrentSessionId(sessionId)
    }

    fun cancelMessageEdit() {
        sessionSelection.cancel()
        _uiState.update {
            it.copy(
                draftInput = "",
                draftAttachments = emptyList(),
                draftSelectedModelKey = if (it.currentSessionId == DraftSessionId) {
                    it.draftSelectedModelKey.ifBlank {
                        resolveDefaultChatModelKey(it.settings, it.providerConfigs)
                    }
                } else {
                    it.draftSelectedModelKey
                },
                draftSelectedSkillIds = emptyList(),
                draftSelectedMcpServerIds = emptyList(),
                draftAgentModeEnabled = false,
                draftChromeEnabled = false,
                draftWorkspaceId = null,
                editingSessionId = null,
                editingMessageId = null,
                showStarterPromptHint = false,
            )
        }
    }

    fun deleteMessage(
        sessionId: String,
        messageId: String,
    ) {
        if (sessionExecutionManager.isSessionRunning(sessionId)) return
        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        val index = session.messages.indexOfFirst { it.id == messageId }
        if (index < 0) return
        deleteChatHistory(session, session.messages.resolveConversationTrimIndex(index))
    }

    fun redoAgentMessage(
        sessionId: String,
        messageId: String,
    ) {
        sessionSelection.cancel()
        if (sessionExecutionManager.isSessionRunning(sessionId)) return
        val session = _uiState.value.sessions.firstOrNull { it.id == sessionId } ?: return
        val assistantIndex = session.messages.indexOfFirst {
            it.id == messageId && it.author == MessageAuthor.Agent
        }
        if (assistantIndex < 0) return
        val trimIndex = session.messages.resolveConversationTrimIndex(assistantIndex)
        val user = session.messages.take(trimIndex).lastOrNull()
            ?.takeIf { it.author == MessageAuthor.User } ?: return
        // Retry forks at the user node, preserving the original reply and its
        // descendants for the existing branch arrows.
        retryUserMessage(sessionId, user.id)
    }

    fun retryUserMessage(
        sessionId: String,
        messageId: String,
    ) {
        sessionSelection.cancel()
        if (sessionExecutionManager.isSessionRunning(sessionId)) return

        val snapshot = _uiState.value
        var request: SessionTurnRequest? = null
        var updatedSessionForPersistence: ChatSession? = null
        var piBranchMessageId: String? = null

        _uiState.update { current ->
            val sessionIndex = current.sessions.indexOfFirst { it.id == sessionId }
            if (sessionIndex < 0) return@update current

            val session = current.sessions[sessionIndex]
            val userMessage = session.messages.firstOrNull {
                it.id == messageId && it.author == MessageAuthor.User
            } ?: return@update current
            val userMessageIndex = session.messages.indexOfFirst { it.id == messageId }
            piBranchMessageId = session.messages.piBranchMessageIdBeforeUserAt(userMessageIndex)

            val retryMessage = userMessage.copy(
                id = "user-${System.currentTimeMillis()}",
                createdAtMillis = System.currentTimeMillis(),
                branchGroup = null,
            )
            val branchedMessages = createEditedMessageBranch(
                messages = session.messages,
                messageId = messageId,
                replacement = retryMessage,
            ) ?: return@update current
            val updatedSession = session.withMessages(branchedMessages)
            updatedSessionForPersistence = updatedSession
            val updatedSessions = current.sessions.toMutableList().apply {
                removeAt(sessionIndex)
                add(0, updatedSession)
            }

            request = SessionTurnRequest(
                sessionId = sessionId,
                settings = resolveModelSettings(
                    baseSettings = snapshot.settings,
                    providerConfigs = snapshot.providerConfigs,
                    preferredModelKey = updatedSession.selectedModelKey,
                    fallbackModelKey = resolveDefaultChatModelKey(snapshot.settings, snapshot.providerConfigs),
                ),
                requestMessages = updatedSession.messages,
                loadedFromPosition = updatedSession.loadedFromPosition,
                forkPiSession = true,
                piBranchMessageId = piBranchMessageId,
                selectedSkillIds = updatedSession.selectedSkillIds,
                activeSkills = updatedSession.activeSkills,
                activeMcpServerIds = updatedSession.activeMcpServerIds,
                agentModeEnabled = updatedSession.agentModeEnabled,
                chromeEnabled = updatedSession.chromeEnabled,
                providerConfigs = snapshot.providerConfigs,
            )

            current.copy(
                sessions = updatedSessions,
                currentSessionId = sessionId,
                currentScreen = AppScreen.Chat,
                draftInput = "",
                draftAttachments = emptyList(),
                draftWorkspaceId = null,
                editingSessionId = null,
                editingMessageId = null,
            )
        }

        val turnRequest = request ?: return
        updatedSessionForPersistence?.let { session ->
            persistSessionSnapshot(
                session = session,
                currentSessionId = sessionId,
                moveToFront = true,
            )
        }
        sessionExecutionManager.startTurn(turnRequest)
    }

    fun switchUserMessageBranch(
        sessionId: String,
        messageId: String,
        delta: Int,
    ) {
        sessionSelection.cancel()
        if (sessionExecutionManager.isSessionRunning(sessionId)) return
        var didUpdate = false
        var updatedSessionForPersistence: ChatSession? = null

        _uiState.update { current ->
            val sessionIndex = current.sessions.indexOfFirst { it.id == sessionId }
            if (sessionIndex < 0) return@update current
            val session = current.sessions[sessionIndex]
            val updatedMessages = switchMessageBranch(
                messages = session.messages,
                messageId = messageId,
                delta = delta,
            ) ?: return@update current
            didUpdate = true
            val updatedSession = session.withMessages(updatedMessages)
            updatedSessionForPersistence = updatedSession
            val updatedSessions = current.sessions.toMutableList().apply {
                set(sessionIndex, updatedSession)
            }
            current.copy(sessions = updatedSessions)
        }

        if (didUpdate) {
            updatedSessionForPersistence?.let(::persistSessionSnapshot)
        }
    }

    fun saveSettings(
        systemPrompt: String,
        llmInactivityReconnectTimeoutSeconds: Int,
        keepTasksRunningInBackground: Boolean,
        notifyOnTaskCompletion: Boolean,
        agentWorkspaceMode: AgentWorkspaceMode,
        autoCleanOldCommandHistory: Boolean,
        oldCommandHistoryRetentionHours: Int,
        termuxEnvironmentVariables: List<TermuxEnvironmentVariable>,
    ) {
        val snapshot = _uiState.value.settings.copy(
                    systemPrompt = systemPrompt,
                    llmInactivityReconnectTimeoutSeconds =
                        normalizeLlmInactivityReconnectTimeoutSeconds(
                            llmInactivityReconnectTimeoutSeconds
                    ),
                    keepTasksRunningInBackground = keepTasksRunningInBackground,
                    notifyOnTaskCompletion = notifyOnTaskCompletion,
                    agentWorkspaceMode = agentWorkspaceMode,
                    autoCleanOldCommandHistory = autoCleanOldCommandHistory,
                    oldCommandHistoryRetentionHours = normalizeOldCommandHistoryRetentionHours(
                        oldCommandHistoryRetentionHours
                    ),
                    termuxEnvironmentVariables = normalizeTermuxEnvironmentVariables(termuxEnvironmentVariables),
        )
        _uiState.update { current -> current.copy(settings = snapshot) }
        settingsSaveJob?.cancel()
        settingsSaveJob = viewModelScope.launch {
            settingsRepository.updateUserSettings(snapshot)
        }
    }

    fun saveDefaultModelKeys(
        chat: String,
        title: String,
        summarizing: String,
        naming: String,
        compacting: String,
    ) {
        _uiState.update { current ->
            current.copy(
                settings = current.settings.copy(
                    defaultChatModelKey = chat,
                    defaultTitleModelKey = title,
                    defaultSummarizingModelKey = summarizing,
                    defaultNamingModelKey = naming,
                    defaultCompactingModelKey = compacting,
                ),
            )
        }
        viewModelScope.launch {
            settingsRepository.updateDefaultModelKeys(chat, title, summarizing, naming, compacting)
        }
    }


    private fun requestPhoneUsePermissionIfNeeded(force: Boolean = false) {
        val settings = _uiState.value.settings
        if (!settings.agentModeAuthorizationEnabled || PhoneUseAccessibilityService.isEnabled(getApplication())) {
            _uiState.update { it.copy(showPhoneUsePermissionDialog = false) }
            return
        }
        if (phoneUsePermissionPolicy.shouldRequest(settings.agentModeAuthorizationEnabled,
                granted = false, manuallyEnabled = force)) {
            _uiState.update { it.copy(showPhoneUsePermissionDialog = true) }
        }
    }

    fun dismissPhoneUsePermissionDialog() {
        _uiState.update { it.copy(showPhoneUsePermissionDialog = false) }
    }

    fun savePhoneUseOptions(input: PhoneUseInputStrategy, output: PhoneUseOutputStrategy, allowSwitch: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(
            phoneUseInputStrategy = input, phoneUseOutputStrategy = output, phoneUseAllowStrategySwitch = allowSwitch,
        )) }
        viewModelScope.launch { settingsRepository.updatePhoneUseOptions(input, output, allowSwitch) }
    }

    fun cancelVirtualDisplayAuthorization() {
        pendingVirtualDisplayMethod = null
        agentModeController.cancelVirtualDisplayAuthorization()
    }

    private suspend fun completeVirtualDisplayAuthorizationIfReady() {
        val method = pendingVirtualDisplayMethod ?: return
        val authorization = agentModeController.virtualDisplayAuthorizationState.value
        if (!authorization.isReady || authorization.method != method) return
        pendingVirtualDisplayMethod = null
        _uiState.update { it.copy(settings = it.settings.copy(
            phoneUseVirtualDisplayEnabled = true, agentModeAuthorizationMethod = method,
        )) }
        settingsRepository.updateVirtualDisplay(true, method)
    }

    fun saveAgentModeDisplayOrientation(orientation: AgentModeDisplayOrientation) {
        if (_uiState.value.settings.agentModeDisplayOrientation == orientation) return
        if (_uiState.value.settings.phoneUseVirtualDisplayEnabled) agentModeController.stopDisplay()
        _uiState.update { it.copy(settings = it.settings.copy(agentModeDisplayOrientation = orientation)) }
        viewModelScope.launch { settingsRepository.updateAgentModeDisplayOrientation(orientation) }
    }

    fun disableVirtualDisplay() {
        cancelVirtualDisplayAuthorization()
        agentModeController.stopDisplay()
        _uiState.update { it.copy(settings = it.settings.copy(phoneUseVirtualDisplayEnabled = false)) }
        viewModelScope.launch {
            settingsRepository.updateVirtualDisplay(false, _uiState.value.settings.agentModeAuthorizationMethod)
        }
    }

    fun authorizeVirtualDisplay(method: AgentModeAuthorizationMethod) {
        if (_uiState.value.isAuthorizingVirtualDisplay) return
        pendingVirtualDisplayMethod = method
        _uiState.update { it.copy(isAuthorizingVirtualDisplay = true) }
        viewModelScope.launch {
            try {
                agentModeController.authorizeVirtualDisplay(method)
                completeVirtualDisplayAuthorizationIfReady()
            }
            finally { _uiState.update { it.copy(isAuthorizingVirtualDisplay = false) } }
        }
    }

    fun saveAgentModeAuthorization(
        enabled: Boolean,
        method: AgentModeAuthorizationMethod,
    ) {
        val wasEnabled = _uiState.value.settings.agentModeAuthorizationEnabled
        _uiState.update { current ->
            current.copy(
                settings = current.settings.copy(
                    agentModeAuthorizationEnabled = enabled,
                    agentModeAuthorizationMethod = method,
                ),
            )
        }
        requestPhoneUsePermissionIfNeeded(force = enabled && !wasEnabled)
        viewModelScope.launch {
            settingsRepository.updateAgentModeAuthorization(enabled, method)
        }
    }

    // ── Multi-Provider methods ────────────────────────────────────────────────

    fun updateAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.updateLanguage(language)
        }
    }

    fun updateAppThemeMode(themeMode: AppThemeMode) {
        _uiState.update { current ->
            current.copy(settings = current.settings.copy(themeMode = themeMode))
        }
        viewModelScope.launch {
            settingsRepository.updateThemeMode(themeMode)
        }
    }

    fun updateShowChatSessionStats(show: Boolean) {
        _uiState.update { current ->
            current.copy(settings = current.settings.copy(showChatSessionStats = show))
        }
        viewModelScope.launch {
            settingsRepository.updateShowChatSessionStats(show)
        }
    }

    fun upsertProviderConfig(config: LlmProviderConfig) {
        viewModelScope.launch {
            val normalizedConfig = normalizeProviderConfig(config)
            settingsRepository.upsertProviderConfig(normalizedConfig)
            if (
                normalizedConfig.authMethod != ProviderAuthMethod.OAuth ||
                normalizedConfig.oauthCredentialJson.isBlank()
            ) {
                runCatchingPreservingCancellation { runtime.piKernelBridge.clearProviderCredential(normalizedConfig.id) }
            }
            captureAnalyticsEvent(
                event = "provider added",
                properties = mapOf(
                    "provider" to com.zhousl.aether.data.PiProviderCatalog
                        .resolve(config.piProviderId).displayName,
                    "provider_id" to config.id,
                ),
            )
        }
    }

    fun removeProviderConfig(id: String) {
        viewModelScope.launch {
            settingsRepository.removeProviderConfig(id)
            runCatchingPreservingCancellation { runtime.piKernelBridge.clearProviderCredential(id) }
            captureAnalyticsEvent(event = "provider removed")
        }
    }

    fun setProviderEnabled(
        id: String,
        enabled: Boolean,
    ) {
        viewModelScope.launch {
            settingsRepository.setProviderEnabled(id, enabled)
        }
    }

    fun setReasoningEffort(effort: String) {
        viewModelScope.launch {
            settingsRepository.updateSettings(
                _uiState.value.settings.copy(reasoningEffort = normalizeReasoningEffort(effort)),
            )
        }
    }

    fun setCurrentChatModelSelection(modelKey: String) {
        var didUpdate = false
        var sessionIdForPersistence: String? = null
        _uiState.update { current ->
            if (current.currentSessionId == DraftSessionId) {
                if (current.draftSelectedModelKey == modelKey) return@update current
                didUpdate = true
                current.copy(draftSelectedModelKey = modelKey)
            } else {
                val sessionIndex = current.sessions.indexOfFirst { it.id == current.currentSessionId }
                if (sessionIndex < 0) return@update current
                val session = current.sessions[sessionIndex]
                if (session.selectedModelKey == modelKey) return@update current
                val updatedSession = session.copy(selectedModelKey = modelKey)
                val updatedSessions = current.sessions.toMutableList().apply {
                    set(sessionIndex, updatedSession)
                }
                sessionIdForPersistence = current.currentSessionId
                didUpdate = true
                current.copy(sessions = updatedSessions)
            }
        }
        val persistedSessionId = sessionIdForPersistence
        if (didUpdate && persistedSessionId != null) {
            persistSessionMutation(persistedSessionId) { session ->
                if (session.selectedModelKey == modelKey) {
                    null
                } else {
                    session.copy(selectedModelKey = modelKey)
                }
            }
        }
    }

    fun setCurrentChatModelSelectionAndResolveThinkingLevels(
        modelKey: String,
        onResolved: (Boolean) -> Unit,
    ) {
        setCurrentChatModelSelection(modelKey)
        val current = _uiState.value
        val option = current.providerConfigs.availableModelOptions()
            .firstOrNull { it.key == modelKey }
            ?: return onResolved(false)
        val cacheKey = thinkingCatalogKey(option.piProviderId, option.modelId)
        current.thinkingLevelsByProviderModel[cacheKey]?.let { levels ->
            onResolved(levels.isNotEmpty())
            return
        }
        viewModelScope.launch {
            val catalogResult = ProviderModelCatalogClient.fetchPublicThinkingCatalog(listOf(option))
            applyThinkingCatalog(catalogResult)
            onResolved(catalogResult.levelsByProviderModel[cacheKey].orEmpty().isNotEmpty())
        }
    }

    fun refreshCurrentChatThinkingLevels() {
        val current = _uiState.value
        val selectedModelKey = current.sessions
            .firstOrNull { it.id == current.currentSessionId }
            ?.selectedModelKey
            ?.takeIf(String::isNotBlank)
            ?: current.draftSelectedModelKey.takeIf(String::isNotBlank)
            ?: resolveDefaultChatModelKey(current.settings, current.providerConfigs)
        val option = current.providerConfigs.availableModelOptions()
            .firstOrNull { it.key == selectedModelKey }
            ?: return
        viewModelScope.launch {
            applyThinkingCatalog(ProviderModelCatalogClient.fetchPublicThinkingCatalog(listOf(option)))
        }
    }

    fun fetchModels(
        config: LlmProviderConfig,
        onComplete: (List<String>) -> Unit,
    ) {
        _uiState.update { it.copy(isFetchingModels = true) }
        viewModelScope.launch {
            val result = ProviderModelCatalogClient.fetchModels(
                config = config,
            )
            _uiState.update { current ->
                current.copy(
                    isFetchingModels = false,
                )
            }
            onComplete(result.models)
            if (result.error != null) {
                _transientMessages.emit(
                    UiText.Resource(R.string.message_fetch_models_failed, listOf(result.error)),
                )
            }
        }
    }

    fun startProviderLogin(
        providerConfigId: String,
        providerId: String,
        authMethod: ProviderAuthMethod,
        oauthFlow: String = "",
    ) {
        val normalizedProviderId = providerId.trim()
        if (normalizedProviderId.isBlank()) return
        if (authMethod == ProviderAuthMethod.Ambient) return
        providerAuthJob?.cancel()
        _uiState.update {
            it.copy(
                providerAuthState = PiProviderAuthState(
                    providerId = normalizedProviderId,
                    authMethod = authMethod,
                    isRunning = true,
                    statusMessage = if (authMethod == ProviderAuthMethod.OAuth) {
                        "Waiting for authorization."
                    } else {
                        "Waiting for credentials."
                    },
                )
            )
        }
        providerAuthJob = viewModelScope.launch {
            runCatchingPreservingCancellation {
                runtime.piKernelBridge.loginProvider(
                    providerConfigId = providerConfigId,
                    providerId = normalizedProviderId,
                    authMethod = authMethod.storageValue,
                    oauthFlow = oauthFlow,
                ) { event, payload ->
                    _uiState.update { current ->
                        if (
                            current.providerAuthState.providerId != normalizedProviderId ||
                            current.providerAuthState.authMethod != authMethod
                        ) {
                            current
                        } else {
                            val state = current.providerAuthState
                            current.copy(
                                providerAuthState = when (event) {
                                    "auth_url" -> state.copy(
                                        authorizationUrl = payload.optString("url"),
                                        statusMessage = payload.optString("instructions")
                                            .ifBlank { "Complete authorization in your browser." },
                                    )

                                    "auth_device_code" -> state.copy(
                                        deviceCode = payload.optString("user_code"),
                                        verificationUrl = payload.optString("verification_uri"),
                                        statusMessage = "Enter the device code in your browser.",
                                    )

                                    "auth_prompt" -> state.copy(
                                        prompt = payload.toPiOAuthPrompt(),
                                        statusMessage = payload.optString("message"),
                                    )

                                    "auth_progress" -> state.copy(
                                        statusMessage = payload.optString("message"),
                                    )

                                    else -> state
                                }
                            )
                        }
                    }
                }
            }.fold(
                onSuccess = { payload ->
                    _uiState.update { current ->
                        if (
                            current.providerAuthState.providerId != normalizedProviderId ||
                            current.providerAuthState.authMethod != authMethod
                        ) {
                            current
                        } else {
                            current.copy(
                                providerAuthState = current.providerAuthState.copy(
                                    isRunning = false,
                                    prompt = null,
                                    apiKey = payload.optString("api_key"),
                                    oauthCredentialJson = payload.optJSONObject("oauth_credential")
                                        ?.toString()
                                        .orEmpty(),
                                    providerEnvironmentVariables =
                                        payload.toPiProviderEnvironmentVariables(),
                                    statusMessage = if (authMethod == ProviderAuthMethod.OAuth) {
                                        "Connected with OAuth."
                                    } else {
                                        "API key configured."
                                    },
                                    errorMessage = "",
                                )
                            )
                        }
                    }
                },
                onFailure = { throwable ->
                    if (throwable is CancellationException) throw throwable
                    _uiState.update { current ->
                        if (
                            current.providerAuthState.providerId != normalizedProviderId ||
                            current.providerAuthState.authMethod != authMethod
                        ) {
                            current
                        } else {
                            current.copy(
                                providerAuthState = current.providerAuthState.copy(
                                    isRunning = false,
                                    prompt = null,
                                    errorMessage = throwable.userFacingMessage(),
                                    statusMessage = "",
                                )
                            )
                        }
                    }
                },
            )
        }
    }

    fun submitProviderAuthPrompt(
        promptId: String,
        value: String,
        cancelled: Boolean = false,
    ) {
        viewModelScope.launch {
            runCatchingPreservingCancellation {
                runtime.piKernelBridge.submitAuthPrompt(
                    promptId = promptId,
                    value = value,
                    cancelled = cancelled,
                )
            }.fold(
                onSuccess = {
                    _uiState.update { current ->
                        if (current.providerAuthState.prompt?.id != promptId) {
                            current
                        } else {
                            current.copy(
                                providerAuthState = current.providerAuthState.copy(prompt = null)
                            )
                        }
                    }
                },
                onFailure = { throwable ->
                    _uiState.update { current ->
                        if (current.providerAuthState.prompt?.id != promptId) {
                            current
                        } else {
                            current.copy(
                                providerAuthState = current.providerAuthState.copy(
                                    errorMessage = throwable.userFacingMessage(),
                                )
                            )
                        }
                    }
                },
            )
        }
    }

    fun clearProviderAuthState() {
        providerAuthJob?.cancel()
        providerAuthJob = null
        _uiState.update { it.copy(providerAuthState = PiProviderAuthState()) }
    }

    private fun mergeFetchedModels(
        current: LlmProviderConfig,
        fetchedModels: List<String>,
    ): LlmProviderConfig {
        val normalizedCurrent = normalizeProviderConfig(current)
        val previousModels = normalizedCurrent.cachedModels.toSet()
        val normalizedFetched = fetchedModels
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
        val enabledModels = normalizedFetched.filter { modelId ->
            normalizedCurrent.enabledModelIds.contains(modelId) || !previousModels.contains(modelId)
        }
        return normalizeProviderConfig(
            normalizedCurrent.copy(
                modelId = when {
                    normalizedCurrent.modelId in normalizedFetched -> normalizedCurrent.modelId
                    normalizedFetched.isNotEmpty() -> normalizedFetched.first()
                    else -> normalizedCurrent.modelId
                },
                cachedModels = normalizedFetched,
                enabledModelIds = enabledModels,
            )
        )
    }

    fun installSkillFromDirectory(treeUri: Uri) {
        performSkillInstall {
            skillManager.installSkillFromDirectory(treeUri)
        }
    }

    fun installSkillFromZip(
        zipUri: Uri,
        onComplete: (Boolean) -> Unit = {},
    ) {
        performSkillInstall(onComplete = onComplete) {
            skillManager.installSkillFromZipUri(zipUri)
        }
    }

    fun installSkillFromRemote(
        url: String,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val trimmedUrl = url.trim()
        if (trimmedUrl.isBlank()) {
            onComplete(false)
            return
        }
        performSkillInstall(onComplete = onComplete) {
            skillManager.installSkillFromRemote(trimmedUrl)
        }
    }

    fun removeSkill(skillId: String) {
        viewModelScope.launch {
            val result = skillManager.uninstallSkill(skillId)
            if (result.isSuccess) {
                piKernelBridge.reloadAllExtensions(runtime.piExtensionStateRepository.loadOptions())
            }
            captureAnalyticsEvent(
                event = "skill removed",
                properties = mapOf("skill_id" to skillId),
            )
        }
    }

    fun setSkillEnabled(
        skillId: String,
        enabled: Boolean,
    ) {
        viewModelScope.launch {
            extensionsRepository.setSkillEnabled(skillId, enabled)
            piKernelBridge.reloadAllExtensions(runtime.piExtensionStateRepository.loadOptions())
        }
    }

    fun refreshPiExtensions() {
        viewModelScope.launch {
            refreshInstalledPiExtensions()
        }
        viewModelScope.launch {
            refreshPiExtensionCatalog(force = false)
        }
    }

    fun refreshPiExtensionCatalog(force: Boolean = true) {
        if (!force && (_uiState.value.piExtensionCatalog.isNotEmpty() || _uiState.value.isLoadingPiExtensionCatalog)) {
            return
        }
        val generation = ++piExtensionCatalogRefreshGeneration
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPiExtensionCatalog = true, piExtensionCatalogError = "") }
            val catalogResult = piExtensionManager.fetchCatalog()
            if (generation != piExtensionCatalogRefreshGeneration) return@launch
            _uiState.update { current ->
                current.copy(
                    piExtensionCatalog = catalogResult.getOrDefault(current.piExtensionCatalog),
                    isLoadingPiExtensionCatalog = false,
                    piExtensionCatalogError = catalogResult.exceptionOrNull()?.userFacingMessage().orEmpty(),
                )
            }
        }
    }

    private fun refreshImportedPiExtensions() {
        val generation = ++piExtensionRefreshGeneration
        viewModelScope.launch {
            val result = piExtensionManager.listImported()
            if (generation == piExtensionRefreshGeneration) {
                publishImportedPiExtensions(result)
            }
        }
    }

    fun loadPiPackageDetails(entry: PiExtensionCatalogEntry) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedPiPackageSource = entry.source,
                    selectedPiPackageDetails = null,
                    isLoadingPiPackageDetails = true,
                    piPackageDetailsError = "",
                )
            }
            val result = piExtensionManager.fetchPackageDetails(entry)
            _uiState.update { current ->
                if (current.selectedPiPackageSource != entry.source) {
                    current
                } else {
                    current.copy(
                        selectedPiPackageDetails = result.getOrNull(),
                        isLoadingPiPackageDetails = false,
                        piPackageDetailsError = result.exceptionOrNull()?.userFacingMessage().orEmpty(),
                    )
                }
            }
        }
    }

    fun installPiExtensionPackage(source: String) {
        val label = source.removePrefix("npm:")
        performPiExtensionOperation(
            operationSource = source,
            operationLabel = label,
            operationKind = "install",
        ) {
            piExtensionManager.installPackage(source) { phase ->
                _uiState.update { it.copy(piExtensionOperationPhase = phase) }
            }
        }
    }

    fun updatePiExtensionPackage(source: String) {
        val label = source.removePrefix("npm:")
        performPiExtensionOperation(
            operationSource = source,
            operationLabel = label,
            operationKind = "update",
        ) {
            piExtensionManager.updatePackage(source) { phase ->
                _uiState.update { it.copy(piExtensionOperationPhase = phase) }
            }
        }
    }

    fun removePiExtension(extension: InstalledPiExtension) {
        performPiExtensionOperation(
            operationSource = extension.id,
            operationLabel = extension.name,
            operationKind = "remove",
        ) {
            piExtensionManager.remove(extension) { phase ->
                _uiState.update { it.copy(piExtensionOperationPhase = phase) }
            }
        }
    }

    fun setPiExtensionEnabled(
        extension: InstalledPiExtension,
        enabled: Boolean,
    ) {
        if (_uiState.value.piExtensionOperationSource.isNotBlank()) return
        piExtensionRefreshGeneration += 1
        _uiState.update { current ->
            current.copy(
                installedPiExtensions = current.installedPiExtensions.map { installed ->
                    if (installed.id == extension.id) installed.copy(isEnabled = enabled) else installed
                },
            )
        }
        performPiExtensionOperation(
            operationSource = extension.id,
            operationLabel = extension.name,
            operationKind = if (enabled) "enable" else "disable",
            onRollback = {
                _uiState.update { current ->
                    current.copy(
                        installedPiExtensions = current.installedPiExtensions.map { installed ->
                            if (installed.id == extension.id) installed.copy(isEnabled = !enabled) else installed
                        },
                    )
                }
            },
        ) {
            piExtensionManager.setEnabled(extension, enabled) { phase ->
                _uiState.update { it.copy(piExtensionOperationPhase = phase) }
            }
        }
    }

    fun cancelPiExtensionOperation() {
        val activeJob = piExtensionOperationJob ?: return
        activeJob.cancel()
        piExtensionOperationJob = null
    }

    fun importPiExtension(
        uri: Uri,
        onComplete: (Boolean) -> Unit = {},
    ) {
        if (_uiState.value.piExtensionOperationSource.isNotBlank()) return
        _uiState.update {
            it.copy(
                piExtensionOperationSource = "import",
                piExtensionOperationLabel = "",
                piExtensionOperationKind = "import",
                piExtensionOperationPhase = "preparing",
            )
        }
        piExtensionOperationJob = viewModelScope.launch {
            var succeeded = false
            try {
                val result = piExtensionManager.importFromUri(uri) { phase ->
                    _uiState.update { it.copy(piExtensionOperationPhase = phase) }
                }
                result
                    .onSuccess { extension ->
                        succeeded = true
                        emitTransientMessage(
                            uiString(R.string.message_pi_extension_imported, extension.name)
                        )
                    }
                    .onFailure { throwable ->
                        if (throwable is CancellationException) throw throwable
                        emitTransientMessage(
                            uiString(
                                R.string.message_pi_extension_operation_failed,
                                throwable.userFacingMessage(),
                            )
                        )
                    }
            } catch (_: CancellationException) {
                emitTransientMessage(uiString(R.string.message_pi_extension_operation_cancelled))
            } finally {
                piExtensionOperationJob = null
                try {
                    refreshInstalledPiExtensions()
                    aetherAppExtensionManager.refresh()
                } finally {
                    _uiState.update {
                        it.copy(
                            piExtensionOperationSource = "",
                            piExtensionOperationLabel = "",
                            piExtensionOperationKind = "",
                            piExtensionOperationPhase = "",
                        )
                    }
                }
                onComplete(succeeded)
            }
        }
    }

    fun openHostedApp(appId: String) {
        viewModelScope.launch {
            runCatchingPreservingCancellation {
                runtime.hostedApps.invoke("open", JSONObject().put("id", appId))
            }.onFailure { failure ->
                emitTransientMessage(UiText.Raw(failure.userFacingMessage()))
            }
        }
    }

    fun pinHostedApp(appId: String) {
        viewModelScope.launch {
            runCatchingPreservingCancellation {
                val result = runtime.hostedApps.invoke("pin", JSONObject().put("id", appId))
                if (result.optBoolean("requested")) {
                    emitTransientMessage(uiString(R.string.settings_hosted_app_pin_requested))
                } else {
                    val reason = result.optString("reason")
                    if (reason.isNotBlank()) {
                        emitTransientMessage(UiText.Raw(reason))
                    } else {
                        emitTransientMessage(uiString(R.string.settings_hosted_app_pin_unavailable))
                    }
                }
            }.onFailure { failure ->
                emitTransientMessage(UiText.Raw(failure.userFacingMessage()))
            }
        }
    }

    fun uninstallHostedApp(appId: String) {
        viewModelScope.launch {
            runCatchingPreservingCancellation {
                runtime.hostedApps.uninstall(appId)
                emitTransientMessage(uiString(R.string.settings_hosted_app_removed))
            }.onFailure { failure ->
                emitTransientMessage(UiText.Raw(failure.userFacingMessage()))
            }
        }
    }

    fun setHostedAppsEnabled(enabled: Boolean) {
        runtime.hostedApps.setHostingEnabled(enabled)
    }

    internal suspend fun refreshPiExtensionState(loadCatalog: Boolean) {
        refreshInstalledPiExtensions()
        if (loadCatalog) refreshPiExtensionCatalog(force = true)
    }

    private fun performPiExtensionOperation(
        operationSource: String,
        operationLabel: String,
        operationKind: String,
        onRollback: () -> Unit = {},
        operation: suspend () -> Result<Unit>,
    ) {
        if (_uiState.value.piExtensionOperationSource.isNotBlank()) return
        _uiState.update {
            it.copy(
                piExtensionOperationSource = operationSource,
                piExtensionOperationLabel = operationLabel,
                piExtensionOperationKind = operationKind,
                piExtensionOperationPhase = "preparing",
            )
        }
        piExtensionOperationJob = viewModelScope.launch {
            try {
                operation().getOrThrow()
                emitTransientMessage(uiString(R.string.message_pi_extension_updated))
            } catch (_: CancellationException) {
                onRollback()
                emitTransientMessage(uiString(R.string.message_pi_extension_operation_cancelled))
            } catch (failure: Exception) {
                onRollback()
                emitTransientMessage(uiString(R.string.message_pi_extension_operation_failed, failure.userFacingMessage()))
            } finally {
                piExtensionOperationJob = null
                try {
                    _uiState.update { it.copy(piExtensionOperationPhase = "refreshing") }
                    refreshInstalledPiExtensions()
                    aetherAppExtensionManager.refresh()
                } finally {
                    _uiState.update {
                        it.copy(
                            piExtensionOperationSource = "",
                            piExtensionOperationLabel = "",
                            piExtensionOperationKind = "",
                            piExtensionOperationPhase = "",
                        )
                    }
                }
            }
        }
    }

    private suspend fun refreshInstalledPiExtensions() {
        val generation = ++piExtensionRefreshGeneration
        _uiState.update { it.copy(isLoadingPiExtensions = true) }
        // Fast local scan first so the Installed list appears immediately without waiting on pi-bridge.
        if (!_uiState.value.hasLoadedInstalledPiExtensions) {
            val fastImported = piExtensionManager.listImported()
            if (generation == piExtensionRefreshGeneration && fastImported.isSuccess) {
                publishImportedPiExtensions(fastImported)
            }
        }
        val installedResult = piExtensionManager.listInstalled()
        runtime.nativeModManager.refreshDiscovery()
        if (generation != piExtensionRefreshGeneration) return
        _uiState.update { current ->
            current.copy(
                installedPiExtensions = installedResult.getOrDefault(current.installedPiExtensions),
                piExtensionInstalledError = installedResult.exceptionOrNull()?.userFacingMessage().orEmpty(),
                hasLoadedInstalledPiExtensions = true,
                isLoadingPiExtensions = false,
            )
        }
        installedResult.exceptionOrNull()?.let { throwable ->
            emitTransientMessage(
                uiString(
                    R.string.message_pi_extension_operation_failed,
                    throwable.userFacingMessage(),
                )
            )
        }
    }

    private fun publishImportedPiExtensions(
        result: Result<List<InstalledPiExtension>>,
    ) {
        _uiState.update { current ->
            current.copy(
                installedPiExtensions = result.getOrNull()?.let { imported ->
                    mergeImportedPiExtensions(current.installedPiExtensions, imported)
                } ?: current.installedPiExtensions,
                hasLoadedInstalledPiExtensions = true,
            )
        }
    }

    fun setComposerSkillSelected(
        skillId: String,
        selected: Boolean,
    ) {
        val operation = "skills.selection"
        if (
            !modKernel.operations.hasInterceptors(operation) &&
            "operation:$operation" !in aetherAppExtensionManager.state.value.snapshot.eventNames
        ) {
            setComposerSkillSelectedNow(skillId, selected)
            return
        }
        viewModelScope.launch {
            val result = dispatchAetherOperation(
                operation = operation,
                payload = JSONObject()
                    .put("skill_id", skillId)
                    .put("selected", selected),
            )
            if (result.cancelled) return@launch
            val resolvedSkillId = result.payload.optString("skill_id", skillId)
            val resolvedSelected = result.payload.optBoolean("selected", selected)
            withContext(Dispatchers.Main.immediate) {
                setComposerSkillSelectedNow(resolvedSkillId, resolvedSelected)
            }
        }
    }

    private fun setComposerSkillSelectedNow(
        skillId: String,
        selected: Boolean,
    ) {
        var didUpdate = false
        var sessionIdForPersistence: String? = null
        var draftDefaultsToPersist: List<String>? = null
        _uiState.update { current ->
            if (current.currentSessionId == DraftSessionId) {
                val updatedDraftSelection = updateOrderedSelection(
                    current.draftSelectedSkillIds,
                    skillId,
                    selected,
                )
                if (updatedDraftSelection == current.draftSelectedSkillIds) {
                    current
                } else {
                    didUpdate = true
                    draftDefaultsToPersist = updatedDraftSelection
                    current.copy(
                        draftSelectedSkillIds = updatedDraftSelection,
                        settings = current.settings.copy(
                            defaultSelectedSkillIds = updatedDraftSelection,
                        ),
                    )
                }
            } else {
                val sessionIndex = current.sessions.indexOfFirst { it.id == current.currentSessionId }
                if (sessionIndex < 0) return@update current
                val updatedSessions = current.sessions.toMutableList()
                val session = updatedSessions.removeAt(sessionIndex)
                val updatedSelectedSkillIds = updateOrderedSelection(
                    session.selectedSkillIds,
                    skillId,
                    selected,
                )
                val updatedActiveSkills = session.activeSkills.filter { activeSkill ->
                    updatedSelectedSkillIds.contains(activeSkill.skillId)
                }
                if (
                    updatedSelectedSkillIds == session.selectedSkillIds &&
                    updatedActiveSkills == session.activeSkills
                ) {
                    updatedSessions.add(sessionIndex, session)
                    current
                } else {
                    didUpdate = true
                    val updatedSession = session.copy(
                        selectedSkillIds = updatedSelectedSkillIds,
                        activeSkills = updatedActiveSkills,
                    )
                    sessionIdForPersistence = current.currentSessionId
                    updatedSessions.add(
                        sessionIndex.coerceAtMost(updatedSessions.size),
                        updatedSession,
                    )
                    current.copy(sessions = updatedSessions)
                }
            }
        }
        draftDefaultsToPersist?.let { selectedSkillIds ->
            viewModelScope.launch {
                settingsRepository.updateDefaultSelectedSkillIds(selectedSkillIds)
            }
        }
        val persistedSessionId = sessionIdForPersistence
        if (didUpdate && persistedSessionId != null) {
            persistSessionMutation(persistedSessionId) { session ->
                val selectedSkillIds = updateOrderedSelection(
                    session.selectedSkillIds,
                    skillId,
                    selected,
                )
                val activeSkills = session.activeSkills.filter { activeSkill ->
                    selectedSkillIds.contains(activeSkill.skillId)
                }
                if (
                    selectedSkillIds == session.selectedSkillIds &&
                    activeSkills == session.activeSkills
                ) {
                    null
                } else {
                    session.copy(
                        selectedSkillIds = selectedSkillIds,
                        activeSkills = activeSkills,
                    )
                }
            }
        }
    }


    fun saveScheduledTask(
        existingTaskId: String?,
        name: String,
        prompt: String,
        schedule: ScheduledTaskSchedule,
        enabled: Boolean,
    ) {
        viewModelScope.launch {
            val existing = existingTaskId
                ?.takeIf(String::isNotBlank)
                ?.let { scheduledTaskManager.findTask(it) }
            val task = (existing ?: ScheduledTask(
                name = name.trim().ifBlank { "Scheduled task" },
                prompt = prompt.trim(),
                schedule = schedule,
                createdBy = ScheduledTaskCreator.User,
            )).copy(
                name = name.trim().ifBlank { "Scheduled task" },
                prompt = prompt.trim(),
                schedule = schedule,
                isEnabled = enabled,
            )
            if (task.prompt.isBlank()) {
                emitTransientMessage(uiString(R.string.message_scheduled_task_prompt_required))
                return@launch
            }
            scheduledTaskManager.upsertTask(task)
        }
    }

    fun setScheduledTaskEnabled(
        taskId: String,
        enabled: Boolean,
    ) {
        viewModelScope.launch {
            scheduledTaskManager.setTaskEnabled(taskId, enabled)
        }
    }

    fun removeScheduledTask(taskId: String) {
        viewModelScope.launch {
            scheduledTaskManager.removeTask(taskId)
        }
    }

    private fun maybeInitializeWorkspaceMode(settings: AppSettings) {
        if (didEvaluateWorkspaceMode) return
        didEvaluateWorkspaceMode = true
        viewModelScope.launch {
            if (settingsRepository.isWorkspaceModeInitialized()) return@launch
            val mode = if (withContext(Dispatchers.IO) { workspaceFileBridge.hasLegacySessionWorkspaces() }) {
                AgentWorkspaceMode.PerSession
            } else {
                AgentWorkspaceMode.Shared
            }
            settingsRepository.updateUserSettings(settings.copy(agentWorkspaceMode = mode))
        }
    }


    fun toggleComposerAgentModeSelected() {
        val current = _uiState.value
        val selected = current.sessions.firstOrNull { it.id == current.currentSessionId }?.agentModeEnabled
            ?: current.draftAgentModeEnabled
        setComposerAgentModeSelected(phoneUseSelectionAfterMenuClick(
            selected = selected,
            enabled = current.settings.agentModeAuthorizationEnabled,
            granted = PhoneUseAccessibilityService.isEnabled(getApplication()),
        ))
    }

    fun setComposerAgentModeSelected(selected: Boolean) {
        var didUpdate = false
        var persistedSelected = false
        var sessionIdForPersistence: String? = null
        val shouldRequestAccessibility = selected &&
            _uiState.value.settings.agentModeAuthorizationEnabled &&
            !PhoneUseAccessibilityService.isEnabled(getApplication())
        // Access belongs to the explicit menu action, independent of session persistence or cancellation.
        if (shouldRequestAccessibility) requestPhoneUsePermissionIfNeeded(force = true)
        _uiState.update { current ->
            val resolvedSelected = selected &&
                (current.isAgentModeReady() || shouldRequestAccessibility)
            persistedSelected = resolvedSelected
            if (current.currentSessionId == DraftSessionId) {
                if (current.draftAgentModeEnabled == resolvedSelected) {
                    current
                } else {
                    didUpdate = true
                    current.copy(draftAgentModeEnabled = resolvedSelected)
                }
            } else {
                val sessionIndex = current.sessions.indexOfFirst { it.id == current.currentSessionId }
                if (sessionIndex < 0) return@update current
                val updatedSessions = current.sessions.toMutableList()
                val session = updatedSessions.removeAt(sessionIndex)
                if (session.agentModeEnabled == resolvedSelected) {
                    updatedSessions.add(sessionIndex, session)
                    current
                } else {
                    didUpdate = true
                    val updatedSession = session.copy(agentModeEnabled = resolvedSelected)
                    sessionIdForPersistence = current.currentSessionId
                    updatedSessions.add(
                        sessionIndex.coerceAtMost(updatedSessions.size),
                        updatedSession,
                    )
                    current.copy(sessions = updatedSessions)
                }
            }
        }
        val persistedSessionId = sessionIdForPersistence
        if (didUpdate && persistedSessionId != null) {
            persistSessionMutation(persistedSessionId) { session ->
                val resolvedSelected = selected &&
                    (_uiState.value.isAgentModeReady() || shouldRequestAccessibility)
                if (session.agentModeEnabled == resolvedSelected) {
                    null
                } else {
                    session.copy(agentModeEnabled = resolvedSelected)
                }
            }
        }
        if (didUpdate) {
            captureAnalyticsEvent(
                event = "agent mode toggled",
                properties = mapOf("enabled" to persistedSelected),
            )
        }
    }

    fun setComposerChromeSelected(selected: Boolean) {
        var didUpdate = false
        var sessionIdForPersistence: String? = null
        _uiState.update { current ->
            val resolvedSelected = selected &&
                current.settings.alpinePackageProfiles["chrome"]?.installed == true &&
                current.alpineSetupState.isReady
            if (current.currentSessionId == DraftSessionId) {
                if (current.draftChromeEnabled == resolvedSelected) {
                    current
                } else {
                    didUpdate = true
                    current.copy(draftChromeEnabled = resolvedSelected)
                }
            } else {
                val sessionIndex = current.sessions.indexOfFirst { it.id == current.currentSessionId }
                if (sessionIndex < 0) return@update current
                val session = current.sessions[sessionIndex]
                if (session.chromeEnabled == resolvedSelected) {
                    current
                } else {
                    didUpdate = true
                    sessionIdForPersistence = current.currentSessionId
                    current.copy(
                        sessions = current.sessions.toMutableList().apply {
                            this[sessionIndex] = session.copy(chromeEnabled = resolvedSelected)
                        }
                    )
                }
            }
        }
        sessionIdForPersistence?.takeIf { didUpdate }?.let { sessionId ->
            persistSessionMutation(sessionId) { session ->
                val resolvedSelected = selected &&
                    _uiState.value.settings.alpinePackageProfiles["chrome"]?.installed == true &&
                    _uiState.value.alpineSetupState.isReady
                if (session.chromeEnabled == resolvedSelected) null
                else session.copy(chromeEnabled = resolvedSelected)
            }
        }
    }

    fun sendCurrentMessage() {
        submitCurrentMessage(SessionFollowUpMode.Queue)
    }

    fun setDeveloperTermuxReadyOverride(isReady: Boolean) {
        _uiState.update { current ->
            current.copy(developerTermuxReadyOverride = isReady)
        }
    }

    fun queueCurrentMessage() {
        submitCurrentMessage(SessionFollowUpMode.Queue)
    }

    fun steerCurrentMessage() {
        submitCurrentMessage(SessionFollowUpMode.Steer)
    }

    override fun onCleared() {
        sessionSelection.cancel()
        coreServiceReleases.forEach { it() }
        coreServiceReleases.clear()
        super.onCleared()
    }

    private fun registerCoreModServices() {
        coreServiceReleases += modKernel.services.register(
            id = "skills",
            owner = "aether-core",
            description = "Inspect and mutate installed skills, current selection, and new-chat defaults.",
            priority = -10_000,
            methods = listOf(
                AetherModServiceMethod("list", "List installed skills and selection state."),
                AetherModServiceMethod("getSelection", "Read current and default skill selections."),
                AetherModServiceMethod("setSelection", "Replace current or default skill selections.", true),
                AetherModServiceMethod("setSelected", "Toggle one skill in a selection scope.", true),
            ),
            handler = { method, args -> handleSkillsModService(method, args) },
        )
        coreServiceReleases += modKernel.services.register(
            id = "state",
            owner = "aether-core",
            description = "Read the public Aether state tree and apply supported state transactions.",
            priority = -10_000,
            methods = listOf(
                AetherModServiceMethod("get", "Read a value from the public state tree."),
                AetherModServiceMethod("transaction", "Apply an ordered list of state mutations.", true),
            ),
            handler = { method, args -> handleStateModService(method, args) },
        )
    }

    private suspend fun dispatchAetherOperation(
        operation: String,
        payload: JSONObject,
    ): AetherModOperationDecision {
        val hasNativeInterceptors = modKernel.operations.hasInterceptors(operation)
        val eventName = "operation:$operation"
        val hasScriptInterceptors =
            eventName in aetherAppExtensionManager.state.value.snapshot.eventNames
        if (!hasNativeInterceptors && !hasScriptInterceptors) {
            return AetherModOperationDecision(payload = payload)
        }

        val context = buildAetherExtensionHostState(_uiState.value)
        val nativeDecision = if (hasNativeInterceptors) {
            modKernel.operations.intercept(
                operation = operation,
                payload = payload,
                context = context,
            )
        } else {
            AetherModOperationDecision(payload = payload)
        }
        if (nativeDecision.cancelled) return nativeDecision

        if (!hasScriptInterceptors) {
            return nativeDecision
        }
        val scriptDecision = aetherAppExtensionManager.dispatchEvent(
            event = eventName,
            data = nativeDecision.payload,
            context = context,
        ).getOrNull() ?: return AetherModOperationDecision(
            payload = nativeDecision.payload,
            cancelled = true,
            reason = "Aether script operation interceptor failed.",
        )
        return AetherModOperationDecision(
            payload = scriptDecision.payload,
            cancelled = scriptDecision.cancelled,
            reason = scriptDecision.reason,
        )
    }

    private suspend fun handleSkillsModService(
        method: String,
        args: JSONObject,
    ): JSONObject = when (method) {
        "list",
        "getSelection" -> buildSkillsModState(_uiState.value)

        "setSelection" -> {
            val requestedIds = args.optJSONArray("ids").toStringList()
            val scope = args.optString("scope", "current").lowercase()
            val snapshot = _uiState.value
            val enabledIds = snapshot.installedSkills
                .filter(InstalledSkill::isEnabled)
                .map(InstalledSkill::id)
                .toSet()
            val selectedIds = requestedIds.filter(enabledIds::contains).distinct()
            if (scope in setOf("default", "global", "current_and_default", "both")) {
                settingsRepository.updateDefaultSelectedSkillIds(selectedIds)
            }
            if (scope !in setOf("default", "global")) {
                withContext(Dispatchers.Main.immediate) {
                    setCurrentSkillSelectionNow(
                        selectedSkillIds = selectedIds,
                        sessionId = args.optString("session_id").ifBlank { null },
                    )
                }
            }
            buildSkillsModState(_uiState.value).put("updated", true)
        }

        "setSelected" -> {
            val skillId = args.optString("skill_id").trim()
            require(skillId.isNotBlank()) { "skill_id is required." }
            val scope = args.optString("scope", "current").lowercase()
            val selected = args.optBoolean("selected", true)
            val snapshot = _uiState.value
            if (scope in setOf("current_and_default", "both")) {
                val currentIds = updateOrderedSelection(
                    currentSelectedSkillIds(snapshot),
                    skillId,
                    selected,
                )
                val defaultIds = updateOrderedSelection(
                    snapshot.settings.defaultSelectedSkillIds,
                    skillId,
                    selected,
                )
                handleSkillsModService(
                    method = "setSelection",
                    args = JSONObject()
                        .put("ids", JSONArray(defaultIds))
                        .put("scope", "default"),
                )
                handleSkillsModService(
                    method = "setSelection",
                    args = JSONObject()
                        .put("ids", JSONArray(currentIds))
                        .put("scope", "current")
                        .put("session_id", args.optString("session_id")),
                )
            } else {
                val currentIds = if (scope in setOf("default", "global")) {
                    snapshot.settings.defaultSelectedSkillIds
                } else {
                    currentSelectedSkillIds(snapshot)
                }
                val updatedIds = updateOrderedSelection(currentIds, skillId, selected)
                handleSkillsModService(
                    method = "setSelection",
                    args = JSONObject()
                        .put("ids", JSONArray(updatedIds))
                        .put("scope", scope)
                        .put("session_id", args.optString("session_id")),
                )
            }
        }

        else -> error("Unknown skills service method: $method")
    }

    private suspend fun handleStateModService(
        method: String,
        args: JSONObject,
    ): JSONObject = when (method) {
        "get" -> {
            val path = args.optString("path").trim()
            val state = buildAetherExtensionHostState(_uiState.value, extensionStateRootKey(path))
            JSONObject()
                .put("path", path)
                .put("value", jsonValueAtPath(state, path))
        }

        "transaction" -> {
            val operations = args.optJSONArray("operations") ?: JSONArray()
            for (index in 0 until operations.length()) {
                val operation = operations.optJSONObject(index) ?: continue
                applyModStateOperation(operation)
            }
            JSONObject()
                .put("applied", operations.length())
                .put("state", buildAetherExtensionHostState(_uiState.value))
        }

        else -> error("Unknown state service method: $method")
    }

    private suspend fun applyModStateOperation(
        operation: JSONObject,
    ) {
        val op = operation.optString("op", "set").lowercase()
        val path = normalizeModStatePath(operation.optString("path"))
        val value = if (op == "remove") JSONObject.NULL else operation.opt("value")
        when (path) {
            "draft_input" -> withContext(Dispatchers.Main.immediate) {
                updateDraftInput(if (value == JSONObject.NULL) "" else value?.toString().orEmpty())
            }

            "selected_skill_ids" -> withContext(Dispatchers.Main.immediate) {
                setCurrentSkillSelectionNow(
                    selectedSkillIds = (value as? JSONArray).toStringList(),
                )
            }

            "default_skill_ids" -> {
                val enabledIds = _uiState.value.installedSkills
                    .filter(InstalledSkill::isEnabled)
                    .map(InstalledSkill::id)
                    .toSet()
                settingsRepository.updateDefaultSelectedSkillIds(
                    (value as? JSONArray).toStringList().filter(enabledIds::contains)
                )
            }

            "agent_mode_enabled" -> withContext(Dispatchers.Main.immediate) {
                setComposerAgentModeSelected(value != JSONObject.NULL && value == true)
            }

            "selected_model_key" -> {
                val modelKey = if (value == JSONObject.NULL) "" else value?.toString().orEmpty()
                require(modelKey.isNotBlank()) { "selected_model_key cannot be empty." }
                withContext(Dispatchers.Main.immediate) {
                    setCurrentChatModelSelectionAndResolveThinkingLevels(modelKey) {}
                }
            }

            "screen" -> withContext(Dispatchers.Main.immediate) {
                when (value?.toString()?.lowercase()) {
                    "settings" -> openSettings()
                    "chat" -> closeSettings()
                    else -> error("Unsupported screen state value: $value")
                }
            }

            else -> error("Unsupported public Aether state path: ${operation.optString("path")}")
        }
    }

    suspend fun handleAetherExtensionHostCall(
        method: String,
        args: JSONObject,
    ): JSONObject = when (method) {
        "kernel.listServices" -> modKernel.services.listJson()

        "kernel.describeService" -> modKernel.services.describeJson(
            args.optString("service")
        )

        "service.invoke" -> modKernel.services.invoke(
            id = args.optString("service"),
            method = args.optString("method"),
            args = args.optJSONObject("args") ?: JSONObject(),
        )

        "state.get" -> handleStateModService("get", args)

        "state.transaction" -> handleStateModService("transaction", args)

        "app.getState" -> buildAetherExtensionHostState(_uiState.value)

        "app.setDraftInput" -> {
            withContext(Dispatchers.Main.immediate) {
                updateDraftInput(args.optString("text"))
            }
            JSONObject().put("updated", true)
        }

        "app.appendDraftInput" -> {
            withContext(Dispatchers.Main.immediate) {
                val current = _uiState.value.draftInput
                updateDraftInput(current + args.optString("text"))
            }
            JSONObject().put("updated", true)
        }

        "app.sendMessage" -> {
            withContext(Dispatchers.Main.immediate) {
                if (args.has("text")) {
                    updateDraftInput(args.optString("text"))
                }
                when (args.optString("mode").lowercase()) {
                    "steer" -> steerCurrentMessage()
                    "queue" -> queueCurrentMessage()
                    else -> sendCurrentMessage()
                }
            }
            JSONObject().put("submitted", true)
        }

        "app.appendCustomMessage" -> {
            val type = args.optString("type").trim()
            require(type.isNotBlank()) { "Custom messages require a type." }
            val text = args.optString("text")
            val payload = args.optJSONObject("payload") ?: JSONObject()
            val sessionId = _uiState.value.currentSessionId
            val message = ChatMessage(
                id = "aether-custom-${UUID.randomUUID()}",
                author = MessageAuthor.Agent,
                text = text,
                createdAtMillis = System.currentTimeMillis(),
                assistantActionsHidden = true,
                providerPayloadJson = JSONObject()
                    .put("aether_custom_type", type)
                    .put("aether_custom_payload", payload)
                    .toString(),
            )
            withContext(Dispatchers.Main.immediate) {
                updateSession(sessionId) { session ->
                    session.copy(messages = session.messages + message, preview = text)
                }
            }
            JSONObject().put("appended", true).put("type", type)
        }

        "app.newChat" -> {
            withContext(Dispatchers.Main.immediate) {
                startNewChat()
            }
            JSONObject().put("opened", "chat")
        }

        "app.selectSession" -> {
            val sessionId = args.optString("session_id").trim()
            require(sessionId.isNotBlank()) { "session_id is required." }
            withContext(Dispatchers.Main.immediate) {
                check(selectSessionAndAwait(sessionId)) { "Could not select the requested session." }
                JSONObject().put("selected", sessionId)
            }
        }

        "app.openScreen" -> {
            val screen = args.optString("screen").lowercase()
            withContext(Dispatchers.Main.immediate) {
                when (screen) {
                    "settings" -> openSettings()
                    "chat" -> closeSettings()
                    else -> error("Unknown Aether screen: $screen")
                }
            }
            JSONObject().put("opened", screen)
        }

        "app.pauseGeneration" -> {
            withContext(Dispatchers.Main.immediate) {
                pauseGeneration()
            }
            JSONObject().put("paused", true)
        }

        "app.setReasoningEffort" -> {
            val effort = normalizeReasoningEffort(args.optString("effort"))
            withContext(Dispatchers.Main.immediate) {
                setReasoningEffort(effort)
            }
            JSONObject().put("reasoning_effort", effort)
        }

        "app.setAgentMode" -> {
            val enabled = args.optBoolean("enabled")
            withContext(Dispatchers.Main.immediate) {
                setComposerAgentModeSelected(enabled)
            }
            JSONObject().put("enabled", enabled)
        }

        "app.setModel" -> {
            val modelKey = args.optString("model_key").trim()
            require(modelKey.isNotBlank()) { "model_key is required." }
            withContext(Dispatchers.Main.immediate) {
                setCurrentChatModelSelectionAndResolveThinkingLevels(modelKey) {}
            }
            JSONObject().put("model_key", modelKey)
        }

        "app.notify" -> {
            emitTransientMessage(UiText.Raw(args.optString("message")))
            JSONObject().put("notified", true)
        }

        "settings.get" -> JSONObject()
            .put("settings", _uiState.value.settings.toJson())
            .put(
                "provider_configs",
                JSONArray(serializeProviderConfigs(_uiState.value.providerConfigs)),
            )

        "settings.patch" -> {
            val current = _uiState.value.settings
            var updated = current
            if (args.has("system_prompt")) {
                updated = updated.copy(systemPrompt = args.optString("system_prompt"))
            }
            if (args.has("reasoning_effort")) {
                updated = updated.copy(
                    reasoningEffort = normalizeReasoningEffort(args.optString("reasoning_effort"))
                )
            }
            if (args.has("keep_tasks_running_in_background")) {
                updated = updated.copy(
                    keepTasksRunningInBackground = args.optBoolean("keep_tasks_running_in_background")
                )
            }
            if (args.has("notify_on_task_completion")) {
                updated = updated.copy(
                    notifyOnTaskCompletion = args.optBoolean("notify_on_task_completion")
                )
            }
            if (args.has("theme")) {
                updated = updated.copy(themeMode = AppThemeMode.fromStorage(args.optString("theme")))
            }
            if (args.has("language")) {
                updated = updated.copy(
                    language = AppLanguage.fromStorage(args.optString("language"), updated.language)
                )
            }
            if (args.has("workspace_mode")) {
                updated = updated.copy(
                    agentWorkspaceMode = AgentWorkspaceMode.fromStorage(args.optString("workspace_mode"))
                )
            }
            if (args.has("default_skill_ids")) {
                val enabledIds = _uiState.value.installedSkills
                    .filter(InstalledSkill::isEnabled)
                    .map(InstalledSkill::id)
                    .toSet()
                updated = updated.copy(
                    defaultSelectedSkillIds = args.optJSONArray("default_skill_ids")
                        .toStringList()
                        .filter(enabledIds::contains),
                )
            }
            settingsRepository.updateSettings(updated)
            settingsRepository.updateUserSettings(updated)
            settingsRepository.updateDefaultSelectedSkillIds(updated.defaultSelectedSkillIds)
            JSONObject().put("settings", updated.toJson())
        }

        "runtime.execute" -> {
            val settings = _uiState.value.settings
            val environment = args.optString("environment").ifBlank { null }
            val selectedRuntime = runtime.runtimeRouter.runtimeFor(settings, environment)
                ?: error("No configured runtime matched ${environment ?: "the default runtime"}.")
            val command = args.optString("command")
            require(command.isNotBlank()) { "command is required." }
            val output = selectedRuntime.executeCommand(
                command = command,
                workingDirectory = args.optString("working_directory")
                    .ifBlank { selectedRuntime.homeDirectory },
                awaitTimeoutMillis = args.optLong("timeout_ms", 60_000L)
                    .coerceIn(1_000L, 10 * 60_000L),
            )
            JSONObject()
                .put("runtime", selectedRuntime.id.storageValue)
                .put("output", output)
        }

        else -> error("Unsupported Aether extension host method: $method")
    }

    private fun currentSelectedSkillIds(
        snapshot: AetherUiState,
    ): List<String> =
        snapshot.sessions
            .firstOrNull { it.id == snapshot.currentSessionId }
            ?.selectedSkillIds
            ?: snapshot.draftSelectedSkillIds

    private fun enabledDefaultSkillIds(
        snapshot: AetherUiState,
    ): List<String> {
        val enabledIds = snapshot.installedSkills
            .filter(InstalledSkill::isEnabled)
            .map(InstalledSkill::id)
            .toSet()
        return snapshot.settings.defaultSelectedSkillIds.filter(enabledIds::contains)
    }

    private fun setCurrentSkillSelectionNow(
        selectedSkillIds: List<String>,
        sessionId: String? = null,
    ) {
        val enabledIds = _uiState.value.installedSkills
            .filter(InstalledSkill::isEnabled)
            .map(InstalledSkill::id)
            .toSet()
        val normalizedIds = selectedSkillIds.filter(enabledIds::contains).distinct()
        val targetSessionId = sessionId ?: _uiState.value.currentSessionId
        if (targetSessionId == DraftSessionId) {
            _uiState.update { current ->
                current.copy(draftSelectedSkillIds = normalizedIds)
            }
        } else {
            setSessionSelectedSkillIds(targetSessionId, normalizedIds)
        }
    }

    private fun buildSkillsModState(
        snapshot: AetherUiState,
    ): JSONObject {
        val selectedIds = currentSelectedSkillIds(snapshot)
        return JSONObject().apply {
            put("session_id", snapshot.currentSessionId)
            put("selected_skill_ids", JSONArray(selectedIds))
            put("default_skill_ids", JSONArray(snapshot.settings.defaultSelectedSkillIds))
            put(
                "skills",
                JSONArray().apply {
                    snapshot.installedSkills.forEach { skill ->
                        put(
                            JSONObject().apply {
                                put("id", skill.id)
                                put("name", skill.name)
                                put("description", skill.description)
                                put("action_label", skill.actionLabel)
                                put("license", skill.license)
                                put("compatibility", skill.compatibility)
                                put("allowed_tools", JSONArray(skill.allowedTools))
                                put("enabled", skill.isEnabled)
                                put("selected", skill.id in selectedIds)
                                put(
                                    "default_selected",
                                    skill.id in snapshot.settings.defaultSelectedSkillIds,
                                )
                            }
                        )
                    }
                },
            )
        }
    }

    private fun normalizeModStatePath(
        rawPath: String,
    ): String = when (
        rawPath.trim().trim('/').replace('/', '.').lowercase()
    ) {
        "draft_input",
        "chat.draftinput",
        "chat.draft_input" -> "draft_input"

        "selected_skill_ids",
        "chat.selectedskillids",
        "chat.selected_skill_ids" -> "selected_skill_ids"

        "default_skill_ids",
        "chat.defaultskillids",
        "chat.default_skill_ids" -> "default_skill_ids"

        "agent_mode_enabled",
        "chat.agentmodeenabled",
        "chat.agent_mode_enabled" -> "agent_mode_enabled"

        "selected_model_key",
        "chat.selectedmodelkey",
        "chat.selected_model_key" -> "selected_model_key"

        "screen",
        "app.screen" -> "screen"

        else -> rawPath.trim()
    }

    private fun jsonValueAtPath(
        root: Any?,
        rawPath: String,
    ): Any? {
        val path = rawPath.trim().trim('/').replace('/', '.')
        if (path.isBlank()) return root
        var current: Any? = root
        path.split('.').filter(String::isNotBlank).forEach { segment ->
            current = when (val value = current) {
                is JSONObject -> value.opt(segment)
                is JSONArray -> segment.toIntOrNull()?.let(value::opt)
                else -> JSONObject.NULL
            }
        }
        return current ?: JSONObject.NULL
    }

    internal fun buildAetherExtensionHostState(
        snapshot: AetherUiState,
        rootKey: String? = null,
    ): JSONObject {
        val activeSession = snapshot.sessions.firstOrNull { it.id == snapshot.currentSessionId }
        val execution = snapshot.sessionExecutionStates[snapshot.currentSessionId]
        val selectedSkillIds = currentSelectedSkillIds(snapshot)
        return JSONObject().apply {
            fun field(key: String, value: () -> Any?) {
                if (rootKey == null || rootKey == key) put(key, value())
            }
            field("screen") { snapshot.currentScreen.name.lowercase() }
            field("session_id") { snapshot.currentSessionId }
            field("draft_input") { snapshot.draftInput }
            field("is_running") { execution?.isRunning == true }
            field("is_editing") { snapshot.editingMessageId != null }
            field("selected_model_key") { activeSession?.selectedModelKey ?: snapshot.draftSelectedModelKey }
            field("agent_mode_enabled") { activeSession?.agentModeEnabled ?: snapshot.draftAgentModeEnabled }
            field("selected_skill_ids") { JSONArray(selectedSkillIds) }
            field("default_skill_ids") { JSONArray(snapshot.settings.defaultSelectedSkillIds) }
            field("skills") { buildSkillsModState(snapshot).optJSONArray("skills") }
            field("settings") { snapshot.settings.toJson() }
            field("provider_configs") { JSONArray(serializeProviderConfigs(snapshot.providerConfigs)) }
            field("sessions") { extensionSessionSummaries(snapshot.sessions) }
            field("installed_extensions") {
                JSONArray().apply {
                    snapshot.installedPiExtensions.forEach { extension ->
                        put(
                            JSONObject().apply {
                                put("id", extension.id)
                                put("name", extension.name)
                                put("source", extension.source)
                                put("pi_extension_count", extension.extensionCount)
                                put("aether_extension_count", extension.aetherExtensionCount)
                                put("native_entrypoint_count", extension.nativeEntrypointCount)
                            }
                        )
                    }
                }
            }
        }
    }

    private fun submitCurrentMessage(
        runningFollowUpMode: SessionFollowUpMode,
    ) {
        if (com.zhousl.aether.BuildConfig.SHOWCASE_MODE) {
            replayShowcase()
            return
        }
        sessionSelection.cancel()
        if (!chatStateStore.ready.value || !didReceiveInitialChatState) {
            keepStartupDraft()
            _chatLoadFailure.value = ChatLoadFailure.History
            return
        }
        val snapshot = _uiState.value
        if ("before_send" !in aetherAppExtensionManager.state.value.snapshot.eventNames) {
            submitCurrentMessageNow(runningFollowUpMode)
            return
        }
        if (extensionSendHookJob?.isActive == true) return
        extensionSendHookJob = viewModelScope.launch {
            val eventData = JSONObject().apply {
                put("text", snapshot.draftInput)
                put("mode", runningFollowUpMode.name.lowercase())
                put("session_id", snapshot.currentSessionId)
                put(
                    "attachments",
                    JSONArray().apply {
                        snapshot.draftAttachments.forEach { attachment ->
                            put(
                                JSONObject().apply {
                                    put("id", attachment.id)
                                    put("name", attachment.name)
                                    put("mime_type", attachment.mimeType)
                                    put("workspace_path", attachment.workspacePath)
                                }
                            )
                        }
                    },
                )
            }
            val eventResult = aetherAppExtensionManager.dispatchEvent(
                event = "before_send",
                data = eventData,
                context = buildAetherExtensionHostState(snapshot),
            ).getOrNull()
            if (eventResult?.cancelled == true) {
                eventResult.reason.takeIf(String::isNotBlank)?.let { reason ->
                    emitTransientMessage(UiText.Raw(reason))
                }
                return@launch
            }
            val latest = _uiState.value
            if (latest.currentSessionId != snapshot.currentSessionId || latest.draftInput != snapshot.draftInput ||
                latest.draftAttachments != snapshot.draftAttachments || latest.editingMessageId != snapshot.editingMessageId
            ) return@launch
            val transformedText = eventResult?.payload?.optString("text", snapshot.draftInput)
                ?: snapshot.draftInput
            if (transformedText != _uiState.value.draftInput) {
                _uiState.update { current -> current.copy(draftInput = transformedText) }
            }
            submitCurrentMessageNow(runningFollowUpMode)
        }
    }

    private fun submitCurrentMessageNow(
        runningFollowUpMode: SessionFollowUpMode,
    ) {
        val snapshot = _uiState.value
        val content = snapshot.draftInput.trim()
        val attachments = snapshot.draftAttachments

        if (content.isEmpty() && attachments.isEmpty()) return
        if (attachments.any { it.workspaceState != AttachmentWorkspaceState.Ready }) return
        if (isCompactCommand(content)) {
            compactCurrentSession(snapshot)
            return
        }

        val targetSessionId = snapshot.editingSessionId ?: when {
            snapshot.currentSessionId != DraftSessionId -> snapshot.currentSessionId
            !snapshot.draftWorkspaceId.isNullOrBlank() -> snapshot.draftWorkspaceId.orEmpty()
            else -> "session-${System.currentTimeMillis()}"
        }

        val now = System.currentTimeMillis()
        val userMessage = ChatMessage(
            id = "user-$now",
            author = MessageAuthor.User,
            text = content,
            createdAtMillis = now,
            attachments = attachments,
        )

        if (snapshot.editingSessionId != null && sessionExecutionManager.isSessionRunning(targetSessionId)) {
            emitTransientMessage(uiString(R.string.message_pause_before_editing_message))
            return
        }

        if (sessionExecutionManager.isSessionRunning(targetSessionId)) {
            if (!sessionExecutionManager.submitFollowUp(targetSessionId, userMessage, runningFollowUpMode)) {
                emitTransientMessage(uiString(R.string.message_session_no_longer_running))
                return
            }
            buildAnalyticsTurnRequest(
                snapshot = snapshot,
                sessionId = targetSessionId,
                userMessage = userMessage,
            )?.let { turnRequest ->
                captureMessageSent(
                    request = turnRequest,
                    attachments = attachments,
                    isEdit = false,
                    submissionType = runningFollowUpMode.name.lowercase(),
                )
            }
            _uiState.update { current ->
                current.copy(
                    currentScreen = AppScreen.Chat,
                    draftInput = "",
                    draftAttachments = emptyList(),
                    draftWorkspaceId = null,
                    editingSessionId = null,
                    editingMessageId = null,
                    showStarterPromptHint = false,
                )
            }
            if ("message_sent" in aetherAppExtensionManager.state.value.snapshot.eventNames) {
                aetherAppExtensionManager.emitEvent(
                    event = "message_sent",
                    data = JSONObject()
                        .put("session_id", targetSessionId)
                        .put("message_id", userMessage.id)
                        .put("text", userMessage.text)
                        .put("mode", runningFollowUpMode.name.lowercase()),
                    context = buildAetherExtensionHostState(_uiState.value),
                )
            }
            return
        }

        val target = snapshot.sessions.firstOrNull { it.id == targetSessionId }
        if (target?.hasUnloadedHistory() == true ||
            (target == null && (snapshot.currentSessionId != DraftSessionId || snapshot.editingSessionId != null))
        ) {
            _chatLoadFailure.value = ChatLoadFailure.Session
            return
        }

        var request: SessionTurnRequest? = null
        var requestMessages: List<ChatMessage> = emptyList()
        var requestSelectedSkillIds: List<String> = emptyList()
        var requestActiveSkills: List<ActiveSkillContext> = emptyList()
        var requestActiveMcpServerIds: List<String> = emptyList()
        var requestAgentModeEnabled = false
        var requestChromeEnabled = false
        var requestModelKey = ""
        var shouldGenerateSessionTitle = false
        var sessionForPersistence: ChatSession? = null
        var editedMessagePredecessorId: String? = null
        var isEditingExistingMessage = false

        _uiState.update { current ->
            val updatedSessions = current.sessions.toMutableList()
            if (
                current.editingSessionId != null &&
                current.editingMessageId != null
            ) {
                val editingSessionIndex = updatedSessions.indexOfFirst {
                    it.id == current.editingSessionId
                }
                if (editingSessionIndex >= 0) {
                    val editingSession = updatedSessions.removeAt(editingSessionIndex)
                    val editingMessageIndex = editingSession.messages.indexOfFirst {
                        it.id == current.editingMessageId && it.author == MessageAuthor.User
                    }
                    if (editingMessageIndex >= 0) {
                        isEditingExistingMessage = true
                        editedMessagePredecessorId = editingSession.messages
                            .piBranchMessageIdBeforeUserAt(editingMessageIndex)
                        val branchedMessages = createEditedMessageBranch(
                            messages = editingSession.messages,
                            messageId = current.editingMessageId,
                            replacement = userMessage,
                        ) ?: (editingSession.messages.take(editingMessageIndex) + userMessage)
                        val updated = editingSession.withMessages(branchedMessages)
                        sessionForPersistence = updated
                        updatedSessions.add(0, updated)
                        requestMessages = updated.messages
                        requestSelectedSkillIds = updated.selectedSkillIds
                        requestActiveSkills = updated.activeSkills
                        requestActiveMcpServerIds = updated.activeMcpServerIds
                        requestAgentModeEnabled = updated.agentModeEnabled
                        requestChromeEnabled = updated.chromeEnabled
                        requestModelKey = updated.selectedModelKey
                    } else {
                        updatedSessions.add(editingSessionIndex, editingSession)
                    }
                }
            }

            if (requestMessages.isEmpty()) {
                val existingIndex = updatedSessions.indexOfFirst { it.id == targetSessionId }
                if (existingIndex >= 0) {
                    val existing = updatedSessions.removeAt(existingIndex)
                    val updated = existing.withMessages(existing.messages + userMessage)
                    sessionForPersistence = updated
                    updatedSessions.add(0, updated)
                    requestMessages = updated.messages
                    requestSelectedSkillIds = updated.selectedSkillIds
                    requestActiveSkills = updated.activeSkills
                    requestActiveMcpServerIds = updated.activeMcpServerIds
                    requestAgentModeEnabled = updated.agentModeEnabled
                    requestChromeEnabled = updated.chromeEnabled
                    requestModelKey = updated.selectedModelKey
                } else {
                    val newSession = createSession(
                        id = targetSessionId,
                        messages = listOf(userMessage),
                        title = "New chat",
                        hasCustomTitle = true,
                        selectedModelKey = current.draftSelectedModelKey.ifBlank {
                            resolveDefaultChatModelKey(current.settings, current.providerConfigs)
                        },
                        selectedSkillIds = current.draftSelectedSkillIds,
                        activeMcpServerIds = current.draftSelectedMcpServerIds,
                        agentModeEnabled = current.draftAgentModeEnabled,
                        chromeEnabled = current.draftChromeEnabled,
                    )
                    shouldGenerateSessionTitle = true
                    sessionForPersistence = newSession
                    updatedSessions.add(0, newSession)
                    requestMessages = newSession.messages
                    requestSelectedSkillIds = newSession.selectedSkillIds
                    requestActiveSkills = newSession.activeSkills
                    requestActiveMcpServerIds = newSession.activeMcpServerIds
                    requestAgentModeEnabled = newSession.agentModeEnabled
                    requestChromeEnabled = newSession.chromeEnabled
                    requestModelKey = newSession.selectedModelKey
                }
            }

            request = SessionTurnRequest(
                sessionId = targetSessionId,
                settings = resolveModelSettings(
                    baseSettings = current.settings,
                    providerConfigs = current.providerConfigs,
                    preferredModelKey = requestModelKey,
                    fallbackModelKey = resolveDefaultChatModelKey(current.settings, current.providerConfigs),
                ),
                requestMessages = requestMessages,
                loadedFromPosition = sessionForPersistence?.loadedFromPosition ?: 0,
                forkPiSession = isEditingExistingMessage,
                piBranchMessageId = editedMessagePredecessorId,
                selectedSkillIds = requestSelectedSkillIds,
                activeSkills = requestActiveSkills,
                activeMcpServerIds = requestActiveMcpServerIds,
                agentModeEnabled = requestAgentModeEnabled,
                chromeEnabled = requestChromeEnabled,
                providerConfigs = current.providerConfigs,
            )

            current.copy(
                sessions = updatedSessions,
                currentSessionId = targetSessionId,
                draftInput = "",
                draftAttachments = emptyList(),
                draftSelectedModelKey = "",
                draftSelectedSkillIds = emptyList(),
                draftSelectedMcpServerIds = emptyList(),
                draftAgentModeEnabled = false,
                draftChromeEnabled = false,
                draftWorkspaceId = null,
                editingSessionId = null,
                editingMessageId = null,
                currentScreen = AppScreen.Chat,
                showStarterPromptHint = false,
            )
        }

        val turnRequest = request ?: return
        sessionForPersistence?.let { session ->
            persistSessionSnapshot(
                session = session,
                currentSessionId = targetSessionId,
                moveToFront = true,
            )
        }
        captureMessageSent(
            request = turnRequest,
            attachments = attachments,
            isEdit = snapshot.editingSessionId != null,
            submissionType = "new_turn",
        )
        if (shouldGenerateSessionTitle) {
            generateSessionTitle(
                sessionId = targetSessionId,
                seedMessage = userMessage,
                settings = turnRequest.settings,
            )
        }
        sessionExecutionManager.startTurn(turnRequest)
        if ("message_sent" in aetherAppExtensionManager.state.value.snapshot.eventNames) {
            aetherAppExtensionManager.emitEvent(
                event = "message_sent",
                data = JSONObject()
                    .put("session_id", targetSessionId)
                    .put("message_id", userMessage.id)
                    .put("text", userMessage.text)
                    .put("mode", "new_turn"),
                context = buildAetherExtensionHostState(_uiState.value),
            )
        }
    }

    private fun performSkillInstall(
        onComplete: (Boolean) -> Unit = {},
        installBlock: suspend () -> Result<InstalledSkill>,
    ) {
        viewModelScope.launch {
            val result = installBlock()
            if (result.isSuccess) {
                piKernelBridge.reloadAllExtensions(runtime.piExtensionStateRepository.loadOptions())
            }
            result
                .onSuccess { installedSkill ->
                    emitTransientMessage(uiString(R.string.message_installed_skill, installedSkill.name))
                    captureAnalyticsEvent(
                        event = "skill installed",
                        properties = mapOf(
                            "skill_id" to installedSkill.id,
                            "skill_name" to installedSkill.name,
                        ),
                    )
                }
                .onFailure { throwable ->
                    emitTransientMessage(
                        uiString(R.string.message_install_skill_failed, throwable.userFacingMessage())
                    )
                }
            onComplete(result.isSuccess)
        }
    }

    private fun maybeCheckForUpdates(settings: AppSettings) {
        val now = System.currentTimeMillis()
        if (now - settings.lastUpdateCheckAtMillis < AppUpdateCheckIntervalMillis) {
            return
        }
        checkForUpdates(manual = false, forceAvailable = false)
    }

    private fun checkForUpdates(
        manual: Boolean,
        forceAvailable: Boolean,
    ) {
        if (_uiState.value.appUpdate.isChecking) return

        _uiState.update { current ->
            current.copy(
                appUpdate = current.appUpdate.copy(
                    isChecking = true,
                    showAvailableDialog = if (manual) false else current.appUpdate.showAvailableDialog,
                )
            )
        }
        viewModelScope.launch {
            val checkedAtMillis = System.currentTimeMillis()
            val result = withContext(Dispatchers.IO) {
                runCatchingPreservingCancellation {
                    if (BuildConfig.UPDATE_CHANNEL == UpdateChannelNightly) {
                        appUpdateManager.fetchLatestNightly()
                    } else {
                        appUpdateManager.fetchLatestRelease()
                    }
                }
            }
            settingsRepository.updateLastUpdateCheckAtMillis(checkedAtMillis)

            result
                .onSuccess { release ->
                    val hasUpdate = forceAvailable || if (BuildConfig.UPDATE_CHANNEL == UpdateChannelNightly) {
                        isNightlyUpdateNewer(
                            remoteVersion = release.versionName,
                            currentVersion = BuildConfig.VERSION_NAME,
                        )
                    } else {
                        isVersionNewer(
                            remoteVersion = release.versionName,
                            currentVersion = BuildConfig.VERSION_NAME,
                        )
                    }
                    _uiState.update { current ->
                        current.copy(
                            appUpdate = current.appUpdate.copy(
                                isChecking = false,
                                availableRelease = if (hasUpdate) release else current.appUpdate.availableRelease,
                                showAvailableDialog = hasUpdate,
                            )
                        )
                    }
                    if (!hasUpdate && manual) {
                        emitTransientMessage(uiString(R.string.message_aether_up_to_date))
                    }
                }
                .onFailure { throwable ->
                    _uiState.update { current ->
                        current.copy(
                            appUpdate = current.appUpdate.copy(isChecking = false)
                        )
                    }
                    if (manual) {
                        emitTransientMessage(uiString(R.string.message_update_check_failed, throwable.userFacingMessage()))
                    }
                }
        }
    }

    internal fun emitTransientMessage(message: UiText) {
        _transientMessages.tryEmit(message)
    }

    internal data class SessionMetadata(
        val title: String,
        val preview: String,
    )

    internal data class AttachmentMetadata(
        val displayName: String,
        val mimeType: String,
        val sizeBytes: Long?,
        val kind: AttachmentKind,
    )

    internal data class LogcatDump(
        val command: List<String>,
        val success: Boolean,
        val exitCode: Int?,
        val output: String,
        val message: String,
    ) {
        fun toJson(): JSONObject = JSONObject().apply {
            put("command", command.joinToString(" "))
            put("success", success)
            put("exitCode", exitCode ?: JSONObject.NULL)
            put("lineCount", output.lineSequence().count())
            put("message", message)
        }
    }

    internal data class ImportedAppData(
        val settings: AppSettings,
        val providerConfigs: List<LlmProviderConfig>,
        val sessions: List<ChatSession>,
        val currentSessionId: String,
        val installedSkills: List<InstalledSkill>,
        val mcpServers: List<McpServerConfig>,
        val piSessions: Map<String, String> = emptyMap(),
    )
}

internal fun AetherUiState.withFinalizedPausedSession(
    finalizedSession: ChatSession,
    executionStates: Map<String, SessionExecutionState>,
): AetherUiState {
    val currentExecution = executionStates[currentSessionId]
    val updatedSessions = if (sessions.any { it.id == finalizedSession.id }) {
        sessions.map { if (it.id == finalizedSession.id) finalizedSession else it }
    } else {
        listOf(finalizedSession) + sessions
    }
    return copy(
        sessions = updatedSessions,
        sessionExecutionStates = executionStates,
        isSending = currentExecution?.isRunning == true,
        pendingResponseSessionId = currentExecution?.sessionId,
        pendingToolInvocations = currentExecution?.pendingToolInvocations.orEmpty(),
        pendingResponseBlocks = currentExecution?.pendingResponseBlocks.orEmpty(),
        pendingAssistantText = currentExecution?.pendingAssistantText.orEmpty(),
        pendingStatusText = currentExecution?.pendingStatusText.orEmpty(),
        pendingStatusDetail = currentExecution?.pendingStatusDetail.orEmpty(),
    )
}

private fun AetherUiState.isLocalRuntimeReadyForAgentMode(): Boolean =
    // The developer override only simulates Termux readiness; Alpine still counts, matching AetherApp's composer gate.
    developerTermuxReadyOverride?.let { it || alpineSetupState.isReady } ?: (
        termuxSetupState.isReady ||
            alpineSetupState.isReady ||
            rootSetupState.isReady ||
            (
                settings.agentModeAuthorizationEnabled &&
                    settings.phoneUseAuthorizationMethod == AgentModeAuthorizationMethod.Root &&
                    agentModeAuthorizationState.isReady
                )
        )

private fun AetherUiState.isAgentModeReady(): Boolean =
    settings.agentModeAuthorizationEnabled &&
        agentModeAuthorizationState.isReady &&
        isLocalRuntimeReadyForAgentMode()

private fun AppSettings.withRuntimeEnabled(
    runtimeId: LocalRuntimeId,
    makeDefault: Boolean = defaultRuntimeId == null,
): AppSettings {
    val enabled = enabledRuntimeIds + runtimeId
    return copy(
        termuxSetupCompleted = termuxSetupCompleted || runtimeId == LocalRuntimeId.Termux,
        alpineSetupCompleted = alpineSetupCompleted || runtimeId == LocalRuntimeId.Alpine,
        enabledRuntimeIds = enabled,
        defaultRuntimeId = if (makeDefault) runtimeId else defaultRuntimeId,
    )
}

internal fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return buildList {
        for (index in 0 until length()) {
            optString(index).trim().takeIf(String::isNotBlank)?.let(::add)
        }
    }.distinct()
}
