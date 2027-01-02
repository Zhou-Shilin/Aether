package com.zhousl.aether.ui

import kotlin.coroutines.cancellation.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatLoadFailureTest {
    @Test
    fun emptyButLoadedConversationIsValid() {
        assertNull(Result.success(emptyList<String>()).chatLoadFailure())
        assertNull(Result.success(Unit).chatLoadFailure(initialLoad = true))
    }

    @Test
    fun missingSessionAndReadErrorsAreVisible() {
        assertEquals(ChatLoadFailure.Session, Result.success(null).chatLoadFailure())
        val error = Result.failure<Unit>(IllegalStateException("private details"))
        assertEquals(ChatLoadFailure.Session, error.chatLoadFailure())
        assertEquals(ChatLoadFailure.History, error.chatLoadFailure(initialLoad = true))
    }

    @Test
    fun memoryFailureHasItsOwnMessage() {
        val error = Result.failure<Unit>(OutOfMemoryError())
        assertEquals(ChatLoadFailure.Memory, error.chatLoadFailure())
        assertEquals(ChatLoadFailure.Memory, error.chatLoadFailure(initialLoad = true))
    }

    @Test
    fun onlyMetadataOnlyHistoryBlocksAReplacementSend() {
        val empty = ChatSession(id = "s", title = "test", preview = "", messages = emptyList())
        val summary = empty.copy(messageCount = 1)
        val loaded = summary.copy(messages = listOf(ChatMessage("m", MessageAuthor.User, "hello")))
        assertEquals(false, empty.hasUnloadedHistory())
        assertEquals(true, summary.hasUnloadedHistory())
        assertEquals(false, loaded.hasUnloadedHistory())
    }

    @Test(expected = CancellationException::class)
    fun cancelledSelectionIsNotAnErrorDialog() {
        Result.failure<Unit>(CancellationException("superseded")).chatLoadFailure()
    }
}
