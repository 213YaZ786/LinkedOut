package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.Post
import com.linkedout.app.di.appModule
import com.linkedout.app.ui.component.PostCard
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
 * Requests.md point 56: the handle shrinks, the time stays, as Bluesky's PostMeta lets the handle shrink and keeps the
 * time whole:
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/view/com/util/PostMeta.tsx#PostMeta
 * The draft is now PostCard's own second line, so both sets draw the real card (stats off) and stay equal.
 * not ported: PostMeta's avatar, profile hover card, badges, display name sanitising, links and live status, the
 * 70 % cap of the name (PostCard's NameRow keeps its own), TimeElapsed's clock and niceDate's label (relativeTime is
 * the app's), the middle dot of the web.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class TimeLineDraftScreenshotTest : ScreenshotBase() {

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

    private fun post(id: Int, name: String, handle: String, ageMillis: Long) = Post(
        id = "739200000000000000$id", authorHandle = handle, authorName = name,
        text = "Excited to share what the team has been building this year. More soon.",
        publishedAtMillis = now - ageMillis,
        permalink = "https://www.linkedin.com/posts/${handle}_activity-739200000000000000$id-abcd"
    )

    private val posts = listOf(
        post(1, "Ana Martin", "anamartin", 2 * 60 * 60 * 1000L),
        post(2, "The Longest", "the-longest-vanity-name-anyone-ever-picked-here", 40 * 60 * 1000L),
        post(3, "Reporter Desk", "reporter-desk-international-news", 3 * 60 * 60 * 1000L)
    )

    @Test
    fun nowSet() = capture("time_line_now") { Cards() }

    @Test
    fun draftSet() = capture("time_line_draft") { Cards() }

    @Test
    fun nowEdge() = captureEdge("time_line_now") { Cards() }

    @Test
    fun draftEdge() = captureEdge("time_line_draft") { Cards() }

    @Composable
    private fun Cards() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            posts.forEach { PostCard(post = it, onClick = {}, onOpenLink = {}, onDownload = {}, showStats = false) }
        }
    }
}
