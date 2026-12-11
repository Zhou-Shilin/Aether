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
import androidx.compose.material3.CircularProgressIndicator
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

private sealed interface ConversationListItem {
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

private val ConversationTopFadeHeight = 42.dp
private val ComposerCardShape = RoundedCornerShape(26.dp)
private val ComposerFocusedCardShape = RoundedCornerShape(28.dp)
private val ComposerPlusMenuMaxHeight = 372.dp
private const val ComposerPopupActionDelayMillis = 240L
private const val MinimumWallClockMillis = 946_684_800_000L
private val ChatGptControlShadow = Color(0x14000000)
private val ChatGptComposerShadow = Color(0x18000000)
private val ChatGptPurple = Color(0xFF9B5CFF)
private val ChatGptMotionEasing = CubicBezierEasing(0.22f, 0.84f, 0.18f, 1f)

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

private fun topOverlayBodyGradient(): Brush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to AetherBackground.copy(alpha = 0.98f),
        0.28f to AetherBackground.copy(alpha = 0.92f),
        0.58f to AetherBackground.copy(alpha = 0.52f),
        0.82f to AetherBackground.copy(alpha = 0.18f),
        1.0f to Color.Transparent,
    )
)

private fun topOverlayTailGradient(): Brush = Brush.verticalGradient(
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
    val listState = rememberSaveable(
        conversationStateKey,
        saver = LazyListState.Saver,
    ) {
        LazyListState()
    }
    val conversationItems = remember(messages) { buildConversationListItems(messages) }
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
    val sessionTotalTokens = remember(messages) {
        messages.sumOf { message -> message.usageStatistics?.totalTokens ?: 0L }
            .takeIf { it > 0L }
    }
    val sessionStats = remember(messages, compactSuggestion.percent) {
        buildConversationSessionStats(messages, compactSuggestion.percent)
    }
    val compactSuggestionText = compactSuggestion.percent?.let { percent ->
        stringResource(R.string.chat_compact_thread_context_percent, percent)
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

    suspend fun scrollToConversationBottom() {
        val lastItemIndex = listState.layoutInfo.totalItemsCount - 1
        if (lastItemIndex >= 0) {
            listState.scrollToItem(lastItemIndex)
        }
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
                        AetherExtensionSlot(AetherExtensionSlotChatListStart)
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
                                    sessionTotalTokens = sessionTotalTokens,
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
                                    sessionTotalTokens = sessionTotalTokens,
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

private fun LazyListState.isAtConversationBottom(): Boolean {
    val layoutInfo = layoutInfo
    if (layoutInfo.totalItemsCount == 0) return true
    val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull() ?: return true
    val isLastItemVisible = lastVisibleItem.index == layoutInfo.totalItemsCount - 1
    val distanceFromBottom = layoutInfo.viewportEndOffset - (lastVisibleItem.offset + lastVisibleItem.size)
    return isLastItemVisible && distanceFromBottom >= -32
}

@Composable
private fun ConversationTopOverlay(
    modifier: Modifier = Modifier,
    onBodyHeightChanged: (Int) -> Unit,
    modelOptions: List<ProviderModelOption>,
    modelCatalogInfo: Map<String, ModelCatalogInfo>,
    selectedModelKey: String,
    reasoningEffort: String,
    thinkingLevelsByProviderModel: Map<String, List<String>>,
    thinkingLevelClampsByProviderModel: Map<String, Map<String, String>>,
    onMenu: () -> Unit,
    onModelSelected: (String, (Boolean) -> Unit) -> Unit,
    onModelSelectorOpened: () -> Unit,
    onReasoningEffortSelected: (String) -> Unit,
    onNewChat: () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(topOverlayBodyGradient())
                .onSizeChanged { onBodyHeightChanged(it.height) },
        ) {
            Column {
                ConversationTopBar(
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
                AetherExtensionSlot(
                    slot = AetherExtensionSlotChatTop,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(ConversationTopFadeHeight)
                .background(topOverlayTailGradient())
        )
    }
}

@Composable
private fun ConversationTopBar(
    modifier: Modifier = Modifier,
    modelOptions: List<ProviderModelOption>,
    modelCatalogInfo: Map<String, ModelCatalogInfo>,
    selectedModelKey: String,
    reasoningEffort: String,
    thinkingLevelsByProviderModel: Map<String, List<String>>,
    thinkingLevelClampsByProviderModel: Map<String, Map<String, String>>,
    onMenu: () -> Unit,
    onModelSelected: (String, (Boolean) -> Unit) -> Unit,
    onModelSelectorOpened: () -> Unit,
    onReasoningEffortSelected: (String) -> Unit,
    onNewChat: () -> Unit,
) {
    AetherConversationTopBarFrame(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        menuDescription = stringResource(R.string.common_menu),
        newChatDescription = stringResource(R.string.common_new_chat),
        onMenu = onMenu,
        onNewChat = onNewChat,
    ) {
        ConversationModelSelector(
            options = modelOptions,
            modelCatalogInfo = modelCatalogInfo,
            selectedModelKey = selectedModelKey,
            reasoningEffort = reasoningEffort,
            thinkingLevelsByProviderModel = thinkingLevelsByProviderModel,
            thinkingLevelClampsByProviderModel = thinkingLevelClampsByProviderModel,
            onSelected = onModelSelected,
            onOpened = onModelSelectorOpened,
            onReasoningEffortSelected = onReasoningEffortSelected,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ConversationModelSelector(
    options: List<ProviderModelOption>,
    modelCatalogInfo: Map<String, ModelCatalogInfo>,
    selectedModelKey: String,
    reasoningEffort: String,
    thinkingLevelsByProviderModel: Map<String, List<String>>,
    thinkingLevelClampsByProviderModel: Map<String, Map<String, String>>,
    onSelected: (String, (Boolean) -> Unit) -> Unit,
    onOpened: () -> Unit,
    onReasoningEffortSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var showingReasoningEffort by remember { mutableStateOf(false) }
    var menuSelectedModelKey by remember { mutableStateOf(selectedModelKey) }
    var anchorHeightPx by remember { mutableIntStateOf(0) }
    val menuVisibility = remember { MutableTransitionState(false) }
    menuVisibility.targetState = expanded
    val density = LocalDensity.current
    val menuWidth = 242.dp
    val selectedOption = options.firstOrNull { it.key == menuSelectedModelKey } ?: options.firstOrNull()
    val supportedThinkingLevels = selectedOption?.let { option ->
        thinkingLevelsByProviderModel[thinkingCatalogKey(option.piProviderId, option.modelId)]
    }.orEmpty()
    val effectiveReasoningEffort = selectedOption?.let { option ->
        thinkingLevelClampsByProviderModel[thinkingCatalogKey(option.piProviderId, option.modelId)]
            ?.get(reasoningEffort)
    } ?: reasoningEffort
    val fallbackLabel = stringResource(R.string.chat_select_model)
    val selectedDisplay = remember(selectedOption, modelCatalogInfo) {
        selectedOption?.let { option ->
            formatSelectedModelDisplayName(
                rawName = modelCatalogInfo[option.key]?.displayName ?: option.modelId,
            )
        }
    }
    val selectedModelName = selectedDisplay
        ?.let { display -> listOf(display.primary, display.secondary).filter(String::isNotBlank) }
        ?.joinToString(" ")
        ?.takeIf(String::isNotBlank)
        ?: selectedOption?.chatLabel
        ?: fallbackLabel

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier.height(38.dp)
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInWindow()
                    anchorHeightPx = bounds.height.toInt()
                },
        ) {
            Box(
                modifier = Modifier.matchParentSize()
                    .offset(y = 4.dp)
                    .blur(14.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ChatGptControlShadow),
            )
            Row(
                modifier = Modifier.height(38.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(AetherSurface.copy(alpha = 0.96f))
                    .clickable(enabled = options.isNotEmpty()) {
                        onOpened()
                        menuSelectedModelKey = selectedModelKey
                        showingReasoningEffort = false
                        expanded = true
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selectedDisplay != null) {
                    SelectedModelDisplay(
                        displayName = selectedDisplay,
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .padding(horizontal = 17.dp),
                    )
                } else {
                    Text(
                        text = fallbackLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal),
                        color = AetherOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 220.dp)
                            .padding(horizontal = 17.dp),
                    )
                }
            }
        }

        if (menuVisibility.currentState || menuVisibility.targetState) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, anchorHeightPx + with(density) { 10.dp.roundToPx() }),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                ),
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visibleState = menuVisibility,
                    enter = fadeIn() + scaleIn(
                        initialScale = 0.96f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                    ) + slideInVertically(initialOffsetY = { -it / 10 }),
                    exit = fadeOut() + scaleOut(
                        targetScale = 0.98f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                    ) + slideOutVertically(targetOffsetY = { -it / 12 }),
                ) {
                    AnimatedContent(
                        targetState = showingReasoningEffort && supportedThinkingLevels.isNotEmpty(),
                        transitionSpec = {
                            val enteringOffset: (Int) -> Int = { width ->
                                if (targetState) width / 10 else -width / 10
                            }
                            val exitingOffset: (Int) -> Int = { width ->
                                if (targetState) -width / 10 else width / 10
                            }
                            (
                                fadeIn(
                                    animationSpec = tween(
                                        durationMillis = 220,
                                        delayMillis = 60,
                                        easing = ChatGptMotionEasing,
                                    ),
                                ) + slideInHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 340,
                                        easing = ChatGptMotionEasing,
                                    ),
                                    initialOffsetX = enteringOffset,
                                )
                            ).togetherWith(
                                fadeOut(
                                    animationSpec = tween(
                                        durationMillis = 150,
                                        easing = ChatGptMotionEasing,
                                    ),
                                ) + slideOutHorizontally(
                                    animationSpec = tween(
                                        durationMillis = 280,
                                        easing = ChatGptMotionEasing,
                                    ),
                                    targetOffsetX = exitingOffset,
                                )
                            ).using(
                                SizeTransform(clip = false) { _, _ ->
                                    tween(
                                        durationMillis = 360,
                                        easing = ChatGptMotionEasing,
                                    )
                                }
                            )
                        },
                        modifier = Modifier
                            .width(menuWidth)
                            .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
                            .clip(RoundedCornerShape(22.dp))
                            .background(AetherSurface)
                            .padding(vertical = 5.dp),
                        label = "conversation-model-menu-mode",
                    ) {
                        if (it) {
                            ConversationReasoningEffortMenu(
                                efforts = supportedThinkingLevels,
                                selectedEffort = effectiveReasoningEffort,
                                selectedModelName = selectedModelName,
                                onBack = { showingReasoningEffort = false },
                                onSelected = { effort ->
                                    onReasoningEffortSelected(effort)
                                    expanded = false
                                },
                            )
                        } else {
                            ConversationModelListMenu(
                                options = options,
                                modelCatalogInfo = modelCatalogInfo,
                                selectedOption = selectedOption,
                                reasoningEffort = effectiveReasoningEffort,
                                showReasoningEffort = supportedThinkingLevels.isNotEmpty(),
                                onReasoningEffortClick = { showingReasoningEffort = true },
                                onSelected = { option ->
                                    menuSelectedModelKey = option.key
                                    onSelected(option.key) { hasThinkingLevels ->
                                        if (expanded && menuSelectedModelKey == option.key) {
                                            if (hasThinkingLevels) {
                                                showingReasoningEffort = true
                                            } else {
                                                expanded = false
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun reasoningEffortLabel(effort: String): String = when (effort.trim().lowercase()) {
    "off" -> stringResource(R.string.chat_reasoning_effort_off)
    "minimal" -> stringResource(R.string.chat_reasoning_effort_minimal)
    "low" -> stringResource(R.string.chat_reasoning_effort_low)
    "medium" -> stringResource(R.string.chat_reasoning_effort_medium)
    "high" -> stringResource(R.string.chat_reasoning_effort_high)
    "xhigh" -> stringResource(R.string.chat_reasoning_effort_xhigh)
    "max" -> stringResource(R.string.chat_reasoning_effort_max)
    else -> effort.trim().replaceFirstChar { it.titlecase() }
}

@Composable
private fun ConversationMenuModeEntry(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 19.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = AetherOnSurface,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ConversationReasoningEffortMenu(
    efforts: List<String>,
    selectedEffort: String,
    selectedModelName: String,
    onBack: () -> Unit,
    onSelected: (String) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.Start,
    ) {
        ConversationMenuModeEntry(
            title = stringResource(R.string.chat_model),
            value = selectedModelName,
            onClick = onBack,
        )
        efforts.forEach { effort ->
            val selected = effort == selectedEffort
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp, vertical = 1.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        if (selected) AetherOnSurface.copy(alpha = 0.06f) else Color.Transparent,
                    )
                    .clickable { onSelected(effort) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = reasoningEffortLabel(effort),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherOnSurface,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = AetherOnSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationModelListMenu(
    options: List<ProviderModelOption>,
    modelCatalogInfo: Map<String, ModelCatalogInfo>,
    selectedOption: ProviderModelOption?,
    reasoningEffort: String,
    showReasoningEffort: Boolean,
    onReasoningEffortClick: () -> Unit,
    onSelected: (ProviderModelOption) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.Start,
    ) {
        if (showReasoningEffort) {
            ConversationMenuModeEntry(
                title = stringResource(R.string.chat_reasoning_effort),
                value = reasoningEffortLabel(reasoningEffort),
                onClick = onReasoningEffortClick,
            )
        }
        Column(
            modifier = Modifier
                .heightIn(max = 312.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.Start,
        ) {
            options.forEach { option ->
                ConversationModelMenuRow(
                    label = option.chatLabel,
                    catalogInfo = modelCatalogInfo[option.key],
                    selected = option.key == selectedOption?.key,
                    onClick = { onSelected(option) },
                )
            }
        }
    }
}

@Composable
private fun ConversationModelMenuRow(
    label: String,
    catalogInfo: ModelCatalogInfo?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 5.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (selected) AetherOnSurface.copy(alpha = 0.06f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        LabLogoBadge(
            catalogInfo = catalogInfo,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
            color = AetherOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = AetherOnSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun LabLogoBadge(
    catalogInfo: ModelCatalogInfo?,
    modifier: Modifier = Modifier,
) {
    val info = catalogInfo
    val logoPaths = remember(catalogInfo) {
        info?.toLabLogoPaths().orEmpty()
    }
    if (info != null && logoPaths.isNotEmpty()) {
        Canvas(
            modifier = modifier,
        ) {
            val scaleX = size.width / info.labLogoViewportWidth
            val scaleY = size.height / info.labLogoViewportHeight
            scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero) {
                logoPaths.forEach { path ->
                    drawPath(path = path, color = labLogoTint())
                }
            }
        }
        return
    }
    Box(
        modifier = modifier,
    )
}

private fun ModelCatalogInfo.toLabLogoPaths(): List<Path> {
    if (labLogoPathData.isEmpty()) return emptyList()
    return labLogoPathData.mapNotNull { pathData ->
        runCatching {
            PathParser.createPathFromPathData(pathData).asComposePath()
        }.getOrNull()
    }
}

private fun labLogoTint(): Color = AetherOnSurface

@Composable
private fun SelectedModelDisplay(
    displayName: SelectedModelDisplayName,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = displayName.primary,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal),
            color = AetherOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (displayName.secondary.isNotBlank()) {
            Text(
                text = displayName.secondary,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal),
                color = AetherOnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        displayName.icon?.let { icon ->
            Icon(
                imageVector = when (icon) {
                    SelectedModelDisplayIcon.Fast -> LucideIcons.Zap
                    SelectedModelDisplayIcon.Reasoning -> LucideIcons.Brain
                },
                contentDescription = null,
                tint = AetherOnSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

internal data class SelectedModelDisplayName(
    val primary: String,
    val secondary: String,
    val icon: SelectedModelDisplayIcon? = null,
)

internal enum class SelectedModelDisplayIcon {
    Fast,
    Reasoning,
}

internal fun formatSelectedModelDisplayName(rawName: String): SelectedModelDisplayName {
    val normalizedTokens = rawName
        .trim()
        .substringAfterLast('/')
        .replace(Regex("[()]"), " ")
        .split(Regex("[\\s_-]+"))
        .mapNotNull { token ->
            token.trim().takeIf { it.isNotEmpty() }
        }
    val icon = when {
        normalizedTokens.any { it.equals("reasoning", ignoreCase = true) || it.equals("thinking", ignoreCase = true) } ->
            SelectedModelDisplayIcon.Reasoning
        normalizedTokens.any { token ->
            token.equals("ultraspeed", ignoreCase = true) ||
                token.equals("fast", ignoreCase = true) ||
                token.equals("spark", ignoreCase = true) ||
                token.equals("highspeed", ignoreCase = true)
        } -> SelectedModelDisplayIcon.Fast
        else -> null
    }
    val visibleTokens = normalizedTokens
        .filterNot { token ->
            token.equals("preview", ignoreCase = true) ||
                token.equals("reasoning", ignoreCase = true) ||
                token.equals("thinking", ignoreCase = true) ||
                token.equals("ultraspeed", ignoreCase = true) ||
                token.equals("fast", ignoreCase = true) ||
                token.equals("spark", ignoreCase = true) ||
                token.equals("highspeed", ignoreCase = true)
        }
        .let { tokens ->
            val isLong = tokens.joinToString(" ").length > 28 || tokens.size > 4
            if (!isLong) {
                tokens
            } else {
                tokens.filterNot { token -> token.matches(Regex("\\d+b", RegexOption.IGNORE_CASE)) || token.matches(Regex("a\\d+b", RegexOption.IGNORE_CASE)) }
            }
        }
    if (visibleTokens.isEmpty()) {
        return SelectedModelDisplayName(primary = rawName.trim().ifBlank { "" }, secondary = "", icon = icon)
    }
    val splitFirst = splitTrailingNumber(visibleTokens.first())
    val primary = titleModelToken(splitFirst.first)
    val secondaryTokens = buildList {
        splitFirst.second?.takeIf { it.isNotBlank() }?.let(::add)
        addAll(visibleTokens.drop(1))
    }
    return SelectedModelDisplayName(
        primary = primary,
        secondary = secondaryTokens.joinToString(" ") { titleModelToken(it) },
        icon = icon,
    )
}

private fun splitTrailingNumber(token: String): Pair<String, String?> {
    val match = Regex("^([A-Za-z]+)(\\d[\\w.]*)$").matchEntire(token) ?: return token to null
    return match.groupValues[1] to match.groupValues[2]
}

private fun titleModelToken(token: String): String {
    if (token.isBlank()) return token
    val uppercaseToken = token.uppercase()
    if (uppercaseToken == token && token.any(Char::isLetter)) return token
    if (token.equals("gpt", ignoreCase = true) || token.equals("glm", ignoreCase = true)) {
        return token.uppercase()
    }
    if (token.startsWith("v") && token.drop(1).firstOrNull()?.isDigit() == true) {
        return "v" + token.drop(1)
    }
    if (token.first().isDigit()) return token
    return token.replaceFirstChar { char ->
        if (char.isLowerCase()) char.titlecase(Locale.getDefault()) else char.toString()
    }
}

@Composable
private fun ConversationEmptyState(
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
private fun ConversationThinkingIndicator() {
    ShimmerStatusText(
        text = stringResource(R.string.chat_thinking),
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun PendingAssistantTimeline(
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
private fun PendingAssistantTimelineBlock(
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

private fun AssistantResponseBlock.agentModeToolInvocations(): List<ChatToolInvocation> = when (this) {
    is AssistantResponseBlock.ToolGroup -> toolInvocations.filter { it.isAgentModeDisplayInvocation() }
    is AssistantResponseBlock.Reasoning -> trace.toolInvocations.filter { it.isAgentModeDisplayInvocation() }
    is AssistantResponseBlock.Text -> emptyList()
    is AssistantResponseBlock.Status -> emptyList()
}

private fun AssistantResponseBlock.chromeToolInvocations(): List<ChatToolInvocation> = when (this) {
    is AssistantResponseBlock.ToolGroup -> toolInvocations.filter { it.isChromeDisplayInvocation() }
    is AssistantResponseBlock.Reasoning -> trace.toolInvocations.filter { it.isChromeDisplayInvocation() }
    is AssistantResponseBlock.Text -> emptyList()
    is AssistantResponseBlock.Status -> emptyList()
}

private fun ChatToolInvocation.isAgentModeDisplayInvocation(): Boolean =
    toolName.equals("agent_display", ignoreCase = true)

private fun ChatToolInvocation.isChromeDisplayInvocation(): Boolean =
    toolName.equals("chrome", ignoreCase = true) || toolName.equals("browser", ignoreCase = true)

private fun List<AssistantResponseBlock>.firstAgentModeBlockIndex(): Int =
    indexOfFirst { it.agentModeToolInvocations().isNotEmpty() }

private fun List<AssistantResponseBlock>.lastTextBlockAfterAgentMode(): String? {
    val firstAgentModeBlockIndex = firstAgentModeBlockIndex()
    if (firstAgentModeBlockIndex < 0) {
        return null
    }
    return drop(firstAgentModeBlockIndex + 1)
        .filterIsInstance<AssistantResponseBlock.Text>()
        .lastOrNull { it.text.isNotBlank() }
        ?.text
}

private fun List<AssistantResponseBlock>.latestReasoningStatusAfterTool(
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

private fun List<AssistantResponseBlock>.visibleText(): String =
    filterIsInstance<AssistantResponseBlock.Text>()
        .joinToString("\n\n") { it.text }

private fun List<AssistantResponseBlock>.hasVisiblePendingWork(): Boolean =
    any { block ->
        when (block) {
            is AssistantResponseBlock.Text -> block.text.isNotBlank()
            is AssistantResponseBlock.ToolGroup -> block.toolInvocations.isNotEmpty()
            is AssistantResponseBlock.Reasoning -> hasVisibleReasoningStatus(block.trace)
            is AssistantResponseBlock.Status -> block.text.isNotBlank()
        }
    }

private fun List<AssistantResponseBlock>.workStartedAtMillis(): Long? =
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

private fun buildConversationListItems(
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

private data class ConversationTimelineTarget(
    val listItemIndex: Int,
    val entry: ConversationTimelineEntry,
)

private fun buildConversationTimelineTargets(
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

private data class CompactCommandSuggestion(
    val percent: Int?,
)

internal data class ConversationSessionStats(
    val turns: Int = 0,
    val steps: Int = 0,
    val tokensPerSecond: Double? = null,
    val totalTokens: Long? = null,
    val cacheHitRate: Double? = null,
    val contextPercent: Int? = null,
)

internal fun buildConversationSessionStats(
    messages: List<ChatMessage>,
    contextPercent: Int?,
): ConversationSessionStats {
    val visible = messages.filter { it.displayKind == MessageDisplayKind.Standard }
    var promptTokens = 0L
    var cachedTokens = 0L
    var countedCache = false
    visible.forEach { message ->
        val usage = message.usageStatistics ?: return@forEach
        val input = usage.inputTokens ?: return@forEach
        val cached = usage.cachedInputTokens ?: return@forEach
        promptTokens += input + cached + (usage.cacheWriteTokens ?: 0L)
        cachedTokens += cached
        countedCache = true
    }
    return ConversationSessionStats(
        turns = visible.count { it.author == MessageAuthor.User },
        steps = visible.sumOf { it.toolInvocations.size },
        tokensPerSecond = visible.asReversed()
            .firstNotNullOfOrNull { it.usageStatistics?.outputTokensPerSecond },
        totalTokens = visible.sumOf { it.usageStatistics?.totalTokens ?: 0L }.takeIf { it > 0L },
        cacheHitRate = if (countedCache && promptTokens > 0L) {
            cachedTokens.toDouble() / promptTokens
        } else {
            null
        },
        contextPercent = contextPercent,
    )
}

private fun formatCompactTokenCount(tokens: Long): String = when {
    tokens >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", tokens / 1_000_000_000.0)
    tokens >= 10_000_000L -> String.format(Locale.US, "%.0fM", tokens / 1_000_000.0)
    tokens >= 1_000_000L -> String.format(Locale.US, "%.1fM", tokens / 1_000_000.0)
    tokens >= 1_000L -> String.format(Locale.US, "%.1fK", tokens / 1_000.0)
    else -> tokens.toString()
}

private fun compactCommandSuggestion(messages: List<ChatMessage>): CompactCommandSuggestion {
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
private fun CompactStatusDivider(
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
private fun CompactCommandSuggestion(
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
private fun SlashCommandSuggestionRow(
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

private fun isLegacyAssistantGroupStart(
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

@Composable
private fun PendingSessionInputBubble(
    pendingInput: PendingSessionInput,
) {
    val modeLabel = when (pendingInput.mode) {
        SessionFollowUpMode.Queue -> stringResource(R.string.chat_pending_input_queued)
        SessionFollowUpMode.Steer -> stringResource(R.string.chat_pending_input_steering)
    }
    val attachmentLabel = when (pendingInput.attachmentCount) {
        0 -> null
        1 -> stringResource(R.string.chat_attachment_count_one)
        else -> stringResource(R.string.chat_attachment_count_other, pendingInput.attachmentCount)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .shadow(8.dp, RoundedCornerShape(24.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
                .clip(RoundedCornerShape(24.dp))
                .background(AetherSurfaceHigh.copy(alpha = 0.96f))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = AetherOnSurfaceVariant,
                )
                attachmentLabel?.let { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherOnSurfaceVariant,
                    )
                }
            }
            Text(
                text = pendingInput.preview.ifBlank {
                    stringResource(R.string.chat_additional_context)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = AetherOnSurface,
            )
        }
    }
}

@Composable
private fun ConversationComposerOverlay(
    modifier: Modifier = Modifier,
    conversationStateKey: String,
    sessionStats: ConversationSessionStats,
    onBodyHeightChanged: (Int) -> Unit,
    value: String,
    attachments: List<ChatAttachment>,
    availableSkills: List<InstalledSkill>,
    availableMcpServers: List<McpServerConfig>,
    selectedSkillIds: List<String>,
    selectedMcpServerIds: List<String>,
    agentModeAvailable: Boolean,
    agentModeSelected: Boolean,
    chromeAvailable: Boolean,
    chromeSelected: Boolean,
    isEditing: Boolean,
    termuxSetupState: TermuxSetupState,
    isSending: Boolean,
    showStarterPromptHint: Boolean,
    showTermuxSetupNotice: Boolean,
    compactSuggestionText: String,
    onValueChange: (String) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSetSkillSelected: (String, Boolean) -> Unit,
    onSetMcpServerSelected: (String, Boolean) -> Unit,
    onSetAgentModeSelected: (Boolean) -> Unit,
    onToggleAgentModeSelected: () -> Unit,
    onSetChromeSelected: (Boolean) -> Unit,
    onCancelEdit: () -> Unit,
    onPickImages: () -> Unit,
    onPickFiles: () -> Unit,
    onRequestTermuxPermission: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onOpenTermuxSettings: () -> Unit,
    onOpenTermux: () -> Unit,
    onInstallTermux: () -> Unit,
    onRefreshTermuxSetup: () -> Unit,
    onPauseGeneration: () -> Unit,
    onDismissTermuxSetupNotice: () -> Unit,
    onDismissStarterPromptHint: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onSend: () -> Unit,
    onQueueFollowUp: () -> Unit,
    onSteerFollowUp: () -> Unit,
) {
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val bottomLift by animateDpAsState(
        targetValue = if (imeVisible) 12.dp else 18.dp,
        animationSpec = tween(durationMillis = 260, easing = ChatGptMotionEasing),
        label = "composer_bottom_lift",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.ime.only(WindowInsetsSides.Bottom))
            .navigationBarsPadding()
            .padding(bottom = bottomLift),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { onBodyHeightChanged(it.height) },
        ) {
            Column {
                AetherExtensionSlot(
                    slot = AetherExtensionSlotChatComposerTop,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                key(conversationStateKey) {
                    ConversationComposerBar(
                    conversationStateKey = conversationStateKey,
                    value = value,
                    attachments = attachments,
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
                    onValueChange = onValueChange,
                    onRemoveAttachment = onRemoveAttachment,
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
                    onFocusChanged = onFocusChanged,
                    onSend = onSend,
                    onQueueFollowUp = onQueueFollowUp,
                        onSteerFollowUp = onSteerFollowUp,
                    )
                }
                ConversationSessionStatsRow(sessionStats)
            }
        }
    }
}

@Composable
private fun ConversationSessionStatsRow(stats: ConversationSessionStats) {
    if (stats.turns <= 0 && stats.totalTokens == null) return
    val rate = stats.tokensPerSecond?.let { String.format(Locale.US, "%.1f", it) } ?: "-"
    val tokens = stats.totalTokens?.let(::formatCompactTokenCount) ?: "-"
    val cache = stats.cacheHitRate?.let { "${(it * 100.0).roundToInt()}%" } ?: "-"
    val tint = AetherOnSurfaceVariant.copy(alpha = 0.72f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, start = 12.dp, end = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SessionStatSegment(
            icon = LucideIcons.RotateCcw,
            text = stringResource(R.string.chat_stats_turns_steps, stats.turns, stats.steps, rate),
            tint = tint,
        )
        Spacer(Modifier.width(8.dp))
        SessionStatSegment(
            icon = LucideIcons.ChartNoAxesColumn,
            text = stringResource(R.string.chat_stats_tokens_cache, tokens, cache),
            tint = tint,
        )
        stats.contextPercent?.let { percent ->
            Spacer(Modifier.width(8.dp))
            CircularProgressIndicator(
                progress = { percent.coerceIn(0, 100) / 100f },
                modifier = Modifier.size(11.dp),
                color = tint,
                trackColor = AetherOnSurfaceVariant.copy(alpha = 0.18f),
                strokeWidth = 1.5.dp,
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tint,
            )
        }
    }
}

@Composable
private fun SessionStatSegment(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: androidx.compose.ui.graphics.Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(10.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
private fun ConversationComposerBar(
    modifier: Modifier = Modifier,
    conversationStateKey: String,
    value: String,
    attachments: List<ChatAttachment>,
    availableSkills: List<InstalledSkill>,
    availableMcpServers: List<McpServerConfig>,
    selectedSkillIds: List<String>,
    selectedMcpServerIds: List<String>,
    agentModeAvailable: Boolean,
    agentModeSelected: Boolean,
    chromeAvailable: Boolean,
    chromeSelected: Boolean,
    isEditing: Boolean,
    termuxSetupState: TermuxSetupState,
    isSending: Boolean,
    showStarterPromptHint: Boolean,
    showTermuxSetupNotice: Boolean,
    compactSuggestionText: String,
    onValueChange: (String) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSetSkillSelected: (String, Boolean) -> Unit,
    onSetMcpServerSelected: (String, Boolean) -> Unit,
    onSetAgentModeSelected: (Boolean) -> Unit,
    onToggleAgentModeSelected: () -> Unit,
    onSetChromeSelected: (Boolean) -> Unit,
    onCancelEdit: () -> Unit,
    onPickImages: () -> Unit,
    onPickFiles: () -> Unit,
    onRequestTermuxPermission: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onOpenTermuxSettings: () -> Unit,
    onOpenTermux: () -> Unit,
    onInstallTermux: () -> Unit,
    onRefreshTermuxSetup: () -> Unit,
    onPauseGeneration: () -> Unit,
    onDismissTermuxSetupNotice: () -> Unit,
    onDismissStarterPromptHint: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onSend: () -> Unit,
    onQueueFollowUp: () -> Unit,
    onSteerFollowUp: () -> Unit,
) {
    var attachmentMenuExpanded by remember(conversationStateKey) { mutableStateOf(false) }
    val attachmentMenuVisibility = remember(conversationStateKey) { MutableTransitionState(false) }
    attachmentMenuVisibility.targetState = attachmentMenuExpanded
    val attachmentMenuActionScope = rememberCoroutineScope()
    var followUpMenuExpanded by remember(conversationStateKey) { mutableStateOf(false) }
    val followUpMenuVisibility = remember(conversationStateKey) { MutableTransitionState(false) }
    followUpMenuVisibility.targetState = followUpMenuExpanded
    var textFieldFocused by remember { mutableStateOf(false) }
    var fieldValue by remember(conversationStateKey) { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    LaunchedEffect(value) {
        if (value != fieldValue.text) fieldValue = TextFieldValue(value, TextRange(value.length))
    }
    var measuredTextLineCount by remember { mutableIntStateOf(1) }
    var measuredTextHeight by remember { mutableStateOf(22.dp) }
    val density = LocalDensity.current
    val view = LocalView.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val selectedSkillSet = remember(selectedSkillIds) { selectedSkillIds.toSet() }
    val selectedMcpServerSet = remember(selectedMcpServerIds) { selectedMcpServerIds.toSet() }
    val selectedSkillActions = remember(availableSkills, selectedSkillSet) {
        availableSkills.filter { selectedSkillSet.contains(it.id) }
    }
    val selectedMcpActions = remember(availableMcpServers, selectedMcpServerSet) {
        availableMcpServers.filter { selectedMcpServerSet.contains(it.id) }
    }
    val hasSelectedActions =
        selectedSkillActions.isNotEmpty() ||
            selectedMcpActions.isNotEmpty() ||
            agentModeSelected ||
            chromeSelected
    val extensionUiController = LocalAetherExtensionUiController.current
    val hasExtensionActionTray =
        extensionUiController
            ?.snapshot
            ?.componentsAt(AetherExtensionComponentChatComposerActionTray)
            ?.isNotEmpty() == true ||
            extensionUiController
                ?.nativeComponents
                ?.any { it.target == AetherExtensionComponentChatComposerActionTray } == true
    val hasComposerActionTray = hasSelectedActions || hasExtensionActionTray
    val composerPlaceholder = when {
        value.isNotBlank() -> ""
        attachments.isNotEmpty() -> stringResource(R.string.chat_add_note)
        agentModeSelected && selectedSkillActions.isEmpty() && selectedMcpActions.isEmpty() ->
            stringResource(R.string.chat_ask_agent_mode)
        chromeSelected && !agentModeSelected && selectedSkillActions.isEmpty() && selectedMcpActions.isEmpty() ->
            stringResource(R.string.chat_ask_chrome)
        selectedSkillActions.size + selectedMcpActions.size == 1 && !agentModeSelected && !chromeSelected -> {
            selectedSkillActions.firstOrNull()?.quickActionLabel()
                ?: selectedMcpActions.firstOrNull()?.quickActionLabel()
                ?: stringResource(R.string.chat_reply_to_aether)
        }
        hasSelectedActions -> stringResource(R.string.chat_ask_with_selected_tools)
        else -> stringResource(R.string.chat_ask_aether)
    }
    val hasDraft = value.isNotBlank() || attachments.isNotEmpty()
    val slashSuggestions = remember(fieldValue.text) {
        slashCommandSuggestions(fieldValue.text)
    }
    fun applySlashSuggestion(command: String) {
        val typedLength = fieldValue.text.drop(1).takeWhile { !it.isWhitespace() }.length
        val replaceEnd = (1 + typedLength).coerceAtMost(fieldValue.text.length)
        val suffix = fieldValue.text.substring(replaceEnd)
        val needsSpace = suffix.isEmpty() && slashSuggestions.firstOrNull { it.command == command }?.argumentHint?.isNotBlank() == true
        val replacement = command + if (needsSpace) " " else ""
        val next = replacement + suffix
        fieldValue = TextFieldValue(next, TextRange(replacement.length))
        onValueChange(next)
    }
    val canSendDraft = attachments.all { it.workspaceState == AttachmentWorkspaceState.Ready }
    val showPauseButton = isSending && !hasDraft
    val showSubmitButton = !isSending || hasDraft
    val keepPlusSeparated = value.isNotBlank() || hasComposerActionTray
    val plusSeparated = keepPlusSeparated || (textFieldFocused && imeVisible)
    val explicitTextLineCount = if (value.isBlank()) {
        1
    } else {
        value.count { it == '\n' } + 1
    }
    val composerTextLineCount = if (value.isBlank()) {
        1
    } else {
        maxOf(explicitTextLineCount, measuredTextLineCount).coerceIn(1, 5)
    }
    val isMultilineComposer = composerTextLineCount > 1
    val composerTextStyle = MaterialTheme.typography.bodyLarge.copy(
        color = AetherOnSurface,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both,
        ),
    )
    val fieldTopPadding = when {
        hasComposerActionTray -> 12.dp
        isMultilineComposer -> 12.dp
        else -> 8.dp
    }
    val fieldBottomPadding = when {
        hasComposerActionTray -> 12.dp
        isMultilineComposer -> 12.dp
        else -> 8.dp
    }
    LaunchedEffect(plusSeparated) {
        onFocusChanged(plusSeparated)
    }
    fun runAfterAttachmentMenuDismiss(action: () -> Unit) {
        attachmentMenuExpanded = false
        action()
    }
    val composerHorizontalPadding by animateDpAsState(
        targetValue = when {
            plusSeparated -> 14.dp
            hasComposerActionTray -> 18.dp
            else -> 30.dp
        },
        animationSpec = tween(durationMillis = 260, easing = ChatGptMotionEasing),
        label = "composer_horizontal_padding",
    )
    val fieldStartPadding by animateDpAsState(
        targetValue = if (plusSeparated) 50.dp else 0.dp,
        animationSpec = tween(durationMillis = 260, easing = ChatGptMotionEasing),
        label = "composer_field_start",
    )
    val fieldContentStartPadding by animateDpAsState(
        targetValue = if (plusSeparated) 18.dp else 52.dp,
        animationSpec = tween(durationMillis = 260, easing = ChatGptMotionEasing),
        label = "composer_field_content_start",
    )
    val fieldMinHeight by animateDpAsState(
        targetValue = maxOf(
            if (plusSeparated) 56.dp else 50.dp,
            measuredTextHeight + fieldTopPadding + fieldBottomPadding,
        ),
        animationSpec = tween(durationMillis = 260, easing = ChatGptMotionEasing),
        label = "composer_field_min_height",
    )
    val plusShadowElevation by animateDpAsState(
        targetValue = if (plusSeparated) 10.dp else 0.dp,
        animationSpec = tween(durationMillis = 260, easing = ChatGptMotionEasing),
        label = "composer_plus_shadow",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = composerHorizontalPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showTermuxSetupNotice) {
            TermuxSetupNotice(
                setupState = termuxSetupState,
                onRequestPermission = onRequestTermuxPermission,
                onOpenAppPermissions = onOpenAppPermissions,
                onOpenTermuxSettings = onOpenTermuxSettings,
                onOpenTermux = onOpenTermux,
                onInstallTermux = onInstallTermux,
                onRefresh = onRefreshTermuxSetup,
                onDismiss = onDismissTermuxSetupNotice,
            )
        }
        if (showStarterPromptHint) {
            SurfaceNotice(
                title = stringResource(R.string.chat_first_prompt_ready_title),
                subtitle = stringResource(R.string.chat_first_prompt_ready_subtitle),
                actionLabel = stringResource(R.string.common_hide),
                onAction = onDismissStarterPromptHint,
                actionEnabled = true,
            )
        }
        if (isEditing) {
            SurfaceNotice(
                title = stringResource(R.string.chat_editing_earlier_message_title),
                subtitle = stringResource(R.string.chat_editing_earlier_message_subtitle),
                actionLabel = stringResource(R.string.common_cancel),
                onAction = onCancelEdit,
                actionEnabled = true,
            )
        }
        AnimatedVisibility(
            visible = attachments.isEmpty() && slashSuggestions.isNotEmpty(),
            enter = fadeIn(animationSpec = tween(durationMillis = 160, easing = ChatGptMotionEasing)) +
                slideInVertically(
                    animationSpec = tween(durationMillis = 220, easing = ChatGptMotionEasing),
                    initialOffsetY = { it / 3 },
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 120, easing = ChatGptMotionEasing)) +
                slideOutVertically(
                    animationSpec = tween(durationMillis = 180, easing = ChatGptMotionEasing),
                    targetOffsetY = { it / 3 },
                ),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(AetherSurfaceHigh.copy(alpha = 0.98f))
                    .padding(vertical = 4.dp),
            ) {
                items(slashSuggestions, key = { it.command }) { suggestion ->
                    SlashCommandSuggestionRow(
                        suggestion = suggestion,
                        detail = if (suggestion.command == "/compact") compactSuggestionText else suggestion.description,
                        input = fieldValue.text,
                        onClick = { applySlashSuggestion(suggestion.command) },
                    )
                }
            }
        }
        if (attachments.isNotEmpty()) {
            ComposerAttachmentTray(
                attachments = attachments,
                onRemoveAttachment = onRemoveAttachment,
            )
        }

        val fieldShape = if (plusSeparated) ComposerFocusedCardShape else ComposerCardShape
        val fieldControlAlignment = if (isMultilineComposer) Alignment.Bottom else Alignment.CenterVertically
        val fieldTextAlignment = if (isMultilineComposer) Alignment.TopStart else Alignment.CenterStart
        val plusButtonAlignment = if (isMultilineComposer || hasComposerActionTray) Alignment.BottomStart else Alignment.CenterStart
        Box(
            modifier = Modifier
                .fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = fieldStartPadding)
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(y = 8.dp)
                        .blur(
                            radius = 22.dp,
                            edgeTreatment = BlurredEdgeTreatment.Unbounded,
                        )
                        .clip(fieldShape)
                        .background(ChatGptComposerShadow),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = fieldMinHeight)
                        .animateContentSize(
                            animationSpec = tween(durationMillis = 320, easing = ChatGptMotionEasing),
                        )
                        .clip(fieldShape)
                        .background(AetherSurface)
                        .padding(
                            start = fieldContentStartPadding,
                            end = 8.dp,
                            top = fieldTopPadding,
                            bottom = fieldBottomPadding,
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (hasComposerActionTray) 10.dp else 0.dp),
                ) {
                    AnimatedVisibility(
                        visible = hasComposerActionTray,
                        enter = fadeIn(
                            animationSpec = tween(durationMillis = 220, easing = ChatGptMotionEasing),
                        ) + slideInVertically(
                            animationSpec = tween(durationMillis = 280, easing = ChatGptMotionEasing),
                            initialOffsetY = { -it / 2 },
                        ),
                        exit = fadeOut(
                            animationSpec = tween(durationMillis = 160, easing = ChatGptMotionEasing),
                        ) + slideOutVertically(
                            animationSpec = tween(durationMillis = 220, easing = ChatGptMotionEasing),
                            targetOffsetY = { -it / 3 },
                        ),
                    ) {
                        AetherExtensionComponentHost(
                            target = AetherExtensionComponentChatComposerActionTray,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ComposerActionTray(
                                modifier = Modifier.fillMaxWidth(),
                                skills = selectedSkillActions,
                                mcpServers = selectedMcpActions,
                                agentModeSelected = agentModeSelected,
                                chromeSelected = chromeSelected,
                                onRemoveSkill = { skillId -> onSetSkillSelected(skillId, false) },
                                onRemoveMcpServer = { serverId -> onSetMcpServerSelected(serverId, false) },
                                onRemoveAgentMode = { onSetAgentModeSelected(false) },
                                onRemoveChrome = { onSetChromeSelected(false) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = fieldControlAlignment,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = measuredTextHeight.coerceAtLeast(22.dp)),
                            contentAlignment = fieldTextAlignment,
                        ) {
                            if (value.isBlank()) {
                                Text(
                                    text = composerPlaceholder,
                                    style = composerTextStyle,
                                    color = Color(0xFF8C8C8C),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = fieldValue,
                                onValueChange = { next ->
                                    fieldValue = next
                                    onValueChange(next.text)
                                },
                                enabled = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focusState ->
                                        if (textFieldFocused != focusState.isFocused) {
                                            textFieldFocused = focusState.isFocused
                                        }
                                    },
                                textStyle = composerTextStyle,
                                maxLines = 5,
                                onTextLayout = { textLayoutResult ->
                                    val lineCount = textLayoutResult.lineCount.coerceIn(1, 5)
                                    if (measuredTextLineCount != lineCount) {
                                        measuredTextLineCount = lineCount
                                    }
                                    val visibleLineBottom = textLayoutResult.getLineBottom(lineCount - 1)
                                    val visibleLineTop = textLayoutResult.getLineTop(0)
                                    val textHeight = with(density) {
                                        (visibleLineBottom - visibleLineTop).toDp()
                                    }
                                    if (measuredTextHeight != textHeight) {
                                        measuredTextHeight = textHeight
                                    }
                                },
                                cursorBrush = SolidColor(AetherOnSurface),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (showPauseButton) {
                            ComposerPauseButton(
                                onClick = onPauseGeneration,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        if (showSubmitButton) {
                            Box {
                                ComposerSubmitButton(
                                    hasDraft = hasDraft,
                                    canSendDraft = canSendDraft,
                                    isSending = isSending,
                                    onClick = {
                                        if (!hasDraft || !canSendDraft) return@ComposerSubmitButton
                                        if (isSending) {
                                            followUpMenuExpanded = true
                                        } else {
                                            performComposerSendHaptic(view)
                                            onSend()
                                        }
                                    },
                                )
                                if (isSending && (followUpMenuVisibility.currentState || followUpMenuVisibility.targetState)) {
                                    Popup(
                                        alignment = Alignment.BottomEnd,
                                        offset = with(density) {
                                            IntOffset(0, -12.dp.roundToPx())
                                        },
                                        onDismissRequest = { followUpMenuExpanded = false },
                                        properties = PopupProperties(
                                            focusable = true,
                                            dismissOnBackPress = true,
                                            dismissOnClickOutside = true,
                                        ),
                                    ) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visibleState = followUpMenuVisibility,
                                            enter = fadeIn() +
                                                scaleIn(
                                                    initialScale = 0.92f,
                                                    transformOrigin = TransformOrigin(1f, 1f),
                                                ) +
                                                slideInVertically(initialOffsetY = { it / 10 }),
                                            exit = fadeOut() +
                                                scaleOut(
                                                    targetScale = 0.96f,
                                                    transformOrigin = TransformOrigin(1f, 1f),
                                                ) +
                                                slideOutVertically(targetOffsetY = { it / 12 }),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .widthIn(min = 252.dp, max = 284.dp)
                                                    .shadow(20.dp, RoundedCornerShape(30.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
                                                    .clip(RoundedCornerShape(30.dp))
                                                    .background(AetherSurface)
                                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                ComposerPlusMenuRow(
                                                    title = stringResource(R.string.branch_steer_current_run),
                                                    icon = Icons.Rounded.AutoAwesome,
                                                    iconTint = Color(0xFF8D6C2F),
                                                    iconContainerColor = Color(0xFFFFF3DE),
                                                    onClick = {
                                                        followUpMenuExpanded = false
                                                        onSteerFollowUp()
                                                    },
                                                )
                                                ComposerPlusMenuRow(
                                                    title = stringResource(R.string.branch_queue_next_turn),
                                                    icon = Icons.Rounded.ArrowUpward,
                                                    iconTint = Color(0xFF2F6DA3),
                                                    iconContainerColor = Color(0xFFEAF2FF),
                                                    onClick = {
                                                        followUpMenuExpanded = false
                                                        onQueueFollowUp()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.align(plusButtonAlignment)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(plusShadowElevation, CircleShape, ambientColor = ChatGptControlShadow, spotColor = ChatGptControlShadow)
                        .clip(CircleShape)
                        .background(if (plusSeparated) AetherSurface else Color.Transparent)
                        .clickable(onClick = { attachmentMenuExpanded = !attachmentMenuExpanded }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.chat_add_attachment_or_tool),
                        tint = AetherOnSurface,
                        modifier = Modifier.size(27.dp),
                    )
                }

                if (attachmentMenuVisibility.currentState || attachmentMenuVisibility.targetState) {
                    Popup(
                        alignment = Alignment.BottomStart,
                        offset = with(density) {
                            IntOffset(0, -42.dp.roundToPx())
                        },
                        onDismissRequest = { attachmentMenuExpanded = false },
                        properties = PopupProperties(
                            focusable = true,
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true,
                        ),
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visibleState = attachmentMenuVisibility,
                            enter = fadeIn() +
                                scaleIn(
                                    initialScale = 0.92f,
                                    transformOrigin = TransformOrigin(0f, 1f),
                                ) +
                                slideInVertically(initialOffsetY = { it / 10 }),
                            exit = fadeOut() +
                                scaleOut(
                                    targetScale = 0.96f,
                                    transformOrigin = TransformOrigin(0f, 1f),
                                ) +
                                slideOutVertically(targetOffsetY = { it / 12 }),
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 284.dp, max = 304.dp)
                                    .shadow(20.dp, RoundedCornerShape(30.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(AetherSurface),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .heightIn(max = ComposerPlusMenuMaxHeight)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    ComposerPlusMenuRow(
                                        title = stringResource(R.string.chat_photos),
                                        icon = Icons.Rounded.Image,
                                        iconTint = Color(0xFF4E8D5A),
                                        iconContainerColor = AetherSurfaceHigh,
                                        onClick = {
                                            runAfterAttachmentMenuDismiss(onPickImages)
                                        },
                                    )
                                    ComposerPlusMenuRow(
                                        title = stringResource(R.string.chat_files),
                                        icon = Icons.Rounded.AttachFile,
                                        iconTint = AetherOnSurface,
                                        iconContainerColor = AetherSurfaceHigh,
                                        onClick = {
                                            runAfterAttachmentMenuDismiss(onPickFiles)
                                        },
                                    )
                                    if (agentModeAvailable || chromeAvailable || availableSkills.isNotEmpty() || availableMcpServers.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                    if (agentModeAvailable) {
                                        ComposerPlusMenuRow(
                                            title = stringResource(R.string.agent_mode_label),
                                            icon = LucideIcons.MousePointer2,
                                            selected = agentModeSelected,
                                            iconTint = Color(0xFF6D5CFF),
                                            iconContainerColor = AetherSurfaceHigh,
                                            onClick = {
                                                runAfterAttachmentMenuDismiss {
                                                    onToggleAgentModeSelected()
                                                }
                                            },
                                        )
                                    }
                                    if (chromeAvailable) {
                                        ComposerPlusMenuRow(
                                            title = stringResource(R.string.chrome_label),
                                            icon = Icons.Rounded.Public,
                                            selected = chromeSelected,
                                            iconTint = Color(0xFF2F6DA3),
                                            iconContainerColor = AetherSurfaceHigh,
                                            onClick = {
                                                runAfterAttachmentMenuDismiss {
                                                    onSetChromeSelected(!chromeSelected)
                                                }
                                            },
                                        )
                                    }
                                    AetherExtensionComponentHost(
                                        target = AetherExtensionComponentChatComposerSkillPicker,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        availableSkills.forEach { skill ->
                                            val selected = selectedSkillSet.contains(skill.id)
                                            ComposerPlusMenuRow(
                                                title = skill.quickActionLabel(),
                                                icon = skill.composerIcon(),
                                                selected = selected,
                                                iconTint = skill.composerIconTint(),
                                                iconContainerColor = AetherSurfaceHigh,
                                                onClick = {
                                                    runAfterAttachmentMenuDismiss {
                                                        onSetSkillSelected(skill.id, !selected)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                    availableMcpServers.forEach { server ->
                                        val selected = selectedMcpServerSet.contains(server.id)
                                        val isStdIo = server.transport is McpTransportConfig.StdIo
                                        ComposerPlusMenuRow(
                                            title = server.quickActionLabel(),
                                            icon = if (isStdIo) Icons.Rounded.Terminal else Icons.Rounded.Cloud,
                                            selected = selected,
                                            iconTint = if (isStdIo) Color(0xFF2F6DA3) else Color(0xFF2A9C9A),
                                            iconContainerColor = AetherSurfaceHigh,
                                            onClick = {
                                                runAfterAttachmentMenuDismiss {
                                                    onSetMcpServerSelected(server.id, !selected)
                                                }
                                            },
                                        )
                                    }
                                    extensionUiController?.snapshot?.composerMenuItems.orEmpty().forEach { item ->
                                        ComposerPlusMenuRow(
                                            title = item.title,
                                            icon = Icons.Rounded.Extension,
                                            selected = item.selected,
                                            iconTint = AetherPrimary,
                                            iconContainerColor = AetherSurfaceHigh,
                                            onClick = {
                                                runAfterAttachmentMenuDismiss {
                                                    extensionUiController?.onAction?.invoke(
                                                        item.extensionId,
                                                        item.action.ifBlank { item.localId },
                                                        item.args,
                                                    )
                                                }
                                            },
                                        )
                                    }
                                    AetherExtensionSlot(AetherExtensionSlotChatComposerPlusMenu)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerPauseButton(
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(ChatGptPurple)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .offset(x = 0.5.dp)
                .size(11.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White)
        )
    }
}

/**
 * Light confirmation tick when a message actually goes out (not for queue or
 * steer follow-ups). Mirrors the iOS composer's light impact; the system
 * touch-feedback setting still applies.
 */
private fun performComposerSendHaptic(view: View) {
    val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.VIRTUAL_KEY
    }
    view.performHapticFeedback(feedback)
}

@Composable
private fun ComposerSubmitButton(
    hasDraft: Boolean,
    canSendDraft: Boolean,
    isSending: Boolean,
    onClick: () -> Unit,
) {
    val enabled = hasDraft && canSendDraft
    val buttonColor = if (enabled) {
        ChatGptPurple
    } else {
        AetherSurfaceHigher
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(buttonColor)
            .clickable(
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.ArrowUpward,
            contentDescription = if (isSending) {
                stringResource(R.string.common_send_follow_up)
            } else {
                stringResource(R.string.common_send)
            },
            tint = Color.White,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun ComposerActionTray(
    modifier: Modifier = Modifier,
    skills: List<InstalledSkill>,
    mcpServers: List<McpServerConfig>,
    agentModeSelected: Boolean,
    chromeSelected: Boolean,
    onRemoveSkill: (String) -> Unit,
    onRemoveMcpServer: (String) -> Unit,
    onRemoveAgentMode: () -> Unit,
    onRemoveChrome: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (agentModeSelected) {
            ComposerActionChip(
                label = stringResource(R.string.agent_mode_label),
                icon = LucideIcons.MousePointer2,
                onRemove = onRemoveAgentMode,
            )
        }
        if (chromeSelected) {
            ComposerActionChip(
                label = stringResource(R.string.chrome_label),
                icon = Icons.Rounded.Public,
                onRemove = onRemoveChrome,
            )
        }
        skills.forEach { skill ->
            ComposerActionChip(
                label = skill.quickActionLabel(),
                icon = skill.composerIcon(),
                iconTint = skill.composerIconTint(),
                onRemove = { onRemoveSkill(skill.id) },
            )
        }
        mcpServers.forEach { server ->
            ComposerActionChip(
                label = server.quickActionLabel(),
                icon = if (server.transport is McpTransportConfig.StdIo) {
                    Icons.Rounded.Terminal
                } else {
                    Icons.Rounded.Cloud
                },
                onRemove = { onRemoveMcpServer(server.id) },
            )
        }
    }
}

private fun InstalledSkill.composerIcon(): ImageVector =
    if (id == CreateExtensionSkillId) Icons.Rounded.LibraryAdd else Icons.Rounded.Extension

private fun InstalledSkill.composerIconTint(): Color =
    if (id == CreateExtensionSkillId) AetherPrimary else Color(0xFF9C6B2F)

@Composable
private fun AgentModePreviewPanel(
    displayState: AgentModeDisplayState,
    toolInvocation: ChatToolInvocation?,
    label: String? = null,
    contentDescription: String? = null,
    pendingText: String? = null,
    useLiveSurface: Boolean = true,
    overlayText: String = "",
    workspaceDirectory: String = "",
    allowRootImageRead: Boolean = false,
    onOpenLink: (String) -> Unit = {},
    onAttachSurface: (Surface) -> Unit,
    onDetachSurface: (Surface) -> Unit,
) {
    val resolvedLabel = label ?: stringResource(R.string.settings_virtual_display)
    val resolvedContentDescription =
        contentDescription ?: stringResource(R.string.chat_agent_mode_virtual_display)
    val resolvedPendingText =
        pendingText ?: stringResource(R.string.chat_agent_mode_preview_pending)
    // Fullscreen is an explicit, foreground-only action, never restored from saved UI state.
    var fullscreen by remember { mutableStateOf(false) }
    var showFullscreenButton by remember { mutableStateOf(false) }
    val previewLifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(previewLifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                fullscreen = false
                showFullscreenButton = false
            }
        }
        previewLifecycle.addObserver(observer)
        onDispose { previewLifecycle.removeObserver(observer) }
    }
    val bitmap = remember(displayState.latestPreviewPath, displayState.lastUpdatedMillis) {
        displayState.latestPreviewPath
            .takeIf { it.isNotBlank() }
            ?.let { BitmapFactory.decodeFile(it) }
    }
    LaunchedEffect(displayState.isActive, bitmap) {
        if (!displayState.isActive && bitmap == null) {
            fullscreen = false
            showFullscreenButton = false
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
            .clip(RoundedCornerShape(24.dp))
            .background(AetherSurface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (toolInvocation != null) {
            AgentModePreviewToolStatus(toolInvocation = toolInvocation)
        } else {
            AgentModePreviewHeader(
                displayState = displayState,
                label = resolvedLabel,
                isChrome = !useLiveSurface,
            )
        }
        if (displayState.isActive || bitmap != null) {
            if (!fullscreen) {
                AgentModePreviewViewport(
                    displayState = displayState,
                    bitmap = bitmap,
                    contentDescription = resolvedContentDescription,
                    useLiveSurface = useLiveSurface,
                    overlayText = overlayText,
                    workspaceDirectory = workspaceDirectory,
                    allowRootImageRead = allowRootImageRead,
                    onOpenLink = onOpenLink,
                    onAttachSurface = onAttachSurface,
                    onDetachSurface = onDetachSurface,
                    modifier = Modifier.fillMaxWidth().height(280.dp)
                        .clip(RoundedCornerShape(18.dp)).clickable { showFullscreenButton = !showFullscreenButton },
                )
            } else {
                // Only one live Surface/WebView exists at a time.
                Box(Modifier.fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.agent_mode_fullscreen), color = AetherOnSurfaceVariant)
                }
            }
            if (showFullscreenButton && !fullscreen) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomEnd) {
                TextButton(onClick = { fullscreen = true }) {
                    Text(stringResource(R.string.agent_mode_fullscreen))
                }
            }
        } else {
            Text(
                text = resolvedPendingText,
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
            )
        }
    }
    if (fullscreen && (displayState.isActive || bitmap != null)) {
        AgentModeFullscreenPreview(
            displayState = displayState,
            bitmap = bitmap,
            contentDescription = resolvedContentDescription,
            useLiveSurface = useLiveSurface,
            overlayText = overlayText,
            workspaceDirectory = workspaceDirectory,
            allowRootImageRead = allowRootImageRead,
            onOpenLink = onOpenLink,
            onAttachSurface = onAttachSurface,
            onDetachSurface = onDetachSurface,
            onDismiss = { fullscreen = false },
        )
    }

}


@Composable
private fun AgentModePreviewViewport(
    displayState: AgentModeDisplayState,
    bitmap: android.graphics.Bitmap?,
    contentDescription: String,
    useLiveSurface: Boolean,
    overlayText: String,
    workspaceDirectory: String,
    allowRootImageRead: Boolean,
    onOpenLink: (String) -> Unit,
    onAttachSurface: (Surface) -> Unit,
    onDetachSurface: (Surface) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.background(agentModePreviewBackdropBrush()),
        contentAlignment = Alignment.Center,
    ) {
        val ratio = displayState.width.coerceAtLeast(1).toFloat() / displayState.height.coerceAtLeast(1)
        val availableWidth = (maxWidth - 20.dp).coerceAtLeast(1.dp)
        val availableHeight = (maxHeight - 20.dp).coerceAtLeast(1.dp)
        val previewWidth = minOf(availableWidth, availableHeight * ratio)
        val previewHeight = previewWidth / ratio
        var previewSize by remember { mutableStateOf(IntSize.Zero) }
        val density = LocalDensity.current
        val imagePaddingPx = with(density) { 10.dp.toPx() }
        val cursorOffset = remember(
            previewSize,
            displayState.width,
            displayState.height,
            displayState.cursorX,
            displayState.cursorY,
        ) {
            resolveAgentModeCursorOffset(
                previewSize = previewSize,
                imagePaddingPx = imagePaddingPx,
                displayWidth = displayState.width,
                displayHeight = displayState.height,
                cursorX = displayState.cursorX,
                cursorY = displayState.cursorY,
            )
        }
        val animationDurationMillis = displayState.cursorAnimationDurationMillis.coerceIn(80, 1_200)
        val animatedCursorOffset by animateIntOffsetAsState(
            targetValue = cursorOffset,
            animationSpec = tween(durationMillis = animationDurationMillis, easing = ChatGptMotionEasing),
            label = "agent_mode_cursor_offset",
        )
        if (displayState.isActive && useLiveSurface) {
            // Replace listeners capturing old buffer dimensions after a display recreation.
            key(displayState.displayId, displayState.width, displayState.height) {
                AgentModeLivePreviewSurface(
                    displayState = displayState,
                    onAttachSurface = onAttachSurface,
                    onDetachSurface = onDetachSurface,
                    modifier = Modifier
                        .size(previewWidth, previewHeight)
                        .clip(RoundedCornerShape(14.dp)),
                )
            }
        } else if (displayState.isActive && !useLiveSurface) {
            PlatformWebView(
                url = AlpineChromeViewerUrl,
                scrollEnabled = false,
                modifier = Modifier
                    .size(previewWidth, previewHeight)
                    .clip(RoundedCornerShape(14.dp)),
            )
        } else if (bitmap != null) {
            Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .clip(RoundedCornerShape(14.dp)),
                contentScale = ContentScale.Fit,
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .onSizeChanged { previewSize = it },
        ) {
            AgentModeCursor(
                modifier = Modifier
                    .offset {
                        val tipInsetPx = with(density) { 5.dp.roundToPx() }
                        IntOffset(animatedCursorOffset.x - tipInsetPx, animatedCursorOffset.y - tipInsetPx)
                    }
                    .size(30.dp),
            )
            if (overlayText.isNotBlank()) {
                val bubbleOffset = remember(
                    cursorOffset,
                    previewSize,
                    density,
                ) {
                    resolveAgentModeBubbleOffset(
                        cursorOffset = cursorOffset,
                        previewSize = previewSize,
                        density = density,
                    )
                }
                val animatedBubbleOffset by animateIntOffsetAsState(
                    targetValue = bubbleOffset,
                    animationSpec = tween(durationMillis = animationDurationMillis, easing = ChatGptMotionEasing),
                    label = "agent_mode_bubble_offset",
                )
                AgentModeCursorTextBubble(
                    text = overlayText,
                    workspaceDirectory = workspaceDirectory,
                    allowRootImageRead = allowRootImageRead,
                    onOpenLink = onOpenLink,
                    modifier = Modifier.offset { animatedBubbleOffset },
                )
            }
        }
    }
}

@Composable
private fun AgentModeFullscreenPreview(
    displayState: AgentModeDisplayState,
    bitmap: android.graphics.Bitmap?,
    contentDescription: String,
    useLiveSurface: Boolean,
    overlayText: String,
    workspaceDirectory: String,
    allowRootImageRead: Boolean,
    onOpenLink: (String) -> Unit,
    onAttachSurface: (Surface) -> Unit,
    onDetachSurface: (Surface) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            @Suppress("DEPRECATION")
            val previousVisibility = window?.decorView?.systemUiVisibility
            @Suppress("DEPRECATION")
            window?.decorView?.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            onDispose {
                @Suppress("DEPRECATION")
                if (previousVisibility != null) window?.decorView?.systemUiVisibility = previousVisibility
            }
        }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AgentModePreviewViewport(
                displayState = displayState,
                bitmap = bitmap,
                contentDescription = contentDescription,
                useLiveSurface = useLiveSurface,
                overlayText = overlayText,
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onOpenLink = onOpenLink,
                onAttachSurface = onAttachSurface,
                onDetachSurface = onDetachSurface,
                modifier = Modifier.fillMaxSize(),
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
            ) {
                Text(stringResource(R.string.agent_mode_exit_fullscreen), color = Color.White)
            }
        }
    }
}

@Composable
private fun AgentModeLivePreviewSurface(
    displayState: AgentModeDisplayState,
    onAttachSurface: (Surface) -> Unit,
    onDetachSurface: (Surface) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestOnAttachSurface by rememberUpdatedState(onAttachSurface)
    val latestOnDetachSurface by rememberUpdatedState(onDetachSurface)
    var attachedSurface by remember { mutableStateOf<Surface?>(null) }

    fun fixedWidth() = displayState.width.coerceAtLeast(1)
    fun fixedHeight() = displayState.height.coerceAtLeast(1)
    fun attach(surfaceTexture: SurfaceTexture?) {
        if (surfaceTexture == null || attachedSurface?.isValid == true) return
        surfaceTexture.setDefaultBufferSize(fixedWidth(), fixedHeight())
        val surface = Surface(surfaceTexture)
        attachedSurface = surface
        latestOnAttachSurface(surface)
    }

    fun detach() {
        val surface = attachedSurface ?: return
        attachedSurface = null
        latestOnDetachSurface(surface)
        surface.release()
    }

    DisposableEffect(Unit) {
        onDispose {
            detach()
        }
    }

    AndroidView(
        modifier = modifier.background(Color.Black),
        factory = { context ->
            TextureView(context).apply {
                isOpaque = true
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) {
                        attach(surfaceTexture)
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) {
                        surfaceTexture.setDefaultBufferSize(fixedWidth(), fixedHeight())
                    }

                    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                        detach()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                }
            }
        },
        update = { view ->
            view.surfaceTexture?.setDefaultBufferSize(fixedWidth(), fixedHeight())
            if (displayState.isActive) {
                attach(view.surfaceTexture)
            }
        },
    )
}

@Composable
private fun AgentModeCursor(
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(R.drawable.mouse_pointer_2_white_fill),
        contentDescription = null,
        modifier = modifier,
    )
}

@Composable
private fun AgentModeCursorTextBubble(
    text: String,
    workspaceDirectory: String,
    allowRootImageRead: Boolean,
    onOpenLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(text, scrollState.maxValue) {
        if (scrollState.maxValue > 0) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }
    Box(
        modifier = modifier
            .widthIn(max = 320.dp)
            .shadow(18.dp, RoundedCornerShape(12.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
            .clip(RoundedCornerShape(12.dp))
            .background(AetherSurface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Box(
            modifier = Modifier
                .heightIn(max = 104.dp)
                .verticalScroll(scrollState),
        ) {
            StreamingMarkdownContent(
                markdown = text,
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onLinkClick = onOpenLink,
            )
        }
    }
}

private fun resolveAgentModeCursorOffset(
    previewSize: IntSize,
    imagePaddingPx: Float,
    displayWidth: Int,
    displayHeight: Int,
    cursorX: Int?,
    cursorY: Int?,
): IntOffset {
    if (previewSize.width <= 0 || previewSize.height <= 0) return IntOffset.Zero
    val contentWidth = (previewSize.width - imagePaddingPx * 2f).coerceAtLeast(1f)
    val contentHeight = (previewSize.height - imagePaddingPx * 2f).coerceAtLeast(1f)
    val sourceWidth = displayWidth.coerceAtLeast(1)
    val sourceHeight = displayHeight.coerceAtLeast(1)
    val scale = minOf(contentWidth / sourceWidth, contentHeight / sourceHeight)
    val renderedWidth = sourceWidth * scale
    val renderedHeight = sourceHeight * scale
    val renderedLeft = imagePaddingPx + (contentWidth - renderedWidth) / 2f
    val renderedTop = imagePaddingPx + (contentHeight - renderedHeight) / 2f
    val cursorFractionX = cursorX?.let { it.toFloat() / sourceWidth } ?: 0.58f
    val cursorFractionY = cursorY?.let { it.toFloat() / sourceHeight } ?: 0.56f
    return IntOffset(
        x = (renderedLeft + renderedWidth * cursorFractionX.coerceIn(0f, 1f)).roundToInt(),
        y = (renderedTop + renderedHeight * cursorFractionY.coerceIn(0f, 1f)).roundToInt(),
    )
}

private fun resolveAgentModeBubbleOffset(
    cursorOffset: IntOffset,
    previewSize: IntSize,
    density: androidx.compose.ui.unit.Density,
): IntOffset {
    val bubbleMaxWidthPx = with(density) { 320.dp.roundToPx() }
    val bubbleMaxHeightPx = with(density) { 128.dp.roundToPx() }
    val horizontalGapPx = with(density) { 34.dp.roundToPx() }
    val verticalGapPx = with(density) { 34.dp.roundToPx() }
    val edgePaddingPx = with(density) { 8.dp.roundToPx() }
    val targetY = if (cursorOffset.y < previewSize.height / 2) {
        cursorOffset.y + verticalGapPx
    } else {
        cursorOffset.y - verticalGapPx - bubbleMaxHeightPx
    }
    return IntOffset(
        x = (cursorOffset.x + horizontalGapPx).coerceIn(
            edgePaddingPx,
            (previewSize.width - bubbleMaxWidthPx - edgePaddingPx).coerceAtLeast(edgePaddingPx),
        ),
        y = targetY.coerceIn(
            edgePaddingPx,
            (previewSize.height - edgePaddingPx).coerceAtLeast(edgePaddingPx),
        ),
    )
}

@Composable
private fun AgentModePreviewHeader(
    displayState: AgentModeDisplayState,
    label: String,
    isChrome: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = if (isChrome) Icons.Rounded.Public else LucideIcons.MousePointer2,
            contentDescription = null,
            tint = Color(0xFF6D5CFF),
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = AetherOnSurface,
        )
        if (displayState.isLivePreviewActive) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFE5F8EE))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF20A564)),
                )
                Text(
                    text = stringResource(R.string.chat_live),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFF137A49),
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = displayState.displayId?.let {
                stringResource(R.string.agent_mode_display_id, it)
            } ?: stringResource(R.string.chat_standby),
            style = MaterialTheme.typography.labelSmall,
            color = AetherOnSurfaceVariant,
        )
    }
}

@Composable
private fun AgentModePreviewToolStatus(
    toolInvocation: ChatToolInvocation,
) {
    val label = formatPendingAgentModeToolLabel(toolInvocation)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AetherSurfaceHigh)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = when (toolInvocation.toolName.lowercase()) {
                "agent_display" -> LucideIcons.MousePointer2
                "chrome", "browser" -> Icons.Rounded.Public
                else -> Icons.Rounded.AutoAwesome
            },
            contentDescription = null,
            tint = Color(0xFF5D7CFF),
            modifier = Modifier.size(16.dp),
        )
        if (toolInvocation.isRunning) {
            ShimmerStatusText(
                text = label,
                modifier = Modifier.weight(1f),
                travelDurationMillis = 2600,
                pauseDurationMillis = 900,
            )
        } else {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = AetherOnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun formatPendingAgentModeToolLabel(toolInvocation: ChatToolInvocation): String {
    val arguments = parseJsonObject(toolInvocation.argumentsJson)
    return formatPendingToolTitle(
        toolName = toolInvocation.toolName,
        isRunning = toolInvocation.isRunning,
        arguments = arguments,
    )
}

@Composable
private fun formatPendingToolTitle(
    toolName: String,
    isRunning: Boolean,
    arguments: JSONObject?,
): String {
    val context = LocalContext.current
    (context.applicationContext as? com.zhousl.aether.AetherApplication)?.runtime?.modKernel?.toolTitles
        ?.titleFor(toolName, isRunning)?.let { return it }
    return when (toolName.lowercase()) {
    "bash" -> toolStatusLabel(isRunning, R.string.tool_title_bash_running, R.string.tool_title_bash_done)
    "read" -> toolStatusLabel(isRunning, R.string.tool_title_read_running, R.string.tool_title_read_done)
    "edit" -> toolStatusLabel(isRunning, R.string.tool_title_edit_running, R.string.tool_title_edit_done)
    "write" -> toolStatusLabel(isRunning, R.string.tool_title_write_running, R.string.tool_title_write_done)
    "grep" -> toolStatusLabel(isRunning, R.string.tool_title_grep_running, R.string.tool_title_grep_done)
    "find" -> toolStatusLabel(isRunning, R.string.tool_title_find_running, R.string.tool_title_find_done)
    "ls" -> toolStatusLabel(isRunning, R.string.tool_title_ls_running, R.string.tool_title_ls_done)
    "aether_config_get",
    "aether_config_set",
    "aether_skill_manage",
    "aether_termux_manage",
    "aether_agent_mode_manage",
    "aether_scheduled_task_manage",
    "aether_developer_manage" -> formatAetherToolTitle(toolName, isRunning, arguments)
    "agent_display" -> formatAgentDisplayToolTitle(isRunning, arguments)
    "chrome", "browser" -> formatChromeToolTitle(isRunning, arguments)
    else -> if (isRunning) {
        stringResource(R.string.tool_title_using_tool, toolName)
    } else {
        stringResource(R.string.tool_title_used_tool, toolName)
    }
    }
}

@Composable
private fun toolStatusLabel(
    isRunning: Boolean,
    runningRes: Int,
    doneRes: Int,
): String = stringResource(if (isRunning) runningRes else doneRes)

@Composable
private fun formatArgumentDrivenToolTitle(
    isRunning: Boolean,
    runningVerbRes: Int,
    doneVerbRes: Int,
    subject: String,
    fallbackRes: Int,
): String {
    val action = stringResource(if (isRunning) runningVerbRes else doneVerbRes)
    val normalizedSubject = subject.trim()
    if (normalizedSubject.isBlank()) {
        return stringResource(R.string.tool_title_action_subject, action, stringResource(fallbackRes))
    }
    val clipped = normalizedSubject.take(72)
    val displaySubject = if (normalizedSubject.length > 72) "$clipped..." else clipped
    return stringResource(R.string.tool_title_action_subject, action, displaySubject)
}

@Composable
private fun formatAetherToolTitle(
    toolName: String,
    isRunning: Boolean,
    arguments: JSONObject?,
): String {
    val action = arguments?.optString("action").orEmpty().trim()
    return when (toolName.lowercase()) {
        "aether_config_get" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_reading, R.string.tool_title_read, formatAetherCategories(arguments), R.string.tool_title_aether_settings_fallback)
        "aether_config_set" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_updating, R.string.tool_title_updated, arguments?.optString("category").orEmpty(), R.string.tool_title_aether_settings_fallback)
        "aether_skill_manage" -> when (action.lowercase()) {
            "install_remote" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_installing, R.string.tool_title_installed, arguments?.optString("url").orEmpty(), R.string.tool_title_agent_skill_fallback)
            "remove" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_removing, R.string.tool_title_removed, optAetherString(arguments, "skill_id", "skillId"), R.string.tool_title_agent_skill_fallback)
            "set_enabled" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_updating, R.string.tool_title_updated, optAetherString(arguments, "skill_id", "skillId"), R.string.tool_title_agent_skill_fallback)
            else -> toolStatusLabel(isRunning, R.string.tool_title_reading_agent_skills, R.string.tool_title_read_agent_skills)
        }
        "aether_mcp_manage" -> when (action.lowercase()) {
            "upsert_streamable_http", "upsert_stdio" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_saving, R.string.tool_title_saved, optAetherString(arguments, "display_name", "displayName"), R.string.tool_title_mcp_server_fallback)
            "remove" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_removing, R.string.tool_title_removed, optAetherString(arguments, "server_id", "serverId"), R.string.tool_title_mcp_server_fallback)
            "set_enabled" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_updating, R.string.tool_title_updated, optAetherString(arguments, "server_id", "serverId"), R.string.tool_title_mcp_server_fallback)
            else -> toolStatusLabel(isRunning, R.string.tool_title_reading_mcp_servers, R.string.tool_title_read_mcp_servers)
        }
        "aether_termux_manage" -> when (action.lowercase()) {
            "configure_root_access" -> toolStatusLabel(isRunning, R.string.tool_title_configuring_termux_root, R.string.tool_title_configured_termux_root)
            "inspect_root_setup" -> toolStatusLabel(isRunning, R.string.tool_title_checking_root_setup, R.string.tool_title_checked_root_setup)
            else -> toolStatusLabel(isRunning, R.string.tool_title_checking_termux_setup, R.string.tool_title_checked_termux_setup)
        }
        "aether_agent_mode_manage" -> when (action.lowercase()) {
            "set_authorization" -> toolStatusLabel(isRunning, R.string.tool_title_updating_agent_mode_authorization, R.string.tool_title_updated_agent_mode_authorization)
            "request_shizuku_permission" -> toolStatusLabel(isRunning, R.string.tool_title_requesting_shizuku_permission, R.string.tool_title_requested_shizuku_permission)
            "stop_display" -> toolStatusLabel(isRunning, R.string.tool_title_stopping_agent_mode_display, R.string.tool_title_stopped_agent_mode_display)
            "refresh_displays" -> toolStatusLabel(isRunning, R.string.tool_title_refreshing_agent_mode_displays, R.string.tool_title_refreshed_agent_mode_displays)
            else -> toolStatusLabel(isRunning, R.string.tool_title_checking_agent_mode_authorization, R.string.tool_title_checked_agent_mode_authorization)
        }
        "aether_scheduled_task_manage" -> when (action.lowercase()) {
            "create" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_creating, R.string.tool_title_created, arguments?.optString("name").orEmpty(), R.string.tool_title_scheduled_task_fallback)
            "update" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_updating, R.string.tool_title_updated, optAetherString(arguments, "task_id", "taskId"), R.string.tool_title_scheduled_task_fallback)
            "remove" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_removing, R.string.tool_title_removed, optAetherString(arguments, "task_id", "taskId"), R.string.tool_title_scheduled_task_fallback)
            "set_enabled" -> formatArgumentDrivenToolTitle(isRunning, R.string.tool_title_updating, R.string.tool_title_updated, optAetherString(arguments, "task_id", "taskId"), R.string.tool_title_scheduled_task_fallback)
            else -> toolStatusLabel(isRunning, R.string.tool_title_reading_scheduled_tasks, R.string.tool_title_read_scheduled_tasks)
        }
        "aether_developer_manage" -> toolStatusLabel(isRunning, R.string.tool_title_reading_aether_diagnostics, R.string.tool_title_read_aether_diagnostics)
        else -> toolStatusLabel(isRunning, R.string.tool_title_managing_aether, R.string.tool_title_managed_aether)
    }
}

@Composable
private fun formatAgentDisplayToolTitle(
    isRunning: Boolean,
    arguments: JSONObject?,
): String = when (arguments?.optString("action").orEmpty().lowercase()) {
    "list_apps", "apps", "installed_apps" -> formatArgumentDrivenToolTitle(
        isRunning = isRunning,
        runningVerbRes = R.string.tool_title_reading,
        doneVerbRes = R.string.tool_title_read,
        subject = arguments?.optString("query").orEmpty(),
        fallbackRes = R.string.tool_title_installed_apps_fallback,
    )
    "start" -> toolStatusLabel(isRunning, R.string.tool_title_starting_agent_mode_display, R.string.tool_title_started_agent_mode_display)
    "status" -> toolStatusLabel(isRunning, R.string.tool_title_checking_agent_mode_display, R.string.tool_title_checked_agent_mode_display)
    "launch" -> formatArgumentDrivenToolTitle(
        isRunning = isRunning,
        runningVerbRes = R.string.tool_title_launching,
        doneVerbRes = R.string.tool_title_launched,
        subject = arguments?.optString("target").orEmpty(),
        fallbackRes = R.string.tool_title_agent_mode_app_fallback,
    )
    "tap" -> toolStatusLabel(isRunning, R.string.tool_title_tapping_agent_mode_display, R.string.tool_title_tapped_agent_mode_display)
    "swipe" -> toolStatusLabel(isRunning, R.string.tool_title_swiping_agent_mode_display, R.string.tool_title_swiped_agent_mode_display)
    "key" -> formatArgumentDrivenToolTitle(
        isRunning = isRunning,
        runningVerbRes = R.string.tool_title_pressing,
        doneVerbRes = R.string.tool_title_pressed,
        subject = arguments?.optString("key").orEmpty(),
        fallbackRes = R.string.tool_title_agent_mode_key_fallback,
    )
    "text" -> toolStatusLabel(isRunning, R.string.tool_title_typing_agent_mode, R.string.tool_title_typed_agent_mode)
    "screenshot" -> toolStatusLabel(isRunning, R.string.tool_title_capturing_agent_mode_display, R.string.tool_title_captured_agent_mode_display)
    "stop" -> toolStatusLabel(isRunning, R.string.tool_title_stopping_agent_mode_display, R.string.tool_title_stopped_agent_mode_display)
    else -> toolStatusLabel(isRunning, R.string.tool_title_using_agent_mode_display, R.string.tool_title_used_agent_mode_display)
}

@Composable
private fun formatChromeToolTitle(
    isRunning: Boolean,
    arguments: JSONObject?,
): String = when (arguments?.optString("action")?.trim()?.lowercase()) {
    "start" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_starting_chrome,
        R.string.tool_title_started_chrome,
    )
    "status" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_checking_chrome,
        R.string.tool_title_checked_chrome,
    )
    "navigate", "open" -> {
        val url = arguments?.optString("url").orEmpty().trim()
        if (url.isBlank()) {
            toolStatusLabel(
                isRunning,
                R.string.tool_title_navigating_chrome,
                R.string.tool_title_navigated_chrome,
            )
        } else {
            stringResource(
                if (isRunning) {
                    R.string.tool_title_navigating_chrome_url
                } else {
                    R.string.tool_title_navigated_chrome_url
                },
                url.take(72) + if (url.length > 72) "..." else "",
            )
        }
    }
    "tap", "click" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_tapping_chrome,
        R.string.tool_title_tapped_chrome,
    )
    "swipe", "scroll" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_scrolling_chrome,
        R.string.tool_title_scrolled_chrome,
    )
    "text", "type" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_typing_chrome,
        R.string.tool_title_typed_chrome,
    )
    "key" -> {
        val key = arguments?.optString("key").orEmpty().trim()
        if (key.isBlank()) {
            toolStatusLabel(
                isRunning,
                R.string.tool_title_pressing_chrome,
                R.string.tool_title_pressed_chrome,
            )
        } else {
            stringResource(
                if (isRunning) {
                    R.string.tool_title_pressing_chrome_key
                } else {
                    R.string.tool_title_pressed_chrome_key
                },
                key.take(32),
            )
        }
    }
    "back" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_going_back_chrome,
        R.string.tool_title_went_back_chrome,
    )
    "forward" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_going_forward_chrome,
        R.string.tool_title_went_forward_chrome,
    )
    "reload" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_reloading_chrome,
        R.string.tool_title_reloaded_chrome,
    )
    "evaluate", "execute_js", "get_text", "get_page_info", "find_elements", "get_readable", "get_backbone", "wait_for_dom_stable" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_evaluating_chrome,
        R.string.tool_title_evaluated_chrome,
    )
    "screenshot" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_capturing_chrome,
        R.string.tool_title_captured_chrome,
    )
    "stop" -> toolStatusLabel(
        isRunning,
        R.string.tool_title_stopping_chrome,
        R.string.tool_title_stopped_chrome,
    )
    else -> toolStatusLabel(
        isRunning,
        R.string.tool_title_using_chrome,
        R.string.tool_title_used_chrome,
    )
}

private fun formatAetherCategories(arguments: JSONObject?): String {
    val categories = arguments?.optJSONArray("categories") ?: return ""
    return buildList {
        for (index in 0 until categories.length()) {
            val value = categories.optString(index).trim()
            if (value.isNotBlank()) add(value)
        }
    }.joinToString(",")
}

private fun optAetherString(
    arguments: JSONObject?,
    primary: String,
    secondary: String,
): String = arguments?.optString(primary).orEmpty().ifBlank {
    arguments?.optString(secondary).orEmpty()
}

private fun parseJsonObject(rawValue: String): JSONObject? =
    if (rawValue.isBlank()) null else runCatching { JSONObject(rawValue) }.getOrNull()

private fun agentModePreviewBackdropBrush(): Brush = Brush.linearGradient(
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

@Composable
private fun ComposerActionChip(
    label: String,
    icon: ImageVector,
    iconTint: Color = Color(0xFF4F8CFF),
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFE8F1FF))
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            modifier = Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = Color(0xFF2E6FD5),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.common_remove),
                tint = Color(0xFF4F8CFF),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun ComposerPlusMenuRow(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconContainerColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = AetherOnSurface,
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(AetherPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = AetherPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
