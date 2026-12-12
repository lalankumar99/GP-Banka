package com.example.ui.videos

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.VideoLecture
import com.example.ui.components.BouncyGlassSurface
import com.example.ui.theme.GPBankaThemeTokens
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightDeepest
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * 100% Custom White-Label Video Player Screen (`VideoPlayerScreen`).
 * - Eliminates ALL YouTube UI elements (top channel avatar/title bar, bottom-left Share button,
 *   auto-captions/subtitles, bottom-right "More videos" card, and YouTube logo) using
 *   strict 16:9 vertical overscan clipping + active caption module unloading + full Compose touch shield.
 * - Custom auto-hiding Compose overlay: Rewind 10s, Custom Play/Pause, Forward 10s,
 *   Progress Seekbar, live timestamp, Video Quality selector (Auto, 1080p, 720p, 480p, 360p, 240p),
 *   Playback Speed selector (1x, 1.25x, 1.5x, 2x), and bottom-right Landscape Fullscreen rotation.
 */
@Composable
fun VideoPlayerScreen(
    lecture: VideoLecture,
    upNextLectures: List<VideoLecture>,
    onSelectLecture: (VideoLecture) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var controllerRef by remember { mutableStateOf<WhiteLabelPlayerController?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isPlayerReady by remember { mutableStateOf(false) }
    var loadedVideoId by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentSeconds by remember { mutableFloatStateOf(0f) }
    var totalSeconds by remember { mutableFloatStateOf(0f) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderValue by remember { mutableFloatStateOf(0f) }

    var playerSessionKey by remember { mutableIntStateOf(0) }
    var useFallbackOrigin by remember { mutableStateOf(false) }
    var playbackErrorCode by remember { mutableStateOf<Int?>(null) }

    var selectedSpeed by remember { mutableStateOf(SpeedOption.NORMAL) }
    var showSpeedPicker by remember { mutableStateOf(false) }

    var availableQualities by remember { mutableStateOf(VideoQualityOption.entries.toList()) }
    var selectedQuality by remember { mutableStateOf(VideoQualityOption.AUTO) }
    var activeStreamQuality by remember { mutableStateOf<VideoQualityOption?>(null) }
    var showQualityPicker by remember { mutableStateOf(false) }

    var isFullscreen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsInteractionTick by remember { mutableIntStateOf(0) }

    val latestCallbacks by rememberUpdatedState(
        WhiteLabelPlayerCallbacks(
            onReady = {
                isPlayerReady = true
                playbackErrorCode = null
                loadedVideoId = lecture.youtubeVideoId
                controllerRef?.setPlaybackRate(selectedSpeed.rate)
                if (selectedQuality != VideoQualityOption.AUTO) {
                    controllerRef?.setQuality(selectedQuality)
                }
            },
            onStateChange = { state ->
                when (state) {
                    WhiteLabelPlayerState.PLAYING -> {
                        playbackErrorCode = null
                        isPlaying = true
                        isBuffering = false
                    }
                    WhiteLabelPlayerState.PAUSED,
                    WhiteLabelPlayerState.ENDED,
                    -> {
                        isPlaying = false
                        isBuffering = false
                        controlsVisible = true
                    }
                    WhiteLabelPlayerState.BUFFERING -> {
                        isBuffering = true
                    }
                    WhiteLabelPlayerState.CUED -> {
                        isBuffering = false
                        controllerRef?.play()
                    }
                }
            },
            onProgress = { cur, dur ->
                currentSeconds = cur
                if (dur > 0f) totalSeconds = dur
                if (!isSeeking) {
                    seekSliderValue = cur
                }
            },
            onAvailableQualities = { options ->
                availableQualities = options
            },
            onActiveQualityChanged = { quality ->
                activeStreamQuality = quality
            },
            onError = { code ->
                if (!useFallbackOrigin && code != -200) {
                    useFallbackOrigin = true
                    isPlayerReady = false
                    loadedVideoId = null
                    controllerRef = null
                    isBuffering = true
                    playerSessionKey++
                } else {
                    isPlaying = false
                    isBuffering = false
                    playbackErrorCode = code
                    controlsVisible = true
                }
            },
        ),
    )

    // Pause WebView cleanly when app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    controllerRef?.pause()
                    webViewRef?.onPause()
                }
                Lifecycle.Event.ON_RESUME -> {
                    webViewRef?.onResume()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Apply orientation & immersive system bar toggle cleanly
    LaunchedEffect(isFullscreen) {
        activity?.let { act ->
            val window = act.window
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreen) {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Restore default orientation & system bars whenever exiting VideoPlayerScreen
    DisposableEffect(Unit) {
        onDispose {
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val insetsController = WindowCompat.getInsetsController(act.window, act.window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    // Switch lecture seamlessly when user taps an "Up Next" video
    LaunchedEffect(lecture.youtubeVideoId, isPlayerReady) {
        if (isPlayerReady && loadedVideoId != null && loadedVideoId != lecture.youtubeVideoId) {
            loadedVideoId = lecture.youtubeVideoId
            playbackErrorCode = null
            currentSeconds = 0f
            seekSliderValue = 0f
            totalSeconds = 0f
            isBuffering = true
            activeStreamQuality = null
            controllerRef?.loadVideo(lecture.youtubeVideoId)
            controllerRef?.setPlaybackRate(selectedSpeed.rate)
            if (selectedQuality != VideoQualityOption.AUTO) {
                controllerRef?.setQuality(selectedQuality)
            }
        }
    }

    // Auto-hide custom Compose controls after 3.5s while playing
    LaunchedEffect(
        controlsVisible,
        isPlaying,
        isSeeking,
        showSpeedPicker,
        showQualityPicker,
        playbackErrorCode,
        controlsInteractionTick,
    ) {
        if (controlsVisible && isPlaying && !isSeeking && !showSpeedPicker && !showQualityPicker && playbackErrorCode == null) {
            delay(3500L)
            controlsVisible = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (isFullscreen) Color.Black else tokens.backgroundCanvas)
            .then(if (!isFullscreen) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier),
    ) {
        // ====================================================================
        // White-Label 16:9 Clipped Viewport + Custom Compose Controls Overlay
        // ====================================================================
        Box(
            modifier = if (isFullscreen) {
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            },
            contentAlignment = Alignment.Center,
        ) {
            // Strictly 16:9 centered clip container so vertical overscan never crops the video
            Box(
                modifier = Modifier
                    .aspectRatio(16f / 9f)
                    .clipToBounds()
                    .background(Color.Black),
            ) {
                key(playerSessionKey) {
                    AndroidView(
                        factory = { ctx ->
                            val originUrl = if (useFallbackOrigin) {
                                "https://www.youtube.com"
                            } else {
                                "https://${ctx.packageName}"
                            }
                            createWhiteLabelYouTubeWebView(
                                context = ctx,
                                initialVideoId = lecture.youtubeVideoId,
                                originUrl = originUrl,
                                callbacksProvider = { latestCallbacks },
                            ).also { created ->
                                webViewRef = created
                                controllerRef = WhiteLabelPlayerController(created)
                            }
                        },
                        onRelease = { view ->
                            view.stopLoading()
                            view.onPause()
                            view.destroy()
                            if (webViewRef === view) {
                                webViewRef = null
                                controllerRef = null
                            }
                            isPlayerReady = false
                            loadedVideoId = null
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("white_label_youtube_surface"),
                    )
                }

                // Subtle frosted backdrop while paused/ended/unstarted so no transient iframe frame leaks
                if (!isPlaying && playbackErrorCode == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MidnightDeepest.copy(alpha = 0.58f)),
                    )
                }
            }

            // Full-coverage transparent gesture shield: blocks ALL taps from reaching iframe
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (playbackErrorCode == null) {
                            showSpeedPicker = false
                            showQualityPicker = false
                            controlsVisible = !controlsVisible
                            controlsInteractionTick++
                        }
                    },
            )

            // Center Buffering Indicator when controls are hidden
            if (isBuffering && !controlsVisible && playbackErrorCode == null) {
                CircularProgressIndicator(
                    color = tokens.cyanAccent,
                    strokeWidth = 3.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp),
                )
            }

            // White-Label Playback Error Recovery Overlay
            if (playbackErrorCode != null) {
                VideoErrorRecoveryOverlay(
                    isFullscreen = isFullscreen,
                    upNextLecture = upNextLectures.firstOrNull(),
                    onBack = {
                        if (isFullscreen) isFullscreen = false else onBack()
                    },
                    onRetry = {
                        playbackErrorCode = null
                        isBuffering = true
                        isPlayerReady = false
                        loadedVideoId = null
                        controllerRef = null
                        useFallbackOrigin = !useFallbackOrigin
                        playerSessionKey++
                    },
                    onNextLecture = { next ->
                        playbackErrorCode = null
                        useFallbackOrigin = false
                        onSelectLecture(next)
                    },
                )
            }

            // 100% Custom Auto-Hiding Compose Controls Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible && playbackErrorCode == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                val qualityPillText = when {
                    selectedQuality == VideoQualityOption.AUTO && activeStreamQuality != null ->
                        "Auto (${activeStreamQuality?.shortBadge})"
                    selectedQuality == VideoQualityOption.AUTO ->
                        stringResource(R.string.video_quality_auto)
                    else -> selectedQuality.shortBadge
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MidnightDeepest.copy(alpha = 0.84f),
                                    MidnightDeepest.copy(alpha = 0.30f),
                                    MidnightDeepest.copy(alpha = 0.90f),
                                ),
                            ),
                        )
                        .padding(
                            horizontal = if (isFullscreen) 24.dp else 12.dp,
                            vertical = if (isFullscreen) 16.dp else 10.dp,
                        ),
                ) {
                    // TOP BAR: Back + Custom GP Banka Lecture Title & Code
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val backCd = stringResource(R.string.cd_back)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MidnightDeepest.copy(alpha = 0.55f))
                                .clickable(role = Role.Button) {
                                    if (isFullscreen) isFullscreen = false else onBack()
                                }
                                .testTag("video_player_back_button")
                                .semantics { contentDescription = backCd },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = IceWhite,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lecture.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${lecture.branch.displayName} • ${lecture.semester.label} • ${lecture.subjectCode}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                ),
                                color = tokens.cyanAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // CENTER CONTROLS: Rewind 10s | Custom Play/Pause | Forward 10s
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(if (isFullscreen) 38.dp else 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val rewindCd = stringResource(R.string.cd_rewind_10)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MidnightDeepest.copy(alpha = 0.60f))
                                .border(0.8.dp, IceWhite.copy(alpha = 0.28f), CircleShape)
                                .clickable(role = Role.Button) {
                                    val target = (currentSeconds - 10f).coerceAtLeast(0f)
                                    currentSeconds = target
                                    seekSliderValue = target
                                    controllerRef?.seekTo(target)
                                    controlsInteractionTick++
                                }
                                .testTag("video_rewind_10_button")
                                .semantics { contentDescription = rewindCd },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay10,
                                contentDescription = null,
                                tint = IceWhite,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        val playPauseCd = stringResource(R.string.cd_play_pause)
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(tokens.primaryAccent, tokens.cyanAccent)),
                                )
                                .border(1.5.dp, IceWhite.copy(alpha = 0.65f), CircleShape)
                                .clickable(role = Role.Button) {
                                    val ctrl = controllerRef ?: return@clickable
                                    if (isPlaying) ctrl.pause() else ctrl.play()
                                    controlsInteractionTick++
                                }
                                .testTag("video_play_pause_button")
                                .semantics { contentDescription = playPauseCd },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isBuffering) {
                                CircularProgressIndicator(
                                    color = IceWhite,
                                    strokeWidth = 2.6.dp,
                                    modifier = Modifier.size(26.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = IceWhite,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }

                        val forwardCd = stringResource(R.string.cd_forward_10)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MidnightDeepest.copy(alpha = 0.60f))
                                .border(0.8.dp, IceWhite.copy(alpha = 0.28f), CircleShape)
                                .clickable(role = Role.Button) {
                                    val maxSec = if (totalSeconds > 0f) totalSeconds else currentSeconds + 10f
                                    val target = (currentSeconds + 10f).coerceAtMost(maxSec)
                                    currentSeconds = target
                                    seekSliderValue = target
                                    controllerRef?.seekTo(target)
                                    controlsInteractionTick++
                                }
                                .testTag("video_forward_10_button")
                                .semantics { contentDescription = forwardCd },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Forward10,
                                contentDescription = null,
                                tint = IceWhite,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    // BOTTOM DECK: Quality / Speed Popovers + Seekbar + Timestamp + Quality + Speed + Fullscreen
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                    ) {
                        // Video Quality Picker Strip (Auto, 1080p, 720p, 480p, 360p, 240p)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showQualityPicker,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(bottom = 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(MidnightDeepest.copy(alpha = 0.94f))
                                    .border(1.dp, tokens.cyanAccent.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                availableQualities.forEach { option ->
                                    val active = option == selectedQuality
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (active) tokens.primaryAccent else Color.Transparent)
                                            .clickable(role = Role.Button) {
                                                selectedQuality = option
                                                controllerRef?.setQuality(option)
                                                showQualityPicker = false
                                                controlsInteractionTick++
                                            }
                                            .testTag("video_quality_${option.code}")
                                            .padding(horizontal = 9.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = option.shortBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                            ),
                                            color = IceWhite,
                                        )
                                    }
                                }
                            }
                        }

                        // Playback Speed Picker Strip (1x, 1.25x, 1.5x, 2x)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showSpeedPicker,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(bottom = 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(MidnightDeepest.copy(alpha = 0.94f))
                                    .border(1.dp, tokens.cyanAccent.copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                SpeedOption.entries.forEach { option ->
                                    val active = option == selectedSpeed
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (active) tokens.primaryAccent else Color.Transparent)
                                            .clickable(role = Role.Button) {
                                                selectedSpeed = option
                                                controllerRef?.setPlaybackRate(option.rate)
                                                showSpeedPicker = false
                                                controlsInteractionTick++
                                            }
                                            .testTag("video_speed_${option.label}")
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = IceWhite,
                                        )
                                    }
                                }
                            }
                        }

                        // Custom Progress Seekbar
                        val maxRange = totalSeconds.coerceAtLeast(1f)
                        Slider(
                            value = seekSliderValue.coerceIn(0f, maxRange),
                            onValueChange = { newVal ->
                                isSeeking = true
                                seekSliderValue = newVal
                                controlsInteractionTick++
                            },
                            onValueChangeFinished = {
                                isSeeking = false
                                currentSeconds = seekSliderValue
                                controllerRef?.seekTo(seekSliderValue)
                                controlsInteractionTick++
                            },
                            valueRange = 0f..maxRange,
                            colors = SliderDefaults.colors(
                                thumbColor = tokens.cyanAccent,
                                activeTrackColor = tokens.cyanAccent,
                                inactiveTrackColor = IceWhite.copy(alpha = 0.28f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                                .testTag("video_progress_seekbar"),
                        )

                        // Bottom Control Row: Timestamp | Quality | Speed | Rotate Fullscreen
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${formatTime(if (isSeeking) seekSliderValue else currentSeconds)} / ${
                                    if (totalSeconds > 0f) formatTime(totalSeconds) else lecture.durationLabel
                                }",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                ),
                                color = IceWhite,
                                maxLines = 1,
                                modifier = Modifier.testTag("video_timestamp_text"),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                // Video Quality Selector Pill
                                val qualityCd = stringResource(R.string.cd_playback_quality)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MidnightDeepest.copy(alpha = 0.70f))
                                        .border(
                                            width = 0.9.dp,
                                            color = if (showQualityPicker) tokens.cyanAccent else IceWhite.copy(alpha = 0.30f),
                                            shape = RoundedCornerShape(50),
                                        )
                                        .clickable(role = Role.Button) {
                                            showSpeedPicker = false
                                            showQualityPicker = !showQualityPicker
                                            controlsInteractionTick++
                                        }
                                        .testTag("video_quality_button")
                                        .semantics { contentDescription = qualityCd }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HighQuality,
                                        contentDescription = null,
                                        tint = tokens.cyanAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = qualityPillText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                        ),
                                        color = IceWhite,
                                        maxLines = 1,
                                    )
                                }

                                // Playback Speed Pill
                                val speedCd = stringResource(R.string.cd_playback_speed)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MidnightDeepest.copy(alpha = 0.70f))
                                        .border(
                                            width = 0.9.dp,
                                            color = if (showSpeedPicker) tokens.cyanAccent else IceWhite.copy(alpha = 0.30f),
                                            shape = RoundedCornerShape(50),
                                        )
                                        .clickable(role = Role.Button) {
                                            showQualityPicker = false
                                            showSpeedPicker = !showSpeedPicker
                                            controlsInteractionTick++
                                        }
                                        .testTag("video_speed_button")
                                        .semantics { contentDescription = speedCd }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = tokens.cyanAccent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = selectedSpeed.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                        ),
                                        color = IceWhite,
                                    )
                                }

                                // Bottom-Right Corner Fullscreen Rotate Button
                                val fullscreenCd = stringResource(R.string.cd_toggle_fullscreen)
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MidnightDeepest.copy(alpha = 0.70f))
                                        .border(0.9.dp, tokens.cyanAccent.copy(alpha = 0.55f), CircleShape)
                                        .clickable(role = Role.Button) {
                                            isFullscreen = !isFullscreen
                                            controlsInteractionTick++
                                        }
                                        .testTag("video_fullscreen_rotate_button")
                                        .semantics { contentDescription = fullscreenCd },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isFullscreen) {
                                            Icons.Rounded.FullscreenExit
                                        } else {
                                            Icons.Rounded.Fullscreen
                                        },
                                        contentDescription = null,
                                        tint = IceWhite,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ====================================================================
        // Portrait Mode: Lecture Metadata & Up Next Polytechnic Playlist
        // ====================================================================
        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "lecture_info") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(tokens.cardSurface)
                            .border(1.dp, tokens.gradientBorderBrush, RoundedCornerShape(22.dp))
                            .padding(16.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(lecture.branch.accentColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "${lecture.branch.displayName} • ${lecture.semester.label}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = lecture.branch.accentColor,
                                )
                            }
                            Text(
                                text = lecture.subjectCode,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = tokens.cyanAccent,
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = lecture.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = tokens.primaryText,
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = tokens.amberAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${lecture.instructor} • ${lecture.topicTag} • ${lecture.durationLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryText,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = stringResource(R.string.video_about_lecture),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.primaryText,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = lecture.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryText,
                        )
                    }
                }

                item(key = "up_next_heading") {
                    Text(
                        text = stringResource(R.string.video_up_next),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.primaryText,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    )
                }

                items(
                    items = upNextLectures,
                    key = { it.id },
                ) { nextLecture ->
                    UpNextLectureRow(
                        lecture = nextLecture,
                        onClick = { onSelectLecture(nextLecture) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoErrorRecoveryOverlay(
    isFullscreen: Boolean,
    upNextLecture: VideoLecture?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onNextLecture: (VideoLecture) -> Unit,
) {
    val tokens = GPBankaThemeTokens.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightDeepest.copy(alpha = 0.96f))
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        val backCd = stringResource(R.string.cd_back)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(44.dp)
                .clip(CircleShape)
                .background(tokens.cardSurfaceElevated)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = backCd },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = IceWhite,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = tokens.amberAccent,
                modifier = Modifier.size(if (isFullscreen) 38.dp else 30.dp),
            )
            Text(
                text = stringResource(R.string.video_error_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = IceWhite,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.video_error_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = IceWhite.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BouncyGlassSurface(
                    onClick = onRetry,
                    shape = RoundedCornerShape(50),
                    pressedScale = 0.95f,
                    backgroundBrush = tokens.primaryGradientBrush,
                    borderBrush = Brush.linearGradient(
                        listOf(IceWhite.copy(alpha = 0.45f), Color.Transparent),
                    ),
                    testTag = "video_retry_button",
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = IceWhite,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.action_reload),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IceWhite,
                        )
                    }
                }

                if (upNextLecture != null) {
                    BouncyGlassSurface(
                        onClick = { onNextLecture(upNextLecture) },
                        shape = RoundedCornerShape(50),
                        pressedScale = 0.95f,
                        backgroundBrush = Brush.linearGradient(
                            listOf(tokens.cardSurfaceElevated, tokens.cardSurface),
                        ),
                        borderBrush = tokens.gradientBorderBrush,
                        testTag = "video_next_on_error_button",
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_next_lecture),
                                style = MaterialTheme.typography.labelLarge,
                                color = IceWhite,
                            )
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = null,
                                tint = tokens.cyanAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpNextLectureRow(
    lecture: VideoLecture,
    onClick: () -> Unit,
) {
    val tokens = GPBankaThemeTokens.colors
    val context = LocalContext.current

    BouncyGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        pressedScale = 0.98f,
        backgroundBrush = Brush.linearGradient(
            listOf(tokens.cardSurfaceElevated, tokens.cardSurface),
        ),
        borderBrush = tokens.gradientBorderBrush,
        testTag = "up_next_video_${lecture.id}",
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MidnightDeepest),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(lecture.thumbnailUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = lecture.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MidnightDeepest.copy(alpha = 0.85f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = lecture.durationLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = IceWhite,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lecture.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${lecture.branch.displayName} • ${lecture.semester.label} • ${lecture.instructor}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatTime(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val hrs = total / 3600
    val mins = (total % 3600) / 60
    val secs = total % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
