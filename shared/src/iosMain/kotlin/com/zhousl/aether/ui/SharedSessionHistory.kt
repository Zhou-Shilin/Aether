package com.zhousl.aether.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zhousl.aether.data.chatdb.ChatAgentSessionEntity
import com.zhousl.aether.data.chatdb.LoadedChatSessionPage
import com.zhousl.aether.data.chatdb.PersistedChatMessage
import com.zhousl.aether.data.chatdb.SharedChatHistoryStore
import com.zhousl.aether.data.chatdb.PersistedChatSession
import com.zhousl.aether.data.pi.PiSessionBranch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal enum class SharedHistoryFailure { History, Session, Save, Delete }

internal data class SharedTurnHistory(
    val messages: List<SharedChatMessage>,
    val sessionFile: String,
    val branch: PiSessionBranch?,
)

/** Owns the session cache on the main dispatcher. Database work can suspend at any point. */
internal class SharedSessionHistory(private val store: SharedChatHistoryStore?) {
    val summaries = mutableStateListOf<SharedConversationSummary>()
    val states = mutableMapOf<String, SharedSessionUiState>()
    val selection = SessionSelection()
    private val writes = Mutex()
    private val deleting = mutableSetOf<String>()
    private val pendingMetadata = mutableMapOf<Pair<String, String>, suspend SharedChatHistoryStore.() -> Unit>()
    private val revisions = mutableMapOf<String, Long>()
    private var generation = 0L
    var ready by mutableStateOf(false)
        private set
    var failure by mutableStateOf<SharedHistoryFailure?>(null)

    suspend fun restoreIndex(): String? {
        if (ready) return null
        val initialGeneration = generation
        val result = runSharedAppCatching {
            withContext(Dispatchers.Default) { checkNotNull(store).loadIndex() }
        }
        if (initialGeneration != generation || ready) return null
        val (titles, currentId) = result.getOrElse {
            failure = SharedHistoryFailure.History
            return null
        }
        summaries.clear()
        summaries.addAll(titles.map { (id, title) -> SharedConversationSummary(id, title) })
        ready = true
        return currentId
    }

    /** Invalidate both a user selection and any scheduled read that began before a deletion. */
    fun invalidate(id: String) {
        selection.cancel()
        revisions[id] = (revisions[id] ?: 0) + 1
    }

    suspend fun <T> replaceHistory(restore: suspend () -> T): T = writes.withLock {
        selection.cancel()
        generation++
        val previous = ready
        ready = false
        try {
            restore().also {
                states.clear()
                summaries.clear()
                revisions.clear()
                pendingMetadata.clear()
                ready = true
            }
        } finally {
            if (!ready) ready = previous
        }
    }

    suspend fun resolve(
        id: String,
        create: (() -> SharedSessionUiState)? = null,
        load: suspend (String) -> LoadedChatSessionPage? = { key ->
            withContext(Dispatchers.Default) { checkNotNull(store).loadSessionTail(key) }
        },
    ): SharedSessionUiState? {
        if (id in deleting) return null
        states[id]?.let { return it }
        val revision = revisions[id]
        val initialGeneration = generation
        val wasListed = summaries.any { it.id == id }
        if (create == null && !wasListed) return null
        val result = runSharedAppCatching {
            load(id)?.also { page ->
                check(page.session.id == id && page.loadedFromPosition >= 0 &&
                    page.loadedFromPosition + page.session.messages.size == page.totalMessageCount)
            }?.toSharedSessionUiState()
        }
        currentCoroutineContext().ensureActive()
        if (initialGeneration != generation || revision != revisions[id] || id in deleting) return null
        states[id]?.let { return it }
        val title = summaries.firstOrNull { it.id == id }?.title
        if (wasListed && title == null) return null
        val page = result.getOrElse {
            failure = SharedHistoryFailure.Session
            return null
        }
        val target = when {
            page != null -> page.also { restored ->
                if (title != null && title != restored.title) {
                    restored.title = title
                    restored.hasCustomTitle = true
                }
            }
            title == null && create != null -> create()
            else -> {
                failure = SharedHistoryFailure.Session
                return null
            }
        }
        states[id] = target
        if (title == null) summaries.add(0, SharedConversationSummary(id, target.title))
        return target
    }

    suspend fun loadOlder(target: SharedSessionUiState) {
        if (target.isDraft || !target.hasOlderMessages || target.isLoadingOlderMessages) return
        val before = target.loadedFromPosition
        target.olderMessagesFailed = false
        target.isLoadingOlderMessages = true
        try {
            val result = runSharedAppCatching {
                withContext(Dispatchers.Default) {
                    val (start, page) = checkNotNull(store).loadOlderMessages(target.id, before)
                    check(start >= 0 && start < before && start + page.size == before)
                    start to page.map(PersistedChatMessage::toSharedChatMessage).syncSharedUserBranches()
                }
            }
            if (states[target.id] !== target || target.loadedFromPosition != before) return
            val (start, older) = result.getOrElse {
                target.olderMessagesFailed = true
                return
            }
            val ids = target.messages.mapTo(hashSetOf()) { it.id }
            if (older.any { !ids.add(it.id) }) {
                target.olderMessagesFailed = true
                return
            }
            target.messages.addAll(0, older)
            target.loadedFromPosition = start
        } finally {
            target.isLoadingOlderMessages = false
        }
    }

    /** Reconstruct a turn from the same boundary as its captured request, even if the UI pages meanwhile. */
    suspend fun prepareTurn(
        target: SharedSessionUiState,
        start: Int,
        suffix: List<SharedChatMessage>,
        branchMessageId: String?,
        resetBranch: Boolean,
        validFile: suspend (ChatAgentSessionEntity) -> Boolean,
    ): SharedTurnHistory? {
        val id = target.id
        if (!ready || states[id] !== target || id in deleting) return null
        val result = runSharedAppCatching {
            val database = checkNotNull(store)
            val branch = if (resetBranch) {
                val previous = branchMessageId ?: database.getLastActiveMessageIdBeforePosition(id, start)
                PiSessionBranch(previous?.let { database.getAgentMessageEntryIds(id, it).lastOrNull() })
            } else null
            val sessionFile = database.getAgentSessionMetadata(id)?.takeIf { validFile(it) }?.jsonlPath.orEmpty()
            val rebuild = sessionFile.isBlank() || (branch != null && branch.entryId.isNullOrBlank())
            val messages = if (start > 0 && rebuild) {
                withContext(Dispatchers.Default) {
                    val prefix = database.loadAllMessagesBeforePosition(id, start)
                        .map(PersistedChatMessage::toSharedChatMessage)
                        .filter { !it.isError && it.isActiveBranch && it.displayKind != SharedMessageDisplayKind.CompactStatus }
                    val combined = prefix + suffix
                    val compact = combined.indexOfLast { it.displayKind == SharedMessageDisplayKind.HiddenContext }
                    if (compact >= 0) combined.drop(compact) else combined
                }
            } else suffix
            SharedTurnHistory(messages, sessionFile, branch)
        }
        if (states[id] !== target || id in deleting) return null
        return result.getOrElse {
            failure = SharedHistoryFailure.Session
            null
        }
    }

    // Metadata writes share the same ordering and deletion guards as message
    // snapshots. Retry only the latest edit for each field or completed turn.
    suspend fun writeMetadata(
        id: String,
        key: String,
        write: suspend SharedChatHistoryStore.() -> Unit,
    ) {
        val initialGeneration = generation
        writes.withLock {
            if (!ready || initialGeneration != generation || id in deleting || summaries.none { it.id == id }) {
                return@withLock
            }
            pendingMetadata[id to key] = write
            flushMetadata(id to key)
        }
    }

    suspend fun retryMetadata() = writes.withLock {
        pendingMetadata.keys.toList().forEach { key ->
            if (key.first !in deleting) flushMetadata(key)
        }
    }

    private suspend fun flushMetadata(key: Pair<String, String>) {
        val action = pendingMetadata[key] ?: return
        runSharedAppCatching { action(checkNotNull(store)) }
            .onSuccess { pendingMetadata.remove(key) }
            .onFailure { failure = SharedHistoryFailure.Save }
    }

    suspend fun exportSession(id: String): PersistedChatSession? = writes.withLock {
        if (!ready || id in deleting) return@withLock null
        val cached = states[id] ?: return@withLock checkNotNull(store).load(id)
        val start = cached.loadedFromPosition
        val suffix = cached.toPersistedSession()
        if (start == 0) return@withLock suffix
        val prefix = checkNotNull(store).loadAllMessagesBeforePosition(id, start)
        suffix.copy(messages = prefix + suffix.messages)
    }

    suspend fun rememberSelection(target: SharedSessionUiState, isCurrent: () -> Boolean) = writes.withLock {
        if (!ready || !isCurrent()) return@withLock
        runSharedAppCatching { checkNotNull(store).setCurrentSession(target.id) }
            .onFailure { failure = SharedHistoryFailure.Save }
    }

    /** Capture the window only after earlier writes finish. Never reinsert a removed session. */
    suspend fun persist(
        target: SharedSessionUiState,
        moveToFront: Boolean,
        chromeEnabled: Boolean,
        isCurrent: () -> Boolean,
    ): Boolean = writes.withLock {
        if (target.isDraft) return@withLock true
        val id = target.id
        if (!ready || states[id] !== target || id in deleting) return@withLock false
        val start = target.loadedFromPosition
        val messages = target.messages.toList()
        val title = target.title
        val customTitle = target.hasCustomTitle
        val selectedModel = target.selectedModelKey
        val makeCurrent = isCurrent()
        if (makeCurrent) target.chromeEnabled = chromeEnabled
        val sessionChrome = target.chromeEnabled
        val saved = runSharedAppCatching {
            withContext(Dispatchers.Default) {
                val snapshot = messages.toPersistedMessages()
                checkNotNull(store).save(
                    sessionId = id,
                    messages = snapshot,
                    chromeEnabled = sessionChrome,
                    selectedModelKey = selectedModel,
                    titleOverride = title,
                    hasCustomTitle = customTitle,
                    basePosition = start,
                    makeCurrent = makeCurrent,
                )
                start + snapshot.size
            }
        }
        if (states[id] !== target || id in deleting) return@withLock false
        target.totalPersistedMessageCount = saved.getOrElse {
            target.saveFailed = true
            failure = SharedHistoryFailure.Save
            return@withLock false
        }
        target.saveFailed = false
        val summary = SharedConversationSummary(
            id = id,
            title = target.title,
            indicator = when {
                target.isWorking -> SharedConversationIndicator.Working
                target.hasUnviewedCompletion -> SharedConversationIndicator.UnviewedComplete
                else -> SharedConversationIndicator.None
            },
        )
        val index = summaries.indexOfFirst { it.id == id }
        if (index >= 0 && !moveToFront) summaries[index] = summary else {
            if (index >= 0) summaries.removeAt(index)
            summaries.add(0, summary)
        }
        true
    }

    suspend fun delete(id: String): List<String>? {
        if (!deleting.add(id)) return null
        invalidate(id)
        try {
            return writes.withLock {
                val paths = runSharedAppCatching {
                    val database = checkNotNull(store)
                    val paths = database.getUnreferencedWorkspaceFilePathsForDeletedSession(id)
                    database.delete(id)
                    paths
                }.getOrElse {
                    failure = SharedHistoryFailure.Delete
                    return@withLock null
                }
                states.remove(id)
                pendingMetadata.keys.removeAll { it.first == id }
                summaries.removeAll { it.id == id }
                paths
            }
        } finally {
            deleting.remove(id)
        }
    }
}
