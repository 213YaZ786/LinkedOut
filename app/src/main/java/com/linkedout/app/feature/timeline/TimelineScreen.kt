package com.linkedout.app.feature.timeline

import com.linkedout.app.data.marks.PostMarks
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.saveable.rememberSaveable
import com.linkedout.app.ui.glass.LocalGlassBackdrop
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.glass.glassSource
import com.linkedout.app.ui.glass.rememberGlassBackdrop
import com.linkedout.app.ui.component.ZoneAlertDialog
import com.linkedout.app.ui.component.rememberRefreshHaptics
import com.linkedout.app.ui.component.LoadingMark
import com.linkedout.app.ui.component.PullIndicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import com.linkedout.app.ui.component.statusBarTop
import com.linkedout.app.ui.component.EmptyZone
import com.linkedout.app.ui.component.DropdownMenuGroup
import com.linkedout.app.ui.component.CheckableDropdownMenuItem
import com.linkedout.app.ui.component.CapsuleMenuOffset
import com.linkedout.app.ui.component.GlassMenu
import com.linkedout.app.ui.component.AppBarWithSearch
import com.linkedout.app.ui.component.FolderSwitch
import com.linkedout.app.ui.component.SearchCapsuleHint
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.ui.component.SelectableDropdownMenuItem
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.BannerAction
import com.linkedout.app.ui.component.FailureDialog
import com.linkedout.app.ui.component.FloatingPane
import com.linkedout.app.ui.component.ScrollUpButton
import com.linkedout.app.ui.component.MarkSeenPassed
import com.linkedout.app.ui.component.rememberKeptPlace
import com.linkedout.app.ui.component.unreadAbove
import com.linkedout.app.data.read.FeedPlaces
import androidx.compose.ui.res.pluralStringResource
import com.linkedout.app.R
import com.linkedout.app.ui.component.LocalDockPadding
import com.linkedout.app.ui.component.LocalInlinePlaying
import com.linkedout.app.ui.component.rememberHaptics
import com.linkedout.app.ui.component.rememberInlineTarget
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.linkedout.app.ui.component.QuietButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.linkedout.app.core.common.AppError
import com.linkedout.app.core.common.Blame
import com.linkedout.app.core.common.present
import com.linkedout.app.ui.component.ZoneShape
import androidx.compose.material3.Icon
import com.linkedout.app.core.media.MediaDownloader
import com.linkedout.app.data.settings.AutoDownload
import com.linkedout.app.sync.NewPostNotifier
import com.linkedout.app.data.read.ReadPosts
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.ui.component.PageGutter
import com.linkedout.app.ui.component.feedItemKey
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.linkedout.app.feature.media.MediaViewer
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.FoldedPost
import com.linkedout.app.data.mute.MutedWordStore
import com.linkedout.app.data.mute.mutedWordIn
import com.linkedout.app.ui.icon.LinkedOutIcons
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * Home: everything you follow in one stream, newest first.
 *
 * Pull down to refresh. The banner is the first item of the list, so it goes
 * away while reading and is back when the reader is back at the top.
 *
 * Profiles that could not be read are a triangle in that banner rather than a
 * line of text in the stream. A partial failure is the normal case with this
 * upstream, and a sentence about it between two posts is read once and then
 * becomes furniture.
 *
 * What arrived since the last visit carries a thick outline that goes away as
 * the reader scrolls past it. There is no counter and no "jump to the top"
 * pill: the reader scrolls up and the outlines say where the new part ends.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    onOpenAccounts: () -> Unit,
    onOpenPost: (Post) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenProfile: (String, AccountKind) -> Unit,
    /** Raised by a tap on Home's tab while Home is shown: the list goes back to its top (LinkedOutApp's go, point 70). */
    scrollToTop: Int = 0,
    viewModel: TimelineViewModel = koinViewModel()
) {
    val loaded by viewModel.state.collectAsState()
    // Liked and Archived are views picked from Home's folder menu, not
    // folders: their posts come from PostMarks, and archived posts leave the
    // other views.
    val postMarks: PostMarks = koinInject()
    val marked by postMarks.marks.collectAsState()
    var special by rememberSaveable { mutableStateOf<String?>(null) }
    val settingsStore: SettingsStore = koinInject()
    val settings by settingsStore.settings.collectAsState()
    val readPosts: ReadPosts = koinInject()
    val read by readPosts.state.collectAsState()
    val mutedWords by koinInject<MutedWordStore>().items.collectAsState()
    var revealed by remember { mutableStateOf(setOf<String>()) }
    val unfiltered = remember(loaded, marked, special) {
        when (special) {
            // Liked and Archived are local views: they never take Home's errors, loading or paging (requests.md point 58).
            LIKED -> loaded.copy(
                allPosts = marked.liked.sortedByDescending { it.publishedAtMillis }, folder = LIKED, canLoadMore = false,
                errors = emptyMap(), loading = false, loadingMore = false, pagingFailed = false
            )
            ARCHIVED -> loaded.copy(
                allPosts = marked.archived.sortedByDescending { it.publishedAtMillis }, folder = ARCHIVED, canLoadMore = false,
                errors = emptyMap(), loading = false, loadingMore = false, pagingFailed = false
            )
            else -> if (marked.archived.isEmpty()) loaded else loaded.copy(allPosts = loaded.allPosts.filterNot { marked.isArchived(it.id) })
        }
    }
    // Hide read (point 54): while a feed is shown and its filter is on, the list leaves out the posts read in a snapshot of
    // the read ids, taken again only when the filter, the feed, the newest post or the read state's readiness changes, never
    // by an older page nor by a post read on the way (it leaves at the next snapshot). Liked and Archived are never filtered.
    // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/timeline/TimelineScreen.kt#TimelineScreen
    // not ported: TimelineScreen (the screen is this file's own, only the filtered state is added)
    val feedKey = if (special == null) unfiltered.folder ?: "" else ""
    val hideRead = special == null && readFiltered(settings.hideRead, feedKey)
    val newestId = unfiltered.allPosts.firstOrNull()?.id
    val readSnapshot = remember(hideRead, feedKey, newestId, read.ready) {
        if (hideRead && read.ready) read.ids else emptySet()
    }
    val state = remember(unfiltered, readSnapshot) {
        if (readSnapshot.isEmpty()) unfiltered else unfiltered.copy(allPosts = withoutRead(unfiltered.allPosts, readSnapshot))
    }
    val allRead = hideRead && state.posts.isEmpty() && unfiltered.posts.isNotEmpty()
    // The threshold is felt in the indicator itself; this answers the end of
    // a refresh the reader pulled: done, or a refusal when nothing came.
    val askedRefresh = rememberRefreshHaptics(
        refreshing = state.loading,
        failed = state.errors.isNotEmpty() && (state.posts.isEmpty() || state.errors.size >= state.followedCount)
    )
    val uriHandler = LocalUriHandler.current
    val downloader: MediaDownloader = koinInject()
    val scope = rememberCoroutineScope()
    // The list opens where the reader left it, per feed: the reader kit's KeptPlace calls LazyListState's
    // requestScrollToItem with the kept post's index (the banner is item 0, so header = 1). Liked and Archived are not
    // kept, and the setting turns it off.
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyListState.kt#requestScrollToItem
    // not ported: requestScrollToItem (LazyListState's own, called by rememberKeptPlace)
    val places: FeedPlaces = koinInject()
    val postIds = remember(state.posts) { state.posts.map { it.id } }
    val postTimes = remember(state.posts) { state.posts.map { it.publishedAtMillis } }
    val listState = rememberKeptPlace(state.folder ?: "", postIds, postTimes, 1, places, settings.keepPlace && special == null)
    // Jerboa's lazyListState.animateScrollToItem(0) on its Home tab tapped again, as Frontr's TimelineScreen
    // (https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen);
    // LinkedOutApp's go cites Jerboa's BottomNavScreen. not ported: the rest of Frontr's TimelineScreen (this screen is
    // LinkedOut's own, only the count is added).
    LaunchedEffect(scrollToTop) { if (scrollToTop > 0) listState.animateScrollToItem(0) }
    var viewing by remember { mutableStateOf<Pair<Post, Int>?>(null) }
    var showFailures by remember { mutableStateOf(false) }

    // Saving media posts a progress notification, and Android can refuse it.
    // A download that runs with no way to say how far it is belongs in the
    // same place as a profile that would not load: behind the triangle.
    val context = LocalContext.current
    val notifier = remember { NewPostNotifier(context) }
    var notificationsAllowed by remember { mutableStateOf(notifier.canNotify()) }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = notifier.canNotify()
        onPauseOrDispose { }
    }
    val silentDownloads = settings.autoDownloadMedia != AutoDownload.NEVER && !notificationsAllowed
    val somethingWrong = state.errors.isNotEmpty() || silentDownloads

    viewing?.let { (post, index) ->
        MediaViewer(
            postId = post.id,
            media = post.media,
            startIndex = index,
            onDownload = { downloader.download(it, post.authorHandle, post.permalink) },
            onDismiss = { viewing = null }
        )
    }

    if (showFailures) {
        FailureDialog(
            failed = state.errors.values.toList(),
            followed = state.followedCount,
            silentDownloads = silentDownloads,
            site = "LinkedIn",
            onRetry = {
                showFailures = false
                viewModel.refresh()
            },
            onDismiss = { showFailures = false },
            shape = ZoneShape,
            // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen
            item = "profile",
            items = "profiles"
        )
    }

    // Read means passed, nothing else. Everything sitting before the first
    // item still on screen has left by the top, so one pass of the list is one
    // write and not one per card. The banner is item 0, so the post at list
    // index n is posts[n - 1].
    //
    // Being above the viewport is not enough on its own. A refresh inserts new
    // posts above the reader and the list stays anchored on the post they were
    // reading, which pushes those new ones above the top edge without anyone
    // ever seeing them. So a post is only recorded once it has actually been
    // on screen in this session.
    // The reader kit's MarkSeenPassed keeps that rule (only the index is watched, the visible keys read when it moves),
    // as Bluesky's List onItemSeen does:
    // https://raw.githubusercontent.com/bluesky-social/social-app/main/src/view/com/util/List.tsx#onItemSeen
    // not ported: onItemSeen (Bluesky's own, the kit's MarkSeenPassed is its port)
    MarkSeenPassed(listState, postIds, 1) { readPosts.mark(it) }

    // The feed choice, the capsule's folder switch (requests.md points 10, 11 and 23): the folder icon, the feed's name and a
    // chevron, which opens a menu under it: All and the folders, then Liked and Archived, the shown one checked
    // (Material 3 Expressive's grouped menu in glass, GlassMenu). Picking does what a tap on a chip did.
    // The capsule is an item of the list that records listBackdrop: floating on it, it would draw the recording that holds
    // it, a layer inside itself, and Android's renderer overflows its stack at the first frame. So AppBarWithSearch draws it
    // with no backdrop, and the menu lives in a window of its own. SMS's FloatingFrame provides its backdrop only
    // outside what records it:
    // https://github.com/213YaZ786/SMS/blob/main/app/src/main/java/com/yaz/sms/ui/component/FloatingPane.kt#FloatingFrame
    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/timeline/TimelineScreen.kt#TimelineScreen
    // not ported: FloatingFrame (SMS's frame; here the capsule draws itself with no backdrop)
    // not ported: onPostScroll (SMS's nested scroll of the frame; Home's list has its own)
    // not ported: TimelineScreen (the screen itself is this file's, only the feed choice is rebuilt here)
    var feedsOpen by remember { mutableStateOf(false) }
    val showFeed: (String?) -> Unit = { name ->
        feedsOpen = false
        if (name == LIKED || name == ARCHIVED) {
            special = name
        } else {
            special = null
            viewModel.showFolder(name)
        }
    }
    // The menu with its counts, MTGA's feedMenu: each folder row carries its count of accounts as the badge of
    // NavigationDrawerItem (GlassMenu's SelectableDropdownMenuItem `count`).
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/timeline/TimelineScreen.kt#banner
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/SearchBar.kt#AppBarWithSearch
    // not ported: feedPill (MTGA's pill with its banner probe; the capsule here serves nobody followed too)
    // not ported: AppBarWithSearch (the app's AppBarWithSearch in ui/component/FeedBanner.kt is its port, used as it is)
    val followed by koinInject<AccountStore>().accounts.collectAsState()
    val feedMenu: @Composable () -> Unit = {
        GlassMenu(expanded = feedsOpen, onDismissRequest = { feedsOpen = false }, contentOffset = CapsuleMenuOffset) {
            // No Clear row: a feed is chosen, not cleared.
            // The third group, Hide read, only while a feed is shown (not Liked or Archived).
            val groups = if (special == null) 3 else 2
            DropdownMenuGroup(index = 0, count = groups) {
                SelectableDropdownMenuItem(selected = state.folder == null, onClick = { showFeed(null) }, text = "All", count = followed.size)
                state.folders.forEach { name ->
                    SelectableDropdownMenuItem(
                        selected = state.folder == name,
                        onClick = { showFeed(name) },
                        text = name,
                        count = followed.count { it.folder == name }
                    )
                }
            }
            DropdownMenuGroup(index = 1, count = groups) {
                listOf(LIKED, ARCHIVED).forEach { name ->
                    SelectableDropdownMenuItem(selected = state.folder == name, onClick = { showFeed(name) }, text = name)
                }
            }
            if (special == null) {
                HideReadGroup(checked = hideRead, onCheckedChange = { viewModel.setHideRead(feedKey, it) })
            }
        }
    }
    // The capsule's navigation icon: the screen keeps its heading for TalkBack, this wrapper is a heading named "Home", and
    // the switch inside it stays its own node, a button that says the feed and whether its menu is open.
    val feedSwitch: @Composable () -> Unit = {
        Box(Modifier.semantics { heading(); contentDescription = "Home" }) {
            Box {
                FolderSwitch(
                    icon = LinkedOutIcons.Folder,
                    trailingIcon = LinkedOutIcons.ExpandMore,
                    label = state.folder ?: "All",
                    expanded = feedsOpen,
                    onClick = { feedsOpen = true }
                )
                feedMenu()
            }
        }
    }
    // The alert pops in and out (scale and fade) as the failures come and go, the room it takes opening and closing with it
    // so the capsule's hint does not jump (the draft's expandHorizontally and shrinkHorizontally).
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/timeline/TimelineScreen.kt#TimelineScreen
    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedVisibilitySamples.kt#AnimatedVisibilityWithBooleanVisibleParamNoReceiver
    // not ported: the sample's Box, its fixed size, background and the toggle button around the visible flag
    // not ported: AnimatedVisibilityWithBooleanVisibleParamNoReceiver (the sample's function; its AnimatedVisibility is used here, inline)
    // not ported: TimelineScreen (the screen is this file's own, only the alert and the list's animated items are taken)
    val motion = MaterialTheme.motionScheme
    val alert: @Composable () -> Unit = {
        AnimatedVisibility(
            visible = somethingWrong,
            // The fade on the theme's default effects spring, the scale and the room on its default spatial spring (Suite U19).
            // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
            // The scale at Menu.kt's ClosedScaleTarget:
            // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Menu.kt#DropdownMenuContent
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.8f) +
                expandHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                scaleOut(MaterialTheme.motionScheme.defaultSpatialSpec(), targetScale = 0.8f) +
                shrinkHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec())
        ) {
            BannerAction(
                icon = LinkedOutIcons.Warning,
                label = "What went wrong",
                onClick = { showFailures = true },
                container = MaterialTheme.colorScheme.errorContainer,
                tint = MaterialTheme.colorScheme.error
            )
        }
    }

    // One glass capsule, nothing under it: the folder switch, "Search" (hidden while nobody is followed: an
    // empty input field, as the draft draws it), the alert on a failure only. MTGA keeps its feed pill (All) in the same
    // case: the feed switcher stays at the top even when empty.
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/timeline/TimelineScreen.kt#TimelineScreen
    // not ported: TimelineScreen (the screen is this file's own, only the banner's empty branch is changed)
    // not ported: feedPill and its banner probe (LinkedOut uses the capsule of point 23)
    val banner: @Composable () -> Unit = {
        Box(Modifier.padding(horizontal = PageGutter, vertical = 8.dp)) {
            AppBarWithSearch(
                inputField = {
                    if (state.followedCount > 0) {
                        // "Search saved posts" was cut at 200 % text. TalkBack still reads it, as one button.
                        Box(
                            Modifier.clearAndSetSemantics {
                                contentDescription = "Search saved posts"
                                role = Role.Button
                                onClick { onOpenSearch(); true }
                            }
                        ) {
                            SearchCapsuleHint(LinkedOutIcons.Search, listOf("Search"), onOpenSearch)
                        }
                    }
                },
                navigationIcon = feedSwitch,
                actions = { alert() }
            )
        }
    }

    val pull = rememberPullToRefreshState()
    // In glass, the list is recorded as it scrolls, for the controls that
    // float over it (the refresh disc and the back to top button)
    // to bend it.
    val look = LocalGlass.current
    val listBackdrop = rememberGlassBackdrop()
    when {
        special == null && state.followedCount == 0 -> Column(
            Modifier.fillMaxSize().padding(start = LocalReadableInset.current, end = LocalReadableInset.current, top = statusBarTop())
        ) {
            banner()
            // The weight gives it the rest of the screen, so it sits in the
            // middle of what is left under the banner rather than against it.
            EmptyState(
                title = "Nothing followed yet",
                message = "Follow profiles in Accounts",
                actionLabel = "Open Accounts",
                onAction = onOpenAccounts,
                modifier = Modifier.weight(1f)
            )
        }

        // Pull works here too. Before 1.3.2 this screen was a dead end: a
        // failed refresh at launch left Home stuck until a restart.
        unfiltered.isEmpty && state.errors.isNotEmpty() -> PullToRefreshBox(
            isRefreshing = state.loading,
            onRefresh = {
                askedRefresh()
                viewModel.refresh()
            },
            modifier = Modifier.fillMaxSize(),
            state = pull,
            // Under the status bar, where the list starts, not behind it.
            indicator = {
                PullIndicator(
                    state = pull,
                    isRefreshing = state.loading,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = statusBarTop())
                )
            }
        ) {
            // A list, because the pull gesture needs something scrollable.
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = LocalReadableInset.current,
                    end = LocalReadableInset.current,
                    top = statusBarTop(),
                    bottom = LocalDockPadding.current
                )
            ) {
                item(key = "banner") { banner() }
                item(key = "nothing") {
                    NothingLoaded(
                        errors = state.errors.values,
                        onRetry = { viewModel.refresh() },
                        // Centred in what is left under the banner.
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                        modifier = Modifier.fillParentMaxHeight(0.7f).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                    )
                }
            }
        }

        else -> CompositionLocalProvider(LocalGlassBackdrop provides listBackdrop.takeIf { look != null }) { PullToRefreshBox(
            isRefreshing = state.loading,
            onRefresh = {
                askedRefresh()
                viewModel.refresh()
            },
            modifier = Modifier.fillMaxSize(),
            state = pull,
            // Under the status bar, where the list starts, not behind it.
            indicator = {
                PullIndicator(
                    state = pull,
                    isRefreshing = state.loading,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = statusBarTop())
                )
            }
        ) {
            // Prefetch a page before the reader actually hits the bottom,
            // so scrolling stays continuous instead of stalling.
            val shouldLoadMore by remember {
                derivedStateOf {
                    val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    last >= listState.layoutInfo.totalItemsCount - LOAD_MORE_THRESHOLD
                }
            }
            LaunchedEffect(shouldLoadMore, state.canLoadMore, state.pagingFailed) {
                if (shouldLoadMore) viewModel.loadMore()
            }

            val inline = rememberInlineTarget(
                listState = listState,
                posts = state.posts,
                keyOf = { feedItemKey(state.folder.orEmpty(), it.id) },
                paused = viewing != null,
                // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen
                keySpace = state.folder
            )
            CompositionLocalProvider(LocalInlinePlaying provides inline) {
                LazyColumn(
                    state = listState,
                    // Full width with the rows pushed in, so the margins of a
                    // tablet scroll too. See ReadableScroll.
                    // The list starts under the status bar and scrolls beneath it.
                    contentPadding = PaddingValues(
                        start = LocalReadableInset.current,
                        end = LocalReadableInset.current,
                        top = statusBarTop(),
                        bottom = LocalDockPadding.current
                    ),
                    modifier = Modifier.fillMaxSize().then(if (look != null) Modifier.glassSource(listBackdrop, look) else Modifier)
                ) {
                    item(key = "banner") { banner() }

                    // Each view says its own state, one title and at most one instruction (requests.md point 58): the button
                    // only where it leads somewhere (Open Folders, for a folder with no profile).
                    // https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen
                    // (its folder-empty item, here one per view; Frontr's local commit 612ceac)
                    // not ported: alert (the banner's own, unchanged here)
                    // not ported: showFeed (the menu's rows pick a feed)
                    // not ported: TimelineScreen (the screen is this file's own, only the empty item is taken)
                    if (unfiltered.posts.isEmpty() && !state.loading) {
                        item(key = "folder-empty") {
                            val name = state.folder
                            val none = when {
                                name == LIKED -> Triple("No liked posts", "Hold a post, then Like", false)
                                name == ARCHIVED -> Triple("No archived posts", "Hold a post, then Archive", false)
                                name == null -> Triple("No posts yet", "Pull down to refresh", false)
                                followed.none { it.folder == name } -> Triple("Nothing in $name", "File profiles here", true)
                                else -> Triple("No posts in $name", "Pull down to refresh", false)
                            }
                            EmptyState(
                                title = none.first,
                                message = none.second,
                                actionLabel = if (none.third) "Open Folders" else null,
                                onAction = if (none.third) onOpenFolders else null,
                                // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                                modifier = Modifier.fillParentMaxHeight(0.7f).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                            )
                        }
                    }

                    if (allRead) {
                        item(key = "allRead") {
                            AllReadState(
                                onShowRead = { viewModel.setHideRead(feedKey, false) },
                                // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                                modifier = Modifier.fillParentMaxHeight(0.7f).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                            )
                        }
                    }

                    items(state.posts, key = { feedItemKey(state.folder.orEmpty(), it.id) }) { post ->
                        // A post holding a muted word is one folded row until Show, as Bluesky's PostHider swaps a post
                        // for its cause and a button (https://raw.githubusercontent.com/bluesky-social/social-app/main/src/components/moderation/PostHider.tsx#PostHider).
                        // not ported: PostHider's blur, label and appeal paths (only the muted word cause exists here)
                        val mutedWord = remember(post, mutedWords) {
                            mutedWordIn(
                                mutedWords,
                                listOfNotNull(
                                    post.text, post.quoted?.text, post.quoted?.handle, post.quoted?.name,
                                    post.card?.title, post.card?.description, post.document?.title
                                ) + post.links + listOf(post.authorHandle, post.authorName)
                            )
                        }
                        if (mutedWord != null && post.id !in revealed) {
                            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                            Box(Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())) { FoldedPost(mutedWord, onShow = { revealed = revealed + post.id }) }
                            return@items
                        }
                        PostCard(
                            post = post,
                            onClick = { onOpenPost(post) },
                            onOpenLink = { uriHandler.openUri(it) },
                            onDownload = { downloader.download(it, post.authorHandle, post.permalink) },
                            showStats = settings.showCounts,
                            unread = read.isUnread(post.id),
                            // A read post's text dimmed (point 71), in Home, the folders, Liked and Archived; unknown
                            // until the file is read.
                            read = read.ready && post.id in read.ids,
                            onOpenProfile = onOpenProfile,
                            onOpenMedia = { index -> viewing = post to index },
                            // Posts arrive and merge while the list is on screen. Animating placement means a card
                            // slides into its row instead of teleporting (MTGA's TimelineScreen).
                            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                            modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                        )
                    }

                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                    item(key = "footer") {
                        TimelineFooter(
                            state = state,
                            onLoadMore = { viewModel.loadMore(manual = true) },
                            modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                        )
                    }
                }
            }

            // The way back to the top shows only once it is a real chore, placed as FeedScreen places its own.
            // Unread posts above the first visible one are counted on the button, which shows whenever there are some.
            val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
            val above = unreadAbove(listState, postIds, 1) { read.isUnread(it) }
            ScrollUpButton(
                visible = scrolled || above > 0,
                icon = LinkedOutIcons.ArrowUp,
                // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyListState.kt#animateScrollToItem
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/FloatingActionButton.kt#animateFloatingActionButton
                alignment = Alignment.BottomCenter,
                // Centred above the dock, in either thumb's reach (points 61 and 80),
                // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#TimelineScreen
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = LocalDockPadding.current + 16.dp),
                text = if (above > 0) pluralStringResource(R.plurals.new_above, above, above) else null,
                label = if (above > 0) pluralStringResource(R.plurals.new_above_label, above, above) else "Back to the top"
            )
        } }
    }
}

private enum class FooterKind { Loading, Failed, More, End }

// The footer's states (mark, failure, button, text) cross through nothing, as the draft shows (MTGA's footer Crossfade, here
// the fade through of the other swaps): animateContentSize is the one animator of the height, so AnimatedContent's own size
// change snaps. The footer is an item of the list: LazyItemScope.animateItem places it.
// https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/timeline/TimelineScreen.kt#TimelineScreen
// https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedContentSamples.kt#SimpleAnimatedContentSample
// not ported: TimelineScreen (the screen is this file's own, only the footer's states are taken)
// not ported: simpleAnimatedContentSample (the sample's function; its AnimatedContent is used here, inline)
// not ported: foo, bar, baz (the sample's own demo functions)
@Composable
internal fun TimelineFooter(state: TimelineUiState, onLoadMore: () -> Unit, modifier: Modifier = Modifier) {
    // The fades read the theme's expressive effects springs (Suite U19, 2026-12-03), as Frontr's TimelineFooter.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
    val motionScheme = MaterialTheme.motionScheme
    val kind = when {
        state.loadingMore -> FooterKind.Loading
        state.pagingFailed -> FooterKind.Failed
        state.canLoadMore -> FooterKind.More
        else -> FooterKind.End
    }
    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/src/commonMain/kotlin/androidx/compose/animation/AnimationModifier.kt#animateContentSize
    Box(
        modifier = modifier.fillMaxWidth().animateContentSize(motionScheme.defaultSpatialSpec()),
        contentAlignment = Alignment.Center
    ) {
        // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
        AnimatedContent(
            targetState = kind,
            transitionSpec = {
                (fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec()))
                    .using(SizeTransform(clip = false) { _, _ -> snap() })
            },
            label = "timelineFooter"
        ) { shown ->
            when (shown) {
                // The end of a list says nothing and takes no room; the three other states share one height (a mark, a
                // failure with its button, the button), so the list does not jump between them (Frontr's TimelineFooter).
                FooterKind.End -> Spacer(Modifier.height(0.dp))
                else -> Box(Modifier.fillMaxWidth().heightIn(min = FOOTER_HEIGHT).padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                    when (shown) {
                        FooterKind.Loading -> LoadingMark(size = 28.dp)
                        FooterKind.Failed -> Column(
                            Modifier.padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Older posts did not load",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            BoldButton(onClick = onLoadMore) { Text("Try again") }
                        }
                        else -> BoldButton(onClick = onLoadMore) { Text("Load older posts") }
                    }
                }
            }
        }
    }
}

private const val LOAD_MORE_THRESHOLD = 5

/** The footer's one height while it shows something: the failure with its button is the tallest. */
private val FOOTER_HEIGHT = 112.dp

// The menu's third group, below Liked and Archived: one checkable row (GlassMenu.kt's CheckableDropdownMenuItem).
// https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/timeline/TimelineScreen.kt#TimelineScreen
// not ported: TimelineScreen (the screen is this file's own, only the third group is added)
// not ported: showFeed (the menu's other rows pick a feed; this row toggles the filter)
@Composable
internal fun HideReadGroup(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    DropdownMenuGroup(index = 2, count = 3) {
        CheckableDropdownMenuItem(checked = checked, onCheckedChange = onCheckedChange, text = "Hide read")
    }
}

// The empty state when the filter leaves nothing and the feed has posts: the screen's own EmptyState, shown as a row of the list.
// not ported: showFeed (the menu's rows pick a feed)
@Composable
internal fun AllReadState(onShowRead: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState(
        title = "All read",
        message = "Pull down for new posts",
        actionLabel = "Show read",
        onAction = onShowRead,
        modifier = modifier
    )
}

// Home with nothing loaded: the headline most errors share, as the failure dialog names it, and Try again.
// https://raw.githubusercontent.com/213YaZ786/Frontr/main/app/src/main/java/com/frontr/app/feature/timeline/TimelineScreen.kt#EmptyState
@Composable
internal fun NothingLoaded(errors: Collection<AppError>, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    EmptyState(
        title = "Nothing could be loaded",
        message = errors.groupingBy { it.present().headline }.eachCount().maxByOrNull { it.value }?.key.orEmpty(),
        actionLabel = "Try again",
        onAction = onRetry,
        modifier = modifier
    )
}

@Composable
private fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    // A zone centred in the space, like every empty screen, so an empty
    // Home still carries the wallpaper's colour.
    EmptyZone(
        title = title,
        message = message,
        actionLabel = actionLabel,
        onAction = onAction,
        modifier = modifier
    )
}

private const val LIKED = "Liked"
private const val ARCHIVED = "Archived"
