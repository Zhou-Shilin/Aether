package com.zhousl.aether.ui

import kotlin.coroutines.cancellation.CancellationException

internal enum class ChatLoadFailure { History, Session, Memory, Save, Delete }

// Keep the original exception (which may contain message data) out of UI state.
internal fun Result<*>.chatLoadFailure(initialLoad: Boolean = false): ChatLoadFailure? {
    val cause = exceptionOrNull()
    return when {
        cause is CancellationException -> throw cause
        cause is OutOfMemoryError -> ChatLoadFailure.Memory
        isSuccess && getOrNull() != null -> null
        initialLoad -> ChatLoadFailure.History
        else -> ChatLoadFailure.Session
    }
}

internal fun ChatSession.hasUnloadedHistory(): Boolean =
    metadataOnly || (messages.isEmpty() && messageCount > loadedFromPosition)
