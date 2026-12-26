package com.zhousl.aether.ui

import android.app.Application
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.view.Surface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zhousl.aether.BuildConfig
import com.zhousl.aether.R
import com.zhousl.aether.aetherRuntime
import com.zhousl.aether.data.ActiveSkillContext
import com.zhousl.aether.data.AetherAnalytics
import com.zhousl.aether.data.AetherModOperationDecision
import com.zhousl.aether.data.AetherModServiceMethod
import com.zhousl.aether.data.AppUpdateManager
import com.zhousl.aether.data.AutomaticModelPurpose
import com.zhousl.aether.phoneuse.PhoneUseAccessibilityService
import com.zhousl.aether.data.PhoneUsePermissionRequestPolicy
import com.zhousl.aether.data.phoneUseSelectionAfterMenuClick
import com.zhousl.aether.data.PhoneUseInputStrategy
import com.zhousl.aether.data.PhoneUseOutputStrategy
import com.zhousl.aether.data.phoneUseAuthorizationMethod
import com.zhousl.aether.data.AgentModeDisplayOrientation
import com.zhousl.aether.data.AgentModeAuthorizationMethod
import com.zhousl.aether.data.AgentWorkspaceMode
import com.zhousl.aether.data.AlpineEnvironmentVariable
import com.zhousl.aether.data.AppLanguage
import com.zhousl.aether.data.AppSettings
import com.zhousl.aether.data.normalizeReasoningEffort
import com.zhousl.aether.data.AppThemeMode
import com.zhousl.aether.data.CurrentOnboardingVersion
import com.zhousl.aether.data.DiagnosticRedactor
import com.zhousl.aether.data.InstalledSkill
import com.zhousl.aether.data.InstalledPiExtension
import com.zhousl.aether.data.PiExtensionInstallKind
import com.zhousl.aether.data.PiExtensionCatalogEntry
import com.zhousl.aether.data.writeExportDocument
import com.zhousl.aether.data.PiDiscoveredSkillSource
import com.zhousl.aether.data.ProviderModelCatalogClient
import com.zhousl.aether.data.PublicCatalogThinkingResult
import com.zhousl.aether.data.thinkingCatalogKey
import com.zhousl.aether.data.LlmProviderConfig
import com.zhousl.aether.data.LlmTokenUsage
import com.zhousl.aether.data.ModelCatalogClient
import com.zhousl.aether.data.LocalRuntimeId
import com.zhousl.aether.data.ProviderModelOption
import com.zhousl.aether.data.PersistedChatState
import com.zhousl.aether.data.PersistedChatWriteIntent
import com.zhousl.aether.data.withModelOption
import com.zhousl.aether.data.availableModelOptions
import com.zhousl.aether.data.McpServerConfig
import com.zhousl.aether.data.normalizeLlmInactivityReconnectTimeoutSeconds
import com.zhousl.aether.data.normalizeLlmUserAgent
import com.zhousl.aether.data.normalizeOldCommandHistoryRetentionHours
import com.zhousl.aether.data.OnboardingStarterPrompt
import com.zhousl.aether.data.PackageProfileState
import com.zhousl.aether.data.RootSetupIssue
import com.zhousl.aether.data.RootSetupState
import com.zhousl.aether.data.ScheduledTask
import com.zhousl.aether.data.ScheduledTaskCreator
import com.zhousl.aether.data.ScheduledTaskSchedule
import com.zhousl.aether.data.TermuxEnvironmentVariable
import com.zhousl.aether.data.normalizeTermuxEnvironmentVariables
import com.zhousl.aether.data.normalizeAlpineEnvironmentVariables
import com.zhousl.aether.data.SessionFollowUpMode
import com.zhousl.aether.data.SessionExecutionState
import com.zhousl.aether.data.SessionTurnEvent
import com.zhousl.aether.data.SessionTurnOutcome
import com.zhousl.aether.data.SessionTurnRequest
import com.zhousl.aether.data.parseChatSessions
import com.zhousl.aether.data.parseCustomHeaders
import com.zhousl.aether.data.parseProviderConfigs
import com.zhousl.aether.data.serializeProviderConfigs
import com.zhousl.aether.data.toJson
import com.zhousl.aether.data.toJsonArray
import com.zhousl.aether.data.withExplicitDefaultChatModel
import com.zhousl.aether.data.LlmMessage
import com.zhousl.aether.data.LlmTextPart
import com.zhousl.aether.data.ProviderAuthMethod
import com.zhousl.aether.data.pi.PiCompletionClient
import com.zhousl.aether.data.pi.PiKernelBridge
import com.zhousl.aether.data.pi.PiModelConfig
import com.zhousl.aether.data.pi.PiCoreSetupActivity
import com.zhousl.aether.data.pi.PiCoreSetupPhase
import com.zhousl.aether.data.pi.PiCoreSetupState
import com.zhousl.aether.data.pi.PiCoreSetupUpdate
import com.zhousl.aether.data.pi.PiProviderAuthState
import com.zhousl.aether.data.pi.toProviderPayloadJson
import com.zhousl.aether.data.pi.toPiOAuthPrompt
import com.zhousl.aether.data.pi.toPiProviderEnvironmentVariables
import com.zhousl.aether.data.pi.toPiModelConfig
import com.zhousl.aether.data.isProviderSetupValid
import com.zhousl.aether.data.isNightlyUpdateNewer
import com.zhousl.aether.data.isVersionNewer
import com.zhousl.aether.data.isOnboardingComplete
import com.zhousl.aether.data.shouldMarkOnboardingCompleted
import com.zhousl.aether.data.shouldLaunchOnboarding
import com.zhousl.aether.data.shouldRevealFollowUpTourCard
import com.zhousl.aether.data.resolveDefaultChatModelKey
import com.zhousl.aether.data.runCatchingPreservingCancellation
import com.zhousl.aether.data.resolveDefaultCompactingModelSettings
import com.zhousl.aether.data.resolveDefaultSessionTitleModelKey
import com.zhousl.aether.data.resolveDefaultTitleModelKey
import com.zhousl.aether.data.lowestAvailableReasoningEffort
import com.zhousl.aether.data.resolveAutomaticModelKey
import com.zhousl.aether.data.resolveModelSettings
import com.zhousl.aether.data.resolveStoredOrAutomaticModelKey
import com.zhousl.aether.termux.TermuxSetupIssue
import com.zhousl.aether.termux.TermuxSetupState
import com.zhousl.aether.runtime.AlpineSetupProgress
import com.zhousl.aether.runtime.AlpineTerminalLaunchSpec
import com.zhousl.aether.runtime.AlpineSetupActivity
import com.zhousl.aether.runtime.LocalRuntimeIssue
import com.zhousl.aether.runtime.LocalRuntimeSetupState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.Base64
import java.util.Locale
import java.util.UUID

internal suspend fun AetherViewModel.runDataExport(operation: suspend () -> Boolean): Boolean = try {
        withContext(Dispatchers.IO) { operation() }
    } catch (failure: CancellationException) {
        throw failure
    } catch (failure: Exception) {
        diagnosticLogger.event(
            category = "export",
            event = "data_export_failed",
            details = mapOf("error" to failure.userFacingMessage()),
        )
        false
    }

internal fun AetherViewModel.writeTextToUri(
        uri: Uri,
        text: String,
    ): Boolean = writeExportDocument(text) { mode ->
        getApplication<Application>().contentResolver.openOutputStream(uri, mode)
    }

internal fun AetherViewModel.readTextFromUri(uri: Uri): String =
        getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        } ?: error("Unable to read the selected file.")

internal fun AetherViewModel.buildDiagnosticLogText(snapshot: AetherUiState): String = buildString {
        val logcat = readLogcatDump()
        val diagnosticEvents = diagnosticLogger.readEventsText()
        val lastCrash = diagnosticLogger.readLastCrashText()
        val networkSummary = runCatchingPreservingCancellation { runtime.alpineRuntime.currentNetworkDiagnosticSummary() }
            .getOrElse { JSONObject().put("error", it.message.orEmpty()) }
        appendLine("Aether diagnostic log")
        appendLine("platform=android")
        appendLine("osVersion=Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("device=${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("generatedAtMillis=${System.currentTimeMillis()}")
        appendLine("versionName=${BuildConfig.VERSION_NAME}")
        appendLine("versionCode=${BuildConfig.VERSION_CODE}")
        appendLine("debug=${BuildConfig.DEBUG}")
        appendLine("screen=${snapshot.currentScreen}")
        appendLine("currentSessionId=${snapshot.currentSessionId}")
        appendLine("sessionCount=${snapshot.sessions.size}")
        appendLine("runningSessionCount=${snapshot.sessionExecutionStates.values.count { it.isRunning }}")
        appendLine("piProviderId=${snapshot.settings.piProviderId}")
        appendLine("providerConfigCount=${snapshot.providerConfigs.size}")
        appendLine("skillCount=${snapshot.installedSkills.size}")
        appendLine("mcpServerCount=${snapshot.mcpServers.size}")
        appendLine("termuxReady=${snapshot.termuxSetupState.isReady}")
        appendLine("rootReady=${snapshot.rootSetupState.isReady}")
        appendLine("agentModeAuthorized=${snapshot.agentModeAuthorizationState.isReady}")
        appendLine()
        appendLine("networkSummary:")
        appendLine(networkSummary.toString(2))
        appendLine()
        appendLine("settingsSummary:")
        appendLine(buildSettingsDiagnosticSummary(snapshot).toString(2))
        appendLine()
        appendLine("providerConfigsSummary:")
        appendLine(buildProviderConfigsDiagnosticSummary(snapshot).toString(2))
        appendLine()
        appendLine("mcpServersSummary:")
        appendLine(buildMcpServersDiagnosticSummary(snapshot).toString(2))
        appendLine()
        appendLine("sessionsSummary:")
        appendLine(buildSessionsDiagnosticSummary(snapshot).toString(2))
        appendLine()
        appendLine("lastCrash:")
        appendLine(lastCrash.ifBlank { "No crash breadcrumb recorded." })
        appendLine()
        appendLine("diagnosticEventsJsonl:")
        appendLine(diagnosticEvents.ifBlank { "No diagnostic events recorded." })
        appendLine()
        appendLine("logcatReadStatus:")
        appendLine(logcat.toJson().toString(2))
        appendLine()
        appendLine("logcat:")
        append(logcat.output.ifBlank { logcat.message.ifBlank { "No logcat output." } })
    }

internal fun AetherViewModel.buildSettingsDiagnosticSummary(snapshot: AetherUiState): JSONObject =
        JSONObject().apply {
            put("piProviderId", snapshot.settings.piProviderId)
            put("modelId", snapshot.settings.modelId)
            put("baseUrl", DiagnosticRedactor.sanitizedBaseUrl(snapshot.settings.baseUrl))
            put("defaultChatModelKey", snapshot.settings.defaultChatModelKey)
            put("defaultTitleModelKey", snapshot.settings.defaultTitleModelKey)
            put("defaultSummarizingModelKey", snapshot.settings.defaultSummarizingModelKey)
            put("defaultNamingModelKey", snapshot.settings.defaultNamingModelKey)
            put("llmInactivityReconnectTimeoutSeconds", snapshot.settings.llmInactivityReconnectTimeoutSeconds)
            put("keepTasksRunningInBackground", snapshot.settings.keepTasksRunningInBackground)
            put("notifyOnTaskCompletion", snapshot.settings.notifyOnTaskCompletion)
            put("termuxSetupCompleted", snapshot.settings.termuxSetupCompleted)
            put("termuxSetupNoticeDismissed", snapshot.settings.termuxSetupNoticeDismissed)
            put("privacyPolicyAccepted", snapshot.settings.privacyPolicyAccepted)
            put("termux", JSONObject().apply {
                put("issue", snapshot.termuxSetupState.issue.name)
                put("isReady", snapshot.termuxSetupState.isReady)
                put("detail", snapshot.termuxSetupState.detail)
                put("previouslyConfigured", snapshot.termuxSetupState.previouslyConfigured)
            })
            put("root", JSONObject().apply {
                put("issue", snapshot.rootSetupState.issue.name)
                put("isReady", snapshot.rootSetupState.isReady)
                put("detail", snapshot.rootSetupState.detail)
                put("rootAvailable", snapshot.rootSetupState.rootAvailable)
                put("lastUpdatedMillis", snapshot.rootSetupState.lastUpdatedMillis)
            })
            put("agentMode", JSONObject().apply {
                put("authorizationEnabled", snapshot.settings.agentModeAuthorizationEnabled)
                put("authorizationMethod", snapshot.settings.agentModeAuthorizationMethod.storageValue)
                put("authorizationIssue", snapshot.agentModeAuthorizationState.issue.name)
                put("authorizationReady", snapshot.agentModeAuthorizationState.isReady)
                put("authorizationDetail", snapshot.agentModeAuthorizationState.detail)
                put("displayActive", snapshot.agentModeDisplayState.isActive)
                put("displayId", snapshot.agentModeDisplayState.displayId ?: JSONObject.NULL)
                put("displayStatus", snapshot.agentModeDisplayState.status)
                put("livePreviewActive", snapshot.agentModeDisplayState.isLivePreviewActive)
                put("lastUpdatedMillis", snapshot.agentModeDisplayState.lastUpdatedMillis)
            })
        }

internal fun AetherViewModel.buildProviderConfigsDiagnosticSummary(snapshot: AetherUiState): JSONArray =
        JSONArray().apply {
            snapshot.providerConfigs.forEach { config ->
                put(
                    JSONObject().apply {
                        put("id", config.id)
                        put("name", config.name)
                        put("piProviderId", config.piProviderId)
                        put("authMethod", config.authMethod.storageValue)
                        put("baseUrl", DiagnosticRedactor.sanitizedBaseUrl(config.baseUrl))
                        put("modelId", config.modelId)
                        put("compatibilityMode", config.compatibilityMode)
                        if (config.serviceTier.isNotBlank()) put("serviceTier", config.serviceTier)
                        put("cachedModelCount", config.cachedModels.size)
                        put("enabledModelCount", config.enabledModelIds.size)
                        put("isEnabled", config.isEnabled)
                    }
                )
            }
        }

internal fun AetherViewModel.buildMcpServersDiagnosticSummary(snapshot: AetherUiState): JSONArray =
        JSONArray().apply {
            snapshot.mcpServers.forEach { server ->
                put(
                    JSONObject().apply {
                        put("id", server.id)
                        put("displayName", server.displayName)
                        put("isEnabled", server.isEnabled)
                        put("transportType", server.transport.transportType.storageValue)
                        put("connectTimeoutMillis", server.connectTimeoutMillis)
                        put("requestTimeoutMillis", server.requestTimeoutMillis)
                        when (val transport = server.transport) {
                            is com.zhousl.aether.data.McpTransportConfig.StdIo -> {
                                put("commandSummary", transport.command.lineSequence().firstOrNull().orEmpty().take(160))
                                put("argumentCount", transport.arguments.size)
                                put("workingDirectory", transport.workingDirectory)
                                put("environmentKeyCount", transport.environment.size)
                            }

                            is com.zhousl.aether.data.McpTransportConfig.StreamableHttp -> {
                                put("url", DiagnosticRedactor.sanitizedBaseUrl(transport.url))
                                put("headerKeyCount", transport.headers.size)
                            }
                        }
                    }
                )
            }
        }

internal fun AetherViewModel.buildSessionsDiagnosticSummary(snapshot: AetherUiState): JSONObject =
        JSONObject().apply {
            put("currentSessionId", snapshot.currentSessionId)
            put("sessionCount", snapshot.sessions.size)
            put(
                "runningSessions",
                JSONArray().apply {
                    snapshot.sessionExecutionStates.values
                        .filter { it.isRunning }
                        .forEach { state ->
                            put(
                                JSONObject().apply {
                                    put("sessionId", state.sessionId)
                                    put("pendingToolCount", state.pendingToolInvocations.size)
                                    put("pendingInputCount", state.pendingInputs.size)
                                    put("activeTurnStartedAtMillis", state.activeTurnStartedAtMillis ?: JSONObject.NULL)
                                    put("pendingStatusText", state.pendingStatusText)
                                    put("pendingStatusDetail", state.pendingStatusDetail)
                                }
                            )
                        }
                },
            )
            put(
                "recentSessions",
                JSONArray().apply {
                    snapshot.sessions
                        .sortedByDescending { session -> session.lastMessageAtMillis ?: 0L }
                        .take(12)
                        .forEach { session ->
                            put(
                                JSONObject().apply {
                                    put("id", session.id)
                                    put("title", session.title)
                                    put("messageCount", session.messageCount)
                                    put("lastMessageAtMillis", session.lastMessageAtMillis ?: 0L)
                                    put("selectedModelKey", session.selectedModelKey)
                                    put("selectedSkillCount", session.selectedSkillIds.size)
                                    put("activeMcpServerCount", session.activeMcpServerIds.size)
                                    put("agentModeEnabled", session.agentModeEnabled)
                                }
                            )
                        }
                },
            )
        }

internal fun AetherViewModel.readLogcatDump(): AetherViewModel.LogcatDump {
        val pid = android.os.Process.myPid().toString()
        val commands = listOf(
            listOf("logcat", "-d", "-v", "threadtime", "-t", "4000", "--pid", pid),
            listOf("logcat", "-d", "-v", "threadtime", "-t", "8000"),
        )

        commands.forEach { command ->
            val dump = runCatchingPreservingCancellation { runLogcatCommand(command) }.getOrElse { throwable ->
                AetherViewModel.LogcatDump(
                    command = command,
                    success = false,
                    exitCode = null,
                    output = "",
                    message = throwable.message ?: "Unable to run logcat command.",
                )
            }
            if (dump.success && dump.output.isNotBlank()) {
                return dump
            }
        }

        return AetherViewModel.LogcatDump(
            command = emptyList(),
            success = false,
            exitCode = null,
            output = "",
            message = "Unable to read logcat output.",
        )
    }

internal fun AetherViewModel.runLogcatCommand(command: List<String>): AetherViewModel.LogcatDump {
        val process = ProcessBuilder(command)
            .redirectErrorStream(true)
            .start()
        val executor = Executors.newSingleThreadExecutor()
        val outputFuture = executor.submit<String> {
            process.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                reader.readText()
            }
        }
        return try {
            if (!process.waitFor(LogcatReadTimeoutSeconds, TimeUnit.SECONDS)) {
                process.destroy()
                AetherViewModel.LogcatDump(
                    command = command,
                    success = false,
                    exitCode = null,
                    output = runCatchingPreservingCancellation { outputFuture.get(500, TimeUnit.MILLISECONDS) }.getOrDefault(""),
                    message = "Logcat command timed out.",
                )
            } else {
                val output = outputFuture.get(1, TimeUnit.SECONDS)
                val exitCode = process.exitValue()
                AetherViewModel.LogcatDump(
                    command = command,
                    success = exitCode == 0 && output.isNotBlank(),
                    exitCode = exitCode,
                    output = output,
                    message = when {
                        exitCode != 0 -> "Logcat command exited with code $exitCode."
                        output.isBlank() -> "Logcat command returned no output."
                        else -> ""
                    },
                )
            }
        } finally {
            executor.shutdownNow()
        }
    }

internal suspend fun AetherViewModel.buildFullAppExportJson(
        snapshot: AetherUiState,
        sessions: List<ChatSession>,
    ): JSONObject {
        val piSessions = JSONArray()
        sessions.forEach { session ->
            runCatchingPreservingCancellation { piKernelBridge.exportSessionJsonl(session.id) }
                .getOrNull()
                ?.let { exported ->
                    val path = exported.optString("exported_path")
                    val jsonl = path.takeIf(String::isNotBlank)
                        ?.let { filePath -> runCatchingPreservingCancellation { runtime.alpineRuntime.resolveGuestPath(filePath).readText(Charsets.UTF_8) }.getOrNull() }
                    piSessions.put(JSONObject().apply {
                        put("sessionId", session.id)
                        put("jsonlPath", path)
                        put("jsonl", jsonl ?: "")
                    })
                }
        }
        return JSONObject().apply {
            put("schemaVersion", 3)
            put("exportType", "app")
            put("exportedAtMillis", System.currentTimeMillis())
            put("settings", snapshot.settings.toJson())
            put("providerConfigs", JSONArray(serializeProviderConfigs(snapshot.providerConfigs)))
            put(
                "sessions",
                JSONArray().apply {
                    sessions.forEach { session ->
                        put(session.copy(activeSkills = emptyList()).toJson())
                    }
                },
            )
            put("currentSessionId", snapshot.currentSessionId)
            put("skillBundles", skillManager.exportSkillBundles(snapshot.installedSkills))
            put("piSessions", piSessions)
            put("extensionArchive", piExtensionManager.exportArchive())
        }
    }

internal fun AetherViewModel.parseFullAppImport(
        json: JSONObject,
        installedSkills: List<InstalledSkill>,
    ): AetherViewModel.ImportedAppData {
        val sessions = sanitizeImportedSessions(
            sessions = parseChatSessions(json.optJSONArray("sessions")?.toString().orEmpty()),
            installedSkillIds = installedSkills.map { it.id }.toSet(),
        )
        val piSessions = buildMap {
            val entries = json.optJSONArray("piSessions") ?: JSONArray()
            for (index in 0 until entries.length()) {
                val item = entries.optJSONObject(index) ?: continue
                val id = item.optString("sessionId").trim()
                val jsonl = item.optString("jsonl")
                if (id.isNotBlank() && jsonl.isNotBlank()) put(id, jsonl)
            }
        }
        return AetherViewModel.ImportedAppData(
            settings = parseImportedSettings(json.optJSONObject("settings")),
            providerConfigs = parseProviderConfigs(json.optJSONArray("providerConfigs")?.toString().orEmpty()),
            sessions = sessions,
            currentSessionId = json.optString("currentSessionId")
                .takeIf { id -> id == DraftSessionId || sessions.any { it.id == id } }
                ?: DraftSessionId,
            installedSkills = installedSkills,
            mcpServers = emptyList(),
            piSessions = piSessions,
        )
    }

internal fun AetherViewModel.sanitizeImportedSessions(
        sessions: List<ChatSession>,
        installedSkillIds: Set<String>,
    ): List<ChatSession> =
        sessions.map { session ->
            session.copy(
                selectedSkillIds = session.selectedSkillIds.filter(installedSkillIds::contains),
                activeSkills = emptyList(),
                activeMcpServerIds = emptyList(),
            )
        }

internal fun AppSettings.toJson(): JSONObject = JSONObject().apply {
        put("piProviderId", piProviderId)
        put("providerConfigId", providerConfigId)
        put("providerAuthMethod", providerAuthMethod.storageValue)
        put("apiKey", apiKey)
        put("oauthCredentialJson", oauthCredentialJson)
        put(
            "providerEnvironmentVariables",
            JSONArray().apply {
                providerEnvironmentVariables.forEach { variable ->
                    put(
                        JSONObject()
                            .put("name", variable.name)
                            .put("value", variable.value)
                    )
                }
            },
        )
        put("baseUrl", baseUrl)
        put("modelId", modelId)
        put("serviceTier", serviceTier.trim())
        put("userAgent", normalizeLlmUserAgent(userAgent))
        put("customHeaders", customHeaders.toJsonArray())
        put("reasoningEffort", reasoningEffort)
        put("systemPrompt", systemPrompt)
        put("llmInactivityReconnectTimeoutSeconds", llmInactivityReconnectTimeoutSeconds)
        put("keepTasksRunningInBackground", keepTasksRunningInBackground)
        put("notifyOnTaskCompletion", notifyOnTaskCompletion)
        put("agentWorkspaceMode", agentWorkspaceMode.storageValue)
        put("termuxSetupCompleted", termuxSetupCompleted)
        put("termuxSetupNoticeDismissed", termuxSetupNoticeDismissed)
        put(
            "termuxEnvironmentVariables",
            JSONArray().apply {
                termuxEnvironmentVariables.forEach { variable ->
                    put(
                        JSONObject().apply {
                            put("name", variable.name)
                            put("value", variable.value)
                        }
                    )
                }
            },
        )
        put("enabledRuntimeIds", JSONArray().apply { enabledRuntimeIds.forEach { put(it.storageValue) } })
        put("defaultRuntimeId", defaultRuntimeId?.storageValue ?: JSONObject.NULL)
        put("alpineSetupCompleted", alpineSetupCompleted)
        put(
            "alpinePackageProfiles",
            JSONArray().apply {
                alpinePackageProfiles.values.forEach { profile ->
                    put(
                        JSONObject().apply {
                            put("profileId", profile.profileId)
                            put("installed", profile.installed)
                            put("installedAtMillis", profile.installedAtMillis)
                            put("lastError", profile.lastError)
                        }
                    )
                }
            },
        )
        put(
            "alpineEnvironmentVariables",
            JSONArray().apply {
                alpineEnvironmentVariables.forEach { variable ->
                    put(JSONObject().put("name", variable.name).put("value", variable.value))
                }
            },
        )
        put("autoCleanOldCommandHistory", autoCleanOldCommandHistory)
        put("oldCommandHistoryRetentionHours", oldCommandHistoryRetentionHours)
        put("phoneUseInputStrategy", phoneUseInputStrategy.storageValue)
        put("phoneUseOutputStrategy", phoneUseOutputStrategy.storageValue)
        put("phoneUseAllowStrategySwitch", phoneUseAllowStrategySwitch)
        put("phoneUseVirtualDisplayEnabled", phoneUseVirtualDisplayEnabled)
        put("agentModeDisplayOrientation", agentModeDisplayOrientation.storageValue)
        put("agentModeAuthorizationEnabled", agentModeAuthorizationEnabled)
        put("agentModeAuthorizationMethod", agentModeAuthorizationMethod.storageValue)
        put("language", language.storageValue)
        put("themeMode", themeMode.storageValue)
        put("showChatSessionStats", showChatSessionStats)
        put("defaultChatModelKey", defaultChatModelKey)
        put("defaultTitleModelKey", defaultTitleModelKey)
        put("defaultSummarizingModelKey", defaultSummarizingModelKey)
        put("defaultNamingModelKey", defaultNamingModelKey)
        put("defaultCompactingModelKey", defaultCompactingModelKey)
        put("defaultSelectedSkillIds", JSONArray(defaultSelectedSkillIds))
        put("onboardingSeenVersion", onboardingSeenVersion)
        put("onboardingCompletedVersion", onboardingCompletedVersion)
        put("privacyPolicyAccepted", privacyPolicyAccepted)
        put("lastUpdateCheckAtMillis", lastUpdateCheckAtMillis)
    }

internal fun AetherViewModel.parseImportedSettings(json: JSONObject?): AppSettings {
        if (json == null) return AppSettings()
        val defaults = AppSettings()
        val importedBaseUrl = json.optString("baseUrl", defaults.baseUrl)
        val importedPiProviderId = json.optString("piProviderId").trim().ifBlank {
            com.zhousl.aether.data.inferLegacyPiProviderId(
                json.optString("provider"),
                importedBaseUrl,
            )
        }
        return AppSettings(
            piProviderId = importedPiProviderId,
            providerConfigId = json.optString("providerConfigId"),
            providerAuthMethod = com.zhousl.aether.data.ProviderAuthMethod.fromStorage(
                json.optString("providerAuthMethod"),
            ),
            apiKey = json.optString("apiKey", defaults.apiKey),
            oauthCredentialJson = json.optString(
                "oauthCredentialJson",
                defaults.oauthCredentialJson,
            ),
            providerEnvironmentVariables = com.zhousl.aether.data
                .parseProviderEnvironmentVariables(
                    json.optJSONArray("providerEnvironmentVariables"),
                ),
            baseUrl = importedBaseUrl,
            modelId = json.optString("modelId", defaults.modelId),
            userAgent = normalizeLlmUserAgent(json.optString("userAgent", defaults.userAgent)),
            serviceTier = json.optString("serviceTier").trim(),
            customHeaders = parseCustomHeaders(json.optJSONArray("customHeaders")),
            reasoningEffort = normalizeReasoningEffort(
                json.optString("reasoningEffort", defaults.reasoningEffort),
            ),
            systemPrompt = json.optString("systemPrompt", defaults.systemPrompt),
            llmInactivityReconnectTimeoutSeconds = normalizeLlmInactivityReconnectTimeoutSeconds(
                json.optInt(
                    "llmInactivityReconnectTimeoutSeconds",
                    defaults.llmInactivityReconnectTimeoutSeconds,
                )
            ),
            keepTasksRunningInBackground = json.optBoolean(
                "keepTasksRunningInBackground",
                defaults.keepTasksRunningInBackground,
            ),
            notifyOnTaskCompletion = json.optBoolean(
                "notifyOnTaskCompletion",
                defaults.notifyOnTaskCompletion,
            ),
            agentWorkspaceMode = AgentWorkspaceMode.fromStorage(
                json.optString("agentWorkspaceMode", defaults.agentWorkspaceMode.storageValue),
            ),
            termuxSetupCompleted = json.optBoolean(
                "termuxSetupCompleted",
                defaults.termuxSetupCompleted,
            ),
            termuxSetupNoticeDismissed = json.optBoolean(
                "termuxSetupNoticeDismissed",
                defaults.termuxSetupNoticeDismissed,
            ),
            termuxEnvironmentVariables = parseImportedTermuxEnvironmentVariables(
                json.optJSONArray("termuxEnvironmentVariables")
            ),
            autoCleanOldCommandHistory = json.optBoolean(
                "autoCleanOldCommandHistory",
                defaults.autoCleanOldCommandHistory,
            ),
            oldCommandHistoryRetentionHours = normalizeOldCommandHistoryRetentionHours(
                json.optInt(
                    "oldCommandHistoryRetentionHours",
                    defaults.oldCommandHistoryRetentionHours,
                )
            ),
            enabledRuntimeIds = parseImportedRuntimeIds(json.optJSONArray("enabledRuntimeIds")),
            defaultRuntimeId = LocalRuntimeId.fromStorage(json.optString("defaultRuntimeId")),
            alpineSetupCompleted = json.optBoolean(
                "alpineSetupCompleted",
                defaults.alpineSetupCompleted,
            ),
            alpinePackageProfiles = parseImportedPackageProfileStates(
                json.optJSONArray("alpinePackageProfiles")
            ),
            alpineEnvironmentVariables = parseImportedAlpineEnvironmentVariables(
                json.optJSONArray("alpineEnvironmentVariables")
            ),
            phoneUseInputStrategy = PhoneUseInputStrategy.fromStorage(json.optString("phoneUseInputStrategy")),
            phoneUseOutputStrategy = PhoneUseOutputStrategy.fromStorage(json.optString("phoneUseOutputStrategy")),
            phoneUseAllowStrategySwitch = json.optBoolean("phoneUseAllowStrategySwitch", true),
            phoneUseVirtualDisplayEnabled = json.optBoolean("phoneUseVirtualDisplayEnabled", false),
            agentModeDisplayOrientation = AgentModeDisplayOrientation.fromStorage(json.optString("agentModeDisplayOrientation")),
            agentModeAuthorizationEnabled = json.optBoolean(
                "agentModeAuthorizationEnabled",
                defaults.agentModeAuthorizationEnabled,
            ),
            agentModeAuthorizationMethod = AgentModeAuthorizationMethod.fromStorage(
                json.optString("agentModeAuthorizationMethod"),
                defaults.agentModeAuthorizationMethod,
            ),
            language = AppLanguage.fromStorage(
                json.optString("language"),
                defaults.language,
            ),
            themeMode = AppThemeMode.fromStorage(json.optString("themeMode")),
            showChatSessionStats = json.optBoolean(
                "showChatSessionStats",
                defaults.showChatSessionStats,
            ),
            defaultChatModelKey = json.optString("defaultChatModelKey", defaults.defaultChatModelKey),
            defaultTitleModelKey = json.optString("defaultTitleModelKey", defaults.defaultTitleModelKey),
            defaultSummarizingModelKey = json.optString("defaultSummarizingModelKey", defaults.defaultSummarizingModelKey),
            defaultNamingModelKey = json.optString("defaultNamingModelKey", defaults.defaultNamingModelKey),
            defaultCompactingModelKey = json.optString(
                "defaultCompactingModelKey",
                defaults.defaultCompactingModelKey,
            ),
            defaultSelectedSkillIds = json.optJSONArray("defaultSelectedSkillIds").toStringList(),
            onboardingSeenVersion = json.optInt("onboardingSeenVersion", defaults.onboardingSeenVersion),
            onboardingCompletedVersion = json.optInt(
                "onboardingCompletedVersion",
                defaults.onboardingCompletedVersion,
            ),
            privacyPolicyAccepted = json.optBoolean(
                "privacyPolicyAccepted",
                defaults.privacyPolicyAccepted,
            ),
            lastUpdateCheckAtMillis = json.optLong(
                "lastUpdateCheckAtMillis",
                defaults.lastUpdateCheckAtMillis,
            ),
        )
    }

internal fun AetherViewModel.parseImportedStringArray(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val value = array.optString(index).trim()
                if (value.isNotEmpty()) {
                    add(value)
                }
            }
        }.distinct()
    }

internal fun AetherViewModel.parseImportedTermuxEnvironmentVariables(
        array: JSONArray?,
    ): List<TermuxEnvironmentVariable> {
        if (array == null) return emptyList()
        return normalizeTermuxEnvironmentVariables(
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        TermuxEnvironmentVariable(
                            name = item.optString("name"),
                            value = item.optString("value"),
                        )
                    )
                }
            }
        )
    }

internal fun AetherViewModel.parseImportedAlpineEnvironmentVariables(
        array: JSONArray?,
    ): List<AlpineEnvironmentVariable> {
        if (array == null) return emptyList()
        return normalizeAlpineEnvironmentVariables(
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        AlpineEnvironmentVariable(
                            name = item.optString("name"),
                            value = item.optString("value"),
                        )
                    )
                }
            }
        )
    }

internal fun AetherViewModel.parseImportedRuntimeIds(array: JSONArray?): Set<LocalRuntimeId> {
        if (array == null) return emptySet()
        return buildSet {
            for (index in 0 until array.length()) {
                LocalRuntimeId.fromStorage(array.optString(index))?.let(::add)
            }
        }
    }

internal fun AetherViewModel.parseImportedPackageProfileStates(
        array: JSONArray?,
    ): Map<String, PackageProfileState> {
        if (array == null) return emptyMap()
        return buildMap {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val profileId = item.optString("profileId").trim()
                if (profileId.isBlank()) continue
                put(
                    profileId,
                    PackageProfileState(
                        profileId = profileId,
                        installed = item.optBoolean("installed", false),
                        installedAtMillis = item.optLong("installedAtMillis", 0L),
                        lastError = item.optString("lastError"),
                    )
                )
            }
        }
    }

internal fun uiString(resId: Int, vararg formatArgs: Any): UiText =
        UiText.Resource(resId, formatArgs.toList())

internal fun Throwable.userFacingMessage(): String =
        message?.trim().takeUnless { it.isNullOrBlank() } ?: javaClass.simpleName
