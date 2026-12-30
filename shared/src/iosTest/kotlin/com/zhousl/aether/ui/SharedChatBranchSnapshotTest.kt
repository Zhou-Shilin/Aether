package com.zhousl.aether.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class SharedChatBranchSnapshotTest {
    private fun user(id: String) = SharedChatMessage(id = id, text = "same prompt", fromUser = true)
    private fun reply(id: String) = SharedChatMessage(id = id, text = id, fromUser = false)

    private fun occurrences(messages: List<SharedChatMessage>, id: String): Int =
        messages.sumOf { m ->
            (if (m.id == id) 1 else 0) + m.userBranches.sumOf { occurrences(it, id) }
        }

    @Test
    fun nestedRetriesStoreOneCopyAndKeepInactiveTails() {
        var messages = emptyList<SharedChatMessage>()
        repeat(7) { i ->
            val old = user("old-$i")
            val before = messages + old + reply("previous-$i")
            val edited = createEditedSharedMessageBranch(before, old.id, user("new-$i"))
            messages = requireNotNull(edited) + reply("answer-$i")
        }
        val synced = messages.syncSharedUserBranches()
        assertEquals(1, occurrences(synced, "answer-6"))
        assertEquals(synced, synced.syncSharedUserBranches())
        repeat(7) { i ->
            val previous = requireNotNull(switchSharedUserMessageBranch(synced, "new-$i", 0))
            assertEquals("previous-$i", previous.last().id)
            assertEquals(synced, switchSharedUserMessageBranch(previous, "old-$i", 1))
        }
    }

    @Test
    fun legacySelectedTailIsCompactedWithoutLosingLaterReplies() {
        val a = listOf(user("a"), reply("first"))
        val b = listOf(user("b"), reply("second"))
        val legacy = listOf(b.first().copy(userBranches = listOf(a, b), selectedUserBranchIndex = 1)) +
            b.last()
        val compact = legacy.syncSharedUserBranches()
        assertEquals(listOf(b.first()), compact.first().userBranches[1])
        val extended = compact + user("more") + reply("extra")
        val other = requireNotNull(switchSharedUserMessageBranch(extended, "b", 0))
        assertEquals(extended, switchSharedUserMessageBranch(other, "a", 1))
    }
}
