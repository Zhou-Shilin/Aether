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

internal const val ToolInvocationCollapseThreshold = 3
internal const val ToolTransitionDurationMillis = 360
internal const val ToolInvocationAutoExpandDelayMillis = 1_000L
internal const val ToolGroupCollapseStageDelayMillis = 180L
internal const val FaviconFetchTimeoutMillis = 3_000
internal const val MinimumEpochMillis = 946_684_800_000L
internal const val TavilyFallbackDomain = "tavily.com"
internal const val DefaultFaviconUserAgent =
    "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"
internal val ToolTransitionEasing = CubicBezierEasing(0.22f, 0.84f, 0.18f, 1f)
internal val ToolGroupIndent = 14.dp
internal val TimelineGlyphWidth = 22.dp
internal val TimelineIconSize = 18.dp
internal val TimelineLineWidth = 2.dp
internal val TimelineLineTopGap = 9.dp
internal val TimelineLineBottomGap = 0.dp
internal val MessageTimestampFormatter = DateTimeFormatter.ofPattern("MMMM d, h:mm a", Locale.US)

@Composable
fun ConversationMessageBubble(
    message: ChatMessage,
    actionsEnabled: Boolean,
    workspaceDirectory: String?,
    allowRootImageRead: Boolean = false,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onOpenLink: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onRedo: () -> Unit,
    onRetry: () -> Unit,
    onSwitchBranch: (Int) -> Unit,
    sessionTotalTokens: Long? = null,
) {
    if (message.author == MessageAuthor.User) {
        UserMessageBlock(
            message = message,
            onOpenAttachment = onOpenAttachment,
            onEdit = onEdit,
            onCopy = onCopy,
            onRetry = onRetry,
            onSwitchBranch = onSwitchBranch,
        )
    } else {
        AssistantMessageBlock(
            message = message,
            actionsEnabled = actionsEnabled,
            showActions = !message.assistantActionsHidden,
            workspaceDirectory = workspaceDirectory,
            allowRootImageRead = allowRootImageRead,
            onOpenAttachment = onOpenAttachment,
            onOpenLink = onOpenLink,
            onCopy = onCopy,
            onRedo = onRedo,
            onDelete = onDelete,
            sessionTotalTokens = sessionTotalTokens,
        )
    }
}

@Composable
fun SurfaceNotice(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    actionEnabled: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
            .clip(RoundedCornerShape(24.dp))
            .background(AetherSurface.copy(alpha = 0.96f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = AetherOnSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant)
        }
        ActionIconLabel(
            icon = Icons.Rounded.Close,
            label = actionLabel,
            enabled = actionEnabled,
            onClick = onAction,
        )
    }
}

@Composable
fun TermuxSetupNotice(
    setupState: TermuxSetupState,
    onRequestPermission: () -> Unit,
    onOpenAppPermissions: () -> Unit,
    onOpenTermuxSettings: () -> Unit,
    onOpenTermux: () -> Unit,
    onInstallTermux: () -> Unit,
    onRefresh: () -> Unit,
    showRefreshAction: Boolean = true,
    onDismiss: (() -> Unit)? = null,
) {
    if (setupState.isReady) return
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val setupCommandCopiedLabel = stringResource(R.string.termux_setup_command_copied)

    fun copyTermuxSetupCommand() {
        clipboardManager.setText(AnnotatedString(TermuxContract.ExternalAppsSetupCommand))
        Toast.makeText(
            context,
            setupCommandCopiedLabel,
            Toast.LENGTH_SHORT,
        ).show()
    }
    fun copyTermuxSetupCommandAndOpenTermux() {
        copyTermuxSetupCommand()
        onOpenTermux()
    }
    val showInactiveTermuxPrompt = setupState.previouslyConfigured &&
        (setupState.issue == TermuxSetupIssue.DispatchFailed ||
            setupState.issue == TermuxSetupIssue.ExternalAppsDisabled)

    val title: String
    val subtitle: String

    when (setupState.issue) {
        TermuxSetupIssue.NotInstalled -> {
            title = stringResource(R.string.termux_install_to_enable_bash)
            subtitle = stringResource(R.string.termux_runs_shell_commands_on_device)
        }

        TermuxSetupIssue.PermissionMissing -> {
            title = stringResource(R.string.termux_grant_command_access)
            subtitle = stringResource(R.string.termux_allow_run_commands_permission)
        }

        TermuxSetupIssue.ExternalAppsDisabled -> {
            if (showInactiveTermuxPrompt) {
                title = stringResource(R.string.termux_not_running_background)
                subtitle = stringResource(R.string.termux_keep_running_and_refresh)
            } else {
                title = stringResource(R.string.termux_enable_external_apps)
                subtitle = stringResource(R.string.termux_paste_setup_command_and_refresh)
            }
        }

        TermuxSetupIssue.DispatchFailed -> {
            if (showInactiveTermuxPrompt) {
                title = stringResource(R.string.termux_not_running_background)
                subtitle = stringResource(R.string.termux_keep_running_and_refresh)
            } else {
                title = stringResource(R.string.termux_finish_setup)
                val fallbackSubtitle = stringResource(R.string.termux_open_once_verify_settings)
                subtitle = setupState.detail.ifBlank { fallbackSubtitle }
            }
        }

        TermuxSetupIssue.Ready -> return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
            .clip(RoundedCornerShape(24.dp))
            .background(AetherSurface.copy(alpha = 0.96f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = AetherOnSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant)
                if (setupState.detail.isNotBlank() && setupState.detail != subtitle) {
                    Text(setupState.detail, style = MaterialTheme.typography.bodySmall, color = AetherOnSurfaceVariant)
                }
            }
            if (onDismiss != null) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.common_close),
                        tint = AetherOnSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (setupState.issue) {
                TermuxSetupIssue.NotInstalled -> {
                    ActionIconLabel(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        label = stringResource(R.string.termux_install_termux),
                        enabled = true,
                        onClick = onInstallTermux,
                    )
                    if (showRefreshAction) {
                        ActionIconLabel(
                            icon = Icons.Rounded.Refresh,
                            label = stringResource(R.string.common_refresh),
                            enabled = true,
                            onClick = onRefresh,
                        )
                    }
                }

                TermuxSetupIssue.PermissionMissing -> {
                    ActionIconLabel(
                        icon = Icons.Rounded.Settings,
                        label = stringResource(R.string.termux_grant_access),
                        enabled = true,
                        onClick = onRequestPermission,
                    )
                    ActionIconLabel(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        label = stringResource(R.string.termux_app_settings),
                        enabled = true,
                        onClick = onOpenAppPermissions,
                    )
                }

                TermuxSetupIssue.ExternalAppsDisabled -> {
                    if (showInactiveTermuxPrompt) {
                        ActionIconLabel(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            label = stringResource(R.string.common_open),
                            enabled = true,
                            onClick = onOpenTermux,
                        )
                    } else {
                        ActionIconLabel(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            label = stringResource(R.string.termux_copy_and_open_termux),
                            enabled = true,
                            onClick = ::copyTermuxSetupCommandAndOpenTermux,
                        )
                    }
                    if (showRefreshAction) {
                        ActionIconLabel(
                            icon = Icons.Rounded.Refresh,
                            label = stringResource(R.string.common_refresh),
                            enabled = true,
                            onClick = onRefresh,
                        )
                    }
                }

                TermuxSetupIssue.DispatchFailed -> {
                    if (showInactiveTermuxPrompt) {
                        ActionIconLabel(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            label = stringResource(R.string.common_open),
                            enabled = true,
                            onClick = onOpenTermux,
                        )
                    } else {
                        ActionIconLabel(
                            icon = Icons.Rounded.ContentCopy,
                            label = stringResource(R.string.termux_copy_setup_command),
                            enabled = true,
                            onClick = ::copyTermuxSetupCommand,
                        )
                        ActionIconLabel(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            label = stringResource(R.string.termux_open_termux),
                            enabled = true,
                            onClick = onOpenTermux,
                        )
                        ActionIconLabel(
                            icon = Icons.Rounded.Settings,
                            label = stringResource(R.string.termux_settings),
                            enabled = true,
                            onClick = onOpenTermuxSettings,
                        )
                    }
                    if (showRefreshAction) {
                        ActionIconLabel(
                            icon = Icons.Rounded.Refresh,
                            label = stringResource(R.string.common_refresh),
                            enabled = true,
                            onClick = onRefresh,
                        )
                    }
                }

                TermuxSetupIssue.Ready -> Unit
            }
        }
    }
}

@Composable
fun ComposerAttachmentTray(
    attachments: List<ChatAttachment>,
    onRemoveAttachment: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
            .clip(RoundedCornerShape(24.dp))
            .background(AetherSurface.copy(alpha = 0.96f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        attachments.forEach { attachment ->
            if (attachment.kind == AttachmentKind.Image) {
                ComposerImageAttachmentCard(attachment = attachment, onRemove = { onRemoveAttachment(attachment.id) })
            } else {
                ComposerFileAttachmentCard(attachment = attachment, onRemove = { onRemoveAttachment(attachment.id) })
            }
        }
    }
}

@Composable
internal fun UserMessageBlock(
    message: ChatMessage,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onRetry: () -> Unit,
    onSwitchBranch: (Int) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var selectTextExpanded by remember { mutableStateOf(false) }
    val branchNavigation = message.branchNavigation()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BoxWithConstraints {
            val userBubbleMaxWidth = (maxWidth * 0.72f).coerceIn(300.dp, 520.dp)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UserAttachments(message.attachments, onOpenAttachment)
                ShowcaseSkillBadge(message.id, message.providerPayloadJson)
                if (message.text.isNotBlank()) {
                    UserTextBubble(
                        text = message.text,
                        maxWidth = userBubbleMaxWidth,
                        onLongPress = { menuExpanded = true },
                    )
                }
                if (branchNavigation != null) {
                    UserMessageBranchSwitcher(
                        navigation = branchNavigation,
                        onPrevious = { onSwitchBranch(-1) },
                        onNext = { onSwitchBranch(1) },
                    )
                }
            }

            UserMessageActionDialog(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                timestamp = formatMessageTimestamp(message.createdAtMillis),
                onCopy = {
                    menuExpanded = false
                    onCopy()
                },
                onSelectText = {
                    menuExpanded = false
                    selectTextExpanded = true
                },
                onEdit = {
                    menuExpanded = false
                    onEdit()
                },
                onRetry = {
                    menuExpanded = false
                    onRetry()
                },
            )

            SelectUserMessageTextDialog(
                expanded = selectTextExpanded,
                text = message.text,
                onDismissRequest = { selectTextExpanded = false },
            )
        }
    }
}

@Composable
internal fun UserMessageActionDialog(
    expanded: Boolean,
    timestamp: String,
    onDismissRequest: () -> Unit,
    onCopy: () -> Unit,
    onSelectText: () -> Unit,
    onEdit: () -> Unit,
    onRetry: () -> Unit,
) {
    val menuVisibility = remember { MutableTransitionState(false) }
    menuVisibility.targetState = expanded
    if (!menuVisibility.currentState && !menuVisibility.targetState) return

    val density = LocalDensity.current
    val popupOffset = with(density) {
        IntOffset(x = 0, y = 30.dp.roundToPx())
    }

    Popup(
        alignment = Alignment.TopEnd,
        offset = popupOffset,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        AnimatedVisibility(
            visibleState = menuVisibility,
            enter = fadeIn() +
                scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 0f),
                ) +
                slideInVertically(initialOffsetY = { -it / 10 }),
            exit = fadeOut() +
                scaleOut(
                    targetScale = 0.96f,
                    transformOrigin = TransformOrigin(1f, 0f),
                ) +
                slideOutVertically(targetOffsetY = { -it / 12 }),
        ) {
            Column(
                modifier = Modifier
                    .width(228.dp)
                    .shadow(20.dp, RoundedCornerShape(30.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
                    .clip(RoundedCornerShape(30.dp))
                    .background(AetherSurface)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (timestamp.isNotBlank()) {
                    Text(
                        text = timestamp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = AetherOnSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                UserMessageActionRow(
                    icon = Icons.Rounded.ContentCopy,
                    label = stringResource(R.string.common_copy),
                    onClick = onCopy,
                )
                UserMessageActionRow(
                    icon = Icons.Rounded.Description,
                    label = stringResource(R.string.common_select_text),
                    onClick = onSelectText,
                )
                UserMessageActionRow(
                    icon = Icons.Rounded.Edit,
                    label = stringResource(R.string.common_edit_message),
                    onClick = onEdit,
                )
                UserMessageActionRow(
                    icon = Icons.Rounded.Refresh,
                    label = stringResource(R.string.common_retry),
                    onClick = onRetry,
                )
            }
        }
    }
}

@Composable
internal fun UserMessageBranchSwitcher(
    navigation: ChatBranchNavigation,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.padding(end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BranchStepButton(
            enabled = navigation.canGoPrevious,
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            onClick = onPrevious,
        )
        Text(
            text = "${navigation.selectedIndex + 1}/${navigation.branchCount}",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = AetherOnSurfaceVariant,
        )
        BranchStepButton(
            enabled = navigation.canGoNext,
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            onClick = onNext,
        )
    }
}

@Composable
internal fun BranchStepButton(
    enabled: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) AetherOnSurfaceVariant else AetherOnSurfaceVariant.copy(alpha = 0.32f),
            modifier = Modifier.size(30.dp),
        )
    }
}

@Composable
internal fun UserMessageActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AetherOnSurface,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = AetherOnSurface,
        )
    }
}

@Composable
internal fun SelectUserMessageTextDialog(
    expanded: Boolean,
    text: String,
    onDismissRequest: () -> Unit,
) {
    if (!expanded) return

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 520.dp)
                .shadow(22.dp, RoundedCornerShape(28.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
                .clip(RoundedCornerShape(28.dp))
                .background(AetherSurface)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.common_select_text),
                style = MaterialTheme.typography.titleMedium,
                color = AetherOnSurface,
            )
            SelectionContainer {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AetherOnSurface,
                )
            }
        }
    }
}

@Composable
internal fun UserAttachments(
    attachments: List<ChatAttachment>,
    onOpenAttachment: (ChatAttachment) -> Unit,
) {
    attachments.forEach { attachment ->
        when (attachment.kind) {
            AttachmentKind.Image -> UserImageAttachmentCard(attachment = attachment, onClick = { onOpenAttachment(attachment) })
            AttachmentKind.File -> UserFileAttachmentCard(attachment = attachment, onClick = { onOpenAttachment(attachment) })
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun UserTextBubble(
    text: String,
    maxWidth: Dp,
    onLongPress: () -> Unit,
) {
    Box(
        modifier = Modifier
            .widthIn(max = maxWidth)
            .shadow(10.dp, RoundedCornerShape(24.dp), ambientColor = AetherScrim, spotColor = AetherScrim)
            .clip(RoundedCornerShape(24.dp))
            .background(AetherMessageBubble)
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPress,
            )
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = AetherOnPrimaryContainer,
        )
    }
}

@Composable
internal fun AssistantMessageBlock(
    message: ChatMessage,
    actionsEnabled: Boolean,
    showActions: Boolean,
    workspaceDirectory: String?,
    allowRootImageRead: Boolean,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onOpenLink: (String) -> Unit,
    onCopy: () -> Unit,
    onRedo: () -> Unit,
    onDelete: () -> Unit,
    sessionTotalTokens: Long?,
) {
    val shouldFoldWorkBeforeFinalText = message.text.isNotBlank() &&
        (message.reasoningTrace != null ||
            message.thoughtDurationMillis != null ||
            message.toolInvocations.isNotEmpty() ||
            message.attachments.isNotEmpty())
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val context = LocalContext.current
        val replayToolInvocations = message.replayToolInvocations()
        val agentModeFrames = remember(context, replayToolInvocations) {
            buildAgentModeReplayFrames(context, replayToolInvocations)
        }

        val workContent: @Composable () -> Unit = {
            AssistantMessageWorkContent(
                message = message,
                agentModeFrames = agentModeFrames,
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onOpenAttachment = onOpenAttachment,
                onOpenLink = onOpenLink,
            )
        }
        if (shouldFoldWorkBeforeFinalText) {
            AgentWorkSummaryDisclosure(
                title = formatWorkedSummaryTitle(
                    workDurationMillisForMessages(
                        messages = listOf(message),
                        endAtMillis = message.createdAtMillis,
                    ),
                ),
                stateKey = "message-work-${message.id}",
                content = workContent,
            )
        }
        if (!shouldFoldWorkBeforeFinalText) {
        if (message.reasoningTrace != null) {
            ReasoningTraceStatus(
                trace = message.reasoningTrace,
                onOpenLink = onOpenLink,
            )
        } else {
            message.thoughtDurationMillis?.let { duration ->
                Text(
                    text = stringResource(R.string.chat_thought_for_duration, formatThoughtDuration(duration)),
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherOnSurfaceVariant,
                )
            }
        }
        if (agentModeFrames.isNotEmpty()) {
            AgentModeReplayPanel(
                frames = agentModeFrames,
                stateKey = "agent-mode-replay-${message.id}",
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onOpenLink = onOpenLink,
            )
        } else if (message.reasoningTrace == null) {
            ToolInvocationList(
                toolInvocations = message.toolInvocations,
                stateKey = "message-tools-${message.id}",
            )
        }
        AssistantAttachments(
            attachments = message.attachments,
            onOpenAttachment = onOpenAttachment,
        )
        }
        if (message.text.isNotBlank()) {
            MarkdownContent(
                markdown = message.text,
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onLinkClick = onOpenLink,
            )
        }
        if (message.statusText.isNotBlank()) {
            ReconnectingStatusCard(
                text = message.statusText,
                detail = message.statusDetail,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (showActions) {
            AssistantMessageActions(
                usageStatistics = message.usageStatistics,
                sessionTotalTokens = sessionTotalTokens,
                actionsEnabled = actionsEnabled,
                onCopy = onCopy,
                onRedo = onRedo,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
internal fun AssistantMessageWorkContent(
    message: ChatMessage,
    agentModeFrames: List<AgentModeReplayFrame>,
    workspaceDirectory: String?,
    allowRootImageRead: Boolean,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onOpenLink: (String) -> Unit,
) {
    if (message.reasoningTrace != null) {
        ReasoningTraceStatus(
            trace = message.reasoningTrace,
            onOpenLink = onOpenLink,
        )
    } else {
        message.thoughtDurationMillis?.let { duration ->
            Text(
                text = stringResource(R.string.chat_thought_for_duration, formatThoughtDuration(duration)),
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
            )
        }
    }
    if (agentModeFrames.isNotEmpty()) {
        AgentModeReplayPanel(
            frames = agentModeFrames,
            stateKey = "agent-mode-replay-${message.id}",
            workspaceDirectory = workspaceDirectory,
            allowRootImageRead = allowRootImageRead,
            onOpenLink = onOpenLink,
        )
    } else if (message.reasoningTrace == null) {
        ToolInvocationList(
            toolInvocations = message.toolInvocations,
            stateKey = "message-tools-${message.id}",
        )
    }
    AssistantAttachments(
        attachments = message.attachments,
        onOpenAttachment = onOpenAttachment,
    )
}

@Composable
fun ConversationAssistantGroupBubble(
    rawMessages: List<ChatMessage>,
    actionsEnabled: Boolean,
    workspaceDirectory: String?,
    allowRootImageRead: Boolean = false,
    onOpenAttachment: (ChatAttachment) -> Unit,
    onOpenLink: (String) -> Unit,
    onCopy: () -> Unit,
    onRedo: () -> Unit,
    onDelete: () -> Unit,
    sessionTotalTokens: Long? = null,
) {
    val messages = mergeAdjacentWorkMessages(rawMessages)
    if (messages.isEmpty()) return
    val groupUsageStatistics = messages.lastOrNull { it.usageStatistics != null }?.usageStatistics
    val thoughtDurationMillis = messages.lastOrNull()?.thoughtDurationMillis
    val hasReasoningTrace = messages.any { it.reasoningTrace != null }
    val showActions = messages.none { it.assistantActionsHidden }
    val context = LocalContext.current
    val agentModeReplayTimeline = remember(context, messages) {
        buildAgentModeReplayTimeline(context, messages)
    }
    val groupAgentModeFrames = agentModeReplayTimeline.frames
    val interleavedAgentModeTextIds = agentModeReplayTimeline.interleavedTextMessageIds
    val firstAgentModeMessageIndex = agentModeReplayTimeline.firstFrameMessageIndex
    val finalTextMessageIndex = messages.indexOfLast { message ->
        message.text.isNotBlank() && message.id !in interleavedAgentModeTextIds
    }
    if (groupAgentModeFrames.isNotEmpty()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AgentModeReplayPanel(
                frames = groupAgentModeFrames,
                stateKey = "agent-mode-replay-${messages.first().responseGroupId ?: messages.first().id}",
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onOpenLink = onOpenLink,
            )
            finalTextMessageIndex
                .takeIf { it >= 0 }
                ?.let { messages[it] }
                ?.let { message ->
                    MarkdownContent(
                        markdown = message.text,
                        workspaceDirectory = workspaceDirectory,
                        allowRootImageRead = allowRootImageRead,
                        onLinkClick = onOpenLink,
                    )
                }
            if (showActions) {
                AssistantMessageActions(
                    usageStatistics = groupUsageStatistics,
                    sessionTotalTokens = sessionTotalTokens,
                    actionsEnabled = actionsEnabled,
                    onCopy = onCopy,
                    onRedo = onRedo,
                    onDelete = onDelete,
                )
            }
        }
        return
    }
    val shouldFoldWorkBeforeFinalText = finalTextMessageIndex > 0
    val workMessages = if (shouldFoldWorkBeforeFinalText) {
        messages.take(finalTextMessageIndex)
    } else {
        emptyList()
    }
    val visibleMessages = if (shouldFoldWorkBeforeFinalText) {
        messages.drop(finalTextMessageIndex)
    } else {
        messages
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!shouldFoldWorkBeforeFinalText && !hasReasoningTrace) thoughtDurationMillis?.let { duration ->
            Text(
                text = stringResource(R.string.chat_thought_for_duration, formatThoughtDuration(duration)),
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
            )
        }
        if (shouldFoldWorkBeforeFinalText) {
            AgentWorkSummaryDisclosure(
                title = formatWorkedSummaryTitle(
                    workDurationMillisForMessages(
                        messages = messages,
                        endAtMillis = messages[finalTextMessageIndex].createdAtMillis,
                    ),
                ),
                stateKey = "assistant-work-${messages.first().responseGroupId ?: messages.first().id}",
            ) {
                if (groupAgentModeFrames.isNotEmpty()) {
                    AgentModeReplayPanel(
                        frames = groupAgentModeFrames,
                        stateKey = "agent-mode-replay-${messages.first().responseGroupId ?: messages.first().id}-folded",
                        workspaceDirectory = workspaceDirectory,
                        allowRootImageRead = allowRootImageRead,
                        onOpenLink = onOpenLink,
                    )
                }
                workMessages.forEachIndexed { index, message ->
                    AssistantGroupMessageContent(
                        message = message,
                        groupAgentModeFrames = if (groupAgentModeFrames.isNotEmpty() && index >= firstAgentModeMessageIndex) {
                            groupAgentModeFrames
                        } else {
                            emptyList()
                        },
                        interleavedAgentModeTextIds = interleavedAgentModeTextIds,
                        workspaceDirectory = workspaceDirectory,
                        allowRootImageRead = allowRootImageRead,
                        onOpenAttachment = onOpenAttachment,
                        onOpenLink = onOpenLink,
                    )
                }
            }
        }
        if (!shouldFoldWorkBeforeFinalText && groupAgentModeFrames.isNotEmpty() && firstAgentModeMessageIndex > 0) {
            messages.take(firstAgentModeMessageIndex).forEach { message ->
                AssistantGroupMessageContent(
                    message = message,
                    groupAgentModeFrames = emptyList(),
                    interleavedAgentModeTextIds = emptySet(),
                    workspaceDirectory = workspaceDirectory,
                    allowRootImageRead = allowRootImageRead,
                    onOpenAttachment = onOpenAttachment,
                    onOpenLink = onOpenLink,
                )
            }
        }
        if (!shouldFoldWorkBeforeFinalText && groupAgentModeFrames.isNotEmpty()) {
            AgentModeReplayPanel(
                frames = groupAgentModeFrames,
                stateKey = "agent-mode-replay-${messages.first().responseGroupId ?: messages.first().id}",
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onOpenLink = onOpenLink,
            )
        }
        messages.forEachIndexed { index, message ->
            if (shouldFoldWorkBeforeFinalText && message !in visibleMessages) {
                return@forEachIndexed
            }
            if (groupAgentModeFrames.isNotEmpty() && index < firstAgentModeMessageIndex) {
                return@forEachIndexed
            }
            AssistantGroupMessageContent(
                message = message,
                groupAgentModeFrames = groupAgentModeFrames,
                interleavedAgentModeTextIds = interleavedAgentModeTextIds,
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
                onOpenAttachment = onOpenAttachment,
                onOpenLink = onOpenLink,
            )
        }
        if (showActions) {
            AssistantMessageActions(
                usageStatistics = groupUsageStatistics,
                sessionTotalTokens = sessionTotalTokens,
                actionsEnabled = actionsEnabled,
                onCopy = onCopy,
                onRedo = onRedo,
                onDelete = onDelete,
            )
        }
    }
}

internal fun mergeAdjacentWorkMessages(messages: List<ChatMessage>): List<ChatMessage> {
    if (messages.size < 2) return messages
    return buildList {
        messages.forEach { message ->
            val previous = lastOrNull()
            val canMerge = previous != null &&
                previous.author == MessageAuthor.Agent &&
                message.author == MessageAuthor.Agent &&
                previous.text.isBlank() && message.text.isBlank() &&
                previous.statusText.isBlank() && message.statusText.isBlank() &&
                previous.attachments.isEmpty() && message.attachments.isEmpty() &&
                (previous.reasoningTrace != null || previous.toolInvocations.isNotEmpty()) &&
                (message.reasoningTrace != null || message.toolInvocations.isNotEmpty())
            if (!canMerge) {
                add(message)
                return@forEach
            }
            removeAt(lastIndex)
            val traces = listOfNotNull(previous.reasoningTrace, message.reasoningTrace)
            val tools = (previous.toolInvocations + previous.reasoningTrace?.toolInvocations.orEmpty() +
                message.toolInvocations + message.reasoningTrace?.toolInvocations.orEmpty())
                .distinctBy(ChatToolInvocation::id)
            val mergedTrace = traces.firstOrNull()?.copy(
                rawText = traces.map(ReasoningTrace::rawText).filter(String::isNotBlank).joinToString("\n"),
                chunks = traces.flatMap(ReasoningTrace::chunks),
                toolInvocations = tools,
                latestStatusText = traces.asReversed().firstOrNull { it.latestStatusText.isNotBlank() }
                    ?.latestStatusText.orEmpty(),
                startedAtMillis = (traces.map(ReasoningTrace::startedAtMillis) +
                    tools.map(ChatToolInvocation::startedAtMillis))
                    .filter { it > 0L }.minOrNull() ?: traces.first().startedAtMillis,
                completedAtMillis = if (traces.all { it.completedAtMillis != null } &&
                    tools.none(ChatToolInvocation::isRunning)) {
                    (traces.mapNotNull(ReasoningTrace::completedAtMillis) +
                        tools.mapNotNull(ChatToolInvocation::completedAtMillis))
                        .filter { it > 0L }.maxOrNull()
                } else {
                    null
                },
            )
            add(
                previous.copy(
                    toolInvocations = tools,
                    reasoningTrace = mergedTrace ?: previous.reasoningTrace,
                    thoughtDurationMillis = message.thoughtDurationMillis ?: previous.thoughtDurationMillis,
                ),
            )
        }
    }
}
