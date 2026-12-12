package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.HomeTab
import com.example.ui.components.AmbientCyberBackground
import com.example.ui.components.FloatingIslandNavBar
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.notes.NotesScreen
import com.example.ui.notes.PdfViewerScreen
import com.example.ui.notices.NoticesScreen
import com.example.ui.theme.GPBankaTheme
import com.example.ui.theme.GPBankaThemeTokens
import com.example.ui.videos.VideoPlayerScreen
import com.example.ui.videos.VideosScreen

/**
 * Root navigation container (`MainApp`) connecting all 4 Floating Island tabs
 * (`Home`, `Notes`, `Videos`, `Notices`) plus the dedicated in-app `PdfViewerScreen`
 * and custom white-label `VideoPlayerScreen`.
 */
@Composable
fun MainApp(
    viewModel: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.syncRemoteCatalog(context)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    GPBankaTheme(darkTheme = uiState.isDarkTheme) {
        val tokens = GPBankaThemeTokens.colors

        // Priority 1: Dedicated In-App White-Label Video Player
        val activeLecture = uiState.activeVideoLecture
        if (activeLecture != null) {
            VideoPlayerScreen(
                lecture = activeLecture,
                upNextLectures = uiState.upNextFor(activeLecture),
                onSelectLecture = viewModel::onOpenVideoLecture,
                onBack = viewModel::onCloseVideoPlayer,
            )
            return@GPBankaTheme
        }

        // Priority 2: Universal In-App PDF Reader
        val activePdf = uiState.activePdfDocument
        if (activePdf != null) {
            PdfViewerScreen(
                document = activePdf,
                onBack = viewModel::onClosePdfViewer,
            )
            return@GPBankaTheme
        }

        // Back button on secondary tabs returns smoothly to Home
        BackHandler(enabled = uiState.activeTab != HomeTab.HOME) {
            viewModel.onTabSelected(HomeTab.HOME)
        }

        // Main 4-Tab Student Hub Shell with Floating Island Navigation Bar
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.backgroundCanvas),
        ) {
            AmbientCyberBackground()

            Crossfade(
                targetState = uiState.activeTab,
                animationSpec = tween(durationMillis = 220),
                label = "main_tab_crossfade",
                modifier = Modifier.fillMaxSize(),
            ) { tab ->
                when (tab) {
                    HomeTab.HOME -> {
                        HomeScreen(
                            isDarkTheme = uiState.isDarkTheme,
                            selectedBranch = uiState.selectedBranch,
                            selectedSemester = uiState.selectedSemester,
                            searchQuery = uiState.homeSearchQuery,
                            pinnedNotice = uiState.pinnedNotice,
                            recentNotes = uiState.homeRecentNotes,
                            onToggleTheme = viewModel::onToggleTheme,
                            onSearchQueryChanged = viewModel::onHomeSearchQueryChanged,
                            onBranchSelected = viewModel::onBranchSelected,
                            onSemesterSelected = viewModel::onSemesterSelected,
                            onOpenNotesCategory = viewModel::onOpenNotesWithCategory,
                            onOpenVideosTab = { viewModel.onTabSelected(HomeTab.VIDEOS) },
                            onOpenNoticesTab = { viewModel.onTabSelected(HomeTab.NOTICES) },
                            onOpenPdfMaterial = viewModel::onOpenPdfMaterial,
                            onResetFilters = viewModel::onResetAllFilters,
                        )
                    }

                    HomeTab.NOTES -> {
                        NotesScreen(
                            selectedCategory = uiState.notesCategory,
                            selectedBranch = uiState.selectedBranch,
                            selectedSemester = uiState.selectedSemester,
                            searchQuery = uiState.notesSearchQuery,
                            materials = uiState.filteredNotes,
                            onCategorySelected = viewModel::onNotesCategorySelected,
                            onBranchSelected = viewModel::onBranchSelected,
                            onSemesterSelected = viewModel::onSemesterSelected,
                            onSearchQueryChanged = viewModel::onNotesSearchQueryChanged,
                            onOpenPdfMaterial = viewModel::onOpenPdfMaterial,
                            onResetFilters = viewModel::onResetAllFilters,
                        )
                    }

                    HomeTab.VIDEOS -> {
                        VideosScreen(
                            selectedBranch = uiState.selectedBranch,
                            selectedSemester = uiState.selectedSemester,
                            searchQuery = uiState.videosSearchQuery,
                            lectures = uiState.filteredVideos,
                            onBranchSelected = viewModel::onBranchSelected,
                            onSemesterSelected = viewModel::onSemesterSelected,
                            onSearchQueryChanged = viewModel::onVideosSearchQueryChanged,
                            onPlayLecture = viewModel::onOpenVideoLecture,
                            onResetFilters = viewModel::onResetAllFilters,
                        )
                    }

                    HomeTab.NOTICES -> {
                        NoticesScreen(
                            selectedCategory = uiState.noticesCategory,
                            searchQuery = uiState.noticesSearchQuery,
                            notices = uiState.filteredNotices,
                            onCategorySelected = viewModel::onNoticesCategorySelected,
                            onSearchQueryChanged = viewModel::onNoticesSearchQueryChanged,
                            onOpenNoticePdf = viewModel::onOpenNoticePdf,
                            onResetFilters = viewModel::onResetAllFilters,
                        )
                    }
                }
            }

            // Hovering Frosted-Glass Floating Island Bottom Navigation Bar
            FloatingIslandNavBar(
                activeTab = uiState.activeTab,
                onTabSelected = viewModel::onTabSelected,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 560.dp),
            )
        }
    }
}
