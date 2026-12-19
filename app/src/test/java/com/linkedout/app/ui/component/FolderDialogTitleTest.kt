package com.linkedout.app.ui.component

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.ui.theme.LinkedOutTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The folder dialog's title reads "New folder" while a folder is being created, and the caller's title otherwise.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/FolderDialog.kt#FolderDialog
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FolderDialogTitleTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun titleBecomesNewFolderWhileCreating() {
        compose.setContent {
            LinkedOutTheme(darkTheme = false, dynamicColor = false) {
                FolderDialog(
                    title = "File in",
                    folders = listOf("Main", "News"),
                    selected = "Main",
                    everything = null,
                    onSelect = {},
                    onDismiss = {}
                )
            }
        }
        compose.onNodeWithText("File in").assertExists()
        compose.onNodeWithText("New folder").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("File in").assertCountEquals(0)
        compose.onAllNodesWithText("New folder").assertCountEquals(1)
    }
}
