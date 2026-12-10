package com.example.ui.videos

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import kotlinx.coroutines.delay
import java.util.Locale

private enum class SpeedOption(
    val label: String,
    val rate: PlayerConstants.PlaybackRate,
) {
    NORMAL("1x", PlayerConstants.PlaybackRate.RATE_1),
    FAST_1_25("1.25x", PlayerConstants.PlaybackRate.RATE_1_25),
    FAST_1_5("1.5x", PlayerConstants.PlaybackRate.RATE_1_5),
    DOUBLE("2x", PlayerConstants.PlaybackRate.RATE_2),
}

/**
 * 100% Custom White-Label Video Player Screen (`VideoPlayerScreen`).
 * - Zero YouTube branding, zero title bar, zero YouTube app/browser redirects:
 *   Uses `androidyoutubeplayer:core` with `controls(0).rel(0).ivLoadPolicy(3)` + full Compose
 *   touch shield blocking all embedded YouTube link clicks.
 * - Custom auto-hiding Compose overlay: Rewind 10s, Custom Play/Pause, Forward 10s,
 *   Progress Seekbar, live timestamp, playback speed selector (1x, 1.25x, 1.5x, 2x),
 *   and bottom-right Corner Rotate/Fullscreen button toggling Landscape Fullscreen <-> Portrait.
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

    var youTubePlayerRef by remember { mutableStateOf<YouTubePlayer?>(null) }
    var isPlayerReady by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentSeconds by remember { mutableFloatStateOf(0f) }
    var totalSeconds by remember { mutableFloatStateOf(0f) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekSliderValue by remember { mutableFloatStateOf(0f) }

    var selectedSpeed by remember { mutableStateOf(SpeedOption.NORMAL) }
    var showSpeedPicker by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var controlsInteractionTick by remember { mutableIntStateOf(0) }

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

    // Handle system back press: exit Landscape Fullscreen first, then leave player
    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onBack()
        }
    }

    // Load new lecture seamlessly when student selects from "Up Next"
    LaunchedEffect(lecture.youtubeVideoId, isPlayerReady) {
        if (isPlayerReady) {
            currentSeconds = 0f
            totalSeconds = 0f
            isBuffering = true
            youTubePlayerRef?.loadVideo(lecture.youtubeVideoId, 0f)
            youTubePlayerRef?.setPlaybackRate(selectedSpeed.rate)
        }
    }

    // Auto-hide custom Compose controls after 3.5s while playing
    LaunchedEffect(controlsVisible, isPlaying, isSeeking, showSpeedPicker, controlsInteractionTick) {
        if (controlsVisible && isPlaying && !isSeeking && !showSpeedPicker) {
            delay(3500L)
            controlsVisible = false
        }
    }

    val youTubePlayerView = remember(context) {
        YouTubePlayerView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            enableAutomaticInitialization = false

            val options = IFramePlayerOptions.Builder(context)
                .controls(0)
                .rel(0)
                .ivLoadPolicy(3)
                .ccLoadPolicy(0)
                .build()

            initialize(
                object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        youTubePlayerRef = youTubePlayer
                        isPlayerReady = true
                        youTubePlayer.loadVideo(lecture.youtubeVideoId, 0f)
                        youTubePlayer.setPlaybackRate(selectedSpeed.rate)
                    }

                    override fun onStateChange(
                        youTubePlayer: YouTubePlayer,
                        state: PlayerConstants.PlayerState,
                    ) {
                        when (state) {
                            PlayerConstants.PlayerState.PLAYING -> {
                                isPlaying = true
                                isBuffering = false
                            }
                            PlayerConstants.PlayerState.PAUSED,
                            PlayerConstants.PlayerState.ENDED,
                            -> {
                                isPlaying = false
                                isBuffering = false
                                controlsVisible = true
                            }
                            PlayerConstants.PlayerState.BUFFERING -> {
                                isBuffering = true
                            }
                            else -> Unit
                        }
                    }

                    override fun onCurrentSecond(youTubePlayer: YouTubePlayer, second: Float) {
                        currentSeconds = second
                        if (!isSeeking) {
                            seekSliderValue = second
                        }
                    }

                    override fun onVideoDuration(youTubePlayer: YouTubePlayer, duration: Float) {
                        if (duration > 0f) {
                            totalSeconds = duration
                        }
                    }
                },
                options,
            )
        }
    }

    // Bind lifecycle & release cleanly
    DisposableEffect(lifecycleOwner, youTubePlayerView) {
        lifecycleOwner.lifecycle.addObserver(youTubePlayerView)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(youTubePlayerView)
            youTubePlayerView.release()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (isFullscreen) Color.Black else tokens.backgroundCanvas)
            .then(if (!isFullscreen) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier),
    ) {
        // ====================================================================
        // White-Label Video Viewport + 100% Custom Compose Overlay
        // ====================================================================
        Box(
            modifier = if (isFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            }
                .background(Color.Black),
        ) {
            // Underlying YouTube IFrame player (native controls & annotations disabled)
            AndroidView(
                factory = { youTubePlayerView },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("white_label_youtube_surface"),
            )

            // Full-coverage transparent gesture shield:
            // Intercepts ALL taps so users can NEVER tap embedded YouTube logos or trigger redirects
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        showSpeedPicker = false
                        controlsVisible = !controlsVisible
                        controlsInteractionTick++
                    },
            )

            // Center Buffering Indicator when overlay is hidden
            if (isBuffering && !controlsVisible) {
                CircularProgressIndicator(
                    color = tokens.cyanAccent,
                    strokeWidth = 3.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp),
                )
            }

            // 100% Custom Auto-Hiding Compose Controls Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MidnightDeepest.copy(alpha = 0.80f),
                                    MidnightDeepest.copy(alpha = 0.34f),
                                    MidnightDeepest.copy(alpha = 0.88f),
                                ),
                            ),
                        )
                        .padding(
                            horizontal = if (isFullscreen) 24.dp else 12.dp,
                            vertical = if (isFullscreen) 16.dp else 10.dp,
                        ),
                ) {
                    // TOP BAR: Back + Lecture Title + Branch/Sem Badge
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
                                .background(MidnightDeepest.copy(alpha = 0.55f))
                                .border(0.8.dp, IceWhite.copy(alpha = 0.25f), CircleShape)
                                .clickable(role = Role.Button) {
                                    val target = (currentSeconds - 10f).coerceAtLeast(0f)
                                    currentSeconds = target
                                    seekSliderValue = target
                                    youTubePlayerRef?.seekTo(target)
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
                                    val player = youTubePlayerRef ?: return@clickable
                                    if (isPlaying) {
                                        player.pause()
                                    } else {
                                        player.play()
                                    }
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
                                .background(MidnightDeepest.copy(alpha = 0.55f))
                                .border(0.8.dp, IceWhite.copy(alpha = 0.25f), CircleShape)
                                .clickable(role = Role.Button) {
                                    val maxSec = if (totalSeconds > 0f) totalSeconds else currentSeconds + 10f
                                    val target = (currentSeconds + 10f).coerceAtMost(maxSec)
                                    currentSeconds = target
                                    seekSliderValue = target
                                    youTubePlayerRef?.seekTo(target)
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

                    // BOTTOM DECK: Speed Selector Popover + Seekbar + Timestamp + Speed + Corner Rotate/Fullscreen
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                    ) {
                        // Inline Playback Speed Selector Strip (1x, 1.25x, 1.5x, 2x)
                        AnimatedVisibility(
                            visible = showSpeedPicker,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.End),
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(bottom = 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(MidnightDeepest.copy(alpha = 0.90f))
                                    .border(1.dp, tokens.cyanAccent.copy(alpha = 0.5f), RoundedCornerShape(50))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                SpeedOption.entries.forEach { option ->
                                    val active = option == selectedSpeed
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (active) tokens.primaryAccent else Color.Transparent,
                                            )
                                            .clickable(role = Role.Button) {
                                                selectedSpeed = option
                                                youTubePlayerRef?.setPlaybackRate(option.rate)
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
                                youTubePlayerRef?.seekTo(seekSliderValue)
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

                        // Bottom Row: Live Timestamp + Speed Pill + Bottom-Right Corner Fullscreen Rotate Button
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
                                modifier = Modifier.testTag("video_timestamp_text"),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val speedCd = stringResource(R.string.cd_playback_speed)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MidnightDeepest.copy(alpha = 0.65f))
                                        .border(
                                            width = 0.9.dp,
                                            color = if (showSpeedPicker) tokens.cyanAccent else IceWhite.copy(alpha = 0.30f),
                                            shape = RoundedCornerShape(50),
                                        )
                                        .clickable(role = Role.Button) {
                                            showSpeedPicker = !showSpeedPicker
                                            controlsInteractionTick++
                                        }
                                        .testTag("video_speed_button")
                                        .semantics { contentDescription = speedCd }
                                        .padding(horizontal = 11.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = tokens.cyanAccent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = selectedSpeed.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = IceWhite,
                                    )
                                }

                                // Bottom-Right Corner Rotate / Fullscreen Icon Button
                                val fullscreenCd = stringResource(R.string.cd_toggle_fullscreen)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MidnightDeepest.copy(alpha = 0.65f))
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
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ====================================================================
        // Portrait Mode Details & "Up Next Lectures" Queue
        // ====================================================================
        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "lecture_meta") {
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
                            Text(
                                text = "${lecture.branch.displayName} • ${lecture.semester.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = lecture.branch.accentColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(lecture.branch.accentColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                            Text(
                                text = lecture.topicTag.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tokens.cyanAccent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(tokens.cyanAccent.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = lecture.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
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
                                tint = tokens.cyanAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${lecture.instructor} • ${lecture.subjectCode}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = tokens.secondaryText,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = stringResource(R.string.video_about_lecture),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.mutedText,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = lecture.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.secondaryText,
                        )
                    }
                }

                if (upNextLectures.isNotEmpty()) {
                    item(key = "up_next_header") {
                        Text(
                            text = stringResource(R.string.video_up_next),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.primaryText,
                        )
                    }

                    items(upNextLectures, key = { it.id }) { nextItem ->
                        BouncyGlassSurface(
                            onClick = { onSelectLecture(nextItem) },
                            shape = RoundedCornerShape(18.dp),
                            pressedScale = 0.98f,
                            backgroundBrush = Brush.linearGradient(
                                listOf(tokens.cardSurfaceElevated, tokens.cardSurface),
                            ),
                            borderBrush = tokens.gradientBorderBrush,
                            testTag = "up_next_${nextItem.id}",
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(108.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tokens.heroCardStart),
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(nextItem.thumbnailUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = nextItem.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Text(
                                        text = nextItem.durationLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                        ),
                                        color = IceWhite,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MidnightDeepest.copy(alpha = 0.82f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = nextItem.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = tokens.primaryText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${nextItem.branch.displayName} • ${nextItem.semester.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = nextItem.branch.accentColor,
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

private fun formatTime(totalSeconds: Float): String {
    val safeSec = totalSeconds.toInt().coerceAtLeast(0)
    val hours = safeSec / 3600
    val minutes = (safeSec % 3600) / 60
    val seconds = safeSec % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
