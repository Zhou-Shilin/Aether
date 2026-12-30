package com.zhousl.aether.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zhousl.aether.data.chatdb.ChatHistoryDatabase
import com.zhousl.aether.ui.ChatBranchGroup
import com.zhousl.aether.ui.ChatMessage
import com.zhousl.aether.ui.ChatSession
import com.zhousl.aether.ui.MessageAuthor
import com.zhousl.aether.ui.switchMessageBranch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private val TestSessionsJson = stringPreferencesKey("sessions_json")
private val TestCurrentSessionId = stringPreferencesKey("current_session_id")
private val TestRoomMigrationComplete = booleanPreferencesKey("room_migration_complete")

private suspend fun clearLegacyChatState(context: Context) {
    context.chatDataStore.edit { preferences ->
        preferences.remove(TestSessionsJson)
        preferences.remove(TestCurrentSessionId)
        preferences.remove(TestRoomMigrationComplete)
    }
}

@RunWith(AndroidJUnit4::class)
class ChatRepositoryCheckpointInstrumentedTest {
    private lateinit var database: ChatHistoryDatabase
    private lateinit var repository: ChatRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking { clearLegacyChatState(context) }
        database = Room.inMemoryDatabaseBuilder(context, ChatHistoryDatabase::class.java)
            .setDriver(BundledSQLiteDriver())
            .allowMainThreadQueries()
            .build()
        repository = ChatRepository(context, database)
    }

    @After
    fun tearDown() {
        database.close()
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking { clearLegacyChatState(context) }
    }

    @Test
    fun checkpointUpsertTouchesOnlyTargetResponseAndCompletionReplacesIt() = runBlocking {
        val sessionId = "session-checkpoint"
        val responseGroupId = "agent-group-turn-checkpoint"
        val before = ChatMessage(
            id = "user-before",
            author = MessageAuthor.User,
            text = "before",
        )
        val checkpointText = ChatMessage(
            id = "agent-checkpoint-text",
            author = MessageAuthor.Agent,
            text = "partial",
            isIncomplete = true,
            responseGroupId = responseGroupId,
        )
        val checkpointTool = ChatMessage(
            id = "agent-checkpoint-tool",
            author = MessageAuthor.Agent,
            text = "tool output",
            isIncomplete = true,
            responseGroupId = responseGroupId,
        )
        val session = ChatSession(
            id = sessionId,
            title = "Checkpoint",
            preview = "before",
            messages = listOf(before),
        )
        val unrelated = ChatSession(
            id = "unrelated-session",
            title = "Unrelated",
            preview = "untouched",
            messages = listOf(
                ChatMessage(
                    id = "unrelated-message",
                    author = MessageAuthor.User,
                    text = "untouched",
                ),
            ),
        )

        repository.updateChatState(
            sessions = listOf(session, unrelated),
            currentSessionId = sessionId,
        )
        repository.upsertAssistantResponseCheckpoints(
            checkpoints = listOf(
                AssistantResponseCheckpoint(
                    target = AssistantResponseCheckpointTarget(
                        sessionId = sessionId,
                        responseGroupId = responseGroupId,
                    ),
                    fromPosition = 1,
                    messages = listOf(checkpointText),
                ),
            ),
        )
        repository.upsertAssistantResponseCheckpoints(
            checkpoints = listOf(
                AssistantResponseCheckpoint(
                    target = AssistantResponseCheckpointTarget(
                        sessionId = sessionId,
                        responseGroupId = responseGroupId,
                    ),
                    fromPosition = 1,
                    messages = listOf(
                        checkpointText.copy(text = "more partial"),
                        checkpointTool,
                    ),
                ),
            ),
        )

        val checkpointPositions = database.chatHistoryDao()
            .getMessageSummariesForSession(sessionId)
            .map { it.position }
        val checkpointSession = repository.getSessionWithMessages(sessionId)
        val checkpointMessages = checkpointSession?.messages.orEmpty()
        assertEquals(listOf(0, 1, 2), checkpointPositions)
        assertEquals(
            listOf("user-before", "agent-checkpoint-text", "agent-checkpoint-tool"),
            checkpointMessages.map { it.id },
        )
        assertEquals("more partial", checkpointMessages[1].text)
        assertTrue(checkpointMessages.drop(1).all { it.isIncomplete })
        assertEquals("before", checkpointSession?.preview)
        assertEquals(
            listOf("unrelated-message"),
            repository.getSessionWithMessages(unrelated.id)?.messages.orEmpty().map { it.id },
        )

        val reshapedCheckpoint = ChatMessage(
            id = "agent-checkpoint-reshaped",
            author = MessageAuthor.Agent,
            text = "reshaped partial",
            isIncomplete = true,
            responseGroupId = responseGroupId,
        )
        repository.upsertAssistantResponseCheckpoints(
            checkpoints = listOf(
                AssistantResponseCheckpoint(
                    target = AssistantResponseCheckpointTarget(
                        sessionId = sessionId,
                        responseGroupId = responseGroupId,
                    ),
                    fromPosition = 1,
                    messages = listOf(reshapedCheckpoint),
                ),
            ),
        )

        val reshapedPositions = database.chatHistoryDao()
            .getMessageSummariesForSession(sessionId)
            .map { it.position }
        val reshapedSession = repository.getSessionWithMessages(sessionId)
        assertEquals(listOf(0, 1), reshapedPositions)
        assertEquals(
            listOf("user-before", "agent-checkpoint-reshaped"),
            reshapedSession?.messages.orEmpty().map { it.id },
        )

        val completedMessages = listOf(
            reshapedCheckpoint.copy(text = "complete", isIncomplete = false),
        )
        repository.updateChatState(
            sessions = listOf(
                session.copy(
                    preview = "complete",
                    messages = listOf(before) + completedMessages,
                ),
                unrelated,
            ),
            currentSessionId = sessionId,
        )

        val completedPositions = database.chatHistoryDao()
            .getMessageSummariesForSession(sessionId)
            .map { it.position }
        val restoredCompletion = repository.getSessionWithMessages(sessionId)
        assertEquals(listOf(0, 1), completedPositions)
        assertEquals(
            listOf("user-before", "agent-checkpoint-reshaped"),
            restoredCompletion?.messages.orEmpty().map { it.id },
        )
        assertTrue(restoredCompletion?.messages.orEmpty().drop(1).all { !it.isIncomplete })
        assertFalse(restoredCompletion?.messages.orEmpty()[1].isIncomplete)
        assertEquals(responseGroupId, restoredCompletion?.messages.orEmpty()[1].responseGroupId)
        assertEquals("complete", restoredCompletion?.preview)
    }

    @Test
    fun checkpointUpsertPreservesUnrelatedMessagesAfterTarget() = runBlocking {
        val sessionId = "session-checkpoint-tail"
        val responseGroupId = "agent-group-target"
        val otherResponseGroupId = "agent-group-other"
        val before = ChatMessage(
            id = "user-before-tail",
            author = MessageAuthor.User,
            text = "before",
        )
        val oldCheckpointMessages = listOf(
            ChatMessage(
                id = "agent-target-text",
                author = MessageAuthor.Agent,
                text = "partial",
                isIncomplete = true,
                responseGroupId = responseGroupId,
            ),
            ChatMessage(
                id = "agent-target-tool",
                author = MessageAuthor.Agent,
                text = "tool output",
                isIncomplete = true,
                responseGroupId = responseGroupId,
            ),
        )
        val userAfter = ChatMessage(
            id = "user-after-target",
            author = MessageAuthor.User,
            text = "keep this user message",
        )
        val otherResponse = ChatMessage(
            id = "agent-other-response",
            author = MessageAuthor.Agent,
            text = "keep this response",
            responseGroupId = otherResponseGroupId,
        )
        val session = ChatSession(
            id = sessionId,
            title = "Checkpoint tail",
            preview = "keep this response",
            messages = listOf(before) + oldCheckpointMessages + userAfter + otherResponse,
        )
        repository.updateChatState(
            sessions = listOf(session),
            currentSessionId = sessionId,
        )

        repository.upsertAssistantResponseCheckpoints(
            checkpoints = listOf(
                AssistantResponseCheckpoint(
                    target = AssistantResponseCheckpointTarget(
                        sessionId = sessionId,
                        responseGroupId = responseGroupId,
                    ),
                    fromPosition = 1,
                    messages = listOf(
                        ChatMessage(
                            id = "agent-target-reshaped",
                            author = MessageAuthor.Agent,
                            text = "reshaped partial",
                            isIncomplete = true,
                            responseGroupId = responseGroupId,
                        ),
                    ),
                ),
            ),
        )

        val shrunkSummaries = database.chatHistoryDao().getMessageSummariesForSession(sessionId)
        val shrunkMessages = repository.getSessionWithMessages(sessionId)?.messages.orEmpty()
        assertEquals(listOf(0, 1, 2, 3), shrunkSummaries.map { it.position })
        assertEquals(
            listOf(
                "user-before-tail",
                "agent-target-reshaped",
                "user-after-target",
                "agent-other-response",
            ),
            shrunkMessages.map { it.id },
        )
        assertEquals(otherResponseGroupId, shrunkMessages.last().responseGroupId)

        val grownCheckpointMessages = listOf(
            ChatMessage(
                id = "agent-target-reshaped",
                author = MessageAuthor.Agent,
                text = "reshaped partial",
                isIncomplete = true,
                responseGroupId = responseGroupId,
            ),
            ChatMessage(
                id = "agent-target-reasoning",
                author = MessageAuthor.Agent,
                text = "reasoning",
                isIncomplete = true,
                responseGroupId = responseGroupId,
            ),
            ChatMessage(
                id = "agent-target-result",
                author = MessageAuthor.Agent,
                text = "result",
                isIncomplete = true,
                responseGroupId = responseGroupId,
            ),
        )
        repository.upsertAssistantResponseCheckpoints(
            checkpoints = listOf(
                AssistantResponseCheckpoint(
                    target = AssistantResponseCheckpointTarget(
                        sessionId = sessionId,
                        responseGroupId = responseGroupId,
                    ),
                    fromPosition = 1,
                    messages = grownCheckpointMessages,
                ),
            ),
        )

        val grownSummaries = database.chatHistoryDao().getMessageSummariesForSession(sessionId)
        val grownMessages = repository.getSessionWithMessages(sessionId)?.messages.orEmpty()
        assertEquals(listOf(0, 1, 2, 3, 4, 5), grownSummaries.map { it.position })
        assertEquals(
            listOf(
                "user-before-tail",
                "agent-target-reshaped",
                "agent-target-reasoning",
                "agent-target-result",
                "user-after-target",
                "agent-other-response",
            ),
            grownMessages.map { it.id },
        )
        assertEquals(otherResponseGroupId, grownMessages.last().responseGroupId)
    }

    @Test
    fun snapshotAfterCompletedCheckpointKeepsOverflowAndClearsParkedRows() = runBlocking {
        val sessionId = "session-checkpoint-snapshot"
        val responseGroupId = "agent-group-target"
        val before = ChatMessage(
            id = "user-before",
            author = MessageAuthor.User,
            text = "before",
        )
        val checkpoint = ChatMessage(
            id = "agent-target",
            author = MessageAuthor.Agent,
            text = "partial",
            isIncomplete = true,
            responseGroupId = responseGroupId,
        )
        val overflow = ChatMessage(
            id = "user-after",
            author = MessageAuthor.User,
            text = "keep overflow",
        )
        val session = ChatSession(
            id = sessionId,
            title = "Snapshot after checkpoint",
            preview = "keep overflow",
            messages = listOf(before, checkpoint, overflow),
        )
        repository.updateChatState(
            sessions = listOf(session),
            currentSessionId = sessionId,
        )
        repository.upsertAssistantResponseCheckpoints(
            checkpoints = listOf(
                AssistantResponseCheckpoint(
                    target = AssistantResponseCheckpointTarget(
                        sessionId = sessionId,
                        responseGroupId = responseGroupId,
                    ),
                    fromPosition = 1,
                    messages = listOf(
                        checkpoint.copy(id = "agent-target-complete", text = "complete", isIncomplete = false),
                    ),
                ),
            ),
        )
        assertEquals(0, database.chatHistoryDao().getStoredParkedMessageCount(sessionId))

        val restored = repository.getSessionWithMessages(sessionId)?.messages.orEmpty()
        repository.updateChatState(
            sessions = listOf(
                session.copy(
                    preview = "complete",
                    messages = restored,
                ),
            ),
            currentSessionId = sessionId,
        )

        assertEquals(0, database.chatHistoryDao().getStoredParkedMessageCount(sessionId))
        assertEquals(
            listOf("user-before", "agent-target-complete", "user-after"),
            repository.getSessionWithMessages(sessionId)?.messages.orEmpty().map { it.id },
        )
        assertEquals(
            listOf(0, 1, 2),
            database.chatHistoryDao().getMessageSummariesForSession(sessionId).map { it.position },
        )
    }

    @Test
    fun snapshotCleansLeftoverParkedWithoutRewritingUnchangedActiveMessages() = runBlocking {
        val sessionId = "session-parked-leftover"
        val before = ChatMessage(
            id = "user-before",
            author = MessageAuthor.User,
            text = "before",
        )
        val agent = ChatMessage(
            id = "agent-1",
            author = MessageAuthor.Agent,
            text = "answer",
        )
        val overflow = ChatMessage(
            id = "user-after",
            author = MessageAuthor.User,
            text = "overflow",
        )
        repository.updateChatState(
            sessions = listOf(
                ChatSession(
                    id = sessionId,
                    title = "Parked leftover",
                    preview = "overflow",
                    messages = listOf(before, agent, overflow),
                ),
            ),
            currentSessionId = sessionId,
        )
        database.chatHistoryDao().parkMessagesFromPositionOutsideResponseGroup(
            sessionId = sessionId,
            responseGroupId = "missing-group",
            fromPosition = 2,
            toPosition = 3,
        )
        assertTrue(database.chatHistoryDao().getStoredParkedMessageCount(sessionId) > 0)

        repository.updateChatState(
            sessions = listOf(
                ChatSession(
                    id = sessionId,
                    title = "Parked leftover",
                    preview = "answer",
                    messages = listOf(before, agent),
                ),
            ),
            currentSessionId = sessionId,
        )

        assertEquals(0, database.chatHistoryDao().getStoredParkedMessageCount(sessionId))
        assertEquals(
            listOf("user-before", "agent-1"),
            repository.getSessionWithMessages(sessionId)?.messages.orEmpty().map { it.id },
        )
    }

    @Test
    fun snapshotRemovesDeletedSuffixAgentRefsAndKeepsPrefixRefs() = runBlocking {
        val sessionId = "session-agent-refs"
        val user = ChatMessage(
            id = "user-1",
            author = MessageAuthor.User,
            text = "hello",
        )
        val agent = ChatMessage(
            id = "agent-1",
            author = MessageAuthor.Agent,
            text = "answer",
        )
        val followUp = ChatMessage(
            id = "user-2",
            author = MessageAuthor.User,
            text = "more",
        )
        repository.updateChatState(
            sessions = listOf(
                ChatSession(
                    id = sessionId,
                    title = "Refs",
                    preview = "more",
                    messages = listOf(user, agent, followUp),
                ),
            ),
            currentSessionId = sessionId,
        )
        repository.upsertAgentMessageRefs(sessionId, listOf("user-1"), listOf("entry-user"))
        repository.upsertAgentMessageRefs(sessionId, listOf("agent-1"), listOf("entry-agent"))
        repository.upsertAgentMessageRefs(sessionId, listOf("user-2"), listOf("entry-follow-up"))

        repository.updateChatState(
            sessions = listOf(
                ChatSession(
                    id = sessionId,
                    title = "Refs",
                    preview = "answer",
                    messages = listOf(user, agent),
                ),
            ),
            currentSessionId = sessionId,
        )

        val remaining = database.chatHistoryDao().getAgentMessageRefs(sessionId)
        assertEquals(setOf("user-1", "agent-1"), remaining.map { it.aetherMessageId }.toSet())
        assertEquals(
            listOf("entry-user"),
            remaining.filter { it.aetherMessageId == "user-1" }.map { it.piEntryId },
        )
        assertTrue(remaining.none { it.aetherMessageId == "user-2" })
    }

    @Test
    fun compactSelectedBranchCanSwitchAfterRoomRoundTrip() = runBlocking {
        val id = "session-branch-round-trip"
        val old = ChatMessage("old", MessageAuthor.User, "prompt")
        val active = ChatMessage("new", MessageAuthor.User, "prompt")
        val previous = ChatMessage("previous", MessageAuthor.Agent, "previous answer")
        val latest = ChatMessage("latest", MessageAuthor.Agent, "latest answer")
        val group = ChatBranchGroup(listOf(listOf(old, previous), listOf(active, latest)), 1)
        val messages = listOf(active.copy(branchGroup = group), latest)
        val session = ChatSession(id, "title", "preview", messages = messages)
        repository.updateChatState(listOf(session), id)

        val loaded = requireNotNull(repository.getSessionWithMessages(id)).messages
        val saved = requireNotNull(loaded.first().branchGroup)
        assertEquals(listOf(active.id), saved.branches[1].map { it.id })
        val first = requireNotNull(switchMessageBranch(loaded, active.id, -1))
        assertEquals(listOf(old.id, previous.id), first.map { it.id })
        repository.updateChatState(listOf(session.copy(messages = first)), id)
        val reloaded = requireNotNull(repository.getSessionWithMessages(id)).messages
        val second = requireNotNull(switchMessageBranch(reloaded, old.id, 1))
        assertEquals(listOf(active.id, latest.id), second.map { it.id })
    }

    @Test
    fun metadataOnlySelectionCannotClearExistingMessages() = runBlocking {
        val id = "session-metadata-only"
        val message = ChatMessage("user-1", MessageAuthor.User, "original")
        val session = ChatSession(id, "title", "preview", messages = listOf(message))
        repository.updateChatState(listOf(session), id)
        repository.upsertAgentMessageRefs(id, listOf(message.id), listOf("entry-1"))

        // Same shape as a session whose messages failed to hydrate.
        repository.updateChatState(listOf(session.copy(messages = emptyList())), id)
        assertEquals(
            listOf(message.id),
            database.chatHistoryDao().getMessageSummariesForSession(id).map { it.id },
        )
        assertEquals(
            listOf("entry-1"),
            database.chatHistoryDao().getAgentMessageRefs(id).map { it.piEntryId },
        )

        // An intentional edit derives a new zero count.
        repository.updateChatState(listOf(session.copy(messages = emptyList(), messageCount = 0)), id)
        assertTrue(database.chatHistoryDao().getMessageSummariesForSession(id).isEmpty())
    }

    @Test
    fun branchSnapshotKeepsAgentRefsForInactiveMessages() = runBlocking {
        val sessionId = "session-branch-agent-refs"
        val inactiveUser = ChatMessage("user-inactive", MessageAuthor.User, "old branch")
        val inactiveAgent = ChatMessage("agent-inactive", MessageAuthor.Agent, "old answer")
        val activeUser = ChatMessage("user-active", MessageAuthor.User, "new branch")
        val activeAgent = ChatMessage("agent-active", MessageAuthor.Agent, "new answer")
        val branches = ChatBranchGroup(
            branches = listOf(
                listOf(inactiveUser, inactiveAgent),
                listOf(activeUser, activeAgent),
            ),
            selectedIndex = 0,
        )

        repository.updateChatState(
            sessions = listOf(
                ChatSession(
                    id = sessionId,
                    title = "Branches",
                    preview = "old answer",
                    messages = listOf(inactiveUser.copy(branchGroup = branches), inactiveAgent),
                ),
            ),
            currentSessionId = sessionId,
        )
        listOf("user-inactive", "agent-inactive", "user-active", "agent-active").forEach { messageId ->
            repository.upsertAgentMessageRefs(sessionId, listOf(messageId), listOf("entry-$messageId"))
        }

        repository.updateChatState(
            sessions = listOf(
                ChatSession(
                    id = sessionId,
                    title = "Branches",
                    preview = "new answer",
                    messages = listOf(
                        activeUser.copy(branchGroup = branches.copy(selectedIndex = 1)),
                        activeAgent,
                    ),
                ),
            ),
            currentSessionId = sessionId,
        )

        val remaining = database.chatHistoryDao().getAgentMessageRefs(sessionId)
        assertEquals(
            setOf("user-inactive", "agent-inactive", "user-active", "agent-active"),
            remaining.map { it.aetherMessageId }.toSet(),
        )
        assertEquals(
            listOf("entry-user-inactive"),
            remaining.filter { it.aetherMessageId == "user-inactive" }.map { it.piEntryId },
        )
    }
}
