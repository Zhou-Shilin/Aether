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
import androidx.compose.material3.CircularProgressIndicator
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

internal sealed interface ConversationListItem {
    val key: String

    data class Message(
        val message: ChatMessage,
    ) : ConversationListItem {
        override val key: String = message.id
    }

    data class AssistantGroup(
        val messages: List<ChatMessage>,
    ) : ConversationListItem {
        override val key: String = messages.firstOrNull()?.responseGroupId
            ?: messages.firstOrNull()?.id
            ?: "assistant-group"
    }

    data class CompactStatus(
        val message: ChatMessage,
    ) : ConversationListItem {
        override val key: String = message.id
    }
}

internal val ConversationTopFadeHeight = 42.dp
internal val ComposerCardShape = RoundedCornerShape(26.dp)
internal val ComposerFocusedCardShape = RoundedCornerShape(28.dp)
internal val ComposerPlusMenuMaxHeight = 372.dp
internal const val ComposerPopupActionDelayMillis = 240L
internal const val MinimumWallClockMillis = 946_684_800_000L
internal val ChatGptControlShadow = Color(0x14000000)
internal val ChatGptComposerShadow = Color(0x18000000)
internal val ChatGptPurple = Color(0xFF9B5CFF)
internal val ChatGptMotionEasing = CubicBezierEasing(0.22f, 0.84f, 0.18f, 1f)

internal enum class PendingGenerationIndicator {
    None,
    Thinking,
    Status,
}

internal fun pendingGenerationIndicator(
    isSending: Boolean,
    pendingAssistantText: String,
    pendingStatusText: String,
    hasVisiblePendingReasoning: Boolean = false,
    hasVisiblePendingWork: Boolean = false,
    lastVisibleMessageAuthor: MessageAuthor? = null,
): PendingGenerationIndicator = when {
    !isSending -> PendingGenerationIndicator.None
    pendingStatusText.isNotBlank() -> PendingGenerationIndicator.Status
    hasVisiblePendingReasoning -> PendingGenerationIndicator.None
    hasVisiblePendingWork -> PendingGenerationIndicator.None
    lastVisibleMessageAuthor == MessageAuthor.Agent -> PendingGenerationIndicator.None
    pendingAssistantText.isBlank() -> PendingGenerationIndicator.Thinking
    else -> PendingGenerationIndicator.None
}

internal fun shouldRenderPendingGenerationBlock(
    isSending: Boolean,
    pendingResponseBlocks: List<AssistantResponseBlock>,
    pendingToolInvocations: List<ChatToolInvocation>,
    pendingStatusText: String,
    lastVisibleAgentText: String?,
): Boolean {
    val hasPendingContent = pendingResponseBlocks.isNotEmpty() ||
        pendingToolInvocations.isNotEmpty() ||
        isSending
    if (!hasPendingContent) return false

    val pendingText = pendingResponseBlocks.visibleText().trim()
    val lastAgentText = lastVisibleAgentText?.trim().orEmpty()
    val isCommittedTextEcho = pendingText.isNotBlank() &&
        lastAgentText.isNotBlank() &&
        pendingText == lastAgentText &&
        pendingToolInvocations.isEmpty() &&
        pendingStatusText.isBlank()
    return !isCommittedTextEcho
}

internal fun hasVisibleReasoningStatus(trace: ReasoningTrace): Boolean =
    trace.latestStatusText.isNotBlank() ||
        trace.rawText.isNotBlank() ||
        trace.hasTimelineContent ||
        trace.completedAtMillis != null

internal fun topOverlayBodyGradient(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to AetherBackground.copy(alpha = 0.98f),
        0.28f to AetherBackground.copy(alpha = 0.92f),
        0.58f to AetherBackground.copy(alpha = 0.52f),
        0.82f to AetherBackground.copy(alpha = 0.18f),
        1.0f to Color.Transparent,
    )
)

internal fun topOverlayTailGradient(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to AetherBackground.copy(alpha = 0.10f),
        0.42f to AetherBackground.copy(alpha = 0.04f),
        1.0f to Color.Transparent,
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationScreen(
    conversationStateKey: String,
    messages: List<ChatMessage>,
    workspaceDirectory: String,
    pendingToolInvocations: List<ChatToolInvocation>,
    pendingToolInvocationStateKey: String,
    pendingResponseBlocks: List<AssistantResponseBlock>,
    pendingAssistantText: String,
    pendingStatusText: String,
    pendingStatusDetail: String,
    activeTurnStartedAtMillis: Long?,
    isCompacting: Boolean,
    hasOlderMessages: Boolean = false,
    isLoadingOlderMessages: Boolean = false,
    onLoadOlderMessages: () -> Unit = {},
    pendingInputs: List<PendingSessionInput>,
    inputValue: String,
    draftAttachments: List<ChatAttachment>,
    modelOptions: List<ProviderModelOption>,
    modelCatalogInfo: Map<String, ModelCatalogInfo>,
    selectedModelKey: String,
    reasoningEffort: String,
    thinkingLevelsByProviderModel: Map<String, List<String>>,
    thinkingLevelClampsByProviderModel: Map<String, Map<String, String>>,
    availableSkills: List<InstalledSkill>,
    availableMcpServers: List<McpServerConfig>,
    selectedSkillIds: List<String>,
    selectedMcpServerIds: List<String>,
    agentModeAvailable: Boolean,
    agentModeSelected: Boolean,
    agentModeDisplayState: AgentModeDisplayState,
    chromeAvailable: Boolean,
    chromeSelected: Boolean,
    chromeDisplayState: AgentModeDisplayState,
    allowRootImageRead: Boolean = false,
    isEditing: Boolean,
    termuxSetupState: TermuxSetupState,
    showStarterPromptHint: Boolean,
    showTermuxSetupNotice: Boolean,
    showSessionStats: Boolean = true,
    onInputChanged: (String) -> Unit,
    onModelSelected: (String, (Boolean) -> Unit) -> Unit,
    onModelSelectorOpened: () -> Unit,
    onReasoningEffortSelected: (String) -> Unit,
    onRemoveDraftAttachment: (String) -> Unit,
    onSetSkillSelected: (String, Boolean) -> Unit,
    onSetMcpServerSelected: (String, Boolean) -> Unit,
    onSetAgentModeSelected: (Boolean) -> Unit,
    onToggleAgentModeSelected: () -> Unit,
    onSetChromeSelected: (Boolean) -> Unit,
    onCancelEdit: () -> Unit,
    onSend: () -> Unit,
    onQueueFollowUp: () -> Unit,
    onSteerFollowUp: () -> Unit,
    onMenu: () -> Unit,
    onNewChat: () -> Unit,
    onPickImages: () -> Unit,
    onPickFiles: () -> Unit,
    onSaveAttachment: (ChatAttachment) -> Unit,
    onOpenLink: (String) -> Unit,
    onEditMessage: (String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onRedoAgentMessage: (String) -> Unit,
    onRetryUserMessage: (String) -> Unit,
    onSwitchUserMessageBranch: (String, Int) -> Unit,
    onCopyMessage: (ChatMessage) -> Unit,
    onRequestTermuxPermission: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onOpenTermuxSettings: () -> Unit,
    onOpenTermux: () -> Unit,
    onInstallTermux: () -> Unit,
    onRefreshTermuxSetup: () -> Unit,
    onAttachAgentModePreviewSurface: (Surface) -> Unit,
    onDetachAgentModePreviewSurface: (Surface) -> Unit,
    onPauseGeneration: () -> Unit,
    onDismissTermuxSetupNotice: () -> Unit,
    onDismissStarterPromptHint: () -> Unit,
    isSending: Boolean,
) {
    val scope = rememberCoroutineScope()
    val conversationItems = remember(messages) { buildConversationListItems(messages) }
    val listState = rememberSaveable(
        conversationStateKey,
        saver = LazyListState.Saver,
    ) {
        LazyListState(
            firstVisibleItemIndex = if (conversationItems.isNotEmpty()) conversationItems.size else 0,
        )
    }
    val timelineTargets = remember(conversationItems) {
        buildConversationTimelineTargets(conversationItems)
    }
    val currentTimelineIndex by remember(listState, timelineTargets) {
        derivedStateOf {
            if (timelineTargets.isEmpty()) {
                0
            } else {
                val layout = listState.layoutInfo
                val firstVisibleIndex = layout.visibleItemsInfo.firstOrNull()?.index ?: 0
                val probe = layout.viewportStartOffset +
                    (layout.viewportEndOffset - layout.viewportStartOffset) * 0.28f
                timelineTargets.indexOfLast { target ->
                    target.listItemIndex < firstVisibleIndex ||
                        layout.visibleItemsInfo.firstOrNull { it.index == target.listItemIndex }
                            ?.let { it.offset <= probe } == true
                }.coerceAtLeast(0)
            }
        }
    }
    val compactSuggestion = remember(messages) { compactCommandSuggestion(messages) }
        val sessionStats = remember(messages, compactSuggestion.percent) {
        buildConversationSessionStats(messages, compactSuggestion.percent)
    }
    val compactSuggestionText = compactSuggestion.percent?.let { percent ->
        stringResource(R.string.chat_compact_thread_context_percent, "$percent%")
    } ?: stringResource(R.string.chat_compact_thread_context)
    val lastVisibleMessageAuthor = remember(messages) {
        messages.lastOrNull { message ->
            message.displayKind == MessageDisplayKind.Standard
        }?.author
    }
    val lastVisibleAgentText = remember(messages) {
        messages.lastOrNull { message ->
            message.displayKind == MessageDisplayKind.Standard &&
                message.author == MessageAuthor.Agent
        }?.text
    }
    var previewAttachment by remember { mutableStateOf<ChatAttachment?>(null) }
    var shouldAutoFollow by rememberSaveable(conversationStateKey) { mutableStateOf(true) }
    var topBarBodyHeightPx by remember { mutableIntStateOf(0) }
    var composerBodyHeightPx by remember { mutableIntStateOf(0) }
    var pendingGenerationHeightPx by remember { mutableIntStateOf(0) }
    var composerFocused by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val fallbackTopBarBodyHeight = with(density) {
        WindowInsets.statusBars.getTop(this).toDp() + 68.dp
    }
    val topBarBodyHeight = with(density) {
        if (topBarBodyHeightPx > 0) topBarBodyHeightPx.toDp() else fallbackTopBarBodyHeight
    }
    val composerBodyHeight = with(density) {
        if (composerBodyHeightPx > 0) composerBodyHeightPx.toDp() else 112.dp
    }
    val imeBottom = with(density) {
        WindowInsets.ime.getBottom(this).toDp()
    }
    val animatedImeBottom by animateDpAsState(
        targetValue = imeBottom,
        animationSpec = tween(durationMillis = 260, easing = ChatGptMotionEasing),
        label = "conversation_empty_ime_bottom",
    )
    val animatedImeBottomPx = with(density) { animatedImeBottom.roundToPx() }
    val conversationScrollConnection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    shouldAutoFollow = listState.isAtConversationBottom()
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                shouldAutoFollow = listState.isAtConversationBottom()
                return Velocity.Zero
            }
        }
    }

    var didInitialBottomScroll by remember(conversationStateKey) {
        mutableStateOf(conversationItems.isNotEmpty())
    }
    var previousFirstItemKey by remember(conversationStateKey) {
        mutableStateOf(conversationItems.firstOrNull()?.key)
    }
    var previousConversationItemCount by remember(conversationStateKey) {
        mutableIntStateOf(conversationItems.size)
    }
    val latestOnLoadOlderMessages by rememberUpdatedState(onLoadOlderMessages)

    suspend fun scrollToConversationBottom() {
        val lastItemIndex = listState.layoutInfo.totalItemsCount - 1
        if (lastItemIndex >= 0) {
            listState.scrollToItem(lastItemIndex)
        }
    }

    LaunchedEffect(conversationItems) {
        val newFirstKey = conversationItems.firstOrNull()?.key
        val prevFirstKey = previousFirstItemKey
        val prevCount = previousConversationItemCount
        if (
            prevFirstKey != null &&
            newFirstKey != null &&
            newFirstKey != prevFirstKey &&
            conversationItems.size > prevCount
        ) {
            val shiftedIndex = conversationItems.indexOfFirst { it.key == prevFirstKey }
            if (shiftedIndex > 0) {
                listState.scrollToItem(
                    index = listState.firstVisibleItemIndex + shiftedIndex,
                    scrollOffset = listState.firstVisibleItemScrollOffset,
                )
            }
        }
        previousFirstItemKey = newFirstKey
        previousConversationItemCount = conversationItems.size
    }

    LaunchedEffect(listState, shouldAutoFollow, animatedImeBottomPx, composerBodyHeightPx) {
        if (!shouldAutoFollow) return@LaunchedEffect
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()
            listOf(
                layoutInfo.totalItemsCount,
                lastVisibleItem?.index ?: -1,
                lastVisibleItem?.offset ?: 0,
                lastVisibleItem?.size ?: 0,
            )
        }
            .distinctUntilChanged()
            .collect {
                if (
                    shouldAutoFollow &&
                    !listState.isScrollInProgress &&
                    listState.layoutInfo.totalItemsCount > 0
                ) {
                    scrollToConversationBottom()
                    didInitialBottomScroll = true
                }
            }
    }
    val autoFollowContentKey = remember(
        conversationItems,
        pendingInputs,
        pendingResponseBlocks,
        pendingAssistantText,
        pendingToolInvocations,
        pendingStatusText,
        pendingStatusDetail,
        isCompacting,
        isSending,
    ) {
        buildString {
            append(conversationItems.lastOrNull()?.key.orEmpty())
            append('|')
            append(pendingInputs.joinToString("|") { "${it.id}:${it.preview.length}:${it.attachmentCount}" })
            append('|')
            append(
                pendingResponseBlocks.joinToString("|") { block ->
                    when (block) {
                        is AssistantResponseBlock.Text -> "${block.id}:text:${block.text.length}"
                        is AssistantResponseBlock.ToolGroup -> block.toolInvocations.joinToString(
                            prefix = "${block.id}:tools:",
                            separator = ",",
                        ) { invocation ->
                            "${invocation.id}:${invocation.isRunning}:${invocation.outputJson.length}"
                        }
                        is AssistantResponseBlock.Reasoning -> buildString {
                            append("${block.id}:reasoning:")
                            append(block.trace.rawText.length)
                            append(':')
                            append(block.trace.latestStatusText.length)
                            append(':')
                            append(block.trace.completedAtMillis ?: 0L)
                            append(':')
                            append(block.trace.chunks.joinToString(",") { chunk ->
                                "${chunk.id}:${chunk.title.length}:${chunk.detail.length}:${chunk.isPending}:${chunk.timelineOrder}"
                            })
                            append(':')
                            append(block.trace.toolInvocations.joinToString(",") { invocation ->
                                "${invocation.id}:${invocation.isRunning}:${invocation.outputJson.length}:${invocation.startedAtMillis}:${invocation.completedAtMillis ?: 0L}:${invocation.timelineOrder}"
                            })
                        }
                        is AssistantResponseBlock.Status ->
                            "${block.id}:status:${block.text}:${block.detail}"
                    }
                }
            )
            append('|')
            append(pendingAssistantText.length)
            append('|')
            append(
                pendingToolInvocations.joinToString("|") { invocation ->
                    "${invocation.id}:${invocation.isRunning}:${invocation.outputJson.length}"
                }
            )
            append('|')
            append(pendingStatusText)
            append('|')
            append(pendingStatusDetail)
            append('|')
            append(isCompacting)
            append('|')
            append(isSending)
        }
    }
    LaunchedEffect(
        autoFollowContentKey,
        pendingGenerationHeightPx,
        animatedImeBottomPx,
        composerBodyHeightPx,
        shouldAutoFollow,
    ) {
        if (!shouldAutoFollow || listState.layoutInfo.totalItemsCount == 0) return@LaunchedEffect
        withFrameNanos { }
        if (shouldAutoFollow && !listState.isScrollInProgress) {
            scrollToConversationBottom()
            didInitialBottomScroll = true
        }
    }
    LaunchedEffect(
        listState,
        conversationStateKey,
        hasOlderMessages,
        isLoadingOlderMessages,
        didInitialBottomScroll,
    ) {
        if (!hasOlderMessages || isLoadingOlderMessages || !didInitialBottomScroll) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex to listState.layoutInfo.totalItemsCount }
            .distinctUntilChanged()
            .collect { (firstVisibleIndex, totalItemsCount) ->
                if (totalItemsCount > 0 && firstVisibleIndex <= 4 && !isLoadingOlderMessages && hasOlderMessages) {
                    latestOnLoadOlderMessages()
                }
            }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AetherBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(AetherBackgroundGradientTop, AetherBackground, AetherSurface)
                    )
                )
                .padding(innerPadding)
        ) {
            if (messages.isEmpty()) {
                AetherExtensionSlot(
                    slot = AetherExtensionSlotChatEmpty,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = topBarBodyHeight + 12.dp,
                        ),
                )
            } else {
                StreamingRevealHost(conversationKey = conversationStateKey) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(conversationScrollConnection),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = topBarBodyHeight + 10.dp,
                        bottom = composerBodyHeight + animatedImeBottom + 28.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    item(key = "aether-extension-chat-list-start") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            AetherExtensionSlot(AetherExtensionSlotChatListStart)
                            if (isLoadingOlderMessages) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = AetherOnSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                            }
                        }
                    }
                    items(conversationItems, key = { it.key }) { item ->
                        when (item) {
                            is ConversationListItem.Message -> {
                                val message = item.message
                                ConversationMessageBubble(
                                    message = message,
                                    actionsEnabled = !isSending,
                                    workspaceDirectory = workspaceDirectory,
                                    allowRootImageRead = allowRootImageRead,
                                    onOpenAttachment = { previewAttachment = it },
                                    onOpenLink = onOpenLink,
                                    onEdit = { onEditMessage(message.id) },
                                    onDelete = { onDeleteMessage(message.id) },
                                    onCopy = { onCopyMessage(message) },
                                    onRedo = { onRedoAgentMessage(message.id) },
                                    onRetry = { onRetryUserMessage(message.id) },
                                    onSwitchBranch = { delta -> onSwitchUserMessageBranch(message.id, delta) },
                                    sessionTotalTokens = sessionStats.totalTokens,
                                )
                            }

                            is ConversationListItem.AssistantGroup -> {
                                val lastMessage = item.messages.last()
                                ConversationAssistantGroupBubble(
                                    rawMessages = item.messages,
                                    actionsEnabled = !isSending,
                                    workspaceDirectory = workspaceDirectory,
                                    allowRootImageRead = allowRootImageRead,
                                    onOpenAttachment = { previewAttachment = it },
                                    onOpenLink = onOpenLink,
                                    onCopy = {
                                        onCopyMessage(
                                            lastMessage.copy(
                                                text = item.messages.joinToString("\n\n") { message -> message.text }
                                                    .trim(),
                                            )
                                        )
                                    },
                                    onRedo = { onRedoAgentMessage(lastMessage.id) },
                                    onDelete = { onDeleteMessage(lastMessage.id) },
                                    sessionTotalTokens = sessionStats.totalTokens,
                                )
                            }

                            is ConversationListItem.CompactStatus -> {
                                CompactStatusDivider(text = item.message.text.ifBlank { stringResource(R.string.chat_context_compacted) })
                            }
                        }
                    }
                    if (isCompacting) {
                        item(key = "compact-running-status") {
                            CompactStatusDivider(
                                text = stringResource(R.string.chat_compacting_context),
                                isRunning = true,
                            )
                        }
                    }
                    if (
                        shouldRenderPendingGenerationBlock(
                            isSending = isSending,
                            pendingResponseBlocks = pendingResponseBlocks,
                            pendingToolInvocations = pendingToolInvocations,
                            pendingStatusText = pendingStatusText,
                            lastVisibleAgentText = lastVisibleAgentText,
                        )
                    ) {
                        item(key = "pending-generation-block") {
                            val indicator = pendingGenerationIndicator(
                                isSending = isSending,
                                pendingAssistantText = pendingAssistantText,
                                pendingStatusText = pendingStatusText,
                                hasVisiblePendingWork = pendingResponseBlocks.hasVisiblePendingWork() ||
                                    pendingToolInvocations.isNotEmpty(),
                                lastVisibleMessageAuthor = lastVisibleMessageAuthor,
                                hasVisiblePendingReasoning = pendingResponseBlocks.any {
                                    it is AssistantResponseBlock.Reasoning &&
                                        hasVisibleReasoningStatus(it.trace)
                                },
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged { pendingGenerationHeightPx = it.height }
                                    .animateContentSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PendingAssistantTimeline(
                                    blocks = pendingResponseBlocks,
                                    workspaceDirectory = workspaceDirectory,
                                    allowRootImageRead = allowRootImageRead,
                                    onOpenLink = onOpenLink,
                                    pendingToolInvocationStateKey = pendingToolInvocationStateKey,
                                    pendingToolInvocations = pendingToolInvocations,
                                    activeTurnStartedAtMillis = activeTurnStartedAtMillis,
                                    agentModeSelected = agentModeSelected,
                                    agentModeDisplayState = agentModeDisplayState,
                                    chromeSelected = chromeSelected,
                                    chromeDisplayState = chromeDisplayState,
                                    onAttachAgentModePreviewSurface = onAttachAgentModePreviewSurface,
                                    onDetachAgentModePreviewSurface = onDetachAgentModePreviewSurface,
                                )
                                when (indicator) {
                                    PendingGenerationIndicator.Thinking -> {
                                        ConversationThinkingIndicator()
                                    }

                                    PendingGenerationIndicator.Status -> {
                                        ReconnectingStatusCard(
                                            text = pendingStatusText,
                                            detail = pendingStatusDetail,
                                            isRunning = true,
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                    }

                                    PendingGenerationIndicator.None -> Unit
                                }
                            }
                        }
                    }
                    items(pendingInputs, key = { it.id }) { pendingInput ->
                        PendingSessionInputBubble(pendingInput = pendingInput)
                    }
                    item(key = "aether-extension-chat-list-end") {
                        AetherExtensionSlot(AetherExtensionSlotChatListEnd)
                    }
                    item(key = "conversation-bottom-anchor") {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                        )
                    }
                }
                }
            }

            ConversationTopOverlay(
                modifier = Modifier.align(Alignment.TopCenter),
                onBodyHeightChanged = { topBarBodyHeightPx = it },
                modelOptions = modelOptions,
                modelCatalogInfo = modelCatalogInfo,
                selectedModelKey = selectedModelKey,
                reasoningEffort = reasoningEffort,
                thinkingLevelsByProviderModel = thinkingLevelsByProviderModel,
                thinkingLevelClampsByProviderModel = thinkingLevelClampsByProviderModel,
                onMenu = onMenu,
                onModelSelected = onModelSelected,
                onModelSelectorOpened = onModelSelectorOpened,
                onReasoningEffortSelected = onReasoningEffortSelected,
                onNewChat = onNewChat,
            )

            ConversationComposerOverlay(
                modifier = Modifier.align(Alignment.BottomCenter),
                conversationStateKey = conversationStateKey,
                sessionStats = sessionStats,
                showSessionStats = showSessionStats,
                onBodyHeightChanged = { composerBodyHeightPx = it },
                value = inputValue,
                attachments = draftAttachments,
                availableSkills = availableSkills,
                availableMcpServers = availableMcpServers,
                selectedSkillIds = selectedSkillIds,
                selectedMcpServerIds = selectedMcpServerIds,
                agentModeAvailable = agentModeAvailable,
                agentModeSelected = agentModeSelected,
                chromeAvailable = chromeAvailable,
                chromeSelected = chromeSelected,
                isEditing = isEditing,
                termuxSetupState = termuxSetupState,
                isSending = isSending,
                showStarterPromptHint = showStarterPromptHint,
                showTermuxSetupNotice = showTermuxSetupNotice,
                compactSuggestionText = compactSuggestionText,
                onValueChange = onInputChanged,
                onRemoveAttachment = onRemoveDraftAttachment,
                onSetSkillSelected = onSetSkillSelected,
                onSetMcpServerSelected = onSetMcpServerSelected,
                onSetAgentModeSelected = onSetAgentModeSelected,
                onToggleAgentModeSelected = onToggleAgentModeSelected,
                onSetChromeSelected = onSetChromeSelected,
                onCancelEdit = onCancelEdit,
                onPickImages = onPickImages,
                onPickFiles = onPickFiles,
                onRequestTermuxPermission = onRequestTermuxPermission,
                onOpenAppPermissions = onOpenAppPermissions,
                onOpenTermuxSettings = onOpenTermuxSettings,
                onOpenTermux = onOpenTermux,
                onInstallTermux = onInstallTermux,
                onRefreshTermuxSetup = onRefreshTermuxSetup,
                onPauseGeneration = onPauseGeneration,
                onDismissTermuxSetupNotice = onDismissTermuxSetupNotice,
                onDismissStarterPromptHint = onDismissStarterPromptHint,
                onFocusChanged = { composerFocused = it },
                onSend = onSend,
                onQueueFollowUp = onQueueFollowUp,
                onSteerFollowUp = onSteerFollowUp,
            )

            ConversationTimeline(
                entries = timelineTargets.map(ConversationTimelineTarget::entry),
                currentIndex = currentTimelineIndex,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = topBarBodyHeight + 8.dp,
                        bottom = composerBodyHeight + animatedImeBottom + 30.dp,
                    ),
                onNavigate = { timelineIndex ->
                    timelineTargets.getOrNull(timelineIndex)?.let { target ->
                        shouldAutoFollow = false
                        scope.launch {
                            listState.scrollToItem(target.listItemIndex)
                        }
                    }
                },
            )

            previewAttachment?.let { attachment ->
                AttachmentPreviewDialog(
                    attachment = attachment,
                    onDismiss = { previewAttachment = null },
                    onSave = { onSaveAttachment(attachment) },
                )
            }
        }
    }
}

internal fun LazyListState.isAtConversationBottom(): Boolean {
    val layoutInfo = layoutInfo
    if (layoutInfo.totalItemsCount == 0) return true
    val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull() ?: return true
    val isLastItemVisible = lastVisibleItem.index == layoutInfo.totalItemsCount - 1
    val distanceFromBottom = layoutInfo.viewportEndOffset - (lastVisibleItem.offset + lastVisibleItem.size)
    return isLastItemVisible && distanceFromBottom >= -32
}
