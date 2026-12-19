package com.linkedout.app.screenshot

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.debug.RequestLog
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.debug.DebugLogScreen
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Activity log's pictures (requests.md points 59, 58, 70 and 94), drawn by the app's own DebugLogScreen over the app's
 * own RequestLog filled with fixed entries: the gutter (activity_log_gutter_draft), the long log scrolled under the
 * status bar (activity_log_scrolled) and the empty page (empty_views_activity_log_draft). Home's and Folders' gutter
 * pictures are drawn by HomeRealScreenshotTest (home_draft) and FoldersScreenshotTest (folders_screen_*), the app's own
 * screens, not by a copy.
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/SettingsScreenshotTest.kt#SettingsScreenshotTest
 * not ported: the drafts' Home() and Folders() copies and BackBox (point 94: pictures of copies of the screens;
 * home_gutter_draft and folders_gutter_draft go, the gutter being read in the real pictures)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ActivityLogGutterDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The log's times are written as clock times, so they come from a fixed instant: the picture never moves.
    private val FIXED_NOW = 1_764_590_400_000L

    // The bar's height is measured after the first frame: frames are given before the picture.
    private fun settle() {
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    // The app's own RequestLog (Koin's), filled with three entries.
    private fun record() {
        val log = GlobalContext.get().get<RequestLog>()
        log.record(
            RequestLog.Entry(
                FIXED_NOW - 95_000, RequestLog.Kind.PAGE, "https://www.linkedin.com/in/satyanadella/",
                httpStatus = 200, bodyBytes = 412_880, durationMillis = 2_140, outcome = "ok", detail = "12 posts read"
            )
        )
        log.record(
            RequestLog.Entry(
                FIXED_NOW - 62_000, RequestLog.Kind.PROFILE, "https://www.linkedin.com/company/microsoft/",
                httpStatus = 200, bodyBytes = 388_015, durationMillis = 1_870, outcome = "ok", detail = "banner found"
            )
        )
        log.record(
            RequestLog.Entry(
                FIXED_NOW - 12_000, RequestLog.Kind.LIST, "https://www.linkedin.com/jobs/search/?keywords=surgical",
                httpStatus = 999, durationMillis = 310, outcome = "failed", detail = "LinkedIn refused the page"
            )
        )
    }

    @Test
    fun activityLog() {
        record()
        capture("activity_log_gutter_draft", interact = ::settle) { DebugLogScreen(onBack = {}) }
    }

    @Test
    fun activityLogEdge() {
        record()
        captureEdge("activity_log_gutter_draft", interact = ::settle) { DebugLogScreen(onBack = {}) }
    }

    // A long log, the three entries and twenty more, drawn once scrolled by a swipe under a 48 dp status bar.
    @Test
    fun activityLogScrolled() {
        record()
        val log = GlobalContext.get().get<RequestLog>()
        (1..20).forEach { n ->
            log.record(
                RequestLog.Entry(
                    FIXED_NOW - 11_000 + n * 500L, RequestLog.Kind.PROFILE, "https://www.linkedin.com/in/reader$n/",
                    httpStatus = 200, bodyBytes = 380_000 + n, durationMillis = 1_200L + n, outcome = "ok", detail = "12 posts read"
                )
            )
        }
        capture("activity_log_scrolled", interact = {
            settle()
            statusBarThenSwipe()
        }, phoneOnly = true) { DebugLogScreen(onBack = {}) }
    }

    // Nothing recorded: the real screen's own empty page (point 58).
    @Test
    fun activityLogEmpty() = capture("empty_views_activity_log_draft", interact = ::settle) { DebugLogScreen(onBack = {}) }

    @Test
    fun activityLogEmptyEdge() = captureEdge("empty_views_activity_log_draft", interact = ::settle) { DebugLogScreen(onBack = {}) }
}
