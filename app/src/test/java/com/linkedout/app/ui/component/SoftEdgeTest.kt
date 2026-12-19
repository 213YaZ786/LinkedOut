package com.linkedout.app.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The soft edges' ramp (requests.md point 97): an opaque box drawn under softTopEdge and softBottomEdge, its alpha
 * read down one column. Haze's easedVerticalGradient, eased in and out:
 * https://raw.githubusercontent.com/chrisbanes/haze/main/sample/shared/src/commonMain/kotlin/dev/chrisbanes/haze/sample/Gradient.kt#easedVerticalGradient
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SoftEdgeTest {

    @get:Rule val compose = createComposeRule()

    private val edge = 40
    private val length = 48

    // One alpha per pixel row; the density is read from the bitmap so a dp is never assumed to be a pixel.
    private fun column(top: Boolean, strength: Float): List<Float> {
        compose.setContent {
            val m = if (top) Modifier.softTopEdge({ edge.dp }, { strength })
            else Modifier.softBottomEdge({ edge.dp }, { strength })
            // The capture is opaque: black at mask m over white reads red = 255 * (1 - m).
            Box(Modifier.size(100.dp, 300.dp).background(Color.White)) {
                Box(Modifier.size(100.dp, 300.dp).then(m).background(Color.Black))
            }
        }
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        val px = bitmap.height / 300f
        return (0 until 300).map {
            1f - android.graphics.Color.red(bitmap.getPixel(bitmap.width / 2, (it * px + px / 2).toInt())) / 255f
        }
    }

    private fun near(expected: Float, actual: Float) = assertEquals(expected, actual, 0.1f)

    @Test
    fun `the top edge is clear at the header and whole 48 dp below it`() {
        val a = column(top = true, strength = 1f)
        near(0f, a[edge - 1])
        near(0.5f, a[edge + length / 2])
        near(1f, a[edge + length])
        near(1f, a[250])
    }

    @Test
    fun `the top edge at strength 0 erases nothing`() {
        assertTrue(column(top = true, strength = 0f).all { it > 0.99f })
    }

    @Test
    fun `the bottom edge mirrors the top edge`() {
        val a = column(top = false, strength = 1f)
        val end = 300 - edge
        near(0f, a[end])
        near(0.5f, a[end - length / 2])
        near(1f, a[end - length])
        near(1f, a[20])
    }

    // Same check as the top edge's, one content per test: FadedEdgeBox draws its bottom gradient only while it scrolls
    // https://raw.githubusercontent.com/android/snippets/main/compose/snippets/src/main/java/com/example/compose/snippets/graphics/GraphicsModifiersSnippets.kt#FadedEdgeBox
    @Test
    fun `the bottom edge at strength 0 erases nothing`() {
        assertTrue(column(top = false, strength = 0f).all { it > 0.99f })
    }

    @Test
    fun `the ramp rises with flat ends`() {
        val a = column(top = true, strength = 1f)
        val ramp = a.subList(edge, edge + length + 1)
        assertTrue(ramp.zipWithNext().all { (x, y) -> y >= x - 0.01f })
        // A straight ramp gains 4/48 of the way in 4 dp; the eased one gains well less at both ends.
        val straight = 4f / length
        assertTrue(ramp[4] - ramp[0] < straight * 0.7f)
        assertTrue(ramp[length] - ramp[length - 4] < straight * 0.7f)
    }
}
