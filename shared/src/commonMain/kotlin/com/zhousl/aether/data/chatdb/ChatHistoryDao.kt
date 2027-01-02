package com.zhousl.aether.data.chatdb

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

data class ChatTurnReferences(
    val session: ChatAgentSessionEntity,
    val messageIds: List<String>,
    val entryIds: List<String>,
)

@Dao
interface ChatHistoryDao {
    @Transaction
    suspend fun replaceAll(
        sessions: List<ChatSessionEntity>,
        messages: List<ChatMessageEntity>,
        workspaceFileRefs: List<ChatWorkspaceFileRefEntity>,
        meta: ChatStateMetaEntity,
    ) {
        deleteAllAgentMessageRefs()
        deleteAllAgentSessions()
        deleteAllWorkspaceFileRefs()
        deleteAllMessages()
        deleteAllSessions()
        if (sessions.isNotEmpty()) upsertSessions(sessions)
        if (messages.isNotEmpty()) upsertMessages(messages)
        if (workspaceFileRefs.isNotEmpty()) upsertWorkspaceFileRefs(workspaceFileRefs)
        upsertMeta(meta)
    }

    @Query("SELECT * FROM chat_sessions ORDER BY sortOrder ASC")
    fun observeSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions ORDER BY sortOrder ASC")
    suspend fun getSessions(): List<ChatSessionEntity>

    @Query("SELECT * FROM chat_state_meta WHERE id = :id")
    fun observeMeta(id: String = ChatStateMetaEntityId): Flow<ChatStateMetaEntity?>

    @Query("SELECT * FROM chat_state_meta WHERE id = :id")
    suspend fun getMeta(id: String = ChatStateMetaEntityId): ChatStateMetaEntity?

    @Query("SELECT * FROM chat_sessions WHERE id = :sessionId")
    suspend fun getSession(sessionId: String): ChatSessionEntity?

    @Query("SELECT * FROM chat_agent_sessions WHERE chatSessionId = :sessionId")
    suspend fun getAgentSession(sessionId: String): ChatAgentSessionEntity?

    @Query("SELECT * FROM chat_agent_sessions ORDER BY updatedAtMillis DESC")
    suspend fun getAgentSessions(): List<ChatAgentSessionEntity>

    @Query("SELECT * FROM chat_agent_message_refs WHERE chatSessionId = :sessionId ORDER BY aetherMessageId, ordinal")
    suspend fun getAgentMessageRefs(sessionId: String): List<ChatAgentMessageRefEntity>

    @Query("SELECT * FROM chat_agent_message_refs WHERE chatSessionId = :sessionId AND aetherMessageId = :messageId ORDER BY ordinal")
    suspend fun getAgentMessageRefs(sessionId: String, messageId: String): List<ChatAgentMessageRefEntity>

    @Query("SELECT COUNT(*) FROM chat_messages WHERE sessionId = :sessionId AND position >= 0")
    suspend fun getMessageCountForSession(sessionId: String): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM chat_messages WHERE sessionId = :sessionId AND position >= 0")
    suspend fun getActiveMessageEnd(sessionId: String): Int

    @Query("""
        SELECT EXISTS(SELECT 1 FROM chat_messages
            WHERE sessionId = :sessionId AND position >= 0 AND position < :beforePosition AND id IN (:ids))
    """)
    suspend fun hasMessageInPrefix(sessionId: String, beforePosition: Int, ids: List<String>): Boolean

    @Query("SELECT COUNT(*) FROM chat_messages WHERE sessionId = :sessionId AND responseGroupId = :responseGroupId AND position >= :fromPosition")
    suspend fun getMessageCountForResponseGroup(
        sessionId: String,
        responseGroupId: String,
        fromPosition: Int,
    ): Int

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId AND position >= 0 ORDER BY position ASC")
    suspend fun getMessagesForSession(sessionId: String): List<ChatMessageEntity>

    @Query("""
        SELECT MIN(position) FROM chat_messages WHERE sessionId = :sessionId AND position >= 0
        AND responseGroupId = (SELECT responseGroupId FROM chat_messages
            WHERE sessionId = :sessionId AND position = :position AND responseGroupId != '')
    """)
    suspend fun firstPositionInResponseGroup(sessionId: String, position: Int): Int?

    @Query("""
        SELECT sessionId, id, position, author, text, createdAtMillis, responseGroupId,
               displayKind, messageSchemaVersion, hasUsageStatistics, isIncomplete,
               CASE WHEN length(CAST(messageJson AS BLOB)) <= :maxBytes THEN messageJson ELSE '' END AS messageJson
        FROM chat_messages WHERE sessionId = :sessionId AND position >= :fromPosition AND position < :toPosition
        ORDER BY position ASC
    """)
    suspend fun getBoundedMessageRows(
        sessionId: String,
        fromPosition: Int,
        toPosition: Int,
        maxBytes: Int,
    ): List<ChatMessageEntity>

    @Query("SELECT messageJson = :json FROM chat_messages WHERE sessionId = :sessionId AND id = :messageId")
    suspend fun hasExactMessageJson(sessionId: String, messageId: String, json: String): Boolean

    @Query("SELECT id FROM chat_messages WHERE sessionId = :sessionId AND position >= :fromPosition")
    suspend fun getActiveMessageIdsFromPosition(
        sessionId: String,
        fromPosition: Int,
    ): List<String>

    @Query("SELECT id FROM chat_messages WHERE sessionId = :sessionId AND position >= 0 AND position < :beforePosition ORDER BY position DESC LIMIT 1")
    suspend fun getLastActiveMessageIdBeforePosition(
        sessionId: String,
        beforePosition: Int,
    ): String?

    suspend fun getLatestAlignedMessagesForSession(
        sessionId: String,
        limit: Int = DefaultInitialTailMessageLimit,
        expectedCount: Int? = null,
    ): List<ChatMessageEntity> {
        val count = expectedCount ?: getMessageCountForSession(sessionId)
        // Positions are unique. A gap before the first page would otherwise
        // make COUNT(*) exclude a real message at the end of the conversation.
        check(getActiveMessageEnd(sessionId) == count) { "Incomplete chat history." }
        return getOlderAlignedMessagesForSession(sessionId, count, limit)
    }

    suspend fun getOlderAlignedMessagesForSession(
        sessionId: String,
        beforePosition: Int,
        limit: Int = DefaultOlderMessagePageSize,
    ): List<ChatMessageEntity> {
        require(limit > 0)
        if (beforePosition <= 0) return emptyList()
        val start = (beforePosition - limit).coerceAtLeast(0)
        // Include intervening rows as well, e.g. a steering message inside a response group.
        val aligned = if (start == 0) 0 else firstPositionInResponseGroup(sessionId, start) ?: start
        return readMessageRange(sessionId, aligned, beforePosition) { it }
    }

    @Query("""
        SELECT sessionId, COUNT(*) AS messageCount, MAX(COALESCE(createdAtMillis, 0)) AS lastMessageAtMillis
        FROM chat_messages
        WHERE sessionId IN (:sessionIds) AND position >= 0
        GROUP BY sessionId
    """)
    suspend fun getMessageStatsForSessions(sessionIds: List<String>): List<ChatSessionMessageStatsEntity>

    @Query("""
        SELECT sessionId, COUNT(*) AS messageCount, MAX(COALESCE(createdAtMillis, 0)) AS lastMessageAtMillis
        FROM chat_messages
        WHERE sessionId IN (:sessionIds) AND position >= 0
        GROUP BY sessionId
    """)
    fun observeMessageStatsForSessions(sessionIds: List<String>): Flow<List<ChatSessionMessageStatsEntity>>

    @Query("""
        SELECT sessionId, id, position, author, text, createdAtMillis, responseGroupId, displayKind, messageSchemaVersion, length(messageJson) AS messageJsonLength, isIncomplete
        FROM chat_messages
        WHERE hasUsageStatistics = 1 AND position >= 0
        ORDER BY sessionId ASC, position ASC
    """)
    suspend fun getUsageStatisticsMessageSummaries(): List<ChatMessageSummaryEntity>

    @Query("""
        SELECT sessionId, id, position, author, text, createdAtMillis, responseGroupId, displayKind, messageSchemaVersion, length(messageJson) AS messageJsonLength, isIncomplete
        FROM chat_messages
        WHERE sessionId = :sessionId AND position >= 0
        ORDER BY position ASC
    """)
    fun observeMessageSummariesForSession(sessionId: String): Flow<List<ChatMessageSummaryEntity>>

    @Query("""
        SELECT sessionId, id, position, author, text, createdAtMillis, responseGroupId, displayKind, messageSchemaVersion, length(messageJson) AS messageJsonLength, isIncomplete
        FROM chat_messages
        WHERE sessionId IN (:sessionIds) AND position >= 0
        ORDER BY sessionId ASC, position ASC
    """)
    suspend fun getMessageSummariesForSessions(sessionIds: List<String>): List<ChatMessageSummaryEntity>

    suspend fun getMessageSummariesForSession(sessionId: String): List<ChatMessageSummaryEntity> =
        observeMessageSummariesForSession(sessionId).first()

    @Query("SELECT length(CAST(messageJson AS BLOB)) FROM chat_messages WHERE sessionId = :sessionId AND id = :messageId")
    suspend fun getMessageJsonByteLength(sessionId: String, messageId: String): Int?

    @Query("""
        SELECT substr(CAST(messageJson AS BLOB), :start, :length)
        FROM chat_messages WHERE sessionId = :sessionId AND id = :messageId
    """)
    suspend fun getMessageJsonBytes(
        sessionId: String,
        messageId: String,
        start: Int,
        length: Int,
    ): ByteArray?

    @Query("""
        SELECT DISTINCT path
        FROM chat_workspace_file_refs
        WHERE sessionId = :sessionId
        ORDER BY path ASC
    """)
    suspend fun getWorkspaceFilePathsForSession(sessionId: String): List<String>

    @Query("""
        SELECT DISTINCT path
        FROM chat_workspace_file_refs
        WHERE sessionId = :sessionId AND messageId IN (:messageIds)
        ORDER BY path ASC
    """)
    suspend fun getWorkspaceFilePathsForMessages(
        sessionId: String,
        messageIds: List<String>,
    ): List<String>

    @Query("""
        SELECT sessionId, messageId, path
        FROM chat_workspace_file_refs
        WHERE path IN (:paths)
        ORDER BY path ASC
    """)
    suspend fun getWorkspaceFileRefsForPaths(paths: List<String>): List<ChatWorkspaceFileRefEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: ChatStateMetaEntity)

    @Upsert
    suspend fun upsertSession(session: ChatSessionEntity)

    @Upsert
    suspend fun upsertSessions(sessions: List<ChatSessionEntity>)

    @Upsert
    suspend fun upsertAgentSession(session: ChatAgentSessionEntity)

    @Upsert
    suspend fun upsertAgentMessageRefs(refs: List<ChatAgentMessageRefEntity>)

    @Transaction
    suspend fun saveTurnReferences(turn: ChatTurnReferences) {
        val session = turn.session
        val id = session.chatSessionId
        if (getSession(id) == null) return
        if (session.piSessionId.isNotBlank() && session.jsonlPath.isNotBlank()) {
            upsertAgentSession(session)
            // An upsert hitting another row's unique piSessionId can update
            // zero rows without throwing. Never attach entries to that session.
            check(getAgentSession(id) == session) { "Pi session mapping was not saved." }
        }
        val entries = turn.entryIds.map(String::trim).filter(String::isNotEmpty).distinct()
        val refs = turn.messageIds.map(String::trim).filter(String::isNotEmpty).distinct().flatMap { messageId ->
            entries.mapIndexed { ordinal, entryId -> ChatAgentMessageRefEntity(id, messageId, entryId, ordinal) }
        }
        if (refs.isNotEmpty()) upsertAgentMessageRefs(refs)
    }

    @Query("UPDATE chat_sessions SET selectedModelKey = :selectedModelKey WHERE id = :sessionId")
    suspend fun updateSelectedModelKey(sessionId: String, selectedModelKey: String)

    @Upsert
    suspend fun upsertMessage(message: ChatMessageEntity)

    @Upsert
    suspend fun upsertMessages(messages: List<ChatMessageEntity>)

    @Upsert
    suspend fun upsertWorkspaceFileRefs(refs: List<ChatWorkspaceFileRefEntity>)

    /**
     * Synchronizes the active history from its first changed message.
     *
     * Compare before clearing parked checkpoint rows so unchanged history and its references remain intact.
     */
    @Transaction
    suspend fun syncMessagesForSession(
        sessionId: String,
        messages: List<ChatMessageEntity>,
        retainedAgentMessageIds: Set<String>,
        workspaceFileRefs: List<ChatWorkspaceFileRefEntity> = emptyList(),
        basePosition: Int = 0,
    ) {
        val canonical = canonicalActiveChatMessages(sessionId, messages, basePosition = basePosition)
        val existingCount = getMessageCountForSession(sessionId)
        check(basePosition <= existingCount) { "Cannot write a suffix without its stored prefix." }
        if (basePosition > 0) {
            check(getActiveMessageEnd(sessionId) == existingCount) { "Incomplete chat history." }
            // Upserting an ID that also belongs to the prefix would move that
            // row, leaving a hole and detaching the original attachment refs.
            canonical.chunked(ChatHistoryAgentRefSyncChunkSize).forEach { batch ->
                check(!hasMessageInPrefix(sessionId, basePosition, batch.map(ChatMessageEntity::id))) {
                    "Cannot move an unread message into the loaded suffix."
                }
            }
        }
        val retainedMessageIds = retainedAgentMessageIds + canonical.map(ChatMessageEntity::id)
        if (basePosition == 0) {
            // Retain branch-only IDs from the snapshot; they have no row in chat_messages.
            getAgentMessageRefs(sessionId)
                .asSequence()
                .map(ChatAgentMessageRefEntity::aetherMessageId)
                .distinct()
                .filterNot(retainedMessageIds::contains)
                .toList()
                .chunked(ChatHistoryAgentRefSyncChunkSize)
                .forEach { batch -> deleteAgentMessageRefsForMessages(sessionId, batch) }
        } else {
            // Unloaded prefix rows [0, basePosition) are preserved untouched; only prune refs
            // for messages previously in the loaded suffix that were removed.
            getActiveMessageIdsFromPosition(sessionId, basePosition)
                .asSequence()
                .distinct()
                .filterNot(retainedMessageIds::contains)
                .toList()
                .chunked(ChatHistoryAgentRefSyncChunkSize)
                .forEach { batch -> deleteAgentMessageRefsForMessages(sessionId, batch) }
        }
        val canonicalEndPosition = basePosition + canonical.size
        var firstChangedPosition: Int? = null
        for (offset in canonical.indices step ChatHistoryMessageSyncChunkSize) {
            val endOffset = minOf(offset + ChatHistoryMessageSyncChunkSize, canonical.size)
            val startPosition = basePosition + offset
            val endPosition = basePosition + endOffset
            val incomingBatch = canonical.subList(offset, endOffset)
            val existingBatch = getBoundedMessageRows(sessionId, startPosition, endPosition, InlineMessageBytes)
                .mapIndexed { index, stored ->
                    // Do not materialize a large legacy row just to compare it with the compact replacement.
                    val incoming = incomingBatch[index]
                    if (stored.messageJson.isEmpty() && stored.id == incoming.id &&
                        hasExactMessageJson(sessionId, stored.id, incoming.messageJson)
                    ) stored.copy(messageJson = incoming.messageJson) else stored
                }
            firstChangedPosition = firstChangedMessagePosition(existingBatch, incomingBatch, startPosition)
            if (firstChangedPosition != null) break
        }
        val syncFromPosition = firstChangedPosition ?: canonicalEndPosition.takeIf { existingCount > canonicalEndPosition }
        if (syncFromPosition == null) {
            if (getStoredParkedMessageCount(sessionId) > 0) {
                deleteParkedMessagesForSession(sessionId)
                deleteWorkspaceFileRefsForInactiveMessages(sessionId)
            }
            return
        }

        val changedMessages = canonical.subList(syncFromPosition - basePosition, canonical.size)
        deleteWorkspaceFileRefsFromPosition(sessionId, syncFromPosition)
        deleteMessagesFromPosition(sessionId, syncFromPosition)
        deleteParkedMessagesForSession(sessionId)
        changedMessages
            .chunked(ChatHistoryMessageSyncChunkSize)
            .forEach { batch -> upsertMessages(batch) }
        deleteWorkspaceFileRefsForInactiveMessages(sessionId)
        val changedMessageIds = changedMessages.asSequence().map(ChatMessageEntity::id).toSet()
        workspaceFileRefs
            .asSequence()
            .filter { it.messageId in changedMessageIds }
            .chunked(ChatHistoryWorkspaceRefSyncChunkSize)
            .forEach { batch -> upsertWorkspaceFileRefs(batch.toList()) }
    }

    @Query("SELECT COUNT(*) FROM chat_messages WHERE sessionId = :sessionId AND position < 0")
    suspend fun getStoredParkedMessageCount(sessionId: String): Int

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId AND position < 0")
    suspend fun deleteParkedMessagesForSession(sessionId: String)

    @Query("DELETE FROM chat_workspace_file_refs WHERE sessionId = :sessionId AND messageId = :messageId")
    suspend fun deleteWorkspaceFileRefsForMessage(sessionId: String, messageId: String)

    @Query("DELETE FROM chat_workspace_file_refs WHERE sessionId = :sessionId AND messageId IN (SELECT id FROM chat_messages WHERE sessionId = :sessionId AND responseGroupId = :responseGroupId AND position >= :fromPosition)")
    suspend fun deleteWorkspaceFileRefsForResponseGroup(
        sessionId: String,
        responseGroupId: String,
        fromPosition: Int,
    )

    @Query("DELETE FROM chat_workspace_file_refs WHERE sessionId = :sessionId AND messageId IN (SELECT id FROM chat_messages WHERE sessionId = :sessionId AND position >= :fromPosition)")
    suspend fun deleteWorkspaceFileRefsFromPosition(sessionId: String, fromPosition: Int)

    @Query("DELETE FROM chat_workspace_file_refs WHERE sessionId = :sessionId AND messageId NOT IN (SELECT id FROM chat_messages WHERE sessionId = :sessionId AND position >= 0)")
    suspend fun deleteWorkspaceFileRefsForInactiveMessages(sessionId: String)

    @Query("DELETE FROM chat_workspace_file_refs WHERE sessionId = :sessionId")
    suspend fun deleteWorkspaceFileRefsForSession(sessionId: String)

    @Query("DELETE FROM chat_workspace_file_refs WHERE sessionId NOT IN (:sessionIds)")
    suspend fun deleteWorkspaceFileRefsExceptSessions(sessionIds: List<String>)

    @Query("DELETE FROM chat_workspace_file_refs")
    suspend fun deleteAllWorkspaceFileRefs()

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId AND position >= :fromPosition")
    suspend fun deleteMessagesFromPosition(sessionId: String, fromPosition: Int)

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId AND responseGroupId = :responseGroupId AND position >= :fromPosition")
    suspend fun deleteMessagesForResponseGroup(
        sessionId: String,
        responseGroupId: String,
        fromPosition: Int,
    )

    @Query("""
        SELECT id
        FROM chat_messages
        WHERE sessionId = :sessionId
            AND position >= :fromPosition
            AND position < :toPosition
            AND (responseGroupId IS NULL OR responseGroupId != :responseGroupId)
    """)
    suspend fun getMessageIdsToParkOutsideResponseGroup(
        sessionId: String,
        responseGroupId: String,
        fromPosition: Int,
        toPosition: Int,
    ): List<String>

    @Query("""
        UPDATE chat_messages
        SET position = -position - 1
        WHERE sessionId = :sessionId
            AND position >= :fromPosition
            AND position < :toPosition
            AND (responseGroupId IS NULL OR responseGroupId != :responseGroupId)
    """)
    suspend fun parkMessagesFromPositionOutsideResponseGroup(
        sessionId: String,
        responseGroupId: String,
        fromPosition: Int,
        toPosition: Int,
    )

    @Query("""
        UPDATE chat_messages
        SET position = (-position - 1) + :positionDelta
        WHERE sessionId = :sessionId
            AND id IN (:parkedMessageIds)
            AND position >= (0 - :toPosition)
            AND position <= (0 - :fromPosition) - 1
            AND (-position - 1) + :positionDelta >= :checkpointEndPosition
            AND (responseGroupId IS NULL OR responseGroupId != :responseGroupId)
    """)
    suspend fun restoreParkedMessagesOutsideResponseGroup(
        sessionId: String,
        responseGroupId: String,
        fromPosition: Int,
        toPosition: Int,
        checkpointEndPosition: Int,
        parkedMessageIds: List<String>,
        positionDelta: Int,
    )

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("DELETE FROM chat_agent_sessions WHERE chatSessionId = :sessionId")
    suspend fun deleteAgentSession(sessionId: String)

    @Query("DELETE FROM chat_agent_message_refs WHERE chatSessionId = :sessionId AND aetherMessageId IN (:messageIds)")
    suspend fun deleteAgentMessageRefsForMessages(sessionId: String, messageIds: List<String>)

    @Query("DELETE FROM chat_agent_message_refs WHERE chatSessionId = :sessionId")
    suspend fun deleteAgentMessageRefs(sessionId: String)

    @Query("DELETE FROM chat_agent_sessions")
    suspend fun deleteAllAgentSessions()

    @Query("DELETE FROM chat_agent_message_refs")
    suspend fun deleteAllAgentMessageRefs()

    @Query("DELETE FROM chat_sessions WHERE id NOT IN (:sessionIds)")
    suspend fun deleteSessionsExcept(sessionIds: List<String>)

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: String)

    @Query("DELETE FROM chat_messages WHERE sessionId NOT IN (:sessionIds)")
    suspend fun deleteMessagesExceptSessions(sessionIds: List<String>)

    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllMessages()

    @Query("DELETE FROM chat_sessions")
    suspend fun deleteAllSessions()
}
