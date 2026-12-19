package com.linkedout.app.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.screenshot.ScreenshotBase
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The shared player's double tap mark (requests.md point 75), drawn by GlassVideo inside DarkGround as the viewer
 * draws it: the controls shown (no tap), then after a double tap on the right and on the left. The clock is held at
 * the mark's middle, as NameFieldDraftScreenshotTest holds its own: the circle half grown, the triangles lit one after
 * the other.
 * Ports:
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/NameFieldDraftScreenshotTest.kt#NameFieldDraftScreenshotTest
 * not ported: its dialog frames and edge pictures (platform: a player has no dialog)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class GlassVideoSeekScreenshotTest : ScreenshotBase() {

    @Before
    fun holdClock() {
        compose.mainClock.autoAdvance = false
    }

    @After
    fun releaseClock() {
        compose.mainClock.autoAdvance = true
    }

    private fun advance(ms: Long) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private fun doubleTapAt(fraction: Float) {
        advance(SETTLE_MS)
        compose.onRoot().performTouchInput { doubleClick(Offset(width * fraction, height * 0.35f)) }
        advance(MARK_MIDDLE_MS)
    }

    @Test
    fun controls() = capture("glass_video_seek_controls", interact = { advance(SETTLE_MS) }) { Player() }

    @Test
    fun right() = capture("glass_video_seek_right", interact = { doubleTapAt(0.8f) }) { Player() }

    // A film at 0:00 refuses a rewind: one forward first, the window run out, then the rewind.
    @Test
    fun left() = capture("glass_video_seek_left", interact = {
        doubleTapAt(0.8f)
        advance(WINDOW_OUT_MS)
        doubleTapAt(0.2f)
    }) { Player() }

    // The viewer's own frame: the night of the scheme around the player.
    @Composable
    private fun Player() {
        val context = LocalContext.current
        val player = remember { SafePlayer.build(context) }
        DisposableEffect(player) { onDispose { player.release() } }
        DarkGround {
            Box(Modifier.fillMaxSize()) {
                GlassVideo(player = player, muted = false, onMutedChange = {})
            }
        }
    }

    private companion object {
        // Longer than the controls' entrance.
        const val SETTLE_MS = 1_000L

        // Inside the 650 ms window, the controls gone, the circle and the triangles on their way.
        const val MARK_MIDDLE_MS = 400L

        // Past the window and the mark's fade.
        const val WINDOW_OUT_MS = 1_500L
    }
}
