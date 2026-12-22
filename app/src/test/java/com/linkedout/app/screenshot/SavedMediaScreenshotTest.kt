package com.linkedout.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.text.TextLayoutResult
import com.linkedout.app.core.model.JobCard
import com.linkedout.app.feature.jobs.JobsContent
import com.linkedout.app.feature.jobs.JobsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.robolectric.RuntimeEnvironment
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.storage.SavedMediaContent
import com.linkedout.app.feature.storage.SavedMediaUiState
import com.linkedout.app.feature.storage.SavedMediaViewModel
import com.linkedout.app.ui.theme.LinkedOutTheme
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
 * Saved media as drawn on a phone and a tablet, by day and by night, with fixed files: the bare pinned "Saved media", no
 * bar and no arrow, Delete all as the grid's first row in the error colour, then the total, each account and its posts.
 * Cases: the grid, nothing saved; the edge pictures at 200 % text and on a 360 dp phone. The rows are the view model's
 * own pure build over fixed files, drawn by the real SavedMediaContent. Two tests on the real page: Delete all opens its
 * confirmation, and is absent while nothing is saved.
 * Written as LinkedOut's own PostCardScreenshotTest (Koin started with the app's module, fixed data handed to the
 * screen, the capture ScreenshotBase's)
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 * not ported: PostCardScreenshotTest's posts, cards and banner (this page draws saved files)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SavedMediaScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // Two accounts, 3 and 2 posts, a video with a still and a video without, photos in between. Sizes in bytes.
    private val files = listOf(
        SavedMediaViewModel.Auto("sundarpichai", "7392000000000000003", 0, "/files/media/sundarpichai/7392000000000000003_0.jpg", 612_000),
        SavedMediaViewModel.Auto("sundarpichai", "7392000000000000003", 1, "/files/media/sundarpichai/7392000000000000003_1.jpg", 488_000),
        SavedMediaViewModel.Auto("sundarpichai", "7392000000000000002", 0, "/files/media/sundarpichai/7392000000000000002_0.mp4", 8_400_000),
        SavedMediaViewModel.Auto("sundarpichai", "7392000000000000001", 0, "/files/media/sundarpichai/7392000000000000001_0.jpg", 745_000),
        SavedMediaViewModel.Auto("microsoft", "7391000000000000002", 0, "/files/media/microsoft/7391000000000000002_0.jpg", 902_000),
        SavedMediaViewModel.Auto("microsoft", "7391000000000000002", 1, "/files/media/microsoft/7391000000000000002_1.mp4", 12_800_000),
        SavedMediaViewModel.Auto("microsoft", "7391000000000000001", 0, "/files/media/microsoft/7391000000000000001_0.jpg", 455_000)
    )

    // The still of the first video only: the second shows the plain play mark, as a video without a still does.
    private val stills = mapOf("7392000000000000002/0" to "/files/media/stills/7392000000000000002_0.jpg")

    private val grid by lazy { SavedMediaViewModel.build(files, stills) }

    private val nothing = SavedMediaUiState(loading = false)

    @Test
    fun savedMedia() = capture("saved_media") { Page(grid) }

    @Test
    fun savedMediaEdge() = captureEdge("saved_media") { Page(grid) }

    @Test
    fun savedMediaEmpty() = capture("saved_media_empty") { Page(nothing) }

    @Test
    fun savedMediaEmptyEdge() = captureEdge("saved_media_empty") { Page(nothing) }

    // Point 70: saved media of many accounts, drawn once scrolled by a swipe under a 48 dp status bar
    // (ScreenshotBase's statusBarThenSwipe, after the post page's `scrolled`). The view model's own build over more files.
    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#scrolled
    // not ported: Frontr's comment lines (this page draws saved files)
    private val manyFiles = files + (1..8).flatMap { n ->
        val post = "73930000000000000%02d".format(n)
        listOf(
            SavedMediaViewModel.Auto("reader$n", post, 0, "/files/media/reader$n/${post}_0.jpg", 600_000),
            SavedMediaViewModel.Auto("reader$n", post, 1, "/files/media/reader$n/${post}_1.jpg", 480_000),
            SavedMediaViewModel.Auto("reader$n", post, 2, "/files/media/reader$n/${post}_2.mp4", 7_200_000)
        )
    }

    private val manyGrid by lazy { SavedMediaViewModel.build(manyFiles, stills) }

    @Test
    fun scrolled() = capture("saved_media_scrolled", interact = ::statusBarThenSwipe, phoneOnly = true) { Page(manyGrid) }

    // Delete all, moved from the bar to the page's first row, still asks first: its confirmation opens on the tap.
    @Test
    fun deleteAllConfirms() {
        compose.setContent { LinkedOutTheme(darkTheme = false, dynamicColor = false) { Page(grid) } }
        compose.onNodeWithText("Delete all").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("Delete every saved file?").assertCountEquals(1)
    }

    // Nothing to delete: no Delete all at all.
    @Test
    fun deleteAllAbsentWhenEmpty() {
        compose.setContent { LinkedOutTheme(darkTheme = false, dynamicColor = false) { Page(nothing) } }
        compose.waitForIdle()
        compose.onAllNodesWithText("Nothing saved yet").assertCountEquals(1)
        compose.onAllNodesWithText("Delete all").assertCountEquals(0)
    }

    // Point 99. A window tall enough for the whole grid, so the lazy list composes every tile. The text layouts are read
    // through the node's action, as NightTextTest does.
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui/src/commonMain/kotlin/androidx/compose/ui/semantics/SemanticsProperties.kt#GetTextLayoutResult
    // not ported: GetTextLayoutResult (platform: Compose's own semantics action is read as it ships)
    private fun tallPage(fontScale: Float, body: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers("w411dp-h2400dp-420dpi")
        RuntimeEnvironment.setFontScale(fontScale)
        compose.activity.setContent { LinkedOutTheme(darkTheme = false, dynamicColor = false) { body() } }
        compose.waitForIdle()
    }

    private fun assertWhole(text: String, lines: Int? = null) {
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val layout = layouts.single()
        assertFalse("$text is cut", (0 until layout.lineCount).any { layout.isLineEllipsized(it) })
        if (lines != null) assertEquals("$text lines", lines, layout.lineCount)
    }

    @Test
    fun everyTileSaysWhatAndWhose() {
        tallPage(1f) { Page(grid) }
        fun tiles(description: String) = compose.onAllNodes(
            hasContentDescription(description) and SemanticsMatcher("opens the post") {
                it.config.getOrNull(SemanticsActions.OnClick)?.label == "Open the post"
            }
        )
        tiles("Photo by @sundarpichai").assertCountEquals(3)
        tiles("Video by @sundarpichai").assertCountEquals(1)
        tiles("Photo by @microsoft").assertCountEquals(2)
        tiles("Video by @microsoft").assertCountEquals(1)
    }

    @Test
    fun handleStaysOnOneLineAtTwiceTheFont() {
        tallPage(2f) { Page(grid) }
        assertWhole("@sundarpichai", lines = 1)
    }

    @Test
    fun offerPlaceAndDateAreWholeAtTwiceTheFont() {
        val card = JobCard(
            id = "1",
            title = "Ingénieur en développement de micropuces pour analyse biomédicale H/F",
            company = "Inserm",
            location = "Marseille",
            postedDate = "2026-11-28",
            url = ""
        )
        tallPage(2f) {
            JobsContent(
                state = JobsUiState(keywords = "ingénieur", searched = "ingénieur" to "", cards = listOf(card)),
                saved = emptyList(),
                setKeywords = {},
                setLocation = {},
                search = {},
                setFilters = {},
                loadMore = {},
                onOpenJob = {}
            )
        }
        assertWhole("Marseille, Nov 28, 2026")
    }

    @Composable
    private fun Page(state: SavedMediaUiState) {
        SavedMediaContent(
            state = state,
            onOpenPost = { _, _ -> },
            deletePost = {},
            deleteAccount = {},
            deleteAll = {}
        )
    }
}
