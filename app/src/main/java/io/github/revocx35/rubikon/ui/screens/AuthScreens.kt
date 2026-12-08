package io.github.revocx35.rubikon.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.revocx35.rubikon.core.ApiException
import io.github.revocx35.rubikon.core.AuthentikRequiredException
import io.github.revocx35.rubikon.core.isLocalHost
import io.github.revocx35.rubikon.core.parseServerUrl
import io.github.revocx35.rubikon.core.userMessage
import io.github.revocx35.rubikon.data.AppController
import io.github.revocx35.rubikon.data.AppGraph
import io.github.revocx35.rubikon.data.AuthentikSignIn
import io.github.revocx35.rubikon.data.LocalNetwork
import io.github.revocx35.rubikon.data.ServerTrust
import io.github.revocx35.rubikon.data.rememberLocalNetworkRequest
import io.github.revocx35.rubikon.ui.components.BrandMark
import io.github.revocx35.rubikon.ui.components.BtnStyle
import io.github.revocx35.rubikon.ui.components.Button
import io.github.revocx35.rubikon.ui.components.CheckRow
import io.github.revocx35.rubikon.ui.components.DialogCard
import io.github.revocx35.rubikon.ui.components.ErrorNote
import io.github.revocx35.rubikon.ui.components.Field
import io.github.revocx35.rubikon.ui.components.LinkButton
import io.github.revocx35.rubikon.ui.components.MutedText
import io.github.revocx35.rubikon.ui.components.Note
import io.github.revocx35.rubikon.ui.components.RubikonIcon
import io.github.revocx35.rubikon.ui.components.Spinner
import io.github.revocx35.rubikon.ui.theme.Rubikon
import io.github.revocx35.rubikon.ui.theme.RubikonIcons
import io.github.revocx35.rubikon.ui.theme.RubikonType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.HttpUrl
import java.security.cert.X509Certificate
import java.text.DateFormat
import java.util.Date

/** Where the proxy sent the request when [e] is "authentik sign-in needed". */
fun ApiException.authentikLocation(): HttpUrl? = (cause as? AuthentikRequiredException)?.location

/**
 * The frame every pre-dashboard screen uses: the mark, a title, a one-line explanation and a centred card on the
 * same radial washes the web UI has.
 */
@Composable
fun AuthShell(title: String, subtitle: String?, content: @Composable () -> Unit) {
    val c = Rubikon.colors
    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .background(
                Brush.radialGradient(
                    colors = listOf(c.brandA.copy(alpha = 0.10f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(180f, -120f),
                    radius = 1200f,
                ),
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(c.brandC.copy(alpha = 0.10f), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(900f, 2200f),
                    radius = 1400f,
                ),
            )
            .safeDrawingPadding(),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                BrandMark(size = 58.dp, corner = 15.dp)
                Text(title, style = RubikonType.base.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold), color = c.text)
                if (subtitle != null) MutedText(subtitle, style = RubikonType.base)
                Spacer(Modifier.height(2.dp))
                content()
            }
        }
    }
}

/** "Change server" footer used by the pre-dashboard screens. */
@Composable
fun AuthFooter(onChangeServer: () -> Unit, serverHost: String?) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (serverHost != null) MutedText(serverHost, style = RubikonType.tiny)
        LinkButton("Change server", onChangeServer, icon = RubikonIcons.server, color = Rubikon.colors.muted)
    }
}

/** "Sign in with authentik": the proxy in front of Rubikon wants an authentik session before anything answers. */
@Composable
fun AuthentikScreen(graph: AppGraph, location: HttpUrl?, onSignedIn: () -> Unit, onChangeServer: () -> Unit) {
    val c = Rubikon.colors
    val context = LocalContext.current
    val scope = graph.controller.appScope
    var clientId by rememberSaveable { mutableStateOf(graph.authentik.tokens()?.clientId ?: AuthentikSignIn.DEFAULT_CLIENT_ID) }
    var showClientId by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AuthShell("Sign in with authentik", graph.controller.host()) {
        Note("This server is protected by authentik. Sign in with your authentik account; Rubikon has no login of its own.", RubikonIcons.shield)
        if (showClientId) Field(clientId, { clientId = it.trim(); error = null }, "authentik client ID", enabled = !busy)
        ErrorNote(error)
        Button(
            if (busy) "Waiting for authentik…" else "Sign in with authentik",
            {
                val site = graph.controller.baseUrl() ?: return@Button
                busy = true
                error = null
                scope.launch {
                    try {
                        AuthentikSignIn.signIn(context, graph.authentik, graph.http, site, location, clientId)
                        onSignedIn()
                    } catch (e: CancellationException) {
                        if (!currentCoroutineContext().isActive) throw e
                    } catch (e: Exception) {
                        error = e.message ?: "authentik sign-in failed."
                    } finally {
                        busy = false
                    }
                }
            },
            style = BtnStyle.Primary,
            block = true,
            busy = busy,
        )
        if (busy) {
            LinkButton("Cancel", { AuthentikSignIn.cancel() }, style = RubikonType.small, color = c.muted)
        } else {
            LinkButton(if (showClientId) "Hide client ID" else "authentik client ID…", { showClientId = !showClientId }, style = RubikonType.small, color = c.muted)
        }
        AuthFooter(onChangeServer, graph.controller.host())
    }
}

/** The server did not answer (network, TLS, wrong address). */
@Composable
fun UnreachableScreen(
    ctrl: AppController,
    onChangeServer: () -> Unit,
    onReviewCertificate: (() -> Unit)?,
    onAllowLocalNetwork: (() -> Unit)?,
) {
    val error by ctrl.error.collectAsState()
    val loading by ctrl.loading.collectAsState()
    val message = error?.userMessage ?: "Cannot reach the server."
    AuthShell("Cannot reach the server", ctrl.host()) {
        ErrorNote(message)
        Button("Try again", { ctrl.refresh() }, style = BtnStyle.Primary, block = true, busy = loading)
        if (onAllowLocalNetwork != null) Button("Allow local network access", onAllowLocalNetwork, block = true, icon = RubikonIcons.lock)
        if (onReviewCertificate != null) Button("Review the certificate", onReviewCertificate, block = true, icon = RubikonIcons.shield)
        AuthFooter(onChangeServer, ctrl.host())
    }
}

/** Asks the owner to trust the certificate of their own server (first use), with its SHA-256 fingerprint. */
@Composable
fun CertificateDialog(host: String, cert: X509Certificate, onTrust: () -> Unit, onCancel: () -> Unit) {
    val c = Rubikon.colors
    DialogCard("Untrusted certificate", onCancel) {
        Text(
            "Android does not trust the certificate of $host. That is normal for a server using its own certificate " +
                "authority (for example Caddy's internal CA, or a self-signed certificate on a lab server).",
            style = RubikonType.small,
            color = c.text,
        )
        Column(Modifier.fillMaxWidth().background(c.panel2, RoundedCornerShape(8.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Issued to: ${ServerTrust.commonName(cert)}", style = RubikonType.tiny, color = c.text2)
            Text("Issued by: ${Regex("(?:^|,)CN=([^,]*)").find(cert.issuerX500Principal.name)?.groupValues?.get(1) ?: cert.issuerX500Principal.name}", style = RubikonType.tiny, color = c.text2)
            Text("Valid until: ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(cert.notAfter.time))}", style = RubikonType.tiny, color = c.text2)
            Text("SHA-256 fingerprint", style = RubikonType.tiny.copy(fontWeight = FontWeight.SemiBold), color = c.text2, modifier = Modifier.padding(top = 6.dp))
            Text(ServerTrust.sha256(cert), style = RubikonType.tiny.merge(RubikonType.mono), color = c.text2)
        }
        MutedText("Only trust it if the fingerprint matches your server. Trusted certificates are remembered for this host only.", style = RubikonType.tiny)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button("Trust this certificate", onTrust, style = BtnStyle.Primary)
            Button("Cancel", onCancel, style = BtnStyle.Ghost)
        }
    }
}

/**
 * Where is Rubikon? Probes `/api/ping` before saving the address, so a mistyped host never replaces a server that
 * works. Handles HTTP→HTTPS mistakes, untrusted certificates (trust on first use, or an imported CA) and makes
 * plain HTTP to a public address an explicit choice.
 */
@Composable
fun ServerScreen(graph: AppGraph) {
    val c = Rubikon.colors
    val ctrl = graph.controller
    val context = LocalContext.current
    var address by rememberSaveable { mutableStateOf("") }
    var allowHttp by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var reviewCert by remember { mutableStateOf<X509Certificate?>(null) }
    var pendingHost by remember { mutableStateOf<String?>(null) }
    val connecting by ctrl.connecting.collectAsState()
    val connectError by ctrl.connectError.collectAsState()
    val url = parseServerUrl(address)
    val insecure = url != null && !url.isHttps
    val publicHttp = url != null && !url.isHttps && !isLocalHost(url.host)

    fun connectNow(target: HttpUrl) {
        error = null
        pendingHost = target.host
        graph.trust.serverHost = target.host
        ctrl.connect(target, insecure)
    }

    LaunchedEffect(connecting, connectError) {
        if (!connecting && connectError != null) {
            error = connectError
            graph.trust.lastRejected?.takeIf { it.isNotEmpty() }?.let { reviewCert = it.last() }
            ctrl.clearConnectError()
        }
    }

    var pendingAsk by remember { mutableStateOf<HttpUrl?>(null) }
    val askLocalNetwork = rememberLocalNetworkRequest { granted ->
        val target = pendingAsk
        pendingAsk = null
        if (!granted) error = LocalNetwork.HELP
        else if (target != null) connectNow(target)
    }

    fun start(target: HttpUrl) {
        if (isLocalHost(target.host) && LocalNetwork.missing(context)) {
            pendingAsk = target
            askLocalNetwork()
            return
        }
        connectNow(target)
    }

    val importCa = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
        val cert = bytes?.let { ServerTrust.parseCertificate(it) }
        if (cert == null) {
            error = "That file is not a certificate (PEM or DER)."
        } else {
            graph.trust.add(cert)
            error = null
            url?.let { start(it) }
        }
    }

    AuthShell("Connect to your server", "The address of your Rubikon server — the same one you open in the browser.") {
        Field(
            address,
            { address = it.trim(); error = null },
            "Server address",
            placeholder = "https://rubikon.example.com",
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Go,
            onIme = { if (url != null && (!publicHttp || allowHttp)) start(url) },
        )
        if (address.isNotEmpty() && url == null) ErrorNote("Enter an address like rubikon.example.com, https://rubikon.example.com or http://192.168.1.50:8080.")
        if (insecure && !publicHttp) Note("This connection is not encrypted (HTTP). Only OK inside your own network.", RubikonIcons.warning)
        if (publicHttp) {
            Note("Plain HTTP to a public address: job data and the API token would travel unencrypted. Use the HTTPS address of your reverse proxy.", RubikonIcons.warning)
            CheckRow(allowHttp, { allowHttp = it }, "I understand — connect over HTTP anyway")
        }
        ErrorNote(error)
        Button("Connect", { url?.let { start(it) } }, style = BtnStyle.Primary, block = true, busy = connecting, enabled = url != null && (!publicHttp || allowHttp))
        LinkButton("Import a CA certificate…", { importCa.launch(arrayOf("*/*")) }, style = RubikonType.small, color = c.muted, icon = RubikonIcons.shield)
        if (connecting) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { Spinner(18.dp) }
        }
    }

    reviewCert?.let { cert ->
        CertificateDialog(pendingHost ?: "", cert, onTrust = {
            graph.trust.add(cert)
            reviewCert = null
            url?.let { start(it) }
        }, onCancel = {
            reviewCert = null
            error = "The server's certificate is not trusted."
        })
    }
}
