package com.linkedout.app.screenshot

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
import com.linkedout.app.core.model.Conversation
import com.linkedout.app.feature.post.PostPage
import com.linkedout.app.feature.post.ThreadState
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
 * The post page's counts line (requests.md points 51 and 94): stats_space_now is the app's own PostPage, as
 * PostDetailScreenshotTest draws it, the counts set apart by the column's gap with no line around them, with its 200 %
 * text and 360 dp phone edges. Frame ported from this app's
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/PostDetailScreenshotTest.kt#Page
 * not ported: stats_space_redraw_now and stats_space_proposed with their Screen and Card (point 94: redraws of the card's
 * column, with and without the two lines the app no longer has)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class StatsSpaceDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val main = Post(
        id = "7392000000000000001",
        authorHandle = "sundarpichai",
        authorName = "Sundar Pichai",
        text = "Excited to share what the team has been building this year. More soon. " +
            "Thank you to everyone who tested early versions and sent us their notes.",
        publishedAtMillis = 1_762_164_000_000L,
        permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
        stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
    )

    @Composable
    private fun Page() = PostPage(
        listState = rememberLazyListState(),
        post = main,
        thread = ThreadState.Ready(
            Conversation(
                ancestors = emptyList(),
                main = main,
                continuation = emptyList(),
                replies = emptyList(),
                host = "www.linkedin.com"
            )
        ),
        onOpenProfile = { _, _ -> },
        onOpenPost = {},
        onRetry = {},
        shareLink = main.permalink
    )

    @Test
    fun now() = capture("stats_space_now") { Page() }

    @Test
    fun nowEdge() = captureEdge("stats_space_now") { Page() }
}
