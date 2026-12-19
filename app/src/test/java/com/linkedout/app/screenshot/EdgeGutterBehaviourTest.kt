package com.linkedout.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Feed
import com.linkedout.app.core.model.FollowedAccount
import com.linkedout.app.core.model.JobCard
import com.linkedout.app.core.model.JobDetail
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.core.network.HostThrottle
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.data.cache.FeedCache
import com.linkedout.app.data.linkedin.LinkedInHost
import com.linkedout.app.data.read.ReadPosts
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.accounts.AccountRow
import com.linkedout.app.feature.accounts.AccountsScreen
import com.linkedout.app.feature.accounts.FoldersContent
import com.linkedout.app.feature.feed.FeedScreen
import com.linkedout.app.feature.jobs.JobDetailContent
import com.linkedout.app.feature.jobs.JobDetailUiState
import com.linkedout.app.feature.jobs.JobsContent
import com.linkedout.app.feature.jobs.JobsUiState
import com.linkedout.app.feature.search.SearchContent
import com.linkedout.app.feature.search.SearchUiState
import com.linkedout.app.feature.settings.SettingsScreen
import com.linkedout.app.feature.timeline.TimelineScreen
import com.linkedout.app.navigation.ReadableScroll
import com.linkedout.app.ui.component.DockClearance
import com.linkedout.app.ui.component.LocalDockPadding
import com.linkedout.app.ui.component.PageGutter
import com.linkedout.app.ui.component.SyncFrequency
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 85 (Dialer's point 176): a row's capsule never reaches the window's edge. Each real screen of the app is drawn at
 * phone width through LinkedOutSurface (its theme, glass look and ground, LocalLeftHanded from the setting) with fixed
 * data, and every node with a click action at least 40 % as wide as the window must keep PageGutter (half a dp of
 * tolerance) from both edges. Bounds are the node's unclipped ones (a capsule cut by the window would read as touching
 * it), as androidx's getUnclippedBoundsInRoot.
 * https://github.com/213YaZ786/Dialer/blob/main/app/src/test/java/com/yaz/dialer/screenshot/EdgeGutterBehaviourTest.kt#assertGutters
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-test/src/commonMain/kotlin/androidx/compose/ui/test/BoundsAssertions.kt#getUnclippedBoundsInRoot
 * The data and Koin are ScrolledPagesScreenshotTest's (https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/ScrolledPagesScreenshotTest.kt#follow):
 * the accounts and their cached feeds filled into the app's own stores, the network answered 404 by an interceptor.
 * Home's up button above the dock (point 80) is measured here too, as it needs Home's data.
 * not ported: assertLeftPositionInRootIsEqualTo (platform: this test reads the edges itself), the other assert helpers of
 * BoundsAssertions (platform: this test reads the edges itself); allow, many, contacts, tabs, recentsKeepsTheGutter,
 * favoritesKeepsTheGutter, numberPageKeepsTheGutter, helplinesKeepTheGutter, callStatisticsKeepTheGutter,
 * dialpadMatchesKeepTheGutter, contactsSearchKeepsTheGutter (platform: Dialer's own screens, none here);
 * tabsSearchKeepsTheGutter (in EdgeGutterBehaviourTest.kt#accountsSearchKeepsTheGutter: Home's search capsule opens the
 * Search page, tested in EdgeGutterBehaviourTest.kt#searchResultsKeepTheGutter); the keyboard (platform: Robolectric
 * shows no soft keyboard)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class EdgeGutterBehaviourTest : ScreenshotBase() {

    // Every request answered 404 here, none sent.
    private val answered = module {
        single<HttpClient> {
            HttpClient(OkHttp) {
                expectSuccess = false
                engine {
                    addInterceptor { chain ->
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(404)
                            .message("Not Found")
                            .body("".toResponseBody("text/html".toMediaType()))
                            .build()
                    }
                }
            }
        }
    }

    @Before
    fun startKoinOnce() {
        RuntimeEnvironment.getApplication().filesDir.listFiles()?.forEach { it.deleteRecursively() }
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule, answered)
        }
        app<SettingsStore>().update {
            it.copy(launchRefresh = SyncFrequency.NEVER, welcomeSeen = true, keepPlace = false)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private inline fun <reified T : Any> app(): T = GlobalContext.get().get()

    private var gutterPx = 0f

    // firstFrame: the phone's size, the app's own frame around [body] (LinkedOutSurface), Left-handed when asked.
    private fun firstFrame(leftHanded: Boolean = false, body: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(themeMode = ThemeMode.LIGHT, leftHanded = leftHanded), dynamicColor = false) {
                    gutterPx = with(LocalDensity.current) { PageGutter.toPx() }
                    ReadableScroll { body() }
                }
            }
        }
        compose.waitForIdle()
    }

    // The unclipped left and right of a node in the root (BoundsAssertions' getUnclippedBoundsInRoot).
    private fun edges(node: SemanticsNode): Pair<Float, Float> {
        val left = node.layoutInfo.coordinates.positionInRoot().x
        return left to left + node.layoutInfo.coordinates.size.width
    }

    private fun assertGutters(state: String) {
        val root = compose.onRoot().fetchSemanticsNode()
        val rootWidth = edges(root).second
        val half = 0.5f * RuntimeEnvironment.getApplication().resources.displayMetrics.density
        val wide = compose.onAllNodes(
            SemanticsMatcher("a wide click") { node ->
                // Exempt: a node whose middle is outside the window (a page laid out beside the shown one).
                // A disabled click is no tap target (the profile's banner without a picture, a full-bleed cover).
                node.config.getOrNull(SemanticsActions.OnClick) != null && !node.config.contains(SemanticsProperties.Disabled) && edges(node).let {
                    it.second - it.first >= 0.4f * rootWidth && (it.first + it.second) / 2f in 0f..rootWidth
                }
            }
        ).fetchSemanticsNodes()
        assertTrue("$state: no wide click found", wide.isNotEmpty())
        // Dialer's worst (https://github.com/213YaZ786/Dialer/blob/main/app/src/test/java/com/yaz/dialer/screenshot/EdgeGutterBehaviourTest.kt#assertGutters),
        // kept with the node that owns it so a failure names it.
        val nearest = wide.minBy { node -> edges(node).let { (l, r) -> minOf(l, rootWidth - r) } }
        val worst = edges(nearest).let { (l, r) -> minOf(l, rootWidth - r) }
        assertTrue(
            "$state: nearest capsule edge ${worst / (gutterPx / 16f)} dp from the window, gutter 16 dp, node ${nearest.config}",
            worst >= gutterPx - half
        )
    }

    // The screen's own text on screen, then idle.
    private fun waitFor(text: String) {
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    private fun settle() {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    // Ages sit in the middle of their hour, so a run does not move from the next.
    private fun ago(hours: Long) = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(hours) - TimeUnit.MINUTES.toMillis(30)

    private fun postId(handle: String, n: Int) = (if (handle == "microsoft") 7_392_000_000_000_000_200L else 7_392_000_000_000_000_100L) + n

    private fun posts(handle: String, name: String, kind: AccountKind, count: Int) = (1..count).map { n ->
        val id = postId(handle, n)
        Post(
            id = id.toString(),
            authorHandle = handle,
            authorKind = kind,
            authorName = name,
            text = "Excited to share what the team at $name has been building this year, update number $n.",
            publishedAtMillis = ago(n.toLong()),
            permalink = "https://www.linkedin.com/posts/${handle}_activity-$id-abcd",
            stats = PostStats(replies = 2, reposts = 5, likes = 40)
        )
    }

    // ScrolledPagesScreenshotTest's follow: the account, its name, its folder and its cached feed.
    private fun follow(handle: String, name: String, kind: AccountKind, folder: String, headline: String, count: Int) {
        val store = app<AccountStore>()
        store.add(handle, kind)
        store.updateDisplayName(handle, name)
        store.createFolder(folder)
        store.setFolder(handle, folder)
        runBlocking {
            app<FeedCache>().write(
                Feed(
                    handle = handle,
                    displayName = name,
                    posts = posts(handle, name, kind, count),
                    fetchedFromHost = "www.linkedin.com",
                    fetchedAtMillis = System.currentTimeMillis(),
                    headline = headline.takeIf { kind == AccountKind.PERSON },
                    currentCompany = headline.takeIf { kind != AccountKind.PERSON }
                )
            )
        }
        // Everything unread until the read marks are back from the disk.
        runBlocking { withTimeout(5_000) { app<ReadPosts>().state.first { it.ready } } }
    }

    private fun twoAccounts(count: Int) {
        follow("sundarpichai", "Sundar Pichai", AccountKind.PERSON, "Main", "CEO at Google and Alphabet", count)
        follow("microsoft", "Microsoft", AccountKind.COMPANY, "Tech", "Software Development", count)
    }

    private fun manyAccounts(count: Int) {
        (1..count).forEach { n ->
            follow("reader$n", "Reader $n", AccountKind.PERSON, if (n % 2 == 0) "Tech" else "Main", "Headline of reader $n", 1)
        }
    }

    private fun home(leftHanded: Boolean = false) = firstFrame(leftHanded) {
        TimelineScreen(onOpenAccounts = {}, onOpenPost = {}, onOpenSearch = {}, onOpenFolders = {}, onOpenProfile = { _, _ -> })
    }

    // ---- Home

    @Test
    fun homeLongListKeepsTheGutter() {
        twoAccounts(15)
        home()
        waitFor("update number 1.")
        assertGutters("home, long list")
    }

    @Test
    fun homeShortListKeepsTheGutter() {
        follow("sundarpichai", "Sundar Pichai", AccountKind.PERSON, "Main", "CEO at Google and Alphabet", 1)
        home()
        waitFor("update number 1.")
        assertGutters("home, short list")
    }

    @Test
    fun homeLeftHandedLongListKeepsTheGutter() {
        twoAccounts(15)
        home(leftHanded = true)
        waitFor("update number 1.")
        assertGutters("home, long list, left-handed")
    }

    // A folder chosen from the capsule's menu: the menu is a popup, a row of it tapped.
    @Test
    fun homeFolderChosenKeepsTheGutter() {
        twoAccounts(15)
        home()
        waitFor("update number 1.")
        compose.onAllNodes(hasContentDescription("All") and hasClickAction()).onFirst().performClick()
        settle()
        compose.onAllNodes(hasText("Tech") and hasAnyAncestor(isPopup())).onFirst().performClick()
        settle()
        waitFor("Microsoft has been building")
        assertGutters("home, a folder chosen")
    }

    // Hide read on, the first account's posts read: its cards leave, the second's stay.
    @Test
    fun homeHideReadKeepsTheGutter() {
        twoAccounts(15)
        app<SettingsStore>().update { it.copy(hideRead = mapOf("" to true)) }
        app<ReadPosts>().mark((1..15).map { postId("sundarpichai", it).toString() })
        runBlocking { withTimeout(5_000) { app<ReadPosts>().state.first { it.ids.size >= 15 } } }
        home()
        waitFor("Microsoft has been building")
        assertGutters("home, Hide read on")
    }

    // Every post read with the filter on: the screen's own "All read" state.
    @Test
    fun homeAllReadKeepsTheGutter() {
        follow("sundarpichai", "Sundar Pichai", AccountKind.PERSON, "Main", "CEO at Google and Alphabet", 3)
        app<SettingsStore>().update { it.copy(hideRead = mapOf("" to true)) }
        app<ReadPosts>().mark((1..3).map { postId("sundarpichai", it).toString() })
        runBlocking { withTimeout(5_000) { app<ReadPosts>().state.first { it.ids.size >= 3 } } }
        home()
        waitFor("All read")
        assertGutters("home, every post read")
    }

    // ---- Accounts

    private fun accounts(leftHanded: Boolean = false) = firstFrame(leftHanded) {
        AccountsScreen(onOpenFeed = { _, _ -> }, onOpenFolders = {})
    }

    @Test
    fun accountsLongListKeepsTheGutter() {
        manyAccounts(25)
        accounts()
        waitFor("Reader 1")
        assertGutters("accounts, long list")
    }

    @Test
    fun accountsShortListKeepsTheGutter() {
        manyAccounts(2)
        accounts()
        waitFor("Reader 1")
        assertGutters("accounts, short list")
    }

    @Test
    fun accountsLeftHandedLongListKeepsTheGutter() {
        manyAccounts(25)
        accounts(leftHanded = true)
        waitFor("Reader 1")
        assertGutters("accounts, long list, left-handed")
    }

    @Test
    fun accountsSearchKeepsTheGutter() {
        manyAccounts(25)
        accounts()
        waitFor("Reader 1")
        compose.onNode(hasSetTextAction()).performTextInput("Reader 1")
        compose.waitForIdle()
        assertGutters("accounts, search with a query")
    }

    // ---- A profile

    @Test
    fun profileKeepsTheGutter() {
        app<HostThrottle>().penalise(LinkedInHost.HOST, retryAfterSeconds = 3_600L)
        follow("sundarpichai", "Sundar Pichai", AccountKind.PERSON, "Main", "CEO at Google and Alphabet", 15)
        firstFrame { FeedScreen(handle = "sundarpichai", kind = AccountKind.PERSON, onBack = {}, onOpenPost = {}, onOpenProfile = { _, _ -> }) }
        waitFor("update number 1.")
        assertGutters("profile")
    }

    // ---- Search

    private val now = System.currentTimeMillis()

    private val results = (1..12).map { n ->
        Post(
            id = "73920000000000008%02d".format(n),
            authorHandle = "reader$n",
            authorName = "Reader $n",
            text = "Our accessibility team read every note you sent, and the captions are better for it.",
            publishedAtMillis = now - (n + 30) * 60 * 60 * 1000L,
            permalink = "https://www.linkedin.com/posts/reader${n}_activity-73920000000000008%02d-ijkl".format(n),
            stats = PostStats(replies = n, reposts = 2 * n, likes = 10 * n)
        )
    }

    private fun search(state: SearchUiState, typed: String, recent: List<String> = emptyList()) = firstFrame {
        SearchContent(
            state = state,
            typed = typed,
            showCounts = true,
            onQueryChange = {},
            onOpenPost = {},
            onOpenProfile = { _, _ -> },
            onDownload = { _, _ -> },
            focusRequest = false,
            recentSearchQueries = recent
        )
    }

    @Test
    fun searchResultsKeepTheGutter() {
        search(SearchUiState(query = "accessibility team", loaded = true, savedCount = 1_204, results = results), "accessibility team")
        assertGutters("search, results")
    }

    @Test
    fun searchRecentKeepsTheGutter() {
        search(SearchUiState(query = "", loaded = true, savedCount = 1_204), "", listOf("accessibility", "@sundarpichai", "hiring", "Microsoft"))
        assertGutters("search, recent searches")
    }

    // ---- Folders

    private fun folders(open: String?, rows: Int, leftHanded: Boolean = false) = firstFrame(leftHanded) {
        val list = (1..rows).map { AccountRow("peer$it", AccountKind.PERSON, "Peer $it", null, null, "Peers") } +
            AccountRow("chu", AccountKind.COMPANY, "CHU de Nantes", null, null, "Companies")
        FoldersContent(
            rows = list,
            folders = listOf(FollowedAccount.MAIN, "Peers", "Companies"),
            open = open,
            snapFraction = null,
            onSnapFraction = {},
            onToggle = {},
            onRename = {},
            onDelete = {},
            onFile = { _, _ -> },
            onCreate = {}
        )
    }

    @Test
    fun foldersClosedKeepTheGutter() {
        folders(open = null, rows = 3)
        assertGutters("folders, closed")
    }

    @Test
    fun foldersOpenLongKeepTheGutter() {
        folders(open = "Peers", rows = 25)
        assertGutters("folders, a long one open")
    }

    @Test
    fun foldersLeftHandedKeepTheGutter() {
        folders(open = "Peers", rows = 25, leftHanded = true)
        assertGutters("folders, left-handed")
    }

    // ---- Settings

    private fun settings(leftHanded: Boolean = false) = firstFrame(leftHanded) {
        SettingsScreen(onOpenDebugLog = {}, onOpenSavedMedia = {}, onOpenWelcome = {}, onOpenConnection = {})
    }

    @Test
    fun settingsKeepTheGutter() {
        settings()
        assertGutters("settings")
    }

    @Test
    fun settingsOpenSectionKeepsTheGutter() {
        settings()
        compose.onAllNodesWithText("Appearance").onFirst().performClick()
        compose.waitForIdle()
        assertGutters("settings, Appearance open")
    }

    @Test
    fun settingsLeftHandedKeepTheGutter() {
        settings(leftHanded = true)
        assertGutters("settings, left-handed")
    }

    // ---- Jobs and an offer

    private val cards = (1..12).map { n ->
        JobCard(
            id = "$n", title = "Ingénieur en développement de micropuces numéro $n", company = "Inserm", location = "Marseille",
            postedDate = "2026-11-28", url = "", badges = listOf("Actively hiring")
        )
    }

    private val detail = JobDetail(
        id = "1",
        title = "Ingénieur en développement de micropuces pour analyse biomédicale H/F",
        company = "Inserm",
        companyUrl = "https://www.linkedin.com/company/inserm",
        location = "Marseille",
        postedAgo = "5 days ago",
        applicants = "75 applicants",
        description = "L'Inserm recrute un ingénieur pour concevoir et caractériser des micropuces dédiées à l'analyse " +
            "biomédicale, au sein d'une équipe de recherche pluridisciplinaire.",
        criteria = listOf("Seniority level" to "Entry level", "Employment type" to "Full-time"),
        url = ""
    )

    private fun jobs(state: JobsUiState) = firstFrame {
        JobsContent(
            state = state, saved = emptyList(), setKeywords = {}, setLocation = {}, search = {}, setFilters = {},
            loadMore = {}, onOpenJob = {}
        )
    }

    @Test
    fun jobsLongListKeepsTheGutter() {
        jobs(JobsUiState(keywords = "ingénieur", location = "France", searched = "ingénieur" to "France", cards = cards, count = "Over 2,000 offers"))
        assertGutters("jobs, long list")
    }

    @Test
    fun jobsShortListKeepsTheGutter() {
        jobs(JobsUiState(keywords = "ingénieur", location = "France", searched = "ingénieur" to "France", cards = cards.take(1)))
        assertGutters("jobs, short list")
    }

    @Test
    fun offerKeepsTheGutter() {
        firstFrame {
            JobDetailContent(
                id = detail.id, state = JobDetailUiState(loading = false, detail = detail), kept = false,
                onToggleSave = {}, onRetry = {}, onOpenCompany = { _, _ -> }
            )
        }
        assertGutters("offer")
    }

    // ---- Point 80: Home's up button above the dock

    // MainTabs gives every page LocalDockPadding = DockClearance (a phone, no navigation bar here); the floating dock fills
    // that room at the bottom. The list is scrolled by a swipe so the button shows; its bottom must sit above the dock's top.
    @Test
    fun homeUpButtonSitsAboveTheDock() {
        twoAccounts(15)
        firstFrame {
            CompositionLocalProvider(LocalDockPadding provides DockClearance) {
                TimelineScreen(onOpenAccounts = {}, onOpenPost = {}, onOpenSearch = {}, onOpenFolders = {}, onOpenProfile = { _, _ -> })
            }
        }
        waitFor("update number 1.")
        swipe()
        swipe()
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasContentDescription("Back to the top"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        val rootHeight = compose.onRoot().fetchSemanticsNode().size.height
        val dockTop = rootHeight - with(compose.density) { DockClearance.toPx() }
        val button = compose.onAllNodes(hasContentDescription("Back to the top") and hasClickAction()).onFirst().fetchSemanticsNode()
        val bottom = button.boundsInRoot.bottom
        assertTrue("the up button's bottom $bottom is not above the dock's top $dockTop", bottom <= dockTop)
    }
}
