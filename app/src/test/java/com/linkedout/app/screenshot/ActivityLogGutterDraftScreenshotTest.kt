package com.linkedout.app.screenshot

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.debug.RequestLog
import com.linkedout.app.feature.debug.DebugLogScreen
import org.koin.core.context.GlobalContext
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.AppBarWithSearch
import com.linkedout.app.ui.component.BarTitle
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.FloatingTopBar
import com.linkedout.app.ui.component.FolderSwitch
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.SearchCapsuleHint
import com.linkedout.app.ui.component.Zone
import com.linkedout.app.ui.component.ZoneSurface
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
 * DRAFT for the user's yes (requests.md point 59), nothing of app/src/main changes: one 16 dp side gutter for every pane
 * of a screen. Today the Activity log's capsule stands at 16 dp, its Copy all row at 8 dp and its entries at 12 dp
 * (DebugLogScreen.kt:119, :183), Home's cards at 12 dp (PostCard.kt:155) under a capsule at 16 dp, Folders' zones at
 * 12 dp (FoldersScreen.kt:192). The drafts put each on 16 dp, set once on the list and not on each row (PostCard's own
 * 12 dp is made 16 by 4 dp more on its modifier, the zone's 12 dp being inside the component).
 * Pictures: activity_log_gutter_draft (the capsule, the row and three entries), home_gutter_draft (the capsule and two
 * cards), folders_gutter_draft (the title and two zones); phone and tablet, light and dark, with _edge_font200 and
 * _edge_narrow.
 * Ported from DebugLogScreen (its capsule, row and entry as the screen draws them):
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/debug/DebugLogScreen.kt#DebugLogScreen
 * not ported: DebugLogScreen's view model and log, the scroll behaviour, the clipboard, the export, the snackbar, the
 * last page line, the empty line, animateItem, Folders' rename, delete and open actions beyond their buttons
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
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

    private val now = System.currentTimeMillis()

    // The log's times are written as clock times, so they come from a fixed instant: the picture never moves.
    private val FIXED_NOW = 1_764_590_400_000L

    private class Entry(val time: String, val kind: String, val outcome: String, val url: String, val meta: String?, val detail: String?)

    private val entries = listOf(
        Entry("12:00:48", "PAGE", "ok", "https://www.linkedin.com/in/satyanadella/", "http 200, 2140ms, 412880 bytes", "12 posts read"),
        Entry("12:01:21", "PROFILE", "ok", "https://www.linkedin.com/company/microsoft/", "http 200, 1870ms, 388015 bytes", "banner found"),
        Entry("12:01:55", "LIST", "failed", "https://www.linkedin.com/jobs/search/?keywords=surgical", "http 999, 310ms", "LinkedIn refused the page")
    )

    private val posts = listOf(
        Post(
            id = "7392000000000000001", authorHandle = "sundarpichai", authorName = "Sundar Pichai",
            text = "Excited to share what the team has been building this year. More soon.",
            publishedAtMillis = now - 2 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
            stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
        ),
        Post(
            id = "7392000000000000002", authorHandle = "microsoft", authorName = "Microsoft",
            text = "Three things we learned shipping accessibility features to a billion people.",
            publishedAtMillis = now - 26 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/microsoft_activity-7392000000000000002-efgh",
            stats = PostStats(replies = 41, reposts = 97, likes = 2_100)
        )
    )

    // The one side gutter of the screen: the capsule's own, 16 dp.
    private val gutter = 16.dp

    // The real screen with the app's own Koin module, as SettingsScreenshotTest draws Settings (Frontr's draft of the same
    // point, local commit 612ceac, does the same with its RequestLog):
    // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/test/java/com/linkedout/app/screenshot/SettingsScreenshotTest.kt#SettingsScreenshotTest
    // not ported: SettingsScreenshotTest (the test class is this file's own; its Settings capture is DebugLogScreen's here)
    // The bar's height is measured after the first frame: frames are given before the picture.
    private fun settle() {
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.waitForIdle()
    }

    // The app's own RequestLog (Koin's), filled with the three entries the earlier draft drew by hand.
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

    // The real screen: its capsule, its row and its entries, the gutter set once on the list's contentPadding.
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

    // Point 70: a long log, the three entries and twenty more, drawn once scrolled by a swipe under a 48 dp status bar
    // (ScreenshotBase's statusBarThenSwipe, after the post page's `scrolled`).
    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#scrolled
    // not ported: Frontr's comment lines (the log draws its entries)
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

    @Test
    fun home() = capture("home_gutter_draft") { Home() }

    @Test
    fun homeEdge() = captureEdge("home_gutter_draft") { Home() }

    @Test
    fun folders() = capture("folders_gutter_draft") { Folders() }

    @Test
    fun foldersEdge() = captureEdge("folders_gutter_draft") { Folders() }

    @Composable
    private fun BackBox() {
        Box(Modifier.size(48.dp).clickable(onClick = {}), contentAlignment = Alignment.Center) {
            Icon(LinkedOutIcons.ArrowBack, contentDescription = "Back")
        }
    }

    @Composable
    private fun DebugLog() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            FloatingTopBar(
                title = { BarTitle("Activity log") },
                navigationIcon = { BackBox() },
                actions = {
                    Box(Modifier.size(48.dp).clickable(onClick = {}), contentAlignment = Alignment.Center) {
                        Icon(LinkedOutIcons.Delete, contentDescription = "Clear")
                    }
                }
            )
            Column(
                Modifier.padding(horizontal = LocalReadableInset.current + gutter),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    BoldButton(onClick = {}) { Text("Copy all") }
                    BoldButton(onClick = {}) { Text("Save to Downloads") }
                }
                entries.forEach { entry ->
                    ZoneSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = ShapeDefaults.Large,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${entry.time}  ${entry.kind}  ${entry.outcome}", style = MaterialTheme.typography.labelLarge)
                            Text(
                                entry.url,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            entry.meta?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            entry.detail?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Home's capsule (HideReadDraftScreenshotTest's) and two cards, the cards moved in 4 dp to stand at 16.
    @Composable
    private fun Home() {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current)) {
            Box(Modifier.padding(horizontal = gutter, vertical = 8.dp)) {
                AppBarWithSearch(
                    inputField = { SearchCapsuleHint(LinkedOutIcons.Search, listOf("Search saved posts"), onClick = {}) },
                    navigationIcon = {
                        FolderSwitch(
                            icon = LinkedOutIcons.Folder,
                            trailingIcon = LinkedOutIcons.ExpandMore,
                            label = "All",
                            expanded = false,
                            onClick = {}
                        )
                    }
                )
            }
            posts.forEachIndexed { i, post ->
                PostCard(post = post, onClick = {}, onOpenLink = {}, onDownload = {}, unread = i == 0)
            }
        }
    }

    // Folders: its title, then each folder's zone on the gutter (FoldersScreen.kt:192 pads 12 dp today).
    @Composable
    private fun Folders() {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current + gutter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) { BarTitle("Folders") }
            listOf("Main" to "5 accounts", "Clients" to "3 accounts", "Recruiters" to "Empty").forEach { (name, count) ->
                Zone(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(count, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        BoldButton(onClick = {}) { Text("Open") }
                    }
                }
            }
        }
    }
}
