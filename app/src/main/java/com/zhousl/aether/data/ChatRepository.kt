package com.zhousl.aether.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.deferredTransaction
import androidx.room.immediateTransaction
import androidx.room.useReaderConnection
import androidx.room.useWriterConnection
import com.zhousl.aether.data.chatdb.ChatHistoryDao
import com.zhousl.aether.data.chatdb.ChatHistoryDatabase
import com.zhousl.aether.data.chatdb.AndroidChatHistoryDatabaseFactory
import com.zhousl.aether.data.chatdb.ChatAgentMessageRefEntity
import com.zhousl.aether.data.chatdb.ChatTurnReferences
import com.zhousl.aether.data.chatdb.ChatAgentSessionEntity
import com.zhousl.aether.data.chatdb.ChatMessageEntity
import com.zhousl.aether.data.chatdb.ChatSessionEntity
import com.zhousl.aether.data.chatdb.ChatSessionMessageStatsEntity
import com.zhousl.aether.data.chatdb.ChatStateMetaEntity
import com.zhousl.aether.data.chatdb.ChatWorkspaceFileRefEntity
import com.zhousl.aether.data.chatdb.DefaultInitialTailMessageLimit
import com.zhousl.aether.data.chatdb.DefaultOlderMessagePageSize
import com.zhousl.aether.data.chatdb.readMessageJson
import com.zhousl.aether.data.chatdb.readMessageRange
import com.zhousl.aether.ui.hasUnloadedHistory
import com.zhousl.aether.ui.AttachmentKind
import com.zhousl.aether.ui.AttachmentWorkspaceState
import com.zhousl.aether.ui.ChatAttachment
import com.zhousl.aether.ui.ChatBranchGroup
import com.zhousl.aether.ui.ChatMessage
import com.zhousl.aether.ui.ChatSession
import com.zhousl.aether.ui.ChatToolInvocation
import com.zhousl.aether.ui.ChatUsageStatistics
import com.zhousl.aether.ui.MessageAuthor
import com.zhousl.aether.ui.MessageDisplayKind
import com.zhousl.aether.ui.ReasoningSummaryChunk
import com.zhousl.aether.ui.ReasoningTrace
import com.zhousl.aether.ui.syncActiveBranches
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject

private const val DraftSessionId = "draft"
internal const val MessageJsonBatchByteLimit = 64 * 1024
private const val MaxMessagesPerJsonBatch = 8
private const val WorkspaceFileRefQueryChunkSize = 500

internal fun shouldStartNewMessageJsonBatch(currentBytes: Long, nextBytes: Long): Boolean =
    currentBytes > 0L && nextBytes > MessageJsonBatchByteLimit - currentBytes


internal val Context.chatDataStore by preferencesDataStore(
    name = "aether_chats",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class PersistedChatState(
    val sessions: List<ChatSession> = emptyList(),
    val currentSessionId: String = DraftSessionId,
)

data class ChatUsageStatisticsSnapshot(
    val sessionId: String,
    val statistics: ChatUsageStatistics,
)

data class AssistantResponseCheckpointTarget(
    val sessionId: String,
    val responseGroupId: String,
)

data class AssistantResponseCheckpoint(
    val target: AssistantResponseCheckpointTarget,
    val fromPosition: Int,
    val messages: List<ChatMessage>,
) {
    init {
        require(fromPosition >= 0) { "fromPosition must be non-negative" }
        require(messages.isNotEmpty()) { "messages must not be empty" }
        require(messages.all { it.responseGroupId == target.responseGroupId }) {
            "checkpoint messages must belong to the target response"
        }
    }
}

enum class PersistedChatWriteIntent {
    SyncSnapshot,
    SelectSession,
    DeleteSession,
    ReplaceFromImport,
}

interface ChatStatePersistence {
    val chatState: Flow<PersistedChatState>

    suspend fun getSessionTail(sessionId: String, limit: Int = DefaultInitialTailMessageLimit): ChatSession?

    suspend fun updateChatState(
        sessions: List<ChatSession>,
        currentSessionId: String,
        writeIntent: PersistedChatWriteIntent = PersistedChatWriteIntent.SyncSnapshot,
    )

    suspend fun saveTurnReferences(turn: ChatTurnReferences)

    suspend fun upsertAssistantResponseCheckpoints(
        checkpoints: List<AssistantResponseCheckpoint>,
    )
}

private data class AssistantResponseCheckpointUpsert(
    val sessionId: String,
    val responseGroupId: String,
    val fromPosition: Int,
    val messages: List<ChatMessage>,
)

// BundledSQLiteDriver databases use Room's connection-based transaction API.
private suspend fun <R> ChatHistoryDatabase.withTransaction(
    block: suspend () -> R,
): R = useWriterConnection { connection ->
    connection.immediateTransaction {
        block()
    }
}

private suspend fun <R> ChatHistoryDatabase.withReadTransaction(
    block: suspend () -> R,
): R = useReaderConnection { connection ->
    connection.deferredTransaction {
        block()
    }
}

class ChatRepository(
    private val context: Context,
    private val database: ChatHistoryDatabase = AndroidChatHistoryDatabaseFactory.getInstance(context),
) : ChatStatePersistence {
    private val chatHistoryDao: ChatHistoryDao = database.chatHistoryDao()
    private val showcaseInitializationMutex = Mutex()
    private var showcaseInitialized = false
    @Volatile
    private var legacyMigrationVerified = false

    override val chatState: Flow<PersistedChatState> = flow {
        migrateLegacyChatStateIfNeeded()
        if (com.zhousl.aether.BuildConfig.SHOWCASE_MODE) {
            showcaseInitializationMutex.withLock {
                if (!showcaseInitialized) {
                    val rows = chatHistoryDao.getSessions()
                    val demos = AndroidShowcase.sessions().map { demo ->
                        val selectedModel = rows.firstOrNull { it.id == demo.id }?.selectedModelKey
                        demo.copy(selectedModelKey = selectedModel?.takeIf(String::isNotBlank) ?: demo.selectedModelKey)
                    }
                    val existing = rows.filterNot { ShowcaseCatalog.isSession(it.id) }
                        .map { row -> row.toChatSession(emptyList(), metadataOnly = true) }
                    val currentId = chatHistoryDao.getMeta()?.currentSessionId
                        ?.takeIf { id -> demos.any { it.id == id } }
                    // Non-demo rows contain metadata only; keep one of the fully loaded demos active.
                    updateChatState(demos + existing, currentId ?: demos.first().id)
                    showcaseInitialized = true
                }
            }
        }
        // A single, consistent snapshot of the index. Read the current page separately
        // so a damaged conversation cannot make all other sessions inaccessible.
        val index = database.withReadTransaction {
            val rows = chatHistoryDao.getSessions()
            val currentId = chatHistoryDao.getMeta()?.currentSessionId
                ?.takeIf { id -> rows.any { it.id == id } } ?: DraftSessionId
            val stats = rows.map { it.id }.chunked(WorkspaceFileRefQueryChunkSize)
                .flatMap { chatHistoryDao.getMessageStatsForSessions(it) }
                .associateBy { it.sessionId }
            PersistedChatState(
                sessions = rows.map { it.toChatSession(emptyList(), stats[it.id], metadataOnly = true) },
                currentSessionId = currentId,
            )
        }
        emit(index)
    }

    override suspend fun updateChatState(
        sessions: List<ChatSession>,
        currentSessionId: String,
        writeIntent: PersistedChatWriteIntent,
    ) {
        migrateLegacyChatStateIfNeeded()
        replaceChatStateBatched(
            sessions = sessions,
            currentSessionId = currentSessionId,
            migrationComplete = true,
            writeIntent = writeIntent,
        )
    }

    suspend fun updateChatState(
        sessions: List<ChatSession>,
        currentSessionId: String,
    ) {
        updateChatState(
            sessions = sessions,
            currentSessionId = currentSessionId,
            writeIntent = PersistedChatWriteIntent.SyncSnapshot,
        )
    }

    override suspend fun getSessionTail(
        sessionId: String,
        limit: Int,
    ): ChatSession? {
        migrateLegacyChatStateIfNeeded()
        return database.withReadTransaction {
            val session = chatHistoryDao.getSession(sessionId) ?: return@withReadTransaction null
            val stats = chatHistoryDao.getMessageStatsForSessions(listOf(sessionId)).firstOrNull()
            val entities = chatHistoryDao.getLatestAlignedMessagesForSession(sessionId, limit, stats?.messageCount ?: 0)
            val loadedFromPosition = entities.firstOrNull()?.position ?: 0
            val messages = entities.map(ChatMessageEntityMapper::decodeStoredMessage)
            session.toChatSession(
                messages = messages,
                stats = stats,
                loadedFromPosition = loadedFromPosition,
            )
        }
    }

    suspend fun loadOlderMessagesForSession(
        sessionId: String,
        beforePosition: Int,
        limit: Int = DefaultOlderMessagePageSize,
    ): Pair<Int, List<ChatMessage>> {
        migrateLegacyChatStateIfNeeded()
        if (beforePosition <= 0 || limit <= 0) return 0 to emptyList()
        return database.withReadTransaction {
            val entities = chatHistoryDao.getOlderAlignedMessagesForSession(
                sessionId = sessionId,
                beforePosition = beforePosition,
                limit = limit,
            )
            val newLoadedFromPosition = entities.firstOrNull()?.position ?: 0
            val decoded = entities.map(ChatMessageEntityMapper::decodeStoredMessage)
            newLoadedFromPosition to decoded
        }
    }

    suspend fun loadAllMessagesBeforePosition(
        sessionId: String,
        beforePosition: Int,
    ): List<ChatMessage> {
        migrateLegacyChatStateIfNeeded()
        if (beforePosition <= 0) return emptyList()
        return database.withReadTransaction {
            chatHistoryDao.readMessageRange(sessionId, 0, beforePosition, ChatMessageEntityMapper::decodeStoredMessage)
        }
    }

    suspend fun getLastActiveMessageIdBeforePosition(
        sessionId: String,
        beforePosition: Int,
    ): String? {
        migrateLegacyChatStateIfNeeded()
        if (beforePosition <= 0) return null
        return chatHistoryDao.getLastActiveMessageIdBeforePosition(sessionId, beforePosition)
    }

    suspend fun getSessionWithMessages(sessionId: String): ChatSession? {
        migrateLegacyChatStateIfNeeded()
        return database.withReadTransaction {
            val session = chatHistoryDao.getSession(sessionId) ?: return@withReadTransaction null
            val messages = chatHistoryDao.readAllMessages(sessionId)
            session.toChatSession(messages = messages)
        }
    }

    suspend fun getSessionsWithMessages(): List<ChatSession> {
        migrateLegacyChatStateIfNeeded()
        return database.withReadTransaction {
            val sessions = chatHistoryDao.getSessions()
            if (sessions.isEmpty()) return@withReadTransaction emptyList()
            sessions.map { session ->
                val messages = chatHistoryDao.readAllMessages(session.id)
                session.toChatSession(messages = messages)
            }
        }
    }

    suspend fun getUsageStatisticsSnapshot(): List<ChatUsageStatisticsSnapshot> {
        migrateLegacyChatStateIfNeeded()
        return database.withReadTransaction {
            chatHistoryDao.getUsageStatisticsMessageSummaries().mapNotNull { row ->
                val json = chatHistoryDao.readMessageJson(row.sessionId, row.id)
                val statistics = json.parseUsageStatisticsOrNull() ?: return@mapNotNull null
                ChatUsageStatisticsSnapshot(sessionId = row.sessionId, statistics = statistics)
            }
        }
    }

    suspend fun upsertSessionSnapshot(
        session: ChatSession,
        sortOrder: Long,
    ) {
        migrateLegacyChatStateIfNeeded()
        database.withTransaction {
            chatHistoryDao.upsertSession(session.toSessionEntity(sortOrder))
        }
    }

    suspend fun upsertAgentSessionMetadata(
        chatSessionId: String,
        piSessionId: String,
        jsonlPath: String,
        runtime: String,
        migrationVersion: Int = 1,
    ) {
        if (chatSessionId.isBlank() || piSessionId.isBlank() || jsonlPath.isBlank()) return
        migrateLegacyChatStateIfNeeded()
        database.withTransaction {
            chatHistoryDao.upsertAgentSession(
                ChatAgentSessionEntity(
                    chatSessionId = chatSessionId,
                    piSessionId = piSessionId,
                    jsonlPath = jsonlPath,
                    runtime = runtime,
                    migrationVersion = migrationVersion,
                    updatedAtMillis = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun getAgentSessionMetadata(chatSessionId: String): ChatAgentSessionEntity? {
        migrateLegacyChatStateIfNeeded()
        return database.withReadTransaction { chatHistoryDao.getAgentSession(chatSessionId) }
    }

    suspend fun getAgentMessageEntryIds(chatSessionId: String, messageId: String): List<String> {
        migrateLegacyChatStateIfNeeded()
        return database.withReadTransaction {
            chatHistoryDao.getAgentMessageRefs(chatSessionId, messageId).map { it.piEntryId }
        }
    }

    suspend fun upsertAgentMessageRefs(
        chatSessionId: String,
        aetherMessageIds: List<String>,
        piEntryIds: List<String>,
    ) {
        if (aetherMessageIds.isEmpty() || piEntryIds.isEmpty()) return
        migrateLegacyChatStateIfNeeded()
        val refs = aetherMessageIds.flatMap { messageId ->
            piEntryIds.mapIndexed { ordinal, entryId ->
                ChatAgentMessageRefEntity(
                    chatSessionId = chatSessionId,
                    aetherMessageId = messageId,
                    piEntryId = entryId,
                    ordinal = ordinal,
                )
            }
        }
        database.withTransaction { chatHistoryDao.upsertAgentMessageRefs(refs) }
    }

    override suspend fun saveTurnReferences(turn: ChatTurnReferences) {
        migrateLegacyChatStateIfNeeded()
        chatHistoryDao.saveTurnReferences(turn)
    }

    suspend fun upsertMessageSnapshot(
        sessionId: String,
        message: ChatMessage,
        position: Int,
    ) {
        require(position >= 0) { "position must be non-negative" }
        migrateLegacyChatStateIfNeeded()
        database.withTransaction {
            val messageEntity = ChatMessageEntityMapper.toEntity(
                sessionId = sessionId,
                position = position,
                message = message,
            )
            chatHistoryDao.upsertMessage(messageEntity)
            replaceWorkspaceFileRefsForMessagesInTransaction(
                sessionId = sessionId,
                messages = listOf(message),
            )
        }
    }

    suspend fun deleteSessionById(sessionId: String) {
        migrateLegacyChatStateIfNeeded()
        database.withTransaction {
            chatHistoryDao.deleteSession(sessionId)
            val meta = chatHistoryDao.getMeta()
            if (meta?.currentSessionId == sessionId) {
                chatHistoryDao.upsertMeta(meta.copy(currentSessionId = null))
            }
        }
    }

    suspend fun getUnreferencedWorkspaceFilePathsForDeletedSession(sessionId: String): List<String> {
        migrateLegacyChatStateIfNeeded()
        return database.withTransaction {
            if (chatHistoryDao.getMeta()?.workspaceFileRefsComplete != true) {
                return@withTransaction emptyList()
            }
            val candidatePaths = chatHistoryDao.getWorkspaceFilePathsForSession(sessionId).normalizedWorkspaceFilePaths()
            if (candidatePaths.isEmpty()) {
                emptyList()
            } else {
                val referencedPaths = getWorkspaceFileRefsForPathsChunked(candidatePaths)
                    .asSequence()
                    .filterNot { ref -> ref.sessionId == sessionId }
                    .map { ref -> ref.path }
                    .toSet()
                candidatePaths.filterNot(referencedPaths::contains)
            }
        }
    }

    suspend fun getUnreferencedWorkspaceFilePathsForDeletedMessages(
        sessionId: String,
        messageIds: List<String>,
    ): List<String> {
        migrateLegacyChatStateIfNeeded()
        val safeMessageIds = messageIds.map(String::trim).filter(String::isNotEmpty).distinct()
        if (safeMessageIds.isEmpty()) return emptyList()
        val safeMessageIdSet = safeMessageIds.toSet()
        return database.withTransaction {
            if (chatHistoryDao.getMeta()?.workspaceFileRefsComplete != true) {
                return@withTransaction emptyList()
            }
            val candidatePaths = getWorkspaceFilePathsForMessagesChunked(
                sessionId = sessionId,
                messageIds = safeMessageIds,
            ).normalizedWorkspaceFilePaths()
            if (candidatePaths.isEmpty()) {
                emptyList()
            } else {
                val referencedPaths = getWorkspaceFileRefsForPathsChunked(candidatePaths)
                    .asSequence()
                    .filterNot { ref -> ref.sessionId == sessionId && ref.messageId in safeMessageIdSet }
                    .map { ref -> ref.path }
                    .toSet()
                candidatePaths.filterNot(referencedPaths::contains)
            }
        }
    }

    suspend fun replaceMessagesFromPosition(
        sessionId: String,
        fromPosition: Int,
        messages: List<ChatMessage>,
    ) {
        require(fromPosition >= 0) { "fromPosition must be non-negative" }
        migrateLegacyChatStateIfNeeded()
        database.withTransaction {
            replaceMessagesFromPositionInTransaction(sessionId, fromPosition, messages)
        }
    }

    private suspend fun replaceMessagesFromPositionInTransaction(
        sessionId: String,
        fromPosition: Int,
        messages: List<ChatMessage>,
    ) {
        chatHistoryDao.deleteWorkspaceFileRefsFromPosition(sessionId, fromPosition)
        chatHistoryDao.deleteMessagesFromPosition(sessionId, fromPosition)
        messages.forEach { message ->
            chatHistoryDao.deleteWorkspaceFileRefsForMessage(sessionId, message.id)
        }
        chatHistoryDao.upsertMessagesChunked(
            sessionId = sessionId,
            messages = messages,
            startPosition = fromPosition,
        )
    }

    override suspend fun upsertAssistantResponseCheckpoints(
        checkpoints: List<AssistantResponseCheckpoint>,
    ) {
        if (checkpoints.isEmpty()) return
        val upserts = checkpoints
            .associateBy { it.target }
            .values
            .map { checkpoint ->
                AssistantResponseCheckpointUpsert(
                    sessionId = checkpoint.target.sessionId,
                    responseGroupId = checkpoint.target.responseGroupId,
                    fromPosition = checkpoint.fromPosition,
                    messages = checkpoint.messages,
                )
            }

        database.withTransaction {
            upserts.forEach { upsert ->
                if (chatHistoryDao.getSession(upsert.sessionId) == null) return@forEach
                val previousMessageCount = chatHistoryDao.getMessageCountForResponseGroup(
                    sessionId = upsert.sessionId,
                    responseGroupId = upsert.responseGroupId,
                    fromPosition = upsert.fromPosition,
                )
                val previousSessionMessageCount = chatHistoryDao.getMessageCountForSession(upsert.sessionId)
                val parkedMessageIds = chatHistoryDao.getMessageIdsToParkOutsideResponseGroup(
                    sessionId = upsert.sessionId,
                    responseGroupId = upsert.responseGroupId,
                    fromPosition = upsert.fromPosition,
                    toPosition = previousSessionMessageCount,
                )
                chatHistoryDao.parkMessagesFromPositionOutsideResponseGroup(
                    sessionId = upsert.sessionId,
                    responseGroupId = upsert.responseGroupId,
                    fromPosition = upsert.fromPosition,
                    toPosition = previousSessionMessageCount,
                )
                chatHistoryDao.deleteWorkspaceFileRefsForResponseGroup(
                    sessionId = upsert.sessionId,
                    responseGroupId = upsert.responseGroupId,
                    fromPosition = upsert.fromPosition,
                )
                chatHistoryDao.deleteMessagesForResponseGroup(
                    sessionId = upsert.sessionId,
                    responseGroupId = upsert.responseGroupId,
                    fromPosition = upsert.fromPosition,
                )
                chatHistoryDao.upsertMessages(
                    upsert.messages.mapIndexed { index, message ->
                        ChatMessageEntityMapper.toEntity(
                            sessionId = upsert.sessionId,
                            position = upsert.fromPosition + index,
                            message = message,
                        )
                    }
                )
                if (parkedMessageIds.isNotEmpty()) {
                    chatHistoryDao.restoreParkedMessagesOutsideResponseGroup(
                        sessionId = upsert.sessionId,
                        responseGroupId = upsert.responseGroupId,
                        fromPosition = upsert.fromPosition,
                        toPosition = previousSessionMessageCount,
                        checkpointEndPosition = upsert.fromPosition + upsert.messages.size,
                        parkedMessageIds = parkedMessageIds,
                        positionDelta = upsert.messages.size - previousMessageCount,
                    )
                }
                replaceWorkspaceFileRefsForMessagesInTransaction(
                    sessionId = upsert.sessionId,
                    messages = upsert.messages,
                )
            }
        }
    }

    private suspend fun ChatHistoryDao.upsertMessagesChunked(
        sessionId: String,
        messages: List<ChatMessage>,
        startPosition: Int = 0,
    ) {
        if (messages.isEmpty()) return

        val messageEntities = ArrayList<ChatMessageEntity>()
        val workspaceFileRefs = ArrayList<ChatWorkspaceFileRefEntity>()
        var estimatedJsonBytes = 0L

        suspend fun flushBatch() {
            if (messageEntities.isEmpty()) return
            upsertMessages(messageEntities)
            if (workspaceFileRefs.isNotEmpty()) {
                upsertWorkspaceFileRefs(workspaceFileRefs)
            }
            messageEntities.clear()
            workspaceFileRefs.clear()
            estimatedJsonBytes = 0L
        }

        messages.forEachIndexed { index, message ->
            val messageJson = message.toJson().toString()
            val nextJsonBytes = messageJson.length.toLong() * 2L
            if (
                messageEntities.isNotEmpty() &&
                (messageEntities.size >= MaxMessagesPerJsonBatch ||
                    shouldStartNewMessageJsonBatch(estimatedJsonBytes, nextJsonBytes))
            ) {
                flushBatch()
            }
            messageEntities += ChatMessageEntityMapper.toEntity(
                sessionId = sessionId,
                position = startPosition + index,
                message = message,
                messageJson = messageJson,
            )
            workspaceFileRefs.addAll(message.toWorkspaceFileRefs(sessionId))
            estimatedJsonBytes += nextJsonBytes
        }
        flushBatch()
    }

    private suspend fun replaceChatStateBatched(
        sessions: List<ChatSession>,
        currentSessionId: String,
        migrationComplete: Boolean,
        writeIntent: PersistedChatWriteIntent = PersistedChatWriteIntent.SyncSnapshot,
    ) {
        val safeCurrentSessionId = currentSessionId
            .takeIf { id -> id == DraftSessionId || sessions.any { it.id == id } }
            ?: sessions.firstOrNull()?.id
            ?: DraftSessionId
        if (writeIntent == PersistedChatWriteIntent.SelectSession) {
            database.withTransaction {
                val existingWorkspaceFileRefsComplete = chatHistoryDao.getMeta()?.workspaceFileRefsComplete ?: true
                chatHistoryDao.upsertMeta(
                    ChatStateMetaEntity(
                        currentSessionId = safeCurrentSessionId.toStoredCurrentSessionId(),
                        roomMigrationComplete = migrationComplete,
                        workspaceFileRefsComplete = existingWorkspaceFileRefsComplete,
                    )
                )
            }
            return
        }

        database.withTransaction {
            if (writeIntent == PersistedChatWriteIntent.ReplaceFromImport) {
                check(sessions.all { !it.hasUnloadedHistory() && it.loadedFromPosition == 0 }) {
                    "App backups must contain the complete conversation."
                }
                // A reused session ID in a backup must not resume a pre-import Pi conversation.
                chatHistoryDao.deleteAllAgentMessageRefs()
                chatHistoryDao.deleteAllAgentSessions()
            }
            if (sessions.isEmpty()) {
                if (writeIntent == PersistedChatWriteIntent.SyncSnapshot && chatHistoryDao.getSessions().isNotEmpty()) {
                    return@withTransaction
                }
                chatHistoryDao.upsertMeta(
                    ChatStateMetaEntity(
                        currentSessionId = null,
                        roomMigrationComplete = migrationComplete,
                        workspaceFileRefsComplete = true,
                    )
                )
                chatHistoryDao.deleteAllWorkspaceFileRefs()
                chatHistoryDao.deleteAllMessages()
                chatHistoryDao.deleteAllSessions()
                return@withTransaction
            }

            val sessionEntities = sessions.mapIndexed { index, session -> session.toSessionEntity(index.toLong()) }
            val sessionIds = sessionEntities.map { it.id }
            chatHistoryDao.upsertSessions(sessionEntities)
            if (writeIntent == PersistedChatWriteIntent.DeleteSession ||
                writeIntent == PersistedChatWriteIntent.ReplaceFromImport
            ) {
                chatHistoryDao.deleteWorkspaceFileRefsExceptSessions(sessionIds)
                chatHistoryDao.deleteSessionsExcept(sessionIds)
                chatHistoryDao.deleteMessagesExceptSessions(sessionIds)
            }
            val existingWorkspaceFileRefsComplete = chatHistoryDao.getMeta()?.workspaceFileRefsComplete ?: true
            val existingMessageCounts = sessionIds.chunked(WorkspaceFileRefQueryChunkSize)
                .flatMap { chatHistoryDao.getMessageStatsForSessions(it) }
                .associate { stats -> stats.sessionId to stats.messageCount }
            chatHistoryDao.upsertMeta(
                ChatStateMetaEntity(
                    currentSessionId = safeCurrentSessionId.toStoredCurrentSessionId(),
                    roomMigrationComplete = migrationComplete,
                    workspaceFileRefsComplete = existingWorkspaceFileRefsComplete,
                )
            )

            sessions.forEach { session ->
                val existingMessageCount = existingMessageCounts[session.id] ?: 0
                if (!session.shouldSyncMessages(writeIntent, existingMessageCount, safeCurrentSessionId)) return@forEach
                val syncedMessages = syncActiveBranches(session.messages)
                val basePosition = if (writeIntent == PersistedChatWriteIntent.ReplaceFromImport) {
                    0
                } else {
                    session.loadedFromPosition.coerceAtLeast(0)
                }
                val messageEntities = syncedMessages.mapIndexed { index, message ->
                    ChatMessageEntityMapper.toEntity(
                        sessionId = session.id,
                        position = basePosition + index,
                        message = message,
                    )
                }
                val workspaceFileRefs = syncedMessages.toWorkspaceFileRefs(session.id)
                chatHistoryDao.syncMessagesForSession(
                    sessionId = session.id,
                    messages = messageEntities,
                    retainedAgentMessageIds = syncedMessages.allBranchMessageIds(),
                    workspaceFileRefs = workspaceFileRefs,
                    basePosition = basePosition,
                )
            }
        }
    }

    private suspend fun replaceWorkspaceFileRefsForMessagesInTransaction(
        sessionId: String,
        messages: List<ChatMessage>,
    ) {
        if (messages.isEmpty()) return
        messages.forEach { message ->
            chatHistoryDao.deleteWorkspaceFileRefsForMessage(sessionId, message.id)
        }
        val refs = messages.toWorkspaceFileRefs(sessionId)
        if (refs.isNotEmpty()) {
            chatHistoryDao.upsertWorkspaceFileRefs(refs)
        }
    }

    private suspend fun getWorkspaceFilePathsForMessagesChunked(
        sessionId: String,
        messageIds: List<String>,
    ): List<String> = messageIds.chunked(WorkspaceFileRefQueryChunkSize).flatMap { chunk ->
        chatHistoryDao.getWorkspaceFilePathsForMessages(sessionId = sessionId, messageIds = chunk)
    }

    private suspend fun getWorkspaceFileRefsForPathsChunked(paths: List<String>): List<ChatWorkspaceFileRefEntity> =
        paths.chunked(WorkspaceFileRefQueryChunkSize).flatMap { chunk ->
            chatHistoryDao.getWorkspaceFileRefsForPaths(chunk)
        }

    private fun Collection<String>.normalizedWorkspaceFilePaths(): List<String> =
        map(String::trim).filter(String::isNotEmpty).distinct().sorted()

    // TODO(Room v2): remove legacy DataStore chat import.
    private suspend fun migrateLegacyChatStateIfNeeded() {
        if (legacyMigrationVerified) return
        migrationMutex.withLock {
            if (legacyMigrationVerified) return@withLock
            val preferences = context.chatDataStore.data.first()
            val legacySessionsJson = preferences[SESSIONS_JSON].orEmpty()
            val legacyMigrationComplete = preferences[ROOM_MIGRATION_COMPLETE] == true
            val legacyCurrentSessionId = preferences[CURRENT_SESSION_ID]
            val roomMeta = chatHistoryDao.getMeta()

            if (roomMeta?.roomMigrationComplete == true) {
                if (!roomMeta.workspaceFileRefsComplete) {
                    rebuildWorkspaceFileRefsIfNeeded()
                }
                if (legacySessionsJson.isNotBlank() || preferences[CURRENT_SESSION_ID] != null) {
                    clearLegacyChatState()
                }
                legacyMigrationVerified = true
                return@withLock
            }

            if (legacyMigrationComplete && legacySessionsJson.isBlank()) {
                markRoomMigrationCompletePreservingExistingState()
                if (preferences[CURRENT_SESSION_ID] != null) {
                    clearLegacyChatState()
                }
                legacyMigrationVerified = true
                return@withLock
            }

            if (legacySessionsJson.isBlank()) {
                markRoomMigrationCompletePreservingExistingState()
                clearLegacyChatState()
                legacyMigrationVerified = true
                return@withLock
            }

            val existingSessions = chatHistoryDao.getSessions()
            if (existingSessions.isNotEmpty()) {
                markRoomMigrationCompletePreservingExistingState()
                clearLegacyChatState()
                legacyMigrationVerified = true
                return@withLock
            }

            val legacyParseResult = parseChatSessionsForMigration(legacySessionsJson)
            val legacySessions = legacyParseResult.sessions
            if (legacyParseResult.recoveredFromCorruption) {
                // TODO(Room v2): remove with legacy DataStore chat import.
                replaceChatStateBatched(
                    sessions = legacySessions,
                    currentSessionId = resolveLegacyCurrentSessionIdForMigration(
                        legacyCurrentSessionId = legacyCurrentSessionId,
                        legacySessions = legacySessions,
                    ),
                    migrationComplete = true,
                )
                clearLegacyChatState()
                legacyMigrationVerified = true
                return@withLock
            }
            if (legacySessions.isNotEmpty()) {
                replaceChatStateBatched(
                    sessions = legacySessions,
                    currentSessionId = resolveLegacyCurrentSessionIdForMigration(
                        legacyCurrentSessionId = legacyCurrentSessionId,
                        legacySessions = legacySessions,
                    ),
                    migrationComplete = true,
                )
                clearLegacyChatState()
                legacyMigrationVerified = true
                return@withLock
            }

            markRoomMigrationCompletePreservingExistingState()
            clearLegacyChatState()
            legacyMigrationVerified = true
        }
    }

    private suspend fun markRoomMigrationCompletePreservingExistingState() {
        val existingSessions = chatHistoryDao.getSessions()
        val existingMeta = chatHistoryDao.getMeta()
        val existingSessionIds = existingSessions.mapTo(mutableSetOf()) { it.id }
        val currentSessionId = existingMeta
            ?.currentSessionId
            ?.takeIf { id -> id in existingSessionIds }

        database.withTransaction {
            chatHistoryDao.upsertMeta(
                ChatStateMetaEntity(
                    currentSessionId = currentSessionId,
                    roomMigrationComplete = true,
                    workspaceFileRefsComplete = existingMeta?.workspaceFileRefsComplete ?: existingSessions.isEmpty(),
                )
            )
        }
        rebuildWorkspaceFileRefsIfNeeded()
    }

    private suspend fun rebuildWorkspaceFileRefsIfNeeded() {
        database.withTransaction {
            val existingMeta = chatHistoryDao.getMeta() ?: return@withTransaction
            if (existingMeta.workspaceFileRefsComplete) return@withTransaction
            val refs = chatHistoryDao.getSessions().flatMap { session ->
                chatHistoryDao.readMessageRange(session.id, 0, chatHistoryDao.getMessageCountForSession(session.id)) {
                    ChatMessageEntityMapper.decodeStoredMessage(it).toWorkspaceFileRefs(session.id)
                }.flatten()
            }
            chatHistoryDao.deleteAllWorkspaceFileRefs()
            if (refs.isNotEmpty()) {
                chatHistoryDao.upsertWorkspaceFileRefs(refs)
            }
            chatHistoryDao.upsertMeta(existingMeta.copy(workspaceFileRefsComplete = true))
        }
    }

    private suspend fun clearLegacyChatState() {
        context.chatDataStore.edit { data ->
            data.remove(SESSIONS_JSON)
            data.remove(CURRENT_SESSION_ID)
            data[ROOM_MIGRATION_COMPLETE] = true
        }
    }

    private companion object {
        val SESSIONS_JSON = stringPreferencesKey("sessions_json")
        val CURRENT_SESSION_ID = stringPreferencesKey("current_session_id")
        val ROOM_MIGRATION_COMPLETE = booleanPreferencesKey("room_migration_complete")
        val migrationMutex = Mutex()
    }
}

internal fun resolveLegacyCurrentSessionIdForMigration(
    legacyCurrentSessionId: String?,
    legacySessions: List<ChatSession>,
): String {
    if (legacySessions.isEmpty()) return legacyCurrentSessionId ?: DraftSessionId
    val firstSessionId = legacySessions.first().id
    return legacyCurrentSessionId
        ?.takeIf { id -> id == DraftSessionId || legacySessions.any { it.id == id } }
        ?: firstSessionId.takeIf { it.isNotBlank() }
        ?: DraftSessionId
}

private fun String?.toStoredCurrentSessionId(): String? = this
    ?.takeUnless { it.isBlank() || it == DraftSessionId }

private suspend fun ChatHistoryDao.readAllMessages(sessionId: String): List<ChatMessage> =
    readMessageRange(sessionId, 0, getMessageCountForSession(sessionId), ChatMessageEntityMapper::decodeStoredMessage)

internal fun ChatSession.shouldSyncMessages(
    intent: PersistedChatWriteIntent,
    existingCount: Int,
    currentSessionId: String,
): Boolean {
    if (intent == PersistedChatWriteIntent.SelectSession || hasUnloadedHistory()) return false
    if (intent == PersistedChatWriteIntent.ReplaceFromImport) return true
    return messages.isNotEmpty() || existingCount == 0 || id == currentSessionId || loadedFromPosition > 0
}

private fun ChatSession.toSessionEntity(sortOrder: Long): ChatSessionEntity = ChatSessionEntity(
    id = id,
    title = title,
    preview = preview,
    hasCustomTitle = hasCustomTitle,
    agentModeEnabled = agentModeEnabled,
    chromeEnabled = chromeEnabled,
    selectedModelKey = selectedModelKey,
    sortOrder = sortOrder,
)

private fun List<ChatMessage>.allBranchMessageIds(): Set<String> = buildSet {
    fun collect(message: ChatMessage) {
        add(message.id)
        message.branchGroup?.branches.orEmpty().forEach { branch -> branch.forEach(::collect) }
    }
    forEach(::collect)
}

private fun List<ChatMessage>.toWorkspaceFileRefs(sessionId: String): List<ChatWorkspaceFileRefEntity> =
    flatMap { message -> message.toWorkspaceFileRefs(sessionId) }
        .distinctBy { ref -> Triple(ref.sessionId, ref.messageId, ref.path) }

private fun ChatMessage.toWorkspaceFileRefs(sessionId: String): List<ChatWorkspaceFileRefEntity> =
    collectWorkspaceFilePathsForIndex().map { path ->
        ChatWorkspaceFileRefEntity(
            sessionId = sessionId,
            messageId = id,
            path = path,
        )
    }

private fun ChatMessage.collectWorkspaceFilePathsForIndex(): List<String> =
    (attachments
        .map { attachment -> attachment.workspacePath.trim() }
        .filter(String::isNotEmpty) +
        branchGroup
            ?.branches
            .orEmpty()
            .flatMap { branch -> branch.flatMap { it.collectWorkspaceFilePathsForIndex() } })
        .distinct()

private fun ChatSessionEntity.toChatSession(
    messages: List<ChatMessage>,
    stats: ChatSessionMessageStatsEntity? = null,
    loadedFromPosition: Int = 0,
    metadataOnly: Boolean = false,
): ChatSession {
    val normalizedLoadedFromPosition = loadedFromPosition.coerceAtLeast(0)
    return ChatSession(
        id = id,
        title = title,
        preview = preview,
        hasCustomTitle = hasCustomTitle,
        messages = messages,
        metadataOnly = metadataOnly,
        loadedFromPosition = normalizedLoadedFromPosition,
        messageCount = stats?.messageCount ?: (normalizedLoadedFromPosition + messages.size),
        lastMessageAtMillis = stats?.lastMessageAtMillis ?: messages.maxOfOrNull { it.createdAtMillis },
        selectedSkillIds = emptyList(),
        activeSkills = emptyList(),
        activeMcpServerIds = emptyList(),
        agentModeEnabled = agentModeEnabled,
        chromeEnabled = chromeEnabled,
        selectedModelKey = selectedModelKey,
    )
}

internal fun parseChatSessions(rawValue: String): List<ChatSession> =
    parseChatSessionsForMigration(rawValue).sessions

internal fun parseChatSessionsForRestore(archive: JSONObject): List<ChatSession> {
    val source = requireNotNull(archive.optJSONArray("sessions")) { "Missing chat history in app backup." }
    val sessions = List(source.length()) { index ->
        val session = source.getJSONObject(index)
        require((session.opt("id") as? String)?.isNotBlank() == true)
        val messages = session.getJSONArray("messages")
        for (i in 0 until messages.length()) ChatMessageEntityMapper.validateMessage(messages.getJSONObject(i))
        parseChatSession(session, index)
    }
    require(sessions.map { it.id }.toSet().size == sessions.size &&
        sessions.all { session -> session.messages.map { it.id }.toSet().size == session.messages.size }
    ) { "Duplicate chat identifiers in app backup." }
    return sessions
}

internal data class LegacyChatSessionsParseResult(
    val sessions: List<ChatSession>,
    val recoveredFromCorruption: Boolean,
)

internal fun parseChatSessionsForMigration(rawValue: String): LegacyChatSessionsParseResult {
    if (rawValue.isBlank()) {
        return LegacyChatSessionsParseResult(
            sessions = emptyList(),
            recoveredFromCorruption = false,
        )
    }

    return runCatching {
        val sessions = JSONArray(rawValue)
        LegacyChatSessionsParseResult(
            sessions = buildList {
                for (sessionIndex in 0 until sessions.length()) {
                    val session = checkNotNull(sessions.optJSONObject(sessionIndex)) {
                        "Invalid chat session at index $sessionIndex"
                    }
                    add(parseChatSession(session, sessionIndex))
                }
            },
            recoveredFromCorruption = false,
        )
    }.getOrElse { throwable ->
        if (throwable !is Exception) throw throwable
        LegacyChatSessionsParseResult(
            sessions = listOf(corruptedChatStateSession(rawValue, throwable)),
            recoveredFromCorruption = true,
        )
    }
}

private fun parseChatSession(session: JSONObject, sessionIndex: Int): ChatSession = ChatSession(
    id = session.optString("id").ifBlank { "session-$sessionIndex" },
    title = session.optString("title"),
    preview = session.optString("preview"),
    hasCustomTitle = session.optBoolean("hasCustomTitle", false),
    messages = parseMessages(session.optJSONArrayOrThrow("messages", sessionIndex)),
    selectedSkillIds = emptyList(),
    activeSkills = emptyList(),
    activeMcpServerIds = emptyList(),
    agentModeEnabled = session.optBoolean("agentModeEnabled", false),
    chromeEnabled = session.optBoolean("chromeEnabled", false),
    selectedModelKey = session.optString("selectedModelKey"),
)

private fun corruptedChatStateSession(
    rawValue: String,
    throwable: Throwable,
): ChatSession = ChatSession(
    id = "corrupt-chat-state-${rawValue.hashCode()}",
    title = "Chat storage needs recovery",
    preview = "Stored chat data could not be parsed.",
    hasCustomTitle = true,
    messages = listOf(
        ChatMessage(
            id = "agent-corrupt-chat-state-${rawValue.hashCode()}",
            author = MessageAuthor.Agent,
            text = "Aether could not read the stored chat history (${throwable.javaClass.simpleName}). " +
                "The app is showing this recovery placeholder instead of hiding the conversation list.",
            createdAtMillis = 0L,
            providerPayloadJson = rawValue,
        )
    ),
)

internal fun serializeChatSessions(sessions: List<ChatSession>): String = buildString {
    append('[')
    sessions.forEachIndexed { index, session ->
        if (index > 0) append(',')
        append(session.toJson().toString())
    }
    append(']')
}

internal fun ChatSession.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("preview", preview)
    put("hasCustomTitle", hasCustomTitle)
    put("agentModeEnabled", agentModeEnabled)
    put("chromeEnabled", chromeEnabled)
    put("selectedModelKey", selectedModelKey)
    put("messages", JSONArray().apply { syncActiveBranches(messages).forEach { put(it.toJson()) } })
}

private fun parseMessages(messages: JSONArray?): List<ChatMessage> {
    if (messages == null) return emptyList()

    return buildList {
        for (messageIndex in 0 until messages.length()) {
            val message = checkNotNull(messages.optJSONObject(messageIndex)) {
                "Invalid chat message at index $messageIndex"
            }
            add(parseMessage(message, messageIndex))
        }
    }
}

internal fun parseMessage(message: JSONObject, messageIndex: Int): ChatMessage = ChatMessage(
    id = message.optString("id").ifBlank { "message-$messageIndex" },
    author = if (message.optString("author") == MessageAuthor.User.name) {
        MessageAuthor.User
    } else {
        MessageAuthor.Agent
    },
    text = message.optString("text"),
    createdAtMillis = message.optLong("createdAtMillis").takeIf { it > 0L }
        ?: timestampFromMessageId(message.optString("id")),
    attachments = parseAttachments(message.optJSONArray("attachments")),
    toolInvocations = parseToolInvocations(message.optJSONArray("toolInvocations")),
    thoughtDurationMillis = if (message.has("thoughtDurationMillis")) {
        message.optLong("thoughtDurationMillis")
    } else {
        null
    },
    reasoningTrace = parseReasoningTrace(message.optJSONObject("reasoningTrace")),
    branchGroup = parseBranchGroup(message.optJSONObject("branchGroup")),
    responseGroupId = message.optString("responseGroupId").ifBlank { null },
    assistantActionsHidden = message.optBoolean("assistantActionsHidden"),
    isIncomplete = message.optBoolean("isIncomplete"),
    statusText = message.optString("statusText"),
    statusDetail = message.optString("statusDetail"),
    providerPayloadJson = message.optString("providerPayloadJson"),
    displayKind = parseMessageDisplayKind(message.optString("displayKind")),
    usageStatistics = parseUsageStatistics(message.optJSONObject("usageStatistics")),
)

private fun parseMessageDisplayKind(value: String): MessageDisplayKind =
    MessageDisplayKind.entries.firstOrNull { it.name == value } ?: MessageDisplayKind.Standard

internal fun ChatMessage.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("author", author.name)
    put("text", text)
    if (createdAtMillis > 0L) {
        put("createdAtMillis", createdAtMillis)
    }
    thoughtDurationMillis?.let { put("thoughtDurationMillis", it) }
    reasoningTrace?.let { put("reasoningTrace", it.toJson()) }
    branchGroup?.let { put("branchGroup", it.toJson()) }
    responseGroupId?.let { put("responseGroupId", it) }
    if (assistantActionsHidden) {
        put("assistantActionsHidden", true)
    }
    if (isIncomplete) {
        put("isIncomplete", true)
    }
    statusText.takeIf { it.isNotBlank() }?.let { put("statusText", it) }
    statusDetail.takeIf { it.isNotBlank() }?.let { put("statusDetail", it) }
    providerPayloadJson.takeIf { it.isNotBlank() }?.let {
        put("providerPayloadJson", it)
    }
    if (displayKind != MessageDisplayKind.Standard) {
        put("displayKind", displayKind.name)
    }
    usageStatistics?.let { put("usageStatistics", it.toJson()) }
    put("toolInvocations", JSONArray().apply { toolInvocations.forEach { put(it.toJson()) } })
    put("attachments", JSONArray().apply { attachments.forEach { put(it.toJson()) } })
}

private fun String.parseUsageStatisticsOrNull(): ChatUsageStatistics? =
    runCatching {
        parseUsageStatistics(JSONObject(this).optJSONObject("usageStatistics"))
    }.getOrNull()

private fun parseUsageStatistics(json: JSONObject?): ChatUsageStatistics? {
    if (json == null) return null
    return ChatUsageStatistics(
        inputTokens = json.optionalLong("inputTokens"),
        outputTokens = json.optionalLong("outputTokens"),
        totalTokens = json.optionalLong("totalTokens"),
        reasoningTokens = json.optionalLong("reasoningTokens"),
        cachedInputTokens = json.optionalLong("cachedInputTokens"),
        cacheWriteTokens = json.optionalLong("cacheWriteTokens"),
        outputDurationMillis = json.optionalLong("outputDurationMillis"),
        requestCount = json.optInt("requestCount", 1).coerceAtLeast(1),
        tokenUsageSource = json.optString("tokenUsageSource").ifBlank { "unavailable" },
        startedAtMillis = json.optLong("startedAtMillis"),
        firstTokenAtMillis = json.optionalLong("firstTokenAtMillis"),
        completedAtMillis = json.optLong("completedAtMillis"),
    )
}

private fun ChatUsageStatistics.toJson(): JSONObject = JSONObject().apply {
    inputTokens?.let { put("inputTokens", it) }
    outputTokens?.let { put("outputTokens", it) }
    totalTokens?.let { put("totalTokens", it) }
    reasoningTokens?.let { put("reasoningTokens", it) }
    cachedInputTokens?.let { put("cachedInputTokens", it) }
    cacheWriteTokens?.let { put("cacheWriteTokens", it) }
    outputDurationMillis?.let { put("outputDurationMillis", it) }
    put("requestCount", requestCount)
    put("tokenUsageSource", tokenUsageSource)
    if (startedAtMillis > 0L) put("startedAtMillis", startedAtMillis)
    firstTokenAtMillis?.let { put("firstTokenAtMillis", it) }
    if (completedAtMillis > 0L) put("completedAtMillis", completedAtMillis)
}

private fun JSONObject.optionalLong(key: String): Long? =
    if (has(key) && !isNull(key)) optLong(key) else null

private fun parseBranchGroup(json: JSONObject?): ChatBranchGroup? {
    if (json == null) return null
    val branchesJson = json.optJSONArray("branches") ?: return null
    val branches = buildList {
        for (index in 0 until branchesJson.length()) {
            add(parseMessages(branchesJson.optJSONArray(index)))
        }
    }.filter { it.isNotEmpty() }
    if (branches.size <= 1) return null
    return ChatBranchGroup(
        branches = branches,
        selectedIndex = json.optInt("selectedIndex", 0).coerceIn(0, branches.lastIndex),
    )
}

private fun ChatBranchGroup.toJson(): JSONObject = JSONObject().apply {
    val safeSelectedIndex = selectedIndex.coerceIn(0, branches.lastIndex.coerceAtLeast(0))
    put("selectedIndex", safeSelectedIndex)
    put(
        "branches",
        JSONArray().apply {
            branches.forEach { branch ->
                put(JSONArray().apply { branch.forEach { put(it.toJson()) } })
            }
        },
    )
}

private fun parseAttachments(attachments: JSONArray?): List<ChatAttachment> {
    if (attachments == null) return emptyList()

    return buildList {
        for (attachmentIndex in 0 until attachments.length()) {
            val attachment = attachments.optJSONObject(attachmentIndex) ?: continue
            val mimeType = attachment.optString("mimeType")
            val workspacePath = attachment.optString("workspacePath")
            val inlineBase64 = attachment.optString("inlineBase64")
            val kind = AttachmentKind.fromStored(
                value = attachment.optString("kind"),
                mimeType = mimeType,
            )
            val hasVisualFallback = kind == AttachmentKind.Image && inlineBase64.isNotBlank()
            add(
                ChatAttachment(
                    id = attachment.optString("id").ifBlank { "attachment-$attachmentIndex" },
                    uri = attachment.optString("uri"),
                    name = attachment.optString("name").ifBlank { "Attachment ${attachmentIndex + 1}" },
                    mimeType = mimeType,
                    sizeBytes = if (attachment.has("sizeBytes")) attachment.optLong("sizeBytes") else null,
                    kind = kind,
                    workspacePath = workspacePath,
                    workspaceState = if (workspacePath.isBlank() && !hasVisualFallback) {
                        AttachmentWorkspaceState.Failed
                    } else {
                        AttachmentWorkspaceState.Ready
                    },
                    workspaceError = if (workspacePath.isBlank() && !hasVisualFallback) {
                        "This attachment is missing its workspace copy."
                    } else {
                        ""
                    },
                    inlineBase64 = inlineBase64,
                )
            )
        }
    }
}

private fun ChatAttachment.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("uri", uri)
    put("name", name)
    put("mimeType", mimeType)
    put("kind", kind.name)
    put("workspacePath", workspacePath)
    sizeBytes?.let { put("sizeBytes", it) }
    inlineBase64.takeIf { it.isNotBlank() }?.let {
        put("inlineBase64", it)
    }
}

private fun parseReasoningTrace(json: JSONObject?): ReasoningTrace? {
    if (json == null) return null
    val id = json.optString("id").ifBlank { "reasoning-${json.optString("startedAtMillis")}" }
    return ReasoningTrace(
        id = id,
        rawText = json.optString("rawText"),
        chunks = parseReasoningSummaryChunks(json.optJSONArray("chunks")),
        toolInvocations = parseToolInvocations(json.optJSONArray("toolInvocations")),
        latestStatusText = json.optString("latestStatusText"),
        startedAtMillis = json.optLong("startedAtMillis"),
        completedAtMillis = if (json.has("completedAtMillis")) {
            json.optLong("completedAtMillis")
        } else {
            null
        },
    )
}

private fun ReasoningTrace.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("rawText", rawText)
    put("latestStatusText", latestStatusText)
    put("startedAtMillis", startedAtMillis)
    completedAtMillis?.let { put("completedAtMillis", it) }
    put("chunks", JSONArray().apply { chunks.forEach { put(it.toJson()) } })
    put("toolInvocations", JSONArray().apply { toolInvocations.forEach { put(it.toJson()) } })
}

private fun parseReasoningSummaryChunks(chunks: JSONArray?): List<ReasoningSummaryChunk> {
    if (chunks == null) return emptyList()
    return buildList {
        for (index in 0 until chunks.length()) {
            val chunk = chunks.optJSONObject(index) ?: continue
            add(
                ReasoningSummaryChunk(
                    id = chunk.optString("id").ifBlank { "reasoning-summary-$index" },
                    title = chunk.optString("title"),
                    detail = chunk.optString("detail"),
                    rawText = chunk.optString("rawText"),
                    isPending = chunk.optBoolean("isPending"),
                    createdAtMillis = chunk.optLong("createdAtMillis"),
                    timelineOrder = chunk.optLong("timelineOrder"),
                )
            )
        }
    }
}

private fun ReasoningSummaryChunk.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("detail", detail)
    put("rawText", rawText)
    put("isPending", isPending)
    put("createdAtMillis", createdAtMillis)
    put("timelineOrder", timelineOrder)
}

private fun parseToolInvocations(toolInvocations: JSONArray?): List<ChatToolInvocation> {
    if (toolInvocations == null) return emptyList()

    return buildList {
        for (toolIndex in 0 until toolInvocations.length()) {
            val toolInvocation = toolInvocations.optJSONObject(toolIndex) ?: continue
            add(
                ChatToolInvocation(
                    id = toolInvocation.optString("id").ifBlank { "tool-$toolIndex" },
                    toolName = toolInvocation.optString("toolName"),
                    argumentsJson = toolInvocation.optString("argumentsJson"),
                    outputJson = toolInvocation.optString("outputJson"),
                    isRunning = toolInvocation.optBoolean("isRunning"),
                    startedAtUptimeMillis = toolInvocation.optLong("startedAtUptimeMillis"),
                    completedAtUptimeMillis = if (toolInvocation.has("completedAtUptimeMillis")) {
                        toolInvocation.optLong("completedAtUptimeMillis")
                    } else {
                        null
                    },
                    startedAtMillis = toolInvocation.optLong("startedAtMillis"),
                    completedAtMillis = if (toolInvocation.has("completedAtMillis")) {
                        toolInvocation.optLong("completedAtMillis")
                    } else {
                        null
                    },
                    timelineOrder = toolInvocation.optLong("timelineOrder"),
                )
            )
        }
    }
}

private fun ChatToolInvocation.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("toolName", toolName)
    put("argumentsJson", argumentsJson)
    put("outputJson", outputJson)
    put("isRunning", isRunning)
    put("startedAtUptimeMillis", startedAtUptimeMillis)
    completedAtUptimeMillis?.let { put("completedAtUptimeMillis", it) }
    put("startedAtMillis", startedAtMillis)
    completedAtMillis?.let { put("completedAtMillis", it) }
    put("timelineOrder", timelineOrder)
}

private fun parseStringList(rawValue: String): List<String> = runCatching {
    parseStringList(JSONArray(rawValue))
}.getOrDefault(emptyList())


private fun JSONObject.optJSONArrayOrThrow(
    key: String,
    sessionIndex: Int,
): JSONArray? {
    if (!has(key) || isNull(key)) {
        return null
    }
    return checkNotNull(optJSONArray(key)) {
        "Invalid $key array for chat session at index $sessionIndex"
    }
}

private fun parseStringList(array: JSONArray?): List<String> {
    if (array == null) return emptyList()
    return buildList {
        for (index in 0 until array.length()) {
            val value = array.optString(index).trim()
            if (value.isNotEmpty()) {
                add(value)
            }
        }
    }
}

internal fun timestampFromMessageId(messageId: String): Long {
    val timestamp = messageId.substringAfterLast('-', missingDelimiterValue = "")
    return timestamp.toLongOrNull()?.takeIf { it > 0L } ?: 0L
}
