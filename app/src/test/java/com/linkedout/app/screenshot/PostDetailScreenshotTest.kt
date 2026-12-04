package com.linkedout.app.screenshot

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.Conversation
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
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
 * The post page as drawn on a phone and a tablet, by day and by night, with fixed data: no bar and no arrow, the post
 * on the page, one row of the counts and the three round actions, then "N replies" once and the replies. The real
 * PostPage is drawn, not a copy: the screen around it only adds the ViewModel. Cases: a short post with one reply, a
 * long thread (earlier posts, the author's thread, chains of replies), no replies; the edge pictures at 200 % text and
 * on a 360 dp phone. As Frontr's PostPageScreenshotTest draws its PostPage.
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class PostDetailScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // A reply's card writes its age against the clock, so it is dated from it: the words stay "1d".
    private val now = System.currentTimeMillis()

    private val main = Post(
        id = "7392000000000000001",
        authorHandle = "sundarpichai",
        authorName = "Sundar Pichai",
        text = "Excited to share what the team has been building this year. More soon. " +
            "Thank you to everyone who tested early versions and sent us their notes.",
        // The page writes the full date of the post, so this one is fixed (2025-11-03, 10:00 UTC), never the clock.
        publishedAtMillis = 1_762_164_000_000L,
        permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
        stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
    )

    private fun reply(n: Int, handle: String, name: String, text: String) = Post(
        id = "73920000000000001$n",
        authorHandle = handle,
        authorName = name,
        text = text,
        publishedAtMillis = now - (26 + n) * 60 * 60 * 1000L,
        permalink = "https://www.linkedin.com/posts/${handle}_activity-73920000000000001$n-efgh",
        stats = PostStats(replies = n, reposts = 3 * n, likes = 40 * n)
    )

    private val one = reply(2, "microsoft", "Microsoft", "Three things we learned shipping accessibility features to a billion people.")

    private fun ready(
        ancestors: List<Post> = emptyList(),
        continuation: List<Post> = emptyList(),
        replies: List<List<Post>>
    ) = ThreadState.Ready(Conversation(ancestors, main, continuation, replies, "www.linkedin.com"))

    private val short = ready(replies = listOf(listOf(one)))

    private val long = ready(
        ancestors = listOf(reply(3, "satyanadella", "Satya Nadella", "What are you most proud of shipping this year?")),
        continuation = listOf(reply(4, "sundarpichai", "Sundar Pichai", "Part two: the tools behind it, and what comes next.")),
        replies = listOf(
            listOf(one, reply(5, "sundarpichai", "Sundar Pichai", "Thank you, the captions work was a team effort.")),
            listOf(reply(6, "ada-lovelace-institute", "Ada Lovelace Institute With A Very Long Name Indeed", "Looking forward to the report.")),
            listOf(reply(7, "nasa", "NASA", "Congratulations to the whole team."))
        )
    )

    private val none = ready(replies = emptyList())

    @Test
    fun page() = capture("post_detail") { Page(short) }

    // "Glass effects" off: stock Material 3 (Suite U19); page with ScreenshotBase's plain, as Frontr's
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#withCommentsPlain
    @Test
    fun pagePlain() = capture("post_detail", plain = true) { Page(short) }

    @Test
    fun pageEdge() = captureEdge("post_detail") { Page(short) }

    @Test
    fun longThread() = capture("post_detail_thread") { Page(long) }

    @Test
    fun longThreadEdge() = captureEdge("post_detail_thread") { Page(long) }

    @Test
    fun noReplies() = capture("post_detail_noreplies") { Page(none) }

    @Test
    fun noRepliesEdge() = captureEdge("post_detail_noreplies") { Page(none) }

    // Scrolled by a real swipe up under a 48 dp status bar (point 70, Frontr's point 78): every row shows up to the
    // window's top, no band under the status bar. statusBarThenSwipe, sendInsets and swipe are ScreenshotBase's.
    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#scrolled
    // not ported: Frontr's comment lines (CommentLine, Reddit's tree: LinkedIn's replies come as chains, longLines below)
    @Test
    fun scrolled() = capture("post_detail_scrolled", interact = ::statusBarThenSwipe) { Page(longLines) }

    // Enough replies for the page to scroll on the tablet too, each a day old as the others.
    private val longLines = ready(
        ancestors = listOf(reply(3, "satyanadella", "Satya Nadella", "What are you most proud of shipping this year?")),
        continuation = listOf(reply(4, "sundarpichai", "Sundar Pichai", "Part two: the tools behind it, and what comes next.")),
        replies = listOf(listOf(one)) + (8..19).map { n ->
            listOf(reply(n, "reader$n", "Reader $n", "Read it twice this morning, the captions and the new tools look fine so far."))
        }
    )

    @androidx.compose.runtime.Composable
    private fun Page(thread: ThreadState) {
        PostPage(
            listState = rememberLazyListState(),
            post = main,
            thread = thread,
            onOpenProfile = { _, _ -> },
            onOpenPost = {},
            onRetry = {},
            shareLink = main.permalink
        )
    }
}
