package com.zhousl.aether.ui

import com.zhousl.aether.data.chatdb.PersistedChatSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class SharedBranchSerializationTest {
    private fun user(id: String) = SharedChatMessage(id = id, text = "prompt", fromUser = true)
    private fun answer(id: String) = SharedChatMessage(id = id, text = id, fromUser = false)

    @Test
    fun persistedTailRestoresReferencesAndExcludesStreamingPlaceholders() {
        val initial = listOf(user("old"), answer("first"))
        val edited = requireNotNull(createEditedSharedMessageBranch(initial, "old", user("new")))
        val messages = edited + answer("second") + answer("pending").copy(isStreaming = true)
        val stored = messages.toPersistedMessages()
        assertEquals(listOf("new", "second"), stored.map { it.id })
        assertEquals(listOf("new"), stored.first().userBranches[1].map { it.id })
        val loaded = PersistedChatSession("s", "test", "", stored).toSharedSessionUiState().messages
        assertSame(loaded.last(), loaded.first().userBranches[1].last())
        val switched = requireNotNull(switchSharedUserMessageBranch(loaded, "new", 0))
        assertEquals(listOf("old", "first"), switched.map { it.id })
        val restored = requireNotNull(switchSharedUserMessageBranch(switched, "old", 1))
        assertEquals(listOf("new", "second"), restored.map { it.id })
    }
}
