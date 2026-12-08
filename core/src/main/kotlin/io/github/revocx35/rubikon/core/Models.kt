package io.github.revocx35.rubikon.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * The Rubikon API contract, field for field from `app/api.py` (`job_summary`, `homework.view`, `get_settings`,
 * `classroom_overview`). Timestamps are unix seconds, possibly fractional; counters are integers.
 */

/** Lenient on purpose: the server may grow fields, and old builds must keep working. */
val ApiJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
    coerceInputValues = true
}

/** `{"ok": true}` for the endpoints that answer nothing else. */
@Serializable
data class Ok(val ok: Boolean = true)

/** `GET /api/ping` — public and cheap; also the "is this really Rubikon" probe. */
@Serializable
data class Ping(val ok: Boolean = true, val app: String = "") {
    val isRubikon: Boolean get() = app == "rubikon"
}

/** `GET /api/status` — the dashboard's one call. */
@Serializable
data class Status(
    val ok: Boolean = true,
    val busy: Boolean = false,
    val current_job: String? = null,
    val current_message: String? = null,
    val queued: Int = 0,
    val running: Int = 0,
    val model: String = "",
    val provider: String = "",
    val model_configured: Boolean = false,
    val max_minutes: Int = 45,
    val extension_version: String = "",
    val uptime_seconds: Long = 0,
    val classroom_configured: Boolean = false,
    val homework: HomeworkCounts = HomeworkCounts(),
)

@Serializable
data class HomeworkCounts(
    val discovered: Int = 0,
    val queued: Int = 0,
    val submitted: Int = 0,
    val ready: Int = 0,
    val finished: Int = 0,
)

/** One job, as `job_summary` builds it. */
@Serializable
data class Job(
    @SerialName("job_id") val id: String,
    val url: String = "",
    val label: String = "",
    val state: String = "",
    val message: String = "",
    val progress: String = "",
    val source: String = "",
    val created_at: Double? = null,
    val started_at: Double? = null,
    val finished_at: Double? = null,
    val screenshot: String = "",
) {
    val isRunning: Boolean get() = state == "running" || state == "starting" || state == "queued"
    val isTerminal: Boolean get() = state in TERMINAL
    val title: String get() = label.ifBlank { url.substringAfterLast('/').ifBlank { url } }

    private companion object {
        val TERMINAL = setOf("succeeded", "failed", "cancelled")
    }
}

@Serializable
data class JobEvent(val at: Double? = null, val level: String = "", val message: String = "")

/** `GET /api/jobs/:id` — the job, its event log and whether the one browser is busy. */
@Serializable
data class JobDetail(
    val job: Job,
    val events: List<JobEvent> = emptyList(),
    val busy: Boolean = false,
    val current_job: String? = null,
)

@Serializable
data class JobsResponse(val jobs: List<Job> = emptyList())

@Serializable
data class JobResponse(val job: Job? = null)

/** One finding of the model review. */
@Serializable
data class Problem(val where: String = "", val issue: String = "", val fix: String = "")

@Serializable
data class Review(val notes: String = "", val problems: List<Problem> = emptyList())

@Serializable
data class HomeworkEvent(val at: Double? = null, val level: String = "", val message: String = "")

/** One homework entry, as `homework.view` builds it. */
@Serializable
data class Homework(
    @SerialName("homework_id") val id: String,
    val title: String = "",
    val subject: String = "",
    val course: String = "",
    val course_id: String = "",
    val coursework_id: String = "",
    val page_url: String = "",
    val due_at: String = "",
    val instructions: String = "",
    val submission: String = "",
    val sources: List<String> = emptyList(),
    val state: String = "",
    val verdict: String = "",
    val review: Review? = null,
    val review_score: Int? = null,
    val revision: Int = 0,
    val max_revisions: Int = 0,
    val user_note: String = "",
    val has_pdf: Boolean = false,
    val submission_pages: Int = 0,
    val submission_url: String = "",
    val finished_file: String = "",
    val draft_at: Double? = null,
    val finished_url: String = "",
    val created_at: Double? = null,
    val updated_at: Double? = null,
    val finished_at: Double? = null,
    val events: List<HomeworkEvent> = emptyList(),
) {
    val hasFinished: Boolean get() = has_pdf || finished_file.isNotEmpty()
    val canQueue: Boolean get() = state == "discovered"
    val canDequeue: Boolean get() = state == "queued"
    val canReview: Boolean get() = state == "revise" || state == "submitted"
    val canChange: Boolean get() = state in CHANGEABLE
    val canFinish: Boolean get() = (state == "ready" || state == "uploaded") && hasFinished
    val canDraft: Boolean get() = has_pdf && coursework_id.isNotEmpty() && state != "cancelled"
    val canCancel: Boolean get() = state != "finished" && state != "cancelled"
    val canReopen: Boolean get() = state == "cancelled"

    private companion object {
        val CHANGEABLE = setOf("submitted", "reviewing", "revise", "ready", "uploaded", "revision_requested")
    }
}

@Serializable
data class HomeworkResponse(val homework: List<Homework> = emptyList())

@Serializable
data class HomeworkOne(val homework: Homework? = null)

/** `GET /api/settings` — secrets only ever arrive masked. */
@Serializable
data class Settings(
    val llm_provider: String = "openai",
    val llm_base_url: String = "",
    val llm_model: String = "",
    val llm_api_key_set: Boolean = false,
    val llm_api_key_masked: String = "",
    val max_tokens: Int = 700,
    val max_minutes: Int = 45,
    val review_max_tokens: Int = 900,
    val review_min_score: Int = 78,
    val max_revisions: Int = 6,
    val telerouter_url: String = "",
    val telerouter_token_set: Boolean = false,
    val telerouter_token_masked: String = "",
    val telerouter_ca: String = "",
    val telerouter_ca_sha256: String = "",
    val model_configured: Boolean = false,
    val api_token: String = "",
    val mcp_url: String = "",
    val extension_version: String = "",
)

/** `POST /api/settings` — every field optional; `null` means "not sent" (`explicitNulls = false`). */
@Serializable
data class SettingsPatch(
    val llm_provider: String? = null,
    val llm_base_url: String? = null,
    val llm_model: String? = null,
    val llm_api_key: String? = null,
    val max_tokens: Int? = null,
    val max_minutes: Int? = null,
    val review_max_tokens: Int? = null,
    val review_min_score: Int? = null,
    val max_revisions: Int? = null,
    val telerouter_url: String? = null,
    val telerouter_token: String? = null,
)

/** One Classroom page as telerouter returns it (page text, not item arrays). */
@Serializable
data class ClassroomPage(val title: String = "", val url: String = "", val text: String = "", val view: String = "")

/** `GET /api/general/classroom`. */
@Serializable
data class ClassroomOverview(
    val ok: Boolean = false,
    val error: String = "",
    val code: String = "",
    val configured: Boolean = false,
    val account: String = "",
    val note: String = "",
    val pages: List<ClassroomPage> = emptyList(),
)

@Serializable
data class JobRequest(val url: String, val label: String = "")

@Serializable
data class NoteRequest(val note: String)

@Serializable
data class BrowserOpenRequest(val url: String = "https://edpuzzle.com/login")

/** The error body Rubikon sends (`{"detail": "…"}`; older routes use `{"error": "…"}`). */
@Serializable
data class ApiErrorBody(
    @SerialName("detail") val detail: String = "",
    @SerialName("error") val error: String = "",
) {
    val message: String get() = detail.ifBlank { error }
}
