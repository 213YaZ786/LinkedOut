package com.linkedout.app.feature.debug

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.debug.RequestLog
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.di.appModule
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config

/**
 * Entries of the same moment, kind, address and outcome are all shown on the real DebugLogScreen, whether they differ
 * by their status, size, duration or detail alone, or by nothing.
 * Ported from Frontr's DebugLogKeyTest (its commit 764bc7c), the log and Koin set up as in
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/test/java/com/linkedout/app/screenshot/ActivityLogGutterDraftScreenshotTest.kt#ActivityLogGutterDraftScreenshotTest
 * not ported: settle, activityLog, activityLogEdge, activityLogScrolled, activityLogEmpty, activityLogEmptyEdge (platform: no picture is taken here)
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36], qualifiers = "w411dp-h914dp-420dpi")
class DebugLogKeyTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private fun entry(status: Int = 200, bytes: Int = 1_000, millis: Long = 120, detail: String = "banner found") =
        RequestLog.Entry(
            FIXED_NOW, RequestLog.Kind.PROFILE, "https://www.linkedin.com/company/microsoft/",
            httpStatus = status, bodyBytes = bytes, durationMillis = millis, outcome = "ok", detail = detail
        )

    private fun record(vararg entries: RequestLog.Entry) {
        val log = GlobalContext.get().get<RequestLog>()
        entries.forEach { log.record(it) }
    }

    private fun show() {
        compose.setContent {
            LinkedOutSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) { DebugLogScreen(onBack = {}) }
        }
        compose.waitForIdle()
    }

    @Test
    fun `entries differing by status, size, duration or detail alone are all shown`() {
        record(entry(), entry(status = 999), entry(bytes = 2_000), entry(millis = 340), entry(detail = "icon found"))
        show()
        compose.onAllNodesWithText("PROFILE  ok", substring = true).assertCountEquals(5)
        compose.onNodeWithText("http 999, 120ms, 1000 bytes").assertIsDisplayed()
        compose.onNodeWithText("http 200, 120ms, 2000 bytes").assertIsDisplayed()
        compose.onNodeWithText("http 200, 340ms, 1000 bytes").assertIsDisplayed()
        compose.onNodeWithText("icon found").assertIsDisplayed()
    }

    @Test
    fun `entries alike in everything are both shown`() {
        record(entry(), entry())
        show()
        compose.onAllNodesWithText("PROFILE  ok", substring = true).assertCountEquals(2)
    }

    private companion object {
        const val FIXED_NOW = 1_764_590_400_000L
    }
}
