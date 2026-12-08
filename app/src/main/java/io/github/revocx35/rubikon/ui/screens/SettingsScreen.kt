package io.github.revocx35.rubikon.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.revocx35.rubikon.core.SettingsPatch
import io.github.revocx35.rubikon.core.userMessage
import io.github.revocx35.rubikon.data.AppController
import io.github.revocx35.rubikon.ui.components.BtnStyle
import io.github.revocx35.rubikon.ui.components.Button
import io.github.revocx35.rubikon.ui.components.Divider
import io.github.revocx35.rubikon.ui.components.ErrorNote
import io.github.revocx35.rubikon.ui.components.Field
import io.github.revocx35.rubikon.ui.components.LinkButton
import io.github.revocx35.rubikon.ui.components.MutedText
import io.github.revocx35.rubikon.ui.components.Note
import io.github.revocx35.rubikon.ui.components.Panel
import io.github.revocx35.rubikon.ui.components.SwitchRow
import io.github.revocx35.rubikon.ui.copyToClipboard
import io.github.revocx35.rubikon.ui.theme.Rubikon
import io.github.revocx35.rubikon.ui.theme.RubikonIcons
import io.github.revocx35.rubikon.ui.theme.RubikonType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** The Settings tab: server, model, review budget, the Classroom bridge and the agent token. */
@Composable
fun SettingsScreen(ctrl: AppController) {
    val c = Rubikon.colors
    val context = LocalContext.current
    val scope = ctrl.appScope
    val settings by ctrl.settings.collectAsState()
    val twoPane by ctrl.twoPane.collectAsState()
    val secureScreen by ctrl.secureScreen.collectAsState()

    var provider by remember { mutableStateOf<String?>(null) }
    var baseUrl by remember { mutableStateOf<String?>(null) }
    var model by remember { mutableStateOf<String?>(null) }
    var apiKey by remember { mutableStateOf("") }
    var maxTokens by remember { mutableStateOf<String?>(null) }
    var maxMinutes by remember { mutableStateOf<String?>(null) }
    var reviewTokens by remember { mutableStateOf<String?>(null) }
    var reviewScore by remember { mutableStateOf<String?>(null) }
    var maxRevisions by remember { mutableStateOf<String?>(null) }
    var telerouterUrl by remember { mutableStateOf<String?>(null) }
    var telerouterToken by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmation by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { runCatching { ctrl.loadSettings() }.onFailure { error = it.userMessage() } }
    val s = settings
    if (s == null) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Settings", style = RubikonType.pageTitle, color = c.text)
            ErrorNote(error ?: "Loading settings…")
            if (error != null) Button("Try again", { scope.launch { runCatching { ctrl.loadSettings() }.onFailure { error = it.userMessage() } } }, tiny = true)
        }
        return
    }

    fun save(patch: SettingsPatch) {
        busy = true
        error = null
        scope.launch {
            try {
                ctrl.saveSettings(patch)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.userMessage()
            } finally {
                busy = false
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 14.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Settings", style = RubikonType.pageTitle, color = c.text)
                MutedText(ctrl.host().orEmpty(), style = RubikonType.tiny)
            }
        }
        item { ErrorNote(error) }

        item {
            Panel(title = "This phone") {
                SwitchRow(secureScreen, { ctrl.setSecureScreen(it) }, "Screen privacy", description = "Blocks screenshots and app-switcher previews. Off by default.")
                SwitchRow(twoPane, { ctrl.setTwoPane(it) }, "List + detail on wide screens", description = "Uses both halves of an unfolded fold or a tablet.")
                MutedText("Connected to ${ctrl.host().orEmpty()}.", style = RubikonType.tiny)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinkButton("Change server", { ctrl.changeServer() }, icon = RubikonIcons.server)
                    LinkButton("Reload settings", { scope.launch { runCatching { ctrl.loadSettings() } } }, icon = RubikonIcons.refresh)
                }
            }
        }

        item {
            Panel(title = "Model", trailing = { MutedText(if (s.model_configured) "configured" else "not configured", style = RubikonType.tiny) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("openai", "anthropic").forEach { option ->
                        Button(option, {
                            provider = option
                            save(SettingsPatch(llm_provider = option))
                        }, tiny = true, style = if ((provider ?: s.llm_provider) == option) BtnStyle.Primary else BtnStyle.Default)
                    }
                }
                Field(baseUrl ?: s.llm_base_url, { baseUrl = it }, "Base URL", keyboardType = KeyboardType.Uri, mono = true)
                Field(model ?: s.llm_model, { model = it }, "Model", mono = true)
                Field(apiKey, { apiKey = it }, "API key", placeholder = if (s.llm_api_key_set) s.llm_api_key_masked else "not set", password = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field((maxTokens ?: s.max_tokens).toString(), { maxTokens = it.filter(Char::isDigit) }, "Max tokens", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    Field((maxMinutes ?: s.max_minutes).toString(), { maxMinutes = it.filter(Char::isDigit) }, "Max minutes", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                }
                Button("Save model", {
                    save(
                        SettingsPatch(
                            llm_base_url = baseUrl ?: s.llm_base_url,
                            llm_model = model ?: s.llm_model,
                            llm_api_key = apiKey.ifBlank { null },
                            max_tokens = (maxTokens ?: s.max_tokens.toString()).toIntOrNull(),
                            max_minutes = (maxMinutes ?: s.max_minutes.toString()).toIntOrNull(),
                        ),
                    )
                    apiKey = ""
                }, style = BtnStyle.Primary, block = true, busy = busy)
                LinkButton("Test the model", {
                    scope.launch { runCatching { ctrl.testSettings() }.onFailure { error = it.userMessage() } }
                }, icon = RubikonIcons.play)
            }
        }

        item {
            Panel(title = "Review gate") {
                MutedText("The review has its own budget; a blocking problem always beats a pass.", style = RubikonType.tiny)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field((reviewTokens ?: s.review_max_tokens).toString(), { reviewTokens = it.filter(Char::isDigit) }, "Review tokens", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    Field((reviewScore ?: s.review_min_score).toString(), { reviewScore = it.filter(Char::isDigit) }, "Min score", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    Field((maxRevisions ?: s.max_revisions).toString(), { maxRevisions = it.filter(Char::isDigit) }, "Max revisions", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                }
                Button("Save review limits", {
                    save(
                        SettingsPatch(
                            review_max_tokens = (reviewTokens ?: s.review_max_tokens.toString()).toIntOrNull(),
                            review_min_score = (reviewScore ?: s.review_min_score.toString()).toIntOrNull(),
                            max_revisions = (maxRevisions ?: s.max_revisions.toString()).toIntOrNull(),
                        ),
                    )
                }, block = true, busy = busy)
            }
        }

        item {
            Panel(title = "Classroom bridge") {
                Field(telerouterUrl ?: s.telerouter_url, { telerouterUrl = it }, "telerouter URL", keyboardType = KeyboardType.Uri, mono = true)
                Field(telerouterToken, { telerouterToken = it }, "telerouter token", placeholder = if (s.telerouter_token_set) s.telerouter_token_masked else "not set", password = true)
                if (s.telerouter_ca_sha256.isNotBlank()) MutedText("CA pinned: ${s.telerouter_ca_sha256.take(24)}…", style = RubikonType.tiny)
                Button("Save bridge", {
                    save(
                        SettingsPatch(
                            telerouter_url = telerouterUrl ?: s.telerouter_url,
                            telerouter_token = telerouterToken.ifBlank { null },
                        ),
                    )
                    telerouterToken = ""
                }, block = true, busy = busy)
                MutedText(if (s.telerouter_url.isBlank()) "Not configured — Classroom reads are off." else "Configured.", style = RubikonType.tiny)
            }
        }

        item {
            Panel(title = "Agent access") {
                Note("The MCP and /agent routes take this bearer token and skip SSO. Anyone holding it can queue work.", RubikonIcons.lock)
                Field(s.api_token, { }, "API token", mono = true, enabled = false)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinkButton("Copy token", {
                        copyToClipboard(context, "Rubikon API token", s.api_token)
                        confirmation = "Token copied."
                    }, icon = RubikonIcons.copy)
                    LinkButton("Copy MCP URL", {
                        copyToClipboard(context, "Rubikon MCP", "https://" + ctrl.host() + (s.mcp_url.ifBlank { "/mcp/" }))
                        confirmation = "MCP URL copied."
                    }, icon = RubikonIcons.link)
                }
                confirmation?.let { MutedText(it, style = RubikonType.tiny) }
            }
        }

        item {
            Panel(title = "About") {
                MutedText("Extension ${s.extension_version.ifBlank { "—" }} · server ${ctrl.host().orEmpty()}", style = RubikonType.tiny)
                MutedText("Rubikon runs a real Firefox in its container; the app is only a remote control.", style = RubikonType.tiny)
            }
        }
        item { Divider() }
    }
}
