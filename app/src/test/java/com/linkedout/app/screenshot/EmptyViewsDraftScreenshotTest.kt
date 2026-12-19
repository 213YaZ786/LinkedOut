package com.linkedout.app.screenshot

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.feature.accounts.AccountsScreen
import com.linkedout.app.feature.search.SearchScreen
import com.linkedout.app.feature.storage.SavedMediaScreen
import org.junit.Test

/**
 * Every view's empty page (requests.md points 58 and 94), drawn by the app's own screens over the app's empty stores:
 * Accounts with nobody followed and with an empty folder chosen, Search with nothing saved, Saved media with nothing
 * saved. The state is read from disk off the main thread: the picture waits for its words, as the Compose testing guide's
 * waitUntil does. Home's empty pages (liked, archived, a folder, nothing yet) are HomeRealScreenshotTest's, the Activity
 * log's is ActivityLogGutterDraftScreenshotTest's, both over the real screens.
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/AccountsScreenshotTest.kt#empty
 * not ported: the drafts' HomeEmpty, HomeCapsule, OlderFailed, AccountsEmpty, SearchEmpty, BarPage, JobsEnd and BackBox
 * (point 94: copies of the screens' pieces; empty_views_search_ready_draft and _nomatch_draft are SearchScreenshotTest's
 * search_empty and search_nomatch, empty_views_jobs_end_draft and _older_failed_draft come from a list's footer and a
 * failed network, not from fixed data)
 */
class EmptyViewsDraftScreenshotTest : RealScreenBase() {

    private fun accounts(): @androidx.compose.runtime.Composable () -> Unit = {
        AccountsScreen(onOpenFeed = { _, _ -> }, onOpenFolders = {})
    }

    @Test
    fun accountsNone() {
        capture("empty_views_accounts_none_draft", interact = awaiting("Nobody followed yet"), body = accounts())
        captureEdge("empty_views_accounts_none_draft", interact = awaiting("Nobody followed yet"), body = accounts())
    }

    // The folder's switch opens its menu under the capsule, the folder is picked: nothing in it.
    private fun pickNews() {
        compose.waitForIdle()
        compose.onAllNodes(hasContentDescription("All") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onAllNodes(hasText("News") and hasAnyAncestor(isPopup())).onFirst().performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    @Test
    fun accountsFolder() {
        follow("sundarpichai", "Sundar Pichai")
        app<AccountStore>().createFolder("News")
        capture("empty_views_accounts_folder_draft", interact = ::pickNews, body = accounts())
        captureEdge("empty_views_accounts_folder_draft", interact = ::pickNews, body = accounts())
    }

    @Test
    fun searchNone() {
        capture("empty_views_search_none_draft", interact = awaiting("Nothing saved yet")) {
            SearchScreen(onBack = {}, onOpenPost = {}, onOpenProfile = { _, _ -> })
        }
        captureEdge("empty_views_search_none_draft", interact = awaiting("Nothing saved yet")) {
            SearchScreen(onBack = {}, onOpenPost = {}, onOpenProfile = { _, _ -> })
        }
    }

    @Test
    fun savedMedia() {
        capture("empty_views_saved_media_draft", interact = awaiting("Nothing saved yet")) {
            SavedMediaScreen(onBack = {}, onOpenPost = { _, _ -> })
        }
        captureEdge("empty_views_saved_media_draft", interact = awaiting("Nothing saved yet")) {
            SavedMediaScreen(onBack = {}, onOpenPost = { _, _ -> })
        }
    }
}
