package com.linkedout.app.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.data.mute.MutedWord
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.settings.SettingsIcons
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.DropdownMenuGroup
import com.linkedout.app.ui.component.FoldedPost
import com.linkedout.app.ui.component.MuteDuration
import com.linkedout.app.ui.component.MutedWordsPane
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.SelectableDropdownMenuItem
import com.linkedout.app.ui.component.SettingsActionTile
import com.linkedout.app.ui.component.SettingsSectionTitle
import com.linkedout.app.ui.component.SettingsTileGrid
import com.linkedout.app.ui.component.navigationBarBottom
import com.linkedout.app.ui.component.statusBarTop
import com.linkedout.app.ui.glass.LocalGlassBackdrop
import com.linkedout.app.ui.icon.LinkedOutIcons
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
 * DRAFT for the user's yes (requests.md point 55), nothing of app/src/main changes: muted words.
 * muted_post_draft: Home's list, the second post folded by FoldedPost("crypto") in the place of its card, as Bluesky's
 * PostHider replaces a post by one row with the cause and Show. muted_words_dialog_draft: the pane of MutedWordsPane with
 * three words (crypto, "spoiler alert", election with 6 days left), menu closed; muted_words_dialog_empty_draft: no word;
 * muted_words_duration_draft: the duration menu open under its pill, Forever selected (drawn inline over a scrim, as
 * HideReadDraftScreenshotTest does, since Robolectric draws no Popup). muted_words_tile_draft: Settings > Reading's grid
 * with the new tile "Muted words", "3 words".
 *
 * Ports:
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/components/moderation/PostHider.tsx#PostHider
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/components/dialogs/MutedWords.tsx#MutedWordsInner
 * https://raw.githubusercontent.com/google/material-design-icons/master/symbols/web/visibility_off/materialsymbolsrounded/visibility_off_24px.svg
 * not ported: PostHider (it is the FoldedPost the list draws, in its own component), the Link, icons and details dialog
 * not ported: MutedWordsInner (it is MutedWordsPane, called as it is), MutedWordRow, TargetToggle, the explanation texts
 * not ported: the test only places the real components and a menu over a scrim; the dialog's window is a Box here
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class MutedWordsDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val now = System.currentTimeMillis()
    private val day = 24 * 60 * 60 * 1000L

    private val posts = listOf(
        Post(
            id = "7392000000000000001", authorHandle = "sundarpichai", authorName = "Sundar Pichai",
            text = "Excited to share what the team has been building this year. More soon.",
            publishedAtMillis = now - 2 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
            stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
        ),
        Post(
            id = "7392000000000000002", authorHandle = "satyanadella", authorName = "Satya Nadella",
            text = "Why crypto is back on every roadmap this quarter.",
            publishedAtMillis = now - 5 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/satyanadella_activity-7392000000000000002-efgh",
            stats = PostStats(replies = 64, reposts = 150, likes = 5_400)
        ),
        Post(
            id = "7392000000000000003", authorHandle = "microsoft", authorName = "Microsoft",
            text = "Three things we learned shipping accessibility features to a billion people.",
            publishedAtMillis = now - 26 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/microsoft_activity-7392000000000000003-ijkl",
            stats = PostStats(replies = 41, reposts = 97, likes = 2_100)
        ),
        Post(
            id = "7392000000000000004", authorHandle = "google", authorName = "Google",
            text = "What we shipped this quarter, in one page.",
            publishedAtMillis = now - 30 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/google_activity-7392000000000000004-mnop",
            stats = PostStats(replies = 22, reposts = 61, likes = 1_700)
        )
    )

    private val words = listOf(
        MutedWord("crypto"),
        MutedWord("spoiler alert"),
        MutedWord("election", expiresAt = now + 6 * day)
    )

    // GlassMenu's MenuWidth (private there).
    private val menuWidth = 280.dp

    @Test
    fun post() = capture("muted_post_draft") { Home() }

    @Test
    fun postEdge() = captureEdge("muted_post_draft") { Home() }

    @Test
    fun dialog() = capture("muted_words_dialog_draft") { Dialog(words) }

    @Test
    fun dialogEdge() = captureEdge("muted_words_dialog_draft") { Dialog(words) }

    @Test
    fun dialogEmpty() = capture("muted_words_dialog_empty_draft") { Dialog(emptyList()) }

    @Test
    fun duration() = capture("muted_words_duration_draft") { DurationMenu() }

    @Test
    fun tile() = capture("muted_words_tile_draft") { ReadingSection() }

    @Test
    fun tileEdge() = captureEdge("muted_words_tile_draft") { ReadingSection() }

    // PostHider's place in the list: the second post is one folded row.
    @Composable
    private fun Home() {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = LocalReadableInset.current,
                end = LocalReadableInset.current,
                top = statusBarTop(),
                bottom = navigationBarBottom()
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(posts, key = { _, post -> post.id }) { i, post ->
                if (i == 1) {
                    FoldedPost("crypto", onShow = {})
                } else {
                    PostCard(post = post, onClick = {}, onOpenLink = {}, onDownload = {}, unread = i == 0)
                }
            }
        }
    }

    // MutedWordsInner as the dialog shows it, in a window-less Box.
    @Composable
    private fun Dialog(list: List<MutedWord>, pillModifier: Modifier = Modifier) {
        Box(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            MutedWordsPane(
                words = list, now = now, timerIcon = SettingsIcons.Timer,
                onAdd = { _, _ -> true }, onRemove = {}, onDone = {}, pillModifier = pillModifier
            )
        }
    }

    // The pane with its menu closed, then a scrim and the duration menu under the pill, Forever selected.
    @Composable
    private fun DurationMenu() {
        var anchor by remember { mutableStateOf(IntOffset.Zero) }
        var origin by remember { mutableStateOf(IntOffset.Zero) }
        var width by remember { mutableStateOf(0) }
        val density = LocalDensity.current
        Box(
            Modifier.fillMaxSize().onGloballyPositioned {
                val at = it.positionInRoot()
                origin = IntOffset(at.x.toInt(), at.y.toInt())
                width = it.size.width
            }
        ) {
            Dialog(
                words,
                pillModifier = Modifier.onGloballyPositioned {
                    val at = it.positionInRoot()
                    anchor = IntOffset((at.x + it.size.width / 2).toInt(), (at.y + it.size.height).toInt())
                }
            )
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)))
            val menuPx = with(density) { menuWidth.roundToPx() }
            val margin = with(density) { 12.dp.roundToPx() }
            val gap = with(density) { 4.dp.roundToPx() }
            val x = (anchor.x - origin.x - menuPx / 2).coerceIn(margin, (width - menuPx - margin).coerceAtLeast(margin))
            CompositionLocalProvider(LocalGlassBackdrop provides null) {
                Column(
                    Modifier.offset { IntOffset(x, anchor.y - origin.y + gap) }.width(menuWidth),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    DropdownMenuGroup(index = 0, count = 1) {
                        MuteDuration.entries.forEach { SelectableDropdownMenuItem(selected = it == MuteDuration.Forever, onClick = {}, text = it.label) }
                    }
                }
            }
        }
    }

    // Settings' Reading page with the new tile, as KeepPlaceDraftScreenshotTest lays it.
    @Composable
    private fun ReadingSection() {
        val tiles = listOf(
            SettingsActionTile(
                id = "startTab", name = "Start on", title = "Start on", icon = LinkedOutIcons.Home,
                value = "Home", summary = "Home"
            ),
            SettingsActionTile(
                id = "refreshLaunch", name = "Refresh at launch", title = "Refresh at launch", icon = SettingsIcons.Timer,
                value = "After 1 h", summary = "The feed is read at launch when it is older than 1 h."
            ),
            SettingsActionTile(
                id = "mutedWords", name = "Muted words", title = "Muted words", icon = LinkedOutIcons.VisibilityOff,
                value = "3 words", summary = "3 words"
            ),
            SettingsActionTile(
                id = "linkedInLinks", name = "LinkedIn links", title = "Open LinkedIn links in LinkedOut", icon = SettingsIcons.Link,
                value = "On", summary = "On. linkedin.com and lnkd.in links open here."
            )
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = statusBarTop(), start = LocalReadableInset.current, end = LocalReadableInset.current)
        ) {
            SettingsSectionTitle("Reading")
            SettingsTileGrid(tiles) {}
        }
    }
}
