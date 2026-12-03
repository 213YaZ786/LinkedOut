package com.linkedout.app.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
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
