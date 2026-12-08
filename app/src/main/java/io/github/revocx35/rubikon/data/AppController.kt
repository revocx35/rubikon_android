package io.github.revocx35.rubikon.data

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import io.github.revocx35.rubikon.core.ApiClient
import io.github.revocx35.rubikon.core.ApiException
import io.github.revocx35.rubikon.core.Homework
import io.github.revocx35.rubikon.core.HomeworkOne
import io.github.revocx35.rubikon.core.Job
import io.github.revocx35.rubikon.core.JobDetail
import io.github.revocx35.rubikon.core.Ping
import io.github.revocx35.rubikon.core.Settings
import io.github.revocx35.rubikon.core.SettingsPatch
import io.github.revocx35.rubikon.core.Status
import io.github.revocx35.rubikon.core.parseServerUrl
import io.github.revocx35.rubikon.core.userMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job as CoroutineJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl

/**
 * App-level state, mirroring the web UI's tabs: the status line and job list on Jobs, the homework panels on
 * General, the settings page. Polling runs only while the app is in the foreground and the owner is signed in.
 */
class AppController(private val graph: AppGraph) {

    /** One job followed live: the row plus its event log, capped. */
    data class Live(val job: Job? = null, val detail: JobDetail? = null) {
        companion object {
            val EMPTY = Live()
        }
    }

    private var apiClient: ApiClient? = null
    private var base: HttpUrl? = null

    private val _probe = MutableStateFlow<Ping?>(null)
    val probe: StateFlow<Ping?> = _probe.asStateFlow()

    private val _status = MutableStateFlow<Status?>(null)
    val status: StateFlow<Status?> = _status.asStateFlow()

    private val _jobs = MutableStateFlow<List<Job>>(emptyList())
    val jobs: StateFlow<List<Job>> = _jobs.asStateFlow()

    private val _live = MutableStateFlow(Live.EMPTY)
    val live: StateFlow<Live> = _live.asStateFlow()

    private val _homework = MutableStateFlow<List<Homework>>(emptyList())
    val homework: StateFlow<List<Homework>> = _homework.asStateFlow()

    private val _settings = MutableStateFlow<Settings?>(null)
    val settings: StateFlow<Settings?> = _settings.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<ApiException?>(null)
    val error: StateFlow<ApiException?> = _error.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    private val _connectError = MutableStateFlow<String?>(null)
    val connectError: StateFlow<String?> = _connectError.asStateFlow()

    private val _connecting = MutableStateFlow(false)
    val connecting: StateFlow<Boolean> = _connecting.asStateFlow()

    val serverUrl: StateFlow<String?> get() = graph.prefs.serverUrl
    val twoPane: StateFlow<Boolean> get() = graph.prefs.twoPane
    val secureScreen: StateFlow<Boolean> get() = graph.prefs.secureScreen

    private var inflight: CoroutineJob? = null
    private var pollJob: CoroutineJob? = null
    private var liveJob: CoroutineJob? = null
    private var foreground = false
    private var tab: Tab = Tab.JOBS

    enum class Tab { JOBS, GENERAL, SETTINGS }

    /** Work that must outlive the screen that started it (sign-in, a job start, a save). */
    val appScope: CoroutineScope get() = graph.scope

    fun api(): ApiClient = apiClient ?: throw ApiException(0, ApiException.NETWORK, "No server is configured yet.")
    fun apiOrNull(): ApiClient? = apiClient
    fun host(): String? = base?.host
    fun baseUrl(): HttpUrl? = base

    init {
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                foreground = true
                syncPolling()
            }

            override fun onStop(owner: LifecycleOwner) {
                foreground = false
                syncPolling()
            }
        })
        val saved = graph.prefs.serverUrl.value?.let { parseServerUrl(it) }
        if (saved != null) {
            attach(saved, graph.api(saved))
            refresh()
        }
    }

    /* ------------------------------------------------------------ connecting */

    fun connect(target: HttpUrl, allowHttp: Boolean) {
        if (target.scheme == "http" && !allowHttp) {
            _connectError.value = "Plain HTTP is only allowed if you confirm it below."
            return
        }
        probeAndAttach(target, allowHttp)
    }

    private fun probeAndAttach(target: HttpUrl, allowHttp: Boolean) {
        _connecting.value = true
        _connectError.value = null
        graph.trust.serverHost = target.host
        graph.scope.launch {
            try {
                val result = ApiClient(graph.http, target).probe()
                val previous = graph.prefs.serverUrl.value
                if (previous != null && previous != target.toString()) graph.forgetServer()
                graph.prefs.setServer(target.toString(), allowHttp)
                attach(target, graph.api(target))
                _probe.value = result
                refreshNow()
            } catch (e: ApiException) {
                if (e.code == ApiException.AUTHENTIK) {
                    // A proxy answered: the address is right, the authentik sign-in is missing.
                    graph.prefs.setServer(target.toString(), allowHttp)
                    attach(target, graph.api(target))
                    _error.value = e
                } else {
                    _connectError.value = e.userMessage
                    if (graph.prefs.serverUrl.value == null) graph.trust.serverHost = null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _connectError.value = e.userMessage()
            } finally {
                _connecting.value = false
                syncPolling()
            }
        }
    }

    private fun attach(url: HttpUrl, client: ApiClient) {
        inflight?.cancel()
        pollJob?.cancel()
        stopLive()
        base = url
        apiClient = client
        graph.trust.serverHost = url.host
        client.onUnauthorized = { onSignedOut() }
        graph.authentik.onSignInRequired = { onSignedOut() }
        _error.value = null
        _status.value = null
        _jobs.value = emptyList()
        _homework.value = emptyList()
        _settings.value = null
        _live.value = Live.EMPTY
        _probe.value = null
    }

    private fun onSignedOut() {
        graph.cookies.clear()
        _status.value = null
        _settings.value = null
        stopLive()
        syncPolling()
    }

    /* ------------------------------------------------------------- refreshing */

    fun refresh(): CoroutineJob {
        inflight?.let { if (it.isActive) return it }
        val job = graph.scope.launch { refreshNow() }
        inflight = job
        return job
    }

    private suspend fun refreshNow() {
        val client = apiClient ?: return
        _loading.value = true
        try {
            if (_probe.value == null) _probe.value = client.probe()
            _status.value = client.status()
            _jobs.value = client.jobs(limit = 60).jobs
            when (tab) {
                Tab.GENERAL -> _homework.value = client.homework(limit = 150).homework
                Tab.SETTINGS -> if (_settings.value == null) _settings.value = client.settings()
                Tab.JOBS -> Unit
            }
            _error.value = null
            followActive(_status.value)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            if (e.status == 401) {
                onSignedOut()
                _error.value = null
            } else {
                _error.value = e
                if (e.code == ApiException.AUTHENTIK) _status.value = null
            }
        } catch (e: Exception) {
            _error.value = ApiException(0, ApiException.NETWORK, e.userMessage(), cause = e)
        } finally {
            _loading.value = false
            syncPolling()
        }
    }

    /** Switch tab; the tab decides which list is polled. */
    fun selectTab(next: Tab) {
        if (tab == next) return
        tab = next
        _error.value = null
        refresh()
        syncPolling()
    }

    fun clearError() {
        _error.value = null
    }

    fun clearNotice() {
        _notice.value = null
    }

    fun clearConnectError() {
        _connectError.value = null
    }

    private fun syncPolling() {
        val signedIn = _status.value != null
        if (signedIn && foreground) {
            if (pollJob?.isActive != true) {
                pollJob = graph.scope.launch {
                    while (isActive) {
                        delay(if (_live.value.job?.isRunning == true) 2_000 else 5_000)
                        if (_status.value == null) break
                        refreshNow()
                    }
                }
            }
        } else {
            pollJob?.cancel()
            pollJob = null
        }
        if (!foreground) stopLive()
    }

    /* -------------------------------------------------------------- live job */

    private fun followActive(status: Status?) {
        val id = status?.current_job
        if (id.isNullOrBlank()) {
            if (liveJob != null) {
                stopLive()
                _live.value = Live.EMPTY
            }
            return
        }
        if (_live.value.job?.id == id) return
        val job = _jobs.value.firstOrNull { it.id == id } ?: run {
            graph.scope.launch {
                runCatching { _jobs.value = (listOf(api().job(id).job) + _jobs.value).distinctBy { it.id } }
            }
            return
        }
        startLive(job)
    }

    private fun startLive(job: Job) {
        liveJob?.cancel()
        _live.value = Live(job)
        liveJob = graph.scope.launch {
            while (isActive) {
                try {
                    val detail = api().job(job.id)
                    _live.value = Live(detail.job, detail)
                    if (detail.job.isTerminal) {
                        withContext(Dispatchers.Main) { refresh() }
                        break
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    delay(2_500)
                    continue
                }
                delay(1_500)
            }
        }
    }

    private fun stopLive() {
        liveJob?.cancel()
        liveJob = null
    }

    /* --------------------------------------------------------------- actions */

    suspend fun createJob(url: String, label: String) {
        val res = api().createJob(url.trim(), label.trim())
        res.job?.let { startLive(it) }
        _notice.value = "Job queued."
        refresh()
    }

    suspend fun cancelJob(id: String) {
        api().cancelJob(id)
        _notice.value = "Cancelling…"
        refresh()
    }

    suspend fun openEdpuzzleLogin() {
        api().openBrowser("https://edpuzzle.com/login")
        _notice.value = "Edpuzzle login is open in the container's browser."
    }

    suspend fun selftest() {
        api().selftest()
        _notice.value = "Rehearsal run started."
        refresh()
    }

    /** Load the General list without waiting for the poll tick. */
    fun loadHomework() {
        graph.scope.launch {
            try {
                _homework.value = api().homework(limit = 150).homework
                _error.value = null
            } catch (e: ApiException) {
                _error.value = e
            }
        }
    }

    suspend fun homeworkOne(id: String): HomeworkOne = api().homeworkOne(id)

    private suspend fun updateHomework(block: suspend ApiClient.() -> HomeworkOne): Unit {
        val res = api().block()
        res.homework?.let { hw ->
            _homework.value = _homework.value.map { if (it.id == hw.id) hw else it }
            if (hw.state == "finished") refresh()
        }
    }

    suspend fun queue(id: String) = updateHomework { queueHomework(id) }
    suspend fun dequeue(id: String) = updateHomework { dequeueHomework(id) }
    suspend fun review(id: String) = updateHomework { reviewHomework(id) }
    suspend fun finish(id: String) = updateHomework { finishHomework(id) }
    suspend fun cancelHomework(id: String) = updateHomework { cancelHomework(id) }
    suspend fun reopenHomework(id: String) = updateHomework { reopenHomework(id) }
    suspend fun requestChanges(id: String, note: String) = updateHomework { requestChanges(id, note) }
    suspend fun uploadDraft(id: String) = updateHomework { uploadDraft(id) }

    suspend fun uploadFinished(id: String, filename: String, bytes: ByteArray): Unit =
        updateHomework { uploadFinished(id, filename, bytes) }

    suspend fun loadSettings() {
        _settings.value = api().settings()
    }

    suspend fun saveSettings(patch: SettingsPatch): Settings {
        val saved = api().saveSettings(patch)
        _settings.value = saved
        _notice.value = "Settings saved."
        return saved
    }

    suspend fun testSettings() {
        api().testSettings()
        _notice.value = "The model answered."
    }

    fun setTwoPane(on: Boolean) = graph.prefs.setTwoPane(on)

    fun setSecureScreen(on: Boolean) = graph.prefs.setSecureScreen(on)

    /** "Change server": forget the address and everything secret that belonged to it. */
    fun changeServer() {
        inflight?.cancel()
        graph.forgetServer()
        graph.prefs.setServer(null, false)
        apiClient = null
        base = null
        _probe.value = null
        _status.value = null
        _jobs.value = emptyList()
        _homework.value = emptyList()
        _settings.value = null
        _live.value = Live.EMPTY
        _error.value = null
        _connectError.value = null
        stopLive()
        syncPolling()
    }
}
