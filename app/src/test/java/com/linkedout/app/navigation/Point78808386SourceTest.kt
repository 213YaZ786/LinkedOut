package com.linkedout.app.navigation

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Points 78, 80 and 86 read from the files the build packs: the manifest's flag, the Unfollow dialog's parameter,
 * the up button's dock padding, the lone French file gone. What each checks is taken from:
 * https://github.com/213YaZ786/Notes/blob/main/app/src/main/AndroidManifest.xml#application
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen
 */
class Point78808386SourceTest {
    private val main = File("src/main")

    private fun text(path: String) = File(main, path).readText()

    @Test
    fun application_enforcesIntentFilter() {
        val application = text("AndroidManifest.xml").substringAfter("<application").substringBefore(">")
        assertTrue(application.contains("android:intentMatchingFlags=\"enforceIntentFilter\""))
    }

    @Test
    fun timelineScreen_unfollowDialogRefusesObscuredTaps() {
        val dialog = text("java/com/linkedout/app/feature/feed/FeedScreen.kt")
            .substringAfter("if (confirmUnfollow) {").substringBefore("dismissButton")
        assertTrue(dialog.contains("refuseObscuredTaps = true"))
    }

    @Test
    fun timelineScreen_upButtonSitsAboveTheDock() {
        val call = text("java/com/linkedout/app/feature/timeline/TimelineScreen.kt")
            .substringAfter("ScrollUpButton(").substringBefore("label =")
        assertTrue(call.contains("bottom = LocalDockPadding.current + 16.dp"))
    }

    // Point 95: the button grows from the alignment it sits at, as
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/FloatingActionButton.kt#animateFloatingActionButton
    @Test
    fun scrollUpButtons_passTheirAlignment() {
        listOf(
            "java/com/linkedout/app/feature/feed/FeedScreen.kt",
            "java/com/linkedout/app/feature/timeline/TimelineScreen.kt"
        ).forEach { path ->
            val call = text(path).substringAfter("ScrollUpButton(\n").substringBefore("modifier =")
            assertTrue(path, call.contains("alignment = Alignment.BottomCenter"))
        }
    }

    @Test
    fun application_noLoneTranslationFile() {
        assertFalse(File(main, "res/values-fr/strings.xml").exists())
    }
}
