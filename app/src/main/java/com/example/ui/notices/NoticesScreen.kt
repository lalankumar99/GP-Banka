package com.example.ui.notices

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GPBankaSampleData
import com.example.model.NoticeCategory
import com.example.model.NoticeItem
import com.example.ui.components.BouncyGlassSurface
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FrostedSearchBar
import com.example.ui.components.StaggeredSectionReveal
import com.example.ui.theme.GPBankaTheme
import com.example.ui.theme.GPBankaThemeTokens
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Campus & SBTE Notice Board with category badges (Exam, SBTE, Academic, Campus),
 * date pills, pinned indicator, expandable full notice details, and in-app PDF circular launch.
 */
@Composable
fun NoticesScreen(
    selectedCategory: NoticeCategory?,
    searchQuery: String,
    notices: List<NoticeItem>,
    onCategorySelected: (NoticeCategory?) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onOpenNoticePdf: (NoticeItem) -> Unit,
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
                .testTag("notices_feed_list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "notices_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.notices_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.notices_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryText,
                        )
                    }
                    Text(
                        text = stringResource(R.string.section_count_format, notices.size),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.amberAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.amberAccent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            item(key = "notices_search") {
                FrostedSearchBar(
                    query = searchQuery,
                    onQueryChanged = onSearchQueryChanged,
                    placeholder = stringResource(R.string.search_placeholder_notices),
                    testTag = "notices_search_input",
                )
            }

            // Category Filter Chips: All, Exam, SBTE, Academic, Campus
            item(key = "notices_category_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    item(key = "cat_all") {
                        NoticeCategoryFilterChip(
                            label = stringResource(R.string.notice_all_filter),
                            accentColor = tokens.primaryAccent,
                            isSelected = selectedCategory == null,
                            testTag = "notice_filter_all",
                            onClick = { onCategorySelected(null) },
                        )
                    }
                    items(NoticeCategory.entries, key = { it.code }) { category ->
                        NoticeCategoryFilterChip(
                            label = category.displayTitle,
                            accentColor = category.badgeColor,
                            isSelected = selectedCategory == category,
                            testTag = "notice_filter_${category.code.lowercase()}",
                            onClick = { onCategorySelected(category) },
                        )
                    }
                }
            }

            if (notices.isEmpty()) {
                item(key = "notices_empty") {
                    EmptyStateGlassCard(
                        title = stringResource(R.string.empty_notices_title),
                        subtitle = stringResource(R.string.empty_notices_subtitle),
                        onResetClick = onResetFilters,
                    )
                }
            } else {
                itemsIndexed(
                    items = notices,
                    key = { _, notice -> notice.id },
                ) { index, notice ->
                    StaggeredSectionReveal(delayMillis = index * 45L) {
                        ExpandableNoticeCard(
                            notice = notice,
                            initiallyExpanded = notice.isPinned,
                            onOpenPdf = { onOpenNoticePdf(notice) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeCategoryFilterChip(
    label: String,
    accentColor: Color,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val tokens = GPBankaThemeTokens.colors
    val textColor by animateColorAsState(
        targetValue = if (isSelected) IceWhite else tokens.secondaryText,
        animationSpec = tween(180),
        label = "notice_cat_text",
    )
    val pillShape = RoundedCornerShape(50)

    Box(
        modifier = Modifier
            .testTag(testTag)
            .heightIn(min = 48.dp)
            .clip(pillShape)
            .background(
                if (isSelected) {
                    Brush.linearGradient(listOf(tokens.primaryAccent, accentColor))
                } else {
                    Brush.linearGradient(listOf(tokens.cardSurface, tokens.cardSurface))
                },
                pillShape,
            )
            .border(
                width = if (isSelected) 1.2.dp else 1.dp,
                brush = if (isSelected) {
                    Brush.linearGradient(listOf(IceWhite.copy(alpha = 0.5f), accentColor))
                } else {
                    tokens.gradientBorderBrush
                },
                shape = pillShape,
            )
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = textColor,
        )
    }
}

@Composable
private fun ExpandableNoticeCard(
    notice: NoticeItem,
    initiallyExpanded: Boolean,
    onOpenPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    var expanded by remember(notice.id) { mutableStateOf(initiallyExpanded) }
    val accent = notice.category.badgeColor
    val cardShape = RoundedCornerShape(22.dp)

    BouncyGlassSurface(
        onClick = { expanded = !expanded },
        shape = cardShape,
        pressedScale = 0.99f,
        backgroundBrush = Brush.linearGradient(
            colors = if (tokens.isDark) {
                listOf(tokens.cardSurfaceElevated, tokens.cardSurface)
            } else {
                listOf(tokens.cardSurface, tokens.cardSurfaceElevated.copy(alpha = 0.45f))
            },
        ),
        borderBrush = Brush.linearGradient(
            listOf(
                if (notice.isPinned) tokens.amberAccent.copy(alpha = 0.60f) else accent.copy(alpha = 0.48f),
                tokens.hairlineBorder,
            ),
        ),
        testTag = "notice_card_${notice.id}",
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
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
                        Brush.verticalGradient(
                            listOf(if (notice.isPinned) tokens.amberAccent else accent, accent.copy(alpha = 0.35f)),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 15.dp),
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
                        if (notice.isPinned) {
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
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = stringResource(R.string.notice_pinned_label),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = tokens.amberAccent,
                                )
                            }
                        }

                        Text(
                            text = notice.category.displayTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.15f))
                                .border(0.8.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(8.dp))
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
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tokens.cardSurfaceElevated)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = notice.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        lineHeight = 21.sp,
                    ),
                    color = tokens.primaryText,
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = notice.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryText,
                    maxLines = if (expanded) 10 else 2,
                    overflow = TextOverflow.Ellipsis,
                )

                AnimatedVisibility(visible = expanded) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.backgroundCanvas.copy(alpha = 0.55f))
                                .border(0.8.dp, tokens.hairlineBorder, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = notice.referenceNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = tokens.cyanAccent,
                                )
                                Text(
                                    text = notice.fullDetails,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                    color = tokens.primaryText.copy(alpha = 0.90f),
                                )
                            }
                        }

                        if (notice.attachmentPdfUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            BouncyGlassSurface(
                                onClick = onOpenPdf,
                                shape = RoundedCornerShape(50),
                                pressedScale = 0.95f,
                                backgroundBrush = Brush.linearGradient(
                                    listOf(tokens.primaryAccent, tokens.cyanAccent),
                                ),
                                borderBrush = Brush.linearGradient(
                                    listOf(IceWhite.copy(alpha = 0.45f), Color.Transparent),
                                ),
                                testTag = "notice_pdf_btn_${notice.id}",
                                modifier = Modifier.heightIn(min = 44.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = IceWhite,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.action_open_circular),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                        ),
                                        color = IceWhite,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = notice.referenceNumber,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = tokens.mutedText,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (expanded) R.string.action_show_less else R.string.action_read_more,
                            ),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = tokens.cyanAccent,
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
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

@Preview(name = "Notices — Dark Mode", showBackground = true, showSystemUi = true)
@Composable
fun NoticesScreenDarkPreview() {
    GPBankaTheme(darkTheme = true) {
        NoticesScreen(
            selectedCategory = null,
            searchQuery = "",
            notices = GPBankaSampleData.notices,
            onCategorySelected = {},
            onSearchQueryChanged = {},
            onOpenNoticePdf = {},
            onResetFilters = {},
        )
    }
}
