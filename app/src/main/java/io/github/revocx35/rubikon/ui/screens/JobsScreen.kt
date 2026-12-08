package io.github.revocx35.rubikon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.revocx35.rubikon.core.Format
import io.github.revocx35.rubikon.core.Job
import io.github.revocx35.rubikon.core.Status
import io.github.revocx35.rubikon.core.userMessage
import io.github.revocx35.rubikon.data.AppController
import io.github.revocx35.rubikon.ui.components.BadgeTone
import io.github.revocx35.rubikon.ui.components.Badge
import io.github.revocx35.rubikon.ui.components.BtnStyle
import io.github.revocx35.rubikon.ui.components.Button
import io.github.revocx35.rubikon.ui.components.DialogCard
import io.github.revocx35.rubikon.ui.components.Divider
import io.github.revocx35.rubikon.ui.components.EmptyState
import io.github.revocx35.rubikon.ui.components.ErrorNote
import io.github.revocx35.rubikon.ui.components.Field
import io.github.revocx35.rubikon.ui.components.LinkButton
import io.github.revocx35.rubikon.ui.components.MutedText
import io.github.revocx35.rubikon.ui.components.Note
import io.github.revocx35.rubikon.ui.components.Panel
import io.github.revocx35.rubikon.ui.components.RubikonIcon
import io.github.revocx35.rubikon.ui.components.StateBadge
import io.github.revocx35.rubikon.ui.components.StatCard
import io.github.revocx35.rubikon.ui.rememberRemoteImage
import io.github.revocx35.rubikon.ui.theme.Rubikon
import io.github.revocx35.rubikon.ui.theme.RubikonIcons
import io.github.revocx35.rubikon.ui.theme.RubikonType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** The Jobs tab's list side: the one browser's state, then the jobs the owner queued. */
@Composable
fun JobsListPane(ctrl: AppController, status: Status?, selected: String?, onSelect: (String) -> Unit, onNewJob: () -> Unit) {
    val c = Rubikon.colors
    val jobs by ctrl.jobs.collectAsState()
    val error by ctrl.error.collectAsState()
    val notice by ctrl.notice.collectAsState()
    val scope = ctrl.appScope

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Edpuzzle", style = RubikonType.pageTitle, color = c.text)
                MutedText(if (status?.busy == true) "The container's Firefox is busy." else "The container's Firefox is idle.")
            }
            Button("New run", onNewJob, style = BtnStyle.Primary, tiny = true, icon = RubikonIcons.plus)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard(jobs.count { it.state == "succeeded" }.toString(), "done", Modifier.weight(1f))
            StatCard((status?.queued ?: 0).toString(), "queued", Modifier.weight(1f))
            StatCard(if (status?.model_configured == true) "ok" else "off", "model", Modifier.weight(1f),
                tone = if (status?.model_configured == true) c.okText else c.dangerText)
        }

        status?.current_message?.takeIf { it.isNotBlank() }?.let { message ->
            Note(message, RubikonIcons.play, Modifier.padding(top = 10.dp))
        }
        ErrorNote(error?.userMessage, Modifier.padding(top = 8.dp))
        notice?.let { MutedText(it, Modifier.padding(top = 6.dp)) }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 10.dp)) {
            LinkButton("Refresh", { ctrl.refresh() }, icon = RubikonIcons.refresh)
            LinkButton("Open Edpuzzle login", {
                scope.launch { runCatching { ctrl.openEdpuzzleLogin() } }
            }, icon = RubikonIcons.external)
            LinkButton("Self-test", {
                scope.launch { runCatching { ctrl.selftest() } }
            }, icon = RubikonIcons.play)
        }

        Divider()
        if (jobs.isEmpty()) {
            EmptyState("No jobs yet.", body = "Paste an assignment link with New run, or let an agent push one over MCP.")
        } else {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 10.dp)) {
                items(jobs, key = { it.id }) { job ->
                    JobRow(job, job.id == selected) { onSelect(job.id) }
                }
            }
        }
    }
}

@Composable
private fun JobRow(job: Job, selected: Boolean, onClick: () -> Unit) {
    val c = Rubikon.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (selected) c.panelTop else c.panel, RoundedCornerShape(12.dp))
            .border(1.dp, if (selected) c.brandB.copy(alpha = 0.5f) else c.border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StateBadge(job.state)
            Text(job.title, style = RubikonType.base, color = c.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        MutedText(job.message.ifBlank { job.progress.ifBlank { Format.urlPath(job.url) } }, style = RubikonType.tiny, maxLines = 2)
        MutedText(Format.ago(job.created_at) + if (job.source == "mcp") " · via MCP" else "", style = RubikonType.tiny)
    }
}

/** The Jobs tab's detail side: one job, its log, the last frame, cancel. */
@Composable
fun JobDetailPane(ctrl: AppController, jobId: String?, onBack: (() -> Unit)?, onNewJob: () -> Unit) {
    val c = Rubikon.colors
    val context = LocalContext.current
    val scope = ctrl.appScope
    val jobs by ctrl.jobs.collectAsState()
    val live by ctrl.live.collectAsState()
    var detail by remember(jobId) { mutableStateOf<io.github.revocx35.rubikon.core.JobDetail?>(null) }
    var failure by remember(jobId) { mutableStateOf<String?>(null) }

    if (jobId == null) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RubikonIcon(RubikonIcons.list, 30.dp, c.muted)
                MutedText("Pick a job to see its log and last frame.")
                Button("New run", onNewJob, style = BtnStyle.Primary, tiny = true, icon = RubikonIcons.plus)
            }
        }
        return
    }

    val job = live.job?.takeIf { it.id == jobId } ?: jobs.firstOrNull { it.id == jobId } ?: detail?.job
    val events = live.detail?.takeIf { it.job.id == jobId }?.events ?: detail?.events.orEmpty()

    androidx.compose.runtime.LaunchedEffect(jobId) {
        try {
            detail = ctrl.api().job(jobId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failure = e.userMessage()
        }
    }

    LazyColumn(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onBack != null) RubikonIcon(RubikonIcons.back, 20.dp, c.text2, Modifier.clickable(onClick = onBack), "Back")
                if (job != null) StateBadge(job.state) else Badge("…", BadgeTone.Gray)
                Text(job?.title ?: jobId, style = RubikonType.pageTitle.copy(fontSize = 18.sp), color = c.text, maxLines = 2, modifier = Modifier.weight(1f))
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MutedText(job?.url.orEmpty(), style = RubikonType.tiny, maxLines = 2)
                MutedText("created ${Format.time(job?.created_at)} · ${job?.source ?: "ui"}", style = RubikonType.tiny)
                job?.message?.takeIf { it.isNotBlank() }?.let { Note(it, RubikonIcons.play) }
                ErrorNote(failure)
            }
        }
        if (job?.isRunning == true) {
            item {
                Button("Cancel job", {
                    scope.launch { runCatching { ctrl.cancelJob(jobId) }.onFailure { failure = it.userMessage() } }
                }, style = BtnStyle.Danger, tiny = true, icon = RubikonIcons.stop)
            }
        }
        item {
            val shot = rememberRemoteImage(ctrl.apiOrNull(), if (job?.screenshot?.isNotBlank() == true) "/api/jobs/$jobId/screenshot" else "")
            if (shot != null) {
                Panel(title = "Last frame") {
                    androidx.compose.foundation.Image(shot, "Screenshot of the assignment", Modifier.fillMaxWidth().heightIn(max = 520.dp), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
                }
            }
        }
        item { Text("Log", style = RubikonType.sectionTitle, color = c.muted) }
        if (events.isEmpty()) {
            item { MutedText("Nothing logged yet.") }
        } else {
            items(events.size) { index ->
                val event = events[index]
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(Format.time(event.at).substringAfter(", "), style = RubikonType.tiny.merge(RubikonType.mono), color = c.muted)
                    Text(event.message, style = RubikonType.small, color = if (event.level == "error") c.dangerText else c.text2)
                }
            }
        }
    }
}

/** "New run": the assignment link and an optional label. */
@Composable
fun NewJobDialog(ctrl: AppController, onClose: () -> Unit) {
    var url by rememberSaveable { mutableStateOf("") }
    var label by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = ctrl.appScope

    DialogCard("New Edpuzzle run", onClose) {
        MutedText("A complete assignment link, as Edpuzzle shows it.")
        Field(url, { url = it.trim(); error = null }, "Assignment link", mono = true, keyboardType = KeyboardType.Uri, singleLine = false)
        Field(label, { label = it }, "Label (optional)")
        ErrorNote(error)
        Button("Solve it", {
            busy = true
            error = null
            scope.launch {
                try {
                    ctrl.createJob(url, label)
                    onClose()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = e.userMessage()
                } finally {
                    busy = false
                }
            }
        }, style = BtnStyle.Primary, block = true, busy = busy, enabled = url.isNotBlank())
    }
}
