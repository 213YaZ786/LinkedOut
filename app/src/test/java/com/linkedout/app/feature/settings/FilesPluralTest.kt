package com.linkedout.app.feature.settings

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Settings' saved media count: one file, then many files, a plural resource.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsScreen.kt#SettingsScreen
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36])
class FilesPluralTest {

    private val resources = ApplicationProvider.getApplicationContext<android.content.Context>().resources

    @Test
    fun oneFileAndManyFiles() {
        assertEquals("1 file", resources.getQuantityString(R.plurals.files, 1, "1"))
        assertEquals("2 files", resources.getQuantityString(R.plurals.files, 2, "2"))
    }
}
