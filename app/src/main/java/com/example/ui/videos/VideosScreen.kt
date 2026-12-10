package com.example.ui.videos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.Branch
import com.example.model.GPBankaSampleData
import com.example.model.Semester
import com.example.model.VideoLecture
import com.example.ui.components.BouncyGlassSurface
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FluidBranchSelector
import com.example.ui.components.FrostedSearchBar
import com.example.ui.components.StaggeredSectionReveal
import com.example.ui.components.TactileSemesterStrip
import com.example.ui.theme.GPBankaTheme
import com.example.ui.theme.GPBankaThemeTokens
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightDeepest

/**
 * Dedicated Video Lectures Screen (all polytechnic lectures live exclusively here).
 * Filterable by Branch, Semester, and Subject search; opens custom white-label VideoPlayerScreen.
 */
@Composable
fun VideosScreen(
    selectedBranch: Branch,
    selectedSemester: Semester?,
    searchQuery: String,
    lectures: List<VideoLecture>,
    onBranchSelected: (Branch) -> Unit,
    onSemesterSelected: (Semester) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onPlayLecture: (VideoLecture) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding()
                .testTag("videos_feed_list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "videos_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.videos_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.videos_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryText,
                        )
                    }
                    Text(
                        text = stringResource(R.string.section_count_format, lectures.size),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.roseVideo,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.roseVideo.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            item(key = "videos_search") {
                FrostedSearchBar(
                    query = searchQuery,
                    onQueryChanged = onSearchQueryChanged,
                    placeholder = stringResource(R.string.search_placeholder_videos),
                    testTag = "videos_search_input",
                )
            }

            item(key = "videos_branches") {
                FluidBranchSelector(
                    selectedBranch = selectedBranch,
                    onBranchSelected = onBranchSelected,
                    showHeader = false,
                )
            }

            item(key = "videos_semesters") {
                TactileSemesterStrip(
                    selectedSemester = selectedSemester,
                    onSemesterSelected = onSemesterSelected,
                    showHeader = true,
                )
            }

            if (lectures.isEmpty()) {
                item(key = "videos_empty") {
                    EmptyStateGlassCard(
                        title = stringResource(R.string.empty_videos_title),
                        subtitle = stringResource(R.string.empty_videos_subtitle),
                        onResetClick = onResetFilters,
                    )
                }
            } else {
                itemsIndexed(
                    items = lectures,
                    key = { _, lecture -> lecture.id },
                ) { index, lecture ->
                    StaggeredSectionReveal(delayMillis = (index.coerceAtMost(5) * 40L)) {
                        WideVideoLectureCard(
                            lecture = lecture,
                            onClick = { onPlayLecture(lecture) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WideVideoLectureCard(
    lecture: VideoLecture,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val branchAccent = lecture.branch.accentColor
    val cardShape = RoundedCornerShape(24.dp)

    BouncyGlassSurface(
        onClick = onClick,
        shape = cardShape,
        pressedScale = 0.98f,
        backgroundBrush = Brush.linearGradient(
            colors = if (tokens.isDark) {
                listOf(tokens.cardSurfaceElevated, tokens.cardSurface)
            } else {
                listOf(tokens.cardSurface, tokens.cardSurfaceElevated.copy(alpha = 0.5f))
            },
        ),
        borderBrush = Brush.linearGradient(
            listOf(branchAccent.copy(alpha = 0.45f), tokens.hairlineBorder),
        ),
        testTag = "video_card_${lecture.id}",
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 16:9 Thumbnail Banner with Glowing Play Orb & Duration Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(
                        Brush.linearGradient(listOf(tokens.heroCardStart, tokens.heroCardEnd)),
                    ),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(lecture.thumbnailUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = lecture.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                // Dark cinema vignette scrim for legibility
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MidnightDeepest.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    MidnightDeepest.copy(alpha = 0.72f),
                                ),
                            ),
                        ),
                )

                // Top-Left Topic Tag
                Text(
                    text = lecture.topicTag.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = IceWhite,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MidnightDeepest.copy(alpha = 0.72f))
                        .border(0.8.dp, tokens.cyanAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )

                // Center Glowing Play Orb
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(tokens.primaryAccent, tokens.cyanAccent)),
                        )
                        .border(1.5.dp, IceWhite.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.action_watch_lecture),
                        tint = IceWhite,
                        modifier = Modifier.size(30.dp),
                    )
                }

                // Bottom-Right Duration Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MidnightDeepest.copy(alpha = 0.82f))
                        .border(0.8.dp, IceWhite.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = tokens.cyanAccent,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = lecture.durationLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = IceWhite,
                    )
                }
            }

            // Lecture Details Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(branchAccent.copy(alpha = 0.14f))
                            .border(0.8.dp, branchAccent.copy(alpha = 0.42f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(branchAccent),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${lecture.branch.displayName} • ${lecture.semester.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = branchAccent,
                        )
                    }

                    Text(
                        text = lecture.subjectCode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                        ),
                        color = tokens.mutedText,
                    )
                }

                Spacer(modifier = Modifier.height(9.dp))

                Text(
                    text = lecture.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                    ),
                    color = tokens.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = tokens.cyanAccent,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = lecture.instructor,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = tokens.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.linearGradient(listOf(tokens.roseVideo, tokens.amberAccent)),
                            )
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.action_watch_lecture),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            ),
                            color = IceWhite,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Videos — Dark Mode", showBackground = true, showSystemUi = true)
@Composable
fun VideosScreenDarkPreview() {
    GPBankaTheme(darkTheme = true) {
        VideosScreen(
            selectedBranch = Branch.ALL,
            selectedSemester = null,
            searchQuery = "",
            lectures = GPBankaSampleData.videoLectures.take(4),
            onBranchSelected = {},
            onSemesterSelected = {},
            onSearchQueryChanged = {},
            onPlayLecture = {},
            onResetFilters = {},
        )
    }
}
