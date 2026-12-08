package io.github.revocx35.rubikon.ui.theme

import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Design tokens of Rubikon's web UI (`app/static/app.css` `:root`): near-black background with three red washes,
 * red → orange brand gradient, translucent white panels, uppercase micro-labels, mono for ids. Dark-only,
 * exactly like the web UI.
 */
@Immutable
data class RubikonColors(
    val bg: Color,
    val panel: Color,
    val panelTop: Color,
    val panel2: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val text2: Color,
    val muted: Color,
    val brandA: Color,
    val brandB: Color,
    val brandC: Color,
    /** Ink that sits on the brand gradient. */
    val onBrand: Color,
    val accent: Color,
    val ok: Color,
    val okText: Color,
    val danger: Color,
    val dangerText: Color,
    val run: Color,
    val warn: Color,
)

val RubikonDark = RubikonColors(
    bg = Color(0xFF06070B),
    panel = Color(0xFF0B0C11),
    panelTop = Color(0xFF101218),
    panel2 = Color(0xFF14161D),
    border = Color(0xFF22252E),
    borderStrong = Color(0xFF5A2630),
    text = Color(0xFFE9EBF4),
    text2 = Color(0xFFBBBFCE),
    muted = Color(0xFF8B92A9),
    brandA = Color(0xFFF87171),
    brandB = Color(0xFFEF4444),
    brandC = Color(0xFFF97316),
    onBrand = Color(0xFF180709),
    accent = Color(0xFFFCA5A5),
    ok = Color(0xFF34D399),
    okText = Color(0xFF86EFAC),
    danger = Color(0xFFF87171),
    dangerText = Color(0xFFFCA5A5),
    run = Color(0xFFFCA5A5),
    warn = Color(0xFFFBBF24),
)

val LocalRubikonColors = staticCompositionLocalOf { RubikonDark }

/** Type scale of the web UI (14 px base). */
object RubikonType {
    val base = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontFamily = FontFamily.SansSerif)
    val small = TextStyle(fontSize = 12.5.sp, lineHeight = 17.sp)
    val tiny = TextStyle(fontSize = 11.sp, lineHeight = 14.sp)
    val label = TextStyle(fontSize = 10.5.sp, lineHeight = 13.sp, letterSpacing = 1.05.sp, fontWeight = FontWeight.SemiBold)
    val pageTitle = TextStyle(fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp)
    val sectionTitle = TextStyle(fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.9.sp)
    val statNum = TextStyle(fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp)
    val mono = TextStyle(fontFamily = FontFamily.Monospace)
}

object Rubikon {
    val colors: RubikonColors
        @Composable get() = LocalRubikonColors.current
}

@Composable
fun RubikonTheme(content: @Composable () -> Unit) {
    val c = RubikonDark
    val scheme = darkColorScheme(
        primary = c.brandA,
        onPrimary = c.onBrand,
        secondary = c.brandB,
        background = c.bg,
        onBackground = c.text,
        surface = c.panel,
        onSurface = c.text,
        surfaceVariant = c.panel2,
        onSurfaceVariant = c.text2,
        outline = c.border,
        error = c.danger,
        surfaceContainerHigh = c.panel,
        surfaceContainerHighest = c.panel2,
        surfaceContainer = c.panel,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalRubikonColors provides c,
            androidx.compose.foundation.text.selection.LocalTextSelectionColors provides TextSelectionColors(c.brandA, c.brandA.copy(alpha = 0.3f)),
            androidx.compose.material3.LocalTextStyle provides RubikonType.base.copy(color = c.text),
            androidx.compose.material3.LocalContentColor provides c.text,
            content = content,
        )
    }
}
