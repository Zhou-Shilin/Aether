package com.zhousl.aether.ui

import com.zhousl.aether.data.chatdb.PersistedChatMessage
import com.zhousl.aether.data.chatdb.PersistedChatSession
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ScheduledSessionTest {
    private val id = "scheduled-1"
    private val states = mutableMapOf<String, SharedSessionUiState>()
    private val stored = PersistedChatSession(
        id, "saved", "earlier", listOf(PersistedChatMessage("m", "earlier", true)),
    )

    @Test
    fun cacheMissLoadsExistingHistoryEvenWhenTitlesFailedToLoad() = runTest {
        val session = resolveScheduledSession(id, states, { null }, { key ->
            assertEquals(id, key)
            stored
        }) { error("must not replace stored history") }
        assertEquals(listOf("earlier"), requireNotNull(session).messages.map { it.text })
        assertSame(session, states[id])
    }

    @Test
    fun onlyAnAbsentSessionCanBeCreated() = runTest {
        val fresh = SharedSessionUiState(id = id)
        assertSame(fresh, resolveScheduledSession(id, states, { null }, { null }) { fresh })
        assertSame(fresh, resolveScheduledSession(id, states, { null }, { error("cached") }) {
            error("already created")
        })
    }

    @Test
    fun failedReadOrMissingListedSessionDoesNotCreateBlankHistory() = runTest {
        assertFailsWith<IllegalStateException> {
            resolveScheduledSession(id, states, { null }, { error("read failed") }) {
                SharedSessionUiState(id = id)
            }
        }
        assertFailsWith<IllegalStateException> {
            resolveScheduledSession(id, states, { "saved" }, { null }) { SharedSessionUiState(id = id) }
        }
        assertTrue(states.isEmpty())
    }

    @Test
    fun openingOrRenamingWhileReadingWinsOverTheSnapshot() = runTest {
        val live = SharedSessionUiState(id = id)
        val opened = resolveScheduledSession(id, states, { "saved" }, {
            states[id] = live
            stored
        }) { error("not new") }
        assertSame(live, opened)
        states.clear()
        var title = "saved"
        val renamed = resolveScheduledSession(id, states, { title }, {
            title = "changed"
            stored
        }) { error("not new") }
        assertEquals("changed", requireNotNull(renamed).title)
        assertTrue(renamed.hasCustomTitle)
    }

    @Test
    fun deletionWhileReadingDoesNotResurrectTheSession() = runTest {
        var title: String? = "saved"
        val result = resolveScheduledSession(id, states, { title }, {
            title = null
            stored
        }) { error("deleted") }
        assertNull(result)
        assertTrue(states.isEmpty())
    }
}
