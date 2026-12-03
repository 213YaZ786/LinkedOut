package com.linkedout.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.link.LinkExpansion
import com.linkedout.app.core.link.LinkSheet
import com.linkedout.app.core.link.Shorteners
import com.linkedout.app.navigation.ReadableScroll
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.glass.glassGround
import com.linkedout.app.ui.glass.rememberGlassLook
import com.linkedout.app.ui.theme.LinkedOutTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What Expand tells in the link sheet (requests.md point 63), drawn by the app's own LinkSheet (core/link/LinkSheet.kt,
 * the links kit) as LinkedOutApp opens it, with an Expand that answers at once what RedirectResolver.expand would: the
 * host in large type with its registrable domain in bold (LinkWarnings.host), the cleaned address (LinkCleaner,
 * ClearUrls) in its zone, the sheet's own buttons (LinkButtons). The sheet is a Dialog, a real window, so its pictures
 * are the window's (captureEdgeWindow). lnkd.in is put in the list of shorteners for the test (Shorteners.install): the
 * app reads it from its assets.
 * Pictures: link_sheet_expand_draft (lnkd.in/eAbC12x with Expand), link_sheet_expanded_draft (after Expand, the address
 * replaced by https://www.example.com/article), link_sheet_no_address_draft (Expand gone), link_sheet_unreached_draft
 * (Expand kept), link_sheet_plain_draft (https://www.example.com/page, no Expand); phone and tablet, light and dark,
 * with _edge_font200 and _edge_narrow. Expand is tapped through its OnClick action, on the node found by its text, as
 * Compose's testing guide acts on one
 * https://developer.android.com/develop/ui/compose/testing/interactions
 * Ports:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/LinkSheetExpandDraftScreenshotTest.kt#LinkSheetExpandDraftScreenshotTest
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/AlertDraftScreenshotTest.kt#captureEdgeWindow
 * not ported: Sheet (the test's copy of LinkSheet's pane in a DialogPane, its warning dots in the theme's outline and its
 * FlowRows standing for LinkButtons: the app's LinkSheet is drawn, levelColor, harmonize and LinkButtons included)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class LinkSheetExpandDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun shortenersInPlace() = Shorteners.install(Shorteners.parse("lnkd.in"))

    @After
    fun shortenersOut() = Shorteners.install(null)

    @Test
    fun expand() = capture("link_sheet_expand_draft", window = true) { Sheet(SHORT, LinkExpansion.Unreached) }

    @Test
    fun expandEdge() = captureEdgeWindow("link_sheet_expand_draft") { Sheet(SHORT, LinkExpansion.Unreached) }

    @Test
    fun expanded() = capture("link_sheet_expanded_draft", interact = ::tapExpand, window = true) { Sheet(SHORT, LANDS) }

    @Test
    fun expandedEdge() = captureEdgeWindow("link_sheet_expanded_draft", interact = ::tapExpand) { Sheet(SHORT, LANDS) }

    @Test
    fun noAddress() = capture("link_sheet_no_address_draft", interact = ::tapExpand, window = true) { Sheet(SHORT, STAYS) }

    @Test
    fun noAddressEdge() = captureEdgeWindow("link_sheet_no_address_draft", interact = ::tapExpand) { Sheet(SHORT, STAYS) }

    @Test
    fun unreached() = capture("link_sheet_unreached_draft", interact = ::tapExpand, window = true) { Sheet(SHORT, LinkExpansion.Unreached) }

    @Test
    fun unreachedEdge() = captureEdgeWindow("link_sheet_unreached_draft", interact = ::tapExpand) { Sheet(SHORT, LinkExpansion.Unreached) }

    @Test
    fun plain() = capture("link_sheet_plain_draft", window = true) { Sheet("https://www.example.com/page", LinkExpansion.Unreached) }

    @Test
    fun plainEdge() = captureEdgeWindow("link_sheet_plain_draft") { Sheet("https://www.example.com/page", LinkExpansion.Unreached) }

    // The app's sheet, its Expand answering [answer] as RedirectResolver.expand would.
    @Composable
    private fun Sheet(url: String, answer: LinkExpansion) {
        LinkSheet(url = url, onDismiss = {}, onOpen = {}, expand = { answer })
    }

    // Through the button's own OnClick action: a touch would leave its ripple, which the framework animates off Compose's
    // clock, so each run would catch it at another point (Expand stays when the site could not be reached).
    private fun tapExpand() {
        compose.onNode(hasText("Expand") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    // ScreenshotBase's captureEdge with the window's capture, since the sheet is a window of its own (onRoot finds two
    // roots): the screen at 200 % text and on a 360 dp phone, by day, the font scale and the qualifiers put back after.
    // [interact] as captureEdge's, once the screen has settled.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/AlertDraftScreenshotTest.kt#captureEdgeWindow
    private fun captureEdgeWindow(name: String, interact: () -> Unit = {}, body: @Composable () -> Unit) {
        val savedQualifiers = RuntimeEnvironment.getQualifiers()
        val savedFontScale = RuntimeEnvironment.getFontScale()
        try {
            listOf(
                Triple("font200", "w411dp-h914dp-420dpi", 2f),
                Triple("narrow", "w360dp-h760dp-xhdpi", 1f)
            ).forEach { (edge, qualifiers, fontScale) ->
                RuntimeEnvironment.setQualifiers(qualifiers)
                RuntimeEnvironment.setFontScale(fontScale)
                val picture = edgePictures++
                compose.activity.setContent {
                    CompositionLocalProvider(LocalInspectionMode provides true) {
                        LinkedOutTheme(darkTheme = false, dynamicColor = false) {
                            val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                            CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                                key(picture) {
                                    Box(Modifier.fillMaxSize().glassGround(look, MaterialTheme.colorScheme.background)) {
                                        ReadableScroll { body() }
                                    }
                                }
                            }
                        }
                    }
                }
                compose.waitForIdle()
                interact()
                captureScreenRoboImage("src/test/screenshots/${name}_edge_${edge}.png", roborazziOptions = edgeOptions)
            }
        } finally {
            RuntimeEnvironment.setQualifiers(savedQualifiers)
            if (RuntimeEnvironment.getFontScale() != savedFontScale) RuntimeEnvironment.setFontScale(savedFontScale)
        }
    }

    // ScreenshotBase's pictures counter, for the edge pictures: a key per picture gives each its own saved state.
    private var edgePictures = 1000

    // ScreenshotBase's options: pixel-perfect, recorded at half size.
    private val edgeOptions = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
    )

    private companion object {
        const val SHORT = "https://lnkd.in/eAbC12x"
        val LANDS = LinkExpansion.Lands("https://www.example.com/article")
        val STAYS = LinkExpansion.Stays(200)
    }
}
