package com.zhousl.aether.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatBranchSnapshotTest {
    private fun user(id: String) = ChatMessage(id, MessageAuthor.User, "same prompt")
    private fun answer(id: String) = ChatMessage(id, MessageAuthor.Agent, id)

    private fun occurrences(messages: List<ChatMessage>, id: String): Int =
        messages.sumOf { m ->
            (if (m.id == id) 1 else 0) +
                m.branchGroup?.branches.orEmpty().sumOf { occurrences(it, id) }
        }

    @Test
    fun sevenDistinctRetriesStoreOneCopyOfTheLastAnswer() {
        var messages = emptyList<ChatMessage>()
        repeat(7) { i ->
            val old = user("old-$i")
            val before = messages + old + answer("discarded-$i")
            messages = requireNotNull(createEditedMessageBranch(before, old.id, user("new-$i"))) +
                answer("answer-$i")
        }
        val synced = syncActiveBranches(messages)
        assertEquals(1, occurrences(synced, "answer-6"))
        assertEquals(synced, syncActiveBranches(synced))
        repeat(7) { i ->
            val earlier = requireNotNull(switchMessageBranch(synced, "new-$i", -1))
            assertEquals(answer("discarded-$i"), earlier.last())
            assertEquals(synced, switchMessageBranch(earlier, "old-$i", 1))
        }
    }

    @Test
    fun anotherRetryKeepsAllSiblingsAndTheNewestAnswer() {
        val a = user("a")
        val b = user("b")
        val c = user("c")
        val first = listOf(a, answer("A"))
        val second = requireNotNull(createEditedMessageBranch(first, a.id, b)) + answer("B")
        val third = requireNotNull(createEditedMessageBranch(second, b.id, c)) + answer("C")
        val active = syncActiveBranches(third)
        assertEquals(3, active.first().branchNavigation()?.branchCount)
        val middle = requireNotNull(switchMessageBranch(active, "c", -1))
        assertEquals(answer("B"), middle.last())
        val oldest = requireNotNull(switchMessageBranch(middle, "b", -1))
        assertEquals(answer("A"), oldest.last())
        assertEquals(active, switchMessageBranch(oldest, "a", 2))
    }

    @Test
    fun retryingOnePositionKeepsAllEightAnswers() {
        var messages = listOf(user("u0"), answer("a0"))
        for (i in 1..7) {
            val next = createEditedMessageBranch(messages, messages.first().id, user("u$i"))
            messages = syncActiveBranches(requireNotNull(next) + answer("a$i"))
        }
        assertEquals(8, messages.first().branchNavigation()?.branchCount)
        for (i in 7 downTo 1) {
            assertEquals(answer("a$i"), messages.last())
            messages = requireNotNull(switchMessageBranch(messages, "u$i", -1))
        }
        assertEquals(answer("a0"), messages.last())
    }

    @Test
    fun legacyFullTailSurvivesSwitchingAndAppending() {
        val old = listOf(user("old"), answer("old reply"))
        val now = listOf(user("now"), answer("reply"))
        val legacy = listOf(now.first().copy(branchGroup = ChatBranchGroup(listOf(old, now), 1))) +
            now.last()
        val compact = syncActiveBranches(legacy)
        assertEquals(listOf(now.first()), compact.first().branchGroup?.branches?.get(1))
        val extended = compact + user("more") + answer("more reply")
        val other = requireNotNull(switchMessageBranch(extended, "now", -1))
        assertEquals(extended, switchMessageBranch(other, "old", 1))
    }
}
