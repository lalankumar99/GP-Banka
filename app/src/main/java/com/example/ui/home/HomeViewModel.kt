package com.example.ui.home

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogSyncRepository
import com.example.model.Branch
import com.example.model.GPBankaSampleData
import com.example.model.HomeTab
import com.example.model.NotesCategory
import com.example.model.NoticeCategory
import com.example.model.NoticeItem
import com.example.model.PdfDocumentRequest
import com.example.model.Semester
import com.example.model.StudyMaterial
import com.example.model.VideoLecture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class GPBankaUiState(
    val activeTab: HomeTab = HomeTab.HOME,
    val isDarkTheme: Boolean = true,

    // Shared Branch & Semester filters across Home, Notes & Videos
    val selectedBranch: Branch = Branch.ALL,
    val selectedSemester: Semester? = null,

    // Screen-specific search & tab states
    val homeSearchQuery: String = "",
    val notesCategory: NotesCategory = NotesCategory.STUDY_NOTES,
    val notesSearchQuery: String = "",
    val videosSearchQuery: String = "",
    val noticesCategory: NoticeCategory? = null,
    val noticesSearchQuery: String = "",

    // Full-screen in-app viewer destinations
    val activePdfDocument: PdfDocumentRequest? = null,
    val activeVideoLecture: VideoLecture? = null,

    // Firestore-ready datasets
    val allStudyMaterials: List<StudyMaterial> = GPBankaSampleData.studyMaterials,
    val allVideoLectures: List<VideoLecture> = GPBankaSampleData.videoLectures,
    val allNotices: List<NoticeItem> = GPBankaSampleData.notices,
) {
    val pinnedNotice: NoticeItem
        get() = allNotices.firstOrNull { it.isPinned } ?: allNotices.first()

    /**
     * Home Screen displays ONLY PDF Study Notes & PYQs (never videos).
     */
    val homeRecentNotes: List<StudyMaterial>
        get() {
            val q = homeSearchQuery.trim()
            return allStudyMaterials
                .filter { item ->
                    val matchesBranch = selectedBranch == Branch.ALL ||
                        item.branch == selectedBranch ||
                        item.branch == Branch.ALL
                    val matchesSem = selectedSemester == null || item.semester == selectedSemester
                    val matchesQuery = q.isEmpty() ||
                        item.title.contains(q, ignoreCase = true) ||
                        item.subjectCode.contains(q, ignoreCase = true) ||
                        item.subtitle.contains(q, ignoreCase = true) ||
                        item.branch.displayName.contains(q, ignoreCase = true)
                    matchesBranch && matchesSem && matchesQuery
                }
                .sortedByDescending { it.timestampMillis }
        }

    val filteredNotes: List<StudyMaterial>
        get() {
            val q = notesSearchQuery.trim()
            return allStudyMaterials
                .filter { item ->
                    val matchesCat = item.category == notesCategory
                    val matchesBranch = selectedBranch == Branch.ALL ||
                        item.branch == selectedBranch ||
                        item.branch == Branch.ALL
                    val matchesSem = selectedSemester == null || item.semester == selectedSemester
                    val matchesQuery = q.isEmpty() ||
                        item.title.contains(q, ignoreCase = true) ||
                        item.subjectCode.contains(q, ignoreCase = true) ||
                        item.subtitle.contains(q, ignoreCase = true) ||
                        item.branch.displayName.contains(q, ignoreCase = true)
                    matchesCat && matchesBranch && matchesSem && matchesQuery
                }
                .sortedByDescending { it.timestampMillis }
        }

    val filteredVideos: List<VideoLecture>
        get() {
            val q = videosSearchQuery.trim()
            return allVideoLectures
                .filter { lecture ->
                    val matchesBranch = selectedBranch == Branch.ALL ||
                        lecture.branch == selectedBranch ||
                        lecture.branch == Branch.ALL
                    val matchesSem = selectedSemester == null || lecture.semester == selectedSemester
                    val matchesQuery = q.isEmpty() ||
                        lecture.title.contains(q, ignoreCase = true) ||
                        lecture.subjectCode.contains(q, ignoreCase = true) ||
                        lecture.topicTag.contains(q, ignoreCase = true) ||
                        lecture.instructor.contains(q, ignoreCase = true) ||
                        lecture.branch.displayName.contains(q, ignoreCase = true)
                    matchesBranch && matchesSem && matchesQuery
                }
                .sortedByDescending { it.timestampMillis }
        }

    val filteredNotices: List<NoticeItem>
        get() {
            val q = noticesSearchQuery.trim()
            return allNotices
                .filter { notice ->
                    val matchesCat = noticesCategory == null || notice.category == noticesCategory
                    val matchesQuery = q.isEmpty() ||
                        notice.title.contains(q, ignoreCase = true) ||
                        notice.summary.contains(q, ignoreCase = true) ||
                        notice.referenceNumber.contains(q, ignoreCase = true)
                    matchesCat && matchesQuery
                }
                .sortedWith(compareByDescending<NoticeItem> { it.isPinned }.thenByDescending { it.timestampMillis })
        }

    fun upNextFor(current: VideoLecture): List<VideoLecture> {
        val sameBranch = allVideoLectures.filter { it.id != current.id && it.branch == current.branch }
        val others = allVideoLectures.filter { it.id != current.id && it.branch != current.branch }
        return (sameBranch + others).take(6)
    }
}

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GPBankaUiState())
    val uiState: StateFlow<GPBankaUiState> = _uiState.asStateFlow()

    private var hasSyncedCatalog = false

    fun syncRemoteCatalog(context: Context) {
        if (hasSyncedCatalog) return
        hasSyncedCatalog = true
        val appContext = context.applicationContext
        viewModelScope.launch {
            val snapshot = CatalogSyncRepository.loadMergedCatalog(appContext)
            _uiState.update { state ->
                state.copy(
                    allStudyMaterials = snapshot.studyMaterials,
                    allVideoLectures = snapshot.videoLectures,
                    allNotices = snapshot.notices,
                )
            }
        }
    }

    fun onTabSelected(tab: HomeTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun onToggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun onBranchSelected(branch: Branch) {
        _uiState.update { it.copy(selectedBranch = branch) }
    }

    fun onSemesterSelected(semester: Semester) {
        _uiState.update { state ->
            val nextSemester = if (state.selectedSemester == semester) null else semester
            state.copy(selectedSemester = nextSemester)
        }
    }

    fun onHomeSearchQueryChanged(query: String) {
        _uiState.update { it.copy(homeSearchQuery = query) }
    }

    fun onNotesCategorySelected(category: NotesCategory) {
        _uiState.update { it.copy(notesCategory = category) }
    }

    fun onOpenNotesWithCategory(category: NotesCategory) {
        _uiState.update {
            it.copy(
                activeTab = HomeTab.NOTES,
                notesCategory = category,
            )
        }
    }

    fun onNotesSearchQueryChanged(query: String) {
        _uiState.update { it.copy(notesSearchQuery = query) }
    }

    fun onVideosSearchQueryChanged(query: String) {
        _uiState.update { it.copy(videosSearchQuery = query) }
    }

    fun onNoticesCategorySelected(category: NoticeCategory?) {
        _uiState.update { it.copy(noticesCategory = category) }
    }

    fun onNoticesSearchQueryChanged(query: String) {
        _uiState.update { it.copy(noticesSearchQuery = query) }
    }

    fun onOpenPdfMaterial(material: StudyMaterial) {
        _uiState.update {
            it.copy(
                activePdfDocument = PdfDocumentRequest(
                    title = material.title,
                    subtitle = "${material.subjectCode} • ${material.branch.displayName} • ${material.semester.label}",
                    url = material.pdfUrl,
                ),
            )
        }
    }

    fun onOpenNoticePdf(notice: NoticeItem) {
        if (notice.attachmentPdfUrl.isBlank()) return
        _uiState.update {
            it.copy(
                activePdfDocument = PdfDocumentRequest(
                    title = notice.title,
                    subtitle = "${notice.referenceNumber} • ${notice.dateBadge}",
                    url = notice.attachmentPdfUrl,
                ),
            )
        }
    }

    fun onClosePdfViewer() {
        _uiState.update { it.copy(activePdfDocument = null) }
    }

    fun onOpenVideoLecture(lecture: VideoLecture) {
        _uiState.update { it.copy(activeVideoLecture = lecture) }
    }

    fun onCloseVideoPlayer() {
        _uiState.update { it.copy(activeVideoLecture = null) }
    }

    fun onResetAllFilters() {
        _uiState.update {
            it.copy(
                selectedBranch = Branch.ALL,
                selectedSemester = null,
                homeSearchQuery = "",
                notesSearchQuery = "",
                videosSearchQuery = "",
                noticesCategory = null,
                noticesSearchQuery = "",
            )
        }
    }
}
