package com.example.ui.notes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Branch
import com.example.model.GPBankaSampleData
import com.example.model.NotesCategory
import com.example.model.Semester
import com.example.model.StudyMaterial
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FluidBranchSelector
import com.example.ui.components.FrostedSearchBar
import com.example.ui.components.StaggeredSectionReveal
import com.example.ui.components.StudyNotePdfCard
import com.example.ui.components.TactileSemesterStrip
import com.example.ui.theme.GPBankaTheme
import com.example.ui.theme.GPBankaThemeTokens
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Study Notes, PYQ Papers & SBTE Syllabus hub with top segmented tabs, Branch & Semester filters,
 * and direct launch into the Universal In-App PDF Reader.
 */
@Composable
fun NotesScreen(
    selectedCategory: NotesCategory,
    selectedBranch: Branch,
    selectedSemester: Semester?,
    searchQuery: String,
    materials: List<StudyMaterial>,
    onCategorySelected: (NotesCategory) -> Unit,
    onBranchSelected: (Branch) -> Unit,
    onSemesterSelected: (Semester) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onOpenPdfMaterial: (StudyMaterial) -> Unit,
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
                .testTag("notes_feed_list"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            item(key = "notes_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.notes_screen_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.primaryText,
                        )
                        Text(
                            text = stringResource(R.string.notes_screen_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.secondaryText,
                        )
                    }
                    Text(
                        text = stringResource(R.string.section_count_format, materials.size),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = tokens.cyanAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.cyanAccent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Segmented Top Tabs: Study Notes | PYQ Papers | SBTE Syllabus
            item(key = "notes_segmented_tabs") {
                NotesCategorySegmentedBar(
                    selectedCategory = selectedCategory,
                    onCategorySelected = onCategorySelected,
                )
            }

            // Search Bar
            item(key = "notes_search") {
                FrostedSearchBar(
                    query = searchQuery,
                    onQueryChanged = onSearchQueryChanged,
                    placeholder = stringResource(R.string.search_placeholder_notes),
                    testTag = "notes_search_input",
                )
            }

            // Branch Filter Strip
            item(key = "notes_branches") {
                FluidBranchSelector(
                    selectedBranch = selectedBranch,
                    onBranchSelected = onBranchSelected,
                    showHeader = false,
                )
            }

            // Semester Filter Strip
            item(key = "notes_semesters") {
                TactileSemesterStrip(
                    selectedSemester = selectedSemester,
                    onSemesterSelected = onSemesterSelected,
                    showHeader = true,
                )
            }

            // PDF Materials List
            if (materials.isEmpty()) {
                item(key = "notes_empty") {
                    EmptyStateGlassCard(
                        title = stringResource(R.string.empty_notes_title),
                        subtitle = stringResource(R.string.empty_notes_subtitle),
                        onResetClick = onResetFilters,
                    )
                }
            } else {
                itemsIndexed(
                    items = materials,
                    key = { _, item -> item.id },
                ) { index, material ->
                    StaggeredSectionReveal(delayMillis = (index.coerceAtMost(5) * 40L)) {
                        StudyNotePdfCard(
                            material = material,
                            onOpenPdf = onOpenPdfMaterial,
                            compact = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesCategorySegmentedBar(
    selectedCategory: NotesCategory,
    onCategorySelected: (NotesCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val categories = NotesCategory.entries
    val selectedIndex = categories.indexOf(selectedCategory).coerceAtLeast(0)
    val outerShape = RoundedCornerShape(18.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(52.dp)
            .clip(outerShape)
            .background(tokens.cardSurface)
            .border(1.dp, tokens.gradientBorderBrush, outerShape)
            .padding(4.dp),
    ) {
        val segmentWidth = maxWidth / categories.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "notes_tab_glide",
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(listOf(tokens.primaryAccent, tokens.cyanAccent)),
                )
                .border(0.8.dp, IceWhite.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            categories.forEach { category ->
                val isSelected = category == selectedCategory
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) IceWhite else tokens.secondaryText,
                    animationSpec = tween(180),
                    label = "notes_seg_text",
                )
                val label = when (category) {
                    NotesCategory.STUDY_NOTES -> stringResource(R.string.tab_study_notes)
                    NotesCategory.PYQ_PAPERS -> stringResource(R.string.tab_pyq_papers)
                    NotesCategory.SBTE_SYLLABUS -> stringResource(R.string.tab_sbte_syllabus)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            role = Role.Tab,
                            onClick = { onCategorySelected(category) },
                        )
                        .testTag("notes_tab_${category.code.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview(name = "Notes — Dark Mode", showBackground = true, showSystemUi = true)
@Composable
fun NotesScreenDarkPreview() {
    GPBankaTheme(darkTheme = true) {
        NotesScreen(
            selectedCategory = NotesCategory.STUDY_NOTES,
            selectedBranch = Branch.ALL,
            selectedSemester = null,
            searchQuery = "",
            materials = GPBankaSampleData.studyMaterials.filter { it.category == NotesCategory.STUDY_NOTES },
            onCategorySelected = {},
            onBranchSelected = {},
            onSemesterSelected = {},
            onSearchQueryChanged = {},
            onOpenPdfMaterial = {},
            onResetFilters = {},
        )
    }
}
