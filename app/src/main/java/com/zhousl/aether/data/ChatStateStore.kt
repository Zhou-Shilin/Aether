package com.zhousl.aether.data

import android.util.Log
import com.zhousl.aether.ui.ChatMessage
import com.zhousl.aether.ui.ChatSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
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
    private var latestPending: PendingPersistedChatState? = null
    private var retainedCheckpoints = emptyMap<AssistantResponseCheckpointTarget, AssistantResponseCheckpoint>()
    private var repositoryStateLoaded = false
    private val repositoryStateReady = CompletableDeferred<Unit>()

    val state: StateFlow<PersistedChatState> = _state.asStateFlow()

    init {
        scope.launch {
            try {
                val persisted = chatRepository.chatState.first()
                val pendingAfterInitialLoad = synchronized(updateLock) {
                    repositoryStateLoaded = true
                    if (localGeneration == persistedGeneration) {
                        _state.value = persisted
                        null
                    } else {
                        val merged = mergeRepositoryStateWithLocalUpdates(
                            repositoryState = persisted,
                            localState = _state.value,
                        )
                        _state.value = merged
                        latestPending = latestPending?.let { pending ->
                            if (pending.primaryState == null) pending else pending.copy(primaryState = merged)
                        }
                        latestPending
                    }
                }
                if (!repositoryStateReady.isCompleted) {
                    repositoryStateReady.complete(Unit)
                }
                if (pendingAfterInitialLoad != null) {
                    persistWithoutQueue(pendingAfterInitialLoad)
                }
            } catch (throwable: Throwable) {
                if (throwable is CancellationException) {
                    throw throwable
                }
                if (!repositoryStateReady.isCompleted) {
                    repositoryStateReady.completeExceptionally(throwable)
                }
                Log.e(ChatStateStoreLogTag, "Failed to load chat state", throwable)
            }
        }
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

    suspend fun flush() {
        repositoryStateReady.await()
        flushLatestPending(propagateFailure = true)
    }

    suspend fun updateAndFlush(
        writeIntent: PersistedChatWriteIntent = PersistedChatWriteIntent.SyncSnapshot,
        transform: (PersistedChatState) -> PersistedChatState,
    ): PersistedChatState {
        repositoryStateReady.await()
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
                if (!repositoryStateLoaded) {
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
                Log.e(ChatStateStoreLogTag, "Failed to persist chat state", persistError)
                scheduleRetry(pendingToWrite)
                if (propagateFailure) {
                    throw persistError
                }
                return@withLock
            }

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
            .takeIf { id -> id != DraftSessionId && id in mergedSessionIds }
            ?: repositoryState.currentSessionId
                .takeIf { id -> id != DraftSessionId && id in mergedSessionIds }
            ?: repositoryState.sessions.firstOrNull()?.id
            ?: localState.sessions.firstOrNull()?.id
            ?: DraftSessionId
        val mergedSessions = buildList(repositoryState.sessions.size + localState.sessions.size) {
            repositoryState.sessions.forEach { repositorySession ->
                val localSession = localSessionsById[repositorySession.id]
                add(
                    if (localSession == null || repositorySession.id != currentSessionId) {
                        repositorySession
                    } else {
                        localSession.copy(
                            loadedFromPosition = maxOf(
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
            if (existing.loadedFromPosition <= newLoadedFromPosition) return@synchronized existing
            val existingIds = existing.messages.mapTo(HashSet(existing.messages.size)) { it.id }
            val uniqueOlder = olderMessages.filterNot { it.id in existingIds }
            val mergedMessages = uniqueOlder + existing.messages
            val updatedSession = existing.copy(
                messages = mergedMessages,
                loadedFromPosition = newLoadedFromPosition.coerceAtLeast(0),
                messageCount = maxOf(existing.messageCount, newLoadedFromPosition.coerceAtLeast(0) + mergedMessages.size),
            )
            val updatedSessions = current.sessions.toMutableList().apply {
                set(index, updatedSession)
            }
            val updatedState = current.copy(sessions = updatedSessions)
            _state.value = updatedState
            latestPending = latestPending?.let { pending ->
                if (pending.primaryState == null) {
                    pending
                } else {
                    val pendingIndex = pending.primaryState.sessions.indexOfFirst { it.id == sessionId }
                    if (pendingIndex < 0) {
                        pending
                    } else {
                        val pendingSession = pending.primaryState.sessions[pendingIndex]
                        if (pendingSession.loadedFromPosition <= newLoadedFromPosition) {
                            pending
                        } else {
                            val pendingIds = pendingSession.messages.mapTo(HashSet(pendingSession.messages.size)) { it.id }
                            val mergedPendingMessages = olderMessages.filterNot { it.id in pendingIds } + pendingSession.messages
                            val mergedPendingSession = pendingSession.copy(
                                messages = mergedPendingMessages,
                                loadedFromPosition = newLoadedFromPosition.coerceAtLeast(0),
                                messageCount = maxOf(
                                    pendingSession.messageCount,
                                    newLoadedFromPosition.coerceAtLeast(0) + mergedPendingMessages.size,
                                ),
                            )
                            pending.copy(
                                primaryState = pending.primaryState.copy(
                                    sessions = pending.primaryState.sessions.toMutableList().apply {
                                        set(pendingIndex, mergedPendingSession)
                                    },
                                ),
                            )
                        }
                    }
                }
            }
            updatedSession
        }
    }

    fun update(
        writeIntent: PersistedChatWriteIntent = PersistedChatWriteIntent.SyncSnapshot,
        transform: (PersistedChatState) -> PersistedChatState,
    ): PersistedChatState {
        val pending = synchronized(updateLock) {
            val updated = transform(_state.value)
            val pendingWrite = latestPending
            retainedCheckpoints = retainedCheckpoints.filterKeys { target ->
                val session = updated.sessions.firstOrNull { it.id == target.sessionId }
                session != null && session.messages.none { it.responseGroupId == target.responseGroupId }
            }
            localGeneration += 1
            _state.value = updated
            PendingPersistedChatState(
                generation = localGeneration,
                primaryState = updated,
                primaryWriteIntent = mergePrimaryWriteIntents(
                    pendingIntent = pendingWrite?.primaryWriteIntent,
                    writeIntent = writeIntent,
                    updated = updated,
                ),
                checkpoints = retainedCheckpoints,
            ).also {
                latestPending = it
            }
        }
        enqueue(pending)
        return checkNotNull(pending.primaryState)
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
        updated: PersistedChatState,
    ): PersistedChatWriteIntent = when {
        pendingIntent == null -> writeIntent
        writeIntent == PersistedChatWriteIntent.SelectSession &&
            pendingIntent != PersistedChatWriteIntent.SelectSession -> pendingIntent
        writeIntent == PersistedChatWriteIntent.SyncSnapshot &&
            updated.sessions.isEmpty() &&
            (pendingIntent == PersistedChatWriteIntent.DeleteSession ||
                pendingIntent == PersistedChatWriteIntent.ReplaceFromImport) -> pendingIntent
        else -> writeIntent
    }

    private data class PendingPersistedChatState(
        val generation: Long,
        val primaryState: PersistedChatState?,
        val primaryWriteIntent: PersistedChatWriteIntent?,
        val checkpoints: Map<AssistantResponseCheckpointTarget, AssistantResponseCheckpoint>,
    )

    private companion object {
        const val PersistRetryDelayMillis = 1_000L
    }
}