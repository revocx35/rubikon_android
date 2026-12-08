package io.github.revocx35.rubikon.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateException
import javax.net.ssl.SSLException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * An API failure. [message] is the server's own text, which is written for the user, so the UI can show it
 * unchanged.
 */
class ApiException(
    val status: Int,
    val code: String,
    override val message: String,
    cause: Throwable? = null,
) : IOException(message, cause) {
    val userMessage: String get() = message

    companion object {
        const val NETWORK = "network"
        const val TLS_UNTRUSTED = "tls_untrusted"
        const val TLS = "tls"
        const val REDIRECT = "redirect"
        /** The server sits behind authentik and the app has no valid authentik sign-in. */
        const val AUTHENTIK = "authentik"
        const val NOT_RUBIKON = "not_rubikon"
        const val UNAUTHORIZED = "unauthorized"
    }
}

/** UI text for any error thrown by the API layer. */
fun Throwable.userMessage(): String = (this as? ApiException)?.userMessage ?: "Something went wrong."

/** The server's origin as a browser would send it (`scheme://host[:port]`). */
fun HttpUrl.originString(): String {
    val defaultPort = HttpUrl.defaultPort(scheme)
    val host = if (host.contains(':')) "[$host]" else host
    return if (port == defaultPort) "$scheme://$host" else "$scheme://$host:$port"
}

/**
 * Normalizes what the owner typed as the server address into the site root URL, or null when it is not a
 * usable http(s) URL. A missing scheme means https.
 */
fun parseServerUrl(input: String): HttpUrl? {
    val raw = input.trim()
    if (raw.isEmpty() || raw.any { it.isWhitespace() }) return null
    val withScheme = if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(raw)) raw else "https://$raw"
    val url = withScheme.toHttpUrlOrNull() ?: return null
    if (url.username.isNotEmpty() || url.password.isNotEmpty()) return null
    return url.newBuilder().encodedPath("/").query(null).fragment(null).build()
}

/** Private / local addresses, where plain HTTP on a home network is an accepted setup. */
fun isLocalHost(host: String): Boolean {
    val h = host.lowercase().trim('[', ']')
    if (h == "localhost" || h.endsWith(".local") || h.endsWith(".lan") || h.endsWith(".home.arpa") || h.endsWith(".internal")) return true
    val v4 = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$").matchEntire(h)
    if (v4 != null) {
        val (a, b) = v4.destructured.let { it.component1().toInt() to it.component2().toInt() }
        return a == 10 || a == 127 || (a == 172 && b in 16..31) || (a == 192 && b == 168) || (a == 100 && b in 64..127) || (a == 169 && b == 254)
    }
    if (h.contains(':')) return h == "::1" || h.startsWith("fd") || h.startsWith("fc") || h.startsWith("fe80")
    return false
}

private val JSON_TYPE = "application/json".toMediaType()
private val OCTET_TYPE = "application/octet-stream".toMediaType()

suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation { runCatching { cancel() } }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (!cont.isCancelled) cont.resumeWithException(e)
        }

        override fun onResponse(call: Call, response: Response) {
            cont.resume(response) { _, _, _ -> response.close() }
        }
    })
}

/** Maps transport failures to user-facing [ApiException]s. */
fun mapTransportError(e: Throwable): ApiException = when {
    e is ApiException -> e
    e is AuthentikRequiredException -> ApiException(0, ApiException.AUTHENTIK, e.message ?: "Sign in with authentik.", cause = e)
    e.isUntrustedCertificate() -> ApiException(0, ApiException.TLS_UNTRUSTED, "The server's certificate is not trusted.", cause = e)
    e is SSLException -> ApiException(0, ApiException.TLS, "Secure connection failed.", cause = e)
    else -> ApiException(0, ApiException.NETWORK, "Cannot reach the server. Check your connection.", cause = e)
}

private fun Throwable.isUntrustedCertificate(): Boolean {
    var t: Throwable? = this
    while (t != null) {
        if (t is CertPathValidatorException || t is CertificateException || t is SSLPeerUnverifiedException) return true
        if (t is SSLHandshakeException && t.message?.contains("Trust anchor", ignoreCase = true) == true) return true
        t = t.cause
    }
    return false
}

/**
 * HTTP client for the Rubikon API: JSON bodies, the browser-equivalent `Origin` header, no redirect following
 * (a redirect means the address is wrong, or authentik wants a sign-in).
 */
class ApiClient(baseClient: OkHttpClient, val baseUrl: HttpUrl) {
    val origin: String = baseUrl.originString()

    /** Called on 401 for a request that needed the session. */
    @Volatile var onUnauthorized: (() -> Unit)? = null

    val http: OkHttpClient = baseClient.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .addInterceptor { chain ->
            val req = chain.request()
            if (req.url.scheme == baseUrl.scheme && req.url.host == baseUrl.host && req.url.port == baseUrl.port) {
                chain.proceed(req.newBuilder().header("Origin", origin).build())
            } else {
                chain.proceed(req)
            }
        }
        .build()

    fun url(path: String): HttpUrl = baseUrl.resolve(path) ?: throw IllegalArgumentException("bad path")

    /** Full URL for a server-relative path (`/api/…`), for image/document loads. */
    fun absolute(path: String): String = url(path).toString()

    private suspend fun exchange(method: String, path: String, jsonBody: String?): String = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url(path)).header("Accept", "application/json").header("Cache-Control", "no-store")
        if (method == "GET") {
            builder.get()
        } else {
            builder.method(method, (jsonBody ?: "{}").toRequestBody(JSON_TYPE))
        }
        val response = try {
            http.newCall(builder.build()).await()
        } catch (e: IOException) {
            throw mapTransportError(e)
        }
        response.use { res ->
            val text = try {
                res.body.string()
            } catch (e: IOException) {
                throw mapTransportError(e)
            }
            if (!res.isSuccessful) {
                if (res.isRedirect) {
                    throw ApiException(
                        res.code,
                        ApiException.REDIRECT,
                        "The server redirected the request. Use the address it names instead.",
                    )
                }
                val message = runCatching { ApiJson.decodeFromString(ApiErrorBody.serializer(), text).message }.getOrNull()
                if (res.code == 401) onUnauthorized?.invoke()
                throw ApiException(
                    res.code,
                    if (res.code == 401) ApiException.UNAUTHORIZED else "http_error",
                    message?.takeIf { it.isNotBlank() } ?: "Request failed (${res.code}).",
                )
            }
            text
        }
    }

    private suspend fun <T> decode(path: String, out: KSerializer<T>, text: String): T = try {
        ApiJson.decodeFromString(out, text.ifEmpty { "null" })
    } catch (e: Exception) {
        throw ApiException(200, ApiException.NOT_RUBIKON, "Unexpected response from /${path.trimStart('/')}. Is this a Rubikon server?", cause = e)
    }

    private suspend fun <T> request(method: String, path: String, jsonBody: String?, out: KSerializer<T>): T =
        decode(path, out, exchange(method, path, jsonBody))

    private suspend inline fun <reified T> get(path: String): T = request("GET", path, null, serializer<T>())

    @Suppress("UNCHECKED_CAST")
    private suspend inline fun <reified B : Any, reified T> send(method: String, path: String, body: B): T =
        request(method, path, ApiJson.encodeToString(serializer<B>() as KSerializer<Any>, body), serializer<T>())

    private suspend fun post(path: String) {
        exchange("POST", path, null)
    }

    /* ---------------------------------------------------------------- public */

    /** `GET /api/ping` — public, and the "is this really Rubikon" probe. */
    suspend fun ping(): Ping = get("/api/ping")

    /** `GET /api/ping` with the identity check the server screen needs before it saves an address. */
    suspend fun probe(): Ping {
        val p = ping()
        if (!p.isRubikon) throw ApiException(200, ApiException.NOT_RUBIKON, "That address answers, but it is not a Rubikon server.")
        return p
    }

    /* ---------------------------------------------------------------- status */

    suspend fun status(): Status = get("/api/status")

    /* ------------------------------------------------------------------ jobs */

    suspend fun jobs(limit: Int = 40): JobsResponse = get("/api/jobs?limit=$limit")

    suspend fun createJob(url: String, label: String = ""): JobResponse = send("POST", "/api/jobs", JobRequest(url, label))

    suspend fun job(id: String): JobDetail = get("/api/jobs/$id")

    suspend fun cancelJob(id: String): Ok = send("POST", "/api/jobs/$id/cancel", Ok())

    /* -------------------------------------------------------------- homework */

    suspend fun homework(limit: Int = 100): HomeworkResponse = get("/api/homework?limit=$limit")

    suspend fun homeworkOne(id: String): HomeworkOne = get("/api/homework/$id")

    suspend fun queueHomework(id: String): HomeworkOne = send("POST", "/api/homework/$id/queue", Ok())

    suspend fun dequeueHomework(id: String): HomeworkOne = send("POST", "/api/homework/$id/dequeue", Ok())

    suspend fun reviewHomework(id: String): HomeworkOne = send("POST", "/api/homework/$id/review", Ok())

    suspend fun finishHomework(id: String): HomeworkOne = send("POST", "/api/homework/$id/finish", Ok())

    suspend fun cancelHomework(id: String): HomeworkOne = send("POST", "/api/homework/$id/cancel", Ok())

    suspend fun reopenHomework(id: String): HomeworkOne = send("POST", "/api/homework/$id/reopen", Ok())

    suspend fun requestChanges(id: String, note: String): HomeworkOne =
        send("POST", "/api/homework/$id/request-changes", NoteRequest(note))

    suspend fun uploadDraft(id: String): HomeworkOne = send("POST", "/api/homework/$id/upload-draft", Ok())

    /** `POST /api/homework/:id/upload` — multipart; the server keeps the extension it knows. */
    suspend fun uploadFinished(id: String, filename: String, bytes: ByteArray): HomeworkOne = withContext(Dispatchers.IO) {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("file", filename, bytes.toRequestBody(OCTET_TYPE))
            .build()
        val req = Request.Builder().url(url("/api/homework/$id/upload")).post(body).header("Accept", "application/json").build()
        val response = try {
            http.newCall(req).await()
        } catch (e: IOException) {
            throw mapTransportError(e)
        }
        response.use { res ->
            val text = res.body.string()
            if (!res.isSuccessful) {
                val message = runCatching { ApiJson.decodeFromString(ApiErrorBody.serializer(), text).message }.getOrNull()
                if (res.code == 401) onUnauthorized?.invoke()
                throw ApiException(res.code, "http_error", message?.takeIf { it.isNotBlank() } ?: "Upload failed (${res.code}).")
            }
            decode("/api/homework/$id/upload", HomeworkOne.serializer(), text)
        }
    }

    /** A stored document (submission PDF or finished file) as bytes, for the system viewer. */
    suspend fun download(path: String): ByteArray = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url(path)).get().build()
        val response = try {
            http.newCall(req).await()
        } catch (e: IOException) {
            throw mapTransportError(e)
        }
        response.use { res ->
            if (!res.isSuccessful) throw ApiException(res.code, "http_error", "Could not download the file (${res.code}).")
            res.body.bytes()
        }
    }

    /* ------------------------------------------------------------- classroom */

    suspend fun classroom(days: Int = 14, pastDays: Int = 7, includeDone: Boolean = false): ClassroomOverview =
        get("/api/general/classroom?days=$days&past_days=$pastDays" + if (includeDone) "&include_done=true" else "")

    /* -------------------------------------------------------------- settings */

    suspend fun settings(): Settings = get("/api/settings")

    suspend fun saveSettings(patch: SettingsPatch): Settings = send("POST", "/api/settings", patch)

    suspend fun testSettings(): Ok = send("POST", "/api/settings/test", Ok())

    /* --------------------------------------------------------------- browser */

    suspend fun openBrowser(url: String): Ok = send("POST", "/api/browser/open", BrowserOpenRequest(url))

    suspend fun selftest(): Ok = send("POST", "/api/selftest", Ok())
}
