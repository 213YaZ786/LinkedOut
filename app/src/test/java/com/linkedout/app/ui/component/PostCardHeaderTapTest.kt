package com.linkedout.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Post
import com.linkedout.app.di.appModule
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.glass.rememberGlassLook
import com.linkedout.app.ui.theme.LinkedOutTheme
import org.junit.After
import org.junit.Assert.assertEquals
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
 * A tap on a post card's name row or photo opens its author (a person's profile, a company's page), the rest of the
 * card opens the post. Set up as PostCardScreenshotTest (Koin with the app's module, the theme and glass look around
 * the card), then one click on the name, the photo or the text, what was called counted. Ported from Frontr's test
 * of the same name (local checkout, commit 612ceac) and its behaviour from
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/post/PostDetailScreen.kt#PostDetailScreen
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class PostCardHeaderTapTest {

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

    private val person = Post(
        id = "7392000000000000001",
        authorHandle = "sundarpichai",
        authorName = "Sundar Pichai",
        text = "Excited to share what the team has been building this year.",
        publishedAtMillis = 0L,
        permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd"
    )

    private val company = person.copy(
        id = "7392000000000000002",
        authorHandle = "microsoft",
        authorKind = AccountKind.COMPANY,
        authorName = "Microsoft",
        text = "Three things we learned shipping accessibility features."
    )

    private val opened = mutableListOf<Pair<String, AccountKind>>()
    private var clicks = 0

    private fun show(card: Post, withProfile: Boolean) {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutTheme(darkTheme = false, dynamicColor = false) {
                    val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                    CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                        PostCard(
                            post = card,
                            onClick = { clicks++ },
                            onOpenLink = {},
                            onDownload = {},
                            onOpenProfile = if (withProfile) { handle, kind -> opened += handle to kind } else null
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text, useUnmergedTree = true).performClick()
        compose.waitForIdle()
    }

    @Test
    fun nameTapOpensTheProfileAndNotThePost() {
        show(person, withProfile = true)
        tap("Sundar Pichai")
        assertEquals(listOf("sundarpichai" to AccountKind.PERSON), opened)
        assertEquals(0, clicks)
    }

    @Test
    fun nameTapOnACompanyOpensTheCompanyPage() {
        show(company, withProfile = true)
        tap("Microsoft")
        assertEquals(listOf("microsoft" to AccountKind.COMPANY), opened)
        assertEquals(0, clicks)
    }

    @Test
    fun photoTapOpensTheProfileAndNotThePost() {
        show(person, withProfile = true)
        // The photo is left of the name inside the same row: a click 30 px before the name's start lands on it.
        compose.onNodeWithText("Sundar Pichai", useUnmergedTree = true).performTouchInput { click(Offset(-30f, centerY)) }
        compose.waitForIdle()
        assertEquals(listOf("sundarpichai" to AccountKind.PERSON), opened)
        assertEquals(0, clicks)
    }

    @Test
    fun textTapOpensThePost() {
        show(person, withProfile = true)
        tap("Excited to share what the team has been building this year.")
        assertEquals(emptyList<Pair<String, AccountKind>>(), opened)
        assertEquals(1, clicks)
    }

    @Test
    fun withoutProfileTheHeaderOpensThePost() {
        show(person, withProfile = false)
        tap("Sundar Pichai")
        assertEquals(emptyList<Pair<String, AccountKind>>(), opened)
        assertEquals(1, clicks)
    }
}
