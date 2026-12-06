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
import com.zhousl.aether.data.runCatchingPreservingCancellation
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

internal suspend fun loadMarkdownImage(
    context: Context,
    workspaceFileBridge: WorkspaceFileBridge,
    runtimeWorkspaceFileBridge: RuntimeWorkspaceFileBridge?,
    rawUrl: String,
    workspaceDirectory: String?,
    allowRootImageRead: Boolean,
): MarkdownImageLoadResult = runCatchingPreservingCancellation {
    val loadPreviewError = context.getString(R.string.markdown_image_error_load_preview)
    val readDataError = context.getString(R.string.markdown_image_error_read_data)
    val readWorkspaceError = context.getString(R.string.markdown_image_error_read_workspace)
    val normalizedUrl = normalizeMarkdownImageUrl(rawUrl)
        ?: error(loadPreviewError)
    val imageBinary = when {
        normalizedUrl.startsWith("http://", ignoreCase = true) ||
            normalizedUrl.startsWith("https://", ignoreCase = true) -> {
            fetchRemoteMarkdownImage(context, normalizedUrl)
        }

        normalizedUrl.startsWith("data:", ignoreCase = true) -> {
            decodeDataUrl(context, normalizedUrl)
        }

        normalizedUrl.startsWith("content://", ignoreCase = true) -> {
            readContentMarkdownImage(context, normalizedUrl)
        }

        else -> {
            val localFilePath = parseAssistantLocalFileLink(normalizedUrl)
            loadWorkspaceImageBinary(
                context = context,
                workspaceFileBridge = workspaceFileBridge,
                runtimeWorkspaceFileBridge = runtimeWorkspaceFileBridge,
                rawPath = localFilePath ?: normalizedUrl,
                workingDirectory = workspaceDirectory
                    ?.trim()
                    ?.ifBlank { TermuxContract.HomeDirectory }
                    ?: TermuxContract.HomeDirectory,
                allowRootImageRead = allowRootImageRead,
                readDataError = readDataError,
                readWorkspaceError = readWorkspaceError,
            ) ?: readLocalMarkdownImage(context, normalizedUrl)
        }
    } ?: error(loadPreviewError)

    decodeMarkdownImageResult(
        context = context,
        imageBinary = imageBinary,
        rawUrl = normalizedUrl,
    )
}.getOrElse { throwable ->
    MarkdownImageLoadResult(
        error = throwable.message ?: context.getString(R.string.markdown_image_error_load_preview),
    )
}

internal suspend fun loadWorkspaceImageBinary(
    context: Context,
    workspaceFileBridge: WorkspaceFileBridge,
    runtimeWorkspaceFileBridge: RuntimeWorkspaceFileBridge?,
    rawPath: String,
    workingDirectory: String,
    allowRootImageRead: Boolean,
    readDataError: String,
    readWorkspaceError: String,
) : MarkdownImageBinary? {
    val resolvedPath = if (rawPath.startsWith("file://", ignoreCase = true)) {
        workspaceFileBridge.resolveLinkPath(rawPath)
    } else {
        workspaceFileBridge.resolveTermuxPath(
            path = rawPath,
            workingDirectory = workingDirectory,
        )
    }
    val localFile = File(resolvedPath)
    var localReadFailure: Throwable? = null
    if (localFile.exists() && localFile.isFile) {
        val localResult = runCatchingPreservingCancellation { readLocalMarkdownImage(context, localFile.absolutePath) }
        localResult.getOrNull()?.let { return it }
        localReadFailure = localResult.exceptionOrNull()
        if (!allowRootImageRead) {
            error(localReadFailure?.message ?: readDataError)
        }
    }
    val defaultRuntimeId = resolveWorkspaceRuntimeId(
        path = "",
        workingDirectory = workingDirectory,
        defaultRuntimeId = LocalRuntimeId.Termux,
    )
    val resolvedRuntimeId = resolveWorkspaceRuntimeId(
        path = resolvedPath,
        workingDirectory = workingDirectory,
        defaultRuntimeId = defaultRuntimeId,
    )
    val workspaceResult = runtimeWorkspaceFileBridge?.readWorkspaceFile(
        path = resolvedPath,
        workingDirectory = workingDirectory,
        defaultRuntimeId = defaultRuntimeId,
        byteLimit = MaxMarkdownImageBytes,
    ) ?: workspaceFileBridge.readWorkspaceFile(
        path = resolvedPath,
        workingDirectory = workingDirectory,
        byteLimit = MaxMarkdownImageBytes,
    )
    val payload = workspaceResult.getOrElse { workspaceThrowable ->
        if (!allowRootImageRead || resolvedRuntimeId == LocalRuntimeId.Alpine) {
            error(
                localReadFailure?.message
                    ?: workspaceThrowable.message
                    ?: readWorkspaceError
            )
        }
        workspaceFileBridge.readRootImageFile(
            path = resolvedPath,
            workingDirectory = workingDirectory,
            byteLimit = MaxMarkdownImageBytes,
        ).getOrElse { rootThrowable ->
            error(rootThrowable.message ?: workspaceThrowable.message ?: readDataError)
        }
    }
    return MarkdownImageBinary(
        bytes = payload.bytes,
        mimeType = workspaceFileBridge.guessMimeType(resolvedPath).ifBlank { null },
    )
}

internal fun readLocalMarkdownImage(
    context: Context,
    rawPath: String,
): MarkdownImageBinary? {
    val file = File(rawPath)
    if (!file.exists() || !file.isFile) return null
    val byteLimit = MaxMarkdownImageBytes + 1
    val bytes = file.inputStream().use { readBytesWithLimit(context, it, byteLimit) }
    ensureMarkdownImageWithinLimit(context, bytes.size)
    return MarkdownImageBinary(
        bytes = bytes,
        mimeType = inferMarkdownImageMimeType(
            reportedMimeType = guessMimeTypeFromPath(file.name),
            rawUrl = rawPath,
            bytes = bytes,
        ),
    )
}

internal fun readContentMarkdownImage(
    context: Context,
    rawUrl: String,
): MarkdownImageBinary? {
    val uri = Uri.parse(rawUrl)
    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        readBytesWithLimit(context, input, MaxMarkdownImageBytes + 1)
    } ?: return null
    ensureMarkdownImageWithinLimit(context, bytes.size)
    return MarkdownImageBinary(
        bytes = bytes,
        mimeType = inferMarkdownImageMimeType(
            reportedMimeType = context.contentResolver.getType(uri),
            rawUrl = rawUrl,
            bytes = bytes,
        ),
    )
}

internal fun fetchRemoteMarkdownImage(
    context: Context,
    url: String,
): MarkdownImageBinary {
    val request = Request.Builder()
        .url(url)
        .header("Accept", "image/*,*/*;q=0.8")
        .header("User-Agent", "Aether/0.1")
        .build()
    return MarkdownImageHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            error(context.getString(R.string.markdown_image_error_load_preview_http, response.code))
        }
        val body = response.body ?: error(context.getString(R.string.markdown_image_error_load_preview))
        val bytes = body.byteStream().use { readBytesWithLimit(context, it, MaxMarkdownImageBytes + 1) }
        ensureMarkdownImageWithinLimit(context, bytes.size)
        MarkdownImageBinary(
            bytes = bytes,
            mimeType = inferMarkdownImageMimeType(
                reportedMimeType = body.contentType()?.toString(),
                rawUrl = url,
                bytes = bytes,
            ),
        )
    }
}

internal fun decodeDataUrl(
    context: Context,
    dataUrl: String,
): MarkdownImageBinary {
    val commaIndex = dataUrl.indexOf(',')
    require(commaIndex > "data:".length) { context.getString(R.string.markdown_image_error_load_preview) }

    val metadata = dataUrl.substring("data:".length, commaIndex)
    val payload = dataUrl.substring(commaIndex + 1)
    val metadataParts = metadata.split(';')
    val reportedMimeType = metadataParts.firstOrNull().orEmpty().ifBlank { null }
    val isBase64 = metadataParts.any { it.equals("base64", ignoreCase = true) }
    val bytes = if (isBase64) {
        Base64.getDecoder().decode(payload)
    } else {
        URLDecoder.decode(payload, Charsets.UTF_8.name()).toByteArray(Charsets.UTF_8)
    }
    ensureMarkdownImageWithinLimit(context, bytes.size)
    return MarkdownImageBinary(
        bytes = bytes,
        mimeType = inferMarkdownImageMimeType(
            reportedMimeType = reportedMimeType,
            rawUrl = dataUrl,
            bytes = bytes,
        ),
    )
}

internal fun decodeMarkdownImageResult(
    context: Context,
    imageBinary: MarkdownImageBinary,
    rawUrl: String,
): MarkdownImageLoadResult {
    val bitmap = decodeMarkdownBitmap(imageBinary.bytes)
    if (bitmap != null) {
        return MarkdownImageLoadResult(bitmap = bitmap)
    }

    val mimeType = inferMarkdownImageMimeType(
        reportedMimeType = imageBinary.mimeType,
        rawUrl = rawUrl,
        bytes = imageBinary.bytes,
    )
    if (mimeType != null) {
        if (isSvgMarkdownImage(mimeType)) {
            val svg = decodeMarkdownSvgText(imageBinary.bytes)
            if (svg.isNotBlank()) {
                return MarkdownImageLoadResult(html = buildMarkdownInlineSvgHtml(svg))
            }
        }
        val imageUrl = writeMarkdownImageCacheFile(
            context = context,
            bytes = imageBinary.bytes,
            rawUrl = rawUrl,
            mimeType = mimeType,
        ) ?: buildImageDataUrl(imageBinary.bytes, mimeType)
        return MarkdownImageLoadResult(
            html = buildMarkdownImageHtml(
                imageUrl = imageUrl,
                loadErrorMessage = context.getString(R.string.markdown_image_error_load_preview),
            ),
        )
    }

    error(context.getString(R.string.markdown_image_error_load_preview))
}

internal fun inferMarkdownImageMimeType(
    reportedMimeType: String?,
    rawUrl: String,
    bytes: ByteArray,
): String? {
    val normalizedMimeType = reportedMimeType
        ?.substringBefore(';')
        ?.trim()
        ?.lowercase()
        ?.ifBlank { null }
    if (looksLikeSvgDocument(bytes) || normalizedMimeType?.contains("svg") == true) return "image/svg+xml"
    if (bytes.startsWith(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47))) return "image/png"
    if (bytes.startsWith(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))) return "image/jpeg"
    if (bytes.startsWith("GIF87a".toByteArray()) || bytes.startsWith("GIF89a".toByteArray())) return "image/gif"
    if (bytes.size >= 12 &&
        bytes.copyOfRange(0, 4).contentEquals("RIFF".toByteArray()) &&
        bytes.copyOfRange(8, 12).contentEquals("WEBP".toByteArray())
    ) {
        return "image/webp"
    }

    if (normalizedMimeType?.startsWith("image/") == true) {
        return normalizedMimeType
    }

    return guessMimeTypeFromPath(rawUrl)
}

internal fun ByteArray.startsWith(prefix: ByteArray): Boolean =
    size >= prefix.size && copyOfRange(0, prefix.size).contentEquals(prefix)

internal fun decodeMarkdownBitmap(bytes: ByteArray): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth > 0 && bounds.outHeight > 0) {
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, 2048)
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.let { return it.asImageBitmap() }
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
    return runCatchingPreservingCancellation {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
            val sample = calculateSampleSize(info.size.width, info.size.height, 2048)
            decoder.setTargetSampleSize(sample)
        }.asImageBitmap()
    }.getOrNull()
}

internal fun looksLikeSvgDocument(bytes: ByteArray): Boolean {
    val preview = bytes.toString(Charsets.UTF_8).trimStart()
    return preview.startsWith("<svg", ignoreCase = true) ||
        preview.startsWith("<?xml", ignoreCase = true) && preview.contains("<svg", ignoreCase = true)
}

internal fun buildImageDataUrl(
    bytes: ByteArray,
    mimeType: String,
): String = "data:$mimeType;base64,${Base64.getEncoder().encodeToString(bytes)}"

internal fun buildMarkdownBadgeGroupHtml(
    images: List<MarkdownImageSpec>,
): String {
    val imageTags = images.joinToString("\n") { image ->
        """<img src="${escapeHtml(image.url)}" alt="${escapeHtml(image.altText)}" />"""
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
                }
                .badge-row {
                    display: flex;
                    flex-wrap: wrap;
                    align-items: center;
                    gap: 6px;
                }
                img {
                    display: block;
                    width: auto;
                    height: auto;
                    max-width: 100%;
                    max-height: 32px;
                }
            </style>
        </head>
        <body>
            <div class="badge-row">$imageTags</div>
            <script>
                function reportAetherHeight() {
                    ${buildSafeMarkdownContentHeightJs(".badge-row", 1)}
                    if (window.$MarkdownHtmlBridgeName && window.$MarkdownHtmlBridgeName.reportHeight) {
                        window.$MarkdownHtmlBridgeName.reportHeight(String(height));
                    }
                }
                document.querySelectorAll('img').forEach(function(image) {
                    image.addEventListener('load', reportAetherHeight);
                    image.addEventListener('error', function() {
                        image.style.display = 'none';
                        reportAetherHeight();
                    });
                });
                window.reportAetherHeight = reportAetherHeight;
                window.addEventListener('load', function() {
                    setTimeout(reportAetherHeight, 0);
                    setTimeout(reportAetherHeight, 120);
                });
            </script>
        </body>
        </html>
    """.trimIndent()
}

internal fun buildMarkdownInlineSvgHtml(
    svg: String,
): String {
    val sanitizedSvg = sanitizeInlineMarkdownSvg(svg)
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
                }
                body {
                    padding: 0;
                }
                .image-shell {
                    display: flex;
                    align-items: center;
                    justify-content: flex-start;
                }
                .image-shell > svg {
                    display: block;
                    max-width: 100%;
                    height: auto;
                    border-radius: 12px;
                }
            </style>
        </head>
        <body>
            <div id="preview-image" class="image-shell">
                $sanitizedSvg
            </div>
            <script>
                function reportAetherHeight() {
                    ${buildSafeMarkdownContentHeightJs(".image-shell", 1)}
                    if (window.$MarkdownHtmlBridgeName && window.$MarkdownHtmlBridgeName.reportHeight) {
                        window.$MarkdownHtmlBridgeName.reportHeight(String(height));
                    }
                }

                const image = document.getElementById('preview-image');
                if (image) {
                    image.addEventListener('click', function() {
                        if (window.$MarkdownHtmlBridgeName && window.$MarkdownHtmlBridgeName.reportTap) {
                            window.$MarkdownHtmlBridgeName.reportTap();
                        }
                    });
                }

                window.addEventListener('load', function() {
                    setTimeout(reportAetherHeight, 0);
                    setTimeout(reportAetherHeight, 120);
                });
            </script>
        </body>
        </html>
    """.trimIndent()
}

internal fun buildMarkdownImageHtml(
    imageUrl: String,
    loadErrorMessage: String,
): String = """
    <!DOCTYPE html>
    <html>
    <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0" />
        <style>
            html, body {
                margin: 0;
                padding: 0;
                background: transparent;
            }
            body {
                padding: 0;
            }
            .image-shell {
                display: flex;
                align-items: center;
                justify-content: flex-start;
            }
            img {
                display: block;
                max-width: 100%;
                height: auto;
                border-radius: 12px;
            }
            .image-error {
                color: #6b7280;
                display: none;
                font: 14px sans-serif;
                padding: 16px;
            }
        </style>
    </head>
    <body>
        <div class="image-root">
            <div class="image-shell">
                <img id="preview-image" src="${escapeHtml(imageUrl)}" alt="" />
            </div>
            <div id="image-error" class="image-error">${escapeHtml(loadErrorMessage)}</div>
        </div>
        <script>
            function reportAetherHeight() {
                ${buildSafeMarkdownContentHeightJs(".image-root", 1)}
                if (window.$MarkdownHtmlBridgeName && window.$MarkdownHtmlBridgeName.reportHeight) {
                    window.$MarkdownHtmlBridgeName.reportHeight(String(height));
                }
            }

            const image = document.getElementById('preview-image');
            if (image) {
                image.addEventListener('load', function() {
                    setTimeout(reportAetherHeight, 0);
                    setTimeout(reportAetherHeight, 120);
                });
                image.addEventListener('click', function() {
                    if (window.$MarkdownHtmlBridgeName && window.$MarkdownHtmlBridgeName.reportTap) {
                        window.$MarkdownHtmlBridgeName.reportTap();
                    }
                });
                image.addEventListener('error', function() {
                    const error = document.getElementById('image-error');
                    if (error) {
                        error.style.display = 'block';
                    }
                    image.style.display = 'none';
                    reportAetherHeight();
                });
            }

            window.addEventListener('load', function() {
                setTimeout(reportAetherHeight, 0);
                setTimeout(reportAetherHeight, 120);
            });
        </script>
    </body>
    </html>
""".trimIndent()

internal fun sanitizeInlineMarkdownSvg(svg: String): String = svg
    .trim { it <= ' ' || it == '\uFEFF' }
    .replace(Regex("(?is)^\\s*<\\?xml[^>]*>"), "")
    .replace(Regex("(?is)<script\\b[^>]*>.*?</script>"), "")
    .replace(Regex("(?i)\\s+on[a-z]+\\s*=\\s*\"[^\"]*\""), "")
    .replace(Regex("(?i)\\s+on[a-z]+\\s*=\\s*'[^']*'"), "")
    .replace(Regex("(?i)\\s+(?:xlink:href|href)\\s*=\\s*\"\\s*javascript:[^\"]*\""), "")
    .replace(Regex("(?i)\\s+(?:xlink:href|href)\\s*=\\s*'\\s*javascript:[^']*'"), "")
    .trim()

internal fun decodeMarkdownSvgText(bytes: ByteArray): String =
    bytes.toString(Charsets.UTF_8)

internal fun isSvgMarkdownImage(mimeType: String): Boolean =
    mimeType.substringBefore(';').trim().lowercase().contains("svg")

internal fun writeMarkdownImageCacheFile(
    context: Context,
    bytes: ByteArray,
    rawUrl: String,
    mimeType: String,
): String? = runCatchingPreservingCancellation {
    val directory = File(context.cacheDir, "markdown-images").apply { mkdirs() }
    val extension = markdownImageCacheExtension(mimeType, rawUrl)
    val file = File(directory, "${markdownImageCacheKey(rawUrl, bytes)}.$extension")
    if (!file.exists() || file.length() != bytes.size.toLong()) {
        file.outputStream().use { output ->
            output.write(bytes)
            output.flush()
        }
    }
    Uri.fromFile(file).toString()
}.getOrNull()

internal fun markdownImageCacheExtension(
    mimeType: String,
    rawUrl: String,
): String = when (mimeType.substringBefore(';').trim().lowercase()) {
    "image/png" -> "png"
    "image/jpeg", "image/jpg" -> "jpg"
    "image/gif" -> "gif"
    "image/webp" -> "webp"
    "image/avif" -> "avif"
    "image/heic", "image/heif" -> "heic"
    "image/bmp", "image/x-bmp" -> "bmp"
    else -> rawUrl
        .substringBefore('?')
        .substringBefore('#')
        .substringAfterLast('.', "")
        .lowercase()
        .takeIf { it.matches(Regex("[a-z0-9]{1,8}")) }
        ?: "img"
}

internal fun markdownImageCacheKey(
    rawUrl: String,
    bytes: ByteArray,
): String {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(rawUrl.toByteArray(Charsets.UTF_8))
    digest.update(0.toByte())
    digest.update(bytes)
    return digest.digest().joinToString("") { "%02x".format(it) }
}

internal fun guessMimeTypeFromPath(rawUrl: String): String? {
    val candidatePath = rawUrl
        .substringAfterLast('/')
        .substringBefore('?')
        .substringBefore('#')
    val extension = candidatePath.substringAfterLast('.', "").lowercase()
    return when (extension) {
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "svg", "svgz" -> "image/svg+xml"
        "bmp" -> "image/bmp"
        "avif" -> "image/avif"
        else -> null
    }
}

internal fun readBytesWithLimit(
    context: Context,
    inputStream: java.io.InputStream,
    byteLimit: Int,
): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var totalRead = 0

    while (true) {
        val read = inputStream.read(buffer)
        if (read <= 0) break
        totalRead += read
        if (totalRead > byteLimit) {
            error(context.getString(R.string.markdown_image_error_too_large))
        }
        output.write(buffer, 0, read)
    }

    return output.toByteArray()
}

internal fun ensureMarkdownImageWithinLimit(context: Context, sizeBytes: Int) {
    if (sizeBytes > MaxMarkdownImageBytes) {
        error(context.getString(R.string.markdown_image_error_too_large))
    }
}
