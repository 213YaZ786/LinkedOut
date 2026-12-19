package com.linkedout.app.screenshot

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.JobCard
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.jobs.JobsContent
import com.linkedout.app.feature.jobs.JobsUiState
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
 * The Jobs filters' menus (requests.md points 7 and 94), drawn by the app's own JobsContent over fixed offers, the menu
 * opened by a tap on the Filters pill and the picture taken of the window, since the menu is a Popup: jobs_filters_draft
 * (the grouped menu) and jobs_filters_date_draft (the Date posted choices). Jobs and an offer without a menu are
 * JobsScreenshotTest's. Frame as that test's:
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/JobsScreenshotTest.kt#Jobs
 * not ported: the drafts' JobsDraft, FilterPills, FiltersMenuContent, DateMenuContent, DropdownMenuItem, ValueMenuItem,
 * CheckableDropdownMenuItem, JobCardZone and offer Head (point 94: copies of JobsScreen.kt's and JobDetailScreen.kt's
 * pieces; the offer's pictures are job_detail and job_detail_kept)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class JobsDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val results = JobsUiState(
        keywords = "ingénieur biomédical",
        location = "France",
        searched = "ingénieur biomédical" to "France",
        cards = listOf(
            JobCard(
                id = "1", title = "Ingénieur en développement de micropuces pour analyse biomédicale H/F", company = "Inserm",
                location = "Marseille", postedDate = "2026-11-28", url = "", badges = listOf("Actively hiring")
            ),
            JobCard(
                id = "2", title = "Ingénieur R&D Instruments Chirurgicaux", company = "eCential Robotics",
                location = "Gières", postedDate = "2026-11-28", url = ""
            )
        ),
        count = "Over 2,000 offers"
    )

    private fun tap(text: String, inMenu: Boolean = false) {
        val match = if (inMenu) hasText(text) and hasAnyAncestor(isPopup()) else hasText(text)
        compose.onAllNodes(match).onFirst().performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private fun jobs(): @androidx.compose.runtime.Composable () -> Unit = {
        JobsContent(
            state = results,
            saved = emptyList(),
            setKeywords = {},
            setLocation = {},
            search = {},
            setFilters = {},
            loadMore = {},
            onOpenJob = {}
        )
    }

    @Test
    fun filters() = capture("jobs_filters_draft", window = true, interact = { tap("Filters") }, body = jobs())

    @Test
    fun filtersDate() = capture("jobs_filters_date_draft", window = true, interact = {
        tap("Filters")
        tap("Date posted", inMenu = true)
    }, body = jobs())
}
