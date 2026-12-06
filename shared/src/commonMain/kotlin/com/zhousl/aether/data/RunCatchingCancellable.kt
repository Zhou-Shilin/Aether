package com.zhousl.aether.data

import kotlinx.coroutines.CancellationException

/** Captures ordinary failures from suspend work while preserving structured cancellation. */
suspend inline fun <T> runCatchingCancellable(crossinline block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: Throwable) {
        Result.failure(failure)
    }
