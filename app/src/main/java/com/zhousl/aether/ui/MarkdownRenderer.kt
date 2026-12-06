package com.zhousl.aether.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.view.GestureDetector
import android.view.MotionEvent
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.ViewCompat
import com.zhousl.aether.AetherApplication
import com.zhousl.aether.R
import com.zhousl.aether.data.LocalRuntimeId
import com.zhousl.aether.data.RuntimeWorkspaceFileBridge
import com.zhousl.aether.data.WorkspaceFileBridge
import com.zhousl.aether.data.resolveWorkspaceRuntimeId
import com.zhousl.aether.termux.TermuxContract
import com.zhousl.aether.ui.theme.AetherOnSurface
import com.zhousl.aether.ui.theme.AetherOnSurfaceVariant
import com.zhousl.aether.ui.theme.AetherOutlineSoft
import com.zhousl.aether.ui.theme.AetherPrimary
import com.zhousl.aether.ui.theme.AetherSurface
import com.zhousl.aether.ui.theme.AetherSurfaceHigh
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URLDecoder
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

internal const val LinkAnnotationTag = "url"
internal const val MaxMarkdownImageBytes = 8 * 1024 * 1024
internal const val MarkdownHtmlBridgeName = "AetherMarkdownHtmlBridge"
internal const val MermaidScriptUrl = "https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.min.js"
internal const val KatexCssUrl = "https://cdn.jsdelivr.net/npm/katex@0.16.11/dist/katex.min.css"
internal const val KatexScriptUrl = "https://cdn.jsdelivr.net/npm/katex@0.16.11/dist/katex.min.js"
internal const val KatexAutoRenderScriptUrl = "https://cdn.jsdelivr.net/npm/katex@0.16.11/dist/contrib/auto-render.min.js"
internal const val MarkdownHtmlBaseUrl = "https://localhost/"
internal const val DefaultImageMinHeightDp = 160
internal const val DefaultImageMaxHeightDp = 420
internal const val DefaultMermaidMinHeightDp = 220
internal const val DefaultMermaidMaxHeightDp = 640
internal const val DefaultTextBlockMinHeightDp = 24
internal const val DefaultTextBlockMaxHeightDp = 2048
internal const val PreviewDialogMinHeightDp = 320
internal const val PreviewDialogMaxHeightDp = 820
internal val MarkdownTableMinColumnWidth = 128.dp
internal val MarkdownTableDescriptionMinColumnWidth = 160.dp
internal val MarkdownTableScrollableColumnWidth = 148.dp
internal val MarkdownImageHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()
}

data class MarkdownFadeSpan(
    val sourceRange: IntRange,
    val alpha: Float,
)

internal data class MarkdownSourceText(
    val text: String,
    val sourceOffset: Int,
)

internal data class MarkdownLine(
    val text: String,
    val startOffset: Int,
)

internal data class MarkdownImageSpec(
    val altText: String,
    val url: String,
    val layout: MarkdownMediaLayout = defaultMarkdownImageLayout(),
)

internal data class MarkdownImageLoadResult(
    val bitmap: ImageBitmap? = null,
    val html: String? = null,
    val error: String? = null,
)

internal data class MarkdownAutoLinkMatch(
    val displayText: String,
    val targetUrl: String,
)

internal data class MarkdownImageBinary(
    val bytes: ByteArray,
    val mimeType: String? = null,
)

internal data class MarkdownMediaLayout(
    val width: MarkdownMediaWidth? = null,
    val heightDp: Int? = null,
    val minHeightDp: Int? = null,
    val maxHeightDp: Int? = null,
    val fit: MarkdownMediaFit = MarkdownMediaFit.Contain,
    val scroll: Boolean = false,
    val showAll: Boolean = false,
)

internal sealed interface MarkdownMediaWidth {
    data class Fraction(val value: Float) : MarkdownMediaWidth
    data class DpValue(val value: Int) : MarkdownMediaWidth
}

internal enum class MarkdownMediaFit {
    Contain,
    Cover,
}

internal data class MarkdownMermaidSpec(
    val code: MarkdownSourceText,
    val layout: MarkdownMediaLayout = defaultMarkdownMermaidLayout(),
)

internal data class MarkdownCodeFenceHeader(
    val language: String,
    val attributes: Map<String, String>,
)

@Composable
fun MarkdownContent(
    markdown: String,
    modifier: Modifier = Modifier,
    color: Color = AetherOnSurface,
    workspaceDirectory: String? = null,
    allowRootImageRead: Boolean = false,
    onLinkClick: (String) -> Unit = {},
    fadeSpan: MarkdownFadeSpan? = null,
) {
    StreamingRevealContent(source = markdown, isStreaming = false) { visibleMarkdown ->
        MarkdownContentBody(visibleMarkdown, modifier, color, workspaceDirectory, allowRootImageRead, onLinkClick, fadeSpan)
    }
}

@Composable
internal fun MarkdownContentBody(
    markdown: String,
    modifier: Modifier,
    color: Color,
    workspaceDirectory: String?,
    allowRootImageRead: Boolean,
    onLinkClick: (String) -> Unit,
    fadeSpan: MarkdownFadeSpan?,
) {
    val normalizedMarkdown = remember(markdown) { markdown.replace("\r\n", "\n") }
    val blocks = remember(normalizedMarkdown) { parseMarkdown(normalizedMarkdown) }

    SelectionContainer {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            blocks.forEach { block ->
                when (block) {
                    is MarkdownBlock.Paragraph -> {
                        MarkdownParagraph(block.text, color, onLinkClick, fadeSpan)
                    }

                    is MarkdownBlock.Heading -> {
                        MarkdownHeading(block.level, block.text, onLinkClick, fadeSpan)
                    }

                    is MarkdownBlock.UnorderedList -> {
                        MarkdownBullets(block.items, onLinkClick, fadeSpan)
                    }

                    is MarkdownBlock.OrderedList -> {
                        MarkdownNumbers(block.items, onLinkClick, fadeSpan)
                    }

                    is MarkdownBlock.Quote -> {
                        MarkdownQuote(block.text, onLinkClick, fadeSpan)
                    }

                    is MarkdownBlock.Table -> {
                        MarkdownTable(block.headers, block.rows, onLinkClick, fadeSpan)
                    }

                    is MarkdownBlock.CodeFence -> {
                        MarkdownCodeFence(block.code, fadeSpan)
                    }

                    is MarkdownBlock.Image -> MarkdownImageBlock(
                        image = block.image,
                        workspaceDirectory = workspaceDirectory,
                        allowRootImageRead = allowRootImageRead,
                        onLinkClick = onLinkClick,
                    )

                    is MarkdownBlock.ImageGroup -> MarkdownImageGroup(block.images)
                    is MarkdownBlock.Mermaid -> MarkdownMermaidBlock(block.diagram)
                    MarkdownBlock.Rule -> HorizontalDivider(color = AetherOutlineSoft)
                }
            }
        }
    }
}

@Composable
internal fun MarkdownParagraph(
    text: MarkdownSourceText,
    color: Color,
    onLinkClick: (String) -> Unit,
    fadeSpan: MarkdownFadeSpan?,
) {
    MarkdownRichTextBlock(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = color,
        onLinkClick = onLinkClick,
        variant = MarkdownHtmlTextVariant.Paragraph,
        fadeSpan = fadeSpan,
    )
}

@Composable
internal fun MarkdownHeading(
    level: Int,
    text: MarkdownSourceText,
    onLinkClick: (String) -> Unit,
    fadeSpan: MarkdownFadeSpan?,
) {
    val style = when (level) {
        1 -> MaterialTheme.typography.headlineMedium
        2 -> MaterialTheme.typography.titleLarge
        3 -> MaterialTheme.typography.titleMedium
        else -> MaterialTheme.typography.labelLarge
    }

    MarkdownRichTextBlock(
        text = text,
        style = style,
        color = AetherOnSurface,
        onLinkClick = onLinkClick,
        variant = MarkdownHtmlTextVariant.Heading(level),
        fadeSpan = fadeSpan,
    )
}

@Composable
internal fun MarkdownBullets(
    items: List<MarkdownSourceText>,
    onLinkClick: (String) -> Unit,
    fadeSpan: MarkdownFadeSpan?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "\u2022",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AetherOnSurface,
                    modifier = Modifier.streamingBlockReveal(item.sourceOffset),
                )
                Spacer(modifier = Modifier.width(10.dp))
                MarkdownRichTextBlock(
                    text = item,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AetherOnSurface,
                    modifier = Modifier.weight(1f),
                    onLinkClick = onLinkClick,
                    variant = MarkdownHtmlTextVariant.ListItem,
                    fadeSpan = fadeSpan,
                )
            }
        }
    }
}

@Composable
internal fun MarkdownNumbers(
    items: List<MarkdownSourceText>,
    onLinkClick: (String) -> Unit,
    fadeSpan: MarkdownFadeSpan?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEachIndexed { index, item ->
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${index + 1}.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AetherOnSurface,
                    modifier = Modifier.streamingBlockReveal(item.sourceOffset),
                )
                Spacer(modifier = Modifier.width(10.dp))
                MarkdownRichTextBlock(
                    text = item,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AetherOnSurface,
                    modifier = Modifier.weight(1f),
                    onLinkClick = onLinkClick,
                    variant = MarkdownHtmlTextVariant.ListItem,
                    fadeSpan = fadeSpan,
                )
            }
        }
    }
}

@Composable
internal fun MarkdownQuote(
    text: MarkdownSourceText,
    onLinkClick: (String) -> Unit,
    fadeSpan: MarkdownFadeSpan?,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .background(AetherOutlineSoft, RoundedCornerShape(999.dp))
        )
        Spacer(modifier = Modifier.width(12.dp))
        MarkdownRichTextBlock(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = AetherOnSurface,
            modifier = Modifier.weight(1f),
            onLinkClick = onLinkClick,
            variant = MarkdownHtmlTextVariant.Quote,
            fadeSpan = fadeSpan,
        )
    }
}

@Composable
internal fun MarkdownTable(
    headers: List<MarkdownSourceText>,
    rows: List<List<MarkdownSourceText>>,
    onLinkClick: (String) -> Unit,
    fadeSpan: MarkdownFadeSpan?,
) {
    val columnCount = remember(headers, rows) {
        maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columnWidths = remember(columnCount, maxWidth) {
            markdownTableColumnWidths(columnCount, maxWidth)
        }
        val tableWidth = columnWidths.fold(0.dp) { width, columnWidth -> width + columnWidth }
            .coerceAtLeast(maxWidth)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .clip(RoundedCornerShape(18.dp))
                .background(AetherSurface.copy(alpha = 0.92f)),
        ) {
            MarkdownTableRow(
                cells = headers,
                columnWidths = columnWidths,
                tableWidth = tableWidth,
                onLinkClick = onLinkClick,
                fadeSpan = fadeSpan,
                isHeader = true,
            )
            rows.forEachIndexed { index, row ->
                MarkdownTableRow(
                    cells = row,
                    columnWidths = columnWidths,
                    tableWidth = tableWidth,
                    onLinkClick = onLinkClick,
                    fadeSpan = fadeSpan,
                    isHeader = false,
                    shaded = index % 2 == 1,
                )
            }
        }
    }
}

internal fun markdownTableColumnWidths(
    columnCount: Int,
    viewportWidth: Dp,
): List<Dp> {
    val normalizedColumnCount = columnCount.coerceAtLeast(1)
    return when {
        normalizedColumnCount == 1 -> listOf(viewportWidth.coerceAtLeast(MarkdownTableMinColumnWidth))
        normalizedColumnCount == 2 -> {
            val firstColumn = (viewportWidth * 0.42f).coerceAtLeast(MarkdownTableMinColumnWidth)
            val secondColumn = (viewportWidth - firstColumn)
                .coerceAtLeast(MarkdownTableDescriptionMinColumnWidth)
            listOf(firstColumn, secondColumn)
        }
        normalizedColumnCount == 3 -> {
            val columnWidth = (viewportWidth / normalizedColumnCount)
                .coerceAtLeast(MarkdownTableMinColumnWidth)
            List(normalizedColumnCount) { columnWidth }
        }
        else -> List(normalizedColumnCount) { MarkdownTableScrollableColumnWidth }
    }
}

@Composable
internal fun MarkdownTableRow(
    cells: List<MarkdownSourceText>,
    columnWidths: List<Dp>,
    tableWidth: Dp,
    onLinkClick: (String) -> Unit,
    fadeSpan: MarkdownFadeSpan?,
    isHeader: Boolean,
    shaded: Boolean = false,
) {
    Row(
        modifier = Modifier
            .width(tableWidth)
            .background(
                when {
                    isHeader -> AetherSurfaceHigh
                    shaded -> AetherSurface.copy(alpha = 0.68f)
                    else -> Color.Transparent
                }
            )
    ) {
        columnWidths.forEachIndexed { index, columnWidth ->
            val cell = cells.getOrNull(index) ?: MarkdownSourceText("", 0)
            Box(
                modifier = Modifier
                    .width(columnWidth)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                MarkdownRichTextBlock(
                    text = cell,
                    style = if (isHeader) {
                        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = AetherOnSurface,
                    modifier = Modifier.heightIn(min = 20.dp),
                    onLinkClick = onLinkClick,
                    variant = MarkdownHtmlTextVariant.TableCell(isHeader = isHeader),
                    fadeSpan = fadeSpan,
                )
            }
        }
    }
}

@Composable
internal fun MarkdownCodeFence(
    code: MarkdownSourceText,
    fadeSpan: MarkdownFadeSpan?,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .streamingBlockReveal(code.sourceOffset)
            .background(AetherSurfaceHigh, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = plainMarkdownText(code.text, code.sourceOffset, fadeSpan),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            color = AetherOnSurface,
        )
    }
}

@Composable
internal fun MarkdownImageBlock(
    image: MarkdownImageSpec,
    workspaceDirectory: String?,
    allowRootImageRead: Boolean,
    onLinkClick: (String) -> Unit,
) {
    val context = LocalContext.current
    val appRuntime = remember(context) {
        (context.applicationContext as? AetherApplication)?.runtime
    }
    val workspaceFileBridge = remember(context, appRuntime) {
        appRuntime?.workspaceFileBridge ?: WorkspaceFileBridge(context)
    }
    val runtimeWorkspaceFileBridge = appRuntime?.runtimeWorkspaceFileBridge
    val resolvedUrl = remember(image.url) { normalizeMarkdownImageUrl(image.url).orEmpty() }
    val originalLinkTarget = remember(resolvedUrl, workspaceDirectory) {
        buildMarkdownImageOriginalLinkTarget(
            rawUrl = resolvedUrl,
            workspaceFileBridge = workspaceFileBridge,
            workspaceDirectory = workspaceDirectory,
        )
    }
    val imageState by produceState(
        initialValue = MarkdownImageLoadResult(),
        key1 = resolvedUrl,
        key2 = workspaceDirectory,
        key3 = allowRootImageRead,
    ) {
        value = withContext(Dispatchers.IO) {
            loadMarkdownImage(
                context = context,
                workspaceFileBridge = workspaceFileBridge,
                runtimeWorkspaceFileBridge = runtimeWorkspaceFileBridge,
                rawUrl = resolvedUrl,
                workspaceDirectory = workspaceDirectory,
                allowRootImageRead = allowRootImageRead,
            )
        }
    }
    var showPreview by remember(resolvedUrl) { mutableStateOf(false) }
    val canPreview = imageState.bitmap != null || imageState.html != null

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MarkdownMediaWidthContainer(layout = image.layout) { widthModifier ->
            when {
                imageState.html != null -> MarkdownHtmlBlock(
                    html = imageState.html!!,
                    layout = image.layout,
                    defaultMinHeightDp = 1,
                    defaultMaxHeightDp = DefaultImageMaxHeightDp,
                    modifier = widthModifier
                        .clip(RoundedCornerShape(8.dp)),
                    backgroundColor = Color.Transparent,
                    onTap = if (canPreview) {
                        { showPreview = true }
                    } else {
                        null
                    },
                )

                imageState.bitmap != null -> MarkdownBitmapImageBlock(
                    bitmap = imageState.bitmap!!,
                    altText = image.altText,
                    layout = image.layout,
                    modifier = widthModifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showPreview = true },
                )

                else -> Box(
                    modifier = widthModifier
                        .heightIn(
                            min = 72.dp,
                            max = (image.layout.maxHeightDp ?: DefaultImageMaxHeightDp).dp,
                        )
                        .clip(RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (imageState.error != null) {
                        Text(
                            text = imageState.error.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherOnSurfaceVariant,
                        )
                    } else {
                        CircularProgressIndicator()
                    }
                }
            }
        }
        if (image.altText.isNotBlank()) {
            Text(
                text = image.altText,
                style = MaterialTheme.typography.bodySmall,
                color = AetherOnSurfaceVariant,
            )
        }
        if (!originalLinkTarget.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.markdown_open_original),
                style = MaterialTheme.typography.bodySmall,
                color = AetherPrimary,
                modifier = Modifier.clickable { onLinkClick(originalLinkTarget) },
            )
        }
    }

    if (showPreview && canPreview) {
        MarkdownImagePreviewDialog(
            altText = image.altText,
            imageState = imageState,
            originalLinkTarget = originalLinkTarget,
            onDismiss = { showPreview = false },
            onOpenLink = onLinkClick,
        )
    }
}

@Composable
internal fun MarkdownImageGroup(
    images: List<MarkdownImageSpec>,
) {
    MarkdownHtmlBlock(
        html = remember(images) { buildMarkdownBadgeGroupHtml(images) },
        layout = MarkdownMediaLayout(
            minHeightDp = 1,
            maxHeightDp = 120,
            showAll = true,
        ),
        defaultMinHeightDp = 1,
        defaultMaxHeightDp = 120,
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = Color.Transparent,
    )
}

@Composable
internal fun MarkdownMermaidBlock(
    diagram: MarkdownMermaidSpec,
) {
    val renderErrorTitle = stringResource(R.string.markdown_mermaid_error_render)
    val invalidSyntaxError = stringResource(R.string.markdown_mermaid_error_invalid_syntax)
    val previewLayout = remember(diagram.layout) {
        diagram.layout.copy(
            heightDp = null,
            minHeightDp = PreviewDialogMinHeightDp,
            maxHeightDp = PreviewDialogMaxHeightDp,
            scroll = true,
            showAll = false,
        )
    }
    var showPreview by remember(diagram.code.text, diagram.layout) { mutableStateOf(false) }
    MarkdownMediaWidthContainer(layout = diagram.layout) { widthModifier ->
        MarkdownHtmlBlock(
            html = remember(diagram.code.text, diagram.layout) {
                buildMermaidHtml(
                    code = diagram.code.text,
                    layout = diagram.layout,
                    renderErrorTitle = renderErrorTitle,
                    invalidSyntaxError = invalidSyntaxError,
                )
            },
            layout = diagram.layout,
            defaultMinHeightDp = DefaultMermaidMinHeightDp,
            defaultMaxHeightDp = DefaultMermaidMaxHeightDp,
            modifier = widthModifier
                .clip(RoundedCornerShape(18.dp))
                .background(AetherSurface),
            onTap = { showPreview = true },
        )
    }

    if (showPreview) {
        MarkdownMermaidPreviewDialog(
            html = remember(diagram.code.text, previewLayout) {
                buildMermaidHtml(
                    code = diagram.code.text,
                    layout = previewLayout,
                    renderErrorTitle = renderErrorTitle,
                    invalidSyntaxError = invalidSyntaxError,
                )
            },
            onDismiss = { showPreview = false },
        )
    }
}

@Composable
internal fun MarkdownHtmlBlock(
    html: String,
    layout: MarkdownMediaLayout,
    defaultMinHeightDp: Int,
    defaultMaxHeightDp: Int,
    modifier: Modifier = Modifier,
    backgroundColor: Color = AetherSurface,
    onTap: (() -> Unit)? = null,
    onLinkClick: ((String) -> Unit)? = null,
) {
    val density = LocalDensity.current.density
    val safeCeilingDp = maxComposeSafeDpForDensity(density = density, capDp = SafeMaxMarkdownDimensionDp)
    val resolvedMinHeightDp = (layout.minHeightDp ?: defaultMinHeightDp).coerceIn(1, safeCeilingDp)
    var measuredHeightDp by remember(html) { mutableIntStateOf(resolvedMinHeightDp) }
    var hasMeasuredContent by remember(html) { mutableStateOf(false) }
    val appliedHeightDp = resolveSafeMarkdownHtmlHeightDp(
        measuredHeightDp = measuredHeightDp,
        hasMeasuredContent = hasMeasuredContent,
        layoutMinHeightDp = layout.minHeightDp,
        layoutMaxHeightDp = layout.maxHeightDp,
        layoutHeightDp = layout.heightDp,
        showAll = layout.showAll,
        scroll = layout.scroll,
        defaultMinHeightDp = defaultMinHeightDp,
        defaultMaxHeightDp = defaultMaxHeightDp,
        density = density,
        maxSafeHeightDp = SafeMaxMarkdownDimensionDp,
    )
    val enableHorizontalScroll = layout.scroll && !layout.showAll
    val enableVerticalScroll = enableHorizontalScroll || measuredHeightDp > appliedHeightDp

    AndroidView(
        modifier = modifier.height(appliedHeightDp.dp),
        factory = { context ->
            val gestureDetector = GestureDetector(
                context,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onSingleTapConfirmed(event: MotionEvent): Boolean {
                        onTap?.invoke()
                        return false
                    }
                },
            )
            WebView(context).apply {
                setBackgroundColor(backgroundColor.toArgb())
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.loadsImagesAutomatically = true
                settings.allowFileAccess = true
                settings.allowContentAccess = true
                // Keep CSS px 1:1 with Compose dp so narrow containers (e.g. table cells with KaTeX)
                // never trigger overview zoom-out and vertical viewport height inflation.
                settings.useWideViewPort = false
                settings.loadWithOverviewMode = false
                isVerticalScrollBarEnabled = enableVerticalScroll
                isHorizontalScrollBarEnabled = enableHorizontalScroll
                isFocusable = true
                isFocusableInTouchMode = true
                ViewCompat.setNestedScrollingEnabled(this, enableVerticalScroll || enableHorizontalScroll)
                webChromeClient = WebChromeClient()
                addJavascriptInterface(
                    MarkdownHtmlBridge(
                        maxSafeHeightDp = safeCeilingDp,
                        onHeightMeasured = { measuredHeight ->
                            measuredHeightDp = measuredHeight
                            hasMeasuredContent = true
                        },
                        onTap = onTap,
                        onLinkClick = onLinkClick,
                    ),
                    MarkdownHtmlBridgeName,
                )
                setOnTouchListener { view, event ->
                    if (isVerticalScrollBarEnabled || isHorizontalScrollBarEnabled) {
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN,
                            MotionEvent.ACTION_MOVE -> view.parent?.requestDisallowInterceptTouchEvent(true)
                            MotionEvent.ACTION_UP,
                            MotionEvent.ACTION_CANCEL -> view.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    gestureDetector.onTouchEvent(event)
                    false
                }
                setOnClickListener { onTap?.invoke() }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val targetUrl = request?.url?.toString().orEmpty()
                        if (targetUrl.isBlank()) return false
                        onLinkClick?.invoke(targetUrl)
                        return true
                    }

                    override fun onPageFinished(
                        view: WebView?,
                        url: String?,
                    ) {
                        super.onPageFinished(view, url)
                        view?.evaluateJavascript("window.reportAetherHeight && window.reportAetherHeight();", null)
                    }
                }
            }
        },
        update = { webView ->
            webView.isVerticalScrollBarEnabled = enableVerticalScroll
            webView.isHorizontalScrollBarEnabled = enableHorizontalScroll
            ViewCompat.setNestedScrollingEnabled(webView, enableVerticalScroll || enableHorizontalScroll)
            if (webView.tag != html) {
                webView.tag = html
                webView.loadDataWithBaseURL(
                    MarkdownHtmlBaseUrl,
                    html,
                    "text/html",
                    "utf-8",
                    null,
                )
            }
        },
    )
}

@Composable
internal fun MarkdownBitmapImageBlock(
    bitmap: ImageBitmap,
    altText: String,
    layout: MarkdownMediaLayout,
    modifier: Modifier = Modifier,
) {
    val contentScale = if (layout.fit == MarkdownMediaFit.Cover) {
        ContentScale.Crop
    } else {
        ContentScale.Fit
    }
    val density = LocalDensity.current.density
    BoxWithConstraints(modifier = modifier) {
        val resolvedMaxHeight = (layout.maxHeightDp ?: DefaultImageMaxHeightDp).dp
        val explicitHeight = layout.heightDp?.dp
        val naturalWidth = if (bitmap.width > 0) {
            bitmap.width.dp.coerceAtMost(maxWidth)
        } else {
            maxWidth
        }
        val renderWidth = if (layout.width == null) naturalWidth else maxWidth
        val naturalHeight = if (bitmap.width > 0 && bitmap.height > 0) {
            renderWidth * (bitmap.height.toFloat() / bitmap.width.toFloat())
        } else {
            resolvedMaxHeight
        }
        val containerHeight = resolveSafeMarkdownBitmapHeightDp(
            naturalHeightDp = naturalHeight.value,
            layoutMaxHeightDp = layout.maxHeightDp,
            layoutHeightDp = layout.heightDp,
            showAll = layout.showAll,
            defaultMaxHeightDp = DefaultImageMaxHeightDp,
            density = density,
            maxSafeHeightDp = SafeMaxMarkdownDimensionDp,
        ).dp
        val needsVerticalScroll = (!layout.showAll && layout.scroll && naturalHeight > containerHeight) ||
            (layout.showAll && naturalHeight > containerHeight)

        Box(
            modifier = Modifier
                .width(renderWidth)
                .height(containerHeight),
            contentAlignment = if (needsVerticalScroll) Alignment.TopCenter else Alignment.Center,
        ) {
            when {
                needsVerticalScroll -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = altText.takeIf { it.isNotBlank() },
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = contentScale,
                    )
                }

                explicitHeight != null || (!layout.showAll && naturalHeight > containerHeight) -> Image(
                    bitmap = bitmap,
                    contentDescription = altText.takeIf { it.isNotBlank() },
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale,
                )

                else -> Image(
                    bitmap = bitmap,
                    contentDescription = altText.takeIf { it.isNotBlank() },
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = contentScale,
                )
            }
        }
    }
}

@Composable
internal fun MarkdownMediaWidthContainer(
    layout: MarkdownMediaLayout,
    content: @Composable (Modifier) -> Unit,
) {
    val outerModifier = if (layout.width is MarkdownMediaWidth.DpValue) {
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
    } else {
        Modifier.fillMaxWidth()
    }

    Box(modifier = outerModifier) {
        content(Modifier.markdownMediaWidth(layout.width))
    }
}

internal fun Modifier.markdownMediaWidth(
    mediaWidth: MarkdownMediaWidth?,
): Modifier = when (mediaWidth) {
    null -> fillMaxWidth()
    is MarkdownMediaWidth.Fraction -> fillMaxWidth(mediaWidth.value.coerceIn(0.1f, 1f))
    is MarkdownMediaWidth.DpValue -> width(clampMarkdownMediaDp(mediaWidth.value).dp)
}

@Composable
internal fun MarkdownImagePreviewDialog(
    altText: String,
    imageState: MarkdownImageLoadResult,
    originalLinkTarget: String?,
    onDismiss: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    val fallbackTitle = stringResource(R.string.markdown_image_preview_title)
    MarkdownPreviewDialogFrame(
        title = altText.ifBlank { fallbackTitle },
        onDismiss = onDismiss,
    ) {
        when {
            imageState.bitmap != null -> MarkdownBitmapPreviewBlock(
                bitmap = imageState.bitmap,
                altText = altText,
                maxHeightDp = PreviewDialogMaxHeightDp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(AetherSurfaceHigh),
            )

            imageState.html != null -> MarkdownHtmlBlock(
                html = imageState.html,
                layout = MarkdownMediaLayout(
                    maxHeightDp = PreviewDialogMaxHeightDp,
                    scroll = true,
                    showAll = false,
                ),
                defaultMinHeightDp = 1,
                defaultMaxHeightDp = PreviewDialogMaxHeightDp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(AetherSurfaceHigh),
                backgroundColor = AetherSurfaceHigh,
            )

            else -> Text(
                text = imageState.error ?: stringResource(R.string.markdown_preview_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = AetherOnSurfaceVariant,
            )
        }

        if (!originalLinkTarget.isNullOrBlank()) {
            Text(
                text = stringResource(R.string.markdown_open_original),
                style = MaterialTheme.typography.bodyMedium,
                color = AetherPrimary,
                modifier = Modifier.clickable { onOpenLink(originalLinkTarget) },
            )
        }
    }
}

@Composable
internal fun MarkdownMermaidPreviewDialog(
    html: String,
    onDismiss: () -> Unit,
) {
    MarkdownPreviewDialogFrame(
        title = stringResource(R.string.markdown_mermaid_preview_title),
        onDismiss = onDismiss,
    ) {
        MarkdownHtmlBlock(
            html = html,
            layout = MarkdownMediaLayout(
                minHeightDp = PreviewDialogMinHeightDp,
                maxHeightDp = PreviewDialogMaxHeightDp,
                scroll = true,
                showAll = false,
            ),
            defaultMinHeightDp = PreviewDialogMinHeightDp,
            defaultMaxHeightDp = PreviewDialogMaxHeightDp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(AetherSurfaceHigh),
            backgroundColor = AetherSurfaceHigh,
        )
    }
}

@Composable
internal fun MarkdownPreviewDialogFrame(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(AetherSurface.copy(alpha = 0.98f))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AetherOnSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.common_close),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherPrimary,
                    modifier = Modifier.clickable(onClick = onDismiss),
                )
            }
            content()
        }
    }
}

@Composable
internal fun MarkdownBitmapPreviewBlock(
    bitmap: ImageBitmap,
    altText: String,
    maxHeightDp: Int,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val maxHeight = maxHeightDp.dp
        val naturalHeight = if (bitmap.width > 0 && bitmap.height > 0) {
            maxWidth * (bitmap.height.toFloat() / bitmap.width.toFloat())
        } else {
            maxHeight
        }
        val containerHeight = naturalHeight.coerceAtMost(maxHeight).coerceAtLeast(1.dp)
        val needsVerticalScroll = naturalHeight > containerHeight

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(containerHeight)
                .padding(12.dp),
            contentAlignment = if (needsVerticalScroll) Alignment.TopCenter else Alignment.Center,
        ) {
            if (needsVerticalScroll) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = altText.takeIf { it.isNotBlank() },
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.Fit,
                    )
                }
            } else {
                Image(
                    bitmap = bitmap,
                    contentDescription = altText.takeIf { it.isNotBlank() },
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

internal sealed interface MarkdownHtmlTextVariant {
    data object Paragraph : MarkdownHtmlTextVariant
    data class Heading(val level: Int) : MarkdownHtmlTextVariant
    data object ListItem : MarkdownHtmlTextVariant
    data object Quote : MarkdownHtmlTextVariant
    data class TableCell(val isHeader: Boolean) : MarkdownHtmlTextVariant
}

@Composable
internal fun MarkdownRichTextBlock(
    text: MarkdownSourceText,
    style: TextStyle,
    color: Color,
    onLinkClick: (String) -> Unit,
    variant: MarkdownHtmlTextVariant,
    fadeSpan: MarkdownFadeSpan?,
    modifier: Modifier = Modifier,
) {
    val shouldUseMathHtml = remember(text.text) {
        containsRenderableMarkdownMath(text.text)
    }
    if (shouldUseMathHtml) {
        MarkdownTextHtmlBlock(
            text = text.text,
            variant = variant,
            modifier = modifier.streamingBlockReveal(text.sourceOffset),
            onLinkClick = onLinkClick,
        )
        return
    }

    MarkdownText(
        text = remember(text, fadeSpan) { inlineMarkdown(text.text, text.sourceOffset, fadeSpan) },
        style = style,
        color = color,
        modifier = modifier,
        onLinkClick = onLinkClick,
    )
}

@Composable
internal fun MarkdownTextHtmlBlock(
    text: String,
    variant: MarkdownHtmlTextVariant,
    modifier: Modifier = Modifier,
    onLinkClick: (String) -> Unit,
) {
    val html = remember(text, variant) {
        buildMarkdownTextHtml(
            text = text,
            variant = variant,
        )
    }
    MarkdownHtmlBlock(
        html = html,
        layout = MarkdownMediaLayout(
            maxHeightDp = DefaultTextBlockMaxHeightDp,
            showAll = false,
        ),
        defaultMinHeightDp = DefaultTextBlockMinHeightDp,
        defaultMaxHeightDp = DefaultTextBlockMaxHeightDp,
        modifier = modifier.fillMaxWidth(),
        backgroundColor = Color.Transparent,
        onLinkClick = onLinkClick,
    )
}

@Composable
internal fun MarkdownText(
    text: AnnotatedString,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    onLinkClick: (String) -> Unit,
) {
    val hasLinks = text.getStringAnnotations(
        tag = LinkAnnotationTag,
        start = 0,
        end = text.length,
    ).isNotEmpty()

    RevealingMarkdownText(
        text = text,
        style = style.copy(color = color, textDirection = TextDirection.Content),
        modifier = modifier,
        onClick = if (!hasLinks) null else { offset ->
            text.getStringAnnotations(LinkAnnotationTag, offset, offset)
                .firstOrNull()?.let { onLinkClick(it.item) }
        },
    )
}
