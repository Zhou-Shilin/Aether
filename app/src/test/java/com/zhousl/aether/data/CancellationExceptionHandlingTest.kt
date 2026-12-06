package com.zhousl.aether.data

import java.util.concurrent.CancellationException
import org.junit.Assert.assertSame
import org.junit.Test

class CancellationExceptionHandlingTest {
    @Test
    fun runCatchingPreservingCancellationRethrowsCancellation() {
        val cancellation = CancellationException("cancelled")

        val thrown = try {
            runCatchingPreservingCancellation<Int> { throw cancellation }
            error("Expected cancellation to be rethrown")
        } catch (actual: CancellationException) {
            actual
        }

        assertSame(cancellation, thrown)
    }
}
