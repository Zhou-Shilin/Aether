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
import com.zhousl.aether.data.parseChatSessions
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
import com.zhousl.aether.data.lowestAvailableReasoningEffort
import com.zhousl.aether.data.resolveAutomaticModelKey
import com.zhousl.aether.data.resolveModelSettings
import com.zhousl.aether.data.resolveDefaultCompactingModelSettings
import com.zhousl.aether.data.resolveDefaultSessionTitleModelKey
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

internal fun AetherViewModel.createSession(
        id: String,
        messages: List<ChatMessage>,
        title: String? = null,
        hasCustomTitle: Boolean = false,
        selectedModelKey: String = "",
        selectedSkillIds: List<String> = emptyList(),
        activeSkills: List<ActiveSkillContext> = emptyList(),
        activeMcpServerIds: List<String> = emptyList(),
        agentModeEnabled: Boolean = false,
        chromeEnabled: Boolean = false,
    ): ChatSession {
        val metadata = deriveSessionMetadata(messages)
        return ChatSession(
            id = id,
            title = title ?: metadata.title,
            preview = metadata.preview,
            hasCustomTitle = hasCustomTitle,
            messages = messages,
            selectedModelKey = selectedModelKey,
            selectedSkillIds = selectedSkillIds,
            activeSkills = activeSkills,
            activeMcpServerIds = activeMcpServerIds,
            agentModeEnabled = agentModeEnabled,
            chromeEnabled = chromeEnabled,
        )
    }

internal fun ChatSession.withMessages(messages: List<ChatMessage>): ChatSession {
        val syncedMessages = syncActiveBranches(messages)
        val metadata = deriveSessionMetadata(syncedMessages)
        val preserveStoredTitle = hasCustomTitle || (loadedFromPosition > 0 && title.isNotBlank())
        return copy(
            title = if (preserveStoredTitle) title else metadata.title,
            preview = if (syncedMessages.isEmpty() && loadedFromPosition > 0 && preview.isNotBlank()) {
                preview
            } else {
                metadata.preview
            },
            messages = syncedMessages,
            messageCount = loadedFromPosition + syncedMessages.size,
            lastMessageAtMillis = syncedMessages.maxOfOrNull { it.createdAtMillis } ?: lastMessageAtMillis,
        )
    }

internal suspend fun AetherViewModel.resolveSelectedActiveSkills(
        selectedSkillIds: List<String>,
        existingActiveSkills: List<ActiveSkillContext>,
    ): List<ActiveSkillContext> {
        if (selectedSkillIds.isEmpty()) return emptyList()
        val installedSkillsById = _uiState.value.installedSkills
            .filter { it.isEnabled }
            .associateBy { it.id }
        return buildList {
            selectedSkillIds.distinct().forEach { skillId ->
                val installedSkill = installedSkillsById[skillId] ?: return@forEach
                val refreshedSkill = skillManager.buildActiveSkillContext(installedSkill)
                    .getOrElse { return@forEach }
                add(refreshedSkill)
            }
        }
    }

internal fun AetherViewModel.upsertActiveSkillContext(
        activeSkills: List<ActiveSkillContext>,
        activeSkill: ActiveSkillContext,
    ): List<ActiveSkillContext> {
        val existingIndex = activeSkills.indexOfFirst { it.skillId == activeSkill.skillId }
        if (existingIndex < 0) return activeSkills + activeSkill
        return activeSkills.toMutableList().apply {
            set(existingIndex, activeSkill)
        }
    }


internal fun AetherViewModel.setSessionSelectedSkillIds(
        sessionId: String,
        selectedSkillIds: List<String>,
    ) {
        updateSession(sessionId) { session ->
            val activeSkills = session.activeSkills.filter { activeSkill ->
                selectedSkillIds.contains(activeSkill.skillId)
            }
            if (
                session.selectedSkillIds == selectedSkillIds &&
                session.activeSkills == activeSkills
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

internal fun AetherViewModel.setSessionActiveSkills(
        sessionId: String,
        activeSkills: List<ActiveSkillContext>,
    ) {
        updateSession(sessionId) { session ->
            if (session.activeSkills == activeSkills) {
                null
            } else {
                session.copy(activeSkills = activeSkills)
            }
        }
    }


internal fun AetherViewModel.updateSession(
        sessionId: String,
        transform: (ChatSession) -> ChatSession?,
    ) {
        var didUpdate = false
        _uiState.update { current ->
            val sessionIndex = current.sessions.indexOfFirst { it.id == sessionId }
            if (sessionIndex < 0) return@update current
            val updatedSessions = current.sessions.toMutableList()
            val session = updatedSessions.removeAt(sessionIndex)
            val updatedSession = transform(session)
            if (updatedSession == null) {
                updatedSessions.add(sessionIndex, session)
                current
            } else {
                didUpdate = true
                updatedSessions.add(
                    sessionIndex.coerceAtMost(updatedSessions.size),
                    updatedSession,
                )
                current.copy(sessions = updatedSessions)
            }
        }
        if (didUpdate) {
            persistSessionMutation(sessionId, transform)
        }
    }


internal fun AetherViewModel.updateOrderedSelection(
        currentSelection: List<String>,
        id: String,
        selected: Boolean,
    ): List<String> = when {
        selected && currentSelection.contains(id) -> currentSelection
        selected -> currentSelection + id
        else -> currentSelection.filterNot { it == id }
    }

internal fun deriveSessionMetadata(messages: List<ChatMessage>): AetherViewModel.SessionMetadata {
        val visibleMessages = messages.filter { it.displayKind != MessageDisplayKind.HiddenContext }
        val title = messages
            .firstOrNull { it.author == MessageAuthor.User && it.displayKind == MessageDisplayKind.Standard }
            ?.summaryText()
            .orEmpty()
            .ifBlank { "New chat" }
            .take(36)

        val preview = visibleMessages
            .lastOrNull()
            ?.summaryText()
            .orEmpty()
            .ifBlank { "No messages yet." }
            .take(96)

        return AetherViewModel.SessionMetadata(title = title, preview = preview)
    }

internal fun AetherViewModel.generateSessionTitle(
        sessionId: String,
        seedMessage: ChatMessage,
        settings: AppSettings,
    ) {
        if (!settings.isProviderSetupValid()) {
            return
        }

        val titleInput = buildTitleGenerationInput(seedMessage)
        if (titleInput.isBlank()) return

        viewModelScope.launch {
            val providerConfigs = _uiState.value.providerConfigs
            val namingModelKey = resolveDefaultSessionTitleModelKey(settings, providerConfigs)
            if (namingModelKey == com.zhousl.aether.data.DisabledAuxiliaryModelKey) return@launch
            val titleSettings = resolveModelSettings(
                baseSettings = settings,
                providerConfigs = providerConfigs,
                preferredModelKey = namingModelKey,
                fallbackModelKey = resolveDefaultChatModelKey(settings, providerConfigs),
            )
            val modelKey = thinkingCatalogKey(titleSettings.piProviderId, titleSettings.modelId)
            val thinkingLevelMap = _uiState.value.thinkingLevelClampsByProviderModel[modelKey].orEmpty()
            val isReasoningModel = modelKey in _uiState.value.reasoningModels
            val titleReasoningEffort = lowestAvailableReasoningEffort(
                _uiState.value.thinkingLevelsByProviderModel[modelKey],
                thinkingLevelMap,
            )
            val title = piCompletionClient.completeOnce(
                settings = titleReasoningEffort?.let { titleSettings.copy(reasoningEffort = it) } ?: titleSettings,
                systemPrompt = SessionTitleSystemPrompt,
                messages = listOf(
                    LlmMessage(
                        role = "user",
                        contentParts = listOf(LlmTextPart(titleInput)),
                    )
                ),
                disableReasoning = false,
                omitReasoningEffort = titleReasoningEffort == null,
                thinkingLevelMap = thinkingLevelMap,
                isReasoningModel = isReasoningModel,
                modelsDevThinkingLevels = _uiState.value.thinkingLevelsByProviderModel[modelKey],
                modelsDevLimits = _uiState.value.modelLimitsByProviderModel[modelKey],
            ).getOrNull()
                ?.assistantText
                ?.sanitizeGeneratedSessionTitle()
                .orEmpty()

            if (title.isBlank()) return@launch

            updateSession(sessionId) { session ->
                val firstUserMessage = session.messages.firstOrNull { it.author == MessageAuthor.User }
                if (firstUserMessage?.id != seedMessage.id) {
                    null
                } else {
                    session.copy(
                        title = title,
                        hasCustomTitle = true,
                    )
                }
            }
        }
    }

internal fun AetherViewModel.buildTitleGenerationInput(
        message: ChatMessage,
    ): String = buildString {
        val text = message.text.trim()
        if (text.isNotBlank()) {
            appendLine("First user message:")
            appendLine(text)
        }
        if (message.attachments.isNotEmpty()) {
            if (isNotEmpty()) appendLine()
            appendLine("Attachments:")
            message.attachments.forEach { attachment ->
                appendLine("- ${attachment.name}")
            }
        }
    }.trim()

internal fun AetherViewModel.isCompactCommand(content: String): Boolean =
        content.trim().equals(CompactCommand, ignoreCase = true)

internal fun AetherViewModel.compactCurrentSession(snapshot: AetherUiState) {
        compactSession(snapshot.currentSessionId, manual = true, snapshot = snapshot)
    }

internal fun AetherViewModel.compactSession(
        sessionId: String,
        manual: Boolean,
        snapshot: AetherUiState = _uiState.value,
    ) {
        if ((manual && snapshot.editingSessionId != null) || snapshot.editingSessionId == sessionId) {
            if (!manual) return
            emitTransientMessage(uiString(R.string.message_finish_editing_before_compacting))
            return
        }
        if (sessionId == DraftSessionId) {
            if (!manual) return
            emitTransientMessage(uiString(R.string.message_no_conversation_to_compact))
            return
        }
        if (sessionExecutionManager.isSessionRunning(sessionId)) {
            if (!manual) return
            emitTransientMessage(uiString(R.string.message_pause_before_compacting))
            return
        }
        if (snapshot.compactingSessionId != null) return
        val session = snapshot.sessions.firstOrNull { it.id == sessionId }
        if (session == null || session.messages.size < 2) {
            if (!manual) return
            emitTransientMessage(uiString(R.string.message_not_enough_conversation_to_compact))
            return
        }
        _uiState.update { current ->
            if (manual) {
                current.copy(
                    draftInput = "",
                    draftAttachments = emptyList(),
                    draftWorkspaceId = null,
                    editingSessionId = null,
                    editingMessageId = null,
                    showStarterPromptHint = false,
                    compactingSessionId = sessionId,
                )
            } else {
                current.copy(compactingSessionId = sessionId)
            }
        }

        viewModelScope.launch {
            try {
                val metadata = runtime.chatRepository.getAgentSessionMetadata(sessionId)
                val settings = snapshot.settings
                val compactingSettings = resolveDefaultCompactingModelSettings(
                    settings = settings,
                    providerConfigs = snapshot.providerConfigs,
                )
                val termuxWorkspaceDirectory = workspaceFileBridge.workspaceDirectory(
                    sessionId,
                    settings.agentWorkspaceMode,
                )
                // Recreate the Pi session with the selected compacting model. Existing in-memory
                // sessions keep the model they were first opened with.
                piKernelBridge.closeSession(sessionId, metadata?.jsonlPath.orEmpty())
                piKernelBridge.compactSession(
                    sessionId = sessionId,
                    sessionPayload = JSONObject().apply {
                        put("session_file", metadata?.jsonlPath.orEmpty())
                        put("workspace_directory", runtime.runtimeRouter.alpineWorkspaceDirectory())
                        put("termux_workspace_directory", termuxWorkspaceDirectory)
                        put("runtime", metadata?.runtime ?: settings.defaultRuntimeId?.storageValue.orEmpty())
                        put("platform", "android")
                        put("model_config", compactingSettings.toCatalogPiModelConfig().toJson())
                        put("system_prompt", "")
                        put("host_tools", JSONArray())
                    },
                )
                val now = System.currentTimeMillis()
                val compactedMessages = session.messages + ChatMessage(
                    id = "compact-status-$now",
                    author = MessageAuthor.Agent,
                    text = "Context compacted",
                    createdAtMillis = now,
                    assistantActionsHidden = true,
                    displayKind = MessageDisplayKind.CompactStatus,
                )
                val updatedSession = session.withMessages(compactedMessages)
                _uiState.update { current ->
                    val sessionIndex = current.sessions.indexOfFirst { it.id == sessionId }
                    if (sessionIndex < 0) return@update current
                    val updatedSessions = current.sessions.toMutableList().apply {
                        set(sessionIndex, updatedSession)
                    }
                    current.copy(sessions = updatedSessions)
                }
                persistSessionSnapshot(updatedSession, currentSessionId = sessionId)
            } catch (throwable: Throwable) {
                if (throwable is CancellationException) throw throwable
                emitTransientMessage(uiString(R.string.message_compaction_failed, throwable.userFacingMessage()))
            } finally {
                _uiState.update { current ->
                    if (current.compactingSessionId == sessionId) {
                        current.copy(compactingSessionId = null)
                    } else {
                        current
                    }
                }
            }
        }
    }

internal fun String.sanitizeGeneratedSessionTitle(): String =
        lineSequence()
            .map { line ->
                line.trim()
                    .removePrefix("Title:")
                    .removePrefix("title:")
                    .trim()
                    .trim('"', '\'', '`')
            }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
            .trimEnd('.', '!', '?')
            .take(36)

internal fun AetherViewModel.ensureDraftWorkspaceId(): String {
        val snapshot = _uiState.value
        return snapshot.editingSessionId ?: when {
            snapshot.currentSessionId != DraftSessionId -> snapshot.currentSessionId
            !snapshot.draftWorkspaceId.isNullOrBlank() -> snapshot.draftWorkspaceId.orEmpty()
            else -> {
                val generatedId = "session-${System.currentTimeMillis()}"
                _uiState.update { current ->
                    if (current.currentSessionId == DraftSessionId && current.draftWorkspaceId.isNullOrBlank()) {
                        current.copy(draftWorkspaceId = generatedId)
                    } else {
                        current
                    }
                }
                _uiState.value.draftWorkspaceId ?: generatedId
            }
        }
    }

internal fun ChatMessage.summaryText(): String {
        if (displayKind == MessageDisplayKind.CompactStatus) return text.ifBlank { "Context compacted" }
        val textSummary = text.trim()
        if (textSummary.isNotBlank()) return textSummary
        reasoningTrace?.let { trace ->
            trace.chunks.lastOrNull { it.detail.isNotBlank() || it.title.isNotBlank() }?.let { chunk ->
                return chunk.detail.ifBlank { chunk.title }
            }
            return if (trace.toolInvocations.isNotEmpty()) {
                "Thought and used ${trace.toolInvocations.size} tools"
            } else {
                "Thought"
            }
        }
        if (toolInvocations.isNotEmpty()) {
            return if (toolInvocations.size == 1) {
                when (toolInvocations.first().toolName.lowercase()) {
                    "bash" -> "Ran bash command"
                    else -> "Used ${toolInvocations.first().toolName}"
                }
            } else {
                "Used ${toolInvocations.size} tools"
            }
        }
        if (attachments.isEmpty()) return "Empty message"
        if (attachments.size == 1) return attachments.first().name
        return "${attachments.size} attachments"
    }

internal fun List<ChatMessage>.resolveConversationTrimIndex(
        targetIndex: Int,
    ): Int {
        val targetMessage = getOrNull(targetIndex) ?: return targetIndex
        val responseGroupId = targetMessage.responseGroupId
        if (
            targetMessage.author != MessageAuthor.Agent ||
            responseGroupId.isNullOrBlank()
        ) {
            return targetIndex
        }
        if (responseGroupId.isNullOrBlank()) {
            return resolveLegacyAssistantGroupStartIndex(targetIndex)
        }
        val groupStartIndex = indexOfFirst { message ->
            message.author == MessageAuthor.Agent && message.responseGroupId == responseGroupId
        }
        return if (groupStartIndex >= 0) groupStartIndex else targetIndex
    }

internal fun List<ChatMessage>.resolveLegacyAssistantGroupStartIndex(
        targetIndex: Int,
    ): Int {
        val targetMessage = getOrNull(targetIndex) ?: return targetIndex
        if (targetMessage.author != MessageAuthor.Agent) return targetIndex
        var groupStartIndex = targetIndex
        var expectedCreatedAtMillis = targetMessage.createdAtMillis
        while (groupStartIndex > 0) {
            val previous = this[groupStartIndex - 1]
            if (
                previous.author != MessageAuthor.Agent ||
                !previous.responseGroupId.isNullOrBlank() ||
                previous.createdAtMillis != expectedCreatedAtMillis - 1
            ) {
                break
            }
            groupStartIndex -= 1
            expectedCreatedAtMillis = previous.createdAtMillis
        }
        return groupStartIndex
    }

internal fun AetherViewModel.formatBytes(bytes: Long): String = when {
        bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024f * 1024f))
        bytes >= 1024 -> String.format("%.1f KB", bytes / 1024f)
        else -> "$bytes B"
    }
