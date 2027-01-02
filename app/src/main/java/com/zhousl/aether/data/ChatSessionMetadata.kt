package com.zhousl.aether.data

import com.zhousl.aether.ui.ChatMessage
import com.zhousl.aether.ui.ChatSession
import com.zhousl.aether.ui.MessageDisplayKind
import com.zhousl.aether.ui.MessageAuthor
import com.zhousl.aether.ui.syncActiveBranches

internal fun ChatSession.withDerivedMessages(
    messages: List<ChatMessage>,
): ChatSession {
    val synced = syncActiveBranches(messages)
    val metadata = deriveSessionMetadata(synced)
    val preserveStoredTitle = hasCustomTitle || (loadedFromPosition > 0 && title.isNotBlank())
    return copy(
        title = if (preserveStoredTitle) title else metadata.first,
        preview = if (synced.isEmpty() && loadedFromPosition > 0 && preview.isNotBlank()) {
            preview
        } else {
            metadata.second
        },
        messages = synced,
        messageCount = loadedFromPosition + synced.size,
        lastMessageAtMillis = synced.maxOfOrNull { it.createdAtMillis } ?: lastMessageAtMillis,
    )
}

private fun deriveSessionMetadata(messages: List<ChatMessage>): Pair<String, String> {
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
    return title to preview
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
