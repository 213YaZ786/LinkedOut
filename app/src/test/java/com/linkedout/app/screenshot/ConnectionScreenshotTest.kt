package com.linkedout.app.screenshot

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.network.HostThrottle
import com.linkedout.app.data.linkedin.LinkedInHost
import com.linkedout.app.feature.connection.ConnectionScreen
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Connection as drawn on a phone and a tablet, by day and by night: the bare pinned "Connection", no bar and no arrow,
 * LinkedIn's pane under it. Cases: ready, paused after a rate limit (a throttle given a refusal); the edge pictures at
 * 200 % text and on a 360 dp phone. The real ConnectionScreen is drawn, its throttle handed in.
 * Written as LinkedOut's own PostCardScreenshotTest (fixed data handed to the screen, the capture ScreenshotBase's)
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 * not ported: PostCardScreenshotTest's Koin start (the screen asks Koin for nothing once its throttle is given), its
 * posts, cards and banner
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ConnectionScreenshotTest : ScreenshotBase() {

    private val ready = HostThrottle()

    // An hour's pause asked by the host, so the picture never runs out of it.
    private val paused = HostThrottle().apply { penalise(LinkedInHost.HOST, retryAfterSeconds = 3_600) }

    @Test
    fun connection() = capture("connection") { ConnectionScreen(onBack = {}, throttle = ready) }

    @Test
    fun connectionEdge() = captureEdge("connection") { ConnectionScreen(onBack = {}, throttle = ready) }

    @Test
    fun connectionPaused() = capture("connection_paused") { ConnectionScreen(onBack = {}, throttle = paused) }

    @Test
    fun connectionPausedEdge() = captureEdge("connection_paused") { ConnectionScreen(onBack = {}, throttle = paused) }
}
