package com.example.ui.notes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

/**
 * Result of downloading or loading a cached PDF file locally for native `PdfRenderer` display.
 */
data class CachedPdfFile(
    val file: File,
    val wasAlreadyCached: Boolean,
)

/**
 * Thread-safe native Android `PdfRenderer` wrapper with an in-memory `LruCache` of rendered pages.
 * Renders crisp high-DPI bitmaps on `Dispatchers.IO` with zero WebView or Google Drive dependencies.
 */
class NativePdfDocument private constructor(
    private val fileDescriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    val pageCount: Int,
    private val defaultAspectRatio: Float,
) {
    private val renderMutex = Mutex()
    @Volatile
    private var isClosed = false

    // Cap decoded bitmap cache to ~24 MB to stay OOM-safe across 200+ page curriculum textbooks
    private val bitmapCache = object : LruCache<Int, Bitmap>(24 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val pageAspectRatios = HashMap<Int, Float>()

    fun estimatedAspectRatio(pageIndex: Int): Float =
        pageAspectRatios[pageIndex] ?: defaultAspectRatio

    suspend fun renderPage(
        pageIndex: Int,
        targetWidthPx: Int,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (isClosed || pageIndex !in 0 until pageCount) return@withContext null

        bitmapCache.get(pageIndex)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }

        renderMutex.withLock {
            if (isClosed) return@withLock null
            bitmapCache.get(pageIndex)?.let { cached ->
                if (!cached.isRecycled) return@withLock cached
            }

            runCatching {
                renderer.openPage(pageIndex).use { page ->
                    val rawW = page.width.coerceAtLeast(1)
                    val rawH = page.height.coerceAtLeast(1)
                    val aspect = rawW.toFloat() / rawH.toFloat()
                    pageAspectRatios[pageIndex] = aspect

                    // Render at crisp ~1.8x display resolution capped at 1500px wide for fast zoom clarity
                    val width = (targetWidthPx * 1.75f).toInt().coerceIn(720, 1500)
                    val height = (width / aspect).toInt().coerceIn(400, 2600)

                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    Canvas(bitmap).drawColor(AndroidColor.WHITE)
                    page.render(
                        bitmap,
                        null,
                        null,
                        PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY,
                    )
                    bitmapCache.put(pageIndex, bitmap)
                    bitmap
                }
            }.getOrNull()
        }
    }

    suspend fun close() = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            if (isClosed) return@withLock
            isClosed = true
            bitmapCache.evictAll()
            runCatching { renderer.close() }
            runCatching { fileDescriptor.close() }
        }
    }

    companion object {
        suspend fun open(file: File): NativePdfDocument = withContext(Dispatchers.IO) {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            try {
                val renderer = PdfRenderer(pfd)
                val count = renderer.pageCount
                if (count <= 0) {
                    renderer.close()
                    pfd.close()
                    throw IOException("PDF document contains no renderable pages")
                }
                val firstAspect = runCatching {
                    renderer.openPage(0).use { p ->
                        p.width.coerceAtLeast(1).toFloat() / p.height.coerceAtLeast(1).toFloat()
                    }
                }.getOrDefault(0.707f) // Standard A4 ratio fallback
                NativePdfDocument(
                    fileDescriptor = pfd,
                    renderer = renderer,
                    pageCount = count,
                    defaultAspectRatio = firstAspect,
                )
            } catch (e: Exception) {
                runCatching { pfd.close() }
                throw e
            }
        }
    }
}

/**
 * Downloads public HTTPS PDFs & Google Drive files directly into the app's private cache folder
 * with live progress callbacks, redirect handling, Drive confirmation handling, and `%PDF` validation.
 */
object PdfDownloadManager {

    private const val CACHE_DIR_NAME = "gpbanka_pdfs"
    private const val MAX_REDIRECTS = 6
    private const val CONNECT_TIMEOUT_MS = 18_000
    private const val READ_TIMEOUT_MS = 35_000

    /**
     * Converts Google Drive sharing links (`/file/d/<ID>/view` or `?id=<ID>`) into a direct
     * HTTPS download URL; returns direct HTTPS links untouched. Rejects non-HTTPS schemes.
     */
    fun resolveDirectDownloadUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        if (!parsed.scheme.equals("https", ignoreCase = true)) return null

        val host = parsed.host?.lowercase().orEmpty()
        if (host.contains("drive.google.com")) {
            val fileIdRegex = Regex("/file/d/([a-zA-Z0-9_-]+)")
            val fileId = fileIdRegex.find(trimmed)?.groupValues?.getOrNull(1)
                ?: parsed.getQueryParameter("id")
            if (!fileId.isNullOrBlank()) {
                return "https://drive.google.com/uc?export=download&id=$fileId"
            }
        }
        return trimmed
    }

    suspend fun fetchOrGetCached(
        context: Context,
        rawUrl: String,
        forceRefresh: Boolean,
        onProgress: (progressFraction: Float?, downloadedBytes: Long) -> Unit,
    ): CachedPdfFile = withContext(Dispatchers.IO) {
        val downloadUrl = resolveDirectDownloadUrl(rawUrl)
            ?: throw IOException("Unsupported or non-HTTPS document link")

        val cacheDir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
        val targetFile = File(cacheDir, "${sha256(downloadUrl)}.pdf")

        if (!forceRefresh && targetFile.exists() && targetFile.length() > 128 && hasPdfMagicHeader(targetFile)) {
            return@withContext CachedPdfFile(file = targetFile, wasAlreadyCached = true)
        }

        val tempFile = File(cacheDir, "${sha256(downloadUrl)}.tmp")
        if (tempFile.exists()) tempFile.delete()

        try {
            downloadWithRedirects(
                initialUrl = downloadUrl,
                outputFile = tempFile,
                onProgress = onProgress,
            )

            if (!hasPdfMagicHeader(tempFile)) {
                // Handle Google Drive large-file HTML virus-scan confirmation page if encountered
                val driveConfirmUrl = extractGoogleDriveConfirmUrl(tempFile, downloadUrl)
                if (driveConfirmUrl != null) {
                    tempFile.delete()
                    downloadWithRedirects(
                        initialUrl = driveConfirmUrl,
                        outputFile = tempFile,
                        onProgress = onProgress,
                    )
                }
            }

            if (!hasPdfMagicHeader(tempFile)) {
                throw IOException("The remote link did not return a valid PDF document")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            CachedPdfFile(file = targetFile, wasAlreadyCached = false)
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        }
    }

    private suspend fun downloadWithRedirects(
        initialUrl: String,
        outputFile: File,
        onProgress: (progressFraction: Float?, downloadedBytes: Long) -> Unit,
    ) {
        var currentUrl = initialUrl
        var cookiesHeader: String? = null
        var hops = 0

        while (hops <= MAX_REDIRECTS) {
            coroutineContext.ensureActive()
            val parsed = Uri.parse(currentUrl)
            if (!parsed.scheme.equals("https", ignoreCase = true)) {
                throw IOException("Blocked non-HTTPS redirect")
            }

            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36",
                )
                setRequestProperty("Accept", "application/pdf,application/octet-stream,*/*")
                if (!cookiesHeader.isNullOrBlank()) {
                    setRequestProperty("Cookie", cookiesHeader)
                }
            }

            try {
                val code = conn.responseCode
                val setCookies = conn.headerFields["Set-Cookie"]
                    ?.mapNotNull { it.substringBefore(";").takeIf(String::isNotBlank) }
                    ?.joinToString("; ")
                if (!setCookies.isNullOrBlank()) {
                    cookiesHeader = setCookies
                }

                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IOException("Redirect response missing Location header")
                    currentUrl = URL(URL(currentUrl), location).toString()
                    hops++
                    continue
                }

                if (code !in 200..299) {
                    throw IOException("Server returned HTTP $code")
                }

                val totalBytes = conn.contentLengthLong
                var downloaded = 0L
                val buffer = ByteArray(16 * 1024)

                conn.inputStream.use { input ->
                    FileOutputStream(outputFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val fraction = if (totalBytes > 0L) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                null
                            }
                            onProgress(fraction, downloaded)
                        }
                        output.flush()
                    }
                }
                return
            } finally {
                conn.disconnect()
            }
        }
        throw IOException("Too many redirects while downloading PDF")
    }

    private fun hasPdfMagicHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 5) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val header = ByteArray(1024)
                val count = fis.read(header)
                if (count <= 0) return false
                val text = String(header, 0, count, Charsets.ISO_8859_1)
                text.contains("%PDF-")
            }
        }.getOrDefault(false)
    }

    private fun extractGoogleDriveConfirmUrl(htmlFile: File, originalUrl: String): String? {
        if (!originalUrl.contains("drive.google.com") || htmlFile.length() > 512_000) return null
        return runCatching {
            val html = htmlFile.readText(Charsets.UTF_8)
            val id = Uri.parse(originalUrl).getQueryParameter("id") ?: return null
            val confirm = Regex("""name="confirm"\s+value="([^"]+)"""").find(html)?.groupValues?.getOrNull(1)
                ?: Regex("""confirm=([0-9A-Za-z_-]+)""").find(html)?.groupValues?.getOrNull(1)
                ?: "t"
            val uuid = Regex("""name="uuid"\s+value="([^"]+)"""").find(html)?.groupValues?.getOrNull(1)
            val base = "https://drive.usercontent.google.com/download?id=$id&export=download&confirm=$confirm"
            if (!uuid.isNullOrBlank()) "$base&uuid=$uuid" else base
        }.getOrNull()
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
