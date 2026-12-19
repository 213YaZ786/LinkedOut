package com.linkedout.app.feature.connection

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.network.HostThrottle
import com.linkedout.app.data.linkedin.LinkedInHost
import com.linkedout.app.ui.theme.LinkedOutTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * "Paused after a rate limit" leaves when the pause ends: the screen watches the throttle (produceState) on the
 * test's main clock, advanced past the cooldown.
 * https://github.com/androidx/androidx/blob/androidx-main/compose/runtime/runtime/samples/src/main/java/androidx/compose/runtime/samples/ProduceStateSamples.kt#ProduceState
 * not ported: ProduceStateSampleViewModel, Person, UiState (the sample's own model)
 * not ported: ProduceStateAwaitDispose (the sample's second function)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ConnectionPauseTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pausedLeavesWhenTheCooldownEnds() {
        // The throttle counts real milliseconds: one second asked, the test clock then runs past it.
        val throttle = HostThrottle().apply { penalise(LinkedInHost.HOST, retryAfterSeconds = 1) }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            LinkedOutTheme(darkTheme = false, dynamicColor = false) { ConnectionScreen(onBack = {}, throttle = throttle) }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.onAllNodesWithText("Paused after a rate limit").assertCountEquals(1)

        Thread.sleep(1_200)
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onAllNodesWithText("Paused after a rate limit").assertCountEquals(0)
        compose.onAllNodesWithText("Ready").assertCountEquals(1)
    }
}
