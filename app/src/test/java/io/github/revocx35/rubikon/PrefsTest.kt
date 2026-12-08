package io.github.revocx35.rubikon

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.revocx35.rubikon.data.Prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The settings that survive a restart: server, HTTP choice, screen privacy, layout and trusted certificates. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PrefsTest {
    private lateinit var prefs: Prefs

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("rubikon_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        prefs = Prefs(context)
    }

    @Test
    fun serverAndHttpChoiceRoundTrip() {
        assertNull("first run has no server", prefs.serverUrl.value)
        prefs.setServer("https://rubikon.mikoyan.men/", false)
        assertEquals("https://rubikon.mikoyan.men/", prefs.serverUrl.value)
        assertFalse(prefs.allowHttp.value)
        prefs.setServer("http://10.0.2.2:8080/", true)
        assertTrue(prefs.allowHttp.value)
    }

    @Test
    fun defaultsArePrivateButTwoPaneOn() {
        assertTrue("screen privacy is on by default", prefs.secureScreen.value)
        assertTrue("wide screens split by default", prefs.twoPane.value)
        prefs.setSecureScreen(false)
        prefs.setTwoPane(false)
        assertFalse(prefs.secureScreen.value)
        assertFalse(prefs.twoPane.value)
    }

    @Test
    fun trustedCertificatesAreScopedToTheHost() {
        prefs.setTrustedCerts("rubikon.home", listOf(byteArrayOf(1, 2)))
        assertEquals(1, prefs.trustedCerts("rubikon.home").size)
        assertEquals(0, prefs.trustedCerts("other.home").size)
        prefs.setTrustedCerts("rubikon.home", emptyList())
        assertTrue(prefs.certHosts().isEmpty())
    }
}
