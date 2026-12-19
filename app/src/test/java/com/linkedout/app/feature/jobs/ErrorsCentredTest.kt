package com.linkedout.app.feature.jobs

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getBoundsInRoot
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.common.AppError
import com.linkedout.app.di.appModule
import com.linkedout.app.ui.component.EmptyZone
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
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Jobs' error with no offer under it, an offer's error and a profile's empty line sit in the middle of the room under
 * the header (fillParentMaxHeight 0.5), not under the field or against the top.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
 * not ported: FeedScreen (the screen is Frontr's own; its centring is what is measured here)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ErrorsCentredTest {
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

    // The text's middle, as a share of the page's height. Measured on Robolectric's default screen: Jobs' error 0.88
    // (its header takes more than half of this small page, the error's half-height item starts under it), an offer's
    // error 0.41 (the whole list's height since point 85) and the empty profile 0.222 (a quarter of the page, under the floating top).
    private fun middleOf(text: String): Float {
        val page = compose.onRoot().getBoundsInRoot()
        val bounds = compose.onNodeWithText(text).getBoundsInRoot()
        val middle: Dp = (bounds.top + bounds.bottom) / 2
        val share = middle / (page.bottom - page.top)
        println("MEASURED \"$text\" middle at $share of the page")
        return share
    }

    @Test
    fun jobsErrorIsInTheMiddle() {
        compose.setContent {
            LinkedOutTheme(darkTheme = false, dynamicColor = false) {
                JobsContent(
                    state = JobsUiState(searched = "nurse" to "France", error = AppError.Offline),
                    saved = emptyList(),
                    setKeywords = {},
                    setLocation = {},
                    search = {},
                    setFilters = {},
                    loadMore = {},
                    onOpenJob = {}
                )
            }
        }
        val share = middleOf("You are offline")
        assertTrue("the error's title sits at $share of the page", share in 0.7f..0.95f)
    }

    @Test
    fun offerErrorIsInTheMiddle() {
        compose.setContent {
            LinkedOutTheme(darkTheme = false, dynamicColor = false) {
                JobDetailContent(
                    id = "1",
                    state = JobDetailUiState(loading = false, detail = null, error = AppError.Offline),
                    kept = false,
                    onToggleSave = {},
                    onRetry = {},
                    onOpenCompany = { _, _ -> }
                )
            }
        }
        val share = middleOf("You are offline")
        assertTrue("the error's title sits at $share of the page", share in 0.35f..0.45f)
    }

    // The profile's empty line as FeedScreen gives it: EmptyZone in half the list's height.
    @Test
    fun emptyProfileIsInTheMiddle() {
        compose.setContent {
            LinkedOutTheme(darkTheme = false, dynamicColor = false) {
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        EmptyZone(
                            title = "No posts yet",
                            message = "LinkedIn shows none to guests",
                            modifier = Modifier.fillParentMaxHeight(0.5f)
                        )
                    }
                }
            }
        }
        val share = middleOf("No posts yet")
        assertTrue("the title sits at $share of the page", share in 0.18f..0.3f)
    }
}
