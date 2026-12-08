package io.github.revocx35.rubikon.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.revocx35.rubikon.core.ApiException
import io.github.revocx35.rubikon.data.AppGraph
import io.github.revocx35.rubikon.data.LocalNetwork
import io.github.revocx35.rubikon.data.rememberLocalNetworkRequest
import io.github.revocx35.rubikon.ui.components.LoadingScreen
import io.github.revocx35.rubikon.ui.screens.AuthentikScreen
import io.github.revocx35.rubikon.ui.screens.CertificateDialog
import io.github.revocx35.rubikon.ui.screens.ServerScreen
import io.github.revocx35.rubikon.ui.screens.UnreachableScreen
import io.github.revocx35.rubikon.ui.screens.authentikLocation

/**
 * Which screen the owner belongs on: server address → authentik sign-in → the shell. An authentik wall and an
 * unreachable server get their own screens so the reason is never a generic error.
 */
@Composable
fun AppRoot(graph: AppGraph) {
    val ctrl = graph.controller
    val context = LocalContext.current
    val serverUrl by ctrl.serverUrl.collectAsState()
    val status by ctrl.status.collectAsState()
    val error by ctrl.error.collectAsState()
    val loading by ctrl.loading.collectAsState()
    var reviewCert by remember { mutableStateOf<java.security.cert.X509Certificate?>(null) }
    var localNetworkMissing by remember { mutableStateOf(LocalNetwork.missing(context)) }
    val askLocalNetwork = rememberLocalNetworkRequest { granted ->
        localNetworkMissing = !granted
        if (granted) ctrl.refresh()
    }

    // Self-heal: a known server with nothing in flight must not sit on the spinner forever.
    LaunchedEffect(serverUrl, status, loading, error) {
        if (serverUrl != null && status == null && !loading && error == null) ctrl.refresh()
    }

    when {
        serverUrl == null -> ServerScreen(graph)

        status != null -> MainShell(graph, status!!)

        error?.code == ApiException.AUTHENTIK -> AuthentikScreen(
            graph,
            error?.authentikLocation(),
            onSignedIn = { ctrl.refresh() },
            onChangeServer = { ctrl.changeServer() },
        )

        error != null -> UnreachableScreen(
            ctrl,
            onChangeServer = { ctrl.changeServer() },
            onReviewCertificate = if (error?.code == ApiException.TLS_UNTRUSTED && graph.trust.lastRejected != null) {
                { reviewCert = graph.trust.lastRejected?.lastOrNull() }
            } else {
                null
            },
            onAllowLocalNetwork = if (localNetworkMissing && error?.code == ApiException.NETWORK) askLocalNetwork else null,
        )

        else -> LoadingScreen()
    }

    val cert = reviewCert
    if (cert != null) {
        CertificateDialog(ctrl.host() ?: "", cert, onTrust = {
            graph.trust.add(cert)
            reviewCert = null
            ctrl.refresh()
        }, onCancel = { reviewCert = null })
    }
}
