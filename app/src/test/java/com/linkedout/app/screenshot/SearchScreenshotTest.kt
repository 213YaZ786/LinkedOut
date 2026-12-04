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

    // Point 70: results enough to scroll on a phone, drawn once scrolled by a swipe under a 48 dp status bar
    // (ScreenshotBase's statusBarThenSwipe, after the post page's `scrolled`).
    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#scrolled
    // not ported: Frontr's comment lines (a search lists posts, manyResults below)
    private val manyResults = results + (1..10).map { n ->
        Post(
            id = "73920000000000008%02d".format(n),
            authorHandle = "reader$n",
            authorName = "Reader $n",
            text = "Our accessibility team read every note you sent, and the captions are better for it.",
            publishedAtMillis = now - (n + 30) * 60 * 60 * 1000L,
            permalink = "https://www.linkedin.com/posts/reader${n}_activity-73920000000000008%02d-ijkl".format(n),
            stats = PostStats(replies = n, reposts = 2 * n, likes = 10 * n)
        )
    }

    @Test
    fun scrolled() = capture("search_scrolled", interact = ::statusBarThenSwipe, phoneOnly = true) {
        Page(SearchUiState(query = "accessibility team", loaded = true, savedCount = 1_204, results = manyResults), "accessibility team")
    }

    // Point 71 (3): the field empty over the recent searches, the newest first, the longest one a whole question; then
    // the same in Arabic, right to left. Written as this class's empty() above, the list given to SearchContent as
    // Now in Android's RecentSearchesBodyPreview gives its queries
    // (https://github.com/android/nowinandroid/blob/main/feature/search/impl/src/main/kotlin/com/google/samples/apps/nowinandroid/feature/search/impl/SearchScreen.kt#RecentSearchesBodyPreview).
    // not ported: the preview's NiaTheme and its own query list (ScreenshotBase draws the app's theme; the queries are
    // what a LinkedIn reader types)
    private val recentSearchQueries = listOf(
        "accessibility", "@sundarpichai",
        "which team shipped live captions in forty languages and how long did the work take", "hiring", "Microsoft"
    )

    private val arabicQueries = listOf("الطاقة الشمسية", "نورة", "من قاد فريق الترجمة الفورية إلى أربعين لغة ومتى بدأ العمل", "توظيف")

    @androidx.compose.runtime.Composable
    private fun Recent(queries: List<String>) {
        SearchContent(
            state = SearchUiState(query = "", loaded = true, savedCount = 1_204, results = emptyList()),
            typed = "",
            showCounts = true,
            onQueryChange = {},
            onOpenPost = {},
            onOpenProfile = { _, _ -> },
            onDownload = { _, _ -> },
            focusRequest = false,
            recentSearchQueries = queries
        )
    }

    @Test
    fun recent() = capture("search_recent") { Recent(recentSearchQueries) }

    @Test
    fun recentEdge() = captureEdge("search_recent") { Recent(recentSearchQueries) }

    @Test
    fun recentArabic() = capture("search_recent_arabic") {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
        ) { Recent(arabicQueries) }
    }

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
