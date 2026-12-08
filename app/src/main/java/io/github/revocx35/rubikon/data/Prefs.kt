package io.github.revocx35.rubikon.data

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Non-secret app settings: the one server this phone talks to, the HTTP choice, certificates the owner chose to
 * trust for that host, the screenshot-protection switch and the layout preference. (The session cookie and the
 * authentik sign-in are secrets and live in [SecureCookieJar] / [KeystoreAuthentikStore].)
 *
 * The web UI keeps no client state at all, so the names here are this app's own; the file is `rubikon_prefs`.
 */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("rubikon_prefs", Context.MODE_PRIVATE)

    // Off by default since 1.0.6. Earlier builds stored `true`, so the switch carries a "set by hand" flag:
    // an unset install is forced off once, and from then on the owner's choice sticks.
    private val _secureScreen = MutableStateFlow(
        if (sp.getBoolean(KEY_SECURE_SCREEN_SET, false)) sp.getBoolean(KEY_SECURE_SCREEN, false) else false,
    )
    init {
        if (!sp.getBoolean(KEY_SECURE_SCREEN_SET, false)) {
            sp.edit().putBoolean(KEY_SECURE_SCREEN, false).putBoolean(KEY_SECURE_SCREEN_SET, true).apply()
        }
    }

    /** FLAG_SECURE: no screenshots, screen recording or previews in the app switcher. Off by default. */
    val secureScreen: StateFlow<Boolean> = _secureScreen.asStateFlow()

    private val _serverUrl = MutableStateFlow(sp.getString(KEY_SERVER_URL, null))
    val serverUrl: StateFlow<String?> = _serverUrl.asStateFlow()

    private val _allowHttp = MutableStateFlow(sp.getBoolean(KEY_ALLOW_HTTP, false))
    /** Plain HTTP was explicitly confirmed for this server (home network only, or a lab address). */
    val allowHttp: StateFlow<Boolean> = _allowHttp.asStateFlow()

    private val _twoPane = MutableStateFlow(sp.getBoolean(KEY_TWO_PANE, true))
    /** Prefer the list/detail split on a wide or unfolded screen (the owner may still want one column). */
    val twoPane: StateFlow<Boolean> = _twoPane.asStateFlow()

    fun setServer(url: String?, allowHttp: Boolean) {
        sp.edit().putString(KEY_SERVER_URL, url).putBoolean(KEY_ALLOW_HTTP, allowHttp).apply()
        _serverUrl.value = url
        _allowHttp.value = allowHttp
    }

    fun setSecureScreen(on: Boolean) {
        sp.edit().putBoolean(KEY_SECURE_SCREEN, on).putBoolean(KEY_SECURE_SCREEN_SET, true).apply()
        _secureScreen.value = on
    }

    fun setTwoPane(on: Boolean) {
        sp.edit().putBoolean(KEY_TWO_PANE, on).apply()
        _twoPane.value = on
    }

    /** DER-encoded certificates trusted (in addition to Android's) for [host]. */
    fun trustedCerts(host: String?): List<ByteArray> {
        if (host.isNullOrBlank()) return emptyList()
        return sp.getStringSet(certKey(host), emptySet()).orEmpty().mapNotNull { runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull() }
    }

    fun setTrustedCerts(host: String, certs: List<ByteArray>) {
        val edit = sp.edit()
        if (certs.isEmpty()) {
            edit.remove(certKey(host))
        } else {
            edit.putStringSet(certKey(host), certs.map { Base64.encodeToString(it, Base64.NO_WRAP) }.toSet())
        }
        edit.apply()
    }

    /** The hosts that have trusted certificates, for the account screen's list. */
    fun certHosts(): Set<String> = sp.all.keys.filter { it.startsWith(CERT_PREFIX) }.map { it.removePrefix(CERT_PREFIX) }.toSet()

    private fun certKey(host: String) = "$CERT_PREFIX$host"

    private companion object {
        const val KEY_SERVER_URL = "server_url"
        const val KEY_ALLOW_HTTP = "allow_http"
        const val KEY_SECURE_SCREEN = "secure_screen"
        const val KEY_SECURE_SCREEN_SET = "secure_screen_set"
        const val KEY_TWO_PANE = "two_pane"
        const val CERT_PREFIX = "certs:"
    }
}
