package com.linkedout.app.data.settings

import com.linkedout.app.core.update.UpdateMode
import com.linkedout.app.core.common.writeTextAtomically
import android.content.Context
import com.linkedout.app.ui.component.SyncFrequency
import com.linkedout.app.ui.component.defaultSyncFrequency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** The tab the app opens on. LAST reopens whichever tab was shown last. */
@Serializable
enum class StartTab { HOME, ACCOUNTS, LAST }

/**
 * When pictures and videos are saved for offline reading. WIFI is really
 * "not on a metered network", which is what the reader means: a phone
 * hotspot is Wi-Fi and costs data.
 */
@Serializable
enum class AutoDownload { NEVER, WIFI, ALWAYS }

@Serializable
data class Settings(
    /** What happens when a newer version is out, checked once when the app opens. */
    val updates: UpdateMode = UpdateMode.INSTALL,
    /** Poll followed accounts in the background so history accumulates. */
    val backgroundSync: Boolean = false,
    val syncIntervalMinutes: Int = 60,
    val syncOnWifiOnly: Boolean = true,
    /** A notification when background checks find new posts. Needs backgroundSync. */
    val notifyNewPosts: Boolean = false,
    /**
     * When notifications were turned on. Nothing older is ever announced, so
     * switching them on does not flood the shade with the backlog.
     */
    val notifySinceMillis: Long = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** True black instead of dark grey in dark mode. */
    val pureBlack: Boolean = false,
    /** Zones and floating controls in liquid glass, over a soft light in the wallpaper's colours. */
    val glass: Boolean = true,
    /** Reply, repost, like and view counts under posts. */
    val showCounts: Boolean = true,
    /** Multiplier on every text style, one of the steps in ui.theme.TEXT_SCALES. */
    val textScale: Float = 1f,
    val compactPosts: Boolean = false,
    /**
     * Left-handed: the round actions and the dialogs' buttons sit on the left, never a gesture or the text's direction.
     * https://github.com/213YaZ786/Dialer/blob/main/app/src/main/java/com/yaz/dialer/data/settings/SettingsStore.kt#leftHanded
     * not ported: oneHandedMode (the screens read LocalLeftHanded, point 84)
     */
    val leftHanded: Boolean = false,
    val squareAvatars: Boolean = false,
    /** Videos open silent. GIFs are always silent, they have no sound. */
    val startMuted: Boolean = false,
    /** Videos start by themselves when opened. GIFs always loop. */
    val autoplayVideos: Boolean = true,
    /**
     * On a metered network, pictures and videos wait for a tap. Off by
     * default: it is a data saver the reader chooses to impose.
     */
    val mediaOnWifiOnly: Boolean = false,
    /**
     * Saves the media of freshly read posts into the app's own folder, so a
     * saved post can be looked at with no network. Off by default: it is the
     * reader who decides to spend the space.
     */
    val autoDownloadMedia: AutoDownload = AutoDownload.NEVER,
    /**
     * The publication time of the newest post whose media automatic saving has
     * handled, so only newer posts are ever the first pass's business. Zero
     * means no pass yet: the first one takes the newest posts already on
     * screen. Reset to zero when the choice above changes.
     *
     * Ported from MTGA, https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/data/settings/SettingsStore.kt#autoDownloadedUntilMillis
     */
    val autoDownloadedUntilMillis: Long = 0,
    /**
     * The folder Home was last showing. Null is every account. Kept across
     * launches because reopening on a different stream than the one you left
     * is disorienting.
     */
    val homeFolder: String? = null,
    /**
     * Where Home's folder button was put, as fractions of the room it can
     * move in, or -1 until it is moved (then it sits above the dock).
     */
    val folderButtonX: Float = -1f,
    val folderButtonY: Float = -1f,
    /** Saved posts older than this many days are dropped. 0 keeps everything. */
    val keepPostsDays: Int = 0,
    val startTab: StartTab = StartTab.HOME,
    /** Index of the tab shown last, for StartTab.LAST. Recorded on every switch. */
    val lastTab: Int = 0,
    /**
     * The first launch guide was closed. It is only offered when nothing is
     * followed yet, so an update never shows it to someone already set up.
     */
    val welcomeSeen: Boolean = false,
    /** The last job search, so the Jobs tab opens where it was left. */
    val jobKeywords: String = "",
    val jobLocation: String = "",
    /**
     * Where the Folders screen's new folder button was left, as a snap fraction of the page's movement bounds
     * (see ui/component/MovableAction), or null until it is moved (then bottom right).
     * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/data/settings/SettingsStore.kt#foldersButtonSnap
     */
    val foldersButtonSnap: Float? = null,
    /**
     * How old an account's last read may be at launch before it is read again (reader kit LaunchRefresh), saved by
     * name. An unknown name in the file falls back to the default with the rest of the settings (see load).
     * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/data/settings/SettingsStore.kt#Settings
     */
    val launchRefresh: SyncFrequency = defaultSyncFrequency,
    /** Home opens where it was left (reader kit KeptPlace); a file without the field reads true. */
    val keepPlace: Boolean = true,
    /** Hide read, per feed (the folder's name, "" for All); a feed missing from the table is off, a file without it reads empty. */
    val hideRead: Map<String, Boolean> = emptyMap(),
    /**
     * Search's recent searches, the newest first, at most ten (point 71), as Frontr's SettingsStore keeps them for its
     * SearchViewModel. settings.json lies in filesDir, which the backup and transfer rules leave out: on the phone only.
     */
    val recentSearches: List<String> = emptyList()
)

/**
 * Small preference file, same plain JSON approach as the rest of LinkedOut's
 * storage. Nothing here is a secret, and none of it leaves the device.
 *
 * Fields removed from [Settings] do not break an existing file: the reader is
 * built with ignoreUnknownKeys, so a settings.json written by an older build
 * still loads and the dropped keys are simply forgotten on the next write.
 */
class SettingsStore(context: Context) {

    private val file = File(context.filesDir, "settings.json")
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    val current: Settings get() = _settings.value

    private fun load(): Settings {
        if (!file.exists()) return Settings()
        return runCatching { json.decodeFromString<Settings>(file.readText()) }
            .getOrDefault(Settings())
    }

    fun update(transform: (Settings) -> Settings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        runCatching { file.writeTextAtomically(json.encodeToString(updated)) }
    }
}
