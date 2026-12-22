package com.linkedout.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.data.settings.AutoDownload
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.navigation.ReadableScroll
import com.linkedout.app.ui.checkScreen
import org.robolectric.RuntimeEnvironment
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.data.read.ReadPosts
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.feature.timeline.TimelineScreen
import org.junit.Test

/**
 * Home's pictures (requests.md point 94), drawn by the app's own TimelineScreen over the app's stores filled with fixed
 * data, as ScrolledPagesScreenshotTest draws it: Home with its cards, its feed menu open (Hide read in its third group),
 * every post read with Hide read on, nobody followed, and each empty feed (Liked, Archived, a folder with no account, a
 * folder with no post, nothing yet). The names of the pictures are the drafts' own (home_draft, home_feeds_draft,
 * hide_read_menu_draft, hide_read_empty_draft, home_empty_linkedout_draft, empty_views_*_draft, up_button_arrow_draft).
 * The menu is a Popup: its pictures are the window's, as Roborazzi's WindowCaptureTest takes them.
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/ScrolledPagesScreenshotTest.kt#home
 * not ported: the drafts' old designs (home_top_*, home_empty_linkedout_now, hide_read_menu_now, keep_place_now,
 * menu_under_capsule_*_now: pictures of designs the app no longer has), empty_views_older_failed_draft and
 * up_button_new_draft (point 94: a footer that failed and a count of new posts come from a failed network and a kept
 * place, not from fixed data)
 */
class HomeRealScreenshotTest : RealScreenBase() {

    private fun home(): @androidx.compose.runtime.Composable () -> Unit = {
        TimelineScreen(onOpenAccounts = {}, onOpenPost = {}, onOpenSearch = {}, onOpenFolders = {}, onOpenProfile = { _, _ -> })
    }

    private fun followTwo() {
        follow("sundarpichai", "Sundar Pichai", AccountKind.PERSON, "Main", "CEO at Google and Alphabet")
        follow("microsoft", "Microsoft", AccountKind.COMPANY, "Tech", "Software Development")
        marksReady()
    }

    // The folder switch is the capsule's navigation icon, named by the feed it shows.
    private fun openMenu(rule: ComposeTestRule, feed: String = "All") {
        rule.onAllNodes(hasContentDescription(feed) and hasClickAction()).onFirst().performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
    }

    // The view model outlives a picture: a folder chosen for the first one is still shown at the next, so the menu is
    // opened only while Home still shows its cards.
    private fun pick(row: String) {
        val cards = hasText("update number 1.", substring = true)
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodes(cards, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodes(hasText(row, substring = true), useUnmergedTree = true).fetchSemanticsNodes().size > 1
        }
        if (compose.onAllNodes(cards, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) return
        openMenu(compose)
        compose.onAllNodes(hasText(row) and hasAnyAncestor(isPopup())).onFirst().performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    @Test
    fun cards() {
        followTwo()
        capture("home_draft", interact = awaiting("update number 1."), body = home())
    }

    // Point 96: Left-handed on, the alert first and the folder switch last, Home drawn as capture draws it (phone, day) with
    // the alert shown by silent downloads. Taken as capture's own picture.
    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/ScreenshotBase.kt#capture
    @Test
    fun leftHanded() {
        followTwo()
        app<SettingsStore>().update { it.copy(autoDownloadMedia = AutoDownload.WIFI) }
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(themeMode = ThemeMode.LIGHT, leftHanded = true), dynamicColor = false) {
                    ReadableScroll { home()() }
                }
            }
        }
        compose.waitForIdle()
        waitFor("update number 1.")
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        val path = "src/test/screenshots/home_left_handed_phone_light.png"
        compose.onRoot().captureRoboImage(
            path,
            roborazziOptions = RoborazziOptions(
                compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
                recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
            )
        )
        checkScreen(path)
    }

    @Test
    fun cardsPlain() {
        followTwo()
        capture("home_draft", plain = true, interact = awaiting("update number 1."), body = home())
    }

    @Test
    fun feedMenu() {
        followTwo()
        capture("home_feeds_draft", window = true, interact = { waitFor("update number 1."); openMenu(compose) }, body = home())
    }

    @Test
    fun hideReadMenu() {
        followTwo()
        capture("hide_read_menu_draft", window = true, interact = { waitFor("update number 1."); openMenu(compose) }, body = home())
        captureEdge("hide_read_menu_draft", interact = { waitFor("update number 1."); openMenu(compose) }, body = home())
    }

    // Every post read and Hide read on for All: the list says so, with Show read.
    @Test
    fun allRead() {
        followTwo()
        app<ReadPosts>().mark(readIds())
        app<SettingsStore>().update { it.copy(hideRead = mapOf("" to true)) }
        capture("hide_read_empty_draft", interact = awaiting("All read"), body = home())
        captureEdge("hide_read_empty_draft", interact = awaiting("All read"), body = home())
    }

    private fun readIds(): List<String> =
        listOf("sundarpichai" to AccountKind.PERSON, "microsoft" to AccountKind.COMPANY)
            .flatMap { (handle, kind) -> posts(handle, handle, kind).map { it.id } }

    @Test
    fun nobodyFollowed() {
        capture("home_empty_linkedout_draft", body = home())
        captureEdge("home_empty_linkedout_draft", body = home())
    }

    @Test
    fun nothingYet() {
        follow("quiet", "Quiet", posts = emptyList())
        capture("empty_views_all_none_draft", interact = awaiting("No posts yet"), body = home())
        captureEdge("empty_views_all_none_draft", interact = awaiting("No posts yet"), body = home())
    }

    @Test
    fun liked() {
        followTwo()
        capture("empty_views_liked_draft", interact = { waitFor("update number 1."); pick("Liked") }, body = home())
        captureEdge("empty_views_liked_draft", interact = { waitFor("update number 1."); pick("Liked") }, body = home())
    }

    @Test
    fun archived() {
        followTwo()
        capture("empty_views_archived_draft", interact = { waitFor("update number 1."); pick("Archived") }, body = home())
        captureEdge("empty_views_archived_draft", interact = { waitFor("update number 1."); pick("Archived") }, body = home())
    }

    @Test
    fun folderWithoutAccounts() {
        followTwo()
        app<AccountStore>().createFolder("News")
        capture("empty_views_folder_no_accounts_draft", interact = { pick("News") }, body = home())
        captureEdge("empty_views_folder_no_accounts_draft", interact = { pick("News") }, body = home())
    }

    @Test
    fun folderWithoutPosts() {
        followTwo()
        follow("newsroom", "Newsroom", AccountKind.COMPANY, "News", "Media", posts = emptyList())
        capture("empty_views_folder_no_posts_draft", interact = { pick("News") }, body = home())
        captureEdge("empty_views_folder_no_posts_draft", interact = { pick("News") }, body = home())
    }

    // The back to the top arrow, once Home is scrolled into its posts.
    @Test
    fun upButton() {
        followTwo()
        capture("up_button_arrow_draft", interact = { waitFor("update number 1."); statusBarThenSwipe() }, phoneOnly = true, body = home())
    }
}
