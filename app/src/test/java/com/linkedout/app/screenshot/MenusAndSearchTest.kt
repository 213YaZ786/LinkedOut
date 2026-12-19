package com.linkedout.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Feed
import com.linkedout.app.core.model.Post
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.data.cache.FeedCache
import com.linkedout.app.data.read.ReadPosts
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.accounts.AccountsScreen
import com.linkedout.app.feature.timeline.TimelineScreen
import com.linkedout.app.navigation.ReadableScroll
import com.linkedout.app.ui.component.SyncFrequency
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 85, Dialer's point 168 on LinkedOut's own screens: a tap on the capsule's folder switch opens the kit's GlassMenu
 * under it (CapsuleMenuOffset), Home's and Accounts'. The switch has not moved, the menu is shown under it (its first
 * row's top at or under the switch's bottom), the menu's own Close action closes it, opened again a row tapped acts and
 * the menu is gone. The screens are drawn through LinkedOutSurface with the app's stores filled, as
 * EdgeGutterBehaviourTest draws them.
 * https://github.com/213YaZ786/Dialer/blob/main/app/src/test/java/com/yaz/dialer/screenshot/MenusAndSearchTest.kt#opensUnderItsAnchor
 * The hold menu is centred on purpose (software rules), not tested here.
 * not ported: allowAndSeen (platform: no permission is asked on these screens), tabs, rowActsInItsTap, menuLeavesWithItsVeil,
 * pill, farEndFocuses, glyphFocuses, magnifier, noFieldAtStart, magnifierOpensFocusedField, barNeverOverTheFilters,
 * barNeverOverTheFiltersFromRest, barNeverOverTheFiltersWhenScrolled, backClosesAndEmpties, leftHandedMagnifierOnTheLeft,
 * openFilterMenu, radio, selected, morePillOpensGlassMenu, twoSims, threeDotsOpensGlassMenuUnderTheButton, callViaOpensGlassMenu,
 * threeDotsKeepsItsRows (platform: Dialer's pill, tabs, dialpad and call screens, none here: Home's and Accounts' search
 * is the capsule's field, its gutter tested in EdgeGutterBehaviourTest.kt#accountsSearchKeepsTheGutter)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class MenusAndSearchTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        RuntimeEnvironment.getApplication().filesDir.listFiles()?.forEach { it.deleteRecursively() }
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
        app<SettingsStore>().update { it.copy(launchRefresh = SyncFrequency.NEVER, welcomeSeen = true, keepPlace = false) }
        follow("sundarpichai", "Sundar Pichai", "Main")
        follow("microsoft", "Microsoft", "Tech")
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private inline fun <reified T : Any> app(): T = GlobalContext.get().get()

    private fun follow(handle: String, name: String, folder: String) {
        val store = app<AccountStore>()
        store.add(handle, AccountKind.PERSON)
        store.updateDisplayName(handle, name)
        store.createFolder(folder)
        store.setFolder(handle, folder)
        runBlocking {
            app<FeedCache>().write(
                Feed(
                    handle = handle, displayName = name,
                    posts = (1..3).map { n ->
                        Post(
                            id = "$handle-$n", authorHandle = handle, authorName = name, text = "A post by $name, number $n.",
                            publishedAtMillis = System.currentTimeMillis() - n * 3_600_000L,
                            permalink = "https://www.linkedin.com/feed/update/urn:li:activity:$handle$n"
                        )
                    },
                    fetchedFromHost = "www.linkedin.com", fetchedAtMillis = System.currentTimeMillis(), headline = "Headline"
                )
            )
        }
        runBlocking { withTimeout(5_000) { app<ReadPosts>().state.first { it.ready } } }
    }

    // firstFrame's frame: the phone's size and the app's own frame around [body].
    private fun firstFrame(body: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) { ReadableScroll { body() } }
            }
        }
        compose.waitForIdle()
    }

    // Material's own close action on the menu's scrim (GlassMenu's onClickLabel), the menu's Back, acted on without a touch.
    private val closeAction = SemanticsMatcher("closes the menu") { it.config.getOrNull(SemanticsActions.OnClick)?.label == "Close" }

    private fun popups() = compose.onAllNodes(isPopup())

    private fun settle() {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    // The switch tapped: it has not moved, the menu is shown under it, Close closes it; opened again, a row tapped acts and
    // the menu is gone.
    private fun opensUnderItsAnchor(anchor: SemanticsMatcher, firstRow: String, pickedRow: String) {
        val before = compose.onAllNodes(anchor).onFirst().fetchSemanticsNode().boundsInWindow
        compose.onAllNodes(anchor).onFirst().performClick()
        settle()
        popups().assertCountEquals(1)
        val pill = compose.onAllNodes(anchor).onFirst().fetchSemanticsNode().boundsInWindow
        assertEquals("the pill moved", before, pill)
        val row = compose.onAllNodes(hasText(firstRow) and hasAnyAncestor(isPopup())).onFirst().fetchSemanticsNode().boundsInWindow
        assertTrue("the row at $row is not under the pill at $pill", row.top >= pill.bottom)
        compose.onAllNodes(closeAction).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        settle()
        popups().assertCountEquals(0)
        compose.onAllNodes(anchor).onFirst().performClick()
        settle()
        compose.onAllNodes(hasText(pickedRow) and hasAnyAncestor(isPopup())).onFirst().performClick()
        settle()
        popups().assertCountEquals(0)
    }

    @Test
    fun homeFolderMenuOpensUnderTheCapsule() {
        firstFrame { TimelineScreen(onOpenAccounts = {}, onOpenPost = {}, onOpenSearch = {}, onOpenFolders = {}, onOpenProfile = { _, _ -> }) }
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodes(hasText("number 1", substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        opensUnderItsAnchor(hasContentDescription("All") and hasClickAction(), "All", "Tech")
    }

    @Test
    fun accountsFolderMenuOpensUnderTheCapsule() {
        firstFrame { AccountsScreen(onOpenFeed = { _, _ -> }, onOpenFolders = {}) }
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodes(hasText("Sundar Pichai"), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        opensUnderItsAnchor(hasContentDescription("All") and hasClickAction(), "All", "Tech")
    }
}
