package com.zhousl.aether.data

import android.util.Log
import com.zhousl.aether.data.chatdb.ChatTurnReferences
import com.zhousl.aether.ui.ChatLoadFailure
import com.zhousl.aether.ui.ChatMessage
import com.zhousl.aether.ui.hasUnloadedHistory
import com.zhousl.aether.ui.chatLoadFailure
import com.zhousl.aether.ui.ChatSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val DraftSessionId = "draft"
private const val ChatStateStoreLogTag = "ChatStateStore"

class ChatStateStore(
    private val scope: CoroutineScope,
    private val chatRepository: ChatStatePersistence,
) {
    private val updateLock = Any()
    private val persistMutex = Mutex()
    private val persistenceQueue = Channel<PendingPersistedChatState>(capacity = Channel.CONFLATED)
    private val _state = MutableStateFlow(PersistedChatState())
    private var localGeneration = 0L
    private var persistedGeneration = 0L
    private var lastReportedSaveFailure = 0L
    private var latestPending: PendingPersistedChatState? = null
    private var retainedCheckpoints = emptyMap<AssistantResponseCheckpointTarget, AssistantResponseCheckpoint>()
    private val loadMutex = Mutex()
    private val _ready = MutableStateFlow(false)
    private val _failure = MutableStateFlow<ChatLoadFailure?>(null)

    val state: StateFlow<PersistedChatState> = _state.asStateFlow()
    val ready: StateFlow<Boolean> = _ready.asStateFlow()
    internal val failure = _failure.asStateFlow()

    internal fun dismissFailure() {
        _failure.value = null
    }

    init {
        scope.launch { retryInitialLoad() }
        scope.launch {
            try {
                for (pending in persistenceQueue) {
                    persistPending(pending)
                }
            } finally {
                withContext(NonCancellable) {
                    runCatching { flushLatestPending() }
                        .onFailure { throwable ->
                            Log.e(ChatStateStoreLogTag, "Failed to flush pending chat state", throwable)
                        }
                }
            }
        }
    }

    suspend fun retryInitialLoad(): Boolean {
        try {
            ensureLoaded()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            // ensureLoaded publishes a safe error. Keep pending writes until a successful read.
            return false
        }
        return true
    }

    private suspend fun ensureLoaded() = loadMutex.withLock {
        if (_ready.value) return@withLock
        try {
            val index = chatRepository.chatState.first()
            val current = index.sessions.firstOrNull { it.id == index.currentSessionId }
            val page = current?.takeIf { it.hasUnloadedHistory() }?.let { session ->
                runCatching { chatRepository.getSessionTail(session.id) }
            }
            val pageFailure = page?.chatLoadFailure()
            val persisted = when {
                pageFailure != null -> index.copy(currentSessionId = DraftSessionId)
                page != null -> index.copy(sessions = index.sessions.map { session ->
                    if (session.id == index.currentSessionId) checkNotNull(page.getOrThrow()) else session
                })
                else -> index
            }
            val pending = synchronized(updateLock) {
                val merged = if (localGeneration == persistedGeneration) persisted else {
                    mergeRepositoryStateWithLocalUpdates(persisted, _state.value)
                }
                _state.value = merged
                latestPending = latestPending?.let {
                    if (it.primaryState == null) it else it.copy(primaryState = merged)
                }
                _failure.value = pageFailure
                _ready.value = true
                latestPending
            }
            pending?.let(::enqueue)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            _failure.value = ChatLoadFailure.History
            throw error
        }
    }

    internal suspend fun <T> readForTurn(block: suspend () -> T): Result<T> =
        runCatchingPreservingCancellation { block() }.also { result ->
            if (result.isFailure) _failure.value = result.chatLoadFailure()
        }

    suspend fun flush() {
        ensureLoaded()
        flushLatestPending(propagateFailure = true)
    }

    suspend fun updateAndFlush(
        writeIntent: PersistedChatWriteIntent = PersistedChatWriteIntent.SyncSnapshot,
        transform: (PersistedChatState) -> PersistedChatState,
    ): PersistedChatState {
        ensureLoaded()
        val updated = update(
            writeIntent = writeIntent,
            transform = transform,
        )
        flushLatestPending(propagateFailure = true)
        return updated
    }

    private suspend fun persistPending(
        pending: PendingPersistedChatState,
        propagateFailure: Boolean = false,
    ) {
        persistMutex.withLock {
            val pendingToWrite = synchronized(updateLock) {
                if (!_ready.value) {
                    return@withLock
                }
                val latest = latestPending
                val candidate = if (latest != null && latest.generation >= pending.generation) {
                    latest
                } else {
                    pending
                }
                if (candidate.generation <= persistedGeneration) {
                    null
                } else {
                    candidate
                }
            } ?: return@withLock

            val persistError = runCatching {
                pendingToWrite.primaryWriteIntent?.let { writeIntent ->
                    val primaryState = checkNotNull(pendingToWrite.primaryState)
                    chatRepository.updateChatState(
                        sessions = primaryState.sessions,
                        currentSessionId = primaryState.currentSessionId,
                        writeIntent = writeIntent,
                    )
                }
                pendingToWrite.turnReferences.forEach { chatRepository.saveTurnReferences(it) }
                if (pendingToWrite.checkpoints.isNotEmpty()) {
                    chatRepository.upsertAssistantResponseCheckpoints(
                        checkpoints = pendingToWrite.checkpoints.values.toList(),
                    )
                }
            }.exceptionOrNull()
            if (persistError != null) {
                if (persistError is CancellationException) {
                    throw persistError
                }
                synchronized(updateLock) {
                    if (latestPending == null || pendingToWrite.generation >= latestPending!!.generation) {
                        latestPending = pendingToWrite
                    }
                }
                if (lastReportedSaveFailure != pendingToWrite.generation || propagateFailure) {
                    lastReportedSaveFailure = pendingToWrite.generation
                    _failure.value = ChatLoadFailure.Save
                }
                scheduleRetry(pendingToWrite)
                if (propagateFailure) {
                    throw persistError
                }
                return@withLock
            }

            _failure.compareAndSet(ChatLoadFailure.Save, null)
            synchronized(updateLock) {
                if (pendingToWrite.generation > persistedGeneration) {
                    persistedGeneration = pendingToWrite.generation
                }
                val latest = latestPending
                if (latest != null && latest.generation <= pendingToWrite.generation) {
                    latestPending = null
                }
            }
        }
    }

    private suspend fun flushLatestPending(propagateFailure: Boolean = false) {
        val pending = synchronized(updateLock) {
            latestPending?.takeIf { it.generation > persistedGeneration }
        } ?: return
        persistPending(pending, propagateFailure)
    }

    private fun persistWithoutQueue(pending: PendingPersistedChatState) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                persistPending(pending)
            }.onFailure { throwable ->
                if (throwable is CancellationException) {
                    throw throwable
                }
                Log.e(ChatStateStoreLogTag, "Failed to persist merged chat state", throwable)
                scheduleRetry(pending)
            }
        }
    }

    private fun scheduleRetry(pending: PendingPersistedChatState) {
        scope.launch {
            delay(PersistRetryDelayMillis)
            val shouldRetry = synchronized(updateLock) {
                latestPending?.generation == pending.generation &&
                    pending.generation > persistedGeneration
            }
            if (!shouldRetry) return@launch
            val sendResult = persistenceQueue.trySend(pending)
            if (sendResult.isFailure) {
                persistWithoutQueue(pending)
            }
        }
    }

    private fun mergeRepositoryStateWithLocalUpdates(
        repositoryState: PersistedChatState,
        localState: PersistedChatState,
    ): PersistedChatState {
        val localSessionsById = localState.sessions.associateBy { it.id }
        val repositorySessionIds = repositoryState.sessions.mapTo(mutableSetOf()) { it.id }
        val mergedSessionIds = repositorySessionIds + localSessionsById.keys
        val currentSessionId = localState.currentSessionId
            .takeIf { id -> id == DraftSessionId || id in mergedSessionIds }
            ?: repositoryState.currentSessionId
        val mergedSessions = buildList(repositoryState.sessions.size + localState.sessions.size) {
            repositoryState.sessions.forEach { repositorySession ->
                val localSession = localSessionsById[repositorySession.id]
                add(
                    if (localSession == null || localSession.hasUnloadedHistory()) {
                        repositorySession
                    } else {
                        check(!repositorySession.hasUnloadedHistory()) { "Cannot merge into an unread session." }
                        localSession.copy(
                            loadedFromPosition = minOf(
                                localSession.loadedFromPosition,
                                repositorySession.loadedFromPosition,
                            ),
                        ).withDerivedMessages(
                            mergeMessages(
                                repositoryMessages = repositorySession.messages,
                                localMessages = localSession.messages,
                            ),
                        )
                    }
                )
            }
            localState.sessions.forEach { localSession ->
                if (localSession.id !in repositorySessionIds) {
                    add(localSession)
                }
            }
        }
        return PersistedChatState(
            sessions = mergedSessions,
            currentSessionId = currentSessionId,
        )
    }

    private fun mergeMessages(
        repositoryMessages: List<ChatMessage>,
        localMessages: List<ChatMessage>,
    ): List<ChatMessage> {
        if (repositoryMessages.isEmpty()) return localMessages
        if (localMessages.isEmpty()) return repositoryMessages

        val localMessagesById = localMessages.associateBy { it.id }
        val repositoryMessageIds = repositoryMessages.mapTo(mutableSetOf()) { it.id }
        return buildList(repositoryMessages.size + localMessages.size) {
            repositoryMessages.forEach { repositoryMessage ->
                add(localMessagesById[repositoryMessage.id] ?: repositoryMessage)
            }
            localMessages.forEach { localMessage ->
                if (localMessage.id !in repositoryMessageIds) {
                    add(localMessage)
                }
            }
        }
    }

    fun mergeLoadedOlderMessages(
        sessionId: String,
        olderMessages: List<ChatMessage>,
        newLoadedFromPosition: Int,
    ): ChatSession? {
        return synchronized(updateLock) {
            val current = _state.value
            val index = current.sessions.indexOfFirst { it.id == sessionId }
            if (index < 0) return@synchronized null
            val existing = current.sessions[index]
            if (current.currentSessionId != sessionId || existing.hasUnloadedHistory() ||
                newLoadedFromPosition < 0 || olderMessages.isEmpty() ||
                existing.loadedFromPosition != newLoadedFromPosition + olderMessages.size
            ) return@synchronized null
            val ids = existing.messages.mapTo(hashSetOf()) { it.id }
            if (!olderMessages.all { ids.add(it.id) }) return@synchronized null
            val updatedSession = existing.copy(
                messages = olderMessages + existing.messages,
                loadedFromPosition = newLoadedFromPosition,
            )
            _state.value = current.copy(sessions = current.sessions.toMutableList().apply {
                set(index, updatedSession)
            })
            // Paging only expands the visible window. A pending edit still owns its
            // original suffix and must not write the newly read prefix back to disk.
            updatedSession
        }
    }

    private fun retainPendingMessages(
        updated: PersistedChatState,
        pending: PendingPersistedChatState?,
        intent: PersistedChatWriteIntent,
    ): PersistedChatState {
        val snapshot = pending?.primaryState ?: return updated
        if (pending.primaryWriteIntent == PersistedChatWriteIntent.SelectSession ||
            intent == PersistedChatWriteIntent.ReplaceFromImport
        ) return updated
        if (intent == PersistedChatWriteIntent.SelectSession) {
            return snapshot.copy(currentSessionId = updated.currentSessionId)
        }
        val previous = snapshot.sessions.associateBy { it.id }
        return updated.copy(sessions = updated.sessions.map { session ->
            val dirty = previous[session.id]
            if (!session.hasUnloadedHistory() || dirty == null || dirty.hasUnloadedHistory()) session else {
                session.copy(
                    messages = dirty.messages,
                    metadataOnly = false,
                    loadedFromPosition = dirty.loadedFromPosition,
                    messageCount = dirty.messageCount,
                )
            }
        })
    }

    fun update(
        writeIntent: PersistedChatWriteIntent = PersistedChatWriteIntent.SyncSnapshot,
        transform: (PersistedChatState) -> PersistedChatState,
    ): PersistedChatState = checkNotNull(updateIf(writeIntent, transform))

    /** A stale operation must not enqueue a delete or promote a placeholder to a full snapshot. */
    internal fun updateIf(
        writeIntent: PersistedChatWriteIntent = PersistedChatWriteIntent.SyncSnapshot,
        transform: (PersistedChatState) -> PersistedChatState?,
    ): PersistedChatState? {
        val (updatedState, pending) = synchronized(updateLock) {
            val updated = transform(_state.value) ?: return null
            val pendingWrite = latestPending
            retainedCheckpoints = if (writeIntent == PersistedChatWriteIntent.ReplaceFromImport) {
                emptyMap()
            } else retainedCheckpoints.filterKeys { target ->
                val session = updated.sessions.firstOrNull { it.id == target.sessionId }
                session != null && session.messages.none { it.responseGroupId == target.responseGroupId }
            }
            localGeneration += 1
            _state.value = updated
            updated to PendingPersistedChatState(
                generation = localGeneration,
                primaryState = retainPendingMessages(updated, pendingWrite, writeIntent),
                primaryWriteIntent = mergePrimaryWriteIntents(
                    pendingIntent = pendingWrite?.primaryWriteIntent,
                    writeIntent = writeIntent,
                ),
                checkpoints = retainedCheckpoints,
                turnReferences = if (writeIntent == PersistedChatWriteIntent.ReplaceFromImport) {
                    emptyList()
                } else pendingWrite?.turnReferences.orEmpty().filter { turn ->
                    updated.sessions.any { it.id == turn.session.chatSessionId }
                },
            ).also {
                latestPending = it
            }
        }
        enqueue(pending)
        return updatedState
    }

    /** Persist the Pi mapping only after its conversation snapshot. Keep it pending on a failed commit. */
    internal fun recordTurnReferences(turn: ChatTurnReferences) {
        val pending = synchronized(updateLock) {
            if (_state.value.sessions.none { it.id == turn.session.chatSessionId }) return
            localGeneration++
            PendingPersistedChatState(
                generation = localGeneration,
                primaryState = latestPending?.primaryState,
                primaryWriteIntent = latestPending?.primaryWriteIntent,
                checkpoints = latestPending?.checkpoints.orEmpty(),
                turnReferences = latestPending?.turnReferences.orEmpty() + turn,
            ).also { latestPending = it }
        }
        enqueue(pending)
    }

    fun updateAssistantCheckpoint(
        checkpoint: AssistantResponseCheckpoint,
        shouldPersist: () -> Boolean = { true },
    ): Boolean {
        val pending = synchronized(updateLock) {
            if (!shouldPersist()) return false
            retainedCheckpoints = retainedCheckpoints + (checkpoint.target to checkpoint)
            localGeneration += 1
            PendingPersistedChatState(
                generation = localGeneration,
                primaryState = latestPending?.primaryState,
                primaryWriteIntent = latestPending?.primaryWriteIntent,
                checkpoints = latestPending?.checkpoints.orEmpty() + (checkpoint.target to checkpoint),
                turnReferences = latestPending?.turnReferences.orEmpty(),
            ).also {
                latestPending = it
            }
        }
        enqueue(pending)
        return true
    }

    private fun enqueue(pending: PendingPersistedChatState) {
        val sendResult = persistenceQueue.trySend(pending)
        if (sendResult.isFailure) {
            persistWithoutQueue(pending)
        }
    }

    private fun mergePrimaryWriteIntents(
        pendingIntent: PersistedChatWriteIntent?,
        writeIntent: PersistedChatWriteIntent,
    ): PersistedChatWriteIntent = when {
        pendingIntent == null -> writeIntent
        pendingIntent == PersistedChatWriteIntent.ReplaceFromImport -> pendingIntent
        writeIntent == PersistedChatWriteIntent.SelectSession &&
            pendingIntent != PersistedChatWriteIntent.SelectSession -> pendingIntent
        writeIntent == PersistedChatWriteIntent.SyncSnapshot &&
            pendingIntent == PersistedChatWriteIntent.DeleteSession -> pendingIntent
        else -> writeIntent
    }

    private data class PendingPersistedChatState(
        val generation: Long,
        val primaryState: PersistedChatState?,
        val primaryWriteIntent: PersistedChatWriteIntent?,
        val checkpoints: Map<AssistantResponseCheckpointTarget, AssistantResponseCheckpoint>,
        val turnReferences: List<ChatTurnReferences>,
    )

    private companion object {
        const val PersistRetryDelayMillis = 1_000L
    }
}