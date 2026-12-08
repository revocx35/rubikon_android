package io.github.revocx35.rubikon

import io.github.revocx35.rubikon.ui.FoldInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fold decisions, as the Z Fold reports them: closed is a narrow phone, opened is a wide window with no hinge,
 * half folded is a separating hinge. Only the hinge splits sideways; a wide, flat window still gets two panes.
 */
class FoldTest {

    @Test
    fun closedPhoneIsCompact() {
        val info = FoldInfo(widthDp = 400, heightDp = 900, verticalHinge = false, hingeCenterDp = 0f, hingeWidthDp = 0f, separating = false)
        assertFalse(info.expanded)
        assertFalse(info.medium)
        assertFalse(info.horizontalHinge)
    }

    @Test
    fun openedFoldIsExpandedWithoutAHinge() {
        val info = FoldInfo(widthDp = 900, heightDp = 800, verticalHinge = false, hingeCenterDp = 0f, hingeWidthDp = 0f, separating = false)
        assertTrue("an opened fold is wide enough to split", info.expanded)
        assertFalse(info.horizontalHinge)
    }

    @Test
    fun halfFoldedVerticalHingeSplitsSideways() {
        val info = FoldInfo(widthDp = 880, heightDp = 900, verticalHinge = true, hingeCenterDp = 440f, hingeWidthDp = 8f, separating = true)
        assertTrue(info.expanded)
        assertFalse(info.horizontalHinge)
    }

    @Test
    fun laptopPostureStacks() {
        val info = FoldInfo(widthDp = 900, heightDp = 700, verticalHinge = false, hingeCenterDp = 380f, hingeWidthDp = 8f, separating = true)
        assertTrue(info.horizontalHinge)
    }
}
