package com.linkedout.app.feature.settings

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The import's message for 1 and for 2, with the folders made, in plurals.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#importAccounts
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36])
class ImportMessageTest {

    private val resources = ApplicationProvider.getApplicationContext<android.content.Context>().resources

    @Test
    fun oneAccountAndOneFolder() {
        assertEquals("Followed 1 new account, in 1 folder", importMessage(resources, added = 1, already = 0, folders = 1))
    }

    @Test
    fun twoAccountsAndTwoFolders() {
        assertEquals("Followed 2 new accounts, in 2 folders", importMessage(resources, added = 2, already = 0, folders = 2))
    }

    @Test
    fun noFolderSaysNothingOfFolders() {
        assertEquals("Followed 2 new accounts, 1 already followed", importMessage(resources, added = 2, already = 1, folders = 0))
    }
}
