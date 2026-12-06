package com.zhousl.aether.ui

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.cancellation.CancellationException

internal suspend fun <T> runSharedAppCatching(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (failure: TimeoutCancellationException) {
    currentCoroutineContext().ensureActive()
    Result.failure(failure)
} catch (failure: CancellationException) {
    throw failure
} catch (failure: Throwable) {
    Result.failure(failure)
}
