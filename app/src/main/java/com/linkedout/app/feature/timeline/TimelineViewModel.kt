package com.linkedout.app.feature.timeline

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkedout.app.core.common.AppError
import com.linkedout.app.core.model.FollowedAccount
import com.linkedout.app.core.model.Post
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.data.read.ReadPosts
import com.linkedout.app.data.cache.FeedCache
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.ui.component.feedsToSync
import com.linkedout.app.data.repository.TimelineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class TimelineUiState(
    /** Everything stored, unfiltered. */
    val allPosts: List<Post> = emptyList(),
    val loading: Boolean = false,
    val errors: Map<String, AppError> = emptyMap(),
    val followedCount: Int = 0,
    val lastUpdatedMillis: Long? = null,
    val loadingMore: Boolean = false,
    val canLoadMore: Boolean = false,
    /**
     * Set when a page request fails. Automatic prefetch stops, and the reader
     * gets a button instead. Retrying a rate limited host on a scroll gesture
     * is how a 429 turns into a fifteen minute ban.
     */
    val pagingFailed: Boolean = false,
    /** Null is every account. The banner says so by showing "Home". */
    val folder: String? = null,
    val folders: List<String> = emptyList()
) {
    /**
     * The stream as it is read. There is no filtering left: the three Home
     * chips were removed, a reader who follows an account wants what that
     * account posts.
     */
    val posts: List<Post> get() = allPosts
    val isEmpty: Boolean get() = allPosts.isEmpty() && !loading
}

class TimelineViewModel(
    private val repository: TimelineRepository,
    private val accounts: AccountStore,
    private val readPosts: ReadPosts,
    private val settings: SettingsStore,
    private val feedCache: FeedCache
) : ViewModel() {

    /** The folder Home is showing, or null for everything. */
    private var folder: String? = settings.current.homeFolder

    private val _state = MutableStateFlow(TimelineUiState())
    val state: StateFlow<TimelineUiState> = _state.asStateFlow()

    /**
     * One timeline operation at a time: launch, refresh, follow, unfollow,
     * paging. Each reads the cache and replaces the post list, so two running
     * together would overwrite each other, and two fetches together would
     * double the requests against a fragile host.
     */
    private val work = Mutex()

    /** Followed handles, lowercased, that the state reflects. Touched only under [work]. */
    private var known: Set<String> = emptySet()

    /**
     * Which folder each followed handle sits in, as the state reflects it.
     * Moving an account between folders leaves [known] identical, so without
     * this a folder being read did not notice an account arriving in it.
     * Touched only under [work].
     */
    private var filed: Map<String, String> = emptyMap()

    /** Set from a pull until it runs, so a second pull cannot queue a second pass. */
    private var fullRefreshQueued = false

    /**
     * True once a pass over every followed account, whatever its folder, has
     * finished in this run. From then on switching folders is a repaint from
     * disk and sends nothing. Touched only under [work].
     */
    private var everythingFetched = false

    init {
        viewModelScope.launch {
            // Paint from disk first so the timeline is readable before any
            // request goes out, then refresh over the top.
            val due = work.withLock {
                known = followedKeys()
                filed = filedIn()
                val cached = repository.cached(folder)
                // What was on disk before the previous visit is marked read at
                // launch (LinkedOutApplication, ReadPosts.markReadBeforeLastVisit),
                // so an outline means "published since you were last here".
                _state.value = _state.value.copy(
                    folder = folder,
                    folders = accounts.folders.value,
                    allPosts = cached.posts,
                    followedCount = known.size,
                    lastUpdatedMillis = cached.oldestFetchedAtMillis,
                    canLoadMore = cached.canLoadMore
                )
                // Feeder's feedsToSync with a staleTime: only the accounts whose last read is older than the chosen
                // age are read, an account never read always. Each read time comes from the account's cached feed.
                // https://github.com/spacecowboy/Feeder/blob/master/app/src/main/java/com/nononsenseapps/feeder/model/RssLocalSync.kt#feedsToSync
                // not ported: the feedId and tag branches, syncLoadFeedsIfStale (see ui/component/LaunchRefresh.kt)
                feedsToSync(
                    fetchedAt = known.associateWith { feedCache.read(it)?.fetchedAtMillis },
                    frequency = settings.current.launchRefresh,
                    now = System.currentTimeMillis()
                )
            }
            if (due.isEmpty()) {
                // Nothing is due: no request goes out, and a folder switch reads nothing, as after a full pass.
                work.withLock { everythingFetched = true }
            } else {
                refresh(everything = true, only = due)
            }
        }

        // Home follows the list live. Before 1.3.1 it read the list once at
        // launch, so an account followed later stayed off Home until a restart.
        // The flow is conflated, so a burst of changes becomes one pass.
        viewModelScope.launch {
            accounts.accounts.collect { reconcile() }
        }

        // The folder list is its own flow, and it has to be, because
        // reconcile() above returns early when the set of followed handles has
        // not moved. Creating a folder or filing an account into one moves no
        // handle, so before 0.6.48 the new folder never reached Home and only
        // a restart showed it.
        viewModelScope.launch {
            accounts.folders.collect { onFolders(it) }
        }
    }

    /**
     * Takes the folder list as it is now. Costs no request: the names change
     * far more often than the accounts do, and the only case that touches the
     * stream is the folder being read having been deleted.
     */
    private suspend fun onFolders(names: List<String>) = work.withLock {
        val lost = folder != null && folder !in names
        if (lost) {
            // A rename is followed: the screen that renames moves the Home
            // setting to the new name first. A delete falls back to the whole
            // stream rather than to an empty one.
            val target = settings.current.homeFolder?.takeIf { it in names }
            folder = target
            settings.update { it.copy(homeFolder = target) }
            val cached = repository.cached(target)
            _state.value = _state.value.copy(
                folder = target,
                folders = names,
                allPosts = cached.posts,
                lastUpdatedMillis = cached.oldestFetchedAtMillis,
                canLoadMore = cached.canLoadMore
            )
        } else {
            _state.value = _state.value.copy(folders = names)
        }
    }

    /**
     * [everything] reads every followed account, whichever folder Home is
     * showing. The launch does that, once, so every folder is fresh by the
     * time the reader moves to it, rather than each switch starting its own
     * round of requests. A pull reads only the folder on screen: it is what
     * the reader asked for, and LinkedIn refuses a guest who asks for too many
     * profiles in a row.
     */
    fun refresh(everything: Boolean = false, only: Set<String>? = null) {
        if (_state.value.loading || fullRefreshQueued) return
        fullRefreshQueued = true
        viewModelScope.launch {
            work.withLock {
                fullRefreshQueued = false
                known = followedKeys()
                filed = filedIn()
                fetch(only = only, everything = everything)
            }
        }
    }

    /**
     * Brings the state in line with the followed list. An unfollow costs no
     * request, its posts simply leave. A follow fetches that account only,
     * after showing whatever its cache already holds, for example from having
     * just opened its feed.
     *
     * Filing an account into another folder is the third case, and it costs no
     * request either: every post is already on disk, the folder being read
     * simply covers a different set of accounts now.
     */
    private suspend fun reconcile() = work.withLock {
        val current = followedKeys()
        val added = current - known
        val removed = known - current
        val placed = filedIn()
        if (added.isEmpty() && removed.isEmpty() && placed == filed) return@withLock
        known = current
        filed = placed

        val cached = repository.cached(folder)
        _state.value = _state.value.copy(
            folder = folder,
            allPosts = cached.posts,
            followedCount = current.size,
            canLoadMore = cached.canLoadMore,
            errors = _state.value.errors.filterKeys { it.lowercase() in current },
            lastUpdatedMillis = if (current.isEmpty()) null else _state.value.lastUpdatedMillis
        )

        if (added.isNotEmpty()) fetch(only = added)
    }

    /**
     * Runs under [work]. [only] limits the network to those handles, and the
     * errors of every other account are kept, since they were not retried.
     */
    private suspend fun fetch(only: Set<String>?, everything: Boolean = false) {
        val before = _state.value
        _state.value = before.copy(loading = true, followedCount = known.size)
        val asked = folder

        val network = if (everything && only == null && asked != null) {
            // Two steps when a folder is on screen: its accounts first, painted
            // as soon as they are in, then everyone else. One pass over every
            // account left the reader looking at stale posts until the last
            // account of the last folder had answered, and it spent the guest
            // allowance on other folders before the one being read.
            val shown = repository.refresh(null, asked)
            if (folder == asked) _state.value = _state.value.copy(allPosts = shown.posts, errors = shown.errors)
            val inShown = accounts.accounts.value.filter { it.folder == asked }.map { it.handle.lowercase() }.toSet()
            val rest = known - inShown
            val others = if (rest.isEmpty()) repository.cached(null) else repository.refresh(rest, null)
            others.copy(
                errors = shown.errors + others.errors,
                oldestFetchedAtMillis = listOfNotNull(shown.oldestFetchedAtMillis, others.oldestFetchedAtMillis).minOrNull()
            )
        } else {
            repository.refresh(only, if (everything) null else asked)
        }
        // The launch's pass reads only the accounts that are due, the others are fresh enough: it still counts as the
        // pass over everything, so a folder switch reads nothing.
        if (everything) everythingFetched = true
        // A profile read again can bring posts published before the previous
        // visit: they fill a gap, they are not new.
        readPosts.markReadIfOld(network.posts.map { it.id to it.publishedAtMillis })
        // What goes on screen is the folder shown now. It differs from what
        // was fetched after a pass over everything, and after a switch made
        // while the requests were out, which is allowed so that a switch
        // never waits for the network.
        val merged = if (everything || folder != asked) {
            // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineViewModel.kt#errorsIn
            repository.cached(folder).copy(errors = errorsIn(network.errors, accounts.accounts.value, folder))
        } else {
            network
        }

        val errors = if (only == null) {
            merged.errors
        } else {
            _state.value.errors.filterKeys { it.lowercase() !in only } + merged.errors
        }
        val lastUpdated = if (only == null) {
            merged.oldestFetchedAtMillis ?: _state.value.lastUpdatedMillis
        } else {
            // One account fetched does not make the whole timeline fresh.
            _state.value.lastUpdatedMillis ?: merged.oldestFetchedAtMillis
        }
        _state.value = _state.value.copy(
            allPosts = merged.posts,
            loading = false,
            errors = errors,
            followedCount = known.size,
            lastUpdatedMillis = lastUpdated,
            canLoadMore = merged.canLoadMore,
            loadingMore = false,
            pagingFailed = false
        )
    }

    /**
     * Switches Home to another folder, from disk and at once. The launch has
     * already read every folder, so there is nothing to ask for. Only when
     * that pass never finished, the launch having been offline for instance,
     * does the switch fetch the folder's own accounts.
     *
     * The repaint does not wait for [work]. Before 0.6.51 a switch made while
     * the launch was still reading sat behind it, and the reader watched the
     * old folder until every request had come back.
     */
    // Taken from SettingsStore.kt#keepPlace's setter (SettingsViewModel.setKeepPlace): one settings.update with a copy, here
    // for one feed's entry of the table, as showFolder writes homeFolder.
    // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/data/settings/SettingsStore.kt#keepPlace
    fun setHideRead(feed: String, enabled: Boolean) {
        settings.update { it.copy(hideRead = it.hideRead + (feed to enabled)) }
    }

    fun showFolder(name: String?) {
        if (folder == name) return
        folder = name
        settings.update { it.copy(homeFolder = name) }
        viewModelScope.launch {
            val cached = repository.cached(name)
            if (folder != name) return@launch
            _state.value = _state.value.copy(
                folder = name,
                allPosts = cached.posts,
                lastUpdatedMillis = cached.oldestFetchedAtMillis,
                canLoadMore = cached.canLoadMore,
                // A switch keeps the errors of the accounts in the folder it lands on and drops the others'.
                // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineViewModel.kt#errorsIn
                errors = errorsIn(_state.value.errors, accounts.accounts.value, name)
            )
            if (_state.value.loading) return@launch
            work.withLock {
                if (everythingFetched || folder != name) return@withLock
                known = followedKeys()
                filed = filedIn()
                fetch(only = null)
            }
        }
    }

    private fun followedKeys(): Set<String> =
        accounts.accounts.value.map { it.handle.lowercase() }.toSet()

    private fun filedIn(): Map<String, String> =
        accounts.accounts.value.associate { it.handle.lowercase() to it.folder }

    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/timeline/TimelineViewModel.kt#loadMore
    /**
     * When the last paging attempt gave up. A failed attempt has just asked
     * every server of the pool, and a second sweep right after deepens the
     * very rate limits that caused the failure. Automatic attempts wait this
     * out, a deliberate one from the reader does not.
     */
    private var pagingFailedAtMillis = 0L

    /**
     * Called when the reader nears the bottom, and by the retry button.
     * [manual] bypasses the failure latch, so a person can insist, but a scroll
     * gesture cannot. Skipped while another operation holds the timeline, the
     * next scroll asks again.
     */
    fun loadMore(manual: Boolean = false) {
        val current = _state.value
        if (current.loadingMore || current.loading || !current.canLoadMore) return
        if (current.pagingFailed && !manual) return
        if (!manual &&
            System.currentTimeMillis() - pagingFailedAtMillis < PAGING_RETRY_PAUSE_MS
        ) {
            return
        }
        if (!work.tryLock()) return

        _state.value = current.copy(loadingMore = true, pagingFailed = false)
        viewModelScope.launch {
            try {
                val before = current.allPosts.size
                val merged = repository.loadMore(folder)
                // Older pages are all published before the previous visit.
                readPosts.markReadIfOld(merged.posts.map { it.id to it.publishedAtMillis })
                val failed = merged.errors.isNotEmpty() || merged.posts.size <= before
                if (failed) pagingFailedAtMillis = System.currentTimeMillis()
                _state.value = _state.value.copy(
                    allPosts = merged.posts,
                    loadingMore = false,
                    canLoadMore = merged.canLoadMore,
                    errors = merged.errors.ifEmpty { _state.value.errors },
                    pagingFailed = failed
                )
            } finally {
                work.unlock()
            }
        }
    }
}

/**
 * The errors of the accounts in [folder], all of them for null.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineViewModel.kt#errorsIn
 * The accounts are a parameter here (Frontr reads its store) so a test reaches the rule without a store.
 */
internal fun errorsIn(errors: Map<String, AppError>, accounts: List<FollowedAccount>, folder: String?): Map<String, AppError> {
    if (folder == null) return errors
    val inFolder = accounts.filter { it.folder == folder }.map { it.handle.lowercase() }.toSet()
    return errors.filterKeys { it.lowercase() in inFolder }
}

/** A failed sweep of the whole pool is not worth repeating sooner. */
private const val PAGING_RETRY_PAUSE_MS = 30_000L
