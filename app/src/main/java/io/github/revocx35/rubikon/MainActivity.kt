package io.github.revocx35.rubikon

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.lifecycleScope
import io.github.revocx35.rubikon.ui.AppRoot
import io.github.revocx35.rubikon.ui.theme.RubikonTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val graph = (application as RubikonApp).graph
        // Assignment work and API tokens on screen: no screenshots / recordings / app-switcher previews unless
        // the owner turns it off (Settings → screen privacy).
        applySecure(graph.prefs.secureScreen.value)
        lifecycleScope.launch { graph.prefs.secureScreen.collect { applySecure(it) } }
        super.onCreate(savedInstanceState)
        setContent {
            LaunchedEffect(Unit) {
                // Rubikon's palette is dark-only, like the web UI.
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                )
            }
            RubikonTheme { AppRoot(graph) }
        }
    }

    private fun applySecure(on: Boolean) {
        if (on) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
