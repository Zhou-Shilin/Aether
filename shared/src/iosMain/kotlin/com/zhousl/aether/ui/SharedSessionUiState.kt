package com.zhousl.aether.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zhousl.aether.data.SharedActiveSkillContext
import com.zhousl.aether.data.chatdb.LoadedChatSessionPage
import com.zhousl.aether.data.chatdb.PersistedChatSession
import com.zhousl.aether.data.chatdb.PersistedChatMessage
import com.zhousl.aether.data.chatdb.deriveSharedSessionMetadata
import com.zhousl.aether.data.platformRandomUuid
import kotlinx.coroutines.Job

internal class SharedSessionUiState(
    id: String,
    initialMessages: List<SharedChatMessage> = emptyList(),
    initialLoadedFromPosition: Int = 0,
    initialTotalMessageCount: Int = initialLoadedFromPosition + initialMessages.size,
    selectedSkillIds: List<String> = emptyList(),
    activeSkills: List<SharedActiveSkillContext> = emptyList(),
    activeMcpServerIds: List<String> = emptyList(),
    selectedModelKey: String = "",
    title: String = "New chat",
    isDraft: Boolean = false,
) {
    val composerKey = "$id:${platformRandomUuid()}"
    var id by mutableStateOf(id)
    var isDraft by mutableStateOf(isDraft)
    val messages = mutableStateListOf<SharedChatMessage>().apply { addAll(initialMessages) }
    var loadedFromPosition by mutableStateOf(initialLoadedFromPosition.coerceAtLeast(0))
    var totalPersistedMessageCount by mutableStateOf(
        initialTotalMessageCount.coerceAtLeast(initialLoadedFromPosition + initialMessages.size),
    )
    var isLoadingOlderMessages by mutableStateOf(false)
    var olderMessagesFailed by mutableStateOf(false)
    var saveFailed = false
    val draftAttachments = mutableStateListOf<SharedChatAttachment>()
    var attachmentPickerVersion = 0L
    val queuedTurns = mutableStateListOf<SharedPendingTurn>()
    val selectedSkillIds = mutableStateListOf<String>().apply { addAll(selectedSkillIds) }
    val activeSkills = mutableStateListOf<SharedActiveSkillContext>().apply { addAll(activeSkills) }
    val activeMcpServerIds = mutableStateListOf<String>().apply { addAll(activeMcpServerIds) }
    var input by mutableStateOf("")
    var editingMessageId by mutableStateOf("")
    var job by mutableStateOf<Job?>(null)
    var streamingStatus by mutableStateOf("")
    var selectedModelKey by mutableStateOf(selectedModelKey)
    var title by mutableStateOf(title.ifBlank { "New chat" })
    var hasCustomTitle by mutableStateOf(false)
    var chromeEnabled = false
    var hasUnviewedCompletion by mutableStateOf(false)

    val isWorking: Boolean
        get() = job?.isActive == true

    val hasOlderMessages: Boolean
        get() = loadedFromPosition > 0
}

internal fun SharedSessionUiState.clearComposerDraft() {
    input = ""
    editingMessageId = ""
    draftAttachments.clear()
    attachmentPickerVersion++
}

internal data class SharedComposerSnapshot(
    val input: String,
    val editingId: String,
    val attachments: List<SharedChatAttachment>,
    val pickerVersion: Long,
)

internal fun SharedSessionUiState.composerSnapshot() =
    SharedComposerSnapshot(input, editingMessageId, draftAttachments.toList(), attachmentPickerVersion)

internal fun SharedSessionUiState.retainEnabledSkillSelections(enabledSkillIds: Set<String>): Boolean {
    val selectedChanged = selectedSkillIds.removeAll { it !in enabledSkillIds }
    val activeChanged = activeSkills.removeAll { it.skillId !in enabledSkillIds }
    return selectedChanged || activeChanged
}

internal fun SharedSessionUiState.retainEnabledMcpSelections(enabledMcpServerIds: Set<String>): Boolean {
    val previousSize = activeMcpServerIds.size
    activeMcpServerIds.retainAll(enabledMcpServerIds)
    return activeMcpServerIds.size != previousSize
}

internal fun PersistedChatSession.toSharedSessionUiState(
    loadedFromPosition: Int = 0,
    totalMessageCount: Int = loadedFromPosition + messages.size,
): SharedSessionUiState =
    SharedSessionUiState(
        id = id,
        // Visibility is a presentation concern. Removing a stored row here shifts
        // every later position and makes the next suffix write destructive.
        initialMessages = messages.map(PersistedChatMessage::toSharedChatMessage).syncSharedUserBranches(),
        initialLoadedFromPosition = loadedFromPosition,
        initialTotalMessageCount = totalMessageCount,
        selectedSkillIds = selectedSkillIds,
        activeSkills = activeSkills,
        activeMcpServerIds = activeMcpServerIds,
        selectedModelKey = selectedModelKey,
        title = title,
    ).also { state ->
        state.hasCustomTitle = hasCustomTitle
        state.chromeEnabled = chromeEnabled
    }

internal fun LoadedChatSessionPage.toSharedSessionUiState(): SharedSessionUiState =
    session.toSharedSessionUiState(
        loadedFromPosition = loadedFromPosition,
        totalMessageCount = totalMessageCount,
    )

internal fun SharedSessionUiState.toPersistedSession(): PersistedChatSession {
    val persistedMessages = messages.toPersistedMessages()
    return PersistedChatSession(
        id = id,
        title = title,
        preview = deriveSharedSessionMetadata(persistedMessages).second,
        messages = persistedMessages,
        chromeEnabled = chromeEnabled,
        hasCustomTitle = hasCustomTitle,
        selectedSkillIds = selectedSkillIds.toList(),
        activeSkills = activeSkills.toList(),
        activeMcpServerIds = activeMcpServerIds.toList(),
        selectedModelKey = selectedModelKey,
    )
}
