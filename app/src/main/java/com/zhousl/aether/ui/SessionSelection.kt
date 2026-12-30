package com.zhousl.aether.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job

/** Shared by the drawer and the extension bridge. Call on the main dispatcher. */
internal class SessionSelection {
    private var pending: Job? = null

    fun cancel() {
        pending?.cancel()
    }

    suspend fun select(applySelection: suspend () -> Boolean): Boolean {
        currentCoroutineContext().ensureActive()
        cancel()
        return try {
            // Cancel only this request when superseded, never the caller's bridge scope.
            coroutineScope {
                val request = coroutineContext.job
                pending = request
                try {
                    applySelection()
                } finally {
                    if (pending === request) pending = null
                }
            }
        } catch (cancelled: CancellationException) {
            currentCoroutineContext().ensureActive()
            false
        }
    }
}
