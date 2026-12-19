package com.linkedout.app.ui.component

import android.os.Looper
import android.os.SystemClock
import java.time.Duration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.exoplayer.ExoPlayer
import java.io.FileNotFoundException
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.screenshot.ScreenshotBase
import java.net.InetAddress
import java.net.ServerSocket
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The shared player's failure text by day and its buffering mark (requests.md point 77, P8 and P10), drawn by GlassVideo
 * inside DarkGround as the viewer draws it. The failure is a real player whose data source cannot open its file; the
 * buffering is a real player given an address that accepts and never answers. The clock is held, as
 * GlassVideoSeekScreenshotTest holds its own, so the mark is drawn at the same moment of its loop.
 * Ports:
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/ui/component/GlassVideoSeekScreenshotTest.kt#GlassVideoSeekScreenshotTest
 * not ported: its double tap frames (platform: this test draws no tap)
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class GlassVideoStatesScreenshotTest : ScreenshotBase() {

    private var silent: ServerSocket? = null
    private val players = mutableListOf<ExoPlayer>()

    @Before
    fun holdClock() {
        compose.mainClock.autoAdvance = false
    }

    @After
    fun releaseClock() {
        silent?.close()
        compose.mainClock.autoAdvance = true
    }

    private fun advance(ms: Long) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    // The player of the picture being drawn: its state arrives on the main looper, which a test must run itself.
    // Media3's runLooperUntil: a timeout on the wall clock, then the looper's next task until the condition holds. In
    // Robolectric's paused mode the clock moves only when told to, so when no task is due the clock is advanced a little,
    // and the playback thread's delayed work (ExoPlayer's next doSomeWork) comes due.
    // https://github.com/androidx/media/blob/release/libraries/test_utils_robolectric/src/main/java/androidx/media3/test/utils/robolectric/RobolectricUtil.java#runLooperUntil
    // not ported: ThreadTestUtil.unblockThreadsWaitingForProgressOnCurrentLooper (platform: no test thread waits on this looper)
    private fun waitFor(afterMs: Long = SETTLE_MS, condition: (ExoPlayer) -> Boolean) {
        val current = players.last()
        val looper = Looper.getMainLooper()
        val shadowLooper = shadowOf(looper)
        val timeoutMs = 40_000L
        val maxTimeDiffMs = 10L
        val timeoutTimeMs = System.currentTimeMillis() + timeoutMs
        while (!condition(current)) {
            check(System.currentTimeMillis() < timeoutTimeMs) { "The player never reached the state of the picture" }
            val nextTaskTime = shadowLooper.nextScheduledTaskTime
            if (!nextTaskTime.isZero && nextTaskTime.toMillis() <= SystemClock.elapsedRealtime() + maxTimeDiffMs) {
                shadowLooper.runOneTask()
            } else {
                shadowLooper.idleFor(Duration.ofMillis(10))
                Thread.sleep(5)
            }
        }
        advance(afterMs)
    }

    // A file that cannot be opened: the data source throws FileNotFoundException, a cause DefaultLoadErrorHandlingPolicy
    // never retries (getRetryDelayMsFor gives C.TIME_UNSET through isAnyCauseNonRetriable), so the error comes at once.
    // A refused connection is retried for seconds first, and the error then comes at a time the suite does not control.
    // https://github.com/androidx/media/blob/release/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/upstream/DefaultLoadErrorHandlingPolicy.java#getRetryDelayMsFor
    @Test
    fun failure() = capture(
        "glass_video_failure",
        interact = { waitFor { it.playerError != null } }
    ) { Film(source = "http://nobody.invalid/notafilm.mp4", dataSourceFactory = NotFound) }

    // The data source of the failure: open() always throws FileNotFoundException.
    private object NotFound : DataSource.Factory {
        override fun createDataSource(): DataSource = object : DataSource {
            override fun addTransferListener(transferListener: TransferListener) = Unit
            override fun open(dataSpec: DataSpec): Long = throw FileNotFoundException(dataSpec.uri.toString())
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int = C.RESULT_END_OF_INPUT
            override fun getUri(): Uri? = null
            override fun close() = Unit
        }
    }

    @Test
    fun buffering() {
        val server = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        silent = server
        Thread { while (!server.isClosed) runCatching { server.accept() } }.apply { isDaemon = true }.start()
        capture(
            "glass_video_buffering",
            // The controls leave after their wait while a film buffers to play: the mark shows alone.
            interact = { waitFor(afterMs = CONTROLS_GONE_MS) { it.playbackState == Player.STATE_BUFFERING } }
        ) { Film(source = "http://127.0.0.1:${server.localPort}/never.mp4") }
    }

    // The viewer's own frame, as GlassVideoSeekScreenshotTest#Player draws it:
    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/ui/component/GlassVideoSeekScreenshotTest.kt#Player
    @Composable
    private fun Film(source: String, dataSourceFactory: DataSource.Factory? = null) {
        val context = LocalContext.current
        val player = remember {
            SafePlayer.build(context, dataSourceFactory).also {
                it.setMediaItem(MediaItem.fromUri(source))
                it.prepare()
                it.play()
                players.add(it)
            }
        }
        DisposableEffect(player) { onDispose { player.release() } }
        DarkGround {
            Box(Modifier.fillMaxSize()) {
                GlassVideo(player = player, muted = false, onMutedChange = {})
            }
        }
    }

    private companion object {
        // Longer than the controls' entrance and the failure's fade.
        const val SETTLE_MS = 1_000L

        // Past the controls' wait of three seconds and their exit.
        const val CONTROLS_GONE_MS = 5_000L
    }
}
