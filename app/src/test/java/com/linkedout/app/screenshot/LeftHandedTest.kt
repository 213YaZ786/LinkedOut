package com.linkedout.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.model.FollowedAccount
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.accounts.AccountRow
import com.linkedout.app.feature.accounts.FoldersContent
import com.linkedout.app.feature.settings.SettingsScreen
import com.linkedout.app.feature.welcome.rememberSetupTiles
import com.linkedout.app.ui.component.LocalLeftHanded
import com.linkedout.app.ui.component.ZoneAlertDialog
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
 * Point 84, the behaviour of Left-handed: the frame gives LocalLeftHanded from the setting, the Settings switch and the
 * guide's tile flip it, a kit dialog lays its buttons the other way round, Folders' Add stays at the bottom centre.
 * Dialer's frame test is TabsFirstFrameTest's draw through its own surface:
 * https://github.com/213YaZ786/Dialer/blob/main/app/src/test/java/com/yaz/dialer/screenshot/TabsFirstFrameTest.kt#TabsFirstFrameTest
 * not ported: TabsFirstFrameTest's tabs and first frame (Dialer's pager; this test reads the setting's value)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class LeftHandedTest : ScreenshotBase() {

    @Before
    fun start() {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stop() = stopKoin()

    private fun store() = GlobalContext.get().get<SettingsStore>()

    private fun show(settings: Settings = Settings(), body: @Composable () -> Unit) {
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(settings, dynamicColor = false) { body() }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun theFrameGivesTheSettingBothWays() {
        listOf(false, true).forEach { left ->
            var seen: Boolean? = null
            show(Settings(leftHanded = left)) { seen = LocalLeftHanded.current }
            assertEquals(left, seen)
        }
    }

    @Test
    fun theSwitchFlipsTheSetting() {
        assertFalse(store().settings.value.leftHanded)
        show { SettingsScreen(onOpenDebugLog = {}, onOpenSavedMedia = {}, onOpenWelcome = {}, onOpenConnection = {}) }
        compose.onAllNodesWithText("Appearance").onFirst().performClick()
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Left-handed"))
        compose.onNodeWithText("Left-handed").performClick()
        compose.waitForIdle()
        assertTrue(store().settings.value.leftHanded)
        compose.onNodeWithText("Left-handed").performClick()
        compose.waitForIdle()
        assertFalse(store().settings.value.leftHanded)
    }

    @Test
    fun theGuideTileFlipsTheSettingAndIsNeverAStepLeft() {
        var tile: com.linkedout.app.ui.component.SetupTile? = null
        show { tile = rememberSetupTiles().first { it.id == "leftHanded" } }
        assertEquals("Off", tile!!.state)
        assertTrue(tile!!.done)
        assertFalse(tile!!.required)
        compose.runOnIdle { tile!!.onClick() }
        compose.waitForIdle()
        assertTrue(store().settings.value.leftHanded)
        assertEquals("On", tile!!.state)
    }

    // A dialog's confirm button sits on the thumb's side: the right by default, the left when it is on.
    @Test
    fun aKitDialogSwapsItsButtons() {
        listOf(false, true).forEach { left ->
            show(Settings(leftHanded = left)) {
                ZoneAlertDialog(
                    onDismissRequest = {},
                    confirmButton = { Text("Confirm") },
                    dismissButton = { Text("Dismiss") }
                )
            }
            val confirm = compose.onNodeWithText("Confirm", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val dismiss = compose.onNodeWithText("Dismiss", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals("confirm after dismiss unless left-handed", !left, confirm.left > dismiss.left)
        }
    }

    // The button's place is set once when it is first drawn, so each way gets its own activity (its own test).
    // The page is FoldersScreenshotTest's Page, read through the node's bounds as its aLongPressOpensTheMenuWithDeleteLast does.
    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/FoldersScreenshotTest.kt#FoldersScreenshotTest
    private fun foldersAddCentreAndWidth(left: Boolean): Pair<Float, Float> {
        show(Settings(leftHanded = left)) {
            FoldersContent(
                rows = emptyList<AccountRow>(),
                folders = listOf(FollowedAccount.MAIN),
                open = null,
                snapFraction = null,
                onSnapFraction = {},
                onToggle = {},
                onRename = {},
                onDelete = {},
                onFile = { _, _ -> },
                onCreate = {}
            )
        }
        val centre = compose.onNodeWithText("New folder", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x
        return centre to compose.onRoot().fetchSemanticsNode().boundsInRoot.width
    }

    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/FoldersScreenshotTest.kt#FoldersScreenshotTest
    @Test
    fun foldersAddStartsAtTheBottomCentreByDefault() {
        val (centre, width) = foldersAddCentreAndWidth(left = false)
        assertTrue("$centre of $width", kotlin.math.abs(centre - width / 2) < width / 10)
    }

    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/FoldersScreenshotTest.kt#FoldersScreenshotTest
    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/FoldersScreenshotTest.kt#FoldersScreenshotTest
    @Test
    fun foldersAddStaysAtTheBottomCentreWhenLeftHandedIsOn() {
        // Point 81: the bottom centre serves both hands, so Add stays there with the setting on.
        val (centre, width) = foldersAddCentreAndWidth(left = true)
        assertTrue("$centre of $width", kotlin.math.abs(centre - width / 2) < width / 10)
    }
}
