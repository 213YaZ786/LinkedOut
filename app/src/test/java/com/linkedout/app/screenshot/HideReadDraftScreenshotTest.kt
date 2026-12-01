package com.linkedout.app.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.AppBarWithSearch
import com.linkedout.app.ui.component.CapsuleMenuOffset
import com.linkedout.app.feature.timeline.AllReadState
import com.linkedout.app.feature.timeline.HideReadGroup
import com.linkedout.app.feature.timeline.readFiltered
import com.linkedout.app.ui.component.DropdownMenuGroup
import com.linkedout.app.ui.component.FolderSwitch
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.SearchCapsuleHint
import com.linkedout.app.ui.component.SelectableDropdownMenuItem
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
 * DRAFT for the user's yes (requests.md point 54), nothing of app/src/main changes: "Hide read" in Home's feed menu.
 * hide_read_menu_now: today's feed menu as TimelineScreen.kt builds it (All with its count and two folders, then Liked and
 * Archived), All selected, open under the feed pill of the capsule. hide_read_menu_draft: the same with a third group holding
 * CheckableDropdownMenuItem(checked = true, text = "Hide read"), the three groups counting three. hide_read_empty_draft:
 * Home's own empty state (EmptyZone as TimelineScreen's EmptyState calls it) when every post is read: "All read", with the
 * action "Show read" that turns the filter off. The menu is drawn inline over a scrim, as MenuUnderCapsuleDraftScreenshotTest
 * does, since Robolectric draws no Popup.
 *
 * Ports:
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/ui/component/GlassMenu.kt#CheckableDropdownMenuItem
 * https://raw.githubusercontent.com/Ranchero-Software/NetNewsWire/main/Modules/Account/Sources/Account/SidebarItem.swift#readFiltered
 * (NetNewsWire's readFiltered: the read filter is a per-feed switch, on or off, that hides what is read; here one switch for
 * the feed shown, ticked when on.)
 * not ported: SidebarItem's other members (identifier tables, unread counts, the Feed and Folder cases), the filter's storage
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class HideReadDraftScreenshotTest : ScreenshotBase() {

    // PostCard reads the post marks through Koin.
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

    private val folders = listOf("Main", "Clients")

    // GlassMenu's MenuWidth (private there).
    private val menuWidth = 280.dp

    @Test
    fun now() = capture("hide_read_menu_now") { HomeMenu(withHideRead = false) }

    @Test
    fun draft() = capture("hide_read_menu_draft") { HomeMenu(withHideRead = true) }

    @Test
    fun draftEdge() = captureEdge("hide_read_menu_draft") { HomeMenu(withHideRead = true) }

    @Test
    fun empty() = capture("hide_read_empty_draft") { EmptyHome() }

    @Test
    fun emptyEdge() = captureEdge("hide_read_empty_draft") { EmptyHome() }

    // TimelineScreen's capsule and its feed menu, open.
    @Composable
    private fun HomeMenu(withHideRead: Boolean) {
        var anchor by remember { mutableStateOf(IntOffset.Zero) }
        val groups = if (withHideRead) 3 else 2
        MenuUnderScreen(
            anchor = anchor,
            gap = CapsuleMenuOffset.y,
            screen = {
                Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current)) {
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        AppBarWithSearch(
                            inputField = { SearchCapsuleHint(LinkedOutIcons.Search, listOf("Search saved posts"), onClick = {}) },
                            navigationIcon = { CapsuleFolder(onFolder = { anchor = it }) }
                        )
                    }
                    posts.forEachIndexed { i, post ->
                        PostCard(post = post, onClick = {}, onOpenLink = {}, onDownload = {}, unread = i == 0)
                    }
                }
            }
        ) {
            DropdownMenuGroup(index = 0, count = groups) {
                SelectableDropdownMenuItem(selected = true, onClick = {}, text = "All", count = 3)
                folders.forEach { name -> SelectableDropdownMenuItem(selected = false, onClick = {}, text = name, count = 3) }
            }
            DropdownMenuGroup(index = 1, count = groups) {
                listOf("Liked", "Archived").forEach { SelectableDropdownMenuItem(selected = false, onClick = {}, text = it) }
            }
            if (withHideRead) {
                HideReadGroup(checked = readFiltered(mapOf("" to true), ""), onCheckedChange = {})
            }
        }
    }

    // Home with the filter on and every post read: the capsule, then the screen's own empty zone.
    @Composable
    private fun EmptyHome() {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current)) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                AppBarWithSearch(
                    inputField = { SearchCapsuleHint(LinkedOutIcons.Search, listOf("Search saved posts"), onClick = {}) },
                    navigationIcon = { CapsuleFolder(onFolder = {}) }
                )
            }
            AllReadState(onShowRead = {}, modifier = Modifier.weight(1f))
        }
    }

    @Composable
    private fun CapsuleFolder(onFolder: (IntOffset) -> Unit) {
        Box(Modifier.semantics { heading(); contentDescription = "Home" }) {
            FolderSwitch(
                icon = LinkedOutIcons.Folder,
                trailingIcon = LinkedOutIcons.ExpandMore,
                label = "All",
                expanded = true,
                onClick = {},
                modifier = Modifier.onGloballyPositioned {
                    val at = it.positionInRoot()
                    onFolder(IntOffset((at.x + it.size.width / 2).toInt(), (at.y + it.size.height).toInt()))
                }
            )
        }
    }

    // The scrim, then the menu centred under the anchor, 12 dp from the screen's sides, in no glass backdrop.
    @Composable
    private fun MenuUnderScreen(
        anchor: IntOffset,
        gap: Dp,
        screen: @Composable () -> Unit,
        menu: @Composable ColumnScope.() -> Unit
    ) {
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
            screen()
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)))
            val menuPx = with(density) { menuWidth.roundToPx() }
            val margin = with(density) { 12.dp.roundToPx() }
            val below = with(density) { gap.roundToPx() }
            val x = (anchor.x - origin.x - menuPx / 2).coerceIn(margin, (width - menuPx - margin).coerceAtLeast(margin))
            CompositionLocalProvider(LocalGlassBackdrop provides null) {
                Column(
                    Modifier.offset { IntOffset(x, anchor.y - origin.y + below) }.width(menuWidth),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    content = menu
                )
            }
        }
    }
}
