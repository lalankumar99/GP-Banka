package com.example.ui.notes

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.PdfDocumentRequest
import com.example.ui.components.BouncyGlassSurface
import com.example.ui.theme.GPBankaThemeTokens
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.net.URLEncoder

/**
 * Universal In-App PDF Reader (`PdfViewerScreen`).
 * - Converts Google Drive links (`/file/d/<ID>/view` or `?id=<ID>`) -> `/file/d/<ID>/preview`
 * - Wraps direct `.pdf` & public HTTPS document links via Google Docs embedded viewer
 * - Isolates navigation strictly inside the in-app WebView (blocks external intents & non-HTTPS schemes)
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PdfViewerScreen(
    document: PdfDocumentRequest,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    BackHandler(onBack = onBack)

    val resolvedUrl = remember(document.url) { resolveInAppPdfUrl(document.url) }
    val allowedSourceHost = remember(document.url) {
        runCatching { Uri.parse(document.url).host?.lowercase() }.getOrNull()
    }

    var isLoading by remember(document.url) { mutableStateOf(true) }
    var loadProgress by remember(document.url) { mutableIntStateOf(15) }
    var hasError by remember(document.url) { mutableStateOf(resolvedUrl == null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.backgroundCanvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Custom Neo-Academic PDF Reader Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.cardSurface)
                .border(width = 0.8.dp, color = tokens.hairlineBorder)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val backCd = stringResource(R.string.cd_back)
            BouncyGlassSurface(
                onClick = onBack,
                shape = CircleShape,
                pressedScale = 0.92f,
                backgroundBrush = Brush.linearGradient(
                    listOf(tokens.cardSurfaceElevated, tokens.cardSurface),
                ),
                borderBrush = tokens.gradientBorderBrush,
                testTag = "pdf_back_button",
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = backCd },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = tokens.primaryText,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(21.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = document.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = tokens.cyanAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val reloadCd = stringResource(R.string.cd_reload_pdf)
            BouncyGlassSurface(
                onClick = {
                    val target = resolvedUrl ?: return@BouncyGlassSurface
                    hasError = false
                    isLoading = true
                    loadProgress = 15
                    webViewRef?.loadUrl(target)
                },
                shape = CircleShape,
                pressedScale = 0.92f,
                backgroundBrush = Brush.linearGradient(
                    listOf(
                        tokens.primaryAccent.copy(alpha = 0.18f),
                        tokens.cyanAccent.copy(alpha = 0.14f),
                    ),
                ),
                borderBrush = tokens.gradientBorderBrush,
                testTag = "pdf_reload_button",
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = reloadCd },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = tokens.cyanAccent,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(20.dp),
                )
            }
        }

        // Smooth Horizontal Progress Bar while loading
        if (isLoading && !hasError) {
            LinearProgressIndicator(
                progress = { (loadProgress / 100f).coerceIn(0.08f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = tokens.cyanAccent,
                trackColor = tokens.cardSurfaceElevated,
            )
        }

        // Isolated PDF WebView Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(tokens.backgroundCanvas),
        ) {
            if (resolvedUrl != null && !hasError) {
                AndroidView(
                    factory = { context ->
                        WebView(context).apply {
                            webViewRef = this
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                builtInZoomControls = true
                                displayZoomControls = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                allowFileAccess = false
                                allowContentAccess = false
                                javaScriptCanOpenWindowsAutomatically = false
                                setSupportMultipleWindows(false)
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                cacheMode = WebSettings.LOAD_DEFAULT
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                    if (newProgress >= 95) {
                                        isLoading = false
                                    }
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?,
                                ) {
                                    isLoading = true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        hasError = true
                                    }
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val uri = request?.url ?: return true
                                    val scheme = uri.scheme?.lowercase()
                                    // Strictly block intent://, market://, javascript:, file:, or external redirects
                                    if (scheme != "https") {
                                        return true
                                    }
                                    val host = uri.host?.lowercase().orEmpty()
                                    val isAllowedHost = host == "docs.google.com" ||
                                        host == "drive.google.com" ||
                                        host.endsWith(".googleusercontent.com") ||
                                        host.endsWith(".google.com") ||
                                        (allowedSourceHost != null && host == allowedSourceHost)
                                    // Return false to keep allowed hosts inside WebView; true blocks everything else
                                    return !isAllowedHost
                                }
                            }

                            loadUrl(resolvedUrl)
                        }
                    },
                    update = { webView ->
                        if (webView.url != resolvedUrl && !isLoading && !hasError) {
                            // Keeps document stable on recomposition
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("pdf_webview"),
                )
            }

            // Smooth Glass Loading Pill Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = isLoading && !hasError,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(tokens.islandSurface)
                        .border(1.dp, tokens.gradientBorderBrush, RoundedCornerShape(24.dp))
                        .padding(horizontal = 28.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = tokens.cyanAccent,
                        trackColor = tokens.cardSurfaceElevated,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = stringResource(R.string.pdf_loading),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.primaryText,
                    )
                }
            }

            // Graceful Error / Retry Overlay
            if (hasError || resolvedUrl == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 28.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(tokens.cardSurface)
                        .border(1.dp, tokens.gradientBorderBrush, RoundedCornerShape(24.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = tokens.amberAccent,
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.pdf_error_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.primaryText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.pdf_error_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    BouncyGlassSurface(
                        onClick = {
                            val target = resolvedUrl ?: return@BouncyGlassSurface
                            hasError = false
                            isLoading = true
                            loadProgress = 15
                            webViewRef?.loadUrl(target)
                        },
                        shape = RoundedCornerShape(50),
                        pressedScale = 0.95f,
                        backgroundBrush = tokens.primaryGradientBrush,
                        borderBrush = Brush.linearGradient(
                            listOf(IceWhite.copy(alpha = 0.45f), Color.Transparent),
                        ),
                        testTag = "pdf_retry_button",
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.action_reload),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IceWhite,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Resolves any public HTTPS PDF or Google Drive link into a safe, embeddable in-app viewer URL:
 * 1. Google Drive links (`/file/d/<ID>/view` or `?id=<ID>`) -> `https://drive.google.com/file/d/<ID>/preview`
 * 2. Direct `.pdf` & public document URLs -> `https://docs.google.com/gview?embedded=true&url=<encoded_url>`
 * Returns null if the URL is not a valid HTTPS URL (blocks javascript:, file:, data:, etc.).
 */
internal fun resolveInAppPdfUrl(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
    val scheme = parsed.scheme?.lowercase()
    if (scheme != "https") return null

    val host = parsed.host?.lowercase().orEmpty()
    if (host.contains("drive.google.com")) {
        val fileIdRegex = Regex("/file/d/([a-zA-Z0-9_-]+)")
        val fileId = fileIdRegex.find(trimmed)?.groupValues?.getOrNull(1)
            ?: parsed.getQueryParameter("id")
        if (!fileId.isNullOrBlank()) {
            return "https://drive.google.com/file/d/$fileId/preview"
        }
    }

    val encoded = URLEncoder.encode(trimmed, "UTF-8")
    return "https://docs.google.com/gview?embedded=true&url=$encoded"
}
