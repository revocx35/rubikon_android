package io.github.revocx35.rubikon.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale
import java.util.TimeZone
import java.time.ZoneId

class FormatTest {

    @Test
    fun agoIsRelativeWhileFreshAndADateAfterADay() {
        val now = 1_800_000_000L
        assertEquals("just now", Format.ago(now - 5.0, now))
        assertEquals("4 min ago", Format.ago(now - 250.0, now))
        assertEquals("2 h ago", Format.ago(now - 7_300.0, now))
        assertEquals("—", Format.ago(null, now))
    }

    @Test
    fun badgeTonesMatchTheWeb() {
        assertEquals("ok", Format.badgeTone("succeeded"))
        assertEquals("run", Format.badgeTone("running"))
        assertEquals("off", Format.badgeTone("failed"))
        assertEquals("run", Format.badgeTone("queued"))
        assertEquals("gray", Format.badgeTone("waiting"))
    }

    @Test
    fun homeworkStatesReadAsSentences() {
        assertEquals("needs changes", Format.stateLabel("revise"))
        assertEquals("review passed", Format.stateLabel("ready"))
        assertEquals("found", Format.stateLabel("discovered"))
    }

    @Test
    fun urlPathDropsTheOrigin() {
        assertEquals("/assignments/abc/watch", Format.urlPath("https://edpuzzle.com/assignments/abc/watch"))
        assertEquals("/x", Format.urlPath("/x"))
    }

    @Test
    fun timeRendersInTheGivenZone() {
        val text = Format.time(0.0, Locale.US, ZoneId.of("UTC"))
        assertEquals("—", text)
        val rendered = Format.time(1_700_000_000.0, Locale.US, ZoneId.of("UTC"))
        assertEquals("Nov 14, 22:13", rendered)
        assertEquals(TimeZone.getTimeZone("UTC").id, "UTC")
    }
}
