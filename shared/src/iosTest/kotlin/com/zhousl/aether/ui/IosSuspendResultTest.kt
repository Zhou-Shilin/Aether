package com.zhousl.aether.ui

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout

class IosSuspendResultTest {
    @Test
    fun convertsAnOperationTimeoutIntoAFailureResult() = runTest {
        val result = runSharedAppCatching {
            withTimeout(1) { delay(2) }
        }

        assertTrue(result.isFailure)
    }

    @Test
    fun rethrowsCancellationFromTheCallerTimeout() = runTest {
        assertFailsWith<TimeoutCancellationException> {
            withTimeout(1) {
                runSharedAppCatching { delay(2) }
            }
        }
    }
}
