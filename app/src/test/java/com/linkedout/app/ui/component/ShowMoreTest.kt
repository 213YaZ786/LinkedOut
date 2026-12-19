package com.linkedout.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.model.Post
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.di.appModule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * Bluesky's MAX_POST_LINES rule on a card's text
 * (https://github.com/bluesky-social/social-app/blob/main/src/lib/constants.ts#MAX_POST_LINES): showsMoreAction's
 * states, then the real PostCard folded at 25 lines with Show more, opened in place with Show less, kept by its saved
 * state, and whole with no action on the post's own page (limitLines false) or when the text fits. Ported from Frontr's
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/ui/component/ShowMoreTest.kt#ShowMoreTest
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36], qualifiers = "w411dp-h914dp-420dpi")
class ShowMoreTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    @Test
    fun `folded, the action shows only when the text overflows`() {
        assertTrue(showsMoreAction(expanded = false, lineCount = MAX_POST_LINES, hasSupportingTextOverflowed = true))
        assertFalse(showsMoreAction(expanded = false, lineCount = 3, hasSupportingTextOverflowed = false))
        assertFalse(showsMoreAction(expanded = false, lineCount = MAX_POST_LINES, hasSupportingTextOverflowed = false))
    }

    @Test
    fun `opened, the action stays while the text is longer than the limit`() {
        assertTrue(showsMoreAction(expanded = true, lineCount = MAX_POST_LINES + 1, hasSupportingTextOverflowed = false))
        assertFalse(showsMoreAction(expanded = true, lineCount = MAX_POST_LINES, hasSupportingTextOverflowed = false))
        assertFalse(showsMoreAction(expanded = true, lineCount = 4, hasSupportingTextOverflowed = false))
    }

    // showsMoreAction with a limit of its own (point 89), Frontr's ShowMoreTest:
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/ui/component/ShowMoreTest.kt#ShowMoreTest
    @Test
    fun `a profile's about passes its own limit of 4 lines`() {
        assertTrue(showsMoreAction(expanded = false, lineCount = 4, hasSupportingTextOverflowed = true, limit = 4))
        assertTrue(showsMoreAction(expanded = true, lineCount = 5, hasSupportingTextOverflowed = false, limit = 4))
        assertFalse(showsMoreAction(expanded = true, lineCount = 4, hasSupportingTextOverflowed = false, limit = 4))
        assertFalse(showsMoreAction(expanded = true, lineCount = 5, hasSupportingTextOverflowed = false))
    }

    @Test
    fun `the limit is Bluesky's 25 lines`() = assertEquals(25, MAX_POST_LINES)

    private fun post(lines: Int) = Post(
        id = "73920000000000$lines",
        authorHandle = "sundarpichai",
        authorName = "Sundar Pichai",
        text = "A long post\n\n" + (1..lines).joinToString("\n") { "Line $it of the body" },
        publishedAtMillis = 0L,
        permalink = "https://www.linkedin.com/posts/sundarpichai_activity-73920000000000$lines-abcd"
    )

    @Test
    fun `a card longer than 25 lines folds, opens in place and folds back`() {
        val restore = StateRestorationTester(compose)
        restore.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        PostCard(post = post(40), onClick = {}, onOpenLink = {}, onDownload = {})
                    }
                }
            }
        }
        compose.onNodeWithText("Show more").assertExists()
        compose.onNodeWithText("Show more").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Show less").assertExists()
        assertTrue(compose.onAllNodesWithText("Show more").fetchSemanticsNodes().isEmpty())

        // Opened stays opened through a recreation (rememberSaveable per post).
        restore.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Show less").assertExists()

        compose.onNodeWithText("Show less").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Show more").assertExists()
    }

    @Test
    fun `a text that fits and the post's own page carry no action`() {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        PostCard(post = post(10), onClick = {}, onOpenLink = {}, onDownload = {})
                        PostCard(post = post(40), onClick = {}, onOpenLink = {}, onDownload = {}, limitLines = false)
                    }
                }
            }
        }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Show more").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Show less").fetchSemanticsNodes().isEmpty())
    }
}
