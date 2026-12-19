package com.linkedout.app.data.accounts

import com.linkedout.app.core.model.FollowedAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * An export read back keeps each account's folder; a file without folders still imports.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/accounts/SubscriptionCodec.kt#SubscriptionCodec
 */
class SubscriptionCodecFoldersTest {

    private val accounts = listOf(
        FollowedAccount(handle = "alice", folder = "News"),
        FollowedAccount(handle = "bob", folder = "Sport"),
        FollowedAccount(handle = "carol")
    )

    @Test
    fun `an export read back keeps the folders`() {
        val text = SubscriptionCodec.export(accounts, listOf(FollowedAccount.MAIN, "News", "Sport"), nowMillis = 0L)
        val back = SubscriptionCodec.import(text)
        assertEquals(listOf("alice", "bob", "carol"), back.map { it.handle })
        assertEquals("News", back[0].folder)
        assertEquals("Sport", back[1].folder)
        assertNull(back[2].folder)
    }

    // https://github.com/LineageOS/android_packages_apps_DocumentsUI/blob/lineage-24.0/res/layout/dialog_file_name.xml#input_wrapper
    @Test
    fun `a folder name from a file past the dialog's rule is not made a folder`() {
        fun file(name: String) = """{"subscriptions":[{"id":"a","screen_name":"a"}],"subscriptionGroups":[{"id":"g","name":${kotlinx.serialization.json.JsonPrimitive(name)}}],"subscriptionGroupMembers":[{"profile_id":"a","group_id":"g"}]}"""
        listOf("x".repeat(256), "News\nSport", "   ").forEach { name ->
            val back = SubscriptionCodec.import(file(name))
            assertEquals(listOf("a"), back.map { it.handle })
            assertNull(back[0].folder)
        }
        assertEquals("News", SubscriptionCodec.import(file("News"))[0].folder)
        assertEquals("x".repeat(255), SubscriptionCodec.import(file("x".repeat(255)))[0].folder)
    }

    @Test
    fun `an old file without folders still imports`() {
        val old = """{"subscriptions":[{"id":"alice","screen_name":"alice","name":"Alice"},{"id":"bob","screen_name":"bob"}],
            "subscriptionGroups":[],"subscriptionGroupMembers":[]}"""
        val back = SubscriptionCodec.import(old)
        assertEquals(listOf("alice", "bob"), back.map { it.handle })
        assertEquals(listOf<String?>(null, null), back.map { it.folder })
        assertEquals(listOf("alice", "bob"), SubscriptionCodec.import("""{"subscriptions":[{"screen_name":"alice"},{"screen_name":"bob"}]}""").map { it.handle })
    }
}
