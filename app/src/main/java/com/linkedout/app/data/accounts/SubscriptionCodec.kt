package com.linkedout.app.data.accounts

import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.FollowedAccount
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Reads and writes the list of followed accounts. Pure, no Android.
 *
 * The file format is the one Fritter and Squawker share, checked against both
 * sources in September 2026 (lib/settings/_data.dart, lib/database/entities.dart):
 *
 * { "subscriptions": [ { "id": "...", "screen_name": "...", "name": "...",
 *   "profile_image_url_https": null, "verified": 0, "in_feed": 1,
 *   "created_at": "2026-09-11 10:12:00" } ] }
 *
 * One honest gap: both apps key accounts by X's numeric user id, which LinkedOut
 * never learns. The export puts the handle in "id". Fritter and Squawker
 * read the file, but may need to look each account up again.
 *
 * Import is forgiving: that JSON, from any of the three apps, or plain text
 * with handles, @handles or x.com links, one per line or separated by commas.
 *
 * The kind now rides along. Fritter's format has one column and no room for
 * it, so LinkedOut writes its own `linkedout_kind` beside the shared fields:
 * an unknown key is ignored by both other apps, and a file exported here and
 * imported here keeps its organisations. Before this, an organisation was
 * dropped on import rather than followed as a person, which was the honest
 * half measure and is no longer needed.
 */
object SubscriptionCodec {

    /** One account read from a file, and its folder when the file says. */
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/accounts/SubscriptionCodec.kt#Entry
    // not ported: Entry's sort and country (platform: LinkedIn has no order or region per account)
    data class Entry(
        val handle: String,
        val kind: AccountKind = AccountKind.PERSON,
        val folder: String? = null
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC)

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/accounts/SubscriptionCodec.kt#export
    fun export(
        accounts: List<FollowedAccount>,
        folders: List<String> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val groups = folders.filter { it != FollowedAccount.MAIN }
        val root = buildJsonObject {
            put("exported_by", "LinkedOut")
            put(
                "subscriptions",
                buildJsonArray {
                    accounts.forEach { account ->
                        add(
                            buildJsonObject {
                                put("id", account.handle)
                                put("screen_name", account.handle)
                                put("name", account.displayName ?: account.handle)
                                put("profile_image_url_https", null as String?)
                                put("verified", 0)
                                put("in_feed", 1)
                                // LinkedOut's own field. Fritter and Squawker
                                // ignore what they do not know, so the file
                                // stays readable by both.
                                put("linkedout_kind", account.kind.segment)
                                // The same fact as an address, for anything
                                // that reads links rather than our field.
                                put("url", SubscriptionFormat.addressOf(account.handle, account.kind))
                                put("created_at", DATE.format(Instant.ofEpochMilli(account.addedAtMillis.coerceAtLeast(0))))
                            }
                        )
                    }
                }
            )
            // Folders are the groups, as Fritter and Squawker's file holds them. Main is not written as one:
            // an account in no group is in Main.
            put(
                "subscriptionGroups",
                buildJsonArray {
                    groups.forEach { name ->
                        add(
                            buildJsonObject {
                                put("id", groupId(name))
                                put("name", name)
                                // Blank asks both apps for their default icon.
                                put("icon", "")
                                put("color", null as Int?)
                                put("created_at", Instant.ofEpochMilli(nowMillis).toString())
                            }
                        )
                    }
                }
            )
            put(
                "subscriptionGroupMembers",
                buildJsonArray {
                    accounts.filter { it.folder != FollowedAccount.MAIN && it.folder in groups }.forEach { account ->
                        add(
                            buildJsonObject {
                                put("group_id", groupId(account.folder))
                                put("profile_id", account.handle)
                            }
                        )
                    }
                }
            )
        }
        return json.encodeToString(JsonObject.serializer(), root)
    }

    /**
     * Accounts found in [text], valid, deduplicated ignoring case, in file
     * order, each with its folder when the file has one.
     */
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/accounts/SubscriptionCodec.kt#import
    fun import(text: String): List<Entry> {
        val trimmed = text.trim()
        val found = if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            fromJson(trimmed)
        } else {
            SubscriptionFormat.fromText(trimmed).map { Entry(it.handle, it.kind) }
        }
        return found.mapNotNull { entry -> FollowedAccount.normalise(entry.handle)?.let { entry.copy(handle = it) } }
            .distinctBy { it.handle.lowercase() }
    }

    /**
     * Stable for a given name, so two exports of the same folders agree and
     * a file read back matches its members to its groups.
     */
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/accounts/SubscriptionCodec.kt#groupId
    private fun groupId(name: String): String = UUID.nameUUIDFromBytes("linkedout-folder:$name".toByteArray()).toString()

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/data/accounts/SubscriptionCodec.kt#fromJson
    private fun fromJson(text: String): List<Entry> {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull()
            ?: return SubscriptionFormat.fromText(text).map { Entry(it.handle, it.kind) }
        val list = when (root) {
            is JsonObject -> root["subscriptions"] as? JsonArray
            is JsonArray -> root
            else -> null
        } ?: return emptyList()

        // Group names by id, then each account's first group, by the account's id in the file. Fritter's ids are
        // numeric user ids, LinkedOut's are handles, and the member list refers to whichever the file used.
        val groupNames = ((root as? JsonObject)?.get("subscriptionGroups") as? JsonArray).orEmpty()
            .mapNotNull { it as? JsonObject }
            .mapNotNull { group -> group.text("id")?.let { id -> group.text("name")?.takeIf(::folderNameFits)?.let { id to it } } }
            .toMap()
        val folderOfProfile = LinkedHashMap<String, String>()
        ((root as? JsonObject)?.get("subscriptionGroupMembers") as? JsonArray).orEmpty()
            .mapNotNull { it as? JsonObject }
            .forEach { member ->
                val profile = member.text("profile_id") ?: return@forEach
                val name = member.text("group_id")?.let(groupNames::get) ?: return@forEach
                folderOfProfile.putIfAbsent(profile, name)
            }

        return list.mapNotNull { element ->
            when (element) {
                // Which key means what is decided in SubscriptionFormat, which
                // has no JSON library and can therefore be run against real
                // files outside a build. This function only pulls the fields
                // out of the tree.
                is JsonObject -> SubscriptionFormat.entryOf(
                    handle = element.text("screen_name") ?: element.text("screenName") ?: element.text("handle"),
                    kindField = element.text("linkedout_kind"),
                    url = element.text("url")
                )?.let { Entry(it.handle, it.kind, folderOfProfile[element.text("id") ?: it.handle]) }
                is JsonPrimitive -> element.contentOrNull?.let { SubscriptionFormat.entryOf(it) }?.let { Entry(it.handle, it.kind) }
                else -> null
            }
        }
    }

    // https://github.com/LineageOS/android_packages_apps_DocumentsUI/blob/lineage-24.0/res/layout/dialog_file_name.xml#input_wrapper
    // maxLength 255 and a single line: the folder dialog's rule (ZoneDialog's maxLengthReject) applied to a name from a file.
    const val FOLDER_NAME_MAX = 255

    private fun folderNameFits(name: String): Boolean =
        name.isNotBlank() && name.length <= FOLDER_NAME_MAX && name.none { it.isISOControl() }

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

}
