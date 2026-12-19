package com.linkedout.app.feature.settings

import com.linkedout.app.core.update.UpdateMode
import android.content.Context
import android.content.res.Resources
import coil3.SingletonImageLoader
import com.linkedout.app.core.model.FollowedAccount
import com.linkedout.app.data.accounts.SubscriptionFormat
import com.linkedout.app.R
import android.net.Uri
import java.io.ByteArrayOutputStream
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.data.accounts.SubscriptionCodec
import com.linkedout.app.core.web.BrowserData
import com.linkedout.app.core.media.OfflineMedia
import com.linkedout.app.core.web.GuestCookies
import com.linkedout.app.core.web.WebSession
import com.linkedout.app.data.cache.FeedCache
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.AutoDownload
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.data.settings.StartTab
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.sync.SyncWorker
import com.linkedout.app.ui.component.SyncFrequency
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * What an import says: the accounts followed, those already followed and the folders made, in plurals.
 * Frontr builds it inline in importAccounts (:99-109); a function here so a test reads it for 1 and 2.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#importAccounts
 */
internal fun importMessage(resources: Resources, added: Int, already: Int, folders: Int): String =
    resources.getQuantityString(R.plurals.followed_new_accounts, added, added) +
        (if (already > 0) ", $already already followed" else "") +
        (if (folders > 0) ", in ${resources.getQuantityString(R.plurals.folders_count, folders, folders.toString())}" else "")

class SettingsViewModel(
    private val store: SettingsStore,
    private val cache: FeedCache,
    private val accounts: AccountStore,
    private val cookies: GuestCookies,
    private val offline: OfflineMedia,
    private val session: WebSession,
    private val context: Context
) : ViewModel() {

    /** One line to show after an import or export, then cleared. */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun messageShown() {
        _message.value = null
    }

    fun setKeepPostsDays(days: Int) {
        store.update { it.copy(keepPostsDays = days) }
        viewModelScope.launch {
            cache.applyRetention()
            // The saved media of the posts retention just dropped go with them:
            // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/settings/SettingsViewModel.kt#setKeepPostsDays
            offline.keepOnly(cache.storedPostIds())
            measureStorage()
        }
    }

    /** Writes the followed list to a file the reader picked. */
    fun exportAccounts(uri: Uri) {
        val list = accounts.accounts.value
        // The folders go with the accounts, as Frontr's export.
        // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#SettingsViewModel
        val folders = accounts.folders.value
        viewModelScope.launch {
            val text = SubscriptionCodec.export(list, folders)
            val written = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) } != null
                }.getOrDefault(false)
            }
            _message.value = if (written) {
                context.resources.getQuantityString(R.plurals.exported_accounts, list.size, list.size)
            } else {
                "Could not write that file"
            }
        }
    }

    /**
     * Follows every account found in a file the reader picked. Accepts
     * Fritter, Squawker and LinkedOut exports, or plain text with handles.
     */
    fun importAccounts(uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        // An account list is a few kilobytes. A huge file is
                        // not one, and reading it whole would only cost memory.
                        // readNBytes would be shorter, but needs Android 13.
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(8 * 1024)
                        while (out.size() < MAX_IMPORT_BYTES) {
                            val read = stream.read(buffer)
                            if (read < 0) break
                            out.write(buffer, 0, read)
                        }
                        String(out.toByteArray())
                    }
                }.getOrNull()
            }
            if (text == null) {
                _message.value = "Could not read that file"
                return@launch
            }
            val entries = SubscriptionCodec.import(text)
            _message.value = if (entries.isEmpty()) {
                "No accounts found in that file"
            } else {
                // A folder the file names is made and the new account filed in it. An account already followed
                // and still in Main takes the file's folder too, one filed on this phone since is left where it is.
                // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#SettingsViewModel
                // not ported: Frontr's AccountStore.addAll filing in one write (here createFolder and setFolder, AccountStore is not in this change)
                val added = accounts.addAll(entries.map { SubscriptionFormat.Entry(it.handle, it.kind) })
                val already = entries.size - added
                entries.filter { it.folder != null }.forEach { entry ->
                    val current = accounts.accounts.value.firstOrNull { it.handle.equals(entry.handle, ignoreCase = true) }
                    if (current != null && current.folder == FollowedAccount.MAIN) {
                        accounts.setFolder(entry.handle, accounts.createFolder(entry.folder.orEmpty()) ?: FollowedAccount.MAIN)
                    }
                }
                val folders = entries.mapNotNull { it.folder }.distinct().size
                importMessage(context.resources, added, already, folders)
            }
        }
    }

    private companion object {
        const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    }

    val settings: StateFlow<Settings> = store.settings

    private val _storageBytes = MutableStateFlow<Long?>(null)
    val storageBytes: StateFlow<Long?> = _storageBytes.asStateFlow()

    /**
     * Pictures Coil keeps on disk so a second look at a post costs nothing, counted apart from the saved posts: the
     * images weigh megabytes, the posts kilobytes.
     * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#imageCacheBytes
     */
    private val _imageCacheBytes = MutableStateFlow<Long?>(null)
    val imageCacheBytes: StateFlow<Long?> = _imageCacheBytes.asStateFlow()

    /** How many media files are kept for offline reading, and their weight. */
    private val _savedMedia = MutableStateFlow<Pair<Int, Long>?>(null)
    val savedMedia: StateFlow<Pair<Int, Long>?> = _savedMedia.asStateFlow()

    /**
     * How many guest cookies LinkedIn has set on this phone. Shown as a
     * number rather than a switch, because the reader should be able to see
     * that something is held before deciding to erase it.
     */
    private val _guestCookies = MutableStateFlow(0)
    val guestCookies: StateFlow<Int> = _guestCookies.asStateFlow()

    init {
        measureStorage()
    }

    fun setTheme(mode: ThemeMode) = store.update { it.copy(themeMode = mode) }

    fun setPureBlack(enabled: Boolean) = store.update { it.copy(pureBlack = enabled) }

    fun setGlass(enabled: Boolean) = store.update { it.copy(glass = enabled) }

    // https://github.com/213YaZ786/Dialer/blob/main/app/src/main/java/com/yaz/dialer/feature/settings/SettingsViewModel.kt#setLeftHanded
    fun setLeftHanded(enabled: Boolean) = store.update { it.copy(leftHanded = enabled) }

    fun setShowCounts(enabled: Boolean) = store.update { it.copy(showCounts = enabled) }

    // A switch stored as setShowCounts is:
    // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/settings/SettingsViewModel.kt#setShowCounts
    fun setKeepPlace(enabled: Boolean) = store.update { it.copy(keepPlace = enabled) }

    fun setTextScale(scale: Float) = store.update { it.copy(textScale = scale) }

    fun setCompactPosts(enabled: Boolean) = store.update { it.copy(compactPosts = enabled) }

    fun setSquareAvatars(enabled: Boolean) = store.update { it.copy(squareAvatars = enabled) }

    fun setMediaOnWifiOnly(enabled: Boolean) = store.update { it.copy(mediaOnWifiOnly = enabled) }

    fun setAutoplayVideos(enabled: Boolean) = store.update { it.copy(autoplayVideos = enabled) }

    fun setStartMuted(enabled: Boolean) = store.update { it.copy(startMuted = enabled) }

    fun setStartTab(tab: StartTab) = store.update { it.copy(startTab = tab) }

    // As Feeder's setSyncFrequency stores the choice (not ported: its schedulePeriodicRssSync, nothing runs in the background):
    // https://github.com/spacecowboy/Feeder/blob/master/app/src/main/java/com/nononsenseapps/feeder/archmodel/SettingsStore.kt#setSyncFrequency
    fun setSyncFrequency(value: SyncFrequency) = store.update { it.copy(launchRefresh = value) }

    fun setBackgroundSync(enabled: Boolean) {
        store.update { it.copy(backgroundSync = enabled) }
        applySchedule()
    }

    /**
     * Turning notifications on starts the clock: only posts published after
     * this moment are ever announced. The permission is asked by the screen
     * before this is called.
     */
    fun setNotifyNewPosts(enabled: Boolean) = store.update {
        it.copy(
            notifyNewPosts = enabled,
            notifySinceMillis = if (enabled) System.currentTimeMillis() else it.notifySinceMillis
        )
    }

    fun setInterval(minutes: Int) {
        store.update { it.copy(syncIntervalMinutes = minutes) }
        applySchedule()
    }

    fun setWifiOnly(enabled: Boolean) {
        store.update { it.copy(syncOnWifiOnly = enabled) }
        applySchedule()
    }

    /** Deletes saved posts only. Followed accounts and settings stay. */
    fun clearSavedPosts() {
        viewModelScope.launch {
            cache.clear()
            measureStorage()
        }
    }

    /**
     * Forgets the guest session, and the browser engine's one with it.
     *
     * Two stores, because there are two ways this app reads. The jar in
     * [GuestCookies] is the one the number above counts. The engine that gets
     * past the sign in wall keeps its own, which the app never reads and
     * cannot show, and that is precisely why this button has to erase it too.
     * [WebSession.forget] drops the judgements made about the host, so nothing
     * keeps reading with a jar that is now empty.
     *
     * The next read starts as a first time visitor, which costs one request
     * and may bring back a refusal that cookies were getting past.
     */
    fun clearBrowsingData() {
        cookies.clear()
        BrowserData.clear()
        session.forget()
        _guestCookies.value = 0
        _message.value = "Browsing data cleared"
    }

    fun measureStorage() {
        viewModelScope.launch { _storageBytes.value = cache.sizeBytes() }
        // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#measureStorage
        viewModelScope.launch {
            _imageCacheBytes.value = withContext(Dispatchers.IO) {
                runCatching { SingletonImageLoader.get(context).diskCache?.size ?: 0L }.getOrDefault(0L)
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            offline.refresh()
            _savedMedia.value = offline.entries().size to offline.sizeBytes()
        }
        _guestCookies.value = cookies.count()
    }

    /** Frees the pictures. They come back on their own the next time a post is read. */
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/settings/SettingsViewModel.kt#clearImageCache
    fun clearImageCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { SingletonImageLoader.get(context).diskCache?.clear() }
            }
            _message.value = "Cached images cleared"
            measureStorage()
        }
    }

    fun setUpdates(mode: UpdateMode) = store.update { it.copy(updates = mode) }

    /**
     * The watermark is cleared either way. Zero means "first pass", and the
     * first pass saves the newest posts already on screen rather than waiting
     * for the next one to be published.
     * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/settings/SettingsViewModel.kt#setAutoDownloadMedia
     */
    fun setAutoDownloadMedia(choice: AutoDownload) =
        store.update { it.copy(autoDownloadMedia = choice, autoDownloadedUntilMillis = 0) }

    private fun applySchedule() {
        val current = store.current
        if (current.backgroundSync) {
            SyncWorker.schedule(context, current.syncIntervalMinutes, current.syncOnWifiOnly)
        } else {
            SyncWorker.cancel(context)
        }
    }
}
