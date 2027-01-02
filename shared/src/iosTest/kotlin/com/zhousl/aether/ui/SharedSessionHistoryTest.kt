package com.zhousl.aether.ui

import com.zhousl.aether.data.chatdb.LoadedChatSessionPage
import com.zhousl.aether.data.chatdb.PersistedChatMessage
import com.zhousl.aether.data.chatdb.PersistedChatSession
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SharedSessionHistoryTest {
    private val id = "scheduled-1"
    private val page = LoadedChatSessionPage(
        session = PersistedChatSession(
            id, "saved", "earlier", listOf(PersistedChatMessage("m", "earlier", true)),
        ),
        totalMessageCount = 81,
        loadedFromPosition = 80,
    )

    @Test
    fun scheduledCacheMissRestoresTheExistingWindowAndTitle() = runTest {
        val history = SharedSessionHistory(null)
        val target = history.resolve(id, create = { error("must not replace history") }) {
            history.summaries.add(SharedConversationSummary(id, "renamed"))
            page
        }
        val loaded = requireNotNull(target)
        assertEquals("renamed", loaded.title)
        assertTrue(loaded.hasCustomTitle)
        assertEquals(80, loaded.loadedFromPosition)
        assertEquals(81, loaded.totalPersistedMessageCount)
        assertEquals(listOf("earlier"), loaded.messages.map { it.text })
        assertSame(loaded, history.resolve(id) { error("already cached") })
    }

    @Test
    fun onlyConfirmedAbsentSessionsCanBeCreated() = runTest {
        val history = SharedSessionHistory(null)
        val fresh = SharedSessionUiState(id)
        assertNull(history.resolve(id, create = { fresh }) { error("unavailable") })
        assertEquals(SharedHistoryFailure.Session, history.failure)
        history.summaries.add(SharedConversationSummary(id, "existing"))
        assertNull(history.resolve(id, create = { fresh }) { null })
        assertTrue(history.states.isEmpty())
        history.summaries.clear()
        assertSame(fresh, history.resolve(id, create = { fresh }) { null })
    }

    @Test
    fun deletionDuringUnlistedReadInvalidatesBothHitsAndMisses() = runTest {
        for (result in listOf(page, null)) {
            val history = SharedSessionHistory(null)
            val target = history.resolve(id, create = { error("deleted") }) {
                history.summaries.add(SharedConversationSummary(id, "listed late"))
                history.invalidate(id)
                history.summaries.clear()
                result
            }
            assertNull(target)
            assertTrue(history.states.isEmpty())
            assertTrue(history.summaries.isEmpty())
        }
    }

    @Test
    fun concurrentOpenWinsAndReplacementInvalidatesStaleReads() = runTest {
        val history = SharedSessionHistory(null)
        val live = SharedSessionUiState(id)
        history.summaries.add(SharedConversationSummary(id, "listed"))
        val opened = history.resolve(id) {
            history.states[id] = live
            page
        }
        assertSame(live, opened)
        history.states.clear()
        val stale = history.resolve(id) {
            history.replaceHistory { Unit }
            page
        }
        assertNull(stale)
        assertTrue(history.states.isEmpty())
    }

    @Test
    fun changingOnlyAnAttachmentOrOpeningAPickerInvalidatesTheDraftSnapshot() {
        val session = SharedSessionUiState("a")
        val before = session.composerSnapshot()
        session.attachmentPickerVersion++
        val picking = session.composerSnapshot()
        assertNotEquals(before, picking)
        session.draftAttachments.add(SharedChatAttachment("f", "file.txt", "text/plain", "file.txt"))
        assertNotEquals(picking, session.composerSnapshot())
        session.clearComposerDraft()
        assertTrue(session.draftAttachments.isEmpty())
    }
}
