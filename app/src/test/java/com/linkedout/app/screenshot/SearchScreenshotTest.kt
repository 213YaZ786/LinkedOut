package com.linkedout.app.screenshot

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.search.SearchContent
import com.linkedout.app.feature.search.SearchUiState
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
 * The search page as drawn on a phone and a tablet, by day and by night, with fixed data: the bare pinned "Search", the
 * field under it, no arrow and no count line. Cases: nothing typed, results with the typed words marked in the cards,
 * no match; the edge pictures at 200 % text and on a 360 dp phone. The real SearchContent is drawn, as Frontr's
 * SearchScreenshotTest draws its own.
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SearchScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val now = System.currentTimeMillis()

    private val results = listOf(
        Post(
            id = "7392000000000000001",
            authorHandle = "sundarpichai",
            authorName = "Sundar Pichai",
            text = "Accessibility is not a feature, it is the product. Our accessibility team shipped live captions in 40 languages.",
            publishedAtMillis = now - 5 * 60 * 60 * 1000L,
            permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
            stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
        ),
        Post(
            id = "7392000000000000002",
            authorHandle = "microsoft",
            authorName = "Microsoft",
            text = "Three things we learned shipping ACCESSIBILITY features to a billion people.",
            publishedAtMillis = now - 26 * 60 * 60 * 1000L,
            permalink = "https://www.linkedin.com/posts/microsoft_activity-7392000000000000002-efgh",
            stats = PostStats(replies = 41, reposts = 97, likes = 2_100)
        )
    )

    @Test
    fun empty() = capture("search_empty") { Page(SearchUiState(loaded = true, savedCount = 1_204), "") }

    @Test
    fun emptyEdge() = captureEdge("search_empty") { Page(SearchUiState(loaded = true, savedCount = 1_204), "") }

    @Test
    fun marked() = capture("search_marked") {
        Page(SearchUiState(query = "accessibility team", loaded = true, savedCount = 1_204, results = results), "accessibility team")
    }

    @Test
    fun markedEdge() = captureEdge("search_marked") {
        Page(SearchUiState(query = "accessibility team", loaded = true, savedCount = 1_204, results = results), "accessibility team")
    }

    @Test
    fun noMatch() = capture("search_nomatch") { Page(SearchUiState(query = "zzzq", loaded = true, savedCount = 1_204), "zzzq") }

    @Test
    fun noMatchEdge() = captureEdge("search_nomatch") { Page(SearchUiState(query = "zzzq", loaded = true, savedCount = 1_204), "zzzq") }

    @androidx.compose.runtime.Composable
    private fun Page(state: SearchUiState, typed: String) {
        SearchContent(
            state = state,
            typed = typed,
            showCounts = true,
            onQueryChange = {},
            onOpenPost = {},
            onOpenProfile = { _, _ -> },
            onDownload = { _, _ -> },
            focusRequest = false
        )
    }
}
