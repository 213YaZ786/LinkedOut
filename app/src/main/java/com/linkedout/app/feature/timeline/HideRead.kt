package com.linkedout.app.feature.timeline

import com.linkedout.app.core.model.Post

// Hide read (requests.md point 54), per feed: NetNewsWire's SidebarItem keeps one read filter per sidebar item and asks it
// through readFiltered. The sidebarItemID here is the folder's name, "" for All, the key of the table the settings keep.
// https://raw.githubusercontent.com/Ranchero-Software/NetNewsWire/main/Modules/Account/Sources/Account/SidebarItem.swift#readFiltered
// not ported: SidebarItem (the protocol: account, unread counts, fetcher), SidebarItemIdentifiable, RSCore
enum class ReadFilterType { Read, None, AlwaysRead }

// SidebarItem's defaultReadFilterType: the filter is off until the reader chooses.
val defaultReadFilterType: ReadFilterType = ReadFilterType.None

fun readFiltered(readFilterEnabledTable: Map<String, Boolean>, sidebarItemID: String): Boolean {
    if (defaultReadFilterType == ReadFilterType.AlwaysRead) {
        return true
    }
    val readFilterEnabled = readFilterEnabledTable[sidebarItemID]
    return if (readFilterEnabled != null) {
        readFilterEnabled
    } else {
        defaultReadFilterType == ReadFilterType.Read
    }
}

// What readFiltered's answer does to the list: the posts without those in [readSnapshot], the ids read when the snapshot was
// taken, so a post read after it stays until the next snapshot.
fun withoutRead(posts: List<Post>, readSnapshot: Set<String>): List<Post> =
    if (readSnapshot.isEmpty()) posts else posts.filterNot { it.id in readSnapshot }
