package com.zhousl.aether.ui

import android.content.Context
import android.graphics.BitmapFactory
import com.zhousl.aether.AetherApplication
import com.zhousl.aether.data.LocalRuntimeId
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.zhousl.aether.R
import com.zhousl.aether.ui.theme.AetherMessageBubble
import com.zhousl.aether.ui.theme.AetherError
import com.zhousl.aether.ui.theme.AetherOnPrimaryContainer
import com.zhousl.aether.ui.theme.AetherOnSurface
import com.zhousl.aether.ui.theme.AetherOnSurfaceVariant
import com.zhousl.aether.ui.theme.AetherOutlineSoft
import com.zhousl.aether.ui.theme.AetherPrimary
import com.zhousl.aether.ui.theme.AetherScrim
import com.zhousl.aether.ui.theme.AetherSecondary
import com.zhousl.aether.ui.theme.AetherSurface
import com.zhousl.aether.platform.LocalReduceMotion
import com.zhousl.aether.ui.theme.AetherSurfaceHigh
import com.zhousl.aether.ui.theme.AetherTertiary

import com.zhousl.aether.termux.TermuxContract
import com.zhousl.aether.termux.TermuxSetupIssue
import com.zhousl.aether.termux.TermuxSetupState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.IDN
import java.net.URI
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.max

internal fun formatThoughtDuration(durationMillis: Long): String {
    val totalSeconds = (durationMillis / 1000f).roundToInt().coerceAtLeast(1)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return buildList {
        if (hours > 0) add("${hours}h")
        if (minutes > 0 || hours > 0) add("${minutes}min")
        add("${seconds}s")
    }.joinToString(" ")
}

@Composable
fun formatWorkedSummaryTitle(durationMillis: Long): String =
    stringResource(R.string.chat_working_for_duration, formatThoughtDuration(durationMillis))

fun workDurationMillisForMessages(
    messages: List<ChatMessage>,
    endAtMillis: Long? = null,
): Long {
    messages.asReversed().forEach { message ->
        val usage = message.usageStatistics ?: return@forEach
        if (
            usage.startedAtMillis >= MinimumEpochMillis &&
            usage.completedAtMillis >= usage.startedAtMillis
        ) {
            return (usage.completedAtMillis - usage.startedAtMillis).coerceAtLeast(1_000L)
        }
    }
    messages.lastOrNull()?.thoughtDurationMillis?.let { duration ->
        return duration.coerceAtLeast(1_000L)
    }

    val timestamps = mutableListOf<Long>()
    messages.forEach { message ->
        if (message.createdAtMillis > 0L) {
            timestamps += message.createdAtMillis
        }
        message.reasoningTrace?.let { trace ->
            if (trace.startedAtMillis > 0L) timestamps += trace.startedAtMillis
            trace.completedAtMillis?.takeIf { it > 0L }?.let { timestamps += it }
            trace.chunks.forEach { chunk ->
                if (chunk.createdAtMillis > 0L) timestamps += chunk.createdAtMillis
            }
        }
        message.toolInvocations.forEach { invocation ->
            if (invocation.startedAtMillis > 0L) timestamps += invocation.startedAtMillis
            invocation.completedAtMillis?.takeIf { it > 0L }?.let { timestamps += it }
        }
    }
    endAtMillis?.takeIf { it > 0L }?.let { timestamps += it }

    val wallClockTimestamps = timestamps.filter { it >= MinimumEpochMillis }
    if (wallClockTimestamps.size < 2) {
        return 1_000L
    }
    return (wallClockTimestamps.maxOrNull()!! - wallClockTimestamps.minOrNull()!!)
        .coerceAtLeast(1_000L)
}

fun workDurationMillisForBlocks(
    blocks: List<AssistantResponseBlock>,
    endAtMillis: Long = System.currentTimeMillis(),
): Long {
    val timestamps = mutableListOf<Long>()
    blocks.forEach { block ->
        when (block) {
            is AssistantResponseBlock.Text -> Unit
            is AssistantResponseBlock.Status -> Unit
            is AssistantResponseBlock.ToolGroup -> block.toolInvocations.forEach { invocation ->
                if (invocation.startedAtMillis > 0L) timestamps += invocation.startedAtMillis
                invocation.completedAtMillis?.takeIf { it > 0L }?.let { timestamps += it }
            }
            is AssistantResponseBlock.Reasoning -> {
                val trace = block.trace
                if (trace.startedAtMillis > 0L) timestamps += trace.startedAtMillis
                trace.completedAtMillis?.takeIf { it > 0L }?.let { timestamps += it }
                trace.chunks.forEach { chunk ->
                    if (chunk.createdAtMillis > 0L) timestamps += chunk.createdAtMillis
                }
                trace.toolInvocations.forEach { invocation ->
                    if (invocation.startedAtMillis > 0L) timestamps += invocation.startedAtMillis
                    invocation.completedAtMillis?.takeIf { it > 0L }?.let { timestamps += it }
                }
            }
        }
    }
    timestamps += endAtMillis

    val wallClockTimestamps = timestamps.filter { it >= MinimumEpochMillis }
    if (wallClockTimestamps.size < 2) {
        return 1_000L
    }
    return (wallClockTimestamps.maxOrNull()!! - wallClockTimestamps.minOrNull()!!)
        .coerceAtLeast(1_000L)
}

fun workDurationMillisForToolInvocations(
    toolInvocations: List<ChatToolInvocation>,
    endAtMillis: Long = System.currentTimeMillis(),
): Long {
    val timestamps = mutableListOf<Long>()
    toolInvocations.forEach { invocation ->
        if (invocation.startedAtMillis > 0L) timestamps += invocation.startedAtMillis
        invocation.completedAtMillis?.takeIf { it > 0L }?.let { timestamps += it }
    }
    timestamps += endAtMillis

    val wallClockTimestamps = timestamps.filter { it >= MinimumEpochMillis }
    if (wallClockTimestamps.size < 2) {
        return 1_000L
    }
    return (wallClockTimestamps.maxOrNull()!! - wallClockTimestamps.minOrNull()!!)
        .coerceAtLeast(1_000L)
}

@Composable
internal fun formatReasoningTraceDoneLabel(trace: ReasoningTrace): String {
    val startedAt = trace.startedAtMillis.takeIf { it > 0L }
    val endedAt = trace.completedAtMillis ?: System.currentTimeMillis()
    val duration = startedAt?.let { formatThoughtDuration((endedAt - it).coerceAtLeast(1L)) } ?: "0s"
    val toolCount = trace.toolInvocations.size
    return if (toolCount > 0) {
        stringResource(R.string.chat_thought_for_duration_and_tools, duration, toolCount)
    } else {
        stringResource(R.string.chat_thought_for_duration, duration)
    }
}

@Composable
internal fun formatReasoningTraceDoneChunkTitle(trace: ReasoningTrace): String {
    val startedAt = trace.startedAtMillis.takeIf { it > 0L }
    val endedAt = trace.completedAtMillis ?: System.currentTimeMillis()
    val duration = startedAt?.let { formatThoughtDuration((endedAt - it).coerceAtLeast(1L)) } ?: "0s"
    return stringResource(R.string.chat_thought_for_duration, duration)
}

@Composable
internal fun attachmentTypeLabel(kind: AttachmentKind): String = stringResource(
    if (kind == AttachmentKind.Image) R.string.attachment_type_photo else R.string.attachment_type_file,
)

internal fun formatAttachmentMetaLabel(attachmentKindLabel: String, attachment: ChatAttachment): String {
    val sizeLabel = attachment.sizeBytes?.let(::formatAttachmentSize)
    return listOfNotNull(attachmentKindLabel, sizeLabel).joinToString(" | ")
}

internal fun formatComposerAttachmentMetaLabel(
    attachmentKindLabel: String,
    copyingToWorkspaceLabel: String,
    workspaceCopyFailedLabel: String,
    attachment: ChatAttachment,
): String {
    val statusLabel = when (attachment.workspaceState) {
        AttachmentWorkspaceState.Pending -> copyingToWorkspaceLabel
        AttachmentWorkspaceState.Failed -> workspaceCopyFailedLabel
        AttachmentWorkspaceState.Ready -> null
    }
    return listOfNotNull(
        formatAttachmentMetaLabel(attachmentKindLabel, attachment).ifBlank { null },
        if (attachment.workspaceState == AttachmentWorkspaceState.Pending) {
            formatWorkspaceCopyProgress(copyingToWorkspaceLabel, attachment)
        } else {
            statusLabel
        },
    ).joinToString(" | ")
}

internal fun formatWorkspaceCopyProgress(copyingToWorkspaceLabel: String, attachment: ChatAttachment): String {
    val copiedLabel = attachment.workspaceBytesCopied
        .takeIf { it > 0L }
        ?.let(::formatAttachmentSize)
    val totalLabel = attachment.sizeBytes?.takeIf { it > 0L }?.let(::formatAttachmentSize)
    val speedLabel = attachment.workspaceBytesPerSecond
        .takeIf { it > 0L }
        ?.let { "${formatAttachmentSize(it)}/s" }
    val progressLabel = when {
        copiedLabel != null && totalLabel != null -> "$copiedLabel / $totalLabel"
        copiedLabel != null -> copiedLabel
        else -> null
    }
    return listOfNotNull(copyingToWorkspaceLabel, progressLabel, speedLabel).joinToString(" · ")
}

internal fun formatToolInvocationTitleLabel(
    context: Context,
    toolInvocation: ChatToolInvocation,
    isRunningOverride: Boolean = toolInvocation.isRunning,
    arguments: JSONObject? = parseJsonObject(toolInvocation.argumentsJson),
): String {
    val isRunning = isRunningOverride
    (context.applicationContext as? AetherApplication)?.runtime?.modKernel?.toolTitles
        ?.titleFor(toolInvocation.toolName, isRunning)?.let { return it }
    return when (toolInvocation.toolName.lowercase()) {
        "bash" -> context.getString(if (isRunning) R.string.tool_title_bash_running else R.string.tool_title_bash_done)
        "read" -> context.getString(if (isRunning) R.string.tool_title_read_running else R.string.tool_title_read_done)
        "edit" -> context.getString(if (isRunning) R.string.tool_title_edit_running else R.string.tool_title_edit_done)
        "write" -> context.getString(if (isRunning) R.string.tool_title_write_running else R.string.tool_title_write_done)
        "grep" -> context.getString(if (isRunning) R.string.tool_title_grep_running else R.string.tool_title_grep_done)
        "find" -> context.getString(if (isRunning) R.string.tool_title_find_running else R.string.tool_title_find_done)
        "ls" -> context.getString(if (isRunning) R.string.tool_title_ls_running else R.string.tool_title_ls_done)
        "agent_display" -> formatAgentDisplayTitle(context = context, isRunning = isRunning, arguments = arguments)
        "chrome", "browser" -> formatChromeTitle(context = context, isRunning = isRunning, arguments = arguments)
        "aether_config_get",
        "aether_config_set",
        "aether_skill_manage",
        "aether_termux_manage",
        "aether_agent_mode_manage",
        "aether_developer_manage" -> formatAetherToolTitle(
            context = context,
            toolName = toolInvocation.toolName,
            isRunning = isRunning,
            arguments = arguments,
        )
        else -> if (isRunning) {
            context.getString(R.string.tool_title_using_tool, toolInvocation.toolName)
        } else {
            context.getString(R.string.tool_title_used_tool, toolInvocation.toolName)
        }
    }
}

internal fun summarizeToolInvocationCommandLabel(
    toolName: String,
    arguments: JSONObject?,
): String {
    if (arguments == null) return toolName
    return when (toolName.lowercase()) {
        "bash" -> arguments.optString("command").trim()
        "read" -> buildString {
            append("read ")
            append(arguments.optString("path").trim())
            val offset = arguments.takeIf { it.has("offset") }?.optInt("offset") ?: 0
            val limit = arguments.takeIf { it.has("limit") }?.optInt("limit")
            if (offset > 0 || limit != null) {
                append(" (offset=")
                append(offset)
                if (limit != null) {
                    append(", limit=")
                    append(limit)
                }
                append(')')
            }
        }
        "edit" -> {
            val path = arguments.optString("path").trim()
            val editCount = arguments.optJSONArray("edits")?.length()
                ?: if (arguments.has("oldText") || arguments.has("newText")) 1 else 0
            "edit $path${if (editCount > 0) " ($editCount edit${if (editCount == 1) "" else "s"})" else ""}"
        }
        "write" -> "write ${arguments.optString("path").trim()}"
        "grep" -> "grep ${arguments.optString("pattern").trim()} in ${arguments.optString("path").trim()}"
        "find" -> "find ${arguments.optString("pattern").trim()} in ${arguments.optString("path").trim()}"
        "ls" -> "ls ${arguments.optString("path").trim()}"
        "analyze_image" -> buildString {
            append("analyze_image ")
            append(arguments.optString("path").trim())
            val prompt = arguments.optString("prompt").trim()
            if (prompt.isNotBlank()) {
                append(" (")
                append(prompt.take(48))
                if (prompt.length > 48) {
                    append("...")
                }
                append(')')
            }
        }
        "agent_display" -> summarizeAgentDisplayCommand(arguments)
        "chrome", "browser" -> summarizeChromeCommand(arguments)
        "tavily_search" -> "search ${arguments.optString("query").trim()}"
        "fetch_web_url" -> "fetch ${arguments.optString("url").trim()}"
        "aether_config_get",
        "aether_config_set",
        "aether_skill_manage",
        "aether_mcp_manage",
        "aether_termux_manage",
        "aether_agent_mode_manage",
        "aether_developer_manage" -> summarizeAetherToolCommand(toolName, arguments)
        else -> toolName
    }.trim()
}

internal fun formatToolInvocationDetail(
    toolInvocation: ChatToolInvocation,
    arguments: JSONObject? = parseJsonObject(toolInvocation.argumentsJson),
    output: JSONObject? = parseJsonObject(toolInvocation.outputJson),
    noOutputLabel: String,
    contentTruncatedLabel: String,
    exitCodeLabel: (Int) -> String,
): ToolInvocationDetail {
    val command = output?.optString("command")
        .orEmpty()
        .trim()
        .ifBlank { summarizeToolInvocationCommandLabel(toolInvocation.toolName, arguments) }
        .ifBlank { toolInvocation.toolName }

    if (toolInvocation.isRunning && output == null) {
        return ToolInvocationDetail(
            command = command,
            result = null,
        )
    }

    val result = when {
        output == null -> toolInvocation.outputJson.trim().ifBlank { noOutputLabel }
        toolInvocation.toolName.startsWith("aether_", ignoreCase = true) -> {
            toolInvocation.outputJson.trim().ifBlank { noOutputLabel }
        }
        toolInvocation.toolName.equals("fetch_web_url", ignoreCase = true) -> {
            formatFetchWebUrlResult(output, noOutputLabel, contentTruncatedLabel)
        }
        output.optString("stdout").trim().isNotBlank() &&
            output.optString("stderr").trim().isNotBlank() -> {
            buildString {
                appendLine(output.optString("stdout").trim())
                appendLine()
                append("stderr: ")
                append(output.optString("stderr").trim())
            }
        }
        output.optString("stdout").trim().isNotBlank() -> output.optString("stdout").trim()
        output.optString("stderr").trim().isNotBlank() -> output.optString("stderr").trim()
        output.optString("errmsg").trim().isNotBlank() -> output.optString("errmsg").trim()
        output.optString("hint").trim().isNotBlank() -> output.optString("hint").trim()
        output.has("exit_code") && output.optInt("exit_code") != 0 -> exitCodeLabel(output.optInt("exit_code"))
        else -> noOutputLabel
    }

    return ToolInvocationDetail(
        command = command,
        result = result,
    )
}

internal fun formatFetchWebUrlResult(
    output: JSONObject,
    noOutputLabel: String,
    contentTruncatedLabel: String,
): String {
    val markdown = output.optString("markdown").trim()
    if (markdown.isNotBlank()) {
        return buildString {
            append(markdown)

            if (output.optBoolean("truncated")) {
                appendLine()
                appendLine()
                append(contentTruncatedLabel)
            }
        }.trim()
    }

    return output.optString("stdout").trim().ifBlank { noOutputLabel }
}

internal fun summarizeToolInvocationCommand(
    toolName: String,
    arguments: JSONObject?,
): String {
    if (arguments == null) return toolName
    return when (toolName.lowercase()) {
        "bash" -> arguments.optString("command").trim()
        "read" -> buildString {
            append("read ")
            append(arguments.optString("path").trim())
            val offset = arguments.takeIf { it.has("offset") }?.optInt("offset") ?: 0
            val limit = arguments.takeIf { it.has("limit") }?.optInt("limit")
            if (offset > 0 || limit != null) {
                append(" (offset=")
                append(offset)
                if (limit != null) {
                    append(", limit=")
                    append(limit)
                }
                append(')')
            }
        }
        "edit" -> {
            val path = arguments.optString("path").trim()
            val editCount = arguments.optJSONArray("edits")?.length()
                ?: if (arguments.has("oldText") || arguments.has("newText")) 1 else 0
            "edit $path${if (editCount > 0) " ($editCount edit${if (editCount == 1) "" else "s"})" else ""}"
        }
        "write" -> "write ${arguments.optString("path").trim()}"
        "grep" -> "grep ${arguments.optString("pattern").trim()} in ${arguments.optString("path").trim()}"
        "find" -> "find ${arguments.optString("pattern").trim()} in ${arguments.optString("path").trim()}"
        "ls" -> "ls ${arguments.optString("path").trim()}"
        "agent_display" -> summarizeAgentDisplayCommand(arguments)
        "chrome", "browser" -> summarizeChromeCommand(arguments)
        "tavily_search" -> "search ${arguments.optString("query").trim()}"
        "fetch_web_url" -> "fetch ${arguments.optString("url").trim()}"
        "aether_config_get",
        "aether_config_set",
        "aether_skill_manage",
        "aether_mcp_manage",
        "aether_termux_manage",
        "aether_agent_mode_manage",
        "aether_developer_manage" -> summarizeAetherToolCommand(toolName, arguments)
        else -> toolName
    }.trim()
}

internal fun formatArgumentDrivenTitle(
    isRunning: Boolean,
    progressiveVerb: String,
    completedVerb: String,
    subject: String,
    fallback: String,
): String {
    val normalizedSubject = subject.trim()
    val action = if (isRunning) progressiveVerb else completedVerb
    if (normalizedSubject.isBlank()) {
        return "$action $fallback"
    }

    return "$action ${normalizedSubject.take(72)}${if (normalizedSubject.length > 72) "..." else ""}"
}

internal fun formatAgentDisplayTitle(
    context: Context,
    isRunning: Boolean,
    arguments: JSONObject?,
): String {
    val action = arguments?.optString("action").orEmpty().lowercase()
    return when (action) {
        "list_apps", "apps", "installed_apps" -> formatArgumentDrivenTitle(
            isRunning = isRunning,
            progressiveVerb = context.getString(R.string.tool_title_reading),
            completedVerb = context.getString(R.string.tool_title_read),
            subject = arguments?.optString("query").orEmpty(),
            fallback = context.getString(R.string.tool_title_installed_apps_fallback),
        )
        "start" -> context.getString(if (isRunning) R.string.tool_title_starting_agent_mode_display else R.string.tool_title_started_agent_mode_display)
        "status" -> context.getString(if (isRunning) R.string.tool_title_checking_agent_mode_display else R.string.tool_title_checked_agent_mode_display)
        "launch" -> formatArgumentDrivenTitle(
            isRunning = isRunning,
            progressiveVerb = context.getString(R.string.tool_title_launching),
            completedVerb = context.getString(R.string.tool_title_launched),
            subject = arguments?.optString("target").orEmpty(),
            fallback = context.getString(R.string.tool_title_agent_mode_app_fallback),
        )
        "tap" -> context.getString(if (isRunning) R.string.tool_title_tapping_agent_mode_display else R.string.tool_title_tapped_agent_mode_display)
        "swipe" -> context.getString(if (isRunning) R.string.tool_title_swiping_agent_mode_display else R.string.tool_title_swiped_agent_mode_display)
        "key" -> formatArgumentDrivenTitle(
            isRunning = isRunning,
            progressiveVerb = context.getString(R.string.tool_title_pressing),
            completedVerb = context.getString(R.string.tool_title_pressed),
            subject = arguments?.optString("key").orEmpty(),
            fallback = context.getString(R.string.tool_title_agent_mode_key_fallback),
        )
        "text" -> context.getString(if (isRunning) R.string.tool_title_typing_agent_mode else R.string.tool_title_typed_agent_mode)
        "screenshot" -> context.getString(if (isRunning) R.string.tool_title_capturing_agent_mode_display else R.string.tool_title_captured_agent_mode_display)
        "stop" -> context.getString(if (isRunning) R.string.tool_title_stopping_agent_mode_display else R.string.tool_title_stopped_agent_mode_display)
        else -> context.getString(if (isRunning) R.string.tool_title_using_agent_mode_display else R.string.tool_title_used_agent_mode_display)
    }
}

internal fun formatAetherToolTitle(
    context: Context,
    toolName: String,
    isRunning: Boolean,
    arguments: JSONObject?,
): String {
    val action = arguments?.optString("action").orEmpty().trim()
    return when (toolName.lowercase()) {
        "aether_config_get" -> formatArgumentDrivenTitle(
            isRunning = isRunning,
            progressiveVerb = context.getString(R.string.tool_title_reading),
            completedVerb = context.getString(R.string.tool_title_read),
            subject = summarizeAetherCategories(arguments),
            fallback = context.getString(R.string.tool_title_aether_settings_fallback),
        )
        "aether_config_set" -> formatArgumentDrivenTitle(
            isRunning = isRunning,
            progressiveVerb = context.getString(R.string.tool_title_updating),
            completedVerb = context.getString(R.string.tool_title_updated),
            subject = arguments?.optString("category").orEmpty(),
            fallback = context.getString(R.string.tool_title_aether_settings_fallback),
        )
        "aether_skill_manage" -> when (action.lowercase()) {
            "install_remote" -> formatArgumentDrivenTitle(isRunning, context.getString(R.string.tool_title_installing), context.getString(R.string.tool_title_installed), arguments?.optString("url").orEmpty(), context.getString(R.string.tool_title_agent_skill_fallback))
            "remove" -> formatArgumentDrivenTitle(isRunning, context.getString(R.string.tool_title_removing), context.getString(R.string.tool_title_removed), optAetherString(arguments, "skill_id", "skillId"), context.getString(R.string.tool_title_agent_skill_fallback))
            "set_enabled" -> formatArgumentDrivenTitle(isRunning, context.getString(R.string.tool_title_updating), context.getString(R.string.tool_title_updated), optAetherString(arguments, "skill_id", "skillId"), context.getString(R.string.tool_title_agent_skill_fallback))
            else -> context.getString(if (isRunning) R.string.tool_title_reading_agent_skills else R.string.tool_title_read_agent_skills)
        }
        "aether_mcp_manage" -> when (action.lowercase()) {
            "upsert_streamable_http", "upsert_stdio" -> formatArgumentDrivenTitle(isRunning, context.getString(R.string.tool_title_saving), context.getString(R.string.tool_title_saved), optAetherString(arguments, "display_name", "displayName"), context.getString(R.string.tool_title_mcp_server_fallback))
            "remove" -> formatArgumentDrivenTitle(isRunning, context.getString(R.string.tool_title_removing), context.getString(R.string.tool_title_removed), optAetherString(arguments, "server_id", "serverId"), context.getString(R.string.tool_title_mcp_server_fallback))
            "set_enabled" -> formatArgumentDrivenTitle(isRunning, context.getString(R.string.tool_title_updating), context.getString(R.string.tool_title_updated), optAetherString(arguments, "server_id", "serverId"), context.getString(R.string.tool_title_mcp_server_fallback))
            else -> context.getString(if (isRunning) R.string.tool_title_reading_mcp_servers else R.string.tool_title_read_mcp_servers)
        }
        "aether_termux_manage" -> when (action.lowercase()) {
            "configure_root_access" -> context.getString(if (isRunning) R.string.tool_title_configuring_termux_root else R.string.tool_title_configured_termux_root)
            "inspect_root_setup" -> context.getString(if (isRunning) R.string.tool_title_checking_root_setup else R.string.tool_title_checked_root_setup)
            else -> context.getString(if (isRunning) R.string.tool_title_checking_termux_setup else R.string.tool_title_checked_termux_setup)
        }
        "aether_agent_mode_manage" -> when (action.lowercase()) {
            "set_authorization" -> context.getString(if (isRunning) R.string.tool_title_updating_agent_mode_authorization else R.string.tool_title_updated_agent_mode_authorization)
            "request_shizuku_permission" -> context.getString(if (isRunning) R.string.tool_title_requesting_shizuku_permission else R.string.tool_title_requested_shizuku_permission)
            "stop_display" -> context.getString(if (isRunning) R.string.tool_title_stopping_agent_mode_display else R.string.tool_title_stopped_agent_mode_display)
            "refresh_displays" -> context.getString(if (isRunning) R.string.tool_title_refreshing_agent_mode_displays else R.string.tool_title_refreshed_agent_mode_displays)
            else -> context.getString(if (isRunning) R.string.tool_title_checking_agent_mode_authorization else R.string.tool_title_checked_agent_mode_authorization)
        }
        "aether_developer_manage" -> context.getString(if (isRunning) R.string.tool_title_reading_aether_diagnostics else R.string.tool_title_read_aether_diagnostics)
        else -> context.getString(if (isRunning) R.string.tool_title_managing_aether else R.string.tool_title_managed_aether)
    }
}

internal fun summarizeAetherToolCommand(
    toolName: String,
    arguments: JSONObject,
): String {
    val action = arguments.optString("action").trim()
    return when (toolName.lowercase()) {
        "aether_config_get" -> "aether_config_get categories=${summarizeAetherCategories(arguments).ifBlank { "all" }}"
        "aether_config_set" -> "aether_config_set category=${arguments.optString("category").trim()} ${summarizeAetherSettingsPatch(arguments.optJSONObject("settings"))}".trim()
        "aether_skill_manage" -> buildString {
            append("aether_skill_manage action=")
            append(action.ifBlank { "list" })
            appendAetherKeyValue(arguments, "skill_id", "skillId")
            appendAetherKeyValue(arguments, "url")
            if (arguments.has("enabled")) append(" enabled=").append(arguments.optBoolean("enabled"))
        }.trim()
        "aether_mcp_manage" -> buildString {
            append("aether_mcp_manage action=")
            append(action.ifBlank { "list" })
            appendAetherKeyValue(arguments, "server_id", "serverId")
            appendAetherKeyValue(arguments, "display_name", "displayName")
            appendAetherKeyValue(arguments, "url")
            appendAetherKeyValue(arguments, "command")
            if (arguments.has("enabled")) append(" enabled=").append(arguments.optBoolean("enabled"))
        }.trim()
        "aether_termux_manage" -> "aether_termux_manage action=${action.ifBlank { "inspect_setup" }}"
        "aether_agent_mode_manage" -> buildString {
            append("aether_agent_mode_manage action=")
            append(action.ifBlank { "inspect_authorization" })
            if (arguments.has("enabled")) append(" enabled=").append(arguments.optBoolean("enabled"))
            appendAetherKeyValue(arguments, "method")
        }.trim()
        "aether_developer_manage" -> buildString {
            append("aether_developer_manage action=")
            append(action.ifBlank { "read_diagnostics" })
            appendAetherKeyValue(arguments, "include")
            appendAetherKeyValue(arguments, "max_chars", "maxChars")
        }.trim()
        else -> toolName
    }
}

internal fun summarizeAetherCategories(arguments: JSONObject?): String {
    val categories = arguments?.optJSONArray("categories") ?: return ""
    return buildList {
        for (index in 0 until categories.length()) {
            val value = categories.optString(index).trim()
            if (value.isNotBlank()) add(value)
        }
    }.joinToString(",")
}

internal fun summarizeAetherSettingsPatch(settings: JSONObject?): String {
    if (settings == null) return ""
    val keys = buildList {
        settings.keys().forEach { add(it) }
    }
    return if (keys.isEmpty()) "" else "fields=${keys.joinToString(",")}"
}

private fun optAetherString(
    arguments: JSONObject?,
    primary: String,
    secondary: String,
): String = arguments?.optString(primary).orEmpty().ifBlank {
    arguments?.optString(secondary).orEmpty()
}

internal fun StringBuilder.appendAetherKeyValue(
    arguments: JSONObject,
    primary: String,
    secondary: String = "",
) {
    val value = arguments.optString(primary).ifBlank {
        if (secondary.isBlank()) "" else arguments.optString(secondary)
    }.trim()
    if (value.isNotBlank()) {
        append(' ')
        append(primary)
        append('=')
        append(value.take(96))
        if (value.length > 96) append("...")
    }
}

internal fun summarizeAgentDisplayCommand(arguments: JSONObject?): String {
    if (arguments == null) return "agent_display"
    val action = arguments.optString("action").trim().ifBlank { "unknown" }
    return when (action.lowercase()) {
        "list_apps", "apps", "installed_apps" -> {
            val query = arguments.optString("query").trim()
            "agent_display list_apps${if (query.isBlank()) "" else " $query"}"
        }
        "launch" -> "agent_display launch ${arguments.optString("target").trim()}"
        "tap" -> "agent_display tap x=${arguments.optString("x").trim()} y=${arguments.optString("y").trim()}"
        "swipe" -> "agent_display swipe ${arguments.optString("x1").trim()},${arguments.optString("y1").trim()} -> ${arguments.optString("x2").trim()},${arguments.optString("y2").trim()} ${arguments.optString("duration_ms").ifBlank { arguments.optString("durationMs") }.trim()}ms"
        "key" -> "agent_display key ${arguments.optString("key").trim()}"
        "text" -> {
            val text = arguments.optString("text").trim()
            "agent_display text ${text.take(48)}${if (text.length > 48) "..." else ""}"
        }
        "start", "status", "screenshot", "stop" -> "agent_display $action"
        else -> "agent_display $action"
    }.trim()
}

internal fun buildAgentModeReplayTimeline(
    context: Context,
    messages: List<ChatMessage>,
): AgentModeReplayTimeline {
    val frames = mutableListOf<AgentModeReplayFrame>()
    val interleavedTextMessageIds = mutableSetOf<String>()
    var firstFrameMessageIndex = -1
    messages.forEachIndexed { index, message ->
        val messageFrames = buildAgentModeReplayFrames(context, message.replayToolInvocations())
        if (messageFrames.isNotEmpty()) {
            if (firstFrameMessageIndex < 0) {
                firstFrameMessageIndex = index
            }
            frames += messageFrames
        }
        if (message.text.isNotBlank() && frames.isNotEmpty() && messages.hasFutureAgentModeFrame(context, index + 1)) {
            frames[frames.lastIndex] = frames.last().copy(overlayText = message.text)
            interleavedTextMessageIds += message.id
        }
    }
    return AgentModeReplayTimeline(
        frames = frames,
        interleavedTextMessageIds = interleavedTextMessageIds,
        firstFrameMessageIndex = firstFrameMessageIndex,
    )
}

internal fun List<ChatMessage>.hasFutureAgentModeFrame(context: Context, startIndex: Int): Boolean =
    drop(startIndex).any { message ->
        buildAgentModeReplayFrames(context, message.replayToolInvocations()).isNotEmpty()
    }

internal fun ChatMessage.replayToolInvocations(): List<ChatToolInvocation> =
    (toolInvocations + reasoningTrace?.toolInvocations.orEmpty()).distinctBy(ChatToolInvocation::id)

internal fun buildAgentModeReplayFrames(
    context: Context,
    toolInvocations: List<ChatToolInvocation>,
): List<AgentModeReplayFrame> = buildList {
    toolInvocations.forEach { invocation ->
        if (
            !invocation.toolName.equals("agent_display", ignoreCase = true) &&
            !invocation.toolName.equals("chrome", ignoreCase = true) &&
            !invocation.toolName.equals("browser", ignoreCase = true)
        ) return@forEach
        val output = parseJsonObject(invocation.outputJson) ?: return@forEach
        if (!output.optBoolean("ok") || output.optString("mode") == "foreground") return@forEach
        val previewPath = output.optString("preview_path").ifBlank {
            output.optString("previewPath").ifBlank {
                output.optString("screenshot_path")
            }
        }
        if (previewPath.isBlank()) return@forEach
        add(
            AgentModeReplayFrame(
                previewPath = previewPath,
                width = output.optInt("width"),
                height = output.optInt("height"),
                cursorX = output.optionalInt("cursor_x", "cursorX"),
                cursorY = output.optionalInt("cursor_y", "cursorY"),
                overlayText = "",
                completedAtUptimeMillis = invocation.completedAtUptimeMillis ?: invocation.startedAtUptimeMillis,
                toolTitle = formatToolInvocationTitleLabel(
                    context = context,
                    toolInvocation = invocation,
                    isRunningOverride = true,
                    arguments = parseJsonObject(invocation.argumentsJson),
                ),
            )
        )
    }
}


internal fun agentModeReplayBackdropBrush(): Brush = Brush.linearGradient(
    colorStops = arrayOf(
        0.00f to Color(0xFFBEEBFF),
        0.22f to Color(0xFF75C7FF),
        0.44f to Color(0xFFD5E9FF),
        0.68f to Color(0xFF83B5FF),
        1.00f to Color(0xFF4E86F7),
    ),
    start = Offset.Zero,
    end = Offset(900f, 620f),
)

internal fun parseJsonObject(rawValue: String): JSONObject? {
    if (rawValue.isBlank()) return null
    return runCatching { JSONObject(rawValue) }.getOrNull()
}

internal fun JSONObject.optionalInt(vararg keys: String): Int? =
    keys.firstOrNull { has(it) && !isNull(it) }?.let { optInt(it) }

internal fun highlightBashCommand(command: String): AnnotatedString = buildAnnotatedString {
    appendStyled("$ ", SpanStyle(color = AetherSecondary, fontWeight = FontWeight.SemiBold))

    var expectsCommand = true

    bashCommandTokens(command).forEach { token ->
        val style = when {
            token.isBlank() -> null
            token in setOf("|", "||", "&&", ";", ">", "<", "(", ")") -> {
                expectsCommand = true
                SpanStyle(color = AetherOnSurfaceVariant)
            }
            token.startsWith("\"") || token.startsWith("'") -> SpanStyle(color = AetherTertiary)
            token.startsWith("$") -> SpanStyle(color = AetherPrimary)
            token.startsWith("-") -> SpanStyle(color = AetherSecondary)
            token.startsWith("/") || token.startsWith("~/") || token.startsWith("./") || token.startsWith("../") -> SpanStyle(color = AetherSecondary)
            expectsCommand -> {
                expectsCommand = false
                SpanStyle(color = AetherPrimary, fontWeight = FontWeight.SemiBold)
            }
            token.all(Char::isDigit) -> SpanStyle(color = AetherTertiary)
            else -> SpanStyle(color = AetherOnSurface)
        }
        appendStyled(token, style)
    }
}

internal fun highlightToolResult(result: String): AnnotatedString = buildAnnotatedString {
    val tokenPattern = Regex("""\s+|~?/[\w./-]+|\b\d+\b|[A-Za-z_][A-Za-z0-9_]*:|[^\s]+""")

    tokenPattern.findAll(result).forEach { match ->
        val token = match.value
        val lowerToken = token.lowercase()
        val style = when {
            token.isBlank() -> null
            lowerToken.contains("error") ||
                lowerToken.contains("failed") ||
                lowerToken.contains("denied") -> SpanStyle(color = AetherError, fontWeight = FontWeight.Medium)
            lowerToken.startsWith("http://") ||
                lowerToken.startsWith("https://") ||
                token.startsWith("/") ||
                token.startsWith("~/") ||
                token.contains("/") -> SpanStyle(color = AetherSecondary)
            token.all(Char::isDigit) -> SpanStyle(color = AetherTertiary)
            token.endsWith(":") -> SpanStyle(color = AetherOnSurfaceVariant, fontWeight = FontWeight.Medium)
            else -> SpanStyle(color = AetherOnSurface)
        }
        appendStyled(token, style)
    }
}

internal fun formatChromeTitle(
    context: Context,
    isRunning: Boolean,
    arguments: JSONObject?,
): String = when (arguments?.optString("action")?.trim()?.lowercase()) {
    "start" -> context.getString(
        if (isRunning) R.string.tool_title_starting_chrome else R.string.tool_title_started_chrome,
    )
    "status" -> context.getString(
        if (isRunning) R.string.tool_title_checking_chrome else R.string.tool_title_checked_chrome,
    )
    "navigate", "open" -> {
        val url = arguments?.optString("url").orEmpty().trim()
        if (url.isBlank()) {
            context.getString(
                if (isRunning) {
                    R.string.tool_title_navigating_chrome
                } else {
                    R.string.tool_title_navigated_chrome
                },
            )
        } else {
            context.getString(
                if (isRunning) {
                    R.string.tool_title_navigating_chrome_url
                } else {
                    R.string.tool_title_navigated_chrome_url
                },
                url.take(72) + if (url.length > 72) "..." else "",
            )
        }
    }
    "tap", "click" -> context.getString(
        if (isRunning) R.string.tool_title_tapping_chrome else R.string.tool_title_tapped_chrome,
    )
    "swipe", "scroll" -> context.getString(
        if (isRunning) R.string.tool_title_scrolling_chrome else R.string.tool_title_scrolled_chrome,
    )
    "text", "type" -> context.getString(
        if (isRunning) R.string.tool_title_typing_chrome else R.string.tool_title_typed_chrome,
    )
    "key" -> {
        val key = arguments?.optString("key").orEmpty().trim()
        if (key.isBlank()) {
            context.getString(
                if (isRunning) R.string.tool_title_pressing_chrome else R.string.tool_title_pressed_chrome,
            )
        } else {
            context.getString(
                if (isRunning) {
                    R.string.tool_title_pressing_chrome_key
                } else {
                    R.string.tool_title_pressed_chrome_key
                },
                key.take(32),
            )
        }
    }
    "back" -> context.getString(
        if (isRunning) R.string.tool_title_going_back_chrome else R.string.tool_title_went_back_chrome,
    )
    "forward" -> context.getString(
        if (isRunning) R.string.tool_title_going_forward_chrome else R.string.tool_title_went_forward_chrome,
    )
    "reload" -> context.getString(
        if (isRunning) R.string.tool_title_reloading_chrome else R.string.tool_title_reloaded_chrome,
    )
    "evaluate", "execute_js", "get_text", "get_page_info", "find_elements", "get_readable", "get_backbone", "wait_for_dom_stable" -> context.getString(
        if (isRunning) R.string.tool_title_evaluating_chrome else R.string.tool_title_evaluated_chrome,
    )
    "screenshot" -> context.getString(
        if (isRunning) R.string.tool_title_capturing_chrome else R.string.tool_title_captured_chrome,
    )
    "stop" -> context.getString(
        if (isRunning) R.string.tool_title_stopping_chrome else R.string.tool_title_stopped_chrome,
    )
    else -> context.getString(
        if (isRunning) R.string.tool_title_using_chrome else R.string.tool_title_used_chrome,
    )
}

internal fun summarizeChromeCommand(arguments: JSONObject?): String {
    if (arguments == null) return "chrome"
    val action = arguments.optString("action").trim().ifBlank { "unknown" }
    return when (action.lowercase()) {
        "navigate", "open" -> "browser navigate ${arguments.optString("url").trim()}"
        "tap", "click" -> arguments.optString("selector").trim().ifBlank {
            "browser click x=${arguments.optString("x").trim()} y=${arguments.optString("y").trim()}"
        }.let { value -> if (value.startsWith("browser ")) value else "browser click $value" }
        "swipe", "scroll" -> "browser scroll"
        "key" -> "browser key ${arguments.optString("key").trim()}"
        "text", "type" -> "browser type"
        "evaluate", "execute_js" -> "browser execute_js"
        else -> "browser $action"
    }.trim()
}

internal fun highlightTerminalTranscript(result: String): AnnotatedString = buildAnnotatedString {
    result.lineSequence().forEachIndexed { index, line ->
        if (index > 0) append('\n')
        if (line.startsWith("$ ")) {
            append(highlightBashCommand(line.removePrefix("$ ")))
        } else {
            append(highlightToolResult(line))
        }
    }
}

internal fun AnnotatedString.Builder.appendStyled(
    text: String,
    style: SpanStyle?,
) {
    if (style == null) {
        append(text)
        return
    }

    pushStyle(style)
    append(text)
    pop()
}

internal fun formatAttachmentSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024 -> String.format("%.1f KB", bytes / 1024f)
    else -> "$bytes B"
}

internal data class AttachmentTextPreview(
    val text: String,
    val isTruncated: Boolean,
)

internal data class ToolInvocationDetail(
    val command: String,
    val result: String?,
)

internal data class WebSourceMetadata(
    val domain: String,
    val url: String,
    val faviconUrl: String?,
)

internal data class AgentModeReplayFrame(
    val previewPath: String,
    val width: Int,
    val height: Int,
    val cursorX: Int?,
    val cursorY: Int?,
    val overlayText: String,
    val completedAtUptimeMillis: Long,
    val toolTitle: String,
)

internal data class AgentModeReplayTimeline(
    val frames: List<AgentModeReplayFrame>,
    val interleavedTextMessageIds: Set<String>,
    val firstFrameMessageIndex: Int,
)
