package com.example.ui.notes

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.PdfDocumentRequest
import com.example.ui.components.BouncyGlassSurface
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GPBankaThemeTokens
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private sealed interface PdfReaderUiState {
    data class Downloading(
        val progress: Float?,
        val downloadedBytes: Long,
    ) : PdfReaderUiState

    data object Opening : PdfReaderUiState

    data class Ready(
        val document: NativePdfDocument,
        val isOfflineCached: Boolean,
    ) : PdfReaderUiState

    data class Error(val message: String) : PdfReaderUiState
}

/**
 * 100% Native EdTech In-App PDF Reader (`PdfViewerScreen`).
 * - Built directly on Android's native `PdfRenderer` — ZERO Google Drive UI, ZERO WebView, ZERO redirects.
 * - Downloads public PDFs & Google Drive links into private cache for instant offline re-opening.
 * - Smooth vertical continuous page scroll, pinch-to-zoom & double-tap zoom, Eye-Care Night Reading
 *   mode, floating page counter, interactive page scrubber, and quick zoom controls.
 */
@Composable
fun PdfViewerScreen(
    document: PdfDocumentRequest,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    BackHandler(onBack = onBack)

    var reloadTrigger by remember { mutableIntStateOf(0) }
    var forceRefreshNext by remember { mutableStateOf(false) }
    var readerState by remember(document.url) {
        mutableStateOf<PdfReaderUiState>(PdfReaderUiState.Downloading(null, 0L))
    }
    var activePdfDoc by remember { mutableStateOf<NativePdfDocument?>(null) }

    var nightReadingMode by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var isScrubbingPage by remember { mutableStateOf(false) }
    var scrubPageValue by remember { mutableFloatStateOf(1f) }

    val listState = rememberLazyListState()
    val currentVisiblePage by remember {
        derivedStateOf { (listState.firstVisibleItemIndex + 1).coerceAtLeast(1) }
    }

    // Soft Eye-Care Night Reading Matrix: inverts harsh pure white paper into warm slate charcoal
    val nightColorFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.88f, 0f, 0f, 0f, 232f,
                    0f, -0.88f, 0f, 0f, 236f,
                    0f, 0f, -0.84f, 0f, 242f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }

    // Download & open PDF natively whenever URL or reloadTrigger changes
    LaunchedEffect(document.url, reloadTrigger) {
        val previous = activePdfDoc
        activePdfDoc = null
        previous?.close()

        zoomScale = 1f
        panOffset = Offset.Zero
        readerState = PdfReaderUiState.Downloading(progress = null, downloadedBytes = 0L)

        try {
            val cached = PdfDownloadManager.fetchOrGetCached(
                context = context,
                rawUrl = document.url,
                forceRefresh = forceRefreshNext,
            ) { progress, bytes ->
                readerState = PdfReaderUiState.Downloading(progress = progress, downloadedBytes = bytes)
            }
            forceRefreshNext = false
            readerState = PdfReaderUiState.Opening

            val opened = NativePdfDocument.open(cached.file)
            activePdfDoc = opened
            readerState = PdfReaderUiState.Ready(
                document = opened,
                isOfflineCached = cached.wasAlreadyCached,
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            forceRefreshNext = false
            readerState = PdfReaderUiState.Error(
                message = e.localizedMessage ?: "Failed to load PDF document",
            )
        }
    }

    // Release native PdfRenderer resources cleanly when leaving the screen
    DisposableEffect(Unit) {
        onDispose {
            val docToClose = activePdfDoc
            activePdfDoc = null
            if (docToClose != null) {
                scope.launch { docToClose.close() }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.backgroundCanvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // ====================================================================
        // Custom Native EdTech Reader Top Bar
        // ====================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.cardSurface)
                .border(width = 0.8.dp, color = tokens.hairlineBorder)
                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    .size(46.dp)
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

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = document.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = tokens.cyanAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    val readyState = readerState as? PdfReaderUiState.Ready
                    if (readyState != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(EmeraldLive.copy(alpha = 0.16f))
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = null,
                                tint = EmeraldLive,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = stringResource(R.string.pdf_offline_cached),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = EmeraldLive,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Eye-Care Night Reading Mode Toggle
            val nightCd = stringResource(R.string.cd_pdf_night_mode)
            BouncyGlassSurface(
                onClick = { nightReadingMode = !nightReadingMode },
                shape = CircleShape,
                pressedScale = 0.92f,
                backgroundBrush = if (nightReadingMode) {
                    tokens.primaryGradientBrush
                } else {
                    Brush.linearGradient(listOf(tokens.cardSurfaceElevated, tokens.cardSurface))
                },
                borderBrush = tokens.gradientBorderBrush,
                testTag = "pdf_night_mode_button",
                modifier = Modifier
                    .size(44.dp)
                    .semantics { contentDescription = nightCd },
            ) {
                Icon(
                    imageVector = if (nightReadingMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = null,
                    tint = if (nightReadingMode) IceWhite else tokens.amberAccent,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(19.dp),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Force Reload Button
            val reloadCd = stringResource(R.string.cd_reload_pdf)
            BouncyGlassSurface(
                onClick = {
                    forceRefreshNext = true
                    reloadTrigger++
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
                    .size(44.dp)
                    .semantics { contentDescription = reloadCd },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = tokens.cyanAccent,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(19.dp),
                )
            }
        }

        // ====================================================================
        // Native PDF Paper Viewport
        // ====================================================================
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(tokens.backgroundCanvas),
        ) {
            val density = LocalDensity.current
            val viewportWidthPx = remember(maxWidth, density) {
                with(density) { (maxWidth - 24.dp).coerceAtLeast(240.dp).roundToPx() }
            }
            val maxPanX = remember(maxWidth, zoomScale, density) {
                with(density) { maxWidth.toPx() * (zoomScale - 1f) * 0.5f }.coerceAtLeast(0f)
            }

            when (val state = readerState) {
                is PdfReaderUiState.Downloading -> {
                    PdfDownloadProgressCard(
                        progress = state.progress,
                        downloadedBytes = state.downloadedBytes,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                is PdfReaderUiState.Opening -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(24.dp))
                            .background(tokens.islandSurface)
                            .border(1.dp, tokens.gradientBorderBrush, RoundedCornerShape(24.dp))
                            .padding(horizontal = 28.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            color = tokens.cyanAccent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = stringResource(R.string.pdf_rendering),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.primaryText,
                        )
                    }
                }

                is PdfReaderUiState.Error -> {
                    PdfErrorCard(
                        onRetry = {
                            forceRefreshNext = true
                            reloadTrigger++
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                is PdfReaderUiState.Ready -> {
                    val pdfDoc = state.document
                    val totalPages = pdfDoc.pageCount

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (zoomScale > 1.15f) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        } else {
                                            zoomScale = 2.0f
                                        }
                                    },
                                )
                            }
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2) {
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            val nextZoom = (zoomScale * zoomChange).coerceIn(1f, 3.0f)
                                            zoomScale = nextZoom
                                            if (nextZoom <= 1.02f) {
                                                panOffset = Offset.Zero
                                            } else {
                                                val limitX = size.width * (nextZoom - 1f) * 0.5f
                                                panOffset = Offset(
                                                    x = (panOffset.x + panChange.x).coerceIn(-limitX, limitX),
                                                    y = 0f,
                                                )
                                            }
                                            event.changes.forEach { it.consume() }
                                        } else if (pressedCount == 1 && zoomScale > 1.05f) {
                                            val panChange = event.calculatePan()
                                            if (kotlin.math.abs(panChange.x) > kotlin.math.abs(panChange.y) * 1.15f) {
                                                val limitX = size.width * (zoomScale - 1f) * 0.5f
                                                panOffset = Offset(
                                                    x = (panOffset.x + panChange.x).coerceIn(-limitX, limitX),
                                                    y = 0f,
                                                )
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            },
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffset.x
                                }
                                .testTag("native_pdf_page_list"),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 12.dp,
                                bottom = 92.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                count = totalPages,
                                key = { pageIdx -> "${document.url}_p_$pageIdx" },
                            ) { pageIndex ->
                                NativePdfPageCard(
                                    pdfDocument = pdfDoc,
                                    pageIndex = pageIndex,
                                    targetWidthPx = viewportWidthPx,
                                    colorFilter = if (nightReadingMode) nightColorFilter else null,
                                )
                            }
                        }

                        // ====================================================
                        // Floating EdTech Reader Bottom Dock (Page Scrubber + Zoom)
                        // ====================================================
                        val displayedPage = if (isScrubbingPage) {
                            scrubPageValue.roundToInt().coerceIn(1, totalPages)
                        } else {
                            currentVisiblePage.coerceIn(1, totalPages)
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(tokens.islandSurface.copy(alpha = 0.96f))
                                .border(1.dp, tokens.gradientBorderBrush, RoundedCornerShape(22.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Live Page Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.primaryAccent.copy(alpha = 0.18f))
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.pdf_page_counter_format,
                                        displayedPage,
                                        totalPages,
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                    ),
                                    color = tokens.cyanAccent,
                                    modifier = Modifier.testTag("pdf_page_counter"),
                                )
                            }

                            // Interactive Page Jump Slider (shown when document has 2+ pages)
                            if (totalPages > 1) {
                                Slider(
                                    value = if (isScrubbingPage) {
                                        scrubPageValue
                                    } else {
                                        currentVisiblePage.toFloat().coerceIn(1f, totalPages.toFloat())
                                    },
                                    onValueChange = { value ->
                                        isScrubbingPage = true
                                        scrubPageValue = value
                                    },
                                    onValueChangeFinished = {
                                        val targetIdx = (scrubPageValue.roundToInt() - 1)
                                            .coerceIn(0, totalPages - 1)
                                        isScrubbingPage = false
                                        scope.launch {
                                            listState.scrollToItem(targetIdx)
                                        }
                                    },
                                    valueRange = 1f..totalPages.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = tokens.cyanAccent,
                                        activeTrackColor = tokens.cyanAccent,
                                        inactiveTrackColor = tokens.hairlineBorder,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp)
                                        .testTag("pdf_page_slider"),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            // Quick Zoom Out / Reset / Zoom In Controls
                            val zoomOutCd = stringResource(R.string.cd_pdf_zoom_out)
                            val zoomResetCd = stringResource(R.string.cd_pdf_zoom_reset)
                            val zoomInCd = stringResource(R.string.cd_pdf_zoom_in)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.cardSurfaceElevated)
                                    .border(0.8.dp, tokens.hairlineBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) {
                                            val next = (zoomScale - 0.25f).coerceAtLeast(1f)
                                            zoomScale = next
                                            if (next <= 1.02f) panOffset = Offset.Zero
                                        }
                                        .testTag("pdf_zoom_out_button")
                                        .semantics { contentDescription = zoomOutCd },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = null,
                                        tint = tokens.primaryText,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }

                                Text(
                                    text = stringResource(
                                        R.string.pdf_zoom_format,
                                        (zoomScale * 100f).roundToInt(),
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = tokens.primaryText,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(role = Role.Button) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        }
                                        .testTag("pdf_zoom_reset_button")
                                        .semantics { contentDescription = zoomResetCd }
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                )

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) {
                                            zoomScale = (zoomScale + 0.25f).coerceAtMost(3.0f)
                                        }
                                        .testTag("pdf_zoom_in_button")
                                        .semantics { contentDescription = zoomInCd },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = tokens.cyanAccent,
                                        modifier = Modifier.size(16.dp),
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

@Composable
private fun NativePdfPageCard(
    pdfDocument: NativePdfDocument,
    pageIndex: Int,
    targetWidthPx: Int,
    colorFilter: ColorFilter?,
) {
    val tokens = GPBankaThemeTokens.colors
    var pageBitmap by remember(pdfDocument, pageIndex) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(pdfDocument, pageIndex, targetWidthPx) {
        pageBitmap = pdfDocument.renderPage(pageIndex, targetWidthPx)
    }

    val aspectRatio = remember(pageBitmap, pdfDocument, pageIndex) {
        val bmp = pageBitmap
        if (bmp != null && bmp.height > 0) {
            bmp.width.toFloat() / bmp.height.toFloat()
        } else {
            pdfDocument.estimatedAspectRatio(pageIndex)
        }
    }.coerceIn(0.45f, 2.2f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(10.dp), clip = false)
                .clip(RoundedCornerShape(10.dp))
                .background(if (colorFilter != null) Color(0xFF1A1F2B) else Color.White)
                .border(0.8.dp, tokens.hairlineBorder, RoundedCornerShape(10.dp))
                .aspectRatio(aspectRatio),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = pageBitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.pdf_page_label_format, pageIndex + 1),
                    contentScale = ContentScale.FillWidth,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CircularProgressIndicator(
                    color = tokens.cyanAccent,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.pdf_page_label_format, pageIndex + 1),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
            ),
            color = tokens.mutedText,
        )
    }
}

@Composable
private fun PdfDownloadProgressCard(
    progress: Float?,
    downloadedBytes: Long,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    Column(
        modifier = modifier
            .padding(horizontal = 28.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(tokens.islandSurface)
            .border(1.dp, tokens.gradientBorderBrush, RoundedCornerShape(24.dp))
            .padding(horizontal = 26.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(
            color = tokens.cyanAccent,
            trackColor = tokens.cardSurfaceElevated,
            strokeWidth = 3.dp,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = stringResource(R.string.pdf_loading),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = tokens.primaryText,
            textAlign = TextAlign.Center,
        )
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0.02f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = tokens.cyanAccent,
                trackColor = tokens.cardSurfaceElevated,
            )
            Text(
                text = "${(progress * 100).roundToInt()}% • ${formatBytes(downloadedBytes)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = tokens.cyanAccent,
            )
        } else if (downloadedBytes > 0L) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = tokens.cyanAccent,
                trackColor = tokens.cardSurfaceElevated,
            )
            Text(
                text = formatBytes(downloadedBytes),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = tokens.cyanAccent,
            )
        }
    }
}

@Composable
private fun PdfErrorCard(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    Column(
        modifier = modifier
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
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
            onClick = onRetry,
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

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> String.format(Locale.US, "%d KB", bytes / 1024L)
    else -> "$bytes B"
}
