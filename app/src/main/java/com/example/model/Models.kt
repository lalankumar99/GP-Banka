package com.example.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BranchAllAccent
import com.example.ui.theme.BranchCivilAccent
import com.example.ui.theme.BranchCseAccent
import com.example.ui.theme.BranchElectricalAccent
import com.example.ui.theme.BranchElectronicsAccent
import com.example.ui.theme.BranchMechanicalAccent
import com.example.ui.theme.ElectricRoyalIndigo
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.RosePulse
import com.example.ui.theme.WarmAmberGold

/**
 * Engineering diploma branches offered at Government Polytechnic Banka (SBTE Bihar).
 * Stored via [code] in Firestore documents for clean querying and forward compatibility.
 */
enum class Branch(
    val code: String,
    val displayName: String,
    val shortCode: String,
    val accentColor: Color,
) {
    ALL(
        code = "ALL",
        displayName = "All",
        shortCode = "ALL",
        accentColor = BranchAllAccent,
    ),
    ELECTRICAL(
        code = "EE",
        displayName = "Electrical",
        shortCode = "EE",
        accentColor = BranchElectricalAccent,
    ),
    CIVIL(
        code = "CE",
        displayName = "Civil",
        shortCode = "CE",
        accentColor = BranchCivilAccent,
    ),
    MECHANICAL(
        code = "ME",
        displayName = "Mechanical",
        shortCode = "ME",
        accentColor = BranchMechanicalAccent,
    ),
    ELECTRONICS(
        code = "ECE",
        displayName = "Electronics",
        shortCode = "ECE",
        accentColor = BranchElectronicsAccent,
    ),
    CSE(
        code = "CSE",
        displayName = "CSE",
        shortCode = "CSE",
        accentColor = BranchCseAccent,
    );

    companion object {
        fun fromCode(code: String): Branch =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ALL
    }
}

/**
 * Diploma academic semesters (Sem 1 through Sem 6) per SBTE Bihar curriculum.
 */
enum class Semester(
    val number: Int,
    val label: String,
    val romanNumeral: String,
) {
    SEM_1(1, "Sem 1", "I"),
    SEM_2(2, "Sem 2", "II"),
    SEM_3(3, "Sem 3", "III"),
    SEM_4(4, "Sem 4", "IV"),
    SEM_5(5, "Sem 5", "V"),
    SEM_6(6, "Sem 6", "VI");

    companion object {
        fun fromNumber(number: Int): Semester =
            entries.firstOrNull { it.number == number } ?: SEM_1
    }
}

/**
 * Segmented PDF resource categories inside NotesScreen.
 */
enum class NotesCategory(val code: String, val displayTitle: String) {
    STUDY_NOTES("STUDY_NOTES", "Study Notes"),
    PYQ_PAPERS("PYQ_PAPERS", "PYQ Papers"),
    SBTE_SYLLABUS("SBTE_SYLLABUS", "SBTE Syllabus");

    companion object {
        fun fromCode(code: String): NotesCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: STUDY_NOTES
    }
}

/**
 * Notice board filter categories for official SBTE & GP Banka announcements.
 */
enum class NoticeCategory(
    val code: String,
    val displayTitle: String,
    val badgeColor: Color,
) {
    EXAM("EXAM", "Exam", RosePulse),
    SBTE("SBTE", "SBTE", ElectricRoyalIndigo),
    ACADEMIC("ACADEMIC", "Academic", LuminousCyan),
    CAMPUS("CAMPUS", "Campus", EmeraldLive);

    companion object {
        fun fromCode(code: String): NoticeCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SBTE
    }
}

/**
 * 4 primary tabs of the Floating Island Bottom Navigation Bar.
 */
enum class HomeTab(val routeKey: String, val label: String) {
    HOME("home", "Home"),
    NOTES("notes", "Notes"),
    VIDEOS("videos", "Videos"),
    NOTICES("notices", "Notices"),
}

/**
 * Firestore-ready document schema for `study_materials/{materialId}`.
 * Loads PDF notes, PYQs, and syllabi exclusively via external public URLs / Google Drive links.
 * Default values allow seamless Firestore `toObject(StudyMaterial::class.java)` mapping.
 */
@Immutable
data class StudyMaterial(
    val id: String = "",
    val title: String = "",
    val subjectCode: String = "",
    val subtitle: String = "",
    val branchCode: String = Branch.ALL.code,
    val semesterNumber: Int = Semester.SEM_1.number,
    val categoryCode: String = NotesCategory.STUDY_NOTES.code,
    val pdfUrl: String = "",
    val departmentLabel: String = "",
    val metaDetail: String = "",
    val updatedLabel: String = "",
    val timestampMillis: Long = 0L,
) {
    val branch: Branch
        get() = Branch.fromCode(branchCode)

    val semester: Semester
        get() = Semester.fromNumber(semesterNumber)

    val category: NotesCategory
        get() = NotesCategory.fromCode(categoryCode)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "subjectCode" to subjectCode,
        "subtitle" to subtitle,
        "branchCode" to branchCode,
        "semesterNumber" to semesterNumber,
        "categoryCode" to categoryCode,
        "pdfUrl" to pdfUrl,
        "departmentLabel" to departmentLabel,
        "metaDetail" to metaDetail,
        "updatedLabel" to updatedLabel,
        "timestampMillis" to timestampMillis,
    )
}

/**
 * Firestore-ready document schema for `video_lectures/{lectureId}`.
 * Uses external YouTube video IDs rendered inside our white-label in-app Compose player.
 */
@Immutable
data class VideoLecture(
    val id: String = "",
    val title: String = "",
    val subjectCode: String = "",
    val description: String = "",
    val instructor: String = "",
    val branchCode: String = Branch.ALL.code,
    val semesterNumber: Int = Semester.SEM_1.number,
    val youtubeVideoId: String = "",
    val durationLabel: String = "",
    val topicTag: String = "",
    val updatedLabel: String = "",
    val timestampMillis: Long = 0L,
) {
    val branch: Branch
        get() = Branch.fromCode(branchCode)

    val semester: Semester
        get() = Semester.fromNumber(semesterNumber)

    val thumbnailUrl: String
        get() = "https://img.youtube.com/vi/$youtubeVideoId/hqdefault.jpg"

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "subjectCode" to subjectCode,
        "description" to description,
        "instructor" to instructor,
        "branchCode" to branchCode,
        "semesterNumber" to semesterNumber,
        "youtubeVideoId" to youtubeVideoId,
        "durationLabel" to durationLabel,
        "topicTag" to topicTag,
        "updatedLabel" to updatedLabel,
        "timestampMillis" to timestampMillis,
    )
}

/**
 * Firestore-ready document schema for `campus_notices/{noticeId}`.
 */
@Immutable
data class NoticeItem(
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val fullDetails: String = "",
    val categoryCode: String = NoticeCategory.SBTE.code,
    val dateBadge: String = "",
    val referenceNumber: String = "",
    val isPinned: Boolean = false,
    val attachmentPdfUrl: String = "",
    val timestampMillis: Long = 0L,
) {
    val category: NoticeCategory
        get() = NoticeCategory.fromCode(categoryCode)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "summary" to summary,
        "fullDetails" to fullDetails,
        "categoryCode" to categoryCode,
        "dateBadge" to dateBadge,
        "referenceNumber" to referenceNumber,
        "isPinned" to isPinned,
        "attachmentPdfUrl" to attachmentPdfUrl,
        "timestampMillis" to timestampMillis,
    )
}

/**
 * Wrapper passed to the Universal In-App PDF Viewer so both StudyMaterial items and Notice circulars
 * open seamlessly inside the same isolated reader screen.
 */
@Immutable
data class PdfDocumentRequest(
    val title: String,
    val subtitle: String,
    val url: String,
)

/**
 * Authentic, curated catalog for Government Polytechnic Banka (SBTE Bihar) using ONLY real,
 * publicly accessible PDF documents (AICTE, SBTE Bihar, BharatSkills, NCERT, Open Textbooks)
 * and real Indian Polytechnic / Engineering YouTube lecture IDs (Neso Academy & NPTEL IIT).
 */
object GPBankaSampleData {

    val studyMaterials: List<StudyMaterial> = listOf(
        // --- STUDY NOTES ---
        StudyMaterial(
            id = "note_ee_sem3_circuits",
            title = "Electrical Circuit Analysis & Network Theorems",
            subjectCode = "EE-2020301",
            subtitle = "DC/AC network theorems, nodal & mesh equations, and transient circuit analysis",
            branchCode = Branch.ELECTRICAL.code,
            semesterNumber = 3,
            categoryCode = NotesCategory.STUDY_NOTES.code,
            pdfUrl = "https://open.umn.edu/opentextbooks/download.aspx?fileformat=pdf&bookid=544",
            departmentLabel = "Electrical Dept.",
            metaDetail = "Complete Textbook PDF",
            updatedLabel = "Updated 2h ago",
            timestampMillis = 1765350000000L,
        ),
        StudyMaterial(
            id = "note_ece_sem3_digital",
            title = "Digital Logic & Computer Architecture Notes",
            subjectCode = "EC-2021302",
            subtitle = "Boolean algebra, combinational logic gates, flip-flops, and sequential design",
            branchCode = Branch.ELECTRONICS.code,
            semesterNumber = 3,
            categoryCode = NotesCategory.STUDY_NOTES.code,
            pdfUrl = "https://open.umn.edu/opentextbooks/download.aspx?fileformat=pdf&bookid=621",
            departmentLabel = "Electronics Dept.",
            metaDetail = "Open Textbook PDF",
            updatedLabel = "Updated 5h ago",
            timestampMillis = 1765339200000L,
        ),
        StudyMaterial(
            id = "note_me_sem2_workshop",
            title = "Mechanical Workshop & Manufacturing Trade Theory",
            subjectCode = "ME-2025202",
            subtitle = "Precision measuring instruments, fitting operations, welding, and heat treatment",
            branchCode = Branch.MECHANICAL.code,
            semesterNumber = 2,
            categoryCode = NotesCategory.STUDY_NOTES.code,
            pdfUrl = "https://www.bharatskills.gov.in/pdf/Fitter%20(Trade%20Theory).pdf",
            departmentLabel = "Mechanical Dept.",
            metaDetail = "BharatSkills Official PDF",
            updatedLabel = "Updated 1d ago",
            timestampMillis = 1765267200000L,
        ),
        StudyMaterial(
            id = "note_all_sem1_physics",
            title = "Applied Physics — Physical World, Units & Measurements",
            subjectCode = "BS-2001102",
            subtitle = "SI units, dimensional analysis, error estimation, and fundamental physical laws",
            branchCode = Branch.ALL.code,
            semesterNumber = 1,
            categoryCode = NotesCategory.STUDY_NOTES.code,
            pdfUrl = "https://ncert.nic.in/textbook/pdf/keph101.pdf",
            departmentLabel = "Basic Science",
            metaDetail = "NCERT Official Chapter",
            updatedLabel = "Updated 1d ago",
            timestampMillis = 1765252800000L,
        ),
        StudyMaterial(
            id = "note_me_sem1_nsqf",
            title = "Mechanical Engineering 1st Year Theory Compendium",
            subjectCode = "ME-2025104",
            subtitle = "Workshop safety, engineering materials, fasteners, and machine tool basics",
            branchCode = Branch.MECHANICAL.code,
            semesterNumber = 1,
            categoryCode = NotesCategory.STUDY_NOTES.code,
            pdfUrl = "https://www.bharatskills.gov.in/pdf/Fitter%20-%201st%20Year%20-%20TT%20(NSQF%202022).pdf",
            departmentLabel = "Mechanical Dept.",
            metaDetail = "NSQF 2022 Edition",
            updatedLabel = "Updated 2d ago",
            timestampMillis = 1765180800000L,
        ),
        StudyMaterial(
            id = "note_all_sem1_maths",
            title = "Basic Engineering Mathematics — Number Systems & Proofs",
            subjectCode = "BS-2001101",
            subtitle = "Foundational algebra, real numbers, exponents, and engineering computation drills",
            branchCode = Branch.ALL.code,
            semesterNumber = 1,
            categoryCode = NotesCategory.STUDY_NOTES.code,
            pdfUrl = "https://ncert.nic.in/textbook/pdf/jemh101.pdf",
            departmentLabel = "Basic Science",
            metaDetail = "NCERT Reference PDF",
            updatedLabel = "Updated 3d ago",
            timestampMillis = 1765094400000L,
        ),
        StudyMaterial(
            id = "note_me_sem3_practical",
            title = "Mechanical Practical & Workshop Lab Manual (Vol. 1)",
            subjectCode = "ME-2025306",
            subtitle = "Step-by-step job cards, machining tolerances, and workshop viva procedures",
            branchCode = Branch.MECHANICAL.code,
            semesterNumber = 3,
            categoryCode = NotesCategory.STUDY_NOTES.code,
            pdfUrl = "https://www.bharatskills.gov.in/pdf/Fitter%20(Trade%20Practical)%20-%20(Volume%20-%201).pdf",
            departmentLabel = "Mechanical Dept.",
            metaDetail = "Lab Manual Vol. 1",
            updatedLabel = "Updated 4d ago",
            timestampMillis = 1765008000000L,
        ),

        // --- PYQ PAPERS ---
        StudyMaterial(
            id = "pyq_ee_sem3_sample_set1",
            title = "Electrical & Electronics Technical Question Paper — Set 1",
            subjectCode = "EE-PYQ-301",
            subtitle = "Objective & descriptive technical examination paper with standard marking distribution",
            branchCode = Branch.ELECTRICAL.code,
            semesterNumber = 3,
            categoryCode = NotesCategory.PYQ_PAPERS.code,
            pdfUrl = "https://www.bharatskills.gov.in/pdf/ETI/Sample_Question_Paper_Set_1.pdf",
            departmentLabel = "Exam Archive",
            metaDetail = "Govt. Question Bank",
            updatedLabel = "Updated 6h ago",
            timestampMillis = 1765335600000L,
        ),
        StudyMaterial(
            id = "pyq_all_sem4_exam_pattern",
            title = "AICTE & SBTE Model Question Paper & Bloom's Blueprint",
            subjectCode = "SBTE-EXAM-401",
            subtitle = "Official outcome-based question paper structure, sample rubrics, and exam reforms",
            branchCode = Branch.ALL.code,
            semesterNumber = 4,
            categoryCode = NotesCategory.PYQ_PAPERS.code,
            pdfUrl = "https://www.aicte-india.org/sites/default/files/Examination_Reform_Policy.pdf",
            departmentLabel = "SBTE Exam Cell",
            metaDetail = "AICTE Official Policy",
            updatedLabel = "Updated 2d ago",
            timestampMillis = 1765166400000L,
        ),
        StudyMaterial(
            id = "pyq_cse_sem5_sample_set",
            title = "Computer & Electronics Technical Exam Practice Paper",
            subjectCode = "CS-PYQ-502",
            subtitle = "Technical diploma competency test paper for core electronics and computing fundamentals",
            branchCode = Branch.CSE.code,
            semesterNumber = 5,
            categoryCode = NotesCategory.PYQ_PAPERS.code,
            pdfUrl = "https://www.bharatskills.gov.in/pdf/ETI/Sample_Question_Paper_Set_1.pdf",
            departmentLabel = "CSE Faculty",
            metaDetail = "Solved Practice Set",
            updatedLabel = "Updated 4d ago",
            timestampMillis = 1764993600000L,
        ),

        // --- SBTE SYLLABUS ---
        StudyMaterial(
            id = "syl_ce_me_ee_core",
            title = "Engineering Core Curriculum — Civil, Electrical & Mechanical",
            subjectCode = "AICTE-CUR-V1",
            subtitle = "Complete semester-wise credit matrix, unit syllabi, and lab course outcomes",
            branchCode = Branch.CIVIL.code,
            semesterNumber = 3,
            categoryCode = NotesCategory.SBTE_SYLLABUS.code,
            pdfUrl = "https://www.aicte-india.org/sites/default/files/Model_Curriculum/UG-1/ug-vol1.pdf",
            departmentLabel = "AICTE / SBTE",
            metaDetail = "Official Volume 1",
            updatedLabel = "Updated 1d ago",
            timestampMillis = 1765260000000L,
        ),
        StudyMaterial(
            id = "syl_cse_ece_core",
            title = "CSE & Electronics Engineering Curriculum & Lab Syllabus",
            subjectCode = "AICTE-CUR-V2",
            subtitle = "Detailed credit breakdown for Programming, Digital Systems, Microprocessors & Networks",
            branchCode = Branch.CSE.code,
            semesterNumber = 3,
            categoryCode = NotesCategory.SBTE_SYLLABUS.code,
            pdfUrl = "https://www.aicte-india.org/sites/default/files/Model_Curriculum/UG-2/ug-vol2.pdf",
            departmentLabel = "AICTE / SBTE",
            metaDetail = "Official Volume 2",
            updatedLabel = "Updated 2d ago",
            timestampMillis = 1765173600000L,
        ),
        StudyMaterial(
            id = "syl_all_sem1_induction",
            title = "AICTE Mandatory 3-Week Polytechnic Student Induction Syllabus",
            subjectCode = "SBTE-IND-101",
            subtitle = "Official orientation guidelines, proficiency modules, and campus activity schedule",
            branchCode = Branch.ALL.code,
            semesterNumber = 1,
            categoryCode = NotesCategory.SBTE_SYLLABUS.code,
            pdfUrl = "https://www.aicte-india.org/sites/default/files/Detailed%20Guide%20on%20Student%20Induction%20program.pdf",
            departmentLabel = "Academic Cell",
            metaDetail = "Official AICTE Guide",
            updatedLabel = "Updated 5d ago",
            timestampMillis = 1764907200000L,
        ),
    )

    val videoLectures: List<VideoLecture> = listOf(
        VideoLecture(
            id = "vid_ee_network_intro",
            title = "Introduction to Network Theorems & Linearity",
            subjectCode = "EE-2020301",
            description = "Foundational overview of bilateral linear networks, active vs passive elements, and why network theorems simplify complex polytechnic circuit analysis.",
            instructor = "Neso Academy",
            branchCode = Branch.ELECTRICAL.code,
            semesterNumber = 3,
            youtubeVideoId = "uyE_UhLwIXc",
            durationLabel = "12:48",
            topicTag = "Network Theory",
            updatedLabel = "Sem 3 Core",
            timestampMillis = 1765350000000L,
        ),
        VideoLecture(
            id = "vid_ee_thevenin",
            title = "Thevenin's Theorem — Equivalent Voltage & Impedance",
            subjectCode = "EE-2020301",
            description = "Step-by-step solved numericals calculating Thevenin open-circuit voltage (Vth) and equivalent resistance/impedance (Rth / Zth) for SBTE semester exams.",
            instructor = "Neso Academy",
            branchCode = Branch.ELECTRICAL.code,
            semesterNumber = 3,
            youtubeVideoId = "XyfII-KnSBs",
            durationLabel = "16:22",
            topicTag = "Network Theory",
            updatedLabel = "Most Watched",
            timestampMillis = 1765342800000L,
        ),
        VideoLecture(
            id = "vid_ee_superposition",
            title = "Superposition Theorem — Multi-Source Circuit Solving",
            subjectCode = "EE-2020301",
            description = "Learn how to deactivate independent voltage and current sources one at a time and sum branch responses accurately.",
            instructor = "Neso Academy",
            branchCode = Branch.ELECTRICAL.code,
            semesterNumber = 3,
            youtubeVideoId = "-BrJzoQ538I",
            durationLabel = "14:05",
            topicTag = "Network Theory",
            updatedLabel = "Exam Favorite",
            timestampMillis = 1765335600000L,
        ),
        VideoLecture(
            id = "vid_ee_norton",
            title = "Norton's Theorem & Source Transformation",
            subjectCode = "EE-2020301",
            description = "Compute Norton short-circuit current (IN) and Norton resistance (RN), and convert directly between Thevenin and Norton equivalents.",
            instructor = "Neso Academy",
            branchCode = Branch.ELECTRICAL.code,
            semesterNumber = 3,
            youtubeVideoId = "RkSN_JxBGt0",
            durationLabel = "13:18",
            topicTag = "Network Theory",
            updatedLabel = "Sem 3 Core",
            timestampMillis = 1765328400000L,
        ),
        VideoLecture(
            id = "vid_ee_dc_motor",
            title = "DC Motor Working Principle, Torque & Commutation",
            subjectCode = "EE-2020402",
            description = "Visual breakdown of Fleming's Left-Hand Rule, split-ring commutator action, back EMF, and torque generation in industrial DC machines.",
            instructor = "Electrical Engineering Hub",
            branchCode = Branch.ELECTRICAL.code,
            semesterNumber = 4,
            youtubeVideoId = "8R1vKZ3ObEA",
            durationLabel = "18:40",
            topicTag = "DC Machines",
            updatedLabel = "Sem 4 Core",
            timestampMillis = 1765321200000L,
        ),
        VideoLecture(
            id = "vid_ee_kcl",
            title = "Kirchhoff's Current Law (KCL) & Nodal Analysis",
            subjectCode = "EE-2001105",
            description = "Master charge conservation at electrical junctions and solve multi-node resistive networks quickly.",
            instructor = "Neso Academy",
            branchCode = Branch.ELECTRICAL.code,
            semesterNumber = 1,
            youtubeVideoId = "EDsQlUDj4vA",
            durationLabel = "11:32",
            topicTag = "Basic Electrical",
            updatedLabel = "Sem 1 Core",
            timestampMillis = 1765314000000L,
        ),
        VideoLecture(
            id = "vid_ee_kvl",
            title = "Kirchhoff's Voltage Law (KVL) & Loop Equations",
            subjectCode = "EE-2001105",
            description = "Clear sign conventions for voltage rises and drops around closed loops with practical circuit examples.",
            instructor = "Neso Academy",
            branchCode = Branch.ELECTRICAL.code,
            semesterNumber = 1,
            youtubeVideoId = "uIRPhiEB3Z4",
            durationLabel = "12:15",
            topicTag = "Basic Electrical",
            updatedLabel = "Sem 1 Core",
            timestampMillis = 1765306800000L,
        ),
        VideoLecture(
            id = "vid_ce_mechanics",
            title = "Engineering Mechanics — Force Systems & Equilibrium",
            subjectCode = "CE-2015201",
            description = "IIT Kanpur NPTEL lecture covering vector mechanics, free-body diagrams, resolution of forces, and static equilibrium conditions.",
            instructor = "Prof. Manoj Harbola • NPTEL",
            branchCode = Branch.CIVIL.code,
            semesterNumber = 2,
            youtubeVideoId = "TnWBAnkCDuc",
            durationLabel = "48:15",
            topicTag = "Engg. Mechanics",
            updatedLabel = "NPTEL IIT",
            timestampMillis = 1765299600000L,
        ),
        VideoLecture(
            id = "vid_me_thermodynamics",
            title = "Engineering Thermodynamics — Fundamental Concepts",
            subjectCode = "ME-2025302",
            description = "IIT Kharagpur NPTEL lecture introducing thermodynamic systems, macroscopic properties, Zeroth Law, and state equilibrium.",
            instructor = "Prof. S. K. Som • NPTEL",
            branchCode = Branch.MECHANICAL.code,
            semesterNumber = 3,
            youtubeVideoId = "Yrlh7Xdt_tc",
            durationLabel = "52:40",
            topicTag = "Thermodynamics",
            updatedLabel = "NPTEL IIT",
            timestampMillis = 1765292400000L,
        ),
        VideoLecture(
            id = "vid_ece_signals",
            title = "Digital Electronics — Analog vs Digital Signals",
            subjectCode = "EC-2021302",
            description = "Core foundations of electronic signals, discrete time levels, noise immunity, and why digital systems power modern instrumentation.",
            instructor = "Neso Academy",
            branchCode = Branch.ELECTRONICS.code,
            semesterNumber = 3,
            youtubeVideoId = "M0mx8S05v60",
            durationLabel = "09:44",
            topicTag = "Digital Electronics",
            updatedLabel = "Sem 3 Core",
            timestampMillis = 1765285200000L,
        ),
        VideoLecture(
            id = "vid_ece_logic_gates",
            title = "Logic Gates (Part 1) — AND, OR, NOT & Truth Tables",
            subjectCode = "EC-2021302",
            description = "Complete walkthrough of basic logic gate symbols, Boolean expressions, switching circuits, and timing waveforms.",
            instructor = "Neso Academy",
            branchCode = Branch.ELECTRONICS.code,
            semesterNumber = 3,
            youtubeVideoId = "kt8d3CYWGH4",
            durationLabel = "15:10",
            topicTag = "Digital Electronics",
            updatedLabel = "High Yield",
            timestampMillis = 1765278000000L,
        ),
        VideoLecture(
            id = "vid_cse_c_prog",
            title = "C Programming — Core Features & First C Program",
            subjectCode = "CS-2018204",
            description = "Understand C compiler workflow, header files, main() function structure, printf formatting, and modular procedural design.",
            instructor = "Neso Academy",
            branchCode = Branch.CSE.code,
            semesterNumber = 2,
            youtubeVideoId = "rLf3jnHxSmU",
            durationLabel = "14:26",
            topicTag = "C Programming",
            updatedLabel = "Sem 2 Core",
            timestampMillis = 1765270800000L,
        ),
        VideoLecture(
            id = "vid_all_physics",
            title = "Applied Engineering Physics — Waves & Foundations",
            subjectCode = "BS-2001102",
            description = "NPTEL IIT lecture series covering core physical principles, wave optics, and mathematical modeling for first-year diploma students.",
            instructor = "NPTEL IIT Faculty",
            branchCode = Branch.ALL.code,
            semesterNumber = 1,
            youtubeVideoId = "fIVlzKB4bBQ",
            durationLabel = "44:10",
            topicTag = "Applied Physics",
            updatedLabel = "Common Sem 1",
            timestampMillis = 1765263600000L,
        ),
    )

    val notices: List<NoticeItem> = listOf(
        NoticeItem(
            id = "notice_sbte_exam_conduct",
            title = "SBTE Bihar Official Examination Rules & Code of Conduct",
            summary = "Mandatory examination hall regulations and unfair-means guidelines issued by SBTE Bihar for all upcoming Odd & Even Semester exams.",
            fullDetails = "All students of Government Polytechnic Banka appearing in SBTE Bihar Semester Examinations are directed to carry their original College ID Card and signed SBTE Admit Card. Electronic gadgets, programmable calculators, and smartwatches are strictly prohibited inside exam halls as per SBTE S-DAC regulations. Open the attached official SBTE circular PDF for complete instructions.",
            categoryCode = NoticeCategory.EXAM.code,
            dateBadge = "10 Dec",
            referenceNumber = "SBTE/EXAM/2026/418",
            isPinned = true,
            attachmentPdfUrl = "https://sbte.bihar.gov.in/uploads/S-DAC-Scales-of-Punishment-for-use-of-unfairmeans.pdf",
            timestampMillis = 1765353600000L,
        ),
        NoticeItem(
            id = "notice_sbte_reform_policy",
            title = "Updated Outcome-Based Assessment & Question Paper Pattern",
            summary = "Revised internal sessional weightage, continuous lab evaluation rubrics, and Bloom's taxonomy exam structure for Diploma branches.",
            fullDetails = "In alignment with AICTE Technical Education Examination Reform Guidelines, sessional evaluations across Electrical, Civil, Mechanical, Electronics, and CSE branches incorporate structured lab performance, mid-term class tests, and analytical problem-solving items. Students can review the full official assessment handbook in the attached PDF.",
            categoryCode = NoticeCategory.SBTE.code,
            dateBadge = "08 Dec",
            referenceNumber = "GPB/SBTE/2026/204",
            isPinned = false,
            attachmentPdfUrl = "https://www.aicte-india.org/sites/default/files/Examination_Reform_Policy.pdf",
            timestampMillis = 1765180800000L,
        ),
        NoticeItem(
            id = "notice_academic_induction",
            title = "First-Year Induction Program & Lab Orientation Schedule",
            summary = "Mandatory orientation workshops, departmental lab tours, and proficiency sessions for newly admitted Sem 1 diploma batches.",
            fullDetails = "All newly enrolled First Semester students at Government Polytechnic Banka are requested to report to the Main Seminar Hall at 10:00 AM for the 3-week Student Induction Program. Attendance is recorded for departmental workshop safety clearance and library smart-card issuance.",
            categoryCode = NoticeCategory.ACADEMIC.code,
            dateBadge = "05 Dec",
            referenceNumber = "GPB/ACAD/2026/156",
            isPinned = false,
            attachmentPdfUrl = "https://www.aicte-india.org/sites/default/files/Detailed%20Guide%20on%20Student%20Induction%20program.pdf",
            timestampMillis = 1764921600000L,
        ),
        NoticeItem(
            id = "notice_campus_workshop_viva",
            title = "Departmental Sessional Lab Viva & Project File Verification",
            summary = "Submission deadline for certified Practical Manuals and Engineering Drawing sheets across all five branches.",
            fullDetails = "Heads of Department (Electrical, Civil, Mechanical, Electronics, and CSE) have scheduled internal practical examinations and viva-voce sessions for Sem 3 and Sem 5 students. Ensure all experiment observation tables are signed by respective lab instructors before Friday 4:00 PM.",
            categoryCode = NoticeCategory.CAMPUS.code,
            dateBadge = "02 Dec",
            referenceNumber = "GPB/CAMPUS/2026/119",
            isPinned = false,
            attachmentPdfUrl = "https://www.aicte-india.org/sites/default/files/Model_Curriculum/UG-1/ug-vol1.pdf",
            timestampMillis = 1764662400000L,
        ),
    )
}
