package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.NoticeItem
import com.example.model.StudyMaterial
import com.example.ui.theme.GPBankaThemeTokens
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFontFamily

// ============================================================================
// Equal-Height 4-Tile Quick-Access Category Grid for HomeScreen
// ============================================================================

@Composable
fun QuickAccessCategoryGrid(
    onStudyNotesClick: () -> Unit,
    onVideoLecturesClick: () -> Unit,
    onPyqPapersClick: () -> Unit,
    onSbteSyllabusClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.section_quick_access),
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.primaryText,
                )
                Text(
                    text = stringResource(R.string.section_quick_access_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryText,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Row 1: Study Notes & Video Lectures (equal height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EqualCategoryGlassTile(
                title = stringResource(R.string.tile_notes_title),
                subtitle = stringResource(R.string.tile_notes_subtitle),
                icon = Icons.Rounded.AutoStories,
                accentColor = tokens.primaryAccent,
                secondaryGlow = tokens.cyanAccent,
                testTag = "quick_tile_study_notes",
                onClick = onStudyNotesClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            EqualCategoryGlassTile(
                title = stringResource(R.string.tile_videos_title),
                subtitle = stringResource(R.string.tile_videos_subtitle),
                icon = Icons.Rounded.PlayCircle,
                accentColor = tokens.roseVideo,
                secondaryGlow = tokens.amberAccent,
                testTag = "quick_tile_video_lectures",
                onClick = onVideoLecturesClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Row 2: PYQ Papers & SBTE Syllabus (equal height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EqualCategoryGlassTile(
                title = stringResource(R.string.tile_pyq_title),
                subtitle = stringResource(R.string.tile_pyq_subtitle),
                icon = Icons.Rounded.HistoryEdu,
                accentColor = tokens.amberAccent,
                secondaryGlow = tokens.primaryAccent,
                testTag = "quick_tile_pyq_papers",
                onClick = onPyqPapersClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            EqualCategoryGlassTile(
                title = stringResource(R.string.tile_syllabus_title),
                subtitle = stringResource(R.string.tile_syllabus_subtitle),
                icon = Icons.Rounded.School,
                accentColor = tokens.cyanAccent,
                secondaryGlow = tokens.violetAccent,
                testTag = "quick_tile_sbte_syllabus",
                onClick = onSbteSyllabusClick,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun EqualCategoryGlassTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    secondaryGlow: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val meshBrush = Brush.linearGradient(
        colors = if (tokens.isDark) {
            listOf(
                accentColor.copy(alpha = 0.22f),
                tokens.cardSurface,
                secondaryGlow.copy(alpha = 0.12f),
            )
        } else {
            listOf(
                accentColor.copy(alpha = 0.12f),
                tokens.cardSurface,
                secondaryGlow.copy(alpha = 0.08f),
            )
        },
        start = Offset(0f, 0f),
        end = Offset(420f, 320f),
    )

    BouncyGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        pressedScale = 0.97f,
        backgroundBrush = meshBrush,
        borderBrush = Brush.linearGradient(
            listOf(accentColor.copy(alpha = 0.55f), secondaryGlow.copy(alpha = 0.28f)),
        ),
        glowColor = accentColor.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
        testTag = testTag,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.18f))
                        .border(0.9.dp, accentColor.copy(alpha = 0.48f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(21.dp),
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = tokens.mutedText,
                    modifier = Modifier.size(16.dp),
                )
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    ),
                    color = tokens.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = tokens.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ============================================================================
// Spotlight Campus Notice Card
// ============================================================================

@Composable
fun SpotlightNoticeStrip(
    notice: NoticeItem,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.section_spotlight_notice),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.primaryText,
            )
            Text(
                text = notice.referenceNumber,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        BouncyGlassSurface(
            onClick = onViewAllClick,
            shape = cardShape,
            pressedScale = 0.98f,
            backgroundBrush = Brush.linearGradient(
                colors = if (tokens.isDark) {
                    listOf(
                        tokens.amberAccent.copy(alpha = 0.13f),
                        tokens.cardSurface,
                        tokens.primaryAccent.copy(alpha = 0.12f),
                    )
                } else {
                    listOf(
                        tokens.amberAccent.copy(alpha = 0.08f),
                        tokens.cardSurface,
                        tokens.primaryAccent.copy(alpha = 0.06f),
                    )
                },
            ),
            borderBrush = Brush.linearGradient(
                listOf(tokens.amberAccent.copy(alpha = 0.55f), tokens.cyanAccent.copy(alpha = 0.38f)),
            ),
            glowColor = tokens.ambientGlowAmber,
            testTag = "spotlight_notice_card",
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.verticalGradient(listOf(tokens.amberAccent, tokens.cyanAccent)),
                        ),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.amberAccent.copy(alpha = 0.18f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = stringResource(R.string.cd_notice_indicator),
                                    tint = tokens.amberAccent,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.notice_pinned_label),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.amberAccent,
                                )
                            }

                            Text(
                                text = notice.category.displayTitle.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = notice.category.badgeColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(notice.category.badgeColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }

                        Text(
                            text = notice.dateBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = tokens.secondaryText,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = notice.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.primaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = notice.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(tokens.primaryAccent.copy(alpha = 0.16f))
                                .border(0.8.dp, tokens.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_view_all),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = tokens.primaryAccent,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = tokens.primaryAccent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================================
// High-Craft Study Material / PDF Note Card (Shared by Home & NotesScreen)
// ============================================================================

@Composable
fun StudyNotePdfCard(
    material: StudyMaterial,
    onOpenPdf: (StudyMaterial) -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val branchAccent = material.branch.accentColor
    val cardShape = RoundedCornerShape(20.dp)

    BouncyGlassSurface(
        onClick = { onOpenPdf(material) },
        shape = cardShape,
        pressedScale = 0.98f,
        backgroundBrush = Brush.linearGradient(
            colors = if (tokens.isDark) {
                listOf(tokens.cardSurfaceElevated.copy(alpha = 0.96f), tokens.cardSurface)
            } else {
                listOf(tokens.cardSurface, tokens.cardSurfaceElevated.copy(alpha = 0.45f))
            },
        ),
        borderBrush = Brush.linearGradient(
            listOf(branchAccent.copy(alpha = 0.46f), tokens.hairlineBorder),
        ),
        testTag = "pdf_material_card_${material.id}",
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(listOf(branchAccent, branchAccent.copy(alpha = 0.42f))),
                    ),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = if (compact) 12.dp else 14.dp),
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
                            text = "${material.branch.displayName} • ${material.semester.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = branchAccent,
                            maxLines = 1,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.cyanAccent.copy(alpha = 0.15f))
                            .border(0.8.dp, tokens.cyanAccent.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = tokens.cyanAccent,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${material.category.displayTitle.uppercase()} • ${stringResource(R.string.tag_pdf)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                            ),
                            color = tokens.cyanAccent,
                            maxLines = 1,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = material.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 14.5.sp else 15.5.sp,
                        lineHeight = 20.sp,
                    ),
                    color = tokens.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (!compact) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = material.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${material.subjectCode} • ${material.metaDetail}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = tokens.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    BouncyGlassSurface(
                        onClick = { onOpenPdf(material) },
                        shape = RoundedCornerShape(50),
                        pressedScale = 0.93f,
                        backgroundBrush = Brush.linearGradient(
                            listOf(tokens.primaryAccent, tokens.cyanAccent),
                        ),
                        borderBrush = Brush.linearGradient(
                            listOf(IceWhite.copy(alpha = 0.45f), Color.Transparent),
                        ),
                        borderWidth = 0.8.dp,
                        testTag = "read_pdf_cta_${material.id}",
                        modifier = Modifier.heightIn(min = 38.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = stringResource(R.string.cd_open_resource),
                                tint = IceWhite,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(R.string.action_read_pdf),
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
}
