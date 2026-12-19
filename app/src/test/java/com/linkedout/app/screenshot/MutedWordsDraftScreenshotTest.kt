package com.linkedout.app.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.data.mute.MutedWordStore
import com.linkedout.app.feature.settings.SettingsScreen
import com.linkedout.app.feature.timeline.TimelineScreen
import org.junit.Test

/**
 * Muted words (requests.md points 55 and 94), drawn by the app's own screens over its own stores: muted_post_draft is
 * Home's TimelineScreen with "crypto" muted, the post holding it folded by FoldedPost in the place of its card, as
 * Bluesky's PostHider replaces a post by one row with the cause and Show
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/components/moderation/PostHider.tsx#PostHider
 * muted_words_tile_draft is Settings > Reading with the tile "Muted words"; muted_words_dialog_draft and _empty_draft the
 * pane the tile opens (MutedWordsPane, in its window) with three words and with none; muted_words_duration_draft the pane
 * with its duration menu open under its pill (a Popup: the picture is the window's).
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/HomeRealScreenshotTest.kt#cards
 * not ported: the drafts' Home, Dialog, DurationMenu and ReadingSection (point 94: copies of TimelineScreen, MutedWordsPane's
 * frame, the duration menu and Settings' Reading section)
 */
class MutedWordsDraftScreenshotTest : RealScreenBase() {

    private fun addWords(vararg words: Pair<String, Long?>) {
        words.forEach { (word, expires) -> app<MutedWordStore>().addMutedWord(word, expires) }
    }

    @Composable
    private fun Home() = TimelineScreen(
        onOpenAccounts = {}, onOpenPost = {}, onOpenSearch = {}, onOpenFolders = {}, onOpenProfile = { _, _ -> }
    )

    @Composable
    private fun Settings() = SettingsScreen(onOpenDebugLog = {}, onOpenSavedMedia = {}, onOpenWelcome = {}, onOpenConnection = {})

    private fun tap(text: String) {
        compose.onAllNodesWithText(text).onFirst().performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private fun openDialog() {
        tap("Reading")
        tap("Muted words")
    }

    @Test
    fun post() {
        follow(
            "satyanadella", "Satya Nadella", AccountKind.PERSON, "Main", "Chairman and CEO at Microsoft",
            posts = posts("satyanadella", "Satya Nadella", AccountKind.PERSON).mapIndexed { i, p ->
                if (i == 1) p.copy(text = "Why crypto is back on every roadmap this quarter.") else p
            }
        )
        marksReady()
        addWords("crypto" to null)
        capture("muted_post_draft", interact = awaiting("Show")) { Home() }
        captureEdge("muted_post_draft", interact = awaiting("Show")) { Home() }
    }

    @Test
    fun tile() {
        addWords("crypto" to null, "spoiler alert" to null, "election" to ago(-24 * 6))
        capture("muted_words_tile_draft", interact = { tap("Reading") }) { Settings() }
        captureEdge("muted_words_tile_draft", interact = { tap("Reading") }) { Settings() }
    }

    @Test
    fun dialog() {
        addWords("crypto" to null, "spoiler alert" to null, "election" to ago(-24 * 6))
        capture("muted_words_dialog_draft", window = true, interact = ::openDialog) { Settings() }
    }

    @Test
    fun dialogEmpty() = capture("muted_words_dialog_empty_draft", window = true, interact = ::openDialog) { Settings() }

    @Test
    fun duration() = capture("muted_words_duration_draft", window = true, interact = {
        openDialog()
        compose.onAllNodes(hasText("Forever") and hasAnyAncestor(isPopup()).not()).onFirst().performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }) { Settings() }
}
