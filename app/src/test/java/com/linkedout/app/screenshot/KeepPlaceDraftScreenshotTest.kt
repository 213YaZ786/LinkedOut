package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.settings.SettingsIcons
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.ScrollUpButton
import com.linkedout.app.ui.component.SettingsActionTile
import com.linkedout.app.ui.component.SettingsSectionTitle
import com.linkedout.app.ui.component.SettingsSwitchTile
import com.linkedout.app.ui.component.SettingsTileGrid
import com.linkedout.app.ui.component.navigationBarBottom
import com.linkedout.app.ui.component.statusBarTop
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.glass.LocalGlassBackdrop
import com.linkedout.app.ui.glass.glassSource
import com.linkedout.app.ui.glass.rememberGlassBackdrop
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
 * DRAFT for the user's yes (requests.md point 53), nothing of app/src/main changes: Home keeps its place and counts the
 * new posts above it on the way back to the top.
 * keep_place_now: Home's list of four cards (two unread) and today's bare arrow, placed as TimelineScreen.kt:479 places it
 * (BottomEnd, end 16 dp plus the readable inset, bottom 16 dp plus the navigation bar).
 * keep_place_draft: the same button with the count, ScrollUpButton(text = "12 new", label = "12 new posts above, back to the
 * top"), an icon and a label in one capsule as Material's ExtendedFloatingActionButton lays them out:
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/FloatingActionButton.kt#ExtendedFloatingActionButton
 * keep_place_draft_one: "1 new". keep_place_settings_draft: Settings' Reading section (Start on, Refresh at launch,
 * LinkedIn links) with one more switch tile, "Keep my place".
 * The list is the glass source the button bends, as PullLoadDraftScreenshotTest sets it, the cards PostCardScreenshotTest's.
 * not ported: ExtendedFloatingActionButton's elevation, interactionSource, expanded-state animation and its Surface
 * (ScrollUpButton's FloatingRoundButton draws the glass capsule), SettingsScreen's view model, dialogs and the dock padding.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class KeepPlaceDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The card writes the age against the clock, so the posts are dated from it.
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
            id = "7392000000000000002", authorHandle = "satyanadella", authorName = "Satya Nadella",
            text = "A good week for the people building tools that others build on.",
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

    @Test
    fun now() = capture("keep_place_now") { Home(text = null, label = "Back to the top") }

    @Test
    fun draft() = capture("keep_place_draft") { Home(text = "12 new", label = "12 new posts above, back to the top") }

    @Test
    fun draftOne() = capture("keep_place_draft_one") { Home(text = "1 new", label = "1 new post above, back to the top") }

    @Test
    fun draftEdge() = captureEdge("keep_place_draft") { Home(text = "12 new", label = "12 new posts above, back to the top") }

    @Test
    fun settings() = capture("keep_place_settings_draft") { ReadingSection() }

    @Test
    fun settingsEdge() = captureEdge("keep_place_settings_draft") { ReadingSection() }


    // The list under the button, the button over it, as TimelineScreen places both.
    @Composable
    private fun Home(text: String?, label: String) {
        val look = LocalGlass.current
        val backdrop = rememberGlassBackdrop()
        CompositionLocalProvider(LocalGlassBackdrop provides backdrop.takeIf { look != null }) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().then(if (look != null) Modifier.glassSource(backdrop, look) else Modifier)) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = LocalReadableInset.current,
                            end = LocalReadableInset.current,
                            top = statusBarTop(),
                            bottom = navigationBarBottom()
                        )
                    ) {
                        items(posts, key = { it.id }) { post ->
                            PostCard(
                                post = post, onClick = {}, onOpenLink = {}, onDownload = {},
                                unread = post === posts[0] || post === posts[1]
                            )
                        }
                    }
                }
                ScrollUpButton(
                    visible = true,
                    icon = LinkedOutIcons.ArrowUp,
                    onClick = {},
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp + LocalReadableInset.current, bottom = 16.dp + navigationBarBottom()),
                    text = text,
                    label = label
                )
            }
        }
    }

    // Settings' Reading page: its three tiles as SettingsScreen builds them, and the new switch.
    @Composable
    private fun ReadingSection() {
        val tiles = listOf(
            SettingsActionTile(
                id = "startTab", name = "Start on", title = "Start on", icon = LinkedOutIcons.Home,
                value = "Home", summary = "Home"
            ),
            SettingsSwitchTile(
                id = "keepPlace", name = "Keep my place", title = "Keep my place", icon = LinkedOutIcons.BookmarkRounded,
                summary = "Home opens where you left it.", checked = true, onChange = {}
            ),
            SettingsActionTile(
                id = "refreshLaunch", name = "Refresh at launch", title = "Refresh at launch", icon = SettingsIcons.Timer,
                value = "After 1 h", summary = "The feed is read at launch when it is older than 1 h."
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
