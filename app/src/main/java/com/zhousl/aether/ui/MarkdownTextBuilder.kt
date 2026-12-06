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

internal data class MarkdownInlineLinkMatch(
    val label: String,
    val destination: String,
    val endExclusive: Int,
)

internal data class MarkdownMathMatch(
    val rawText: String,
    val endExclusive: Int,
)

internal fun buildMarkdownTextHtml(
    text: String,
    variant: MarkdownHtmlTextVariant,
): String {
    val contentHtml = inlineMarkdownToHtml(text)
    val textColor = AetherOnSurface.toCssHex()
    val linkColor = AetherPrimary.toCssHex()
    val codeBackgroundColor = AetherSurfaceHigh.toCssHex()
    val variantCss = buildMarkdownTextVariantCss(variant)
    return """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0" />
            <link rel="stylesheet" href="$KatexCssUrl" />
            <style>
                html, body {
                    margin: 0;
                    padding: 0;
                    background: transparent;
                }
                body {
                    color: $textColor;
                    font-family: sans-serif;
                }
                .aether-text {
                    $variantCss
                    white-space: pre-wrap;
                    overflow-wrap: anywhere;
                    word-break: break-word;
                }
                .aether-text a {
                    color: $linkColor;
                    text-decoration: none;
                }
                .aether-text strong {
                    font-weight: 600;
                }
                .aether-text em {
                    font-style: italic;
                }
                .aether-text code {
                    font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace;
                    font-size: 0.92em;
                    background: $codeBackgroundColor;
                    border-radius: 8px;
                    padding: 0.08em 0.34em;
                }
                .aether-text .katex {
                    white-space: normal;
                }
                .aether-text .katex-display {
                    margin: 0.45em 0;
                    overflow-x: auto;
                    overflow-y: hidden;
                    padding-bottom: 2px;
                }
                .aether-text .katex-display > .katex {
                    white-space: nowrap;
                }
            </style>
            <script defer src="$KatexScriptUrl"></script>
            <script defer src="$KatexAutoRenderScriptUrl"></script>
        </head>
        <body>
            <div class="aether-text">$contentHtml</div>
            <script>
                var lastReportedWidth = window.innerWidth || 0;
                function reportAetherHeight() {
                    ${buildSafeMarkdownContentHeightJs(".aether-text", DefaultTextBlockMinHeightDp)}
                    if (window.$MarkdownHtmlBridgeName && window.$MarkdownHtmlBridgeName.reportHeight) {
                        window.$MarkdownHtmlBridgeName.reportHeight(String(height));
                    }
                }

                function bindAetherLinks() {
                    const anchors = document.querySelectorAll('a[href]');
                    anchors.forEach(function(anchor) {
                        anchor.onclick = function(event) {
                            event.preventDefault();
                            const href = anchor.getAttribute('href');
                            if (href && window.$MarkdownHtmlBridgeName && window.$MarkdownHtmlBridgeName.reportLink) {
                                window.$MarkdownHtmlBridgeName.reportLink(href);
                            }
                            return false;
                        };
                    });
                }

                function renderAetherMath() {
                    bindAetherLinks();
                    try {
                        if (window.renderMathInElement) {
                            window.renderMathInElement(document.body, {
                                delimiters: $MarkdownMathDelimitersJson,
                                throwOnError: false,
                                strict: 'ignore',
                                ignoredTags: ['script', 'noscript', 'style', 'textarea', 'pre', 'code', 'option'],
                            });
                        }
                    } catch (error) {
                    } finally {
                        bindAetherLinks();
                        setTimeout(reportAetherHeight, 0);
                        setTimeout(reportAetherHeight, 120);
                        setTimeout(reportAetherHeight, 360);
                    }
                }

                window.reportAetherHeight = reportAetherHeight;
                window.addEventListener('resize', function() {
                    var currentWidth = window.innerWidth || 0;
                    if (currentWidth !== lastReportedWidth) {
                        lastReportedWidth = currentWidth;
                        reportAetherHeight();
                    }
                });
                window.addEventListener('load', function() {
                    setTimeout(renderAetherMath, 0);
                    setTimeout(reportAetherHeight, 120);
                });
            </script>
        </body>
        </html>
    """.trimIndent()
}

internal fun buildMarkdownTextVariantCss(
    variant: MarkdownHtmlTextVariant,
): String = when (variant) {
    MarkdownHtmlTextVariant.Paragraph,
    MarkdownHtmlTextVariant.ListItem,
    MarkdownHtmlTextVariant.Quote -> "font-size: 16px; line-height: 24px; font-weight: 400;"
    is MarkdownHtmlTextVariant.Heading -> when (variant.level) {
        1 -> "font-size: 28px; line-height: 34px; font-weight: 600;"
        2 -> "font-size: 22px; line-height: 30px; font-weight: 600;"
        3 -> "font-size: 18px; line-height: 26px; font-weight: 600;"
        else -> "font-size: 14px; line-height: 20px; font-weight: 600;"
    }
    is MarkdownHtmlTextVariant.TableCell -> if (variant.isHeader) {
        "font-size: 14px; line-height: 20px; font-weight: 600;"
    } else {
        "font-size: 14px; line-height: 20px; font-weight: 400;"
    }
}

internal fun inlineMarkdownToHtml(
    text: String,
): String = buildString {
    appendInlineHtml(text)
}

internal fun StringBuilder.appendInlineHtml(
    text: String,
) {
    var index = 0
    while (index < text.length) {
        val mathMatch = parseMarkdownMathAt(text, index)
        if (mathMatch != null) {
            append(escapeHtml(mathMatch.rawText))
            index = mathMatch.endExclusive
            continue
        }

        if (text.startsWith("**", index)) {
            val end = text.indexOf("**", index + 2)
            if (end > index + 2) {
                append("<strong>")
                appendInlineHtml(text.substring(index + 2, end))
                append("</strong>")
                index = end + 2
                continue
            }
        }

        if (text.startsWith("`", index)) {
            val end = text.indexOf('`', index + 1)
            if (end > index + 1) {
                append("<code>")
                append(escapeHtml(text.substring(index + 1, end)))
                append("</code>")
                index = end + 1
                continue
            }
        }

        val linkMatch = parseInlineMarkdownLink(text, index)
        if (linkMatch != null) {
            append("<a href=\"")
            append(escapeHtml(linkMatch.destination))
            append("\">")
            appendInlineHtml(linkMatch.label)
            append("</a>")
            index = linkMatch.endExclusive
            continue
        }

        val autoLink = parseAutoLink(text, index)
        if (autoLink != null) {
            append("<a href=\"")
            append(escapeHtml(autoLink.targetUrl))
            append("\">")
            append(escapeHtml(autoLink.displayText))
            append("</a>")
            index += autoLink.displayText.length
            continue
        }

        if (text.startsWith("*", index)) {
            val end = text.indexOf('*', index + 1)
            if (end > index + 1) {
                append("<em>")
                appendInlineHtml(text.substring(index + 1, end))
                append("</em>")
                index = end + 1
                continue
            }
        }

        append(escapeHtml(text[index].toString()))
        index++
    }
}

internal fun containsRenderableMarkdownMath(
    text: String,
): Boolean {
    var index = 0
    while (index < text.length) {
        if (text.startsWith("`", index)) {
            val codeEnd = text.indexOf('`', index + 1)
            if (codeEnd > index) {
                index = codeEnd + 1
                continue
            }
        }
        val mathMatch = parseMarkdownMathAt(text, index)
        if (mathMatch != null) return true
        index++
    }
    return false
}

internal fun parseMarkdownMathAt(
    text: String,
    startIndex: Int,
): MarkdownMathMatch? {
    if (startIndex !in text.indices) return null
    val openingDelimiter = when {
        text.startsWith("$$", startIndex) -> "$$"
        text.startsWith("\\[", startIndex) -> "\\["
        text.startsWith("\\(", startIndex) -> "\\("
        text[startIndex] == '$' -> "$"
        else -> return null
    }
    val closingDelimiter = when (openingDelimiter) {
        "$$" -> "$$"
        "\\[" -> "\\]"
        "\\(" -> "\\)"
        else -> "$"
    }
    val contentStart = startIndex + openingDelimiter.length
    if (contentStart >= text.length) return null

    var index = contentStart
    while (index < text.length) {
        if (text.startsWith(closingDelimiter, index)) {
            val content = text.substring(contentStart, index)
            if (!isRenderableMarkdownMathContent(openingDelimiter, content)) return null
            return MarkdownMathMatch(
                rawText = text.substring(startIndex, index + closingDelimiter.length),
                endExclusive = index + closingDelimiter.length,
            )
        }
        if (text[index] == '\\' && !text.startsWith(closingDelimiter, index) && index + 1 < text.length) {
            index += 2
            continue
        }
        index++
    }
    return null
}

internal fun isRenderableMarkdownMathContent(
    openingDelimiter: String,
    content: String,
): Boolean {
    val trimmed = content.trim()
    if (trimmed.isBlank()) return false
    if (openingDelimiter != "$") return true
    if (trimmed.contains('\n')) return false
    return trimmed.any { it in "\\_^{}=+-*/()[]<>" } || trimmed.none(Char::isWhitespace)
}

internal fun parseInlineMarkdownLink(
    text: String,
    startIndex: Int,
): MarkdownInlineLinkMatch? {
    if (startIndex !in text.indices || text[startIndex] != '[') return null
    val closeBracket = text.indexOf("](", startIndex)
    if (closeBracket <= startIndex) return null

    var index = closeBracket + 2
    var nestedParentheses = 0
    while (index < text.length) {
        val character = text[index]
        if (character == '\\' && index + 1 < text.length) {
            index += 2
            continue
        }
        when (character) {
            '(' -> nestedParentheses++
            ')' -> {
                if (nestedParentheses == 0) break
                nestedParentheses--
            }
        }
        index++
    }
    if (index >= text.length || text[index] != ')') return null

    val destination = extractMarkdownLinkDestination(
        text.substring(closeBracket + 2, index)
    ).orEmpty()
    if (destination.isBlank()) return null

    return MarkdownInlineLinkMatch(
        label = text.substring(startIndex + 1, closeBracket),
        destination = destination,
        endExclusive = index + 1,
    )
}

internal fun inlineMarkdown(
    text: String,
    sourceOffset: Int,
    fadeSpan: MarkdownFadeSpan?,
): AnnotatedString = buildAnnotatedString {
    appendInline(text, sourceOffset, fadeSpan)
}

internal fun plainMarkdownText(
    text: String,
    sourceOffset: Int,
    fadeSpan: MarkdownFadeSpan?,
): AnnotatedString = buildAnnotatedString {
    appendSourceSegment(text, sourceOffset, fadeSpan)
}

internal fun AnnotatedString.Builder.appendInline(
    text: String,
    sourceOffset: Int,
    fadeSpan: MarkdownFadeSpan?,
) {
    var index = 0
    while (index < text.length) {
        val mathMatch = parseMarkdownMathAt(text, index)
        if (mathMatch != null) {
            appendSourceSegment(
                text = mathMatch.rawText,
                sourceOffset = sourceOffset + index,
                fadeSpan = fadeSpan,
            )
            index = mathMatch.endExclusive
            continue
        }

        if (text.startsWith("**", index)) {
            val end = text.indexOf("**", index + 2)
            if (end > index + 2) {
                pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                appendInline(
                    text = text.substring(index + 2, end),
                    sourceOffset = sourceOffset + index + 2,
                    fadeSpan = fadeSpan,
                )
                pop()
                index = end + 2
                continue
            }
        }

        if (text.startsWith("`", index)) {
            val end = text.indexOf('`', index + 1)
            if (end > index + 1) {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = AetherSurfaceHigh,
                    )
                )
                appendSourceSegment(
                    text = text.substring(index + 1, end),
                    sourceOffset = sourceOffset + index + 1,
                    fadeSpan = fadeSpan,
                )
                pop()
                index = end + 1
                continue
            }
        }

        val linkMatch = parseInlineMarkdownLink(text, index)
        if (linkMatch != null) {
            pushStyle(
                SpanStyle(
                    color = AetherPrimary,
                )
            )
            pushStringAnnotation(
                tag = LinkAnnotationTag,
                annotation = linkMatch.destination,
            )
            appendInline(
                text = linkMatch.label,
                sourceOffset = sourceOffset + index + 1,
                fadeSpan = fadeSpan,
            )
            pop()
            pop()
            index = linkMatch.endExclusive
            continue
        }

        val autoLink = parseAutoLink(text, index)
        if (autoLink != null) {
            pushStyle(
                SpanStyle(
                    color = AetherPrimary,
                )
            )
            pushStringAnnotation(
                tag = LinkAnnotationTag,
                annotation = autoLink.targetUrl,
            )
            appendSourceSegment(
                text = autoLink.displayText,
                sourceOffset = sourceOffset + index,
                fadeSpan = fadeSpan,
            )
            pop()
            pop()
            index += autoLink.displayText.length
            continue
        }

        if (text.startsWith("*", index)) {
            val end = text.indexOf('*', index + 1)
            if (end > index + 1) {
                pushStyle(
                    SpanStyle(fontStyle = FontStyle.Italic)
                )
                appendInline(
                    text = text.substring(index + 1, end),
                    sourceOffset = sourceOffset + index + 1,
                    fadeSpan = fadeSpan,
                )
                pop()
                index = end + 1
                continue
            }
        }

        appendSourceSegment(
            text = text[index].toString(),
            sourceOffset = sourceOffset + index,
            fadeSpan = fadeSpan,
        )
        index++
    }
}

internal fun parseAutoLink(
    text: String,
    startIndex: Int,
): MarkdownAutoLinkMatch? {
    val rawMatch = autoLinkPattern.find(text.substring(startIndex)) ?: return null
    if (rawMatch.range.first != 0) return null
    val displayText = rawMatch.value.trimEnd('.', ',', ';', ':')
    if (displayText.isBlank()) return null
    val targetUrl = if (displayText.startsWith("www.", ignoreCase = true)) {
        "https://$displayText"
    } else {
        displayText
    }
    return MarkdownAutoLinkMatch(
        displayText = displayText,
        targetUrl = targetUrl,
    )
}
