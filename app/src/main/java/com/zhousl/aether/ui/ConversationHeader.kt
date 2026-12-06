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
internal fun ConversationTopOverlay(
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
internal fun ConversationTopBar(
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
internal fun ConversationModelSelector(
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
internal fun reasoningEffortLabel(effort: String): String = when (effort.trim().lowercase()) {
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
internal fun ConversationMenuModeEntry(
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
internal fun ConversationReasoningEffortMenu(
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
internal fun ConversationModelListMenu(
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
internal fun ConversationModelMenuRow(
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
internal fun LabLogoBadge(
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

internal fun ModelCatalogInfo.toLabLogoPaths(): List<Path> {
    if (labLogoPathData.isEmpty()) return emptyList()
    return labLogoPathData.mapNotNull { pathData ->
        runCatching {
            PathParser.createPathFromPathData(pathData).asComposePath()
        }.getOrNull()
    }
}

internal fun labLogoTint(): Color = AetherOnSurface

@Composable
internal fun SelectedModelDisplay(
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

internal fun splitTrailingNumber(token: String): Pair<String, String?> {
    val match = Regex("^([A-Za-z]+)(\\d[\\w.]*)$").matchEntire(token) ?: return token to null
    return match.groupValues[1] to match.groupValues[2]
}

internal fun titleModelToken(token: String): String {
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
