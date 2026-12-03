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
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.feature.accounts.NameDialog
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
 * The New folder dialog of Folders (requests.md point 25), drawn by the app's own NameDialog (FoldersScreen.kt) as
 * FoldersScreen calls it: the title, the kit's field (ZoneDialog.kt DialogNameField and rememberDialogNameState: an
 * outlined field, the label "Folder name" in the field, rising onto the outline once it holds a name) and Cancel and
 * Create, nothing else. The dialog is a real window, so its pictures are the window's (captureEdgeWindow).
 * Pictures: name_field_draft (empty, Create off) and name_field_draft_typed ("Recruiters" typed, Create on), each with
 * its 200 % text and 360 dp edges. The name is typed through the field's SetText action, as Compose's
 * performTextReplacement sends it, since Robolectric's dialog window never takes focus.
 * Compared: Android Files' DocumentsUI New folder dialog (outlined TextInputLayout, hint floats as a label, focus on
 * open, Done creates, maxLength 255), Google Drive's New folder, iOS Files.
 * Ports:
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/NameFieldDraftScreenshotTest.kt#NameFieldDraftScreenshotTest
 * https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-test/src/commonMain/kotlin/androidx/compose/ui/test/TextActions.kt#performTextReplacement
 * not ported: Frames, Frame (the test's copy of ZoneAlertContent's layout around a DialogPane: the app's NameDialog and
 * its ZoneAlertDialog are drawn), TodayField (the TextField the dialog had before the kit's field), FocusedNameField (a
 * copy of DialogNameField's outlined field with an interaction source: the kit's own field is drawn), the Rename frame
 * (NameDialog with the name selected: Rename is the same dialog with another title and button); DocumentsUI's
 * createDirectory, onShowDialog, the error of a name taken and ensureKeyboardPresent (no keyboard in a picture)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class NameFieldDraftScreenshotTest : ScreenshotBase() {

    // The clock held, as androidx's CarouselTest does (rule.mainClock.autoAdvance = false): a field that takes focus
    // blinks its cursor for ever, so the test would never idle. Each picture moves the clock on by a fixed time instead.
    // https://github.com/androidx/androidx/blob/androidx-main/tv/tv-material/src/androidTest/java/androidx/tv/material3/CarouselTest.kt
    @Before
    fun holdClock() {
        compose.mainClock.autoAdvance = false
    }

    @After
    fun releaseClock() {
        compose.mainClock.autoAdvance = true
    }

    private fun settle() {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(SETTLE_MS)
        compose.waitForIdle()
    }

    @Test
    fun draft() = capture("name_field_draft", interact = ::settle, window = true) { NewFolder() }

    @Test
    fun draftTyped() = capture("name_field_draft_typed", interact = ::typeName, window = true) { NewFolder() }

    @Test
    fun edge() = captureEdgeWindow("name_field_draft", interact = ::settle) { NewFolder() }

    @Test
    fun edgeTyped() = captureEdgeWindow("name_field_draft_typed", interact = ::typeName) { NewFolder() }

    // FoldersScreen's call of New folder.
    @Composable
    private fun NewFolder() {
        NameDialog(title = "New folder", initial = "", confirm = "Create", onConfirm = {}, onDismiss = {})
    }

    // performTextReplacement's step: the field's SetText action with the new text.
    private fun typeName() {
        settle()
        compose.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString("Recruiters")) }
        settle()
    }

    // ScreenshotBase's captureEdge with the window's capture, since the dialog is a window of its own (onRoot finds two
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

    private companion object {
        // Longer than the dialog's entrance and the label's float.
        const val SETTLE_MS = 2_000L
    }

    // ScreenshotBase's pictures counter, for the edge pictures: a key per picture gives each its own saved state.
    private var edgePictures = 1000

    // ScreenshotBase's options: pixel-perfect, recorded at half size.
    private val edgeOptions = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f),
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5)
    )
}
