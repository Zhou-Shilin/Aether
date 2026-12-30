package com.zhousl.aether.ui

import com.zhousl.aether.data.chatdb.PersistedChatSession

/** A cache miss is normal while history is still restoring or after a failed preload. */
internal suspend fun resolveScheduledSession(
    id: String,
    states: MutableMap<String, SharedSessionUiState>,
    listedTitle: () -> String?,
    load: suspend (String) -> PersistedChatSession?,
    create: () -> SharedSessionUiState,
): SharedSessionUiState? {
    states[id]?.let { return it }
    val wasListed = listedTitle() != null
    val stored = load(id)

    // The user may have opened, renamed or deleted the conversation during the read.
    states[id]?.let { return it }
    val title = listedTitle()
    if (wasListed && title == null) return null
    val target = if (stored != null) {
        stored.toSharedSessionUiState().also { restored ->
            if (title != null && title != restored.title) {
                restored.title = title
                restored.hasCustomTitle = true
            }
        }
    } else {
        check(title == null) { "Listed scheduled conversation could not be loaded." }
        create()
    }
    states[id] = target
    return target
}
