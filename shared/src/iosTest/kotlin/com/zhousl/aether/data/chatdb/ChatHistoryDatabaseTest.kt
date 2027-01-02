package com.zhousl.aether.data.chatdb

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.zhousl.aether.ui.SharedChatMessage
import com.zhousl.aether.ui.SharedHistoryFailure
import com.zhousl.aether.ui.SharedSessionHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChatHistoryDatabaseTest {
    private fun databaseTest(block: suspend (SharedChatHistoryStore, ChatHistoryDao) -> Unit) = runTest {
        val database = Room.inMemoryDatabaseBuilder<ChatHistoryDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.Default)
            .build()
        try {
            block(SharedChatHistoryStore(database), database.chatHistoryDao())
        } finally {
            database.close()
        }
    }

    private fun message(index: Int) = PersistedChatMessage("m-$index", "text $index", index % 2 == 0)

    @Test
    fun alignedPaginationIncludesInterleavedRowsAndPreservesUnloadedReferences() = databaseTest { store, dao ->
        val prefixAttachment = PersistedChatAttachment("file", "file.txt", "text/plain", "/keep")
        val messages = List(125) { index ->
            when (index) {
                0 -> message(index).copy(attachments = listOf(prefixAttachment))
                83, 85 -> message(index).copy(responseGroupId = "g")
                else -> message(index)
            }
        }
        store.save("chat", messages)
        val page = requireNotNull(store.loadSessionTail("chat"))
        assertEquals(83, page.loadedFromPosition)
        assertEquals(messages.drop(83), page.session.messages)
        val (start, earlier) = store.loadOlderMessages("chat", 83)
        assertEquals(23, start)
        assertEquals(messages.subList(23, 83), earlier)
        val remaining = page.session.messages.take(2)
        store.save("chat", remaining, basePosition = page.loadedFromPosition)
        assertEquals(messages.take(85), store.load("chat")?.messages)
        assertEquals(listOf("/keep"), dao.getWorkspaceFilePathsForSession("chat"))
        store.save("chat", emptyList(), basePosition = page.loadedFromPosition)
        assertEquals(messages.take(83), store.load("chat")?.messages)
        assertFails { store.save("chat", listOf(message(210)), basePosition = 102) }
        assertEquals(messages.take(83), store.load("chat")?.messages)
    }

    @Test
    fun legacyLargeBranchIsCompactedWithoutDroppingAnotherBranchOrMutatingOnRead() = databaseTest { store, dao ->
        val user = message(2)
        val inactive = listOf(message(0), message(1).copy(text = "旧回复🌙"))
        val active = listOf(user, message(3).copy(providerPayloadJson = "live".repeat(140_000)))
        val controller = user.copy(userBranches = listOf(inactive, active), selectedUserBranchIndex = 1)
        store.save("chat", listOf(controller, active.last()))
        val originalLength = requireNotNull(dao.getMessageJsonByteLength("chat", user.id))
        assertTrue(originalLength > 500_000)
        val tail = requireNotNull(store.loadSessionTail("chat")).session
        assertEquals(listOf(inactive, listOf(user)), tail.messages.first().userBranches)
        assertEquals(active.last(), tail.messages.last())
        assertEquals(originalLength, dao.getMessageJsonByteLength("chat", user.id))
        store.save("chat", tail.messages)
        assertTrue(requireNotNull(dao.getMessageJsonByteLength("chat", user.id)) < 10_000)
        assertEquals(tail.messages, store.load("chat")?.messages)
    }

    @Test
    fun failedReadCannotReplaceStoredJsonReferencesOrSelection() = databaseTest { store, dao ->
        store.save("bad", listOf(message(0).copy(attachments = listOf(
            PersistedChatAttachment("id", "report", "text/plain", "/important"),
        ))))
        val row = dao.getMessagesForSession("bad").single().copy(messageJson = """{"id":"m-0","fromUser":""")
        dao.upsertMessage(row)
        store.save("other", listOf(message(1)))
        val history = SharedSessionHistory(store)
        assertEquals("other", history.restoreIndex())
        assertNull(history.resolve("bad", create = { error("must not create a replacement") }))
        assertEquals(SharedHistoryFailure.Session, history.failure)
        assertFails { store.load("bad") }
        assertEquals("other", store.loadCurrentSessionId())
        assertEquals(row, dao.getMessagesForSession("bad").single())
        assertEquals(listOf("/important"), dao.getWorkspaceFilePathsForSession("bad"))
    }

    @Test
    fun scheduledSaveAndExportKeepFullHistoryAndForegroundSelection() = databaseTest { store, _ ->
        val messages = List(104, ::message)
        store.save("scheduled", messages)
        store.save("other", listOf(message(1)))
        val history = SharedSessionHistory(store)
        assertEquals("other", history.restoreIndex())
        val target = requireNotNull(history.resolve("scheduled", create = { error("existing") }))
        assertEquals(64, target.loadedFromPosition)
        target.messages.add(SharedChatMessage(id = "next", text = "scheduled prompt", fromUser = true))
        assertTrue(history.persist(target, true, false) { false })
        assertEquals("other", store.loadCurrentSessionId())
        assertEquals(messages.map { it.id } + "next", store.load("scheduled")?.messages?.map { it.id })
        history.loadOlder(target)
        assertEquals(4, target.loadedFromPosition)
        assertEquals(105, history.exportSession("scheduled")?.messages?.size)
        assertEquals(emptyList(), history.delete("scheduled"))
        assertEquals(false, history.persist(target, true, false) { true })
        assertNull(store.load("scheduled"))
        assertEquals("other", store.loadCurrentSessionId())
    }

    @Test
    fun turnRebuildUsesTheCapturedPageAndDoesNotGuessAroundDamagedRows() = databaseTest { store, dao ->
        val messages = List(105, ::message)
        store.save("chat", messages)
        store.upsertAgentSessionMetadata("chat", "pi", "/pi/session.jsonl", "runtime")
        store.upsertAgentMessageRefs("chat", listOf("m-64"), listOf("before-first-visible"))
        val history = SharedSessionHistory(store)
        history.restoreIndex()
        val target = requireNotNull(history.resolve("chat"))
        val start = target.loadedFromPosition
        val suffix = target.messages.toList()
        assertEquals(65, start)
        val rebuild = history.prepareTurn(target, start, suffix, null, true) {
            history.loadOlder(target)
            false
        }
        assertEquals(5, target.loadedFromPosition)
        assertEquals(messages.map { it.id }, rebuild?.messages?.map { it.id })
        assertEquals("before-first-visible", rebuild?.branch?.entryId)
        val first = dao.getMessagesForSession("chat").first()
        dao.upsertMessage(first.copy(messageJson = "{"))
        val resume = history.prepareTurn(target, start, suffix, null, true) { true }
        assertEquals(suffix, resume?.messages)
        assertEquals("/pi/session.jsonl", resume?.sessionFile)
        assertNull(history.prepareTurn(target, start, suffix, null, true) { false })
        assertEquals(SharedHistoryFailure.Session, history.failure)
        assertEquals(105, dao.getMessageCountForSession("chat"))
        assertEquals("{", dao.getMessagesForSession("chat").first().messageJson)
    }

    @Test
    fun metadataRetriesOnlyTheNewestValueAndCannotResurrectDeletedHistory() = databaseTest { store, _ ->
        store.save("chat", listOf(message(0)))
        val history = SharedSessionHistory(store)
        history.restoreIndex()
        var attempts = 0
        history.writeMetadata("chat", "title") {
            if (attempts++ == 0) error("temporary I/O failure")
            rename("chat", "recovered")
        }
        assertEquals(SharedHistoryFailure.Save, history.failure)
        history.retryMetadata()
        assertEquals("recovered", store.load("chat")?.title)
        history.writeMetadata("chat", "model") { error("temporary failure") }
        history.writeMetadata("chat", "model") { updateSelectedModelKey("chat", "model-2") }
        assertEquals("model-2", store.load("chat")?.selectedModelKey)
        history.writeMetadata("chat", "other") {
            attempts++
            error("do not replay after deletion")
        }
        history.delete("chat")
        history.retryMetadata()
        assertEquals(3, attempts)
        assertNull(store.load("chat"))
    }

    @Test
    fun failedTurnMappingRollsBackAndRetryDoesNotCreateDuplicateOrOrphanEntries() = databaseTest { store, _ ->
        store.save("other", listOf(message(8)))
        store.upsertAgentSessionMetadata("other", "taken", "/pi/other", "runtime")
        store.save("chat", listOf(message(0), message(1)))
        val history = SharedSessionHistory(store)
        history.restoreIndex()
        val turn = ChatTurnReferences(
            ChatAgentSessionEntity("chat", "taken", "/pi/chat", "runtime", updatedAtMillis = 100),
            messageIds = listOf("m-0", "m-1"),
            entryIds = listOf("first", "last"),
        )
        history.writeMetadata("chat", "m-1") { saveTurnReferences(turn) }
        assertEquals(SharedHistoryFailure.Save, history.failure)
        assertNull(store.getAgentSessionMetadata("chat"))
        assertTrue(store.getAgentMessageEntryIds("chat", "m-1").isEmpty())
        history.delete("other")
        history.retryMetadata()
        store.saveTurnReferences(turn)
        assertEquals("taken", store.getAgentSessionMetadata("chat")?.piSessionId)
        assertEquals(listOf("first", "last"), store.getAgentMessageEntryIds("chat", "m-1"))
        history.delete("chat")
        store.saveTurnReferences(turn)
        assertTrue(store.getAgentMessageEntryIds("chat", "m-1").isEmpty())
        assertNull(store.getAgentSessionMetadata("chat"))
    }

    @Test
    fun gapOutsideVisiblePageCannotHideTheNewestMessage() = databaseTest { store, dao ->
        store.save("chat", List(105, ::message))
        val first = dao.getMessagesForSession("chat").first()
        dao.upsertMessage(first.copy(position = 105))
        val original = dao.getMessagesForSession("chat")
        assertFails { store.loadSessionTail("chat") }
        assertFails { store.save("chat", listOf(message(220)), basePosition = 65) }
        assertEquals(original, dao.getMessagesForSession("chat"))
    }

    @Test
    fun incomingSuffixCannotMoveAnUnloadedMessageOrItsReferences() = databaseTest { store, dao ->
        val file = PersistedChatAttachment("file", "file.txt", "text/plain", "/prefix")
        val original = listOf(message(0).copy(attachments = listOf(file)), message(1), message(2))
        store.save("chat", original, titleOverride = "Original")
        store.upsertAgentMessageRefs("chat", listOf("m-2"), listOf("pi-2"))
        store.save("current", listOf(message(5)))
        assertFails {
            store.save("chat", listOf(message(0)), basePosition = 2, titleOverride = "Invalid")
        }
        assertEquals(original, store.load("chat")?.messages)
        assertEquals("Original", store.load("chat")?.title)
        assertEquals("current", store.loadCurrentSessionId())
        assertEquals(listOf("/prefix"), dao.getWorkspaceFilePathsForSession("chat"))
        assertEquals(listOf("pi-2"), store.getAgentMessageEntryIds("chat", "m-2"))
    }

    @Test
    fun missingMiddleRowFailsBeforeTheWindowCanBeSaved() = databaseTest { store, dao ->
        store.save("chat", List(5, ::message))
        val last = dao.getMessagesForSession("chat").last()
        dao.upsertMessage(last.copy(position = 7))
        assertFails { store.loadSessionTail("chat") }
        assertFails { store.loadAllMessagesBeforePosition("chat", 5) }
        assertEquals(7, dao.getMessagesForSession("chat").last().position)
    }
}
