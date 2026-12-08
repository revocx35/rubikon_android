package io.github.revocx35.rubikon

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import io.github.revocx35.rubikon.ui.FoldInfo
import io.github.revocx35.rubikon.ui.FoldSplit
import io.github.revocx35.rubikon.ui.components.Badge
import io.github.revocx35.rubikon.ui.components.BadgeTone
import io.github.revocx35.rubikon.ui.components.BrandMark
import io.github.revocx35.rubikon.ui.components.EmptyState
import io.github.revocx35.rubikon.ui.components.Panel
import io.github.revocx35.rubikon.ui.components.StatCard
import io.github.revocx35.rubikon.ui.theme.RubikonTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.compose.material3.Text

/**
 * The shared building blocks render with the web UI's text: the panel title is uppercased, the dark palette
 * resolves without a system dark-mode flag, and a folded window splits into its two labelled halves.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ComponentsRenderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun panelsStatsAndBadgesRender() {
        compose.setContent {
            RubikonTheme {
                Column {
                    BrandMark()
                    Panel(title = "Queue") {
                        StatCard("3", "found")
                        Badge("queued", BadgeTone.Run)
                        EmptyState("Nothing here yet.")
                    }
                }
            }
        }
        compose.onNodeWithText("QUEUE").assertIsDisplayed()
        compose.onNodeWithText("FOUND").assertIsDisplayed()
        compose.onNodeWithText("queued").assertIsDisplayed()
        compose.onNodeWithText("Nothing here yet.").assertIsDisplayed()
    }

    @Test
    fun aFoldedWindowShowsBothHalves() {
        val info = FoldInfo(widthDp = 880, heightDp = 900, verticalHinge = true, hingeCenterDp = 440f, hingeWidthDp = 8f, separating = true)
        compose.setContent {
            RubikonTheme {
                FoldSplit(info, listWidth = 360, list = {
                    Text("LEFT HALF", Modifier.padding(8.dp).fillMaxSize())
                }, detail = {
                    Text("RIGHT HALF", Modifier.padding(8.dp).fillMaxSize())
                })
            }
        }
        compose.onNodeWithText("LEFT HALF").assertIsDisplayed()
        compose.onNodeWithText("RIGHT HALF").assertIsDisplayed()
    }
}
