package com.linkedout.app.feature.timeline

import com.linkedout.app.core.model.Post
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Tests of HideRead.kt's readFiltered and withoutRead (point 54), after NetNewsWire's SidebarItem.readFiltered:
// https://raw.githubusercontent.com/Ranchero-Software/NetNewsWire/main/Modules/Account/Sources/Account/SidebarItem.swift#readFiltered
// not ported: SidebarItem's other members (no read filter in them to test)
class HideReadTest {

    private fun post(id: String) = Post(
        id = id, authorHandle = "h", authorName = "H", text = "t", publishedAtMillis = 0, permalink = "p$id"
    )

    private val posts = listOf(post("3"), post("2"), post("1"))

    @Test
    fun readPostsAreLeftOut() {
        assertEquals(listOf("3"), withoutRead(posts, setOf("1", "2")).map { it.id })
    }

    @Test
    fun aPostMarkedAfterTheSnapshotStays() {
        val snapshot = setOf("1")
        val marked = snapshot + "2"
        assertEquals(listOf("3", "2"), withoutRead(posts, snapshot).map { it.id })
        assertTrue("2" in marked)
    }

    @Test
    fun aNewSnapshotDropsIt() {
        assertEquals(listOf("3"), withoutRead(posts, setOf("1", "2")).map { it.id })
    }

    @Test
    fun readFilterEnabledTableIsPerFeedAndOffByDefault() {
        val readFilterEnabledTable = mapOf("" to true, "Clients" to false)
        assertTrue(readFiltered(readFilterEnabledTable, ""))
        assertFalse(readFiltered(readFilterEnabledTable, "Clients"))
        assertFalse(readFiltered(readFilterEnabledTable, "Main"))
        assertEquals(ReadFilterType.None, defaultReadFilterType)
    }

    @Test
    fun anEmptyTableShowsEverything() {
        assertFalse(readFiltered(emptyMap(), ""))
        assertEquals(posts, withoutRead(posts, emptySet()))
    }
}
