package io.github.revocx35.rubikon.data

import android.content.Context
import android.os.Build
import io.github.revocx35.rubikon.BuildConfig
import io.github.revocx35.rubikon.core.ApiClient
import io.github.revocx35.rubikon.core.Authentik
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * App-wide singletons (created once in [io.github.revocx35.rubikon.RubikonApp]): settings, TLS trust, the one
 * session cookie jar, the authentik sign-in, the HTTP client and the controller.
 *
 * One server per phone, so there is one cookie jar and one authentik sign-in — changing the server clears both.
 */
class AppGraph(val context: Context) {
    val prefs = Prefs(context)
    val trust = ServerTrust(prefs)

    /** Background work must never take the app down; log and move on. */
    val errors = CoroutineExceptionHandler { _, e ->
        android.util.Log.w("rubikon", "background failure", e)
    }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + errors)

    private val userAgent = "rubikon-android/${BuildConfig.VERSION_NAME} (Android ${Build.VERSION.RELEASE}; ${Build.MANUFACTURER} ${Build.MODEL})"

    /** authentik's own endpoints: system trust, no server interceptors, no cookie jar. */
    val authentikHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    val cookies = SecureCookieJar(context)
    val authentik = Authentik(KeystoreAuthentikStore(context), authentikHttp)

    /** Everything that talks to the server: scoped TLS trust, the encrypted cookie jar, authentik tokens. */
    val http: OkHttpClient = OkHttpClient.Builder()
        .sslSocketFactory(trust.socketFactory, trust)
        .cookieJar(cookies)
        .addInterceptor(authentik.interceptor)
        .addNetworkInterceptor(authentik.networkInterceptor)
        .addNetworkInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build()) }
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    fun api(baseUrl: HttpUrl): ApiClient = ApiClient(http, baseUrl)

    /**
     * Forgets everything secret that belonged to the previous server: the session cookie and the authentik
     * sign-in. Trusted certificates stay (they are per host, and the owner may come back).
     */
    fun forgetServer() {
        cookies.clear()
        scope.launch(Dispatchers.IO) { runCatching { authentik.signOut() } }
        trust.serverHost = null
    }

    val controller = AppController(this)
}
