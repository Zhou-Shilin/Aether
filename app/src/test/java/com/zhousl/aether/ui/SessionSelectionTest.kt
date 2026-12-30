package com.zhousl.aether.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionSelectionTest {
    @Test
    fun extensionCannotSendToPreviousSessionWhileSelectionIsPending() = runBlocking {
        val selection = SessionSelection()
        val ready = CompletableDeferred<Unit>()
        var current = "A"
        val sent = mutableListOf<String>()
        val extension = async(start = CoroutineStart.UNDISPATCHED) {
            val selected = selection.select {
                ready.await()
                current = "B"
                true
            }
            if (selected) sent += current
        }
        assertFalse(extension.isCompleted)
        assertTrue(sent.isEmpty())
        ready.complete(Unit)
        extension.await()
        assertEquals(listOf("B"), sent)
    }

    @Test
    fun aFailedSelectionDoesNotReportSuccess() = runBlocking {
        val selection = SessionSelection()
        assertFalse(selection.select { false })
        assertTrue(selection.select { true })
    }

    @Test
    fun supersededRequestCannotAcknowledgeTheNewSelection() = runBlocking {
        val selection = SessionSelection()
        val first = async(start = CoroutineStart.UNDISPATCHED) {
            selection.select { awaitCancellation() }
        }
        val second = async(start = CoroutineStart.UNDISPATCHED) {
            selection.select { awaitCancellation() }
        }
        assertFalse(first.await())
        selection.cancel()
        assertFalse(second.await())
    }

    @Test
    fun cancellingTheBridgeCallerStillPropagatesCancellation() = runBlocking {
        val selection = SessionSelection()
        var returned = false
        val caller = async(start = CoroutineStart.UNDISPATCHED) {
            selection.select { awaitCancellation() }
            returned = true
        }
        caller.cancelAndJoin()
        assertFalse(returned)
    }
}
