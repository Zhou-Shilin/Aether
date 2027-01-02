package com.zhousl.aether.data.chatdb

internal const val ChatHistoryMessageSyncChunkSize = 64
internal const val ChatHistoryMessageReadBatchSize = 64
internal const val ChatHistoryWorkspaceRefSyncChunkSize = 64
internal const val ChatHistoryAgentRefSyncChunkSize = 500
const val DefaultInitialTailMessageLimit = 40
const val DefaultOlderMessagePageSize = 60

fun canonicalActiveChatMessages(
    sessionId: String,
    messages: List<ChatMessageEntity>,
    basePosition: Int = 0,
): List<ChatMessageEntity> {
    require(basePosition >= 0) { "basePosition must be non-negative." }
    if (messages.isEmpty()) return emptyList()
    val seenIds = HashSet<String>(messages.size)
    return messages.mapIndexed { index, message ->
        require(message.sessionId == sessionId) {
            "Message ${message.id} belongs to ${message.sessionId}, not $sessionId."
        }
        require(message.id.isNotBlank()) { "Chat message IDs cannot be blank." }
        require(seenIds.add(message.id)) {
            "Duplicate chat message id ${message.id} in session $sessionId."
        }
        val expectedPosition = basePosition + index
        if (message.position == expectedPosition) message else message.copy(position = expectedPosition)
    }
}

/** Finds the first differing position in a dense incoming batch starting at [startPosition]. */
fun firstChangedMessagePosition(
    existing: List<ChatMessageEntity>,
    incoming: List<ChatMessageEntity>,
    startPosition: Int,
): Int? {
    require(startPosition >= 0) { "startPosition must be non-negative." }
    return incoming.indices.firstOrNull { index ->
        val stored = existing.getOrNull(index)
        stored?.position != startPosition + index || stored != incoming[index]
    }?.let { startPosition + it }
}
