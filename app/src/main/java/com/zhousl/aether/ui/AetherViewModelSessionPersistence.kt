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
import com.zhousl.aether.data.runCatchingPreservingCancellation
import com.zhousl.aether.data.resolveDefaultCompactingModelSettings
import com.zhousl.aether.data.resolveDefaultSessionTitleModelKey
import com.zhousl.aether.data.resolveDefaultTitleModelKey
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

internal fun AetherViewModel.handleTurnEvent(
        event: SessionTurnEvent,
    ) {
        captureTurnCompleted(event)
        val isSuccessfulAssistantReply = event.outcome == SessionTurnOutcome.Success
        if (
            shouldMarkOnboardingCompleted(
                settings = _uiState.value.settings,
                isSuccessfulAssistantReply = isSuccessfulAssistantReply,
            )
        ) {
            viewModelScope.launch {
                settingsRepository.updateOnboardingCompletedVersion(CurrentOnboardingVersion)
            }
        }
        if (
            shouldRevealFollowUpTourCard(
                isAwaitingFollowUpTour = _uiState.value.awaitingFollowUpTour,
                isSuccessfulAssistantReply = isSuccessfulAssistantReply,
            )
        ) {
            scheduleFollowUpTourAfterFirstReply()
        }
        _uiState.update { current ->
            val unviewedCompletedSessionIds = when {
                event.sessionId == current.currentSessionId -> current.unviewedCompletedSessionIds - event.sessionId
                event.outcome != SessionTurnOutcome.Neutral -> current.unviewedCompletedSessionIds + event.sessionId
                else -> current.unviewedCompletedSessionIds
            }
            current.copy(unviewedCompletedSessionIds = unviewedCompletedSessionIds)
        }
        if ("turn_complete" in aetherAppExtensionManager.state.value.snapshot.eventNames) {
            aetherAppExtensionManager.emitEvent(
                event = "turn_complete",
                data = JSONObject()
                    .put("session_id", event.sessionId)
                    .put("outcome", event.outcome.name.lowercase()),
                context = buildAetherExtensionHostState(_uiState.value),
            )
        }
    }

internal suspend fun AetherViewModel.buildPendingDraftAttachment(
        uri: Uri,
    ): ChatAttachment? {
        val metadata = readAttachmentMetadata(uri) ?: return null
        return ChatAttachment(
            id = "attachment-${System.currentTimeMillis()}-${uri.hashCode()}",
            uri = uri.toString(),
            name = metadata.displayName,
            mimeType = metadata.mimeType,
            sizeBytes = metadata.sizeBytes,
            kind = metadata.kind,
            workspaceState = AttachmentWorkspaceState.Pending,
        )
    }

internal suspend fun AetherViewModel.importDraftAttachmentToWorkspace(
        attachment: ChatAttachment,
        sessionId: String,
    ) {
        val importResult = runtimeWorkspaceFileBridge.importAttachmentToWorkspace(
            settings = _uiState.value.settings,
            sourceUri = Uri.parse(attachment.uri),
            sessionId = sessionId,
            attachmentId = attachment.id,
            displayName = attachment.name,
            mode = _uiState.value.settings.agentWorkspaceMode,
            onProgress = { progress ->
                _uiState.update { current ->
                    val attachmentIndex = current.draftAttachments.indexOfFirst { it.id == attachment.id }
                    if (attachmentIndex < 0) return@update current
                    val existingAttachment = current.draftAttachments[attachmentIndex]
                    current.copy(
                        draftAttachments = current.draftAttachments.toMutableList().apply {
                            set(
                                attachmentIndex,
                                existingAttachment.copy(
                                    workspaceBytesCopied = progress.bytesCopied,
                                    workspaceBytesPerSecond = progress.bytesPerSecond,
                                )
                            )
                        }
                    )
                }
            },
        )

        _uiState.update { current ->
            val attachmentIndex = current.draftAttachments.indexOfFirst { it.id == attachment.id }
            if (attachmentIndex < 0) return@update current

            val existingAttachment = current.draftAttachments[attachmentIndex]
            val updatedAttachment = importResult.fold(
                onSuccess = { importedFile ->
                    val resolvedMimeType = existingAttachment.mimeType.ifBlank {
                        workspaceFileBridge.guessMimeType(importedFile.absolutePath)
                    }
                    existingAttachment.copy(
                        mimeType = resolvedMimeType,
                        sizeBytes = existingAttachment.sizeBytes ?: importedFile.bytesCopied,
                        kind = if (resolvedMimeType.startsWith("image/")) {
                            AttachmentKind.Image
                        } else {
                            AttachmentKind.File
                        },
                        workspacePath = importedFile.absolutePath,
                        workspaceState = AttachmentWorkspaceState.Ready,
                        workspaceError = "",
                        workspaceBytesCopied = importedFile.bytesCopied,
                        workspaceBytesPerSecond = 0L,
                        inlineBase64 = if (
                            resolvedMimeType.startsWith("image/") &&
                            importedFile.inlineBytes.isNotEmpty() &&
                            importedFile.inlineBytes.size <= MaxInlineImageAttachmentBytes
                        ) {
                            Base64.getEncoder().encodeToString(importedFile.inlineBytes)
                        } else {
                            existingAttachment.inlineBase64
                        },
                    )
                },
                onFailure = { throwable ->
                    val inlineImageBase64 = readInlineImageAttachment(existingAttachment)
                    if (inlineImageBase64.isNotBlank()) {
                        existingAttachment.copy(
                            workspacePath = "",
                            workspaceState = AttachmentWorkspaceState.Ready,
                            workspaceError = "",
                            workspaceBytesPerSecond = 0L,
                            inlineBase64 = inlineImageBase64,
                        )
                    } else {
                        existingAttachment.copy(
                            workspaceState = AttachmentWorkspaceState.Failed,
                            workspaceError = throwable.message
                                .orEmpty()
                                .ifBlank { "Couldn't copy this attachment into the workspace." },
                            workspaceBytesPerSecond = 0L,
                        )
                    }
                },
            )

            current.copy(
                draftAttachments = current.draftAttachments.toMutableList().apply {
                    set(attachmentIndex, updatedAttachment)
                }
            )
        }
    }

internal fun AetherViewModel.readInlineImageAttachment(attachment: ChatAttachment): String {
        if (attachment.kind != AttachmentKind.Image || !attachment.mimeType.startsWith("image/")) return ""
        if (attachment.sizeBytes?.let { it > MaxInlineImageAttachmentBytes } == true) return ""
        return runCatchingPreservingCancellation {
            val resolver = getApplication<Application>().contentResolver
            val bytes = resolver.openInputStream(Uri.parse(attachment.uri))?.use { input ->
                val buffer = ByteArray(MaxInlineImageAttachmentBytes + 1)
                var total = 0
                while (total < buffer.size) {
                    val read = input.read(buffer, total, buffer.size - total)
                    if (read <= 0) break
                    total += read
                }
                require(total <= MaxInlineImageAttachmentBytes) { "Image is too large to inline." }
                buffer.copyOf(total)
            } ?: return ""
            Base64.getEncoder().encodeToString(bytes)
        }.getOrDefault("")
    }

internal fun AetherViewModel.normalizeDraftAttachmentForEditing(
        attachment: ChatAttachment,
    ): ChatAttachment = if (
        attachment.workspacePath.isNotBlank() ||
        (attachment.kind == AttachmentKind.Image && attachment.inlineBase64.isNotBlank())
    ) {
        attachment.copy(
            workspaceState = AttachmentWorkspaceState.Ready,
            workspaceError = "",
            workspaceBytesPerSecond = 0L,
        )
    } else {
        attachment.copy(
            workspaceState = AttachmentWorkspaceState.Failed,
            workspaceError = "This attachment is missing its workspace copy. Re-upload it before sending.",
        )
    }

internal fun AetherViewModel.readAttachmentMetadata(
        uri: Uri,
    ): AetherViewModel.AttachmentMetadata? {
        val resolver = getApplication<Application>().contentResolver
        var mimeType = resolver.getType(uri).orEmpty()
        var displayName = uri.lastPathSegment ?: "Attachment"
        var sizeBytes: Long? = null

        resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) {
                    displayName = cursor.getString(nameIndex) ?: displayName
                }

                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    sizeBytes = cursor.getLong(sizeIndex)
                }
            }
        }

        if (mimeType.isBlank()) {
            mimeType = workspaceFileBridge.guessMimeType(displayName)
        }

        return AetherViewModel.AttachmentMetadata(
            displayName = displayName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            kind = if (mimeType.startsWith("image/")) AttachmentKind.Image else AttachmentKind.File,
        )
    }

internal fun AetherViewModel.scheduleFollowUpTourAfterFirstReply() {
        _uiState.update { current ->
            current.copy(
                awaitingFollowUpTour = false,
                showFollowUpTourCard = true,
            )
        }
        viewModelScope.launch {
            delay(FollowUpTourAutoOpenDelayMillis)
            _uiState.update { current ->
                if (current.currentScreen != AppScreen.Chat) {
                    current
                } else {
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
        }
    }

internal fun AetherViewModel.persistCurrentSessionId(sessionId: String) {
        chatStateStore.update { persisted ->
            persisted.copy(
                sessions = persisted.sessions.withMessagesOnlyForSession(sessionId),
                currentSessionId = sessionId,
            )
        }
    }

internal suspend fun AetherViewModel.hydrateCurrentSessionMessages(persisted: PersistedChatState): PersistedChatState {
        val currentSessionId = persisted.currentSessionId.ifBlank { DraftSessionId }
        if (currentSessionId == DraftSessionId) return persisted
        val currentSession = persisted.sessions.firstOrNull { it.id == currentSessionId } ?: return persisted
        if (currentSession.messages.isNotEmpty() || currentSession.messageCount <= 0) return persisted
        val loadedSession = runCatchingPreservingCancellation {
            withContext(Dispatchers.IO) {
                runtime.chatRepository.getSessionWithMessages(currentSessionId)
            }
        }.getOrElse { throwable ->
            if (throwable is CancellationException) throw throwable
            diagnosticLogger.exception(
                category = "storage",
                event = "session_hydration_failed",
                throwable = throwable,
                level = "warn",
                sessionId = currentSessionId,
            )
            null
        } ?: return persisted
        return persisted.copy(
            sessions = replaceOrPrependSession(persisted.sessions, loadedSession),
        )
    }

internal fun AetherViewModel.persistSessionSelection(
        sessionId: String,
        loadedSession: ChatSession?,
    ) {
        if (loadedSession == null) {
            // A failed read must not promote a metadata-only session to a writable snapshot.
            if (sessionId == DraftSessionId) persistCurrentSessionId(sessionId)
            return
        }
        chatStateStore.update { persisted ->
            persisted.copy(
                sessions = replaceOrPrependSession(persisted.sessions, loadedSession)
                    .withMessagesOnlyForSession(sessionId),
                currentSessionId = sessionId,
            )
        }
    }

internal fun AetherViewModel.replaceOrPrependSession(
        sessions: List<ChatSession>,
        session: ChatSession,
    ): List<ChatSession> = if (sessions.any { it.id == session.id }) {
        sessions.map { existing ->
            if (existing.id == session.id) session else existing
        }
    } else {
        listOf(session) + sessions
    }

internal fun List<ChatSession>.withMessagesOnlyForSession(sessionId: String): List<ChatSession> =
        map { session ->
            if (session.id == sessionId) {
                session
            } else {
                session.copy(messages = emptyList())
            }
        }

internal fun AetherViewModel.replacePersistedChats(
        sessions: List<ChatSession>,
        currentSessionId: String,
    ) {
        chatStateStore.update { persisted ->
            persisted.copy(
                sessions = sessions,
                currentSessionId = currentSessionId,
            )
        }
    }

internal fun AetherViewModel.persistSessionSnapshot(
        session: ChatSession,
        currentSessionId: String? = null,
        moveToFront: Boolean = false,
    ) {
        chatStateStore.update { persisted ->
            val currentIndex = persisted.sessions.indexOfFirst { it.id == session.id }
            val updatedSessions = persisted.sessions.toMutableList().apply {
                if (currentIndex >= 0) {
                    removeAt(currentIndex)
                }
                val insertIndex = when {
                    moveToFront -> 0
                    currentIndex >= 0 -> currentIndex.coerceAtMost(size)
                    else -> 0
                }
                add(insertIndex, session)
            }
            persisted.copy(
                sessions = updatedSessions,
                currentSessionId = currentSessionId ?: persisted.currentSessionId,
            )
        }
    }

internal suspend fun AetherViewModel.persistSessionSnapshotAndFlush(
        session: ChatSession,
        moveToFront: Boolean = false,
        currentSessionId: String? = null,
    ) {
        chatStateStore.updateAndFlush { persisted ->
            val currentIndex = persisted.sessions.indexOfFirst { it.id == session.id }
            val updatedSessions = persisted.sessions.toMutableList().apply {
                if (currentIndex >= 0) {
                    removeAt(currentIndex)
                }
                val insertIndex = when {
                    moveToFront -> 0
                    currentIndex >= 0 -> currentIndex.coerceAtMost(size)
                    else -> 0
                }
                add(insertIndex, session)
            }
            persisted.copy(
                sessions = updatedSessions,
                currentSessionId = currentSessionId ?: persisted.currentSessionId,
            )
        }
    }

internal fun AetherViewModel.persistSessionMutation(
        sessionId: String,
        transform: (ChatSession) -> ChatSession?,
    ) {
        chatStateStore.update { persisted ->
            val sessionIndex = persisted.sessions.indexOfFirst { it.id == sessionId }
            if (sessionIndex < 0) return@update persisted
            val updatedSession = transform(persisted.sessions[sessionIndex]) ?: return@update persisted
            val updatedSessions = persisted.sessions.toMutableList().apply {
                set(sessionIndex, updatedSession)
            }
            persisted.copy(sessions = updatedSessions)
        }
    }

internal suspend fun AetherViewModel.persistDeleteSession(
        sessionId: String,
        sharedWorkspaceFilePaths: Collection<String> = emptyList(),
    ) {
        val agentSession = runCatchingPreservingCancellation {
            runtime.chatRepository.getAgentSessionMetadata(sessionId)
        }.getOrNull()
        runCatchingPreservingCancellation {
            runtime.piKernelBridge.closeSession(
                sessionId = sessionId,
                sessionFile = agentSession?.jsonlPath.orEmpty(),
                deleteFile = true,
            )
        }.onFailure { throwable ->
            diagnosticLogger.exception(
                category = "pi_bridge",
                event = "close_deleted_session_failed",
                throwable = throwable,
                level = "warn",
                sessionId = sessionId,
            )
        }
        val unreferencedSharedWorkspaceFilePaths = sharedWorkspaceFilePaths
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
        chatStateStore.updateAndFlush(
            writeIntent = PersistedChatWriteIntent.DeleteSession,
        ) { persisted ->
            val updatedSessions = persisted.sessions.filterNot { it.id == sessionId }
            persisted.copy(
                sessions = updatedSessions,
                currentSessionId = if (persisted.currentSessionId == sessionId) {
                    DraftSessionId
                } else {
                    persisted.currentSessionId
                },
            )
        }
        scheduleSessionRuntimeDataCleanup(
            sessionIds = listOf(sessionId),
            sharedWorkspaceFilePaths = unreferencedSharedWorkspaceFilePaths,
            mode = _uiState.value.settings.agentWorkspaceMode,
        )
    }

internal fun AetherViewModel.scheduleSessionRuntimeDataCleanup(
        sessionIds: Collection<String>,
        sharedWorkspaceFilePaths: Collection<String>,
        mode: AgentWorkspaceMode,
    ) {
        val cleanupSessionIds = sessionIds
            .filter { it.isNotBlank() && it != DraftSessionId }
            .distinct()
        val sharedWorkspaceFileCount = sharedWorkspaceFilePaths.distinct().size
        if (cleanupSessionIds.isEmpty() && sharedWorkspaceFileCount == 0) return

        viewModelScope.launch {
            workspaceFileBridge.deleteSessionsRuntimeData(
                sessionIds = cleanupSessionIds,
                sharedWorkspaceFilePaths = sharedWorkspaceFilePaths,
            )
                .onSuccess {
                    diagnosticLogger.event(
                        category = "storage",
                        event = "deleted_session_runtime_cleanup_completed",
                        sessionId = cleanupSessionIds.singleOrNull(),
                        details = mapOf(
                            "session_count" to cleanupSessionIds.size,
                            "shared_workspace_file_count" to sharedWorkspaceFileCount,
                            "settings_workspace_mode" to mode.storageValue,
                        ),
                    )
                }
                .onFailure { throwable ->
                    diagnosticLogger.exception(
                        category = "storage",
                        event = "deleted_session_runtime_cleanup_failed",
                        throwable = throwable,
                        level = "warn",
                        sessionId = cleanupSessionIds.singleOrNull(),
                        details = mapOf(
                            "session_count" to cleanupSessionIds.size,
                            "shared_workspace_file_count" to sharedWorkspaceFileCount,
                            "settings_workspace_mode" to mode.storageValue,
                        ),
                    )
                }
        }
    }

internal fun AetherViewModel.persistPrunedSessionSelections(
        enabledSkillIds: Set<String>,
        enabledMcpServerIds: Set<String>,
    ) {
        chatStateStore.update { persisted ->
            persisted.copy(
                sessions = persisted.sessions.map { session ->
                    val selectedSkillIds = session.selectedSkillIds.filter(enabledSkillIds::contains)
                    val activeSkills = session.activeSkills.filter { activeSkill ->
                        selectedSkillIds.contains(activeSkill.skillId)
                    }
                    val activeMcpServerIds = session.activeMcpServerIds.filter(enabledMcpServerIds::contains)
                    if (
                        selectedSkillIds == session.selectedSkillIds &&
                        activeSkills == session.activeSkills &&
                        activeMcpServerIds == session.activeMcpServerIds
                    ) {
                        session
                    } else {
                        session.copy(
                            selectedSkillIds = selectedSkillIds,
                            activeSkills = activeSkills,
                            activeMcpServerIds = activeMcpServerIds,
                        )
                    }
                }
            )
        }
    }

internal fun AetherViewModel.buildAnalyticsTurnRequest(
        snapshot: AetherUiState,
        sessionId: String,
        userMessage: ChatMessage,
    ): SessionTurnRequest? {
        val session = snapshot.sessions.firstOrNull { it.id == sessionId } ?: return null
        return SessionTurnRequest(
            sessionId = sessionId,
            settings = resolveModelSettings(
                baseSettings = snapshot.settings,
                providerConfigs = snapshot.providerConfigs,
                preferredModelKey = session.selectedModelKey,
                fallbackModelKey = resolveDefaultChatModelKey(snapshot.settings, snapshot.providerConfigs),
            ),
            requestMessages = session.messages + userMessage,
            selectedSkillIds = session.selectedSkillIds,
            activeSkills = session.activeSkills,
            activeMcpServerIds = session.activeMcpServerIds,
            agentModeEnabled = session.agentModeEnabled,
            chromeEnabled = session.chromeEnabled,
            providerConfigs = snapshot.providerConfigs,
        )
    }

internal fun AetherViewModel.captureMessageSent(
        request: SessionTurnRequest,
        attachments: List<ChatAttachment>,
        isEdit: Boolean,
        submissionType: String,
    ) {
        val modelProperties = modelUsageProperties(request, source = "message")
        captureAnalyticsEvent(
            event = "message sent",
            properties = mapOf(
                "has_attachments" to attachments.isNotEmpty(),
                "attachment_count" to attachments.size,
                "agent_mode_enabled" to request.agentModeEnabled,
                "skill_count" to request.selectedSkillIds.size,
                "mcp_server_count" to request.activeMcpServerIds.size,
                "is_edit" to isEdit,
                "submission_type" to submissionType,
            ) + modelProperties,
        )
        captureAnalyticsEvent(
            event = "model used",
            properties = modelProperties + mapOf(
                "has_attachments" to attachments.isNotEmpty(),
                "attachment_count" to attachments.size,
                "is_edit" to isEdit,
                "submission_type" to submissionType,
            ),
        )
        captureAgentModeStarted(
            request = request,
            isEdit = isEdit,
            submissionType = submissionType,
        )
    }

internal fun AetherViewModel.captureTurnCompleted(event: SessionTurnEvent) {
        val tokenProperties = tokenUsageAnalyticsProperties(event)
        captureAnalyticsEvent(
            event = "conversation turn completed",
            properties = mapOf(
                "outcome" to event.outcome.name.lowercase(),
                "tool_call_count" to event.toolCallCount,
                "distinct_tool_count" to event.distinctToolCount,
                "tool_names" to event.toolNames,
                "has_tool_calls" to (event.toolCallCount > 0),
                "duration_millis" to (event.durationMillis ?: 0L),
            ) + tokenProperties,
        )
        if (event.tokenUsage != null) {
            captureAnalyticsEvent(
                event = "tokens used",
                properties = tokenProperties + mapOf(
                    "outcome" to event.outcome.name.lowercase(),
                    "tool_call_count" to event.toolCallCount,
                    "has_tool_calls" to (event.toolCallCount > 0),
                    "duration_millis" to (event.durationMillis ?: 0L),
                ),
            )
        }
    }

internal fun AetherViewModel.trackTermuxSetupState(
        setupState: TermuxSetupState,
        source: String,
    ) {
        if (!_uiState.value.settings.privacyPolicyAccepted) return
        if (setupState.issue != TermuxSetupIssue.NotInstalled &&
            lastTrackedTermuxDetectedIssue != setupState.issue
        ) {
            lastTrackedTermuxDetectedIssue = setupState.issue
            captureAnalyticsEvent(
                event = "termux detected",
                properties = mapOf(
                    "source" to source,
                    "issue" to setupState.issue.name.lowercase(),
                    "is_ready" to setupState.isReady,
                ),
            )
        }

        val setupSource = pendingTermuxSetupSource ?: return
        if (!setupState.isReady) return
        pendingTermuxSetupSource = null
        captureAnalyticsEvent(
            event = "termux setup completed",
            properties = mapOf(
                "source" to setupSource,
                "detected_source" to source,
                "issue" to setupState.issue.name.lowercase(),
            ),
        )
    }

internal fun AetherViewModel.captureAgentModeStarted(
        request: SessionTurnRequest,
        isEdit: Boolean,
        submissionType: String,
    ) {
        if (!request.agentModeEnabled) return
        val properties = modelUsageProperties(request, source = "agent_mode") + mapOf(
            "authorization_enabled" to request.settings.agentModeAuthorizationEnabled,
            "authorization_method" to request.settings.agentModeAuthorizationMethod.storageValue,
            "is_edit" to isEdit,
            "submission_type" to submissionType,
        )
        if (request.settings.agentModeAuthorizationEnabled) {
            captureAnalyticsEvent(
                event = "agent mode started",
                properties = properties,
            )
        } else {
            captureAnalyticsEvent(
                event = "agent mode failed",
                properties = properties + mapOf("reason" to "authorization_disabled"),
            )
        }
    }

internal fun AetherViewModel.modelUsageProperties(
        request: SessionTurnRequest,
        source: String,
    ): Map<String, Any> = mapOf(
        "model" to request.settings.modelId.trim(),
        "provider" to com.zhousl.aether.data.PiProviderCatalog
            .resolve(request.settings.piProviderId).displayName,
        "provider_type" to request.settings.piProviderId,
        "source" to source,
        "agent_mode_enabled" to request.agentModeEnabled,
        "skill_count" to request.selectedSkillIds.size,
        "mcp_server_count" to request.activeMcpServerIds.size,
    )

internal fun AetherViewModel.tokenUsageAnalyticsProperties(event: SessionTurnEvent): Map<String, Any> {
        val usage = event.tokenUsage
        val totalTokens = usage?.totalTokens ?: 0L
        val inputTokens = usage?.inputTokens ?: 0L
        val outputTokens = usage?.outputTokens ?: 0L
        val inputMessageCount = event.inputMessageCount.coerceAtLeast(0)
        val userMessageCount = event.userMessageCount.coerceAtLeast(0)
        return buildMap {
            put("token_usage_source", event.tokenUsageSource)
            put("has_token_usage", usage != null)
            put("input_message_count", inputMessageCount)
            put("user_message_count", userMessageCount)
            put("llm_request_count", usage?.requestCount ?: 0)
            put("input_tokens", inputTokens)
            put("output_tokens", outputTokens)
            put("total_tokens", totalTokens)
            usage?.reasoningTokens?.let { put("reasoning_tokens", it) }
            usage?.cachedInputTokens?.let { put("cached_input_tokens", it) }
            usage?.cacheWriteTokens?.let { put("cache_write_tokens", it) }
            put(
                "average_tokens_per_input_message",
                if (inputMessageCount > 0) totalTokens.toDouble() / inputMessageCount else 0.0,
            )
            put(
                "average_input_tokens_per_input_message",
                if (inputMessageCount > 0) inputTokens.toDouble() / inputMessageCount else 0.0,
            )
            put(
                "average_tokens_per_user_message",
                if (userMessageCount > 0) totalTokens.toDouble() / userMessageCount else 0.0,
            )
        }
    }

internal fun AetherViewModel.captureAnalyticsEvent(
        event: String,
        properties: Map<String, Any> = emptyMap(),
    ) {
        AetherAnalytics.capture(event = event, properties = properties)
    }

internal fun AetherViewModel.normalizeProviderConfig(
        config: LlmProviderConfig,
    ): LlmProviderConfig {
        val definition = com.zhousl.aether.data.PiProviderCatalog.resolve(
            config.piProviderId,
        )
        val manualModels = (config.manualModelIds.ifEmpty { listOf(config.modelId) })
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
        val cachedModels = config.cachedModels
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
        val availableModels = (cachedModels + manualModels)
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
        val normalizedModelId = config.modelId.trim()
            .takeIf { it.isNotBlank() && availableModels.contains(it) }
            ?: manualModels.firstOrNull()
            ?: cachedModels.firstOrNull()
            ?: definition.defaultModelId
        val normalizedEnabledModels = config.enabledModelIds
            .map(String::trim)
            .filter { it.isNotEmpty() && availableModels.contains(it) }
            .distinct()
        return config.copy(
            providerId = config.providerId.trim(),
            name = config.name.trim().ifBlank { definition.displayName },
            piProviderId = definition.id,
            baseUrl = config.baseUrl.trim(),
            modelId = normalizedModelId,
            manualModelIds = manualModels,
            userAgent = normalizeLlmUserAgent(config.userAgent),
            customHeaders = config.customHeaders
                .map { header -> header.copy(name = header.name.trim()) }
                .filter { header ->
                    header.name.isNotBlank() &&
                        !header.name.equals("User-Agent", ignoreCase = true)
                }
                .distinctBy { header -> header.name.lowercase() },
            providerEnvironmentVariables = config.providerEnvironmentVariables
                .map { variable -> variable.copy(name = variable.name.trim()) }
                .filter { variable -> variable.name.isNotBlank() }
                .distinctBy { variable -> variable.name.uppercase() },
            cachedModels = cachedModels,
            enabledModelIds = normalizedEnabledModels,
        )
    }
