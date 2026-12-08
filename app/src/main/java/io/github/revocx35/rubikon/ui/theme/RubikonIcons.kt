package io.github.revocx35.rubikon.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The app's icons: the web UI's inline SVGs (same path data), so the client reads like the page. Tint them with
 * `RubikonIcon(icon, tint = …)`.
 */
object RubikonIcons {
    /** The brand glyph: the top-down Shahed-136 from `public/index.html` (64×64 viewport). */

    val send: ImageVector by lazy { icon("send", "M2 21 23 12 2 3v7l15 2-15 2v7z") }
    val target: ImageVector by lazy {
        icon("target", "M12 2a10 10 0 1 1 0 20 10 10 0 0 1 0-20zm0 2a8 8 0 1 0 0 16 8 8 0 0 0 0-16zm0 3a5 5 0 1 1 0 10 5 5 0 0 1 0-10zm0 2a3 3 0 1 0 0 6 3 3 0 0 0 0-6zm0 2.5a.5.5 0 1 1 0 1 .5.5 0 0 1 0-1z")
    }
    val history: ImageVector by lazy { icon("history", "M12 2a10 10 0 1 1 0 20 10 10 0 0 1 0-20zm0 2a8 8 0 1 0 0 16 8 8 0 0 0 0-16zm1 3v5.4l3.6 2.1-1 1.7L11 13.6V7h2z") }
    val users: ImageVector by lazy {
        icon("users", "M8 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm8 0a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM8 13c-3.3 0-6 1.8-6 4v3h12v-3c0-2.2-2.7-4-6-4zm8 0c-.6 0-1.1.1-1.7.2 1.1.9 1.7 2.1 1.7 3.8v3h6v-3c0-2.2-2.7-4-6-4z")
    }
    val account: ImageVector by lazy { icon("account", "M12 12a5 5 0 1 0 0-10 5 5 0 0 0 0 10zm0 2c-4.4 0-8 2.2-8 5v3h16v-3c0-2.8-3.6-5-8-5z") }
    val logout: ImageVector by lazy { icon("logout", "M10 3h9a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-9v-2h9V5h-9V3zm-.6 5.4L11 10H3v4h8l-1.6 1.6L10.8 17l5-5-5-5-1.4 1.4z") }
    val warning: ImageVector by lazy { icon("warning", "M12 2 1 21h22L12 2zm-1 7h2v6h-2V9zm0 8h2v2h-2v-2z") }
    val close: ImageVector by lazy { icon("close", "M18.3 5.7 12 12l6.3 6.3-1.4 1.4L10.6 13.4 4.3 19.7l-1.4-1.4L9.2 12 2.9 5.7l1.4-1.4 6.3 6.3 6.3-6.3z") }
    val check: ImageVector by lazy { icon("check", "M9 16.2 4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4z") }
    val plus: ImageVector by lazy { icon("plus", "M11 5h2v6h6v2h-6v6h-2v-6H5v-2h6V5z") }
    val refresh: ImageVector by lazy { icon("refresh", "M17.7 6.3A8 8 0 1 0 20 12h-2a6 6 0 1 1-1.8-4.2L13 11h8V3l-3.3 3.3z") }
    val trash: ImageVector by lazy { icon("trash", "M9 3h6l1 2h4v2H4V5h4l1-2zm-3 6h12l-1 12a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2L6 9zm4 2v9h2v-9h-2zm4 0v9h2v-9h-2z") }
    val edit: ImageVector by lazy { icon("edit", "M3 17.2V21h3.8l11-11-3.8-3.8-11 11zM20.7 7a1 1 0 0 0 0-1.4l-2.3-2.3a1 1 0 0 0-1.4 0l-1.8 1.8 3.8 3.8L20.7 7z") }
    val server: ImageVector by lazy {
        icon("server", "M20 13H4c-.55 0-1 .45-1 1v6c0 .55.45 1 1 1h16c.55 0 1-.45 1-1v-6c0-.55-.45-1-1-1zM7 19c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2zM20 3H4c-.55 0-1 .45-1 1v6c0 .55.45 1 1 1h16c.55 0 1-.45 1-1V4c0-.55-.45-1-1-1zM7 9c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2z")
    }
    val lock: ImageVector by lazy { icon("lock", "M7 10V7a5 5 0 0 1 10 0v3h1a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V11a1 1 0 0 1 1-1h1zm2 0h6V7a3 3 0 0 0-6 0v3z") }
    val shield: ImageVector by lazy { icon("shield", "M12 2 4 5v6c0 5 3.4 9.7 8 11 4.6-1.3 8-6 8-11V5l-8-3zm-1 13.6-3.6-3.6L8.8 10.6l2.2 2.2 4.2-4.2 1.4 1.4-5.6 5.6z") }
    val back: ImageVector by lazy { icon("back", "M20 11H7.8l5.6-5.6L12 4l-8 8 8 8 1.4-1.4L7.8 13H20v-2z") }
    val chevronDown: ImageVector by lazy { icon("chevronDown", "M7.41 8.59 12 13.17l4.59-4.58L18 10l-6 6-6-6 1.41-1.41z") }
    val poll: ImageVector by lazy { icon("poll", "M4 4h2v16H4V4zm5 6h2v10H9V10zm5-4h2v14h-2V6zm5 8h2v6h-2v-6z") }
    val ban: ImageVector by lazy { icon("ban", "M12 2a10 10 0 1 1 0 20 10 10 0 0 1 0-20zm-6.3 5.1A8 8 0 0 0 16.9 18.3L5.7 7.1zm1.4-1.4 11.2 11.2A8 8 0 0 0 7.1 5.7z") }
    val play: ImageVector by lazy { icon("play", "M8 5v14l11-7z") }
    val stop: ImageVector by lazy { icon("stop", "M6 6h12v12H6z") }
    val phone: ImageVector by lazy { icon("phone", "M6.6 10.8a15 15 0 0 0 6.6 6.6l2.2-2.2c.3-.3.7-.4 1-.2 1.1.4 2.3.6 3.6.6.6 0 1 .4 1 1V20c0 .6-.4 1-1 1A17 17 0 0 1 3 4c0-.6.4-1 1-1h3.5c.6 0 1 .4 1 1 0 1.3.2 2.5.6 3.6.1.3 0 .7-.2 1l-2.3 2.2z") }
    val copy: ImageVector by lazy { icon("copy", "M16 1H4c-1.1 0-2 .9-2 2v14h2V3h12V1zm3 4H8c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h11c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2zm0 16H8V7h11v14z") }
    val gear: ImageVector by lazy {
        icon("gear", "M19.4 13a7.9 7.9 0 0 0 0-2l2-1.5-2-3.5-2.4 1a7.7 7.7 0 0 0-1.7-1L15 3H9l-.3 2.5a7.7 7.7 0 0 0-1.7 1L4.6 5.5l-2 3.5L4.6 11a7.9 7.9 0 0 0 0 2l-2 1.5 2 3.5 2.4-1c.5.4 1.1.7 1.7 1L9 21h6l.3-2.5c.6-.3 1.2-.6 1.7-1l2.4 1 2-3.5-2-1.5zM12 15.5a3.5 3.5 0 1 1 0-7 3.5 3.5 0 0 1 0 7z")
    }
    val book: ImageVector by lazy { icon("book", "M4 3h13a2 2 0 0 1 2 2v16H6a2 2 0 0 1-2-2V3zm2 2v13h11V5H6zm2 2h7v2H8V7zm0 4h7v2H8v-2z") }
    val list: ImageVector by lazy { icon("list", "M4 5h16v2H4V5zm0 6h16v2H4v-2zm0 6h11v2H4v-2z") }
    val external: ImageVector by lazy { icon("external", "M14 3h7v7h-2V6.4l-8.3 8.3-1.4-1.4L17.6 5H14V3zM5 5h5v2H5v12h12v-5h2v7H3V5h2z") }
    val download: ImageVector by lazy { icon("download", "M12 3v10.6l3.3-3.3 1.4 1.4-5.7 5.7-5.7-5.7 1.4-1.4L10 13.6V3h2zM4 19h16v2H4v-2z") }
    val upload: ImageVector by lazy { icon("upload", "M12 15V4.4L8.7 7.7 7.3 6.3 13 0.6l5.7 5.7-1.4 1.4L14 4.4V15h-2zM4 19h16v2H4v-2z") }
    val clock: ImageVector by lazy { icon("clock", "M12 2a10 10 0 1 1 0 20 10 10 0 0 1 0-20zm0 2a8 8 0 1 0 0 16 8 8 0 0 0 0-16zm1 3v5.4l3.6 2.1-1 1.7L11 13.6V7h2z") }
    val link: ImageVector by lazy { icon("link", "M10.6 13.4a1 1 0 0 1 0-1.4l1.4-1.4a3 3 0 0 1 4.2 0l.7.7-1.4 1.4-.7-.7a1 1 0 0 0-1.4 0L12 13.4a1 1 0 0 1-1.4 0zM6.7 18.3a3 3 0 0 1 0-4.2l2-2 1.5 1.5-2 2a1 1 0 0 0 0 1.4l.7.7 1.4 1.4-.7.7a3 3 0 0 1-4.3 0l-.6-.5zM8.5 13.1l4.6-4.6 1.4 1.4-4.6 4.6-1.4-1.4z") }
}

private fun icon(name: String, d: String): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black))
        .build()
