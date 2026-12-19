package com.linkedout.app.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.linkedout.app.feature.settings.RefreshDialog
import com.linkedout.app.feature.settings.SettingsIcons
import com.linkedout.app.feature.settings.SettingsScreen
import com.linkedout.app.feature.welcome.WelcomeContent
import com.linkedout.app.ui.component.SetupTile
import com.linkedout.app.ui.component.SyncFrequency
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.junit.Test

/**
 * The welcome guide's pictures (requests.md points 27, 40, 41 and 94), drawn by the app's own WelcomeContent over fixed
 * tiles, and Settings' own Reading section and RefreshDialog (the dialog the Refresh at launch tile opens, in its window,
 * as WelcomeScreen calls it). guide_refresh_draft (the guide with its Refresh at launch tile), _dialog, welcome_opening_draft
 * (rest) and welcome_opening_refused_draft (what the phone refused, on the tiles' error colour), launch_refresh_draft_tile
 * (Reading open at the default 1 h), launch_refresh_draft_dialog_1h and _never.
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/WelcomeScreenshotTest.kt#firstRun
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/SettingsScreenshotTest.kt#reading
 * not ported: the drafts' GuideContentDraft, WelcomeContentDraft, WelcomeOpeningDraft, CookieStartDraft, MorphPolygonShape,
 * MarkStandIn and Reading (point 94: copies of WelcomeContent, StartCookie and SettingsScreen's Reading section);
 * welcome_model_draft (the guide's old design, today's is welcome_first_run), welcome_opening_pressed_draft and
 * _refused_late_draft (a pressed cookie's turn is StartCookie's own motion, drawn by no fixed data)
 */
class GuideRefreshDraftScreenshotTest : RealScreenBase() {

    private fun tile(
        id: String, name: String, icon: ImageVector, state: String, summary: String = "",
        done: Boolean, error: Boolean = false
    ) = SetupTile(
        id = id, name = name, title = name, icon = icon, state = state, summary = summary, done = done,
        required = false, error = error, onClick = {}
    )

    private val withRefresh = listOf(
        tile("media", "Save media", LinkedOutIcons.Download, "Never", done = true),
        tile("refresh", "Refresh at launch", SettingsIcons.Timer, SyncFrequency.EVERY_1_HOURS.tile,
            "Feeds older than this are read again", done = true),
        tile("updates", "Updates", SettingsIcons.Update, "Install", done = true),
        tile("notify", "New posts", LinkedOutIcons.Bell, "Off", done = true),
        tile("links", "LinkedIn links", SettingsIcons.Link, "Off", done = false)
    )

    private val rest = listOf(
        tile("media", "Save media", LinkedOutIcons.Download, "Never", done = true),
        tile("updates", "Updates", SettingsIcons.Update, "Install", done = true),
        tile("notify", "New posts", LinkedOutIcons.Bell, "Off", done = true),
        tile("links", "LinkedIn links", SettingsIcons.Link, "Off", done = false)
    )

    // What the phone refused: the refusal is the tile's error colour and its state, no message line.
    private val refused = listOf(
        tile("media", "Save media", LinkedOutIcons.Download, "Saved, no progress bar", done = true, error = true),
        tile("updates", "Updates", SettingsIcons.Update, "Installs not allowed", done = false, error = true),
        tile("notify", "New posts", LinkedOutIcons.Bell, "Notifications blocked", done = false, error = true),
        tile("links", "LinkedIn links", SettingsIcons.Link, "Off", done = false)
    )

    @Test
    fun guideRefresh() {
        capture("guide_refresh_draft") { WelcomeContent(withRefresh, reopened = false, onStart = {}) }
        captureEdge("guide_refresh_draft") { WelcomeContent(withRefresh, reopened = false, onStart = {}) }
    }

    // The guide, and over it the app's own dialog the Refresh at launch tile opens.
    @Test
    fun guideRefreshDialog() = capture("guide_refresh_draft_dialog", window = true) {
        WelcomeContent(withRefresh, reopened = false, onStart = {})
        var stop by remember { mutableStateOf(SyncFrequency.EVERY_1_HOURS) }
        RefreshDialog(selected = stop, onPick = { stop = it }, onDismiss = {})
    }

    @Test
    fun opening() {
        capture("welcome_opening_draft") { WelcomeContent(rest, reopened = false, onStart = {}) }
        captureEdge("welcome_opening_draft") { WelcomeContent(rest, reopened = false, onStart = {}) }
    }

    @Test
    fun openingRefused() = capture("welcome_opening_refused_draft") { WelcomeContent(refused, reopened = false, onStart = {}) }

    @Composable
    private fun Settings() = SettingsScreen(onOpenDebugLog = {}, onOpenSavedMedia = {}, onOpenWelcome = {}, onOpenConnection = {})

    private fun openReading() {
        compose.onAllNodesWithText("Reading").onFirst().performClick()
        compose.waitForIdle()
    }

    @Test
    fun readingTile() {
        capture("launch_refresh_draft_tile", interact = ::openReading) { Settings() }
        captureEdge("launch_refresh_draft_tile", interact = ::openReading) { Settings() }
    }

    @Test
    fun dialogOneHour() = capture("launch_refresh_draft_dialog_1h", window = true) {
        RefreshDialog(selected = SyncFrequency.EVERY_1_HOURS, onPick = {}, onDismiss = {})
    }

    @Test
    fun dialogNever() = capture("launch_refresh_draft_dialog_never", window = true) {
        RefreshDialog(selected = SyncFrequency.NEVER, onPick = {}, onDismiss = {})
    }
}
