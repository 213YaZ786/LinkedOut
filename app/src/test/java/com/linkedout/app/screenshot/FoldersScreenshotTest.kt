package com.linkedout.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.FollowedAccount
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.feature.accounts.AccountRow
import com.linkedout.app.feature.accounts.FoldersContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Folders as MTGA's, drawn by the app's own FoldersContent: a name never cut, a tap opens, a long press opens the
 * menu with Rename then Delete, the count in the plural, the extended Add taking the tap on its whole button.
 * Ported from MTGA's page and Frontr's points 57, 61, 63, 64:
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/accounts/FoldersScreen.kt#FoldersContent
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FoldersScreenshotTest : ScreenshotBase() {

    private val longName = "Recruiters and hiring managers of the hospitals and the clinics around Nantes and Rennes"

    private fun row(handle: String, name: String, folder: String) =
        AccountRow(handle, AccountKind.PERSON, name, null, null, folder)

    private val rows = listOf(
        row("anna", "Anna Martin", "Peers"),
        row("bruno", "Bruno Lopez", "Peers"),
        row("chu", "CHU de Nantes", "Companies")
    )
    private val folders = listOf(FollowedAccount.MAIN, "Peers", "Companies", longName)

    @androidx.compose.runtime.Composable
    private fun Page(open: String?, onToggle: (String) -> Unit = {}, onCreate: () -> Unit = {}) {
        FoldersContent(
            rows = rows,
            folders = folders,
            open = open,
            snapFraction = null,
            onSnapFraction = {},
            onToggle = onToggle,
            onRename = {},
            onDelete = {},
            onFile = { _, _ -> },
            onCreate = onCreate
        )
    }

    @Test
    fun closed() = capture("folders_screen_closed") { Page(open = null) }

    @Test
    fun opened() = capture("folders_screen_open") { Page(open = "Peers") }

    @Test
    fun edge() = captureEdge("folders_screen") { Page(open = null) }

    private fun show(body: @androidx.compose.runtime.Composable () -> Unit) {
        compose.activity.setContent { LinkedOutSurface(Settings(), dynamicColor = false) { body() } }
        compose.waitForIdle()
    }

    @Test
    fun aTapToggles() {
        var toggled: String? = null
        show { Page(open = null, onToggle = { toggled = it }) }
        compose.onNodeWithContentDescription("Peers, closed").performClick()
        assertEquals("Peers", toggled)
    }

    @Test
    fun aLongPressOpensTheMenuWithDeleteLast() {
        var toggled: String? = null
        show { Page(open = null, onToggle = { toggled = it }) }
        compose.onNodeWithContentDescription("Peers, closed").performTouchInput { longClick() }
        compose.waitForIdle()
        val rename = compose.onAllNodesWithText("Rename", useUnmergedTree = true).fetchSemanticsNodes().first()
        val delete = compose.onAllNodesWithText("Delete", useUnmergedTree = true).fetchSemanticsNodes().first()
        assertTrue("Rename above Delete", rename.boundsInRoot.top < delete.boundsInRoot.top)
        assertEquals("a long press is not a tap", null, toggled)
    }

    @Test
    fun theMainFolderHasNoMenu() {
        show { Page(open = null) }
        compose.onNodeWithContentDescription("${FollowedAccount.MAIN}, closed").performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodesWithText("Rename", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun aLongNameIsNeverCut() {
        show { Page(open = null) }
        val node = compose.onNode(hasText(longName), useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        val layout = results.first()
        assertFalse("no ellipsis, no clipped line", layout.hasVisualOverflow)
        assertTrue("it wraps", layout.lineCount > 1)
        assertEquals(longName, layout.layoutInput.text.text)
    }

    @Test
    fun theCountIsInThePlural() {
        show { Page(open = null) }
        assertEquals(1, compose.onAllNodesWithText("1 account", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodesWithText("2 accounts", useUnmergedTree = true).fetchSemanticsNodes().size)
        // Main and the long folder hold nobody.
        assertEquals(2, compose.onAllNodesWithText("Empty", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun theWholeAddButtonTakesTheTap() {
        var created = 0
        show { Page(open = null, onCreate = { created++ }) }
        val add = compose.onNode(SemanticsMatcher("clickable Add") {
            it.config.getOrNull(SemanticsActions.OnClick) != null &&
                it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)?.any { text -> text.text == "New folder" } == true
        }, useUnmergedTree = false)
        // The four edges' middles and the centre: the rounded corners are the shape's own, outside it.
        add.performTouchInput { click(Offset(width / 2f, 4f)) }
        add.performTouchInput { click(Offset(width / 2f, height - 4f)) }
        add.performTouchInput { click(Offset(4f, height / 2f)) }
        add.performTouchInput { click(Offset(width - 4f, height / 2f)) }
        add.performTouchInput { click(center) }
        assertEquals(5, created)
    }
}
