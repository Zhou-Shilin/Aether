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

internal fun buildMermaidHtml(
    code: String,
    layout: MarkdownMediaLayout,
    renderErrorTitle: String,
    invalidSyntaxError: String,
): String {
    val escapedCode = escapeHtml(code)
    val renderErrorTitleLiteral = jsStringLiteral(renderErrorTitle)
    val invalidSyntaxErrorLiteral = jsStringLiteral(invalidSyntaxError)
    val svgMaxWidth = if (layout.scroll) "none" else "100%"
    val containerWidthRule = if (layout.scroll) {
        "display: inline-block; min-width: 100%;"
    } else {
        ""
    }
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0" />
            <style>
                html, body {
                    margin: 0;
                    padding: 0;
                    background: transparent;
                    color: #111827;
                    font-family: sans-serif;
                }
                #container {
                    padding: 12px;
                    $containerWidthRule
                }
                svg {
                    max-width: $svgMaxWidth;
                    height: auto;
                }
                pre {
                    white-space: pre-wrap;
                    font-family: monospace;
                    background: #f5f5f5;
                    border-radius: 12px;
                    padding: 12px;
                }
                .mermaid-error {
                    padding: 12px;
                    color: #1f2937;
                    font-family: sans-serif;
                }
                .mermaid-error-title {
                    font-size: 15px;
                    font-weight: 600;
                    margin-bottom: 8px;
                }
                .mermaid-error-detail {
                    color: #6b7280;
                    font-size: 13px;
                }
                .mermaid-source {
                    margin: 0 0 10px;
                }
            </style>
            <script src="$MermaidScriptUrl"></script>
        </head>
        <body>
            <div id="container">
                <pre id="diagram" class="mermaid">$escapedCode</pre>
            </div>
            <script>
                const renderErrorTitle = $renderErrorTitleLiteral;
                const invalidSyntaxError = $invalidSyntaxErrorLiteral;

                function escapeHtml(value) {
                    return String(value || '')
                        .replace(/&/g, '&amp;')
                        .replace(/</g, '&lt;')
                        .replace(/>/g, '&gt;')
                        .replace(/"/g, '&quot;')
                        .replace(/'/g, '&#39;');
                }

                function reportAetherHeight() {
                    ${buildSafeMarkdownContentHeightJs("#container", 220)}
                    if (window.$MarkdownHtmlBridgeName && window.$MarkdownHtmlBridgeName.reportHeight) {
                        window.$MarkdownHtmlBridgeName.reportHeight(String(height));
                    }
                }

                function reportAetherTap() {
                    if (window.$MarkdownHtmlBridgeName && window.$MarkdownHtmlBridgeName.reportTap) {
                        window.$MarkdownHtmlBridgeName.reportTap();
                    }
                }

                function showMermaidError(code, detail) {
                    document.getElementById('container').innerHTML =
                        '<div class="mermaid-error">' +
                        '<div class="mermaid-error-title">' + escapeHtml(renderErrorTitle) + '</div>' +
                        '<pre class="mermaid-source">' + escapeHtml(code) + '</pre>' +
                        '<div class="mermaid-error-detail">' + escapeHtml(detail || invalidSyntaxError) + '</div>' +
                        '</div>';
                }

                async function renderDiagram() {
                    const element = document.getElementById('diagram');
                    const code = element.textContent.trim();
                    try {
                        if (!window.mermaid) {
                            throw new Error('Mermaid library failed to load.');
                        }
                        mermaid.initialize({ startOnLoad: false, securityLevel: 'loose', theme: 'neutral' });
                        await mermaid.parse(code, { suppressErrors: false });
                        const rendered = await mermaid.render('aether-mermaid-' + Date.now(), code);
                        if ((rendered.svg || '').includes('class="error-icon"') || (rendered.svg || '').includes('Syntax error in text')) {
                            throw new Error('Mermaid reported a syntax error.');
                        }
                        document.getElementById('container').innerHTML = rendered.svg;
                        document.getElementById('container').onclick = reportAetherTap;
                    } catch (error) {
                        showMermaidError(
                            code,
                            error && error.message ? error.message : invalidSyntaxError,
                        );
                        document.getElementById('container').onclick = reportAetherTap;
                    } finally {
                        setTimeout(reportAetherHeight, 0);
                        setTimeout(reportAetherHeight, 120);
                        setTimeout(reportAetherHeight, 360);
                    }
                }

                window.addEventListener('load', renderDiagram);
            </script>
        </body>
        </html>
    """.trimIndent()
}

internal fun escapeHtml(value: String): String = buildString {
    value.forEach { character ->
        when (character) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&#39;")
            else -> append(character)
        }
    }
}

internal fun jsStringLiteral(value: String): String = buildString {
    append('"')
    value.forEach { character ->
        when (character) {
            '\\' -> append("\\\\")
            '"' -> {
                append('\\')
                append('"')
            }
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            '<' -> append("\\u003C")
            '>' -> append("\\u003E")
            '&' -> append("\\u0026")
            else -> append(character)
        }
    }
    append('"')
}

internal fun Color.toCssHex(): String {
    val argb = toArgb()
    val alpha = (argb ushr 24) and 0xFF
    val red = (argb ushr 16) and 0xFF
    val green = (argb ushr 8) and 0xFF
    val blue = argb and 0xFF
    return if (alpha == 0xFF) {
        String.format("#%02X%02X%02X", red, green, blue)
    } else {
        String.format("#%02X%02X%02X%02X", red, green, blue, alpha)
    }
}

internal class MarkdownHtmlBridge(
    private val maxSafeHeightDp: Int,
    private val onHeightMeasured: (Int) -> Unit,
    private val onTap: (() -> Unit)? = null,
    private val onLinkClick: ((String) -> Unit)? = null,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun reportHeight(height: String?) {
        val parsed = parseSafeReportedHtmlHeightDp(height, maxSafeHeightDp) ?: return
        mainHandler.post { onHeightMeasured(parsed) }
    }

    @JavascriptInterface
    fun reportTap() {
        val callback = onTap ?: return
        mainHandler.post { callback() }
    }

    @JavascriptInterface
    fun reportLink(url: String?) {
        val targetUrl = url?.takeIf { it.isNotBlank() } ?: return
        val callback = onLinkClick ?: return
        mainHandler.post { callback(targetUrl) }
    }
}

internal fun AnnotatedString.Builder.appendSourceSegment(
    text: String,
    sourceOffset: Int,
    fadeSpan: MarkdownFadeSpan?,
) {
    if (text.isEmpty()) return
    if (fadeSpan == null || fadeSpan.sourceRange.isEmpty()) {
        appendStreamingSource(text, sourceOffset)
        return
    }

    val segmentEndExclusive = sourceOffset + text.length
    val fadeStart = fadeSpan.sourceRange.first.coerceAtLeast(sourceOffset)
    val fadeEndExclusive = (fadeSpan.sourceRange.last + 1).coerceAtMost(segmentEndExclusive)
    if (fadeEndExclusive <= fadeStart) {
        appendStreamingSource(text, sourceOffset)
        return
    }

    val localFadeStart = fadeStart - sourceOffset
    val localFadeEndExclusive = fadeEndExclusive - sourceOffset

    if (localFadeStart > 0) {
        append(text.substring(0, localFadeStart))
    }

    pushStyle(SpanStyle(color = AetherOnSurface.copy(alpha = fadeSpan.alpha)))
    append(text.substring(localFadeStart, localFadeEndExclusive))
    pop()

    if (localFadeEndExclusive < text.length) {
        append(text.substring(localFadeEndExclusive))
    }
}
