package com.linkedout.app.screenshot

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.JobCard
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.feature.accounts.AccountsScreen
import com.linkedout.app.feature.search.SearchScreen
import com.linkedout.app.feature.storage.SavedMediaScreen
import androidx.compose.ui.test.onAllNodesWithText
import com.linkedout.app.ui.component.AppBarWithSearch
import com.linkedout.app.ui.component.BannerAction
import com.linkedout.app.ui.component.BarTitle
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.EmptyZone
import com.linkedout.app.ui.component.FloatingTopBar
import com.linkedout.app.ui.component.FolderSwitch
import com.linkedout.app.ui.component.GlassSearchField
import com.linkedout.app.ui.component.MenuPill
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.SearchCapsuleHint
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
 * DRAFT for the user's yes (requests.md point 58), nothing of app/src/main changes: every view's empty page says that
 * view's own words and nothing else, each state alone under its screen's top with no list footer. Drawn with the real
 * EmptyZone, Home's capsule (AppBarWithSearch, SearchCapsuleHint and FolderSwitch as HideReadDraftScreenshotTest draws
 * it), PostCard, FloatingTopBar, GlassSearchField, MenuPill and BannerAction; only the words are the proposal.
 * Pictures: empty_views_liked_draft, _archived_, _folder_no_accounts_, _folder_no_posts_, _all_none_, _older_failed_
 * (Home), _accounts_none_, _accounts_folder_ (Accounts), _search_none_, _search_ready_, _search_nomatch_ (Search),
 * _saved_media_, _activity_log_, _jobs_end_; each with its _edge_font200 and _edge_narrow.
 * Ported from HideReadDraftScreenshotTest (its Koin start, its capsule over the empty zone, its capture and captureEdge
 * pairs):
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/test/java/com/linkedout/app/screenshot/HideReadDraftScreenshotTest.kt#HideReadDraftScreenshotTest
 * not ported: MenuUnderScreen and HomeMenu (no menu opens in these pictures), posts, folders, the menu's groups, the
 * "now" picture (today's words are told by requests.md point 58). Accounts' top is AccountsTopDraftScreenshotTest's
 * TopRow and Field (its menu, its list and the cards are not drawn here); Jobs' card is DraftJobCard
 * (TextSizeDraftScreenshotTest.kt).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class EmptyViewsDraftScreenshotTest : ScreenshotBase() {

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

    private val lastPost = Post(
        id = "7392000000000000002", authorHandle = "microsoft", authorName = "Microsoft",
        text = "Three things we learned shipping accessibility features to a billion people.",
        publishedAtMillis = now - 26 * 60 * 60 * 1000,
        permalink = "https://www.linkedin.com/posts/microsoft_activity-7392000000000000002-efgh",
        stats = PostStats(replies = 41, reposts = 97, likes = 2_100)
    )

    @Test
    fun liked() = capture("empty_views_liked_draft") { HomeEmpty("Liked", "No liked posts", "Hold a post, then tap Like.") }

    @Test
    fun likedEdge() = captureEdge("empty_views_liked_draft") { HomeEmpty("Liked", "No liked posts", "Hold a post, then tap Like.") }

    @Test
    fun archived() = capture("empty_views_archived_draft") { HomeEmpty("Archived", "No archived posts", "Hold a post, then tap Archive.") }

    @Test
    fun archivedEdge() = captureEdge("empty_views_archived_draft") { HomeEmpty("Archived", "No archived posts", "Hold a post, then tap Archive.") }

    @Test
    fun folderNoAccounts() = capture("empty_views_folder_no_accounts_draft") { HomeEmpty("News", "Nothing in News", "File profiles here in Folders.", "Open Folders") }

    @Test
    fun folderNoAccountsEdge() = captureEdge("empty_views_folder_no_accounts_draft") { HomeEmpty("News", "Nothing in News", "File profiles here in Folders.", "Open Folders") }

    @Test
    fun folderNoPosts() = capture("empty_views_folder_no_posts_draft") { HomeEmpty("News", "No posts in News", "Pull down to refresh.") }

    @Test
    fun folderNoPostsEdge() = captureEdge("empty_views_folder_no_posts_draft") { HomeEmpty("News", "No posts in News", "Pull down to refresh.") }

    @Test
    fun allNone() = capture("empty_views_all_none_draft") { HomeEmpty("All", "No posts yet", "Pull down to refresh.") }

    @Test
    fun allNoneEdge() = captureEdge("empty_views_all_none_draft") { HomeEmpty("All", "No posts yet", "Pull down to refresh.") }

    @Test
    fun olderFailed() = capture("empty_views_older_failed_draft") { OlderFailed() }

    @Test
    fun olderFailedEdge() = captureEdge("empty_views_older_failed_draft") { OlderFailed() }

    // The real screens, with the app's Koin module and empty stores: Accounts with nobody followed, Search with nothing
    // saved, Saved media with nothing saved. The state is read from disk off the main thread: the picture waits for its
    // words, as the Compose testing guide's waitUntil does
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-test/src/commonMain/kotlin/androidx/compose/ui/test/ComposeUiTest.kt#waitUntil
    // not ported: waitUntil (the testing API's own, called as it is)
    private fun awaiting(text: String): () -> Unit = {
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }

    @Test
    fun accountsNone() = capture("empty_views_accounts_none_draft", interact = awaiting("Nobody followed yet")) {
        AccountsScreen(onOpenFeed = { _, _ -> }, onOpenFolders = {})
    }

    @Test
    fun accountsNoneEdge() = captureEdge("empty_views_accounts_none_draft", interact = awaiting("Nobody followed yet")) {
        AccountsScreen(onOpenFeed = { _, _ -> }, onOpenFolders = {})
    }

    @Test
    fun accountsFolder() = capture("empty_views_accounts_folder_draft") { AccountsEmpty("News", "Nothing in News", "File profiles here in Folders.", "Open Folders") }

    @Test
    fun accountsFolderEdge() = captureEdge("empty_views_accounts_folder_draft") { AccountsEmpty("News", "Nothing in News", "File profiles here in Folders.", "Open Folders") }

    @Test
    fun searchNone() = capture("empty_views_search_none_draft", interact = awaiting("Nothing saved yet")) {
        SearchScreen(onBack = {}, onOpenPost = {}, onOpenProfile = { _, _ -> })
    }

    @Test
    fun searchNoneEdge() = captureEdge("empty_views_search_none_draft", interact = awaiting("Nothing saved yet")) {
        SearchScreen(onBack = {}, onOpenPost = {}, onOpenProfile = { _, _ -> })
    }

    @Test
    fun searchReady() = capture("empty_views_search_ready_draft") { SearchEmpty(typed = "", placeholder = "Search 1,204 saved posts", line = null) }

    @Test
    fun searchReadyEdge() = captureEdge("empty_views_search_ready_draft") { SearchEmpty(typed = "", placeholder = "Search 1,204 saved posts", line = null) }

    @Test
    fun searchNoMatch() = capture("empty_views_search_nomatch_draft") { SearchEmpty(typed = "zzzq", placeholder = "Search 1,204 saved posts", line = "No saved post matches") }

    @Test
    fun searchNoMatchEdge() = captureEdge("empty_views_search_nomatch_draft") { SearchEmpty(typed = "zzzq", placeholder = "Search 1,204 saved posts", line = "No saved post matches") }

    @Test
    fun savedMedia() = capture("empty_views_saved_media_draft", interact = awaiting("Nothing saved yet")) {
        SavedMediaScreen(onBack = {}, onOpenPost = { _, _ -> })
    }

    @Test
    fun savedMediaEdge() = captureEdge("empty_views_saved_media_draft", interact = awaiting("Nothing saved yet")) {
        SavedMediaScreen(onBack = {}, onOpenPost = { _, _ -> })
    }

    // The Activity log's empty page is drawn by ActivityLogGutterDraftScreenshotTest with the real screen.

    @Test
    fun jobsEnd() = capture("empty_views_jobs_end_draft") { JobsEnd() }

    @Test
    fun jobsEndEdge() = captureEdge("empty_views_jobs_end_draft") { JobsEnd() }

    // Home on a feed with nothing to show: the capsule with the feed's name, then the state alone.
    @Composable
    private fun HomeEmpty(feed: String, title: String, message: String, action: String? = null) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current)) {
            HomeCapsule(feed)
            EmptyZone(title = title, message = message, actionLabel = action, onAction = action?.let { {} }, modifier = Modifier.weight(1f))
        }
    }

    @Composable
    private fun HomeCapsule(feed: String) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            AppBarWithSearch(
                inputField = { SearchCapsuleHint(LinkedOutIcons.Search, listOf("Search saved posts"), onClick = {}) },
                navigationIcon = {
                    Box(Modifier.semantics { heading(); contentDescription = "Home" }) {
                        FolderSwitch(
                            icon = LinkedOutIcons.Folder,
                            trailingIcon = LinkedOutIcons.ExpandMore,
                            label = feed,
                            expanded = false,
                            onClick = {}
                        )
                    }
                }
            )
        }
    }

    // The last card, then the one line (bodyMedium) and its button, centred, in place of the footer.
    @Composable
    private fun OlderFailed() {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current)) {
            HomeCapsule("All")
            PostCard(post = lastPost, onClick = {}, onOpenLink = {}, onDownload = {})
            Column(
                Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Older posts did not load",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                BoldButton(onClick = {}) { Text("Try again") }
            }
        }
    }

    // Accounts: AccountsTopDraftScreenshotTest's row (the folder pill when a folder is chosen, Folders at the right) and
    // its paste field, then the state under the field.
    @Composable
    private fun AccountsEmpty(folder: String?, title: String, message: String, action: String? = null) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = BannerActionSize + 16.dp)
                    .padding(horizontal = 16.dp + LocalReadableInset.current, vertical = BannerGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(BannerActionSize))
                Box(Modifier.weight(1f).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                    if (folder != null) {
                        MenuPill(icon = LinkedOutIcons.Folder, label = folder, expanded = false, trailingIcon = LinkedOutIcons.ExpandMore, onClick = {})
                    }
                }
                Box(Modifier.size(BannerActionSize), contentAlignment = Alignment.Center) {
                    BannerAction(icon = LinkedOutIcons.Folder, label = "Folders", onClick = {})
                }
            }
            GlassSearchField(
                value = "",
                onValueChange = {},
                placeholder = "Profile address",
                leadingIcon = { Icon(LinkedOutIcons.Search, contentDescription = null) },
                trailingIcon = {
                    Surface(
                        onClick = {},
                        shape = ButtonDefaults.textShape,
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier.heightIn(min = ButtonDefaults.MinHeight).padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Paste", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp + LocalReadableInset.current)
            )
            EmptyZone(title = title, message = message, actionLabel = action, onAction = action?.let { {} }, modifier = Modifier.weight(1f))
        }
    }

    // Search: the bar with Back, the glass field, and under it one centred line when there is one.
    @Composable
    private fun SearchEmpty(typed: String, placeholder: String, line: String?) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            FloatingTopBar(title = { BarTitle("Search") }, navigationIcon = { BackBox() })
            Column(Modifier.padding(horizontal = 16.dp + LocalReadableInset.current), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                GlassSearchField(
                    value = typed,
                    onValueChange = {},
                    placeholder = placeholder,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                )
                if (line != null) {
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Saved media and Activity log: the floating bar with Back, then the state.
    @Composable
    private fun BarPage(bar: String, title: String, message: String) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            FloatingTopBar(title = { BarTitle(bar) }, navigationIcon = { BackBox() })
            EmptyZone(title = title, message = message, modifier = Modifier.weight(1f))
        }
    }

    // Jobs at the end of its results: the cards, then nothing where "No more offers for this search." stood.
    @Composable
    private fun JobsEnd() {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FloatingTopBar(title = { BarTitle("Jobs") }, navigationIcon = { BackBox() })
            DraftJobCard(JobCard(id = "1", title = "Senior Research Engineer Surgical Algorithms", company = "Cochlear", location = "Vallauris", url = ""), "5 days ago", null)
            DraftJobCard(JobCard(id = "2", title = "Ingénieur R&D Instruments Chirurgicaux", company = "eCential Robotics", location = "Gières", url = ""), "6 days ago", "Be an early applicant")
        }
    }

    // The 48 dp target of the other drafts' bars.
    @Composable
    private fun BackBox() {
        Box(Modifier.size(48.dp).clickable(onClick = {}), contentAlignment = Alignment.Center) {
            Icon(LinkedOutIcons.ArrowBack, contentDescription = "Back")
        }
    }

    private val BannerGap = 8.dp
    private val BannerActionSize = 44.dp
}
