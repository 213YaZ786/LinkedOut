package com.linkedout.app.feature.jobs

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.common.AppError
import com.linkedout.app.di.appModule
import com.linkedout.app.ui.theme.LinkedOutTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 85 (point 79's left item): Jobs' error and an offer's error on phone sizes, Robolectric's default and 1080x2400 at
 * 420 dpi. The message's centre must lie in the middle third of the room under the header (the header's bottom to the
 * page's bottom), measured as ErrorsCentredTest measures its share of the page.
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/feature/jobs/ErrorsCentredTest.kt#middleOf
 * not ported: emptyProfileIsInTheMiddle (in ErrorsCentredTest.kt#emptyProfileIsInTheMiddle)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ErrorsOnPhonesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // [header] is the text whose bottom opens the room: Jobs' "Filters" pill, the offer's pinned title.
    private fun assertInMiddleThird(text: String, header: String) {
        val page = compose.onRoot().getBoundsInRoot()
        val top = compose.onNodeWithText(header).getBoundsInRoot().bottom
        val bounds = compose.onNodeWithText(text).getBoundsInRoot()
        val middle = (bounds.top + bounds.bottom) / 2
        val room = page.bottom - top
        val share = (middle - top) / room
        println("MEASURED \"$text\" at $share of the room under \"$header\"")
        assertTrue("the message's centre sits at $share of the room under the header", share in (1f / 3f)..(2f / 3f))
    }

    private fun jobs() = compose.setContent {
        LinkedOutTheme(darkTheme = false, dynamicColor = false) {
            JobsContent(
                state = JobsUiState(searched = "nurse" to "France", error = AppError.Offline),
                saved = emptyList(), setKeywords = {}, setLocation = {}, search = {}, setFilters = {}, loadMore = {}, onOpenJob = {}
            )
        }
    }

    private fun offer() = compose.setContent {
        LinkedOutTheme(darkTheme = false, dynamicColor = false) {
            JobDetailContent(
                id = "1", state = JobDetailUiState(loading = false, detail = null, error = AppError.Offline), kept = false,
                onToggleSave = {}, onRetry = {}, onOpenCompany = { _, _ -> }
            )
        }
    }

    @Test
    fun jobsErrorOnRobolectricsDefault() {
        jobs()
        assertInMiddleThird("You are offline", "Filters")
    }

    @Test
    fun jobsErrorOn1080x2400() {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        jobs()
        assertInMiddleThird("You are offline", "Filters")
    }

    @Test
    fun offerErrorOnRobolectricsDefault() {
        offer()
        assertInMiddleThird("You are offline", "Offer")
    }

    @Test
    fun offerErrorOn1080x2400() {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        offer()
        assertInMiddleThird("You are offline", "Offer")
    }
}
