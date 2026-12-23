package com.linkedout.app.feature.accounts

import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.model.FollowedAccount
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.screenshot.ScreenshotBase
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Point 102: the floating "New folder" keeps its shape over the list, read on the drawn FoldersContent by day and by
 * night, the folders running under the button. A pixel of the button's pane near its left end, beside the label,
 * differs from the page's pixel just outside it at the same height.
 * The page is FoldersScreenshotTest's, with more folders:
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/test/java/com/linkedout/app/screenshot/FoldersScreenshotTest.kt#Page
 * The pixels are read from captureToImage, as androidx's SurfaceTest reads a drawn node
 * https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/androidDeviceTest/kotlin/androidx/compose/material3/SurfaceTest.kt
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FoldersButtonShapeTest : ScreenshotBase() {

    private val folders = listOf(FollowedAccount.MAIN) + (1..20).map { "Folder $it" }

    @Composable
    private fun Page() {
        FoldersContent(
            rows = emptyList(),
            folders = folders,
            open = null,
            snapFraction = null,
            onSnapFraction = {},
            onToggle = {},
            onRename = {},
            onDelete = {},
            onFile = { _, _ -> },
            onCreate = {}
        )
    }

    @Test
    fun theNewFolderButtonKeepsItsShapeOverTheList() {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        val read = listOf(false, true).map { night ->
            compose.activity.setContent {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    val settings = Settings(themeMode = if (night) ThemeMode.DARK else ThemeMode.LIGHT)
                    LinkedOutSurface(settings, dynamicColor = false) {
                        key(night) { Page() }
                    }
                }
            }
            compose.waitForIdle()
            val picture = compose.onRoot().captureToImage().asAndroidBitmap()
            val button = compose.onNode(hasText("New folder") and hasClickAction()).fetchSemanticsNode().boundsInRoot
            val cards = compose.onAllNodes(hasContentDescription(", closed", substring = true)).fetchSemanticsNodes()
            assertTrue("the list runs under the button", cards.any { it.boundsInRoot.overlaps(button) })
            val density = compose.activity.resources.displayMetrics.density
            val y = button.center.y.roundToInt()
            val inside = picture.getPixel((button.left + 8 * density).roundToInt(), y)
            val outside = picture.getPixel((button.left - 4 * density).roundToInt(), y)
            val difference = listOf(16, 8, 0).fold(0) { most, shift ->
                max(most, abs((inside shr shift and 0xFF) - (outside shr shift and 0xFF)))
            }
            val line = "${if (night) "night" else "day"} inside #${Integer.toHexString(inside)} " +
                "outside #${Integer.toHexString(outside)} difference $difference"
            println(line)
            line to difference
        }
        assertTrue(read.joinToString("; ") { it.first }, read.all { it.second >= 8 })
    }
}
