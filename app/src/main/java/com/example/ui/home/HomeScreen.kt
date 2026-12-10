package com.example.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Branch
import com.example.model.GPBankaSampleData
import com.example.model.NotesCategory
import com.example.model.NoticeItem
import com.example.model.Semester
import com.example.model.StudyMaterial
import com.example.ui.components.EmptyStateGlassCard
import com.example.ui.components.FluidBranchSelector
import com.example.ui.components.FrostedSearchBar
import com.example.ui.components.GPBankaFloatingHeader
import com.example.ui.components.QuickAccessCategoryGrid
import com.example.ui.components.SpotlightNoticeStrip
import com.example.ui.components.StaggeredSectionReveal
import com.example.ui.components.StudyNotePdfCard
import com.example.ui.components.TactileSemesterStrip
import com.example.ui.theme.GPBankaTheme
import com.example.ui.theme.GPBankaThemeTokens

/**
 * Clean, spacious, focused Home Screen for GP Banka students.
 * Strictly PDF notes/PYQs only (2-3 compact cards) — all Video Lectures live exclusively in VideosScreen.
 */
@Composable
fun HomeScreen(
    isDarkTheme: Boolean,
    selectedBranch: Branch,
    selectedSemester: Semester?,
    searchQuery: String,
    pinnedNotice: NoticeItem,
    recentNotes: List<StudyMaterial>,
    onToggleTheme: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onBranchSelected: (Branch) -> Unit,
    onSemesterSelected: (Semester) -> Unit,
    onOpenNotesCategory: (NotesCategory) -> Unit,
    onOpenVideosTab: () -> Unit,
    onOpenNoticesTab: () -> Unit,
    onOpenPdfMaterial: (StudyMaterial) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val compactRecentNotes = recentNotes.take(3)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding()
                .testTag("home_feed_list"),
            contentPadding = PaddingValues(top = 6.dp, bottom = 122.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Compact Header + Rounded Search Bar
            item(key = "home_header") {
                StaggeredSectionReveal(delayMillis = 0L) {
                    GPBankaFloatingHeader(
                        isDarkTheme = isDarkTheme,
                        hasUnreadNotices = true,
                        onToggleTheme = onToggleTheme,
                        onNotificationClick = onOpenNoticesTab,
                    )
                }
            }

            item(key = "home_search") {
                StaggeredSectionReveal(delayMillis = 50L) {
                    FrostedSearchBar(
                        query = searchQuery,
                        onQueryChanged = onSearchQueryChanged,
                        placeholder = stringResource(R.string.search_placeholder_home),
                        testTag = "home_search_input",
                    )
                }
            }

            // 2. Branch & Compact Semester Filter Strip
            item(key = "home_branch_filter") {
                StaggeredSectionReveal(delayMillis = 100L) {
                    FluidBranchSelector(
                        selectedBranch = selectedBranch,
                        onBranchSelected = onBranchSelected,
                        showHeader = false,
                    )
                }
            }

            item(key = "home_semester_filter") {
                StaggeredSectionReveal(delayMillis = 140L) {
                    TactileSemesterStrip(
                        selectedSemester = selectedSemester,
                        onSemesterSelected = onSemesterSelected,
                        showHeader = false,
                    )
                }
            }

            // 3. Equal-Height 4-Tile Quick-Access Category Grid
            item(key = "home_quick_grid") {
                StaggeredSectionReveal(delayMillis = 180L) {
                    QuickAccessCategoryGrid(
                        onStudyNotesClick = { onOpenNotesCategory(NotesCategory.STUDY_NOTES) },
                        onVideoLecturesClick = onOpenVideosTab,
                        onPyqPapersClick = { onOpenNotesCategory(NotesCategory.PYQ_PAPERS) },
                        onSbteSyllabusClick = { onOpenNotesCategory(NotesCategory.SBTE_SYLLABUS) },
                    )
                }
            }

            // 4. Spotlight Campus Notice Card
            item(key = "home_spotlight_notice") {
                StaggeredSectionReveal(delayMillis = 220L) {
                    SpotlightNoticeStrip(
                        notice = pinnedNotice,
                        onViewAllClick = onOpenNoticesTab,
                    )
                }
            }

            // 5. Recent Study Notes Section Header (PDF notes/PYQs ONLY — NO videos on Home)
            item(key = "home_recent_notes_header") {
                StaggeredSectionReveal(delayMillis = 260L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.section_recent_notes),
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.primaryText,
                        )

                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(
                                    role = Role.Button,
                                    onClick = { onOpenNotesCategory(NotesCategory.STUDY_NOTES) },
                                )
                                .testTag("home_see_all_notes")
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.section_see_all),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = tokens.cyanAccent,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = tokens.cyanAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            if (compactRecentNotes.isEmpty()) {
                item(key = "home_notes_empty") {
                    EmptyStateGlassCard(
                        title = stringResource(R.string.empty_notes_title),
                        subtitle = stringResource(R.string.empty_notes_subtitle),
                        onResetClick = onResetFilters,
                    )
                }
            } else {
                itemsIndexed(
                    items = compactRecentNotes,
                    key = { _, item -> item.id },
                ) { index, material ->
                    StaggeredSectionReveal(delayMillis = 290L + index * 45L) {
                        StudyNotePdfCard(
                            material = material,
                            onOpenPdf = onOpenPdfMaterial,
                            compact = true,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Home — Dark Mode", showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenDarkPreview() {
    GPBankaTheme(darkTheme = true) {
        HomeScreen(
            isDarkTheme = true,
            selectedBranch = Branch.ALL,
            selectedSemester = null,
            searchQuery = "",
            pinnedNotice = GPBankaSampleData.notices.first(),
            recentNotes = GPBankaSampleData.studyMaterials.take(3),
            onToggleTheme = {},
            onSearchQueryChanged = {},
            onBranchSelected = {},
            onSemesterSelected = {},
            onOpenNotesCategory = {},
            onOpenVideosTab = {},
            onOpenNoticesTab = {},
            onOpenPdfMaterial = {},
            onResetFilters = {},
        )
    }
}

@Preview(name = "Home — Light Mode", showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenLightPreview() {
    GPBankaTheme(darkTheme = false) {
        HomeScreen(
            isDarkTheme = false,
            selectedBranch = Branch.ELECTRICAL,
            selectedSemester = Semester.SEM_3,
            searchQuery = "",
            pinnedNotice = GPBankaSampleData.notices.first(),
            recentNotes = GPBankaSampleData.studyMaterials.take(3),
            onToggleTheme = {},
            onSearchQueryChanged = {},
            onBranchSelected = {},
            onSemesterSelected = {},
            onOpenNotesCategory = {},
            onOpenVideosTab = {},
            onOpenNoticesTab = {},
            onOpenPdfMaterial = {},
            onResetFilters = {},
        )
    }
}
