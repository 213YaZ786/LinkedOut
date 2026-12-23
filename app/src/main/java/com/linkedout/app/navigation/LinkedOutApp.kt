package com.linkedout.app.navigation

import com.linkedout.app.BuildConfig
import com.linkedout.app.ui.component.UpdatePrompt
import com.linkedout.app.ui.glass.LocalGlassBackdrop
import com.linkedout.app.ui.glass.glassSource
import com.linkedout.app.ui.glass.rememberGlassBackdrop
import androidx.compose.ui.graphics.Color
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.glass.glassGround
import androidx.compose.foundation.layout.navigationBarsPadding
import com.linkedout.app.ui.component.navigationBarBottom
import com.linkedout.app.core.model.JobCard
import com.linkedout.app.feature.jobs.JobDetailScreen
import com.linkedout.app.feature.jobs.JobsScreen
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.linkedout.app.ui.component.LocalNavAnimatedScope
import com.linkedout.app.ui.component.LocalSharedTransitionScope
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import com.linkedout.app.core.link.LinkSheet
import com.linkedout.app.core.link.RedirectResolver
import com.linkedout.app.core.link.SafeUriHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.linkedout.app.core.media.LocalOfflineMedia
import com.linkedout.app.core.media.OfflineMedia
import androidx.navigation.NavHostController
import com.linkedout.app.core.link.LinkRouter
import com.linkedout.app.core.link.LinkedInLink
import com.linkedout.app.core.model.AccountKind
import org.koin.compose.koinInject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.linkedout.app.core.model.Post
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.feature.welcome.WelcomeScreen
import com.linkedout.app.data.settings.StartTab
import com.linkedout.app.core.model.PostKind
import com.linkedout.app.feature.accounts.AccountsScreen
import com.linkedout.app.feature.accounts.FoldersScreen
import com.linkedout.app.feature.connection.ConnectionScreen
import com.linkedout.app.feature.debug.DebugLogScreen
import com.linkedout.app.feature.feed.FeedScreen
import com.linkedout.app.feature.post.PostDetailScreen
import com.linkedout.app.feature.search.SearchScreen
import com.linkedout.app.feature.settings.SettingsScreen
import com.linkedout.app.feature.storage.SavedMediaScreen
import com.linkedout.app.feature.timeline.TimelineScreen
import com.linkedout.app.ui.component.DockClearance
import com.linkedout.app.ui.component.DockItem
import com.linkedout.app.ui.component.FloatingDock
import com.linkedout.app.ui.component.LocalDockPadding
import androidx.compose.animation.EnterExitState
import com.linkedout.app.ui.component.LocalInlinePlaybackAllowed
import com.linkedout.app.ui.component.SideDockClearance
import com.linkedout.app.ui.component.StartRevealOverlay
import com.linkedout.app.ui.component.StartRevealState
import com.linkedout.app.ui.component.startRevealHole
import com.linkedout.app.ui.component.rememberHaptics
import kotlinx.coroutines.launch

@Composable
fun LinkedOutApp() {
    val navController = rememberNavController()
    val links: LinkRouter = koinInject()
    val pending by links.pending.collectAsState()
    val platformUris = LocalUriHandler.current

    // Re-read on every return to the app, because DownloadManager finishes in
    // its own time: files queued during the last visit are on disk now, and
    // files the reader deleted from a file manager are not.
    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/navigation/MtgaApp.kt#MtgaApp
    val offlineMedia: OfflineMedia = koinInject()
    val appScope = rememberCoroutineScope()
    LifecycleResumeEffect(offlineMedia) {
        appScope.launch { offlineMedia.refresh() }
        onPauseOrDispose { }
    }

    fun show(link: LinkedInLink) {
        when (link) {
            is LinkedInLink.Profile -> navController.open(Routes.feed(link.handle))
            // A company is followed and read exactly like a person. Its posts
            // come off the same kind of page, so it lands on the same screen.
            is LinkedInLink.Company -> navController.open(
                Routes.feed(link.slug, AccountKind.ofSegment(link.segment))
            )
            is LinkedInLink.Post -> navController.open(Routes.post(link.id, link.handle.orEmpty()))
        }
    }

    // Links from other apps, dropped off by the activity.
    LaunchedEffect(pending) {
        pending?.let {
            show(it)
            links.consume()
        }
    }

    // Every tap on a link inside the app goes through here. LinkedIn profiles,
    // companies and posts open in LinkedOut, including country subdomains and
    // lnkd.in short links. Web links go to the browser, anything else stays
    // text (SafeLinks).
    val context = LocalContext.current
    // A web link asks first: the link sheet shows where it goes, and its Open comes back out through openOut.
    var asked by remember { mutableStateOf<String?>(null) }
    val uris = remember(platformUris) {
        SafeUriHandler(
            platform = platformUris,
            inApp = { uri -> links.parse(uri)?.also { show(it) } != null },
            onRefused = { Toast.makeText(context, "Link not opened", Toast.LENGTH_SHORT).show() },
            intermediary = { asked = it }
        )
    }
    val resolver: RedirectResolver = koinInject()
    asked?.let { url ->
        LinkSheet(url = url, onDismiss = { asked = null }, onOpen = uris::openOut, expand = resolver::expand)
    }

    CompositionLocalProvider(
        LocalUriHandler provides uris,
        // Every screen that shows media can now ask for the saved copy.
        LocalOfflineMedia provides offlineMedia
    ) {
        LinkedOutNavHost(navController)
    }
}

/**
 * One screen per tap.
 *
 * A tap while the previous one is still arriving used to push the same screen
 * again, and two copies of a post need two taps of back to leave. The screen
 * being left is also still on top of the stack during its own animation, so
 * the second copy looked like a back gesture that had not worked.
 *
 * The entry only reaches RESUMED once it has arrived, which is exactly the
 * moment another navigation becomes a deliberate one rather than a stutter.
 */
private fun NavHostController.open(route: String) {
    val entry = currentBackStackEntry
    if (entry != null && !entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
    // The guard above only covers the arrival. Once the screen had settled,
    // tapping the same name again pushed a second identical copy, and leaving
    // then took one back gesture per copy, which reads as a back that is not
    // responding. A name that will not load is exactly where people tap twice.
    if (currentPath() == route.substringBefore('?')) return
    navigate(route)
}

/**
 * The address of the screen on top, its pattern filled in with the values it
 * was opened with, so it can be compared with one about to be opened.
 *
 * Only the path is compared. "feed/{handle}" filled in is what makes two taps
 * on the same name the same screen, while the query part carries hints, the
 * account kind or which cache to look in, and two of those are still one
 * screen. Rebuilt from the live back stack rather than from a list kept here,
 * because a system back gesture never passes through this file and any list
 * of our own would drift out of step with the real stack.
 */
private fun NavHostController.currentPath(): String? {
    val entry = currentBackStackEntry ?: return null
    val pattern = entry.destination.route?.substringBefore('?') ?: return null
    val arguments = entry.arguments
    return pattern.split('/').joinToString("/") { segment ->
        if (segment.startsWith("{") && segment.endsWith("}")) {
            arguments?.getString(segment.removeSurrounding("{", "}")).orEmpty()
        } else {
            segment
        }
    }
}

/**
 * One step back per tap, for the same reason as [open]. Two quick taps on the
 * arrow used to leave two screens, which from the reader's side is a back that
 * skipped one.
 */
private fun NavHostController.back() {
    val entry = currentBackStackEntry ?: return
    if (!entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
    popBackStack()
}


/**
 * How a screen arrives and leaves.
 *
 * The library's own default is a 700 ms cross fade, which is most of a second
 * of the old screen still being there after a back gesture, and reads as a
 * stuck app rather than as an animation. These are the theme's springs: a
 * scale from 0.94 with the fade, and the popped screen scales back down, as
 * the platform's back does.
 */

// The Scaffold's padding is unused on purpose: the pages draw under the bars and read the insets themselves (point 70).
// https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3-lint/src/main/java/androidx/compose/material3/lint/ScaffoldPaddingDetector.kt#ScaffoldPaddingDetector
@Suppress("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
private fun LinkedOutNavHost(navController: NavHostController) {
    // Transparent: the page's ground, with its ambient light when glass is
    // on, is painted once under the whole app, see MainActivity. The content colour is the page's text colour: a
    // transparent container gives none, so a text with no colour of its own fell to black by night, as FrontrNavHost
    // gives it.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/navigation/FrontrApp.kt#FrontrNavHost
    Scaffold(containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) { _ ->
        // Owns the shared elements. A post's avatar flies from its card to the opened post instead of one fading out
        // while the other fades in. Only destinations that show posts hand their animated scope down.
        // The pages' scale reads the theme's default spatial spring, their fades its default effects spring
        // (Suite U19, 2026-12-03), as FrontrApp's NavHost.
        // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
        // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/navigation/FrontrApp.kt#FrontrNavHost
        val motionScheme = MaterialTheme.motionScheme
        SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
        NavHost(
            navController = navController,
            startDestination = Routes.MAIN,
            modifier = Modifier.fillMaxSize(),
            // Opening scales up from slightly small, going back scales down: the shape of the platform's back, so a
            // screen dismissed by the gesture keeps moving the way it started. The scale is MaterialFadeThrough's start scale:
            // https://raw.githubusercontent.com/material-components/material-components-android/master/lib/java/com/google/android/material/transition/MaterialFadeThrough.java#MaterialFadeThrough
            enterTransition = {
                scaleIn(initialScale = 0.92f, animationSpec = motionScheme.defaultSpatialSpec()) +
                    fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
            },
            exitTransition = { fadeOut(animationSpec = motionScheme.defaultEffectsSpec()) },
            popEnterTransition = { fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) },
            popExitTransition = {
                scaleOut(targetScale = 0.92f, animationSpec = motionScheme.defaultSpatialSpec()) +
                    fadeOut(animationSpec = motionScheme.defaultEffectsSpec())
            }
        ) {
            composable(Routes.MAIN) {
                // True only when this screen is fully arrived and nothing is
                // animating over it. It is what stops the inline video from
                // going on playing under a screen that is sliding, and a
                // back gesture is seeked frame by frame under the thumb: a
                // video surface being composited inside a layer that moves
                // every frame is the most expensive thing this app can do,
                // and it is what made the dragged back feel heavy while the
                // arrow, which animates on its own, did not.
                val settled = transition.currentState == transition.targetState &&
                    transition.targetState == EnterExitState.Visible
                CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                MainTabs(
                    settled = settled,
                    onOpenDebugLog = { navController.open(Routes.DEBUG_LOG) },
                    onOpenConnection = { navController.open(Routes.CONNECTION) },
                    onOpenSavedMedia = { navController.open(Routes.SAVED_MEDIA) },
                    onOpenFeed = { handle, kind -> navController.open(Routes.feed(handle, kind)) },
                    onOpenFolders = { navController.open(Routes.FOLDERS) },
                    onOpenJob = { job -> navController.open(Routes.job(job.id)) },
                    onOpenPost = { post -> navController.open(Routes.post(post.id, post.cacheOwner())) },
                    onOpenSearch = { navController.open(Routes.SEARCH) }
                )
                }
            }
            composable(Routes.SEARCH) {
                CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                ReadableScroll {
                    SearchScreen(
                        onBack = { navController.back() },
                        onOpenPost = { post -> navController.open(Routes.post(post.id, post.cacheOwner())) },
                        onOpenProfile = { handle, kind -> navController.open(Routes.feed(handle, kind)) }
                    )
                }
                }
            }
            composable(Routes.DEBUG_LOG) {
                ReadableScroll {
                    DebugLogScreen(onBack = { navController.back() })
                }
            }
            composable(Routes.CONNECTION) {
                ReadableScroll {
                    ConnectionScreen(onBack = { navController.back() })
                }
            }
            composable(Routes.SAVED_MEDIA) {
                ReadableScroll {
                    SavedMediaScreen(
                        onBack = { navController.back() },
                        onOpenPost = { id, handle -> navController.open(Routes.post(id, handle)) }
                    )
                }
            }
            composable(
                route = Routes.JOB_PATTERN,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                ReadableScroll {
                    JobDetailScreen(
                        id = entry.arguments?.getString("id").orEmpty(),
                        onBack = { navController.back() },
                        onOpenCompany = { handle, kind -> navController.open(Routes.feed(handle, kind)) }
                    )
                }
            }
            composable(Routes.FOLDERS) {
                ReadableScroll {
                    FoldersScreen(onBack = { navController.back() })
                }
            }
            composable(
                route = Routes.FEED_PATTERN,
                arguments = listOf(
                    navArgument("handle") { type = NavType.StringType },
                    navArgument("kind") {
                        type = NavType.StringType
                        defaultValue = AccountKind.PERSON.name
                    }
                )
            ) { entry ->
                CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                ReadableScroll {
                    FeedScreen(
                        handle = entry.arguments?.getString("handle").orEmpty(),
                        kind = runCatching {
                            AccountKind.valueOf(entry.arguments?.getString("kind").orEmpty())
                        }.getOrDefault(AccountKind.PERSON),
                        onBack = { navController.back() },
                        onOpenPost = { post ->
                            navController.open(Routes.post(post.id, entry.arguments?.getString("handle").orEmpty()))
                        },
                        onOpenProfile = { handle, kind -> navController.open(Routes.feed(handle, kind)) }
                    )
                }
                }
            }
            composable(
                route = Routes.POST_PATTERN,
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType },
                    navArgument("from") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                ReadableScroll {
                    PostDetailScreen(
                        id = entry.arguments?.getString("id").orEmpty(),
                        from = entry.arguments?.getString("from"),
                        onBack = { navController.back() },
                        onOpenProfile = { handle, kind -> navController.open(Routes.feed(handle, kind)) },
                        onOpenPost = { post -> navController.open(Routes.post(post.id, post.authorHandle)) }
                    )
                }
                }
            }
        }
        }
        }
        // After the NavHost, so it takes the back gesture before the
        // NavHost's predictive pop can.
        PlainBack(navController)
    }
}

/**
 * The account whose cache file holds this post. A post someone passed on or
 * reacted to is stored with that someone, everything else with its author.
 */
private fun Post.cacheOwner(): String =
    if (kind == PostKind.REPOST || kind == PostKind.REACTION) {
        relatedHandle ?: authorHandle
    } else {
        authorHandle
    }

/**
 * The three tabs side by side in one pager. On a phone a swipe moves between
 * them, with the floating dock on top. From 600 dp wide, a tablet, a foldable
 * or a phone on its side, the same dock stands upright on the left edge,
 * vertically centred, and the content is centred at a readable width. Back from Accounts or Settings
 * returns to Home before leaving the app, which is what people expect from tabs.
 */
@Composable
private fun MainTabs(
    settled: Boolean,
    onOpenDebugLog: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenSavedMedia: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenJob: (JobCard) -> Unit,
    onOpenFeed: (String, AccountKind) -> Unit,
    onOpenPost: (Post) -> Unit,
    onOpenSearch: () -> Unit
) {
    val tabs = TopDestination.entries
    val store: SettingsStore = koinInject()
    // Read once: the start tab only matters when the app opens. After that
    // the pager state is saved, and coming back from a post keeps the tab.
    val initialPage = remember {
        val settings = store.current
        when (settings.startTab) {
            StartTab.HOME -> TopDestination.TIMELINE.ordinal
            StartTab.ACCOUNTS -> TopDestination.ACCOUNTS.ordinal
            StartTab.LAST -> settings.lastTab.coerceIn(0, tabs.size - 1)
        }
    }
    // Outside the width check, so turning a tablet or unfolding a phone keeps
    // the current tab and every scroll position.
    val pager = rememberPagerState(initialPage = initialPage, pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    // The guide opens by itself only for someone who follows nobody yet and
    // never closed it. Saveable, so turning the device keeps it open.
    val accounts: AccountStore = koinInject()
    var showWelcome by rememberSaveable {
        mutableStateOf(!store.current.welcomeSeen && accounts.accounts.value.isEmpty())
    }

    // Once when the app opens, never over the guide; debug builds are a
    // different app and skip it.
    val updates by store.settings.collectAsState()
    if (!showWelcome && !BuildConfig.DEBUG) UpdatePrompt(updates.updates, BuildConfig.VERSION_NAME, busy = { com.linkedout.app.ui.component.SafePlayer.anyPlaying() }) // a film is not cut by the update (update kit's busy check)

    // Remembered on every settled switch, so choosing "Last tab" later in
    // Settings already knows where the reader was.
    LaunchedEffect(pager.settledPage) {
        val page = pager.settledPage
        if (store.current.lastTab != page) store.update { it.copy(lastTab = page) }
    }

    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/navigation/MtgaApp.kt#MainTabs
    val haptics = rememberHaptics()
    // One count per tab, raised by a tap on that tab while it is shown (go, below).
    val scrollToTop = remember { tabs.map { mutableIntStateOf(0) } }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = WidthClass.of(maxWidth).usesSideDock

        // A tap on the tab already shown brings its list to the top (point 70), as Jerboa's onInnerSelectTab
        // (AGPL-3.0, this part stays under it): `if (currentRoute == tab.name && tab == NavTab.Home)
        // lazyListState.animateScrollToItem(0)`; here every tab with a list (Home, Accounts) is told by a count it
        // watches, the dock (the kit's) reporting every tap through onSelect, the shown one included. Taken as
        // Frontr's MainTabs does it, one tree for both widths:
        // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/navigation/FrontrApp.kt#MainTabs
        // https://github.com/LemmyNet/jerboa/blob/main/app/src/main/java/com/jerboa/ui/components/home/BottomNavScreen.kt#BottomNavScreen
        // not ported: BottomNavScreen's drawer, snackbar, login check (onSelectTab, needsLogin) and NavHost (LinkedOut's
        // tabs are a pager, read without an account); MainTabs' other pieces were LinkedOut's already (pager, guide,
        // dock, the reveal), Frontr's back that shrinks the tabs is not taken (predictive back stays off).
        fun go(index: Int) {
            if (index == pager.currentPage && pager.currentPageOffsetFraction == 0f) {
                scrollToTop[index].intValue++
                return
            }
            // Firm: moving to another tab is taking the whole screen somewhere
            // else, not pressing a button on the one you are reading.
            if (index != pager.currentPage) haptics.firm()
            scope.launch {
                // On the side, tabs switch in place, like a navigation rail.
                // At the bottom they slide, because there pages are also swiped.
                // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/pager/PagerState.kt#animateScrollToPage
                if (side) pager.scrollToPage(index) else pager.animateScrollToPage(index)
            }
        }

        // Predictive, not plain. A plain BackHandler sitting above the
        // navigation host answers the gesture without ever telling the system
        // how far it has come, and a gesture with no progress is a gesture
        // that animates nothing until it ends.
        PredictiveBackHandler(enabled = pager.currentPage != 0) { progress ->
            try {
                progress.collect { }
                go(0)
            } catch (cancelled: CancellationException) {
                // The thumb came back. Nothing to undo, nothing to report.
            }
        }

        // The guide stays drawn while the app opens from the Start button outward. Not saved: a turn of the screen ends it.
        // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/navigation/MtgaApp.kt#MainTabs
        val startReveal = remember { StartRevealState() }
        var revealing by remember { mutableStateOf(false) }
        LaunchedEffect(revealing) {
            if (revealing) startReveal.startRipple { revealing = false }
        }

        // [origin] is the Start button's centre, null when the guide closes any other way (back).
        fun closeWelcome(openAccounts: Boolean, origin: Offset? = null) {
            showWelcome = false
            if (!store.current.welcomeSeen) store.update { it.copy(welcomeSeen = true) }
            if (openAccounts) go(TopDestination.ACCOUNTS.ordinal)
            if (origin != null && origin != Offset.Unspecified) {
                startReveal.origin = origin
                startReveal.currentPlayTime = 0f
                revealing = true
            }
        }
        // Declared after the tab one, so back closes the guide first.
        PredictiveBackHandler(enabled = showWelcome) { progress ->
            try {
                progress.collect { }
                closeWelcome(openAccounts = false)
            } catch (cancelled: CancellationException) {
                // The thumb came back.
            }
        }

        val pages: @Composable (Modifier) -> Unit = { modifier ->
            HorizontalPager(
                state = pager,
                // All three stay alive, so switching tabs never reloads or
                // loses the scroll position.
                beyondViewportPageCount = tabs.size - 1,
                // With the side dock a sideways swipe would only fight
                // horizontal gestures in the wide content.
                userScrollEnabled = !side,
                modifier = modifier
            ) { page ->
                // Videos in a list play only while that list is the tab in
                // sight. The pager keeps the others alive next to it.
                val inSight = pager.settledPage == page && !showWelcome && settled
                CompositionLocalProvider(LocalInlinePlaybackAllowed provides inSight) {
                ReadableScroll {
                    when (tabs[page]) {
                        TopDestination.TIMELINE -> TimelineScreen(
                            onOpenAccounts = { go(TopDestination.ACCOUNTS.ordinal) },
                            onOpenPost = onOpenPost,
                            onOpenSearch = onOpenSearch,
                            onOpenFolders = onOpenFolders,
                            onOpenProfile = onOpenFeed,
                            scrollToTop = scrollToTop[page].intValue
                        )
                        TopDestination.ACCOUNTS -> AccountsScreen(
                            onOpenFeed = onOpenFeed,
                            onOpenFolders = onOpenFolders,
                            scrollToTop = scrollToTop[page].intValue
                        )
                        TopDestination.JOBS -> JobsScreen(onOpenJob = onOpenJob)
                        TopDestination.SETTINGS -> SettingsScreen(
                            onOpenDebugLog = onOpenDebugLog,
                            onOpenSavedMedia = onOpenSavedMedia,
                            onOpenWelcome = { showWelcome = true },
                            onOpenConnection = onOpenConnection
                        )
                    }
                }
                }
            }
        }

        // The screens draw under the navigation bar, so what sits at the
        // bottom of them clears it on top of the dock.
        val navigationBar = navigationBarBottom()
        // In glass, the tabs are recorded as they are drawn, for the dock
        // floating over them to bend them. Only the dock is given them: a
        // screen's own floating controls use their screen's backdrop.
        val look = LocalGlass.current
        val tabsBackdrop = rememberGlassBackdrop()
        val tabsSource = if (look != null) Modifier.glassSource(tabsBackdrop, look) else Modifier
        val dockBackdrop = tabsBackdrop.takeIf { look != null }
        // One Box and one call of pages on both widths, only their modifiers
        // and the dock's side change: a composable's identity is its place in
        // the composition, so a second branch for the wide window threw the
        // tabs away on a turn of the screen, with the media viewer a post had
        // open (https://developer.android.com/develop/ui/compose/lifecycle).
        // Where the margins around the 720 dp column are wide enough, the
        // pill sits in the left one and the column stays centred on the
        // screen. In a narrower window the content moves right to clear it.
        val clearsPill = maxWidth - ReadableWidth >= SideDockClearance * 2
        Box(Modifier.fillMaxSize()) {
            // On the side there is no dock at the bottom, only the navigation bar to clear.
            CompositionLocalProvider(LocalDockPadding provides if (side) navigationBar else DockClearance + navigationBar) {
                pages(
                    Modifier
                        .fillMaxSize()
                        .then(tabsSource)
                        .padding(start = if (side && !clearsPill) SideDockClearance else 0.dp)
                )
            }

            CompositionLocalProvider(LocalGlassBackdrop provides dockBackdrop) {
                FloatingDock(
                    items = tabs.map { DockItem(it.icon, it.label) },
                    position = pager.currentPage + pager.currentPageOffsetFraction,
                    onSelect = ::go,
                    vertical = side,
                    modifier = if (side) {
                        Modifier.align(Alignment.CenterStart).padding(start = 16.dp)
                    } else {
                        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp)
                    }
                )
            }
        }

        // Above the tabs and the dock. A Surface also stops touches from
        // reaching the screen underneath.
        if (showWelcome || revealing) {
            // Opaque over the app, with the page's ground and its ambient light. While the reveal runs, a hole opens in it.
            Surface(
                Modifier
                    .fillMaxSize()
                    .then(if (revealing) Modifier.startRevealHole(startReveal) else Modifier)
                    .glassGround(LocalGlass.current, MaterialTheme.colorScheme.background),
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground
            ) {
                Readable {
                    WelcomeScreen(
                        onFinish = { closeWelcome(it) },
                        // Start lands on Accounts while nobody is followed, as before.
                        onStart = { origin -> closeWelcome(openAccounts = accounts.accounts.value.isEmpty(), origin = origin) }
                    )
                }
            }
        }
        // The sparkle ripple over the guide and the app, gone with the reveal.
        if (revealing) StartRevealOverlay(startReveal)
    }
}
