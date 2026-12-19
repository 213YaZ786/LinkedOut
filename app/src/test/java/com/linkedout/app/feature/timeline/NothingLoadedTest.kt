package com.linkedout.app.feature.timeline

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.common.AppError
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Home with nothing loaded says "Nothing could be loaded", the headline most errors share, and Try again, which asks
 * for a refresh.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class NothingLoadedTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theMostSharedHeadlineAndTryAgain() {
        var retried = 0
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) {
                    NothingLoaded(
                        errors = listOf(AppError.Offline, AppError.DnsFailure("a"), AppError.Offline),
                        onRetry = { retried++ }
                    )
                }
            }
        }
        compose.onNodeWithText("Nothing could be loaded").assertExists()
        compose.onNodeWithText("You are offline").assertExists()
        compose.onNodeWithText("Try again").performClick()
        assertEquals(1, retried)
    }
}
