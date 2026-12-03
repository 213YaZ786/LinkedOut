package com.linkedout.app.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.JobCard
import com.linkedout.app.core.model.JobDetail
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.jobs.JobDetailContent
import com.linkedout.app.feature.jobs.JobDetailUiState
import com.linkedout.app.feature.jobs.JobsContent
import com.linkedout.app.feature.jobs.JobsUiState
import com.linkedout.app.ui.theme.LinkedOutTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Jobs and an offer as drawn on a phone and a tablet, by day and by night, with fixed data: the bare pinned "Jobs" and
 * "Offer", no bar and no arrow, the page under them. Cases: Jobs with results, Jobs before a search, an offer, an offer
 * kept (Save in the accent); the edge pictures at 200 % text and on a 360 dp phone. The real JobsContent and
 * JobDetailContent are drawn, as SearchScreenshotTest draws SearchContent. A last test taps the offer's Save on the real
 * page and reads its TalkBack name turn to "Saved".
 * Written as LinkedOut's own PostCardScreenshotTest (Koin started with the app's module, fixed data handed to the
 * screen, the capture ScreenshotBase's)
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 * not ported: PostCardScreenshotTest's posts, cards and banner (these pages draw offers)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class JobsScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val cards = listOf(
        JobCard(
            id = "1",
            title = "Ingénieur en développement de micropuces pour analyse biomédicale H/F",
            company = "Inserm",
            location = "Marseille",
            postedDate = "2026-11-28",
            url = "",
            badges = listOf("Actively hiring")
        ),
        JobCard(
            id = "2",
            title = "Ingénieur R&D Instruments Chirurgicaux",
            company = "eCential Robotics",
            location = "Gières",
            postedDate = "2026-11-28",
            url = "",
            badges = listOf("Be an early applicant")
        ),
        JobCard(
            id = "3",
            title = "Senior Research Engineer Surgical Algorithms",
            company = "Cochlear",
            location = "Vallauris",
            postedDate = "2026-11-28",
            url = ""
        )
    )

    private val results = JobsUiState(
        keywords = "ingénieur biomédical",
        location = "France",
        searched = "ingénieur biomédical" to "France",
        cards = cards,
        count = "Over 2,000 offers"
    )

    private val detail = JobDetail(
        id = "1",
        title = "Ingénieur en développement de micropuces pour analyse biomédicale H/F",
        company = "Inserm",
        companyUrl = "https://www.linkedin.com/company/inserm",
        location = "Marseille",
        postedAgo = "5 days ago",
        applicants = "75 applicants",
        description = "L'Inserm recrute un ingénieur pour concevoir et caractériser des micropuces dédiées à l'analyse " +
            "biomédicale, au sein d'une équipe de recherche pluridisciplinaire.\n\n" +
            "Vous participerez à la conception des dispositifs, à leur fabrication en salle blanche, aux essais sur " +
            "échantillons biologiques et à la rédaction des résultats avec les chercheurs de l'équipe.",
        criteria = listOf(
            "Seniority level" to "Entry level",
            "Employment type" to "Full-time",
            "Industries" to "Research Services"
        ),
        url = ""
    )

    private val offer = JobDetailUiState(loading = false, detail = detail)

    @Test
    fun jobs() = capture("jobs") { Jobs(results) }

    // "Glass effects" off: stock Material 3 (Suite U19).
    @Test
    fun jobsPlain() = capture("jobs", plain = true) { Jobs(results) }

    @Test
    fun jobsEdge() = captureEdge("jobs") { Jobs(results) }

    @Test
    fun jobsEmpty() = capture("jobs_empty") { Jobs(JobsUiState()) }

    @Test
    fun jobsEmptyEdge() = captureEdge("jobs_empty") { Jobs(JobsUiState()) }

    @Test
    fun offer() = capture("job_detail") { Offer(kept = false) }

    @Test
    fun offerEdge() = captureEdge("job_detail") { Offer(kept = false) }

    @Test
    fun offerKept() = capture("job_detail_kept") { Offer(kept = true) }

    // Save, moved from the bar into the offer's row, still toggles: a tap on the real page turns it to "Saved", a second
    // back to "Save", and the store is asked each time.
    @Test
    fun saveToggles() {
        var toggles = 0
        compose.setContent {
            LinkedOutTheme(darkTheme = false, dynamicColor = false) {
                var kept by remember { mutableStateOf(false) }
                JobDetailContent(
                    id = detail.id,
                    state = offer,
                    kept = kept,
                    onToggleSave = {
                        toggles++
                        kept = !kept
                    },
                    onRetry = {},
                    onOpenCompany = { _, _ -> }
                )
            }
        }
        compose.onNodeWithContentDescription("Save").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Saved").assertCountEquals(1)
        compose.onNodeWithContentDescription("Saved").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Save").assertCountEquals(1)
        assertEquals(2, toggles)
    }

    @Composable
    private fun Jobs(state: JobsUiState) {
        JobsContent(
            state = state,
            saved = emptyList(),
            setKeywords = {},
            setLocation = {},
            search = {},
            setFilters = {},
            loadMore = {},
            onOpenJob = {}
        )
    }

    @Composable
    private fun Offer(kept: Boolean) {
        JobDetailContent(
            id = detail.id,
            state = offer,
            kept = kept,
            onToggleSave = {},
            onRetry = {},
            onOpenCompany = { _, _ -> }
        )
    }
}
