package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.LocalDockPadding
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.ScrollUpButton
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * DRAFT for the user's yes (requests.md point 61), nothing of app/src/main changes: the back to the top button centred
 * at the bottom, above the dock, for either hand. Home scrolled into its posts (the capsule is out of sight, the first
 * card cut at the top), the real ScrollUpButton (TimelineScreen.kt:534) with its arrow alone, then in its extended form
 * "12 new". Today the button is aligned BottomEnd; the draft aligns it BottomCenter, 16 dp over the dock's room.
 * Pictures: up_button_arrow_draft, up_button_new_draft (phone and tablet, light and dark), with _edge_font200 and
 * _edge_narrow. The dock is not drawn (FloatingDock needs the app's navigation): its room is LocalDockPadding's, which
 * is 0 here, so a 72 dp stand-in is added; in a picture the button has no glass backdrop and draws filled, as
 * FloatingRoundButton does without one.
 * Ported from HomeTopDraftScreenshotTest (its Koin start, its sample cards, its capture and captureEdge pairs):
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/test/java/com/linkedout/app/screenshot/HomeTopDraftScreenshotTest.kt#HomeTopDraftScreenshotTest
 * not ported: the header row, the alert, FeedPill and Age, AlertAction, WarningRounded (not part of this point)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class UpButtonDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The card writes the age against the clock, so the posts are dated from it.
    private val now = System.currentTimeMillis()

    private val posts = listOf(
        Post(
            id = "7392000000000000001", authorHandle = "sundarpichai", authorName = "Sundar Pichai",
            text = "Excited to share what the team has been building this year. More soon.",
            publishedAtMillis = now - 2 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
            stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
        ),
        Post(
            id = "7392000000000000002", authorHandle = "microsoft", authorName = "Microsoft",
            text = "Three things we learned shipping accessibility features to a billion people.",
            publishedAtMillis = now - 26 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/microsoft_activity-7392000000000000002-efgh",
            stats = PostStats(replies = 41, reposts = 97, likes = 2_100)
        ),
        Post(
            id = "7392000000000000003", authorHandle = "satyanadella", authorName = "Satya Nadella",
            text = "A good week for the people building with our tools. Thank you to every team.",
            publishedAtMillis = now - 3 * 24 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/satyanadella_activity-7392000000000000003-ijkl",
            stats = PostStats(replies = 20, reposts = 64, likes = 1_450)
        ),
        Post(
            id = "7392000000000000004", authorHandle = "googledeepmind", authorName = "Google DeepMind",
            text = "Our newest research on reading long documents is now open to everyone.",
            publishedAtMillis = now - 5 * 24 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/googledeepmind_activity-7392000000000000004-mnop",
            stats = PostStats(replies = 33, reposts = 80, likes = 1_900)
        )
    )

    @Test
    fun arrow() = capture("up_button_arrow_draft") { Scrolled(text = null) }

    @Test
    fun arrowEdge() = captureEdge("up_button_arrow_draft") { Scrolled(text = null) }

    @Test
    fun newPosts() = capture("up_button_new_draft") { Scrolled(text = "12 new") }

    @Test
    fun newPostsEdge() = captureEdge("up_button_new_draft") { Scrolled(text = "12 new") }

    // Home inside its posts, the button over them at the bottom centre.
    @Composable
    private fun Scrolled(text: String?) {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.systemBarsPadding().padding(horizontal = LocalReadableInset.current).offset(y = (-96).dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                posts.forEach { PostCard(post = it, onClick = {}, onOpenLink = {}, onDownload = {}) }
            }
            ScrollUpButton(
                visible = true,
                icon = LinkedOutIcons.ArrowUp,
                text = text,
                label = if (text != null) "12 new posts above, back to the top" else "Back to the top",
                onClick = {},
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .systemBarsPadding()
                    .padding(bottom = LocalDockPadding.current + 72.dp + 16.dp)
            )
        }
    }
}
