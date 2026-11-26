package com.infinityat0.minesweeper.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Drives the real Compose UI on the JVM. Screenshots land in
 * app/build/screenshots/ for a quick visual check without an emulator.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MinesweeperScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun firstTapOpensTheBoard() {
        compose.setContent { MinesweeperTheme { MinesweeperScreen() } }
        compose.onNodeWithText("Easy").performClick()
        compose.onAllNodesWithContentDescription("Row 1, column 1: covered")[0].assertExists()
        snapshot("start")

        compose.onNodeWithContentDescription("Row 5, column 5: covered").performClick()
        val covered = compose.onAllNodesWithContentDescription("covered", substring = true)
            .fetchSemanticsNodes().size
        assertTrue("first tap uncovers at least its 3×3 area", covered <= 81 - 9)
        snapshot("after-first-tap")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xxhdpi")
    fun hardBoardInDarkMode() {
        compose.setContent { MinesweeperTheme(dark = true) { MinesweeperScreen() } }
        compose.onNodeWithText("Hard").performClick()
        compose.onNodeWithContentDescription("Row 8, column 15: covered").performClick()
        snapshot("hard-dark")
        compose.onNodeWithText("Easy").performClick()
    }

    /** Draws the activity's window into a PNG (captureToImage() hangs under Robolectric). */
    private fun snapshot(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
