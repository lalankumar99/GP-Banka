package com.example.data

import android.content.Context
import com.example.model.Branch
import com.example.model.GPBankaSampleData
import com.example.model.NotesCategory
import com.example.model.NoticeCategory
import com.example.model.NoticeItem
import com.example.model.StudyMaterial
import com.example.model.VideoLecture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Merged catalog snapshot combining curated GP Banka content and any remotely published items.
 */
data class CatalogSnapshot(
    val studyMaterials: List<StudyMaterial>,
    val videoLectures: List<VideoLecture>,
    val notices: List<NoticeItem>,
)

/**
 * Live remote catalog synchronizer for GP Banka.
 *
 * To publish new PDFs, YouTube video lectures, and campus notices from the standalone
 * `web-admin/index.html` portal without rebuilding the APK:
 * 1. Open `web-admin/index.html` (or deploy the `web-admin` folder on Netlify Drop / GitHub Pages).
 * 2. Publish your `catalog.json` to a public HTTPS URL (GitHub Gist Raw, GitHub Pages, or Firebase RTDB `.json`).
 * 3. Paste that HTTPS URL into [REMOTE_CATALOG_URL] below.
 */
object CatalogSyncRepository {

    /**
     * Public HTTPS JSON feed URL hosted on the user's Netlify admin portal.
     */
    const val REMOTE_CATALOG_URL: String = "https://creative-tarsier-dc0d90.netlify.app/catalog.json"

    private const val CACHE_FILE_NAME = "gpbanka_remote_catalog.json"

    suspend fun loadMergedCatalog(context: Context): CatalogSnapshot = withContext(Dispatchers.IO) {
        val cacheFile = File(context.filesDir, CACHE_FILE_NAME)
        val fetchedPrimary = if (REMOTE_CATALOG_URL.startsWith("https://", ignoreCase = true)) {
            fetchRemoteJson(REMOTE_CATALOG_URL)
        } else {
            null
        }

        // If catalog.json points to a live dynamic feed (e.g. GitHub Gist Raw or Firebase RTDB .json), follow it
        val resolvedFreshJson = fetchedPrimary?.let { primaryText ->
            val liveFeedUrl = runCatching {
                JSONObject(primaryText).optString("liveFeedUrl", "").trim()
            }.getOrDefault("")
            if (liveFeedUrl.startsWith("https://", ignoreCase = true)) {
                fetchRemoteJson(liveFeedUrl) ?: primaryText
            } else {
                primaryText
            }
        }?.also { fresh ->
            runCatching { cacheFile.writeText(fresh, Charsets.UTF_8) }
        }

        val remoteJson = resolvedFreshJson
            ?: runCatching { if (cacheFile.exists()) cacheFile.readText(Charsets.UTF_8) else null }.getOrNull()

        if (remoteJson.isNullOrBlank()) {
            return@withContext CatalogSnapshot(
                studyMaterials = GPBankaSampleData.studyMaterials,
                videoLectures = GPBankaSampleData.videoLectures,
                notices = GPBankaSampleData.notices,
            )
        }

        parseAndMergeCatalog(remoteJson)
    }

    private fun fetchRemoteJson(urlString: String): String? {
        return runCatching {
            val separator = if (urlString.contains("?")) "&" else "?"
            val cacheBustedUrl = "${urlString}${separator}t=${System.currentTimeMillis()}"
            val conn = (URL(cacheBustedUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                requestMethod = "GET"
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache, no-store")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val trimmed = body.trim()
                    if (trimmed.startsWith("{")) trimmed else null
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    internal fun parseAndMergeCatalog(jsonText: String): CatalogSnapshot {
        val root = runCatching { JSONObject(jsonText) }.getOrNull()
            ?: return CatalogSnapshot(
                studyMaterials = GPBankaSampleData.studyMaterials,
                videoLectures = GPBankaSampleData.videoLectures,
                notices = GPBankaSampleData.notices,
            )

        val remoteNotes = parseStudyMaterials(root.optJSONArray("study_materials"))
        val remoteVideos = parseVideoLectures(root.optJSONArray("video_lectures"))
        val remoteNotices = parseNotices(root.optJSONArray("notices"))

        val mergedNotes = (remoteNotes + GPBankaSampleData.studyMaterials).distinctBy { it.id }
        val mergedVideos = (remoteVideos + GPBankaSampleData.videoLectures).distinctBy { it.id }
        val mergedNotices = (remoteNotices + GPBankaSampleData.notices).distinctBy { it.id }

        return CatalogSnapshot(
            studyMaterials = mergedNotes,
            videoLectures = mergedVideos,
            notices = mergedNotices,
        )
    }

    private fun parseStudyMaterials(array: JSONArray?): List<StudyMaterial> {
        if (array == null) return emptyList()
        val result = ArrayList<StudyMaterial>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            val pdfUrl = obj.optString("pdfUrl").trim()
            if (id.isEmpty() || title.isEmpty() || !pdfUrl.startsWith("https://", ignoreCase = true)) {
                continue
            }
            result.add(
                StudyMaterial(
                    id = id,
                    title = title,
                    subjectCode = obj.optString("subjectCode", "GPB-PDF").trim(),
                    subtitle = obj.optString("subtitle", "Uploaded study document").trim(),
                    branchCode = obj.optString("branchCode", Branch.ALL.code).trim(),
                    semesterNumber = obj.optInt("semesterNumber", 1).coerceIn(1, 6),
                    categoryCode = obj.optString("categoryCode", NotesCategory.STUDY_NOTES.code).trim(),
                    pdfUrl = pdfUrl,
                    departmentLabel = obj.optString("departmentLabel", "GP Banka").trim(),
                    metaDetail = obj.optString("metaDetail", "PDF Document").trim(),
                    updatedLabel = obj.optString("updatedLabel", "New").trim(),
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                ),
            )
        }
        return result
    }

    private fun parseVideoLectures(array: JSONArray?): List<VideoLecture> {
        if (array == null) return emptyList()
        val result = ArrayList<VideoLecture>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            val videoId = extractYouTubeId(obj.optString("youtubeVideoId").trim())
            if (id.isEmpty() || title.isEmpty() || videoId.isNullOrBlank()) {
                continue
            }
            result.add(
                VideoLecture(
                    id = id,
                    title = title,
                    subjectCode = obj.optString("subjectCode", "GPB-VID").trim(),
                    description = obj.optString("description", "Polytechnic engineering lecture").trim(),
                    instructor = obj.optString("instructor", "GP Banka Faculty").trim(),
                    branchCode = obj.optString("branchCode", Branch.ALL.code).trim(),
                    semesterNumber = obj.optInt("semesterNumber", 1).coerceIn(1, 6),
                    youtubeVideoId = videoId,
                    durationLabel = obj.optString("durationLabel", "15:00").trim(),
                    topicTag = obj.optString("topicTag", "Lecture").trim(),
                    updatedLabel = obj.optString("updatedLabel", "New").trim(),
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                ),
            )
        }
        return result
    }

    private fun parseNotices(array: JSONArray?): List<NoticeItem> {
        if (array == null) return emptyList()
        val result = ArrayList<NoticeItem>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val title = obj.optString("title").trim()
            if (id.isEmpty() || title.isEmpty()) continue
            val pdfUrl = obj.optString("attachmentPdfUrl", "").trim()
            result.add(
                NoticeItem(
                    id = id,
                    title = title,
                    summary = obj.optString("summary", title).trim(),
                    fullDetails = obj.optString("fullDetails", obj.optString("summary", title)).trim(),
                    categoryCode = obj.optString("categoryCode", NoticeCategory.SBTE.code).trim(),
                    dateBadge = obj.optString("dateBadge", "Today").trim(),
                    referenceNumber = obj.optString("referenceNumber", "GPB/NOTICE").trim(),
                    isPinned = obj.optBoolean("isPinned", false),
                    attachmentPdfUrl = if (pdfUrl.startsWith("https://", ignoreCase = true)) pdfUrl else "",
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                ),
            )
        }
        return result
    }

    internal fun extractYouTubeId(input: String): String? {
        if (input.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) return input
        val patterns = listOf(
            Regex("""(?:v=|/)([a-zA-Z0-9_-]{11})(?:[?&/]|$)"""),
            Regex("""youtu\.be/([a-zA-Z0-9_-]{11})"""),
            Regex("""shorts/([a-zA-Z0-9_-]{11})"""),
        )
        for (regex in patterns) {
            val match = regex.find(input)?.groupValues?.getOrNull(1)
            if (!match.isNullOrBlank()) return match
        }
        return null
    }
}
