package com.linkedout.app.screenshot

import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.settings.RefreshDialog
import com.linkedout.app.feature.settings.SettingsScreen
import com.linkedout.app.ui.component.SyncFrequency
import org.koin.core.context.GlobalContext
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
 * Settings as drawn on a phone and a tablet, by day and by night, with the settings a first run has. Ported from
 * Language's SettingsScreenshotTest
 * https://github.com/213YaZ786/Language/blob/main/app/src/test/java/com/yaz/language/screenshot/SettingsScreenshotTest.kt#SettingsScreenshotTest
 * which is written as SMS's PersonPageScreenshotTest
 * https://github.com/213YaZ786/SMS/blob/main/app/src/test/java/com/yaz/sms/feature/thread/PersonPageScreenshotTest.kt
 * (the capture itself is ScreenshotBase's): as it opens (the sections folded on a phone, the first one's page beside the
 * list on a tablet), then each of two other sections opened by a tap on its row, as Compose's testing guide taps
 * a node found by its text https://developer.android.com/develop/ui/compose/testing/interactions
 *
 * Language splits its screen into a content function that takes its settings. LinkedOut's screen reads its settings
 * through a view model, so Koin is started here with the app's own module instead, as the app starts it: the stores
 * are read from an empty files folder, which gives the defaults.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class SettingsScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // A row is found by its text: on a tablet the open section's name is on its row and on its page, so the first.
    private fun ComposeTestRule.tap(text: String) {
        onAllNodesWithText(text).onFirst().performClick()
        waitForIdle()
    }

    private fun screen(name: String, open: String? = null, plain: Boolean = false) = capture(name, interact = {
        if (open != null) compose.tap(open)
    }, plain = plain) {
        SettingsScreen(onOpenDebugLog = {}, onOpenSavedMedia = {}, onOpenWelcome = {}, onOpenConnection = {})
    }

    @Test
    fun folded() = screen("settings")

    @Test
    fun appearance() = screen("settings_appearance", open = "Appearance")

    // "Glass effects" off: stock Material 3 (Suite U19); appearance with ScreenshotBase's plain, as Frontr's
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#appearancePlain
    @Test
    fun appearancePlain() = screen("settings_appearance", open = "Appearance", plain = true)

    // Point 70: a section open (Appearance, the longest), drawn once scrolled by a swipe under a 48 dp status bar
    // (ScreenshotBase's statusBarThenSwipe, after the post page's `scrolled`).
    // Ported from https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#scrolled
    // not ported: Frontr's comment lines (Settings draws its own tiles)
    @Test
    fun scrolled() = capture("settings_scrolled", interact = {
        compose.tap("Appearance")
        statusBarThenSwipe()
    }, phoneOnly = true) {
        SettingsScreen(onOpenDebugLog = {}, onOpenSavedMedia = {}, onOpenWelcome = {}, onOpenConnection = {})
    }

    // Every other section open, as appearance() opens its own.
    @Test
    fun media() = screen("settings_media", open = "Media")

    @Test
    fun reading() = screen("settings_reading", open = "Reading")

    @Test
    fun storage() = screen("settings_storage", open = "Storage")

    @Test
    fun privacy() = screen("settings_privacy", open = "Privacy")

    @Test
    fun yourList() = screen("settings_list", open = "Your list")

    @Test
    fun support() = screen("settings_support", open = "Support")

    @Test
    fun about() = screen("settings_about", open = "About")

    // About at 200 % and on a 360 dp phone: its tiles, then the version and Reads as the page's text, the page scrolled
    // to Reads through its scroll action as Compose's testing guide scrolls to a node. Frontr's aboutEdge
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#aboutEdge
    // https://developer.android.com/develop/ui/compose/testing/interactions
    @Test
    fun aboutEdge() = captureEdge("settings_about", interact = {
        compose.tap("About")
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Reads"))
        compose.waitForIdle()
    }) {
        SettingsScreen(onOpenDebugLog = {}, onOpenSavedMedia = {}, onOpenWelcome = {}, onOpenConnection = {})
    }

    // Background updates with Check for new posts off, a first run's: Wi-Fi only, Notify and Frequency are not there.
    // Frontr's background
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#background
    @Test
    fun background() = screen("settings_background", open = "Background updates")

    // The same with Check for new posts on: its four tiles. Written to the app's own SettingsStore (from Koin, as the
    // screen's view model gets it) as the switch writes it, without the tap, so no worker is scheduled and no battery
    // page asked for; put back after. Frontr's backgroundOn and withBackgroundSync
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/SettingsScreenshotTest.kt#withBackgroundSync
    @Test
    fun backgroundOn() = withBackgroundSync {
        screen("settings_background_on", open = "Background updates")
    }

    @Test
    fun backgroundOnEdge() = withBackgroundSync {
        captureEdge("settings_background_on", interact = { compose.tap("Background updates") }) {
            SettingsScreen(onOpenDebugLog = {}, onOpenSavedMedia = {}, onOpenWelcome = {}, onOpenConnection = {})
        }
    }

    // One dialog, the app's own RefreshDialog, in its window, "Glass effects" off. Frontr's deleteFolderPlain takes its
    // dialog the same way (ScreenshotBase's window and plain)
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/DialogLinesScreenshotTest.kt#deleteFolderPlain
    @Test
    fun refreshDialogPlain() = capture("settings_refresh_dialog", window = true, plain = true) {
        RefreshDialog(selected = SyncFrequency.EVERY_1_HOURS, onPick = {}, onDismiss = {})
    }

    private fun withBackgroundSync(block: () -> Unit) {
        val store = GlobalContext.get().get<SettingsStore>()
        store.update { it.copy(backgroundSync = true) }
        try {
            block()
        } finally {
            store.update { it.copy(backgroundSync = false) }
        }
    }
}
