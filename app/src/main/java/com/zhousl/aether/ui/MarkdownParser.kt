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

internal sealed interface MarkdownBlock {
    data class Paragraph(val text: MarkdownSourceText) : MarkdownBlock
    data class Heading(val level: Int, val text: MarkdownSourceText) : MarkdownBlock
    data class UnorderedList(val items: List<MarkdownSourceText>) : MarkdownBlock
    data class OrderedList(val items: List<MarkdownSourceText>) : MarkdownBlock
    data class Quote(val text: MarkdownSourceText) : MarkdownBlock
    data class Image(val image: MarkdownImageSpec) : MarkdownBlock
    data class ImageGroup(val images: List<MarkdownImageSpec>) : MarkdownBlock
    data class Mermaid(val diagram: MarkdownMermaidSpec) : MarkdownBlock
    data class Table(
        val headers: List<MarkdownSourceText>,
        val rows: List<List<MarkdownSourceText>>,
    ) : MarkdownBlock
    data class CodeFence(val code: MarkdownSourceText) : MarkdownBlock
    data object Rule : MarkdownBlock
}

internal fun parseMarkdown(markdown: String): List<MarkdownBlock> {
    val lines = splitMarkdownLines(markdown)
    val blocks = mutableListOf<MarkdownBlock>()
    var index = 0

    while (index < lines.size) {
        val line = lines[index]
        val trimmed = line.text.trim()

        if (trimmed.isBlank()) {
            index++
            continue
        }

        if (trimmed.startsWith("```")) {
            val fenceHeader = parseMarkdownCodeFenceHeader(trimmed)
            val fenceLanguage = fenceHeader.language.lowercase()
            index++
            val codeStartOffset = if (index < lines.size) lines[index].startOffset else line.startOffset + line.text.length
            val codeLines = mutableListOf<String>()
            while (index < lines.size && !lines[index].text.trim().startsWith("```")) {
                codeLines += lines[index].text
                index++
            }
            if (index < lines.size) index++
            val code = MarkdownSourceText(
                text = codeLines.joinToString("\n"),
                sourceOffset = codeStartOffset,
            )
            blocks += if (fenceLanguage == "mermaid") {
                MarkdownBlock.Mermaid(
                    MarkdownMermaidSpec(
                        code = code,
                        layout = parseMarkdownMediaLayout(
                            attributes = fenceHeader.attributes,
                            defaults = defaultMarkdownMermaidLayout(),
                        ),
                    )
                )
            } else {
                MarkdownBlock.CodeFence(code)
            }
            continue
        }

        val mathEnd = markdownDisplayMathBlockEnd(lines, index, MarkdownLine::text)
        if (mathEnd != null) {
            blocks += MarkdownBlock.Paragraph(
                MarkdownSourceText(
                    text = lines.subList(index, mathEnd + 1).joinToString("\n") { it.text },
                    sourceOffset = line.startOffset,
                ),
            )
            index = mathEnd + 1
            continue
        }

        val setextHeadingLevel = setextHeadingLevel(lines, index)
        if (setextHeadingLevel != null) {
            blocks += MarkdownBlock.Heading(
                level = setextHeadingLevel,
                text = MarkdownSourceText(
                    text = trimmed,
                    sourceOffset = line.startOffset + line.text.indexOf(trimmed).coerceAtLeast(0),
                ),
            )
            index += 2
            continue
        }

        val headingMatch = headingPattern.matchEntire(trimmed)
        if (headingMatch != null) {
            blocks += MarkdownBlock.Heading(
                level = headingMatch.groupValues[1].length,
                text = MarkdownSourceText(
                    text = headingMatch.groupValues[2].trim(),
                    sourceOffset = contentStartOffset(
                        line = line,
                        trimmedLine = trimmed,
                        markerLength = headingMatch.groupValues[1].length,
                    ),
                ),
            )
            index++
            continue
        }

        if (horizontalRulePattern.matches(trimmed)) {
            blocks += MarkdownBlock.Rule
            index++
            continue
        }

        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            val quoteStartOffset = contentStartOffset(
                line = line,
                trimmedLine = trimmed,
                markerLength = 1,
            )
            while (index < lines.size && lines[index].text.trim().startsWith(">")) {
                quoteLines += lines[index].text.trim().removePrefix(">").trimStart()
                index++
            }
            blocks += MarkdownBlock.Quote(
                MarkdownSourceText(
                    text = quoteLines.joinToString("\n"),
                    sourceOffset = quoteStartOffset,
                )
            )
            continue
        }

        if (looksLikeMarkdownTable(lines, index)) {
            val headerLine = lines[index]
            val headerCells = parseMarkdownTableCells(headerLine)
            val columnCount = headerCells.size
            index += 2

            val rows = mutableListOf<List<MarkdownSourceText>>()
            while (index < lines.size) {
                val candidate = lines[index]
                if (candidate.text.trim().isBlank() || !looksLikeMarkdownTableDataRow(candidate.text, columnCount)) {
                    break
                }
                rows += normalizeMarkdownTableRow(
                    cells = parseMarkdownTableCells(candidate),
                    columnCount = columnCount,
                    line = candidate,
                )
                index++
            }

            blocks += MarkdownBlock.Table(
                headers = normalizeMarkdownTableRow(
                    cells = headerCells,
                    columnCount = columnCount,
                    line = headerLine,
                ),
                rows = rows,
            )
            continue
        }

        if (unorderedPattern.matches(trimmed)) {
            val items = mutableListOf<MarkdownSourceText>()
            while (index < lines.size) {
                val candidate = lines[index]
                val match = unorderedPattern.matchEntire(candidate.text.trim())
                if (match == null) break
                items += MarkdownSourceText(
                    text = match.groupValues[1],
                    sourceOffset = contentStartOffset(
                        line = candidate,
                        trimmedLine = candidate.text.trim(),
                        markerLength = 1,
                    ),
                )
                index++
            }
            blocks += MarkdownBlock.UnorderedList(items)
            continue
        }

        if (orderedPattern.matches(trimmed)) {
            val items = mutableListOf<MarkdownSourceText>()
            while (index < lines.size) {
                val candidate = lines[index]
                val candidateTrimmed = candidate.text.trim()
                val match = orderedPattern.matchEntire(candidateTrimmed)
                if (match == null) break
                items += MarkdownSourceText(
                    text = match.groupValues[2],
                    sourceOffset = contentStartOffset(
                        line = candidate,
                        trimmedLine = candidateTrimmed,
                        markerLength = match.groupValues[1].length + 1,
                    ),
                )
                index++
            }
            blocks += MarkdownBlock.OrderedList(items)
            continue
        }

        val images = parseMarkdownImageSequence(trimmed)
        if (images != null) {
            blocks += if (images.size == 1) {
                MarkdownBlock.Image(images.single())
            } else {
                MarkdownBlock.ImageGroup(images)
            }
            index++
            continue
        }

        val paragraphLines = mutableListOf<String>()
        val paragraphStartOffset = line.startOffset
        while (index < lines.size) {
            val candidate = lines[index].text
            if (candidate.trim().isBlank() || beginsSpecialBlock(lines, index)) {
                break
            }
            paragraphLines += candidate.trimEnd()
            index++
        }
        if (paragraphLines.isEmpty()) {
            paragraphLines += line.text.trimEnd()
            index++
        }
        blocks += MarkdownBlock.Paragraph(
            MarkdownSourceText(
                text = paragraphLines.joinToString("\n"),
                sourceOffset = paragraphStartOffset,
            )
        )
    }

    return blocks
}

internal fun splitMarkdownLines(markdown: String): List<MarkdownLine> {
    val lines = mutableListOf<MarkdownLine>()
    var start = 0
    for (index in 0..markdown.length) {
        if (index == markdown.length || markdown[index] == '\n') {
            lines += MarkdownLine(
                text = markdown.substring(start, index),
                startOffset = start,
            )
            start = index + 1
        }
    }
    return lines
}

internal fun contentStartOffset(
    line: MarkdownLine,
    trimmedLine: String,
    markerLength: Int,
): Int {
    val trimmedOffset = line.text.indexOf(trimmedLine).coerceAtLeast(0)
    var contentOffset = line.startOffset + trimmedOffset + markerLength
    val lineEndOffset = line.startOffset + line.text.length
    while (contentOffset < lineEndOffset && line.text[contentOffset - line.startOffset].isWhitespace()) {
        contentOffset++
    }
    return contentOffset
}

internal fun beginsSpecialBlock(
    lines: List<MarkdownLine>,
    index: Int,
): Boolean {
    val line = lines.getOrNull(index)?.text ?: return false
    val trimmed = line.trim()
    return trimmed.startsWith("```") ||
        markdownDisplayMathBlockEnd(lines, index, MarkdownLine::text) != null ||
        looksLikeMarkdownImageLine(trimmed) ||
        setextHeadingLevel(lines, index) != null ||
        looksLikeMarkdownTable(lines, index) ||
        headingPattern.matches(trimmed) ||
        unorderedPattern.matches(trimmed) ||
        orderedPattern.matches(trimmed) ||
        trimmed.startsWith(">") ||
        horizontalRulePattern.matches(trimmed)
}

internal val headingPattern = Regex("^(#{1,6})\\s+(.+)$")
internal val unorderedPattern = Regex("^[-*+]\\s+(.+)$")
internal val orderedPattern = Regex("^(\\d+)[.)]\\s+(.+)$")
internal val setextHeadingPattern = Regex("^\\s*(=+|-+)\\s*$")
internal val horizontalRulePattern = Regex(
    "^(?:(?:\\*\\s*){3,}|(?:-\\s*){3,}|(?:_\\s*){3,})$"
)
internal val markdownTableSeparatorPattern = Regex("^:?-{3,}:?$")
internal val autoLinkPattern = Regex("""^(https?://\S+|www\.\S+)""")

internal fun setextHeadingLevel(
    lines: List<MarkdownLine>,
    index: Int,
): Int? {
    val heading = lines.getOrNull(index)?.text?.trim().orEmpty()
    if (heading.isBlank() || beginsStandaloneMarkdownBlock(heading)) return null
    val underline = lines.getOrNull(index + 1)?.text ?: return null
    val match = setextHeadingPattern.matchEntire(underline) ?: return null
    return if (match.groupValues[1].startsWith("=")) 1 else 2
}

internal fun beginsStandaloneMarkdownBlock(trimmed: String): Boolean =
    trimmed.startsWith("```") ||
        trimmed.startsWith(">") ||
        headingPattern.matches(trimmed) ||
        unorderedPattern.matches(trimmed) ||
        orderedPattern.matches(trimmed) ||
        parseMarkdownImageSequence(trimmed) != null ||
        horizontalRulePattern.matches(trimmed)

internal fun looksLikeMarkdownTable(
    lines: List<MarkdownLine>,
    index: Int,
): Boolean {
    if (index + 1 >= lines.size) return false
    val headerCells = parseMarkdownTableCells(lines[index])
    if (headerCells.size < 2) return false
    return isMarkdownTableSeparator(
        line = lines[index + 1].text,
        expectedColumns = headerCells.size,
    )
}

internal fun looksLikeMarkdownTableLine(line: String): Boolean =
    line.count { it == '|' } >= 1

internal fun looksLikeMarkdownImageLine(line: String): Boolean =
    parseMarkdownImageSequence(line) != null

internal fun looksLikeMarkdownTableDataRow(
    line: String,
    expectedColumns: Int,
): Boolean {
    if (!looksLikeMarkdownTableLine(line)) return false
    return splitMarkdownTableCells(line).size == expectedColumns
}

internal fun isMarkdownTableSeparator(
    line: String,
    expectedColumns: Int,
): Boolean {
    val cells = splitMarkdownTableCells(line)
    if (cells.size != expectedColumns) return false
    return cells.all { markdownTableSeparatorPattern.matches(it.trim()) }
}

internal fun parseMarkdownTableCells(line: MarkdownLine): List<MarkdownSourceText> =
    splitMarkdownTableCellsWithOffsets(line.text).map { (cellText, startOffset) ->
        val trimmedCell = cellText.trim()
        val leadingWhitespace = cellText.indexOfFirst { !it.isWhitespace() }
            .let { if (it < 0) cellText.length else it }
        MarkdownSourceText(
            text = trimmedCell,
            sourceOffset = line.startOffset + startOffset + leadingWhitespace,
        )
    }

internal fun normalizeMarkdownTableRow(
    cells: List<MarkdownSourceText>,
    columnCount: Int,
    line: MarkdownLine,
): List<MarkdownSourceText> {
    if (cells.size >= columnCount) return cells.take(columnCount)
    val trailingOffset = line.startOffset + line.text.length
    return cells + List(columnCount - cells.size) {
        MarkdownSourceText(text = "", sourceOffset = trailingOffset)
    }
}

internal fun splitMarkdownTableCells(line: String): List<String> =
    splitMarkdownTableCellsWithOffsets(line).map { it.first }

internal fun splitMarkdownTableCellsWithOffsets(line: String): List<Pair<String, Int>> {
    if ('|' !in line) return emptyList()

    val pipeIndices = line.indices.filter { line[it] == '|' }
    val cells = mutableListOf<Pair<String, Int>>()
    var segmentStart = 0

    if (pipeIndices.isNotEmpty() && line.substring(0, pipeIndices.first()).isBlank()) {
        segmentStart = pipeIndices.first() + 1
    }

    pipeIndices.forEach { pipeIndex ->
        if (pipeIndex < segmentStart) return@forEach
        val cellText = line.substring(segmentStart, pipeIndex)
        val isTrailingEmptyCell = pipeIndex == line.lastIndex && cellText.isBlank()
        if (!isTrailingEmptyCell) {
            cells += cellText to segmentStart
        }
        segmentStart = pipeIndex + 1
    }

    if (segmentStart <= line.length) {
        val tail = line.substring(segmentStart)
        val hasExplicitTrailingPipe = line.trimEnd().endsWith("|")
        if (!(hasExplicitTrailingPipe && tail.isBlank())) {
            cells += tail to segmentStart
        }
    }

    return cells
}
