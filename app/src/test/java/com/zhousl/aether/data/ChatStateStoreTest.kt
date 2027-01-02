package com.zhousl.aether.data

import com.zhousl.aether.data.chatdb.ChatAgentSessionEntity
import com.zhousl.aether.data.chatdb.ChatTurnReferences
import com.zhousl.aether.ui.ChatLoadFailure
import com.zhousl.aether.ui.afterHistoryDeletion
import com.zhousl.aether.ui.withMessagesOnlyForSession
import com.zhousl.aether.ui.ChatMessage
import com.zhousl.aether.ui.ChatSession
import com.zhousl.aether.ui.MessageAuthor
import java.util.ArrayDeque
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatStateStoreTest {
    @Test
    fun checkpointQueuedWithDeletionPersistsWithoutPublishingCheckpointToUi() = runBlocking {
        val deletedSession = ChatSession(
            id = "deleted-session",
            title = "Deleted",
            preview = "before",
            messages = emptyList(),
        )
        val checkpointSessionId = "checkpoint-session"
        val responseGroupId = "response-group"
        val checkpointMessage = ChatMessage(
            id = "agent-checkpoint",
            author = MessageAuthor.Agent,
            text = "partial",
            isIncomplete = true,
            responseGroupId = responseGroupId,
        )
        val checkpointSession = ChatSession(
            id = checkpointSessionId,
            title = "Checkpoint",
            preview = "before",
            messages = emptyList(),
        )
        val initialState = PersistedChatState(
            sessions = listOf(deletedSession, checkpointSession),
            currentSessionId = checkpointSessionId,
        )
        val repository = RecordingChatStatePersistence(initialState)
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(
                scope = scope,
                chatRepository = repository,
            )
            dispatcher.runUntilIdle()

            store.update(writeIntent = PersistedChatWriteIntent.DeleteSession) { state ->
                state.copy(sessions = state.sessions.filterNot { it.id == deletedSession.id })
            }
            val checkpoint = AssistantResponseCheckpoint(
                target = AssistantResponseCheckpointTarget(
                    sessionId = checkpointSessionId,
                    responseGroupId = responseGroupId,
                ),
                fromPosition = 0,
                messages = listOf(checkpointMessage),
            )
            assertTrue(store.updateAssistantCheckpoint(checkpoint))

            assertEquals(emptyList<ChatMessage>(), store.state.value.sessions.single().messages)
            assertTrue(repository.operations.isEmpty())
            dispatcher.runUntilIdle()

            assertEquals(emptyList<ChatMessage>(), store.state.value.sessions.single().messages)
            val snapshotWrite = repository.operations.filterIsInstance<PersistedOperation.Snapshot>().single()
            val checkpointWrite = repository.operations.filterIsInstance<PersistedOperation.Checkpoint>().single()
            assertEquals(listOf(checkpointSessionId), snapshotWrite.sessions.map { it.id })
            assertEquals(emptyList<ChatMessage>(), snapshotWrite.sessions.single().messages)
            assertEquals(listOf(checkpoint), checkpointWrite.checkpoints)
            assertEquals(
                listOf(PersistedOperation.Snapshot::class, PersistedOperation.Checkpoint::class),
                repository.operations.map { it::class },
            )
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    @Test
    fun checkpointQueuePersistsOnlyDirtyResponseAndReplaysActiveResponsesAfterSnapshot() = runBlocking {
        val firstSession = ChatSession(
            id = "first",
            title = "First",
            preview = "",
            messages = emptyList(),
        )
        val secondSession = ChatSession(
            id = "second",
            title = "Second",
            preview = "",
            messages = emptyList(),
        )
        val repository = RecordingChatStatePersistence(
            PersistedChatState(
                sessions = listOf(firstSession, secondSession),
                currentSessionId = firstSession.id,
            )
        )
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(scope = scope, chatRepository = repository)
            dispatcher.runUntilIdle()

            val firstCheckpoint = checkpointFor(sessionId = firstSession.id, responseGroupId = "first-response")
            val secondCheckpoint = checkpointFor(sessionId = secondSession.id, responseGroupId = "second-response")

            store.updateAssistantCheckpoint(firstCheckpoint)
            dispatcher.runUntilIdle()
            store.updateAssistantCheckpoint(secondCheckpoint)
            dispatcher.runUntilIdle()

            assertEquals(
                listOf(listOf(firstCheckpoint), listOf(secondCheckpoint)),
                repository.operations
                    .filterIsInstance<PersistedOperation.Checkpoint>()
                    .map { it.checkpoints },
            )

            store.update { state ->
                state.copy(
                    sessions = state.sessions.map { session ->
                        if (session.id == firstSession.id) session.copy(title = "Renamed") else session
                    },
                )
            }
            dispatcher.runUntilIdle()

            val lastOperations = repository.operations.takeLast(2)
            assertTrue(lastOperations[0] is PersistedOperation.Snapshot)
            assertEquals(
                setOf(firstCheckpoint, secondCheckpoint),
                (lastOperations[1] as PersistedOperation.Checkpoint).checkpoints.toSet(),
            )

            val completed = firstCheckpoint.messages.single().copy(isIncomplete = false)
            store.update { state ->
                state.copy(
                    sessions = state.sessions.map { session ->
                        if (session.id == firstSession.id) {
                            session.copy(messages = listOf(completed))
                        } else {
                            session
                        }
                    },
                )
            }
            dispatcher.runUntilIdle()

            assertEquals(
                listOf(secondCheckpoint),
                (repository.operations.last() as PersistedOperation.Checkpoint).checkpoints,
            )
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    @Test
    fun mergeLoadedOlderMessagesUpdatesMemoryWithoutSchedulingDatabaseWrite() = runBlocking {
        val tailSession = ChatSession(
            id = "long-session",
            title = "Original title",
            preview = "latest",
            messages = listOf(
                ChatMessage(id = "m-98", author = MessageAuthor.User, text = "msg 98"),
                ChatMessage(id = "m-99", author = MessageAuthor.Agent, text = "msg 99"),
            ),
            loadedFromPosition = 98,
            messageCount = 100,
        )
        val repository = RecordingChatStatePersistence(
            PersistedChatState(
                sessions = listOf(tailSession),
                currentSessionId = tailSession.id,
            )
        )
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(scope = scope, chatRepository = repository)
            dispatcher.runUntilIdle()

            val merged = store.mergeLoadedOlderMessages(
                sessionId = tailSession.id,
                olderMessages = listOf(
                    ChatMessage(id = "m-96", author = MessageAuthor.User, text = "msg 96"),
                    ChatMessage(id = "m-97", author = MessageAuthor.Agent, text = "msg 97"),
                ),
                newLoadedFromPosition = 96,
            )
            dispatcher.runUntilIdle()

            assertEquals(listOf("m-96", "m-97", "m-98", "m-99"), merged?.messages?.map { it.id })
            assertEquals(96, merged?.loadedFromPosition)
            assertEquals(100, merged?.messageCount)
            assertTrue(repository.operations.isEmpty())
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    @Test
    fun selectSessionIntentDoesNotDowngradePendingSnapshotWrite() = runBlocking {
        val firstSession = ChatSession(
            id = "first",
            title = "First",
            preview = "p1",
            messages = listOf(ChatMessage(id = "u-1", author = MessageAuthor.User, text = "hi")),
        )
        val secondSession = ChatSession(
            id = "second",
            title = "Second",
            preview = "p2",
            messages = emptyList(),
        )
        val repository = RecordingChatStatePersistence(
            PersistedChatState(
                sessions = listOf(firstSession, secondSession),
                currentSessionId = firstSession.id,
            )
        )
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(scope = scope, chatRepository = repository)
            dispatcher.runUntilIdle()

            store.update(writeIntent = PersistedChatWriteIntent.SelectSession) { state ->
                state.copy(currentSessionId = secondSession.id)
            }
            dispatcher.runUntilIdle()
            val selectOp = repository.operations.single() as PersistedOperation.Snapshot
            assertEquals(PersistedChatWriteIntent.SelectSession, selectOp.writeIntent)

            store.update(writeIntent = PersistedChatWriteIntent.SyncSnapshot) { state ->
                state.copy(
                    sessions = state.sessions.map {
                        if (it.id == firstSession.id) it.copy(title = "Updated") else it
                    },
                )
            }
            store.update(writeIntent = PersistedChatWriteIntent.SelectSession) { state ->
                state.copy(currentSessionId = firstSession.id)
            }
            dispatcher.runUntilIdle()

            val mergedOp = repository.operations.last() as PersistedOperation.Snapshot
            assertEquals(PersistedChatWriteIntent.SyncSnapshot, mergedOp.writeIntent)
            assertEquals(firstSession.id, mergedOp.currentSessionId)
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    @Test
    fun withDerivedMessagesPreservesTitleAndMessageCountForTailLoadedSession() {
        val tailSession = ChatSession(
            id = "long-session",
            title = "Original First Prompt",
            preview = "old preview",
            hasCustomTitle = false,
            messages = listOf(
                ChatMessage(id = "m-98", author = MessageAuthor.User, text = "tail question"),
            ),
            loadedFromPosition = 98,
            messageCount = 99,
        )

        val updated = tailSession.withDerivedMessages(
            tailSession.messages + ChatMessage(id = "m-99", author = MessageAuthor.Agent, text = "latest reply"),
        )

        assertEquals("Original First Prompt", updated.title)
        assertEquals("latest reply", updated.preview)
        assertEquals(98, updated.loadedFromPosition)
        assertEquals(100, updated.messageCount)
    }

    @Test
    fun coldStartRetryMergesPendingMessagesAndKeepsExistingHistory() = runBlocking {
        val old = ChatSession("stored", "old", "", messages = listOf(ChatMessage("u", MessageAuthor.User, "old")))
        val fresh = ChatSession("fresh", "fresh", "", messages = listOf(ChatMessage("u2", MessageAuthor.User, "new")))
        val persisted = PersistedChatState(listOf(old), old.id)
        val disk = RecordingChatStatePersistence(persisted)
        var reads = 0
        val repository = object : ChatStatePersistence by disk {
            override val chatState = flow {
                if (reads++ == 0) error("temporary read failure")
                emit(persisted)
            }
        }
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(scope, repository)
            dispatcher.runUntilIdle()
            assertEquals(ChatLoadFailure.History, store.failure.value)
            store.update { PersistedChatState(listOf(fresh), fresh.id) }
            dispatcher.runUntilIdle()
            assertTrue(disk.operations.isEmpty())
            store.flush()
            dispatcher.runUntilIdle()
            assertEquals(true, store.ready.value)
            assertEquals(2, reads)
            val write = disk.operations.single() as PersistedOperation.Snapshot
            assertEquals(listOf(old, fresh), write.sessions)
            assertEquals(fresh.id, write.currentSessionId)
            assertEquals(null, store.failure.value)
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    @Test
    fun unreadableCurrentSessionStillPublishesOtherTitlesWithoutPersistingADraft() = runBlocking {
        val broken = ChatSession("broken", "broken", "", messages = emptyList(), metadataOnly = true, messageCount = 42)
        val other = broken.copy(id = "other")
        val disk = RecordingChatStatePersistence(PersistedChatState(listOf(broken, other), broken.id))
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(scope, disk)
            dispatcher.runUntilIdle()
            assertTrue(store.ready.value)
            assertEquals("draft", store.state.value.currentSessionId)
            assertEquals(listOf(broken, other), store.state.value.sessions)
            assertEquals(ChatLoadFailure.Session, store.failure.value)
            assertTrue(disk.operations.isEmpty())
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    @Test
    fun switchingAwayBeforeQueueDrainsKeepsTheEditedSuffixAndDoesNotPersistReadPages() = runBlocking {
        val tail = ChatSession("s", "stored", "", messages = listOf(ChatMessage("u", MessageAuthor.User, "old")),
            loadedFromPosition = 10)
        val disk = RecordingChatStatePersistence(PersistedChatState(listOf(tail), tail.id))
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(scope, disk)
            dispatcher.runUntilIdle()
            val edited = tail.withDerivedMessages(listOf(ChatMessage("new", MessageAuthor.User, "new")))
            store.update { it.copy(sessions = listOf(edited)) }
            val previous = ChatMessage("older", MessageAuthor.User, "older")
            assertEquals(null, store.mergeLoadedOlderMessages("s", listOf(previous), 7))
            assertEquals(9, store.mergeLoadedOlderMessages("s", listOf(previous), 9)?.loadedFromPosition)
            store.update(PersistedChatWriteIntent.SelectSession) {
                it.copy(sessions = it.sessions.withMessagesOnlyForSession("draft"), currentSessionId = "draft")
            }
            store.update { state -> state.copy(sessions = state.sessions.map { it.copy(title = "renamed") }) }
            dispatcher.runUntilIdle()
            val write = disk.operations.single() as PersistedOperation.Snapshot
            assertEquals(edited.copy(title = "renamed"), write.sessions.single())
            assertEquals("draft", write.currentSessionId)
            assertTrue(store.state.value.sessions.single().metadataOnly)
            assertEquals(null, store.mergeLoadedOlderMessages("s", listOf(previous), 8))
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    @Test
    fun placeholderCannotEraseHistoryButExplicitClearAndImportStillWork() {
        val empty = ChatSession("s", "title", "", messages = emptyList())
        val placeholder = empty.copy(messageCount = 45, loadedFromPosition = 5)
        val sync = PersistedChatWriteIntent.SyncSnapshot
        assertEquals(false, placeholder.shouldSyncMessages(sync, 45, "s"))
        assertEquals(false, empty.copy(metadataOnly = true).shouldSyncMessages(sync, 45, "s"))
        assertEquals(true, empty.shouldSyncMessages(sync, 45, "s"))
        assertEquals(true, placeholder.copy(messageCount = 5).shouldSyncMessages(sync, 45, "s"))
        assertEquals(true, empty.shouldSyncMessages(PersistedChatWriteIntent.ReplaceFromImport, 45, "other"))
        assertEquals(false, empty.shouldSyncMessages(PersistedChatWriteIntent.SelectSession, 45, "s"))
    }

    @Test
    fun deletionRetainsPrependedRowsAndRejectsNewMessagesOrBranchChanges() {
        val messages = List(4) { ChatMessage("m$it", MessageAuthor.User, "message $it") }
        val page = ChatSession("chat", "title", "", messages = messages.drop(2), loadedFromPosition = 2)
        val stored = PersistedChatState(listOf(page), page.id)
        val emptyTail = requireNotNull(stored.afterHistoryDeletion(page, 0)).sessions.single()
        assertEquals(2, emptyTail.messageCount)
        assertTrue(emptyTail.messages.isEmpty())
        val loaded = page.copy(loadedFromPosition = 0, messages = messages)
        val prepended = stored.copy(sessions = listOf(loaded))
        val result = requireNotNull(prepended.afterHistoryDeletion(page, 0))
        assertEquals(messages.take(2), result.sessions.single().messages)
        val changed = loaded.copy(messages = messages.dropLast(1) + messages.last().copy(text = "edited"))
        assertEquals(null, stored.copy(sessions = listOf(changed)).afterHistoryDeletion(page, 1))
        val newer = loaded.withDerivedMessages(messages + ChatMessage("new", MessageAuthor.User, "reply"))
        assertEquals(null, stored.copy(sessions = listOf(newer)).afterHistoryDeletion(page, null))
        assertEquals("draft", prepended.afterHistoryDeletion(loaded, 0)?.currentSessionId)
        assertTrue(requireNotNull(prepended.afterHistoryDeletion(loaded, 0)).sessions.isEmpty())
    }

    @Test
    fun failedDeletionCanBeRetriedWithNewerEditsAndNoStaleWrite() = runBlocking {
        val keep = ChatSession("keep", "keep", "", messages = emptyList())
        val remove = ChatSession("remove", "remove", "", messages = emptyList())
        val disk = RecordingChatStatePersistence(PersistedChatState(listOf(keep, remove), keep.id))
        var attempts = 0
        val repository = object : ChatStatePersistence by disk {
            override suspend fun updateChatState(
                sessions: List<ChatSession>,
                currentSessionId: String,
                writeIntent: PersistedChatWriteIntent,
            ) {
                if (attempts++ == 0) error("temporary write failure")
                disk.updateChatState(sessions, currentSessionId, writeIntent)
            }
        }
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(scope, repository)
            dispatcher.runUntilIdle()
            val delete = PersistedChatWriteIntent.DeleteSession
            assertEquals(null, store.updateIf(delete) { null })
            dispatcher.runUntilIdle()
            assertEquals(0, attempts)
            store.updateIf(delete) { it.afterHistoryDeletion(remove, null) }
            dispatcher.runUntilIdle()
            assertEquals(ChatLoadFailure.Save, store.failure.value)
            assertTrue(disk.operations.isEmpty())
            val edited = keep.copy(title = "edited")
            store.update { it.copy(sessions = listOf(edited)) }
            store.flush()
            dispatcher.runUntilIdle()
            val saved = disk.operations.single() as PersistedOperation.Snapshot
            assertEquals(listOf(edited), saved.sessions)
            assertEquals(delete, saved.writeIntent)
            assertEquals(null, store.failure.value)
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    @Test
    fun failedTurnReferencesSurviveQueueChangesButNeverReplayAfterDeletion() = runBlocking {
        val message = ChatMessage("agent", MessageAuthor.Agent, "answer")
        val chat = ChatSession("chat", "chat", "", messages = listOf(message))
        val turn = ChatTurnReferences(
            ChatAgentSessionEntity(chat.id, "pi", "/session", "runtime", updatedAtMillis = 1),
            messageIds = listOf(message.id),
            entryIds = listOf("pi-entry"),
        )
        val disk = RecordingChatStatePersistence(PersistedChatState(listOf(chat), chat.id))
        var fail = true
        val repository = object : ChatStatePersistence by disk {
            override suspend fun saveTurnReferences(turn: ChatTurnReferences) {
                if (fail) error("write unavailable")
                disk.saveTurnReferences(turn)
            }
        }
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(scope, repository)
            dispatcher.runUntilIdle()
            store.recordTurnReferences(turn)
            dispatcher.runUntilIdle()
            assertEquals(ChatLoadFailure.Save, store.failure.value)
            fail = false
            store.update(PersistedChatWriteIntent.SelectSession) { it.copy(currentSessionId = "draft") }
            store.flush()
            assertEquals(listOf(turn), disk.turns)
            fail = true
            store.recordTurnReferences(turn)
            dispatcher.runUntilIdle()
            assertEquals(ChatLoadFailure.Save, store.failure.value)
            store.update(PersistedChatWriteIntent.DeleteSession) { PersistedChatState() }
            fail = false
            store.flush()
            assertEquals(listOf(turn), disk.turns)
            assertTrue(store.readForTurn { error("failed prefix read") }.isFailure)
            assertEquals(ChatLoadFailure.Session, store.failure.value)
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    @Test
    fun importWithReusedIdsDropsPendingCheckpointsAndOldPiReferences() = runBlocking {
        val old = ChatSession("s", "old", "", messages = listOf(ChatMessage("m", MessageAuthor.User, "old")))
        val disk = RecordingChatStatePersistence(PersistedChatState(listOf(old), old.id))
        val dispatcher = QueuedCoroutineDispatcher()
        val scope = CoroutineScope(SupervisorJob() + dispatcher)
        try {
            val store = ChatStateStore(scope, disk)
            dispatcher.runUntilIdle()
            store.updateAssistantCheckpoint(checkpointFor(old.id, "group"))
            store.recordTurnReferences(
                ChatTurnReferences(
                    ChatAgentSessionEntity(old.id, "pi", "/old", "runtime", updatedAtMillis = 1),
                    listOf("m"), listOf("entry"),
                )
            )
            val imported = ChatSession(old.id, "backup", "", messages = emptyList())
            store.update(PersistedChatWriteIntent.ReplaceFromImport) {
                PersistedChatState(listOf(imported), imported.id)
            }
            store.update(PersistedChatWriteIntent.SelectSession) { it.copy(currentSessionId = "draft") }
            dispatcher.runUntilIdle()
            val saved = disk.operations.single() as PersistedOperation.Snapshot
            assertEquals(PersistedChatWriteIntent.ReplaceFromImport, saved.writeIntent)
            assertEquals(listOf(imported), saved.sessions)
            assertTrue(disk.turns.isEmpty())
        } finally {
            scope.cancel()
            dispatcher.runUntilIdle()
        }
    }

    private fun checkpointFor(
        sessionId: String,
        responseGroupId: String,
    ): AssistantResponseCheckpoint = AssistantResponseCheckpoint(
        target = AssistantResponseCheckpointTarget(
            sessionId = sessionId,
            responseGroupId = responseGroupId,
        ),
        fromPosition = 0,
        messages = listOf(
            ChatMessage(
                id = "$sessionId-agent",
                author = MessageAuthor.Agent,
                text = "partial",
                isIncomplete = true,
                responseGroupId = responseGroupId,
            ),
        ),
    )
}

private class RecordingChatStatePersistence(
    initialState: PersistedChatState,
) : ChatStatePersistence {
    override val chatState: Flow<PersistedChatState> = MutableStateFlow(initialState)
    override suspend fun getSessionTail(sessionId: String, limit: Int): ChatSession? = null
    val operations = mutableListOf<PersistedOperation>()

    override suspend fun updateChatState(
        sessions: List<ChatSession>,
        currentSessionId: String,
        writeIntent: PersistedChatWriteIntent,
    ) {
        operations += PersistedOperation.Snapshot(
            sessions = sessions,
            currentSessionId = currentSessionId,
            writeIntent = writeIntent,
        )
    }

    val turns = mutableListOf<ChatTurnReferences>()

    override suspend fun saveTurnReferences(turn: ChatTurnReferences) {
        turns.add(turn)
    }

    override suspend fun upsertAssistantResponseCheckpoints(
        checkpoints: List<AssistantResponseCheckpoint>,
    ) {
        operations += PersistedOperation.Checkpoint(checkpoints)
    }
}

private sealed interface PersistedOperation {
    data class Snapshot(
        val sessions: List<ChatSession>,
        val currentSessionId: String,
        val writeIntent: PersistedChatWriteIntent,
    ) : PersistedOperation

    data class Checkpoint(
        val checkpoints: List<AssistantResponseCheckpoint>,
    ) : PersistedOperation
}

private class QueuedCoroutineDispatcher : CoroutineDispatcher() {
    private val tasks = ArrayDeque<Runnable>()

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        synchronized(tasks) {
            tasks.addLast(block)
        }
    }

    fun runUntilIdle() {
        while (true) {
            val task = synchronized(tasks) {
                if (tasks.isEmpty()) null else tasks.removeFirst()
            } ?: return
            task.run()
        }
    }
}