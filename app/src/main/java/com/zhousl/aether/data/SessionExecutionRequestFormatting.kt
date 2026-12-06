package com.zhousl.aether.data

import android.app.Application
import android.os.SystemClock
import com.zhousl.aether.AetherForegroundService
import com.zhousl.aether.AetherNotificationController
import com.zhousl.aether.AppForegroundTracker
import com.zhousl.aether.runtime.RuntimeRouter
import com.zhousl.aether.runtime.RuntimeShellTool
import com.zhousl.aether.data.pi.PiAgentRunner
import com.zhousl.aether.data.pi.PiCompletionClient
import com.zhousl.aether.data.pi.PiKernelBridge
import com.zhousl.aether.data.pi.isValidPiSessionHeaderLine
import com.zhousl.aether.data.pi.selectPiTurnRequestMessages
import com.zhousl.aether.termux.TermuxBashTool
import com.zhousl.aether.phoneuse.PhoneUseAccessibilityService
import com.zhousl.aether.phoneuse.foregroundPhoneUseOverlay
import com.zhousl.aether.ui.AttachmentKind
import com.zhousl.aether.ui.AssistantResponseBlock
import com.zhousl.aether.ui.ChatAttachment
import com.zhousl.aether.ui.ChatMessage
import com.zhousl.aether.ui.ChatSession
import com.zhousl.aether.ui.ChatToolInvocation
import com.zhousl.aether.ui.ChatUsageStatistics
import com.zhousl.aether.ui.MessageDisplayKind
import com.zhousl.aether.ui.MessageAuthor
import com.zhousl.aether.ui.ReasoningSummaryChunk
import com.zhousl.aether.ui.ReasoningTrace
import com.zhousl.aether.ui.sanitizedForReasoningOff
import com.zhousl.aether.ui.withAssistantFinalTextFallback
import com.zhousl.aether.ui.syncActiveBranches
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancelAndJoin
import org.json.JSONArray
import org.json.JSONObject

internal fun SessionExecutionManager.buildRequestMessages(
        messages: List<ChatMessage>,
        settings: AppSettings,
    ): List<LlmMessage> = messages
        .filter { it.displayKind != MessageDisplayKind.CompactStatus }
        .flatMap { message -> buildRequestMessagesForChatMessage(message, settings) }

internal fun SessionExecutionManager.buildRequestMessagesForChatMessage(
        message: ChatMessage,
        settings: AppSettings,
    ): List<LlmMessage> {
        if (message.author != MessageAuthor.Agent || message.toolInvocations.isEmpty()) {
            return listOf(buildRequestMessage(message, settings))
        }
        val assistant = buildRequestMessage(message, settings)
        val existingPayload = assistant.providerPayload
        val providerPayload = existingPayload ?: JSONObject().apply {
            put("piAssistantMessage", JSONObject().apply {
                put("role", "assistant")
                put("api", "aether")
                put("provider", settings.piProviderId.ifBlank { "aether" })
                put("model", settings.modelId.ifBlank { "unknown" })
                put("content", JSONArray().apply {
                    if (message.text.isNotBlank()) {
                        put(JSONObject().put("type", "text").put("text", message.text))
                    }
                    message.toolInvocations.forEach { invocation ->
                        put(JSONObject().apply {
                            put("type", "toolCall")
                            put("id", invocation.id)
                            put("name", invocation.toolName)
                            put("arguments", parseJsonObject(invocation.argumentsJson) ?: JSONObject())
                        })
                    }
                })
                put("stopReason", "toolUse")
                put("timestamp", message.createdAtMillis)
            })
        }
        val assistantWithPayload = assistant.copy(providerPayload = providerPayload)
        val results = message.toolInvocations.map { invocation ->
            LlmMessage(
                role = "toolResult",
                contentParts = listOf(LlmTextPart(invocation.outputJson)),
                toolCallId = invocation.id,
                toolName = invocation.toolName,
            )
        }
        return listOf(assistantWithPayload) + results
    }

internal fun SessionExecutionManager.buildRequestMessage(
        message: ChatMessage,
        settings: AppSettings,
    ): LlmMessage {
        val parts = mutableListOf<LlmContentPart>()
        if (message.text.isNotBlank()) {
            parts += LlmTextPart(message.text)
        }
        message.attachments.forEach { attachment ->
            parts += buildWorkspaceAttachmentParts(attachment, settings)
        }
        if (parts.isEmpty()) {
            parts += LlmTextPart("[Empty message]")
        }
        return LlmMessage(
            role = if (message.author == MessageAuthor.User) "user" else "assistant",
            contentParts = parts,
            providerPayload = parseJsonObject(message.providerPayloadJson),
        )
    }

internal fun SessionExecutionManager.buildSteerRequestMessage(
        message: ChatMessage,
        settings: AppSettings,
    ): LlmMessage {
        val steerText = buildString {
            append(
                "The user sent this while you were already working. Treat it as supplemental context for the current task. " +
                    "Continue the ongoing work, do not restart just to acknowledge it, and only change course if the new note requires it."
            )
            if (message.text.isNotBlank()) {
                append("\n\nSupplemental user note:\n")
                append(message.text)
            } else if (message.attachments.isNotEmpty()) {
                append("\n\nThe user also attached additional files for the current task.")
            }
        }
        return buildRequestMessage(message.copy(text = steerText), settings)
    }

internal fun SessionExecutionManager.buildWorkspaceAttachmentParts(
        attachment: ChatAttachment,
        settings: AppSettings,
    ): List<LlmContentPart> {
        if (attachment.workspacePath.isBlank()) {
            if (
                attachment.kind == AttachmentKind.Image &&
                attachment.mimeType.startsWith("image/") &&
                attachment.inlineBase64.isNotBlank()
            ) {
                return listOf(
                    LlmTextPart(
                        "Visual attachment:\n" +
                            "Name: ${attachment.name}\n" +
                            "Type: ${attachment.mimeType}\n" +
                            "This image is attached directly to the model request and has no workspace copy."
                    ),
                    LlmImagePart(
                        mimeType = attachment.mimeType,
                        base64Data = attachment.inlineBase64,
                    ),
                )
            }
            return listOf(LlmTextPart(
                "Attached file '${attachment.name}' is missing a workspace path. Ask the user to re-upload it if you need to inspect the file."
            ))
        }

        val canInlineImage = canInlineWorkspaceImageAttachment(attachment, settings)
        val accessHint = if (isWorkspaceImageAttachment(attachment)) {
            if (canInlineImage) {
                "This image was copied into the workspace and is also inserted into this model request when local bytes are available. Use the native read tool on this path when you need to inspect it."
            } else {
                "This image was copied into the workspace. Call the native read tool on this exact path before answering questions about the image."
            }
        } else {
            "Inspect this file through read, grep, find, ls, or bash inside the workspace instead of assuming its contents."
        }

        val metadataPart = LlmTextPart(
            buildString {
                append("Workspace attachment:\n")
                append("Name: ${attachment.name}\n")
                append("Type: ${attachment.mimeType.ifBlank { "unknown" }}\n")
                attachment.sizeBytes?.let { append("Size: ${formatBytes(it)}\n") }
                append("Path: ${attachment.workspacePath}\n")
                append("This file was uploaded in the current session.\n")
                append(accessHint)
            }
        )
        val imagePart = attachment.takeIf {
            canInlineImage
        }?.let {
            LlmImagePart(
                mimeType = it.mimeType,
                base64Data = it.inlineBase64,
            )
        }
        return listOfNotNull(metadataPart, imagePart)
    }

internal fun SessionExecutionManager.formatBytes(bytes: Long): String = when {
        bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024f * 1024f))
        bytes >= 1024 -> String.format("%.1f KB", bytes / 1024f)
        else -> "$bytes B"
    }

internal fun SessionExecutionManager.formatReasoningDurationLabel(trace: ReasoningTrace): String {
        val startedAt = trace.startedAtMillis.takeIf { it > 0L } ?: return "0s"
        val endedAt = trace.completedAtMillis ?: System.currentTimeMillis()
        val totalSeconds = ((endedAt - startedAt).coerceAtLeast(0L) + 500L) / 1000L
        return "${totalSeconds.coerceAtLeast(0L)}s"
    }

internal fun SessionExecutionManager.formatFailureMessage(throwable: Throwable): String {
        val message = throwable.message?.trim().orEmpty()
        if (message.isNotBlank()) return message
        return throwable.javaClass.simpleName.ifBlank { "Unknown error" }
    }

internal fun AppSettings.supportsVisibleReasoningTrace(): Boolean {
        return baseUrl.contains("deepseek", ignoreCase = true) ||
            baseUrl.contains("openrouter", ignoreCase = true) ||
            modelId.contains("deepseek", ignoreCase = true) ||
            modelId.contains("openrouter", ignoreCase = true)
    }

internal fun SessionExecutionManager.formatReasoningToolStatus(invocation: ChatToolInvocation): String {
        val arguments = parseJsonObject(invocation.argumentsJson)
        return when (invocation.toolName.lowercase()) {
            "bash" -> if (invocation.isRunning) "Executing bash command" else "Executed bash command"
            "read" -> if (invocation.isRunning) "Reading file" else "Read file"
            "edit" -> if (invocation.isRunning) "Editing file" else "Edited file"
            "write" -> if (invocation.isRunning) "Writing file" else "Wrote file"
            "grep" -> if (invocation.isRunning) "Searching files" else "Searched files"
            "find" -> if (invocation.isRunning) "Finding files" else "Found files"
            "ls" -> if (invocation.isRunning) "Listing files" else "Listed files"
            "aether_config_get" -> formatReasoningToolAction(
                isRunning = invocation.isRunning,
                runningVerb = "Reading",
                completedVerb = "Read",
                subject = formatAetherReasoningCategories(arguments),
                fallback = "Aether settings",
            )

            "aether_config_set" -> formatReasoningToolAction(
                isRunning = invocation.isRunning,
                runningVerb = "Updating",
                completedVerb = "Updated",
                subject = arguments?.optString("category").orEmpty(),
                fallback = "Aether settings",
            )

            "aether_skill_manage" -> formatReasoningToolAction(
                isRunning = invocation.isRunning,
                runningVerb = aetherSkillReasoningVerb(arguments, running = true),
                completedVerb = aetherSkillReasoningVerb(arguments, running = false),
                subject = arguments?.optString("skill_id").orEmpty()
                    .ifBlank { arguments?.optString("skillId").orEmpty() }
                    .ifBlank { arguments?.optString("url").orEmpty() },
                fallback = "Agent Skills",
            )

            "aether_mcp_manage" -> formatReasoningToolAction(
                isRunning = invocation.isRunning,
                runningVerb = aetherMcpReasoningVerb(arguments, running = true),
                completedVerb = aetherMcpReasoningVerb(arguments, running = false),
                subject = arguments?.optString("server_id").orEmpty()
                    .ifBlank { arguments?.optString("serverId").orEmpty() }
                    .ifBlank { arguments?.optString("display_name").orEmpty() }
                    .ifBlank { arguments?.optString("displayName").orEmpty() },
                fallback = "MCP servers",
            )

            "aether_termux_manage" -> when (arguments?.optString("action").orEmpty().lowercase()) {
                "configure_root_access" -> if (invocation.isRunning) "Configuring Termux root access" else "Configured Termux root access"
                "inspect_root_setup" -> if (invocation.isRunning) "Checking Root setup" else "Checked Root setup"
                else -> if (invocation.isRunning) "Checking Termux setup" else "Checked Termux setup"
            }

            "aether_agent_mode_manage" -> when (arguments?.optString("action").orEmpty().lowercase()) {
                "set_authorization" -> if (invocation.isRunning) "Updating Phone Use authorization" else "Updated Phone Use authorization"
                "request_shizuku_permission" -> if (invocation.isRunning) "Requesting Shizuku permission" else "Requested Shizuku permission"
                "stop_display" -> if (invocation.isRunning) "Stopping Phone Use display" else "Stopped Phone Use display"
                "refresh_displays" -> if (invocation.isRunning) "Refreshing Phone Use displays" else "Refreshed Phone Use displays"
                else -> if (invocation.isRunning) "Checking Phone Use authorization" else "Checked Phone Use authorization"
            }

            "aether_developer_manage" -> if (invocation.isRunning) "Reading Aether diagnostics" else "Read Aether diagnostics"
            else -> if (invocation.isRunning) {
                "Using ${invocation.toolName}"
            } else {
                "Used ${invocation.toolName}"
            }
        }
    }

internal fun SessionExecutionManager.formatAetherReasoningCategories(arguments: JSONObject?): String {
        val categories = arguments?.optJSONArray("categories") ?: return ""
        return buildList {
            for (index in 0 until categories.length()) {
                val value = categories.optString(index).trim()
                if (value.isNotBlank()) add(value)
            }
        }.joinToString(", ")
    }

internal fun SessionExecutionManager.aetherSkillReasoningVerb(
        arguments: JSONObject?,
        running: Boolean,
    ): String = when (arguments?.optString("action").orEmpty().lowercase()) {
        "install_remote" -> if (running) "Installing" else "Installed"
        "remove" -> if (running) "Removing" else "Removed"
        "set_enabled" -> if (running) "Updating" else "Updated"
        else -> if (running) "Reading" else "Read"
    }

internal fun SessionExecutionManager.aetherMcpReasoningVerb(
        arguments: JSONObject?,
        running: Boolean,
    ): String = when (arguments?.optString("action").orEmpty().lowercase()) {
        "upsert_streamable_http", "upsert_stdio" -> if (running) "Saving" else "Saved"
        "remove" -> if (running) "Removing" else "Removed"
        "set_enabled" -> if (running) "Updating" else "Updated"
        else -> if (running) "Reading" else "Read"
    }

internal fun SessionExecutionManager.formatReasoningToolAction(
        isRunning: Boolean,
        runningVerb: String,
        completedVerb: String,
        subject: String,
        fallback: String,
    ): String {
        val action = if (isRunning) runningVerb else completedVerb
        val normalizedSubject = subject.trim().take(96)
        return if (normalizedSubject.isBlank()) {
            "$action $fallback"
        } else {
            "$action $normalizedSubject"
        }
    }
