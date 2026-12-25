package com.zhousl.aether.data.pi

import com.zhousl.aether.data.PiExtensionLoadOptions
import com.zhousl.aether.data.AetherDiagnosticLogger
import com.zhousl.aether.data.DiagnosticRedactor
import com.zhousl.aether.data.classifyPiBridgeStderrLevel
import com.zhousl.aether.data.runCatchingCancellable
import com.zhousl.aether.data.runCatchingCancellable
import com.zhousl.aether.runtime.AlpineRuntime
import com.zhousl.aether.runtime.PiNodeRuntimeSetup
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

private const val PiBridgeAssetDirectory = "pi-bridge"
private const val PiBridgeGuestDirectory = "/root/.aether/pi-bridge"
private const val PiBridgeAssetPath = "$PiBridgeAssetDirectory/bridge.mjs"
private const val PiBridgeGuestPath = "$PiBridgeGuestDirectory/bridge.mjs"
private const val PiBridgeWorkerAssetPath = "$PiBridgeAssetDirectory/image-resize-worker.js"
private const val PiBridgeWorkerGuestPath = "$PiBridgeGuestDirectory/image-resize-worker.js"
private const val PiBridgeWasmAssetPath = "$PiBridgeAssetDirectory/photon_rs_bg.wasm"
private const val PiBridgeWasmGuestPath = "$PiBridgeGuestDirectory/photon_rs_bg.wasm"
private const val PiBridgeWorkingDirectory = "/root/.aether/pi-bridge"
private const val PiBridgeNodeMinVersion = PiNodeRuntimeSetup.minimumVersion
private const val PiBridgeVersion = "2.0.0-alpha.0"
private const val PiAiVersion = "1.11.0"
private const val PiAgentCoreVersion = "1.11.0"
private const val PiCodingAgentVersion = "1.11.0"
private const val PiBridgeRequestTimeoutMillis = 10 * 60 * 1000L
private const val PiBridgeOAuthTimeoutMillis = 15 * 60 * 1000L
private const val PiBridgePingTimeoutMillis = 15_000L
private const val CancelledRequestRetentionMillis = 5 * 60 * 1000L

private data class PendingPiBridgeRequest(
    val response: CompletableDeferred<PiBridgeFrame>,
    val processGeneration: Long,
    val eventChannel: Channel<PiBridgeFrame>? = null,
    val eventJob: Job? = null,
)

private data class ActivePiBridgeProcess(
    val process: Process,
    val writer: BufferedWriter,
    val generation: Long,
)

class PiKernelBridge(
    private val alpineRuntime: AlpineRuntime,
    private val diagnosticLogger: AetherDiagnosticLogger = AetherDiagnosticLogger.NoOp,
) {
    private val mutex = Mutex()
    private val pendingRequests = ConcurrentHashMap<String, PendingPiBridgeRequest>()
    private val cancelledRequestIds = ConcurrentHashMap<String, Long>()
    private val eventScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val processStateLock = Any()
    private val nextProcessGeneration = AtomicLong(0L)
    @Volatile
    private var activeProcess: ActivePiBridgeProcess? = null

    suspend fun ping(
        onSetupProgress: (PiCoreSetupUpdate) -> Unit = {},
    ): JSONObject =
        request(
            type = "ping",
            timeoutMillis = PiBridgePingTimeoutMillis,
            onSetupProgress = onSetupProgress,
        )

    suspend fun listProviders(startIfNeeded: Boolean = true): JSONObject =
        request(
            type = "list_providers",
            timeoutMillis = PiBridgePingTimeoutMillis,
            startIfNeeded = startIfNeeded,
        )

    suspend fun loginProvider(
        providerConfigId: String,
        providerId: String,
        authMethod: String,
        oauthFlow: String = "",
        onEvent: suspend (String, JSONObject) -> Unit,
    ): JSONObject =
        request(
            type = "login_provider",
            payload = JSONObject()
                .put("provider_config_id", providerConfigId)
                .put("provider_id", providerId)
                .put("auth_method", authMethod)
                .put("oauth_flow", oauthFlow),
            timeoutMillis = PiBridgeOAuthTimeoutMillis,
            onEvent = onEvent,
            abortOnCancellation = true,
        )

    suspend fun clearProviderCredential(providerConfigId: String): JSONObject =
        request(
            type = "clear_provider_credential",
            payload = JSONObject().put("provider_config_id", providerConfigId),
            timeoutMillis = PiBridgePingTimeoutMillis,
        )

    suspend fun submitAuthPrompt(
        promptId: String,
        value: String,
        cancelled: Boolean = false,
    ): JSONObject =
        request(
            type = "auth_prompt_result",
            payload = JSONObject()
                .put("prompt_id", promptId)
                .put("value", value)
                .put("cancelled", cancelled),
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
        )

    suspend fun completeOnce(
        payload: JSONObject,
        onEvent: (suspend (String, JSONObject) -> Unit)? = null,
    ): JSONObject =
        request(
            type = "complete_once",
            payload = payload,
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            onEvent = onEvent,
        )

    suspend fun runTurn(
        payload: JSONObject,
        onEvent: suspend (String, JSONObject) -> Unit,
    ): JSONObject =
        request(
            type = "run_turn",
            payload = payload,
            timeoutMillis = null,
            onEvent = onEvent,
        )

    suspend fun steer(
        sessionId: String,
        message: JSONObject,
    ): JSONObject =
        request(
            type = "steer",
            payload = JSONObject()
                .put("session_id", sessionId)
                .put("message", message),
            timeoutMillis = PiBridgePingTimeoutMillis,
        )

    suspend fun followUp(
        sessionId: String,
        message: JSONObject,
        onEvent: suspend (String, JSONObject) -> Unit,
    ): JSONObject =
        request(
            type = "follow_up",
            payload = JSONObject()
                .put("session_id", sessionId)
                .put("message", message),
            timeoutMillis = null,
            onEvent = onEvent,
        )

    suspend fun getSessionState(sessionId: String): JSONObject =
        request(
            type = "get_session_state",
            payload = JSONObject().put("session_id", sessionId),
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
        )

    suspend fun compactSession(
        sessionId: String,
        customInstructions: String = "",
        sessionPayload: JSONObject = JSONObject(),
    ): JSONObject = request(
        type = "compact_session",
        payload = sessionPayload.shallowCopy().apply {
            put("session_id", sessionId)
            if (customInstructions.isNotBlank()) put("custom_instructions", customInstructions)
        },
        timeoutMillis = null,
        abortOnCancellation = false,
    )

    suspend fun navigateSession(
        sessionId: String,
        entryId: String,
        reset: Boolean = false,
        summarize: Boolean = false,
        customInstructions: String = "",
        sessionPayload: JSONObject = JSONObject(),
    ): JSONObject = request(
        type = "navigate_session",
        payload = sessionPayload.shallowCopy().apply {
            put("session_id", sessionId)
            put("entry_id", entryId)
            put("reset", reset)
            put("summarize", summarize)
            if (customInstructions.isNotBlank()) put("custom_instructions", customInstructions)
        },
        timeoutMillis = null,
        abortOnCancellation = false,
    )

    suspend fun reloadSession(sessionId: String): JSONObject = request(
        type = "reload_session",
        payload = JSONObject().put("session_id", sessionId),
        timeoutMillis = PiBridgePingTimeoutMillis,
        abortOnCancellation = false,
    )

    suspend fun exportSessionJsonl(sessionId: String): JSONObject = request(
        type = "export_session_jsonl",
        payload = JSONObject().put("session_id", sessionId),
        timeoutMillis = PiBridgePingTimeoutMillis,
        abortOnCancellation = false,
    )

    suspend fun importSessionJsonl(sessionId: String, jsonl: String): JSONObject = request(
        type = "import_session_jsonl",
        payload = JSONObject().put("session_id", sessionId).put("jsonl", jsonl),
        timeoutMillis = PiBridgePingTimeoutMillis,
        abortOnCancellation = false,
    )

    suspend fun closeSession(
        sessionId: String,
        sessionFile: String = "",
        deleteFile: Boolean = false,
    ): JSONObject =
        request(
            type = "close_session",
            payload = JSONObject()
                .put("session_id", sessionId)
                .put("session_file", sessionFile)
                .put("delete_file", deleteFile),
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
            startIfNeeded = deleteFile,
        )

    suspend fun listExtensions(sessionId: String): JSONObject =
        request(
            type = "list_extensions",
            payload = JSONObject().put("session_id", sessionId),
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
        )

    suspend fun reloadExtensions(sessionId: String): JSONObject =
        request(
            type = "reload_extensions",
            payload = JSONObject().put("session_id", sessionId),
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            abortOnCancellation = false,
        )

    suspend fun invokeExtensionCommand(
        sessionId: String,
        command: String,
        args: String = "",
    ): JSONObject =
        request(
            type = "invoke_extension_command",
            payload = JSONObject()
                .put("session_id", sessionId)
                .put("command", command)
                .put("args", args),
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            abortOnCancellation = false,
        )

    suspend fun listExtensionPackages(): JSONObject =
        request(
            type = "list_extension_packages",
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            abortOnCancellation = false,
        )

    suspend fun listDiscoveredSkills(
        workspaceDirectory: String = alpineRuntime.workspaceRoot,
    ): JSONObject = request(
        type = "list_discovered_skills",
        payload = JSONObject()
            .put("workspace_directory", workspaceDirectory)
            .put("workspace_trusted", true),
        timeoutMillis = PiBridgeRequestTimeoutMillis,
        abortOnCancellation = false,
    )

    suspend fun installExtensionPackage(
        source: String,
        loadOptions: PiExtensionLoadOptions = PiExtensionLoadOptions(),
        onProgress: suspend (String) -> Unit = {},
    ): JSONObject =
        request(
            type = "install_extension_package",
            payload = extensionLoadOptionsPayload(loadOptions).put("source", source),
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            abortOnCancellation = false,
            onEvent = { event, payload ->
                if (event == "extension_package_progress") onProgress(payload.optString("phase"))
            },
        )

    suspend fun removeExtensionPackage(
        source: String,
        loadOptions: PiExtensionLoadOptions = PiExtensionLoadOptions(),
    ): JSONObject =
        request(
            type = "remove_extension_package",
            payload = extensionLoadOptionsPayload(loadOptions).put("source", source),
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            abortOnCancellation = false,
        )

    suspend fun updateExtensionPackage(
        source: String,
        loadOptions: PiExtensionLoadOptions = PiExtensionLoadOptions(),
        onProgress: suspend (String) -> Unit = {},
    ): JSONObject =
        request(
            type = "update_extension_package",
            payload = extensionLoadOptionsPayload(loadOptions).put("source", source),
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            abortOnCancellation = false,
            onEvent = { event, payload ->
                if (event == "extension_package_progress") onProgress(payload.optString("phase"))
            },
        )

    suspend fun reloadAllExtensions(
        loadOptions: PiExtensionLoadOptions = PiExtensionLoadOptions(),
        timeoutMillis: Long = PiBridgeRequestTimeoutMillis,
        onProgress: suspend (String) -> Unit = {},
    ): JSONObject =
        request(
            type = "reload_all_extensions",
            payload = extensionLoadOptionsPayload(loadOptions),
            timeoutMillis = timeoutMillis,
            abortOnCancellation = false,
            onEvent = { event, payload ->
                if (event == "extension_reload_progress") {
                    val phase = payload.optString("phase").trim()
                    if (phase.isNotEmpty()) onProgress(phase)
                }
            },
        )

    suspend fun reloadAetherExtensions(
        context: JSONObject,
        loadOptions: PiExtensionLoadOptions = PiExtensionLoadOptions(),
        onEvent: suspend (String, JSONObject) -> Unit,
    ): JSONObject =
        request(
            type = "reload_aether_extensions",
            payload = extensionLoadOptionsPayload(loadOptions).put("context", context),
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            onEvent = onEvent,
            abortOnCancellation = false,
        )

    suspend fun getAetherExtensions(
        context: JSONObject,
        loadOptions: PiExtensionLoadOptions = PiExtensionLoadOptions(),
        onEvent: suspend (String, JSONObject) -> Unit,
    ): JSONObject =
        request(
            type = "get_aether_extensions",
            payload = extensionLoadOptionsPayload(loadOptions).put("context", context),
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            onEvent = onEvent,
            abortOnCancellation = false,
        )

    suspend fun invokeAetherExtensionAction(
        extensionId: String,
        action: String,
        args: JSONObject,
        context: JSONObject,
        onEvent: suspend (String, JSONObject) -> Unit,
    ): JSONObject =
        request(
            type = "invoke_aether_extension_action",
            payload = JSONObject()
                .put("extension_id", extensionId)
                .put("action", action)
                .put("args", args)
                .put("context", context),
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            onEvent = onEvent,
            abortOnCancellation = false,
        )

    suspend fun dispatchAetherExtensionEvent(
        event: String,
        data: JSONObject,
        context: JSONObject,
        onEvent: suspend (String, JSONObject) -> Unit,
    ): JSONObject =
        request(
            type = "dispatch_aether_extension_event",
            payload = JSONObject()
                .put("event", event)
                .put("data", data)
                .put("context", context),
            timeoutMillis = PiBridgeRequestTimeoutMillis,
            onEvent = onEvent,
            abortOnCancellation = false,
        )

    suspend fun subscribeAetherExtensions(
        onEvent: suspend (String, JSONObject) -> Unit,
    ) {
        request(
            type = "subscribe_aether_extensions",
            timeoutMillis = null,
            onEvent = onEvent,
            abortOnCancellation = false,
        )
    }

    suspend fun sendAetherHostResult(
        callId: String,
        result: JSONObject = JSONObject(),
        error: String = "",
    ): JSONObject =
        request(
            type = "aether_host_result",
            payload = JSONObject()
                .put("call_id", callId)
                .put("ok", error.isBlank())
                .put("result", result)
                .put("error", error),
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
        )

    private fun extensionLoadOptionsPayload(
        loadOptions: PiExtensionLoadOptions,
    ): JSONObject = JSONObject().apply {
        put("disabled_extension_paths", org.json.JSONArray(loadOptions.disabledExtensionPaths.toList()))
        put("disabled_package_sources", org.json.JSONArray(loadOptions.disabledPackageSources.toList()))
    }

    suspend fun sendHostToolResult(payload: JSONObject) {
        request(
            type = "host_tool_result",
            payload = payload,
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
        )
    }

    suspend fun sendHostToolProgress(payload: JSONObject) {
        request(
            type = "host_tool_progress",
            payload = payload,
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
        )
    }

    suspend fun sendRuntimeOperationChunk(payload: JSONObject) {
        request(
            type = "runtime_op_chunk",
            payload = payload,
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
        )
    }

    suspend fun sendRuntimeOperationResult(payload: JSONObject) {
        request(
            type = "runtime_op_result",
            payload = payload,
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
        )
    }

    suspend fun sendRuntimeOperationCancel(payload: JSONObject) {
        request(
            type = "runtime_op_cancel",
            payload = payload,
            timeoutMillis = PiBridgePingTimeoutMillis,
            abortOnCancellation = false,
        )
    }

    suspend fun stop() = withContext(Dispatchers.IO) {
        mutex.withLock {
            eventScope.coroutineContext.cancelChildren()
            pendingRequests.values.forEach { pending ->
                pending.response.completeExceptionally(PiBridgeException("Pi bridge stopped."))
                pending.eventChannel?.close()
            }
            pendingRequests.clear()
            cancelledRequestIds.clear()
            val stoppedProcess = synchronized(processStateLock) {
                activeProcess.also { activeProcess = null }
            }
            runCatching { stoppedProcess?.writer?.close() }
            runCatching { stoppedProcess?.process?.destroy() }
        }
    }

    private suspend fun request(
        type: String,
        payload: JSONObject = JSONObject(),
        timeoutMillis: Long?,
        onEvent: (suspend (String, JSONObject) -> Unit)? = null,
        abortOnCancellation: Boolean = type == "run_turn" || type == "complete_once" || type == "follow_up",
        onSetupProgress: (PiCoreSetupUpdate) -> Unit = {},
        startIfNeeded: Boolean = true,
    ): JSONObject = withContext(Dispatchers.IO) {
        val id = nextRequestId(type)
        val startedAtMillis = System.currentTimeMillis()
        val response = CompletableDeferred<PiBridgeFrame>()
        val eventChannel = onEvent?.let { Channel<PiBridgeFrame>(Channel.UNLIMITED) }
        val eventJob = if (onEvent != null && eventChannel != null) {
            eventScope.launch {
                for (frame in eventChannel) {
                    if (frame.type == "event") {
                        try {
                            onEvent(frame.event, frame.payload)
                        } catch (throwable: Throwable) {
                            if (throwable is CancellationException) throw throwable
                            diagnosticLogger.exception(
                                category = "pi_bridge",
                                event = "event_handler_failed",
                                throwable = throwable,
                                details = mapOf(
                                    "request_id" to frame.id,
                                    "event" to frame.event,
                                ),
                            )
                            response.completeExceptionally(throwable)
                            break
                        }
                    } else {
                        response.complete(frame)
                        break
                    }
                }
            }
        } else {
            null
        }
        val diagnosticDetails = requestDiagnosticDetails(type, payload)
        val sessionId = payload.optString("session_id").ifBlank { null }
        try {
            alpineRuntime.refreshGuestResolvConf()
            val requestProcess = if (startIfNeeded) {
                ensureStartedLocked(onSetupProgress)
            } else {
                currentLiveProcess() ?: return@withContext JSONObject().put("closed", false)
            }
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "request_start",
                sessionId = sessionId,
                requestId = id,
                details = diagnosticDetails + mapOf(
                    "process_generation" to requestProcess.generation,
                    "timeout_millis" to timeoutMillis,
                ),
            )
            pendingRequests[id] = PendingPiBridgeRequest(
                response = response,
                processGeneration = requestProcess.generation,
                eventChannel = eventChannel,
                eventJob = eventJob,
            )
            onSetupProgress(PiCoreSetupUpdate(PiCoreSetupPhase.VerifyingBridge))
            val request = PiBridgeRequest(id = id, type = type, payload = payload)
            synchronized(requestProcess.writer) {
                request.writeJsonLine(requestProcess.writer)
                requestProcess.writer.flush()
            }
            val frame = if (timeoutMillis == null) {
                response.await()
            } else {
                withTimeout(timeoutMillis) { response.await() }
            }
            if (!frame.ok || frame.type == "error") {
                val error = frame.error
                throw PiBridgeException(
                    message = error?.message?.ifBlank { "Pi bridge request failed." }
                        ?: "Pi bridge request failed.",
                    code = error?.code?.ifBlank { "pi_bridge_error" } ?: "pi_bridge_error",
                )
            }
            val stopReason = frame.payload.optString("stop_reason").trim()
            val errorMessage = frame.payload.optString("error_message").trim()
            val hasPayloadError = stopReason == "error" || errorMessage.isNotBlank()
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "request_end",
                level = if (hasPayloadError) "warn" else "info",
                sessionId = sessionId,
                requestId = id,
                details = diagnosticDetails + buildMap {
                    put("duration_millis", System.currentTimeMillis() - startedAtMillis)
                    put("process_generation", requestProcess.generation)
                    if (stopReason.isNotBlank()) put("stop_reason", stopReason)
                    if (errorMessage.isNotBlank()) put("error_message", errorMessage)
                },
            )
            frame.payload
        } catch (cancellationException: CancellationException) {
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "request_cancelled",
                level = "warn",
                sessionId = sessionId,
                requestId = id,
                details = diagnosticDetails + mapOf(
                    "duration_millis" to (System.currentTimeMillis() - startedAtMillis),
                ),
            )
            if (abortOnCancellation) {
                markRequestCancelled(id)
                withContext(NonCancellable) {
                    runCatching {
                        request(
                            type = "abort",
                            payload = JSONObject()
                                .put("request_id", id)
                                .put("session_id", payload.optString("session_id")),
                            timeoutMillis = PiBridgePingTimeoutMillis,
                            abortOnCancellation = false,
                        )
                    }
                }
            }
            throw cancellationException
        } catch (throwable: Throwable) {
            diagnosticLogger.exception(
                category = "pi_bridge",
                event = "request_failed",
                throwable = throwable,
                sessionId = sessionId,
                requestId = id,
                details = diagnosticDetails + mapOf(
                    "duration_millis" to (System.currentTimeMillis() - startedAtMillis),
                ),
            )
            throw throwable
        } finally {
            pendingRequests.remove(id)
            eventChannel?.close()
            eventJob?.cancelAndJoin()
        }
    }

    private suspend fun ensureStartedLocked(
        onSetupProgress: (PiCoreSetupUpdate) -> Unit = {},
    ): ActivePiBridgeProcess {
        mutex.withLock {
            currentLiveProcess()?.let { return it }
            val staleProcess = synchronized(processStateLock) {
                activeProcess.also { activeProcess = null }
            }
            runCatching { staleProcess?.writer?.close() }
            runCatching { staleProcess?.process?.destroy() }

            diagnosticLogger.event(
                category = "pi_bridge",
                event = "ensure_node_available_start",
            )
            ensureNodeAvailable(onSetupProgress)
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "ensure_node_available_end",
            )
            onSetupProgress(PiCoreSetupUpdate(PiCoreSetupPhase.PreparingBridge))
            alpineRuntime.installAsset(
                assetPath = PiBridgeAssetPath,
                guestPath = PiBridgeGuestPath,
                executable = false,
            )
            alpineRuntime.installAsset(
                assetPath = PiBridgeWorkerAssetPath,
                guestPath = PiBridgeWorkerGuestPath,
                executable = false,
            )
            alpineRuntime.installAsset(
                assetPath = PiBridgeWasmAssetPath,
                guestPath = PiBridgeWasmGuestPath,
                executable = false,
            )
            alpineRuntime.installPreinstalledExtensions()
            onSetupProgress(PiCoreSetupUpdate(PiCoreSetupPhase.StartingBridge))
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "start_managed_process_begin",
                details = mapOf(
                    "command" to "node ${shellQuote(PiBridgeGuestPath)}",
                    "working_directory" to PiBridgeWorkingDirectory,
                ),
            )
            val started = alpineRuntime.startManagedProcess(
                command = "node ${shellQuote(PiBridgeGuestPath)}",
                workingDirectory = PiBridgeWorkingDirectory,
            )
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "start_managed_process_end",
                details = mapOf(
                    "process_alive" to started.isAlive,
                ),
            )
            val startedProcess = ActivePiBridgeProcess(
                process = started,
                writer = BufferedWriter(OutputStreamWriter(started.outputStream, Charsets.UTF_8)),
                generation = nextProcessGeneration.incrementAndGet(),
            )
            synchronized(processStateLock) {
                activeProcess = startedProcess
            }
            startStdoutReader(startedProcess)
            startStderrReader(startedProcess)
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "process_started",
                details = mapOf(
                    "guest_path" to PiBridgeGuestPath,
                    "bridge_version" to PiBridgeVersion,
                    "pi_ai_version" to PiAiVersion,
                    "pi_agent_core_version" to PiAgentCoreVersion,
                    "pi_coding_agent_version" to PiCodingAgentVersion,
                    "node_version" to (readNodeVersion() ?: "unknown"),
                    "process_generation" to startedProcess.generation,
                ),
            )
            return startedProcess
        }
    }

    private fun currentLiveProcess(): ActivePiBridgeProcess? =
        synchronized(processStateLock) {
            activeProcess?.takeIf { it.process.isAlive }
        }

    private suspend fun ensureNodeAvailable(
        onSetupProgress: (PiCoreSetupUpdate) -> Unit,
    ) {
        onSetupProgress(PiCoreSetupUpdate(PiCoreSetupPhase.CheckingAlpine))
        // Require explicit Alpine initialize; never download/install here.
        val setup = alpineRuntime.inspectSetup()
        diagnosticLogger.event(
            category = "pi_bridge",
            event = "alpine_setup_inspected",
            details = mapOf(
                "is_ready" to setup.isReady,
                "detail" to setup.detail,
            ),
        )
        if (!setup.isReady) {
            throw PiBridgeException(
                setup.detail.ifBlank {
                    "Initialize Alpine before starting the agent runtime."
                },
                code = "alpine_not_ready",
            )
        }
        onSetupProgress(PiCoreSetupUpdate(PiCoreSetupPhase.CheckingNode))
        val version = readNodeVersion()
        diagnosticLogger.event(
            category = "pi_bridge",
            event = "node_version_checked",
            details = mapOf(
                "version" to version.orEmpty(),
                "min_version" to PiBridgeNodeMinVersion,
            ),
        )
        if (version == null || compareSemver(version, PiBridgeNodeMinVersion) < 0 ||
            !alpineRuntime.isPackageProfileInstalled("node")
        ) {
            onSetupProgress(PiCoreSetupUpdate(PiCoreSetupPhase.InstallingNode))
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "node_profile_install_start",
                level = "warn",
                details = mapOf(
                    "current_version" to version.orEmpty(),
                    "required_version" to PiBridgeNodeMinVersion,
                ),
            )
            val installState = alpineRuntime.installPackageProfile("node") { progress ->
                onSetupProgress(
                    PiCoreSetupUpdate(
                        phase = PiCoreSetupPhase.InstallingNode,
                        activity = PiCoreSetupActivity.Downloading,
                        bytesPerSecond = progress.bytesPerSecond,
                        output = progress.output,
                    )
                )
            }
            if (!installState.isReady) {
                throw PiBridgeException(
                    installState.detail.ifBlank { "Failed to install Node.js inside Alpine." },
                    code = "node_install_failed",
                )
            }
            val installedVersion = readNodeVersion(required = true)
            if (installedVersion == null || compareSemver(installedVersion, PiBridgeNodeMinVersion) < 0) {
                throw PiBridgeException(
                    "Pi bridge requires Alpine node >= $PiBridgeNodeMinVersion, found ${installedVersion ?: "none"}.",
                    code = "node_version_too_old",
                )
            }
        }

        if (!alpineRuntime.isPackageProfileInstalled("git_search")) {
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "git_search_install_start",
                level = "warn",
            )
            val installState = alpineRuntime.installPackageProfile("git_search") { progress ->
                onSetupProgress(
                    PiCoreSetupUpdate(
                        phase = PiCoreSetupPhase.InstallingNode,
                        activity = PiCoreSetupActivity.Downloading,
                        bytesPerSecond = progress.bytesPerSecond,
                        output = progress.output,
                    )
                )
            }
            if (!installState.isReady) {
                throw PiBridgeException(
                    installState.detail.ifBlank { "Failed to install Pi search tools inside Alpine." },
                    code = "pi_search_tools_install_failed",
                )
            }
        }
    }

    private suspend fun readNodeVersion(required: Boolean = false): String? {
        val raw = JSONObject(
            alpineRuntime.executeCommand(
                command = "node --version",
                workingDirectory = alpineRuntime.homeDirectory,
                awaitTimeoutMillis = 30_000L,
            )
        )
        if (!raw.optBoolean("ok")) {
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "node_version_check_failed",
                level = "warn",
                details = mapOf(
                    "exit_code" to raw.optInt("exit_code", -1),
                    "stderr" to DiagnosticRedactor.sanitizeString(raw.optString("stderr").takeLast(2_000)),
                    "error" to raw.optString("errmsg"),
                ),
            )
            if (required) {
                val detail = raw.optString("errmsg").ifBlank { raw.optString("stderr") }
                throw PiBridgeException(
                    "Unable to execute Alpine Node.js (exit ${raw.optInt("exit_code", -1)}). " +
                        detail.trim().takeLast(2_000),
                    code = "node_execution_failed",
                )
            }
            return null
        }
        return raw.optString("stdout")
            .lineSequence()
            .firstOrNull { it.trim().isNotBlank() }
            ?.trim()
            ?.removePrefix("v")
    }

    private fun startStdoutReader(startedProcess: ActivePiBridgeProcess) {
        Thread(
            {
                diagnosticLogger.event(
                    category = "pi_bridge",
                    event = "stdout_reader_started",
                    details = mapOf("process_generation" to startedProcess.generation),
                )
                val parser = PiJsonlParser(
                    onFrame = { frame ->
                        handleFrameFromReader(frame, startedProcess.generation)
                    },
                    onInvalidLine = { line, throwable ->
                        diagnosticLogger.exception(
                            category = "pi_bridge",
                            event = "invalid_stdout_json",
                            throwable = throwable,
                            details = mapOf(
                                "line" to DiagnosticRedactor.sanitizeString(line.take(700)),
                            ),
                        )
                    },
                )
                runCatching {
                    BufferedReader(
                        InputStreamReader(startedProcess.process.inputStream, Charsets.UTF_8)
                    ).useLines { lines ->
                        lines.forEach { line -> parser.accept(line + "\n") }
                    }
                    parser.flush()
                }.onFailure { throwable ->
                    diagnosticLogger.exception(
                        category = "pi_bridge",
                        event = "stdout_reader_failed",
                        throwable = throwable,
                        details = mapOf("process_generation" to startedProcess.generation),
                    )
                }
                val exitCode = runCatching { startedProcess.process.exitValue() }.getOrNull()
                diagnosticLogger.event(
                    category = "pi_bridge",
                    event = "stdout_reader_exiting",
                    level = "warn",
                    details = buildMap {
                        put("process_generation", startedProcess.generation)
                        put("process_alive", startedProcess.process.isAlive)
                        if (exitCode != null) put("exit_code", exitCode)
                    },
                )
                eventScope.launch {
                    failPendingRequests(
                        exitedProcess = startedProcess,
                        message = "Pi bridge process exited.",
                    )
                }
            },
            "aether-pi-bridge-stdout-${startedProcess.generation}",
        ).apply {
            isDaemon = true
            start()
        }
    }

    private fun startStderrReader(startedProcess: ActivePiBridgeProcess) {
        Thread(
            {
                runCatching {
                    BufferedReader(
                        InputStreamReader(startedProcess.process.errorStream, Charsets.UTF_8)
                    ).useLines { lines ->
                        lines.forEach { line ->
                            if (line.isBlank()) return@forEach
                            diagnosticLogger.event(
                                category = "pi_bridge",
                                event = "stderr",
                                level = classifyPiBridgeStderrLevel(line),
                                details = mapOf(
                                    "line" to DiagnosticRedactor.sanitizeString(line),
                                    "process_generation" to startedProcess.generation,
                                ),
                            )
                        }
                    }
                }
            },
            "aether-pi-bridge-stderr-${startedProcess.generation}",
        ).apply {
            isDaemon = true
            start()
        }
    }

    private fun handleFrameFromReader(
        frame: PiBridgeFrame,
        processGeneration: Long,
    ) {
        if (frame.type == "event") {
            logBridgeEventFrame(frame, processGeneration)
            if (frame.event == "assistant_retry") {
                eventScope.launch {
                    runCatchingCancellable { alpineRuntime.refreshGuestResolvConf() }
                }
            }
        }
        val pending = pendingRequests[frame.id]
        if (pending != null && pending.processGeneration != processGeneration) {
            diagnosticLogger.event(
                category = "pi_bridge",
                event = "frame_generation_mismatch",
                level = "warn",
                requestId = frame.id,
                details = mapOf(
                    "frame_generation" to processGeneration,
                    "request_generation" to pending.processGeneration,
                ),
            )
            return
        }
        when {
            pending != null && pending.eventChannel != null -> {
                if (pending.eventChannel.trySend(frame).isFailure) {
                    diagnosticLogger.event(
                        category = "pi_bridge",
                        event = "event_channel_send_failed",
                        level = "warn",
                        requestId = frame.id,
                        details = mapOf(
                            "frame_type" to frame.type,
                            "frame_event" to frame.event,
                        ),
                    )
                    pending.response.completeExceptionally(
                        PiBridgeException("Pi bridge event queue was closed.", code = "event_queue_closed")
                    )
                }
            }

            pending != null && (frame.type == "response" || frame.type == "error") ->
                pending.response.complete(frame)

            pending != null && frame.type == "event" -> Unit

            pending == null && isRecentlyCancelledRequest(frame.id) -> Unit

            else -> diagnosticLogger.event(
                category = "pi_bridge",
                event = "unknown_frame",
                level = "warn",
                details = mapOf(
                    "frame_type" to frame.type,
                    "request_id" to frame.id,
                ),
            )
        }
    }

    private fun markRequestCancelled(requestId: String) {
        val now = System.currentTimeMillis()
        cancelledRequestIds[requestId] = now
        cancelledRequestIds.forEach { (candidateId, cancelledAt) ->
            if (now - cancelledAt > CancelledRequestRetentionMillis) {
                cancelledRequestIds.remove(candidateId, cancelledAt)
            }
        }
    }

    private fun isRecentlyCancelledRequest(requestId: String): Boolean {
        val cancelledAt = cancelledRequestIds[requestId] ?: return false
        if (System.currentTimeMillis() - cancelledAt <= CancelledRequestRetentionMillis) {
            return true
        }
        cancelledRequestIds.remove(requestId, cancelledAt)
        return false
    }

    private suspend fun failPendingRequests(
        exitedProcess: ActivePiBridgeProcess,
        message: String,
    ) {
        diagnosticLogger.event(
            category = "pi_bridge",
            event = "fail_pending_requests_start",
            level = "warn",
            details = mapOf(
                "message" to message,
                "exited_process_generation" to exitedProcess.generation,
                "pending_count" to pendingRequests.size,
            ),
        )
        mutex.withLock {
            val isCurrentProcess = synchronized(processStateLock) {
                activeProcess?.process === exitedProcess.process
            }
            if (!isCurrentProcess) {
                diagnosticLogger.event(
                    category = "pi_bridge",
                    event = "fail_pending_requests_skip",
                    level = "warn",
                    details = mapOf(
                        "reason" to "not_current_process",
                        "exited_process_generation" to exitedProcess.generation,
                    ),
                )
                return
            }
            pendingRequests.forEach { (requestId, pending) ->
                if (pending.processGeneration != exitedProcess.generation) return@forEach
                if (!pendingRequests.remove(requestId, pending)) return@forEach
                pending.response.completeExceptionally(PiBridgeException(message, code = "bridge_exited"))
                pending.eventChannel?.close()
            }
            synchronized(processStateLock) {
                activeProcess = null
            }
        }
    }

    private fun logBridgeEventFrame(
        frame: PiBridgeFrame,
        processGeneration: Long,
    ) {
        val payload = frame.payload
        val sessionId = payload.optString("session_id").ifBlank { null }
        when (frame.event) {
            "assistant_retry" -> diagnosticLogger.event(
                category = "pi_bridge",
                event = "assistant_retry",
                level = "warn",
                sessionId = sessionId,
                requestId = frame.id,
                details = mapOf(
                    "attempt" to payload.optInt("attempt"),
                    "max_attempts" to payload.optInt("max_attempts"),
                    "delay_ms" to payload.optLong("delay_ms"),
                    "error_message" to payload.optString("error_message"),
                    "process_generation" to processGeneration,
                ),
            )

            "assistant_error" -> diagnosticLogger.event(
                category = "pi_bridge",
                event = "assistant_error",
                level = "error",
                sessionId = sessionId,
                requestId = frame.id,
                details = mapOf(
                    "provider" to payload.optString("provider"),
                    "model" to payload.optString("model"),
                    "stop_reason" to payload.optString("stop_reason"),
                    "error_message" to payload.optString("error_message"),
                    "process_generation" to processGeneration,
                ),
            )

            "tool_call_start" -> diagnosticLogger.event(
                category = "pi_bridge",
                event = "tool_call_start",
                sessionId = sessionId,
                requestId = frame.id,
                details = mapOf(
                    "tool_call_id" to payload.optString("id"),
                    "tool_name" to payload.optString("name"),
                ),
            )

            "tool_call_end" -> {
                val isError = payload.optBoolean("is_error", false)
                diagnosticLogger.event(
                    category = "pi_bridge",
                    event = "tool_call_end",
                    level = if (isError) "warn" else "info",
                    sessionId = sessionId,
                    requestId = frame.id,
                    details = mapOf(
                        "tool_call_id" to payload.optString("id"),
                        "tool_name" to payload.optString("name"),
                        "is_error" to isError,
                    ),
                )
            }

            "compaction_start" -> diagnosticLogger.event(
                category = "pi_bridge",
                event = "compaction_start",
                sessionId = sessionId,
                requestId = frame.id,
                details = mapOf("reason" to payload.optString("reason")),
            )

            "compaction_end" -> {
                val aborted = payload.optBoolean("aborted", false)
                val errorMessage = payload.optString("error_message")
                diagnosticLogger.event(
                    category = "pi_bridge",
                    event = "compaction_end",
                    level = if (aborted || errorMessage.isNotBlank()) "warn" else "info",
                    sessionId = sessionId,
                    requestId = frame.id,
                    details = mapOf(
                        "reason" to payload.optString("reason"),
                        "aborted" to aborted,
                        "will_retry" to payload.optBoolean("will_retry", false),
                        "error_message" to errorMessage,
                    ),
                )
            }

            "extension_error" -> diagnosticLogger.event(
                category = "pi_bridge",
                event = "extension_error",
                level = "warn",
                sessionId = sessionId,
                requestId = frame.id,
                details = mapOf(
                    "extension_path" to payload.optString("extension_path"),
                    "event" to payload.optString("event"),
                    "error" to payload.optString("error"),
                ),
            )
        }
    }

    private fun nextRequestId(type: String): String =
        "${type}-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(8)}"

    private fun requestDiagnosticDetails(
        type: String,
        payload: JSONObject,
    ): Map<String, Any?> {
        val modelConfig = payload.optJSONObject("model_config")
        val baseUrl = modelConfig?.optString("base_url").orEmpty()
        return mapOf(
            "request_type" to type,
            "session_id" to payload.optString("session_id"),
            "provider" to modelConfig?.optString("pi_provider_id").orEmpty(),
            "model" to modelConfig?.optString("model_id").orEmpty(),
            "base_url" to if (baseUrl.isNotBlank()) DiagnosticRedactor.sanitizedBaseUrl(baseUrl) else "",
        ).filterValues(String::isNotBlank)
    }
}

private fun shellQuote(value: String): String =
    "'" + value.replace("'", "'\"'\"'") + "'"

private fun compareSemver(left: String, right: String): Int {
    val leftParts = left.split('.', '-').mapNotNull { it.toIntOrNull() }
    val rightParts = right.split('.', '-').mapNotNull { it.toIntOrNull() }
    val maxSize = maxOf(leftParts.size, rightParts.size, 3)
    for (index in 0 until maxSize) {
        val leftValue = leftParts.getOrNull(index) ?: 0
        val rightValue = rightParts.getOrNull(index) ?: 0
        if (leftValue != rightValue) return leftValue.compareTo(rightValue)
    }
    return 0
}
