package io.github.revocx35.rubikon.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.revocx35.rubikon.core.Status
import io.github.revocx35.rubikon.data.AppController
import io.github.revocx35.rubikon.data.AppGraph
import io.github.revocx35.rubikon.ui.components.BrandMark
import io.github.revocx35.rubikon.ui.components.IconBtn
import io.github.revocx35.rubikon.ui.components.MutedText
import io.github.revocx35.rubikon.ui.components.RubikonIcon
import io.github.revocx35.rubikon.ui.screens.GeneralListPane
import io.github.revocx35.rubikon.ui.screens.HomeworkDetailPane
import io.github.revocx35.rubikon.ui.screens.JobDetailPane
import io.github.revocx35.rubikon.ui.screens.JobsListPane
import io.github.revocx35.rubikon.ui.screens.NewJobDialog
import io.github.revocx35.rubikon.ui.screens.SettingsScreen
import io.github.revocx35.rubikon.ui.theme.Rubikon
import io.github.revocx35.rubikon.ui.theme.RubikonIcons
import io.github.revocx35.rubikon.ui.theme.RubikonType

private data class TabItem(val tab: AppController.Tab, val label: String, val icon: ImageVector)

private val TABS = listOf(
    TabItem(AppController.Tab.JOBS, "Edpuzzle", RubikonIcons.list),
    TabItem(AppController.Tab.GENERAL, "General", RubikonIcons.book),
    TabItem(AppController.Tab.SETTINGS, "Settings", RubikonIcons.gear),
)

/**
 * The signed-in shell. On a phone it is one column with a bottom bar. On a tablet, or on the Z Fold's opened main
 * display, it becomes a rail, a list and a detail pane, with the break placed on the hinge when the phone is
 * half folded — so the list reads on the left half and the work on the right, never across the crease.
 */
@Composable
fun MainShell(graph: AppGraph, status: Status) {
    val ctrl = graph.controller
    val c = Rubikon.colors
    val fold = rememberFoldInfo()
    val twoPanePref by ctrl.twoPane.collectAsState()
    val split = fold.expanded || (fold.medium && twoPanePref)

    var tab by rememberSaveable { mutableStateOf(AppController.Tab.JOBS.name) }
    var selectedJob by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedHomework by rememberSaveable { mutableStateOf<String?>(null) }
    var newJob by rememberSaveable { mutableStateOf(false) }
    val current = AppController.Tab.valueOf(tab)

    LaunchedEffect(current) { ctrl.selectTab(current) }

    if (newJob) NewJobDialog(ctrl, onClose = { newJob = false })

    val list: @Composable () -> Unit = {
        when (current) {
            AppController.Tab.JOBS -> JobsListPane(
                ctrl, status, selectedJob,
                onSelect = { selectedJob = it; if (!split) tab = AppController.Tab.JOBS.name },
                onNewJob = { newJob = true },
            )
            AppController.Tab.GENERAL -> GeneralListPane(ctrl, selectedHomework, onSelect = { selectedHomework = it })
            AppController.Tab.SETTINGS -> Unit
        }
    }

    val detail: @Composable () -> Unit = {
        when (current) {
            AppController.Tab.JOBS -> JobDetailPane(ctrl, selectedJob, onBack = if (split) null else ({ selectedJob = null }), onNewJob = { newJob = true })
            AppController.Tab.GENERAL -> HomeworkDetailPane(ctrl, selectedHomework, onBack = if (split) null else ({ selectedHomework = null }))
            AppController.Tab.SETTINGS -> Unit
        }
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        when {
            current == AppController.Tab.SETTINGS && split -> Row(Modifier.fillMaxSize()) {
                Rail(current) { tab = it.name }
                Box(Modifier.weight(1f)) { SettingsScreen(ctrl) }
            }

            current == AppController.Tab.SETTINGS -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { SettingsScreen(ctrl) }
                BottomBar(current) { tab = it.name }
            }

            split && fold.horizontalHinge && fold.heightDp >= 600 -> {
                // Half folded like a laptop: the list on the top half, the work below the hinge.
                Row(Modifier.fillMaxSize()) {
                    Rail(current) { tab = it.name }
                    Column(Modifier.weight(1f)) {
                        Box(Modifier.weight(1f)) { list() }
                        Box(Modifier.fillMaxWidth().weight(1f)) { detail() }
                    }
                }
            }

            split -> Row(Modifier.fillMaxSize()) {
                Rail(current) { tab = it.name }
                Box(Modifier.weight(1f)) {
                    val showDetail = when (current) {
                        AppController.Tab.JOBS -> selectedJob != null
                        AppController.Tab.GENERAL -> selectedHomework != null
                        AppController.Tab.SETTINGS -> false
                    }
                    if (showDetail) {
                        FoldSplit(fold, list = list, detail = detail)
                    } else {
                        Box(Modifier.fillMaxWidth()) { list() }
                    }
                }
            }

            else -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    val showDetail = when (current) {
                        AppController.Tab.JOBS -> selectedJob != null
                        AppController.Tab.GENERAL -> selectedHomework != null
                        AppController.Tab.SETTINGS -> false
                    }
                    if (showDetail) detail() else list()
                }
                BottomBar(current) { tab = it.name; selectedJob = null; selectedHomework = null }
            }
        }
    }
}

/** Left rail for wide layouts: the drain of a folded phone sits beside it. */
@Composable
private fun Rail(current: AppController.Tab, onSelect: (AppController.Tab) -> Unit) {
    val c = Rubikon.colors
    Column(
        Modifier
            .width(76.dp)
            .fillMaxHeight()
            .background(c.bg)
            .safeDrawingPadding()
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        BrandMark(size = 38.dp)
        TABS.forEach { item ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (current == item.tab) c.panelTop else Color.Transparent)
                        .clickable { onSelect(item.tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    RubikonIcon(item.icon, 23.dp, if (current == item.tab) c.brandA else c.muted)
                }
                Text(item.label, style = RubikonType.tiny, color = if (current == item.tab) c.text else c.muted)
            }
        }
    }
}

/** Bottom bar for phone layouts. */
@Composable
private fun BottomBar(current: AppController.Tab, onSelect: (AppController.Tab) -> Unit) {
    val c = Rubikon.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.bg)
            .safeDrawingPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TABS.forEach { item ->
            Column(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(item.tab) }
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                RubikonIcon(item.icon, 22.dp, if (current == item.tab) c.brandA else c.muted)
                Text(item.label, style = RubikonType.tiny.copy(fontSize = 10.sp), color = if (current == item.tab) c.text else c.muted)
            }
        }
    }
}
