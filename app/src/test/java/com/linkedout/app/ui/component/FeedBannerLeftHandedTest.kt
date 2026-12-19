package com.linkedout.app.ui.component

import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.data.settings.AutoDownload
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.feature.timeline.TimelineScreen
import com.linkedout.app.navigation.ReadableScroll
import com.linkedout.app.screenshot.RealScreenBase
import com.linkedout.app.screenshot.ScreenshotBase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 96, Left-handed on the top row: FeedBanner's two overloads and the capsule lay their two actions the other way
 * round, the centre staying centred. Dialer's test reads two nodes' places with the setting on, as here:
 * https://github.com/213YaZ786/Dialer/blob/main/app/src/test/java/com/yaz/dialer/screenshot/MenusAndSearchTest.kt#leftHandedMagnifierOnTheLeft
 * not ported: leftHandedMagnifierOnTheLeft's Recents tab and magnifier (platform: Dialer's tabs, none in a reader)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FeedBannerLeftHandedTest : ScreenshotBase() {

    // The setting is read when the row is first drawn, so each way gets its own activity (its own test).
    private fun show(left: Boolean, body: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(leftHanded = left), dynamicColor = false) { body() }
            }
        }
        compose.waitForIdle()
    }

    private fun x(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x

    private val plainBanner: @Composable () -> Unit = {
        FeedBanner(centre = { Text("Centre") }, subtitle = "3d ago", leading = { Text("Lead") }, trailing = { Text("Trail") })
    }

    private val fittedBanner: @Composable () -> Unit = {
        FeedBanner(
            label = "All",
            subtitleForms = listOf("Updated 3d ago", "3d ago", "3d"),
            pill = { Text("Centre") },
            leading = { Text("Lead") },
            trailing = { Text("Trail") }
        )
    }

    private val capsule: @Composable () -> Unit = {
        AppBarWithSearch(
            inputField = { Text("Field") },
            navigationIcon = { Text("Nav") },
            actions = { Text("Acts") }
        )
    }

    @Test
    fun plainBannerRightHandKeepsLeadingAtTheStart() {
        show(left = false, body = plainBanner)
        assertTrue(x("Lead") < x("Trail"))
    }

    @Test
    fun plainBannerLeftHandSwaps() {
        show(left = true, body = plainBanner)
        assertTrue(x("Trail") < x("Lead"))
    }

    @Test
    fun plainBannerLeftHandKeepsThePairCentred() {
        show(left = true, body = plainBanner)
        val width = compose.onRoot().fetchSemanticsNode().boundsInRoot.width
        val pair = (x("Centre") + x("3d ago")) / 2
        assertTrue("the pair at $pair of $width", kotlin.math.abs(pair - width / 2) < width / 10)
    }

    @Test
    fun fittedBannerRightHandKeepsLeadingAtTheStart() {
        show(left = false, body = fittedBanner)
        assertTrue(x("Lead") < x("Trail"))
    }

    @Test
    fun fittedBannerLeftHandSwaps() {
        show(left = true, body = fittedBanner)
        assertTrue(x("Trail") < x("Lead"))
    }

    @Test
    fun capsuleRightHandKeepsTheNavigationAtTheStart() {
        show(left = false, body = capsule)
        assertTrue(x("Nav") < x("Field") && x("Field") < x("Acts"))
    }

    @Test
    fun capsuleLeftHandPutsTheActionsFirstAndTheFieldBetween() {
        show(left = true, body = capsule)
        assertTrue(x("Acts") < x("Field") && x("Field") < x("Nav"))
    }
}

/**
 * Point 96 on Home's real screen: the folder switch lies right of the alert when Left-handed is on and left of it
 * otherwise, and the folder menu still opens under its switch, as Dialer's opensUnderItsAnchor checks a menu.
 * https://github.com/213YaZ786/Dialer/blob/main/app/src/test/java/com/yaz/dialer/screenshot/MenusAndSearchTest.kt#opensUnderItsAnchor
 * not ported: opensUnderItsAnchor's Close action and picked row (point 85: MenusAndSearchTest proves them; here the
 * position is what the swap could move)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class HomeLeftHandedTest : RealScreenBase() {

    // Silent downloads without the notification permission make Home's alert show without a failed request.
    private fun home(left: Boolean) {
        follow("sundarpichai", "Sundar Pichai", AccountKind.PERSON, "Main", "CEO at Google and Alphabet")
        follow("microsoft", "Microsoft", AccountKind.COMPANY, "Tech", "Software Development")
        marksReady()
        app<SettingsStore>().update { it.copy(autoDownloadMedia = AutoDownload.WIFI) }
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(leftHanded = left, autoDownloadMedia = AutoDownload.WIFI), dynamicColor = false) {
                    ReadableScroll {
                        TimelineScreen(onOpenAccounts = {}, onOpenPost = {}, onOpenSearch = {}, onOpenFolders = {}, onOpenProfile = { _, _ -> })
                    }
                }
            }
        }
        compose.waitForIdle()
        waitFor("update number 1.")
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
    }

    private val switch = hasContentDescription("All") and hasClickAction()
    private val alert = hasContentDescription("What went wrong")

    private fun switchBounds() = compose.onAllNodes(switch).onFirst().fetchSemanticsNode().boundsInWindow
    private fun alertBounds() = compose.onAllNodes(alert).onFirst().fetchSemanticsNode().boundsInWindow

    @Test
    fun rightHandKeepsTheSwitchLeftOfTheAlert() {
        home(left = false)
        assertTrue("${switchBounds()} ${alertBounds()}", switchBounds().center.x < alertBounds().center.x)
    }

    @Test
    fun leftHandPutsTheSwitchRightOfTheAlert() {
        home(left = true)
        assertTrue("${switchBounds()} ${alertBounds()}", switchBounds().center.x > alertBounds().center.x)
    }

    @Test
    fun leftHandFolderMenuOpensUnderTheSwitch() {
        home(left = true)
        val before = switchBounds()
        compose.onAllNodes(switch).onFirst().performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        compose.onAllNodes(isPopup()).assertCountEquals(1)
        val pill = switchBounds()
        assertEquals("the switch moved", before, pill)
        val row = compose.onAllNodes(hasText("All") and hasAnyAncestor(isPopup())).onFirst().fetchSemanticsNode().boundsInWindow
        assertTrue("the row at $row is not under the switch at $pill", row.top >= pill.bottom)
    }
}
