package com.zhousl.aether.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.Surface
import android.view.TextureView
import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.graphics.PathParser
import com.zhousl.aether.R
import com.zhousl.aether.data.InstalledSkill
import com.zhousl.aether.data.CreateExtensionSkillId
import com.zhousl.aether.data.AppLanguage
import com.zhousl.aether.data.AgentModeDisplayState
import com.zhousl.aether.data.AlpineChromeViewerUrl
import com.zhousl.aether.data.McpServerConfig
import com.zhousl.aether.data.McpTransportConfig
import com.zhousl.aether.data.ModelCatalogInfo
import com.zhousl.aether.data.PendingSessionInput
import com.zhousl.aether.data.ProviderModelOption
import com.zhousl.aether.data.SessionExecutionState
import com.zhousl.aether.data.SessionFollowUpMode
import com.zhousl.aether.data.quickActionLabel
import com.zhousl.aether.data.thinkingCatalogKey
import com.zhousl.aether.termux.TermuxSetupState
import com.zhousl.aether.platform.PlatformWebView
import com.zhousl.aether.ui.theme.AetherBackground
import com.zhousl.aether.ui.theme.AetherBackgroundGradientTop
import com.zhousl.aether.ui.theme.AetherOnSurface
import com.zhousl.aether.ui.theme.AetherOnSurfaceVariant
import com.zhousl.aether.ui.theme.AetherPrimary
import com.zhousl.aether.ui.theme.AetherScrim
import com.zhousl.aether.ui.theme.AetherSurface
import com.zhousl.aether.ui.theme.AetherSurfaceHigh
import com.zhousl.aether.ui.theme.AetherSurfaceHigher
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import org.json.JSONObject
import java.util.Locale

@Composable
internal fun ConversationEmptyState(
    modifier: Modifier = Modifier,
    inputFocused: Boolean,
    onStarterPromptSelected: (String) -> Unit,
) {
    AetherConversationEmptyState(
        modifier = modifier,
        welcomeLabel = stringResource(R.string.chat_welcome_help),
        analyzeImageLabel = stringResource(R.string.chat_analyze_image_chip),
        codeLabel = stringResource(R.string.chat_code_chip),
        helpWriteLabel = stringResource(R.string.chat_help_me_write_chip),
        summarizeFileLabel = stringResource(R.string.chat_summarize_file_chip),
        inputFocused = inputFocused,
        onStarterPromptSelected = onStarterPromptSelected,
    )
}

@Composable
internal fun ConversationThinkingIndicator() {
    ShimmerStatusText(
        text = stringResource(R.string.chat_thinking),
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
internal fun PendingAssistantTimeline(
    blocks: List<AssistantResponseBlock>,
    workspaceDirectory: String,
    allowRootImageRead: Boolean,
    onOpenLink: (String) -> Unit,
    pendingToolInvocationStateKey: String,
    pendingToolInvocations: List<ChatToolInvocation>,
    activeTurnStartedAtMillis: Long?,
    agentModeSelected: Boolean,
    agentModeDisplayState: AgentModeDisplayState,
    chromeSelected: Boolean,
    chromeDisplayState: AgentModeDisplayState,
    onAttachAgentModePreviewSurface: (Surface) -> Unit,
    onDetachAgentModePreviewSurface: (Surface) -> Unit,
) {
    val visiblePendingInvocations = pendingToolInvocations.filterNot {
        (agentModeDisplayState.isVirtualDisplay && it.isAgentModeDisplayInvocation()) || it.isChromeDisplayInvocation()
    }
    val blockAgentModeInvocations = blocks.flatMap { it.agentModeToolInvocations() }
    val pendingAgentModeInvocations = pendingToolInvocations.filter { it.isAgentModeDisplayInvocation() }
    val blockChromeInvocations = blocks.flatMap { it.chromeToolInvocations() }
    val pendingChromeInvocations = pendingToolInvocations.filter { it.isChromeDisplayInvocation() }
    val agentModePreviewVisible =
        agentModeSelected &&
            agentModeDisplayState.isActive &&
                    agentModeDisplayState.isVirtualDisplay &&
            (blockAgentModeInvocations.isNotEmpty() ||
                pendingAgentModeInvocations.isNotEmpty() ||
                agentModeDisplayState.latestPreviewPath.isNotBlank())
    val chromePreviewVisible =
        chromeSelected &&
            (chromeDisplayState.isActive || chromeDisplayState.latestPreviewPath.isNotBlank()) &&
            (blockChromeInvocations.isNotEmpty() ||
                pendingChromeInvocations.isNotEmpty() ||
                chromeDisplayState.latestPreviewPath.isNotBlank())
    val firstAgentModeBlockIndex = blocks.firstAgentModeBlockIndex().let { index ->
        if (index >= 0) index else if (agentModePreviewVisible) blocks.size else -1
    }
    val agentModeOverlayText = if (agentModePreviewVisible) {
        blocks.lastTextBlockAfterAgentMode().orEmpty().ifBlank {
            blocks.latestReasoningStatusAfterTool { it.isAgentModeDisplayInvocation() }
        }
    } else {
        ""
    }
    val chromeOverlayText = if (chromePreviewVisible) {
        blocks.latestReasoningStatusAfterTool { it.isChromeDisplayInvocation() }
    } else {
        ""
    }
    if (blocks.isEmpty()) {
        if (chromePreviewVisible) {
            AgentModePreviewPanel(
                displayState = chromeDisplayState,
                toolInvocation = pendingChromeInvocations.lastOrNull(),
                label = stringResource(R.string.chrome_label),
                contentDescription = stringResource(R.string.chrome_label),
                pendingText = stringResource(R.string.chat_chrome_preview_pending),
                useLiveSurface = false,
                overlayText = chromeOverlayText,
                onAttachSurface = {},
                onDetachSurface = {},
            )
        }
        if (agentModePreviewVisible) {
            AgentModePreviewPanel(
                displayState = agentModeDisplayState,
                toolInvocation = pendingAgentModeInvocations.lastOrNull(),
                overlayText = agentModeOverlayText,
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onOpenLink = onOpenLink,
                onAttachSurface = onAttachAgentModePreviewSurface,
                onDetachSurface = onDetachAgentModePreviewSurface,
            )
        } else if (!chromePreviewVisible && visiblePendingInvocations.isNotEmpty()) {
            val pendingToolsStartedAtMillis = visiblePendingInvocations
                .mapNotNull { it.startedAtMillis.takeIf { timestamp -> timestamp > 0L } }
                .plus(listOfNotNull(activeTurnStartedAtMillis?.takeIf { it > 0L }))
                .filter { it >= MinimumWallClockMillis }
                .minOrNull()
            val pendingToolsFallbackStartedRealtimeMillis = remember(pendingToolInvocationStateKey) {
                SystemClock.elapsedRealtime()
            }
            val pendingToolsDurationMillis by produceState(
                initialValue = runningWorkDurationMillis(
                    startedAtMillis = pendingToolsStartedAtMillis,
                    fallbackStartedRealtimeMillis = pendingToolsFallbackStartedRealtimeMillis,
                ),
                pendingToolsStartedAtMillis,
                pendingToolsFallbackStartedRealtimeMillis,
            ) {
                while (true) {
                    value = runningWorkDurationMillis(
                        startedAtMillis = pendingToolsStartedAtMillis,
                        fallbackStartedRealtimeMillis = pendingToolsFallbackStartedRealtimeMillis,
                    )
                    kotlinx.coroutines.delay(1_000L)
                }
            }
            AgentWorkingStatusHeader(
                title = formatWorkedSummaryTitle(pendingToolsDurationMillis),
            )
            ToolInvocationList(
                toolInvocations = visiblePendingInvocations,
                stateKey = pendingToolInvocationStateKey,
                autoExpand = true,
            )
        }
        return
    }

    if (chromePreviewVisible) {
        AgentModePreviewPanel(
            displayState = chromeDisplayState,
            toolInvocation = (blockChromeInvocations + pendingChromeInvocations).lastOrNull(),
            label = stringResource(R.string.chrome_label),
            contentDescription = stringResource(R.string.chrome_label),
            pendingText = stringResource(R.string.chat_chrome_preview_pending),
            useLiveSurface = false,
            overlayText = chromeOverlayText,
            onAttachSurface = {},
            onDetachSurface = {},
        )
    }
    if (agentModePreviewVisible) {
        AgentModePreviewPanel(
            displayState = agentModeDisplayState,
            toolInvocation = (blockAgentModeInvocations + pendingAgentModeInvocations).lastOrNull(),
            overlayText = agentModeOverlayText,
            workspaceDirectory = workspaceDirectory,
            allowRootImageRead = allowRootImageRead,
            onOpenLink = onOpenLink,
            onAttachSurface = onAttachAgentModePreviewSurface,
            onDetachSurface = onDetachAgentModePreviewSurface,
        )
        return
    }
    if (chromePreviewVisible) {
        return
    }

    val workStartedAtMillis = listOfNotNull(
        blocks.workStartedAtMillis(),
        activeTurnStartedAtMillis?.takeIf { it >= MinimumWallClockMillis },
    ).minOrNull()
    val fallbackWorkStartedRealtimeMillis = remember(activeTurnStartedAtMillis) {
        SystemClock.elapsedRealtime()
    }
    val workingDurationMillis by produceState(
        initialValue = runningWorkDurationMillis(
            startedAtMillis = workStartedAtMillis,
            fallbackStartedRealtimeMillis = fallbackWorkStartedRealtimeMillis,
        ),
        workStartedAtMillis,
        fallbackWorkStartedRealtimeMillis,
    ) {
        while (true) {
            value = runningWorkDurationMillis(
                startedAtMillis = workStartedAtMillis,
                fallbackStartedRealtimeMillis = fallbackWorkStartedRealtimeMillis,
            )
            kotlinx.coroutines.delay(1_000L)
        }
    }
    val shouldShowWorkingDisclosure = blocks.any { block ->
        when (block) {
            is AssistantResponseBlock.Text -> block.text.isNotBlank()
            is AssistantResponseBlock.ToolGroup -> block.toolInvocations.isNotEmpty()
            is AssistantResponseBlock.Reasoning -> hasVisibleReasoningStatus(block.trace)
            is AssistantResponseBlock.Status -> block.text.isNotBlank()
        }
    }

    if (shouldShowWorkingDisclosure) {
        AgentWorkingStatusHeader(
            title = formatWorkedSummaryTitle(workingDurationMillis),
        )
        blocks.forEachIndexed { index, block ->
            if (agentModePreviewVisible && index == firstAgentModeBlockIndex) {
                AgentModePreviewPanel(
                    displayState = agentModeDisplayState,
                    toolInvocation = (blockAgentModeInvocations + pendingAgentModeInvocations).lastOrNull()
                        ?: pendingToolInvocations.lastOrNull(),
                    overlayText = agentModeOverlayText,
                    workspaceDirectory = workspaceDirectory,
                    allowRootImageRead = allowRootImageRead,
                    onOpenLink = onOpenLink,
                    onAttachSurface = onAttachAgentModePreviewSurface,
                    onDetachSurface = onDetachAgentModePreviewSurface,
                )
            }
            PendingAssistantTimelineBlock(
                block = block,
                index = index,
                isLastBlock = index == blocks.lastIndex,
                agentModePreviewVisible = false,
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onOpenLink = onOpenLink,
                pendingToolInvocationStateKey = pendingToolInvocationStateKey,
                agentModeSelected = agentModeSelected,
                agentModeDisplayState = agentModeDisplayState,
                onAttachAgentModePreviewSurface = onAttachAgentModePreviewSurface,
                onDetachAgentModePreviewSurface = onDetachAgentModePreviewSurface,
            )
        }
    }
}

@Composable
internal fun PendingAssistantTimelineBlock(
    block: AssistantResponseBlock,
    index: Int,
    isLastBlock: Boolean,
    agentModePreviewVisible: Boolean,
    workspaceDirectory: String,
    allowRootImageRead: Boolean,
    onOpenLink: (String) -> Unit,
    pendingToolInvocationStateKey: String,
    agentModeSelected: Boolean,
    agentModeDisplayState: AgentModeDisplayState,
    onAttachAgentModePreviewSurface: (Surface) -> Unit,
    onDetachAgentModePreviewSurface: (Surface) -> Unit,
) {
    when (block) {
        is AssistantResponseBlock.Text -> {
            if (!agentModePreviewVisible) {
                PendingAssistantResponseBlock(
                    text = block.text,
                    workspaceDirectory = workspaceDirectory,
                    allowRootImageRead = allowRootImageRead,
                    onOpenLink = onOpenLink,
                )
            }
        }

        is AssistantResponseBlock.ToolGroup -> {
            val visibleInvocations = if (agentModePreviewVisible) {
                block.toolInvocations.filterNot { it.isAgentModeDisplayInvocation() }
            } else {
                block.toolInvocations
            }
            val shouldShowAgentModePreview =
                !agentModePreviewVisible &&
                    isLastBlock &&
                    agentModeSelected &&
                    agentModeDisplayState.isActive &&
                    agentModeDisplayState.isVirtualDisplay &&
                    block.toolInvocations.any { it.toolName.equals("agent_display", ignoreCase = true) }
            if (shouldShowAgentModePreview) {
                AgentModePreviewPanel(
                    displayState = agentModeDisplayState,
                    toolInvocation = block.toolInvocations.lastOrNull(),
                    overlayText = "",
                    workspaceDirectory = workspaceDirectory,
                    allowRootImageRead = allowRootImageRead,
                    onOpenLink = onOpenLink,
                    onAttachSurface = onAttachAgentModePreviewSurface,
                    onDetachSurface = onDetachAgentModePreviewSurface,
                )
            } else if (visibleInvocations.isNotEmpty()) {
                ToolInvocationList(
                    toolInvocations = visibleInvocations,
                    stateKey = "$pendingToolInvocationStateKey-${block.id}",
                    autoExpand = isLastBlock,
                )
            }
        }

        is AssistantResponseBlock.Reasoning -> {
            if (hasVisibleReasoningStatus(block.trace)) {
                ReasoningTraceStatus(
                    trace = block.trace,
                    onOpenLink = onOpenLink,
                )
            }
        }

        is AssistantResponseBlock.Status -> ReconnectingStatusCard(
            text = block.text,
            detail = block.detail,
        )
    }
}

internal fun AssistantResponseBlock.agentModeToolInvocations(): List<ChatToolInvocation> = when (this) {
    is AssistantResponseBlock.ToolGroup -> toolInvocations.filter { it.isAgentModeDisplayInvocation() }
    is AssistantResponseBlock.Reasoning -> trace.toolInvocations.filter { it.isAgentModeDisplayInvocation() }
    is AssistantResponseBlock.Text -> emptyList()
    is AssistantResponseBlock.Status -> emptyList()
}

internal fun AssistantResponseBlock.chromeToolInvocations(): List<ChatToolInvocation> = when (this) {
    is AssistantResponseBlock.ToolGroup -> toolInvocations.filter { it.isChromeDisplayInvocation() }
    is AssistantResponseBlock.Reasoning -> trace.toolInvocations.filter { it.isChromeDisplayInvocation() }
    is AssistantResponseBlock.Text -> emptyList()
    is AssistantResponseBlock.Status -> emptyList()
}

internal fun ChatToolInvocation.isAgentModeDisplayInvocation(): Boolean =
    toolName.equals("agent_display", ignoreCase = true)

internal fun ChatToolInvocation.isChromeDisplayInvocation(): Boolean =
    toolName.equals("chrome", ignoreCase = true) || toolName.equals("browser", ignoreCase = true)

internal fun List<AssistantResponseBlock>.firstAgentModeBlockIndex(): Int =
    indexOfFirst { it.agentModeToolInvocations().isNotEmpty() }

internal fun List<AssistantResponseBlock>.lastTextBlockAfterAgentMode(): String? {
    val firstAgentModeBlockIndex = firstAgentModeBlockIndex()
    if (firstAgentModeBlockIndex < 0) {
        return null
    }
    return drop(firstAgentModeBlockIndex + 1)
        .filterIsInstance<AssistantResponseBlock.Text>()
        .lastOrNull { it.text.isNotBlank() }
        ?.text
}

internal fun List<AssistantResponseBlock>.latestReasoningStatusAfterTool(
    predicate: (ChatToolInvocation) -> Boolean,
): String {
    val firstToolBlock = indexOfFirst { block ->
        when (block) {
            is AssistantResponseBlock.ToolGroup -> block.toolInvocations.any(predicate)
            is AssistantResponseBlock.Reasoning -> block.trace.toolInvocations.any(predicate)
            is AssistantResponseBlock.Text -> false
            is AssistantResponseBlock.Status -> false
        }
    }
    if (firstToolBlock < 0) return ""
    return drop(firstToolBlock).asReversed().firstNotNullOfOrNull { block ->
        val trace = (block as? AssistantResponseBlock.Reasoning)?.trace ?: return@firstNotNullOfOrNull null
        trace.latestStatusText.ifBlank {
            trace.chunks.lastOrNull { it.detail.isNotBlank() || it.title.isNotBlank() }
                ?.let { it.detail.ifBlank(it::title) }
                .orEmpty()
        }.takeIf(String::isNotBlank)
    }.orEmpty()
}

internal fun List<AssistantResponseBlock>.visibleText(): String =
    filterIsInstance<AssistantResponseBlock.Text>()
        .joinToString("\n\n") { it.text }

internal fun List<AssistantResponseBlock>.hasVisiblePendingWork(): Boolean =
    any { block ->
        when (block) {
            is AssistantResponseBlock.Text -> block.text.isNotBlank()
            is AssistantResponseBlock.ToolGroup -> block.toolInvocations.isNotEmpty()
            is AssistantResponseBlock.Reasoning -> hasVisibleReasoningStatus(block.trace)
            is AssistantResponseBlock.Status -> block.text.isNotBlank()
        }
    }

internal fun List<AssistantResponseBlock>.workStartedAtMillis(): Long? =
    flatMap { block ->
        when (block) {
            is AssistantResponseBlock.Text -> emptyList()
            is AssistantResponseBlock.Status -> emptyList()
            is AssistantResponseBlock.ToolGroup -> block.toolInvocations.mapNotNull {
                it.startedAtMillis.takeIf { timestamp -> timestamp > 0L }
            }
            is AssistantResponseBlock.Reasoning -> buildList {
                block.trace.startedAtMillis.takeIf { it > 0L }?.let(::add)
                block.trace.chunks.forEach { chunk ->
                    chunk.createdAtMillis.takeIf { it > 0L }?.let(::add)
                }
                block.trace.toolInvocations.forEach { invocation ->
                    invocation.startedAtMillis.takeIf { it > 0L }?.let(::add)
                }
            }
        }
    }
        .filter { it >= MinimumWallClockMillis }
        .minOrNull()

internal fun runningWorkDurationMillis(
    startedAtMillis: Long?,
    fallbackStartedRealtimeMillis: Long,
    nowMillis: Long = System.currentTimeMillis(),
    nowRealtimeMillis: Long = SystemClock.elapsedRealtime(),
): Long =
    if (startedAtMillis != null) {
        (nowMillis - startedAtMillis).coerceAtLeast(1_000L)
    } else {
        (nowRealtimeMillis - fallbackStartedRealtimeMillis).coerceAtLeast(1_000L)
    }

internal fun buildConversationListItems(
    messages: List<ChatMessage>,
): List<ConversationListItem> = buildList {
    var index = 0
    while (index < messages.size) {
        val message = messages[index]
        when (message.displayKind) {
            MessageDisplayKind.HiddenContext -> {
                index += 1
                continue
            }

            MessageDisplayKind.CompactStatus -> {
                add(ConversationListItem.CompactStatus(message))
                index += 1
                continue
            }

            MessageDisplayKind.Standard -> Unit
        }
        val responseGroupId = message.responseGroupId
        if (
            message.author == MessageAuthor.Agent &&
            (!responseGroupId.isNullOrBlank() || isLegacyAssistantGroupStart(messages, index))
        ) {
            val groupedMessages = buildList {
                var groupIndex = index
                while (groupIndex < messages.size) {
                    val candidate = messages[groupIndex]
                    if (candidate.author != MessageAuthor.Agent) {
                        break
                    }
                    val matchesGroup = if (!responseGroupId.isNullOrBlank()) {
                        candidate.responseGroupId == responseGroupId
                    } else {
                        val offset = groupIndex - index
                        candidate.responseGroupId.isNullOrBlank() &&
                            candidate.createdAtMillis == message.createdAtMillis + offset
                    }
                    if (!matchesGroup) {
                        break
                    }
                    add(candidate)
                    groupIndex += 1
                }
            }
            if (groupedMessages.isNotEmpty()) {
                add(ConversationListItem.AssistantGroup(groupedMessages))
                index += groupedMessages.size
                continue
            }
        }
        add(ConversationListItem.Message(message))
        index += 1
    }
}

internal data class ConversationTimelineTarget(
    val listItemIndex: Int,
    val entry: ConversationTimelineEntry,
)

internal fun buildConversationTimelineTargets(
    items: List<ConversationListItem>,
): List<ConversationTimelineTarget> = buildList {
    items.forEachIndexed { itemIndex, item ->
        val userMessage = (item as? ConversationListItem.Message)
            ?.message
            ?.takeIf { it.author == MessageAuthor.User }
            ?: return@forEachIndexed
        val assistantPreview = buildString {
            var followingIndex = itemIndex + 1
            while (followingIndex < items.size) {
                when (val following = items[followingIndex]) {
                    is ConversationListItem.Message -> {
                        if (following.message.author == MessageAuthor.User) break
                        if (following.message.text.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append(following.message.text.trim())
                        }
                    }

                    is ConversationListItem.AssistantGroup -> {
                        following.messages.forEach { message ->
                            if (message.text.isNotBlank()) {
                                if (isNotEmpty()) append("\n")
                                append(message.text.trim())
                            }
                        }
                    }

                    is ConversationListItem.CompactStatus -> Unit
                }
                followingIndex += 1
            }
        }
        add(
            ConversationTimelineTarget(
                listItemIndex = itemIndex + 1,
                entry = ConversationTimelineEntry(
                    key = userMessage.id,
                    userPreview = userMessage.text.trim().ifBlank {
                        userMessage.attachments.joinToString(", ") { it.name }
                    },
                    assistantPreview = assistantPreview,
                ),
            )
        )
    }
}

internal data class CompactCommandSuggestion(
    val percent: Int?,
)

internal fun compactCommandSuggestion(messages: List<ChatMessage>): CompactCommandSuggestion {
    val visibleMessages = messages.filter {
        it.displayKind != MessageDisplayKind.HiddenContext &&
            it.displayKind != MessageDisplayKind.CompactStatus
    }
    if (visibleMessages.size < 2) return CompactCommandSuggestion(percent = null)
    val estimatedChars = visibleMessages.sumOf { message ->
        message.text.length +
            message.attachments.sumOf { attachment ->
                attachment.name.length + attachment.mimeType.length + attachment.workspacePath.length
            } +
            message.toolInvocations.sumOf { invocation ->
                invocation.toolName.length + invocation.argumentsJson.length + invocation.outputJson.length
            }
    }
    val percent = ((estimatedChars * 100L) / 120_000L).toInt().coerceIn(1, 100)
    return CompactCommandSuggestion(percent = percent)
}

@Composable
internal fun CompactStatusDivider(
    text: String,
    isRunning: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(AetherOnSurfaceVariant.copy(alpha = 0.08f)),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.Check,
                contentDescription = null,
                tint = AetherOnSurfaceVariant.copy(alpha = 0.82f),
                modifier = Modifier.size(15.dp),
            )
            if (isRunning) {
                ShimmerStatusText(
                    text = text,
                    modifier = Modifier.widthIn(max = 190.dp),
                    travelDurationMillis = 2200,
                    pauseDurationMillis = 700,
                )
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = AetherOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(AetherOnSurfaceVariant.copy(alpha = 0.08f)),
        )
    }
}

@Composable
internal fun CompactCommandSuggestion(
    text: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(AetherSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = AetherOnSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = stringResource(R.string.chat_compact),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = AetherOnSurface,
            maxLines = 1,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = AetherOnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun SlashCommandSuggestionRow(
    suggestion: SlashCommandSuggestion,
    detail: String,
    input: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(AetherSurfaceHigh.copy(alpha = 0.92f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = when (suggestion.icon) {
                SlashCommandIcon.Skill -> Icons.Rounded.AutoAwesome
                SlashCommandIcon.Extension -> Icons.Rounded.Extension
                SlashCommandIcon.Command -> Icons.Rounded.Compress
            },
            contentDescription = null,
            tint = AetherOnSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = slashHighlightedName(suggestion.command, input),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = AetherOnSurface,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = AetherOnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
        )
    }
}

internal fun isLegacyAssistantGroupStart(
    messages: List<ChatMessage>,
    index: Int,
): Boolean {
    val message = messages.getOrNull(index) ?: return false
    if (
        message.author != MessageAuthor.Agent ||
        !message.responseGroupId.isNullOrBlank()
    ) {
        return false
    }
    val next = messages.getOrNull(index + 1) ?: return false
    return next.author == MessageAuthor.Agent &&
        next.responseGroupId.isNullOrBlank() &&
        next.createdAtMillis == message.createdAtMillis + 1
}
