package io.github.revocx35.rubikon.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.LocalActivity
import kotlinx.coroutines.flow.map

/**
 * What the window knows about a fold or hinge: whether the display is split by a separating hinge and where that
 * hinge sits. A Galaxy Z Fold's main (inner) display reports a vertical, separating hinge in its middle when it is
 * half folded; opened flat it reports a full-width window and no hinge, which is why the split is driven by width
 * first and the hinge only decides where the break goes.
 */
data class FoldInfo(
    val widthDp: Int,
    val heightDp: Int,
    val verticalHinge: Boolean,
    val hingeCenterDp: Float,
    val hingeWidthDp: Float,
    val separating: Boolean,
) {
    /** Wide enough for two columns, by Material's expanded breakpoint. */
    val expanded: Boolean get() = widthDp >= 840

    /** A tablet-ish window: two columns only if the owner keeps the split on. */
    val medium: Boolean get() = widthDp >= 600

    /** Half-folded with the hinge running across the screen: stack instead of splitting sideways. */
    val horizontalHinge: Boolean get() = separating && !verticalHinge
}

private data class Hinge(val vertical: Boolean = false, val centerDp: Float = 0f, val widthDp: Float = 0f, val separating: Boolean = false)

/**
 * The hinge half only: a flow from WindowManager, converted to dp. Kept apart from the window size because the
 * size comes from the current configuration — a fold/unfold recomposes with a new width while this flow may not
 * have emitted yet, and reading a captured configuration would keep the old width forever.
 */
@Composable
private fun rememberHinge(): Hinge {
    val activity = LocalActivity.current ?: return Hinge()
    val density = LocalDensity.current.density
    val state = produceState(Hinge(), activity) {
        runCatching {
            WindowInfoTracker.getOrCreate(activity)
                .windowLayoutInfo(activity)
                .map { layout -> layout.toHinge(density) }
                .collect { value = it }
        }
    }
    return state.value
}

@Composable
fun rememberFoldInfo(): FoldInfo {
    val configuration = LocalConfiguration.current
    val hinge = rememberHinge()
    return FoldInfo(
        widthDp = configuration.screenWidthDp,
        heightDp = configuration.screenHeightDp,
        verticalHinge = hinge.vertical,
        hingeCenterDp = hinge.centerDp,
        hingeWidthDp = hinge.widthDp,
        separating = hinge.separating,
    )
}

private fun WindowLayoutInfo.toHinge(density: Float): Hinge {
    val hinge = displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull() ?: return Hinge()
    return Hinge(
        vertical = hinge.orientation == FoldingFeature.Orientation.VERTICAL,
        centerDp = hinge.bounds.exactCenterX() / density,
        widthDp = hinge.bounds.width() / density,
        separating = hinge.state == FoldingFeature.State.HALF_OPENED,
    )
}

/**
 * Two panes with the break where the hinge is. On an unfolded Z Fold (vertical hinge, half open) the list fills
 * the pane left of the hinge and the detail the pane right of it, so no control ever sits across the crease. On a
 * flat tablet it is a plain fixed-width list plus the rest.
 */
@Composable
fun FoldSplit(
    info: FoldInfo,
    listWidth: Int = 400,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val total = constraints.maxWidth
        val hingePx = with(density) { info.hingeWidthDp.dp.toPx() }
        val centerPx = if (info.separating && info.verticalHinge && info.hingeCenterDp > 0f) {
            with(density) { info.hingeCenterDp.dp.toPx() }
        } else {
            with(density) { listWidth.dp.toPx() }
        }
        val left = if (info.separating && info.verticalHinge) {
            (centerPx - hingePx / 2f).coerceIn(total * 0.28f, total * 0.6f)
        } else {
            centerPx.coerceAtMost(total * 0.5f)
        }
        val gap = if (info.separating && info.verticalHinge) hingePx else with(density) { 1.dp.toPx() }
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(with(density) { left.toDp() }).fillMaxHeight()) { list() }
            Spacer(Modifier.width(with(density) { gap.toDp() }))
            Box(Modifier.fillMaxWidth().fillMaxHeight()) { detail() }
        }
    }
}

/** A full-screen surface for the compact layout's detail page. */
@Composable
fun CompactDetail(onBack: @Composable () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        content()
        Box(Modifier.align(Alignment.TopStart)) { onBack() }
    }
}
