package com.linkedout.app.ui.component

import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.net.ServerSocket
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The shared player's states (requests.md point 77, P7 to P9): the screen kept on only while a film plays, the buffering
 * mark when the state is buffering and the player is to play, the tap layer's description and its click.
 * A real ExoPlayer cannot play under Robolectric (no decoder), so the screen flag and the mark's rule are tested
 * through the hoisted composables GlassVideo calls (UpdatePlaybackStatus, BufferingView), and a real player kept
 * buffering by a server that never answers checks the mark inside GlassVideo itself.
 * Ports:
 * https://github.com/androidx/media/blob/release/libraries/ui/src/main/java/androidx/media3/ui/PlayerView.java#updateBuffering
 * https://github.com/androidx/media/blob/release/libraries/ui/src/main/java/androidx/media3/ui/PlayerView.java#updateContentDescription
 * https://github.com/mpv-android/mpv-android/blob/master/app/src/main/java/is/xyz/mpv/MPVActivity.kt#L1722-L1731
 * not ported: PlayerView's other updates, shutter, artwork and ad overlay (platform: a film has none of them)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class GlassVideoStatesTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var player: ExoPlayer? = null
    private var silent: ServerSocket? = null

    @Before
    fun holdClock() {
        compose.mainClock.autoAdvance = false
    }

    @After
    fun tearDown() {
        player?.release()
        silent?.close()
        compose.mainClock.autoAdvance = true
    }

    private fun advance(ms: Long) {
        compose.waitForIdle()
        // A change made by the test shows at the next frame: never less than three.
        compose.mainClock.advanceTimeBy(maxOf(ms, 50L))
        compose.waitForIdle()
    }

    private fun showPlayer(): ExoPlayer {
        val built = SafePlayer.build(compose.activity)
        player = built
        compose.activity.setContent {
            MaterialTheme {
                Box(Modifier.fillMaxSize()) {
                    GlassVideo(player = built, muted = false, onMutedChange = {})
                }
            }
        }
        advance(0)
        return built
    }

    // A server that accepts and never answers keeps the player buffering.
    private fun neverAnswers(built: ExoPlayer) {
        val server = ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())
        silent = server
        Thread { while (!server.isClosed) runCatching { server.accept() } }.apply { isDaemon = true }.start()
        built.setMediaItem(MediaItem.fromUri("http://127.0.0.1:${server.localPort}/never.mp4"))
        built.prepare()
    }

    @Test
    fun theScreenStaysOnWhileItPlaysAndOnlyThen() {
        var paused by mutableStateOf(false)
        var shown by mutableStateOf(true)
        var host: View? = null
        compose.activity.setContent {
            Box(Modifier.fillMaxSize()) {
                host = LocalView.current
                if (shown) UpdatePlaybackStatus(paused)
            }
        }
        advance(0)
        assertEquals(true, host!!.keepScreenOn)
        paused = true
        advance(0)
        assertEquals(false, host!!.keepScreenOn)
        paused = false
        advance(0)
        assertEquals(true, host!!.keepScreenOn)
        shown = false
        advance(0)
        assertEquals(false, host!!.keepScreenOn)
    }

    @Test
    fun theBufferingMarkShowsWhenBufferingAndToPlay() {
        var state by mutableStateOf(Player.STATE_BUFFERING)
        var toPlay by mutableStateOf(true)
        compose.activity.setContent { BufferingView(state, toPlay) }
        advance(0)
        compose.onNodeWithTag(BUFFERING_VIEW_TAG).assertExists()
        toPlay = false
        advance(0)
        compose.onNodeWithTag(BUFFERING_VIEW_TAG).assertDoesNotExist()
        toPlay = true
        state = Player.STATE_READY
        advance(0)
        compose.onNodeWithTag(BUFFERING_VIEW_TAG).assertDoesNotExist()
        state = Player.STATE_IDLE
        advance(0)
        compose.onNodeWithTag(BUFFERING_VIEW_TAG).assertDoesNotExist()
    }

    @Test
    fun aRealPlayerBufferingShowsTheMarkAndPauseHidesIt() {
        val built = showPlayer()
        compose.onNodeWithTag(BUFFERING_VIEW_TAG).assertDoesNotExist()
        neverAnswers(built)
        built.play()
        waitForState(Player.STATE_BUFFERING)
        compose.onNodeWithTag(BUFFERING_VIEW_TAG).assertExists()
        built.pause()
        advance(0)
        compose.onNodeWithTag(BUFFERING_VIEW_TAG).assertDoesNotExist()
    }

    private fun waitForState(wanted: Int) {
        for (attempt in 1..100) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            if (player!!.playbackState == wanted) break
            Thread.sleep(20)
        }
        advance(0)
    }

    // PlayerView.shouldShowControllerIndefinitely: a film buffering to play loses its controls after the wait, a paused one keeps them.
    // https://github.com/androidx/media/blob/release/libraries/ui/src/main/java/androidx/media3/ui/PlayerView.java#shouldShowControllerIndefinitely
    @Test
    fun theControlsLeaveWhileBufferingToPlayAndStayWhilePaused() {
        val built = showPlayer()
        advance(5_000)
        compose.onNodeWithContentDescription("Hide player controls").assertExists()
        neverAnswers(built)
        built.play()
        waitForState(Player.STATE_BUFFERING)
        compose.onNodeWithContentDescription("Hide player controls").assertExists()
        advance(5_000)
        compose.onNodeWithContentDescription("Show player controls").assertExists()
        compose.onNodeWithTag(BUFFERING_VIEW_TAG).assertExists()
    }

    // Util.shouldShowPlayButton: Pause while buffering to play, Play when playWhenReady is false.
    // https://github.com/androidx/media/blob/release/libraries/common/src/main/java/androidx/media3/common/util/Util.java#shouldShowPlayButton
    @Test
    fun theCentreButtonReadsPauseWhileBufferingToPlayAndPlayOtherwise() {
        val built = showPlayer()
        compose.onNodeWithContentDescription("Play").assertExists()
        compose.onNodeWithContentDescription("Pause").assertDoesNotExist()
        neverAnswers(built)
        built.play()
        waitForState(Player.STATE_BUFFERING)
        compose.onNodeWithContentDescription("Pause").assertExists()
        compose.onNodeWithContentDescription("Play").assertDoesNotExist()
        built.pause()
        advance(0)
        compose.onNodeWithContentDescription("Play").assertExists()
    }

    // Util.handlePlayPauseButtonAction: the play action when Play shows, the pause action otherwise.
    // https://github.com/androidx/media/blob/release/libraries/common/src/main/java/androidx/media3/common/util/Util.java#handlePlayPauseButtonAction
    @Test
    fun theCentreButtonTapCallsTheMatchingAction() {
        val built = showPlayer()
        neverAnswers(built)
        compose.onNodeWithContentDescription("Play").performSemanticsAction(SemanticsActions.OnClick)
        waitForState(Player.STATE_BUFFERING)
        assertEquals(true, built.playWhenReady)
        compose.onNodeWithContentDescription("Pause").performSemanticsAction(SemanticsActions.OnClick)
        advance(0)
        assertEquals(false, built.playWhenReady)
    }

    @Test
    fun theTapLayerSaysWhatItDoesAndItsClickToggles() {
        showPlayer()
        compose.onNodeWithContentDescription("Hide player controls").assertExists()
        compose.onNodeWithContentDescription("Hide player controls").performSemanticsAction(SemanticsActions.OnClick)
        advance(1_000)
        compose.onNodeWithContentDescription("Show player controls").assertExists()
        compose.onNodeWithContentDescription("Hide player controls").assertDoesNotExist()
        compose.onNodeWithContentDescription("Show player controls").performSemanticsAction(SemanticsActions.OnClick)
        advance(1_000)
        compose.onNodeWithContentDescription("Hide player controls").assertExists()
    }
}
