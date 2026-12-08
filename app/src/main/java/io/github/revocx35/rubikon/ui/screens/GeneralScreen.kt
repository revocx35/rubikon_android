package io.github.revocx35.rubikon.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.revocx35.rubikon.core.Format
import io.github.revocx35.rubikon.core.Homework
import io.github.revocx35.rubikon.core.userMessage
import io.github.revocx35.rubikon.data.AppController
import io.github.revocx35.rubikon.ui.components.Badge
import io.github.revocx35.rubikon.ui.components.BadgeTone
import io.github.revocx35.rubikon.ui.components.BtnStyle
import io.github.revocx35.rubikon.ui.components.Button
import io.github.revocx35.rubikon.ui.components.Divider
import io.github.revocx35.rubikon.ui.components.EmptyState
import io.github.revocx35.rubikon.ui.components.ErrorNote
import io.github.revocx35.rubikon.ui.components.Field
import io.github.revocx35.rubikon.ui.components.LinkButton
import io.github.revocx35.rubikon.ui.components.MutedText
import io.github.revocx35.rubikon.ui.components.Note
import io.github.revocx35.rubikon.ui.components.Panel
import io.github.revocx35.rubikon.ui.components.RubikonIcon
import io.github.revocx35.rubikon.ui.components.StatCard
import io.github.revocx35.rubikon.ui.copyToClipboard
import io.github.revocx35.rubikon.ui.openDocument
import io.github.revocx35.rubikon.ui.theme.Rubikon
import io.github.revocx35.rubikon.ui.theme.RubikonIcons
import io.github.revocx35.rubikon.ui.theme.RubikonType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** The General tab's list side: found, approved and submitted homework. */
@Composable
fun GeneralListPane(ctrl: AppController, selected: String?, onSelect: (String) -> Unit) {
    val c = Rubikon.colors
    val rows by ctrl.homework.collectAsState()
    val error by ctrl.error.collectAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) { ctrl.loadHomework() }

    val found = rows.filter { it.state == "discovered" }
    val queued = rows.filter { it.state == "queued" || it.state == "revision_requested" }
    val submitted = rows.filter {
        it.state != "discovered" && it.state != "queued" &&
            it.state != "revision_requested" && it.state != "finished" && it.state != "cancelled"
    }
    val done = rows.filter { it.state == "finished" || it.state == "cancelled" }
    var showDone by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("General", style = RubikonType.pageTitle, color = c.text)
                MutedText("Agent work, your approval, then your upload.")
            }
            LinkButton("Refresh", { ctrl.loadHomework() }, icon = RubikonIcons.refresh)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard(found.size.toString(), "found", Modifier.weight(1f))
            StatCard(queued.size.toString(), "approved", Modifier.weight(1f))
            StatCard(submitted.count { it.state == "ready" || it.state == "uploaded" }.toString(), "to finish", Modifier.weight(1f))
        }
        ErrorNote(error?.userMessage, Modifier.padding(top = 8.dp))
        Divider(Modifier.padding(top = 10.dp))
        if (rows.isEmpty()) {
            EmptyState("Nothing here yet.", body = "The agent records what it found on Classroom; approve it and the next run solves it.")
        } else {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
                if (found.isNotEmpty()) {
                    item { SectionLabel("Found by the agent") }
                    items(found, key = { it.id }) { hw -> HomeworkRow(hw, hw.id == selected) { onSelect(hw.id) } }
                }
                if (queued.isNotEmpty()) {
                    item { SectionLabel("Approved — next agent run") }
                    items(queued, key = { it.id }) { hw -> HomeworkRow(hw, hw.id == selected) { onSelect(hw.id) } }
                }
                if (submitted.isNotEmpty()) {
                    item { SectionLabel("Submitted work") }
                    items(submitted, key = { it.id }) { hw -> HomeworkRow(hw, hw.id == selected) { onSelect(hw.id) } }
                }
                if (done.isNotEmpty()) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().clickable { showDone = !showDone }.padding(top = 10.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RubikonIcon(if (showDone) RubikonIcons.chevronDown else RubikonIcons.chevronDown, 14.dp, c.muted)
                            Text("DONE", style = RubikonType.label, color = c.muted)
                            MutedText("${done.size}", style = RubikonType.tiny)
                        }
                    }
                    if (showDone) {
                        items(done, key = { it.id }) { hw -> HomeworkRow(hw, hw.id == selected) { onSelect(hw.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), style = RubikonType.label, color = Rubikon.colors.muted, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
}

@Composable
private fun HomeworkRow(hw: Homework, selected: Boolean, onClick: () -> Unit) {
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
            Badge(Format.stateLabel(hw.state), toneFor(hw.state))
            if (hw.revision > 0) Badge("rev ${hw.revision}/${hw.max_revisions}", BadgeTone.Warn)
            Text(hw.title, style = RubikonType.base, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        val meta = listOf(hw.course, hw.subject, hw.due_at.takeIf { it.isNotBlank() }?.let { "due $it" }).filterNotNull().filter { it.isNotBlank() }
        MutedText(if (meta.isEmpty()) "no course set" else meta.joinToString(" · "), style = RubikonType.tiny, maxLines = 1)
    }
}

fun toneFor(state: String): BadgeTone = when (state) {
    "ready", "uploaded", "finished" -> BadgeTone.Ok
    "submitted", "reviewing", "queued" -> BadgeTone.Run
    "revise", "revision_requested" -> BadgeTone.Warn
    "cancelled" -> BadgeTone.Off
    else -> BadgeTone.Gray
}

/** The General tab's detail side: the work, the review, the actions and the file. */
@Composable
fun HomeworkDetailPane(ctrl: AppController, homeworkId: String?, onBack: (() -> Unit)?) {
    val c = Rubikon.colors
    val context = LocalContext.current
    val scope = ctrl.appScope
    val rows by ctrl.homework.collectAsState()
    var detail by remember(homeworkId) { mutableStateOf<Homework?>(null) }
    var busy by remember(homeworkId) { mutableStateOf<String?>(null) }
    var error by remember(homeworkId) { mutableStateOf<String?>(null) }
    var note by rememberSaveable(homeworkId) { mutableStateOf("") }

    if (homeworkId == null) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RubikonIcon(RubikonIcons.book, 30.dp, c.muted)
                MutedText("Pick an entry to read the review and act on it.")
            }
        }
        return
    }

    LaunchedEffect(homeworkId) {
        runCatching { ctrl.homeworkOne(homeworkId) }.onSuccess { detail = it.homework }.onFailure { error = it.userMessage() }
    }

    val hw = rows.firstOrNull { it.id == homeworkId } ?: detail ?: return
    val api = ctrl.apiOrNull()

    fun act(tag: String, block: suspend () -> Unit) {
        busy = tag
        error = null
        scope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.userMessage()
            } finally {
                busy = null
            }
        }
    }

    val upload = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        act("upload") {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Could not read the file.")
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "finished.pdf"
            ctrl.uploadFinished(homeworkId, name, bytes)
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onBack != null) RubikonIcon(RubikonIcons.back, 20.dp, c.text2, Modifier.clickable(onClick = onBack), "Back")
            Badge(Format.stateLabel(hw.state), toneFor(hw.state))
            if (hw.revision > 0) Badge("revision ${hw.revision}/${hw.max_revisions}", BadgeTone.Warn)
        }
        Text(hw.title, style = RubikonType.pageTitle.copy(fontSize = 19.sp), color = c.text)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val meta = listOf(hw.course, hw.subject, hw.due_at.takeIf { it.isNotBlank() }?.let { "due $it" }).filterNotNull().filter { it.isNotBlank() }
            MutedText(if (meta.isEmpty()) "no course set" else meta.joinToString(" · "), style = RubikonType.tiny)
            MutedText("found ${Format.ago(hw.created_at)}", style = RubikonType.tiny)
            if (hw.page_url.isNotBlank()) LinkButton("Open on Classroom", {
                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(hw.page_url)))
            }, icon = RubikonIcons.external)
        }

        ErrorNote(error)
        ctrl.notice.collectAsState().value?.let { MutedText(it, style = RubikonType.tiny) }

        // The review verdict: a blocking problem always outranks a lenient pass.
        val review = hw.review
        if (review != null || hw.user_note.isNotBlank()) {
            Panel(title = "Review") {
                if (hw.user_note.isNotBlank()) Text("You asked for changes: ${hw.user_note}", style = RubikonType.small, color = c.text2)
                if (review != null) {
                    Text(
                        if (hw.verdict == "pass") "Review passed." else "Review asks for changes.",
                        style = RubikonType.base, color = if (hw.verdict == "pass") c.okText else c.warn,
                    )
                    hw.review_score?.let { MutedText("score $it", style = RubikonType.tiny) }
                    if (review.notes.isNotBlank()) Text(review.notes, style = RubikonType.small, color = c.text2)
                    review.problems.forEach { problem ->
                        Text(
                            buildString {
                                if (problem.where.isNotBlank()) append(problem.where).append(" — ")
                                append(problem.issue)
                                if (problem.fix.isNotBlank()) append(" · fix: ").append(problem.fix)
                            },
                            style = RubikonType.small, color = c.dangerText,
                        )
                    }
                }
            }
        }

        if (hw.instructions.isNotBlank()) {
            Panel(title = "Instructions") { Text(hw.instructions, style = RubikonType.small, color = c.text2) }
        }

        if (hw.has_pdf || hw.finished_file.isNotBlank()) {
            Panel(title = if (hw.has_pdf) "The PDF (${hw.submission_pages} page${if (hw.submission_pages == 1) "" else "s"})" else "Your uploaded file") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LinkButton("Open", {
                        api?.let { client ->
                            val path = if (hw.has_pdf) hw.submission_url else hw.finished_url
                            act("open") { openDocument(context, client, path, (hw.title.ifBlank { "homework" }) + ".pdf") }
                        }
                    }, icon = RubikonIcons.external)
                    if (hw.has_pdf) LinkButton("Copy text", {
                        copyToClipboard(context, "Submission", hw.submission)
                    }, icon = RubikonIcons.copy)
                }
                if (hw.submission.isNotBlank()) {
                    Text(hw.submission.take(2500), style = RubikonType.small, color = c.text2, maxLines = 40, overflow = TextOverflow.Ellipsis)
                    if (hw.submission.length > 2500) MutedText("… ${hw.submission.length - 2500} more characters")
                }
            }
        }

        if (hw.canChange) {
            Panel(title = "Request changes") {
                MutedText("Say what should change; it goes back on the next homework run.", style = RubikonType.tiny)
                Field(note, { note = it }, "Note", placeholder = "Q2 working is wrong, redo it", singleLine = false)
                Button("Send to agent", { act("note") { ctrl.requestChanges(homeworkId, note.trim()); note = "" } },
                    style = BtnStyle.Primary, tiny = true, busy = busy == "note", enabled = note.isNotBlank())
            }
        }

        // Actions, exactly the web UI's set per state.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            if (hw.canQueue) Button("Add to queue", { act("queue") { ctrl.queue(homeworkId) } }, style = BtnStyle.Primary, block = true, busy = busy == "queue")
            if (hw.canDequeue) Button("Remove from queue", { act("dequeue") { ctrl.dequeue(homeworkId) } }, block = true, busy = busy == "dequeue")
            if (hw.canReview) Button("Review again", { act("review") { ctrl.review(homeworkId) } }, block = true, busy = busy == "review")
            if (hw.canDraft) Button(if (hw.draft_at != null) "Upload draft again" else "Upload draft to Classroom", {
                act("draft") { ctrl.uploadDraft(homeworkId) }
            }, block = true, busy = busy == "draft")
            if (hw.state == "ready" || hw.state == "uploaded") {
                Button("Upload my finished file", { upload.launch(arrayOf("application/pdf", "image/*", "text/*", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) },
                    block = true, busy = busy == "upload", icon = RubikonIcons.upload)
                if (hw.canFinish) Button("Mark finished", { act("finish") { ctrl.finish(homeworkId) } },
                    style = BtnStyle.Primary, block = true, busy = busy == "finish")
            }
            if (hw.canReopen) Button("Put back in found", { act("reopen") { ctrl.reopenHomework(homeworkId) } },
                style = BtnStyle.Primary, block = true, busy = busy == "reopen", icon = RubikonIcons.refresh)
            if (hw.canCancel) Button("Cancel entry", { act("cancel") { ctrl.cancelHomework(homeworkId) } }, style = BtnStyle.Ghost, block = true, busy = busy == "cancel")
        }

        if (hw.events.isNotEmpty()) {
            Panel(title = "History") {
                hw.events.takeLast(30).forEach { event ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(Format.time(event.at).substringAfter(", "), style = RubikonType.tiny.merge(RubikonType.mono), color = c.muted)
                        Text(event.message, style = RubikonType.small, color = c.text2)
                    }
                }
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.heightIn(min = 16.dp))
    }
}
