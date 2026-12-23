package com.linkedout.app.feature.feed

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlin.math.roundToInt
import com.linkedout.app.MainActivity
import com.linkedout.app.core.link.LinkedInLink
import com.linkedout.app.ui.component.BoldIconButton
import com.linkedout.app.ui.glass.rememberGlassBackdrop
import com.linkedout.app.ui.glass.glassSource
import com.linkedout.app.ui.glass.LocalGlassBackdrop
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.component.ZoneAlertDialog
import com.linkedout.app.ui.component.QuietButton
import com.linkedout.app.ui.component.RejectOnFailure
import com.linkedout.app.ui.component.LoadingMark
import com.linkedout.app.ui.component.navigationBarBottom
import com.linkedout.app.ui.component.statusBarTop
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.GlassTarget
import com.linkedout.app.ui.glass.glassZone
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.AnimatedVisibility
import com.linkedout.app.ui.component.PageGutter
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import com.linkedout.app.R
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import com.linkedout.app.ui.component.PullIndicator
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.PaddingValues
import com.linkedout.app.navigation.LocalReadableInset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.linkedout.app.ui.component.rememberMediaPolicy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.linkedout.app.ui.component.showsMoreAction
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.linkedout.app.core.media.MediaDownloader
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.data.read.ReadPosts
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Feed
import com.linkedout.app.core.model.MediaItem
import com.linkedout.app.core.model.MediaType
import com.linkedout.app.core.model.Post
import com.linkedout.app.feature.media.MediaViewer
import com.linkedout.app.ui.component.Avatar
import com.linkedout.app.ui.component.ErrorPanel
import com.linkedout.app.ui.component.EmptyZone
import com.linkedout.app.ui.component.LocalInlinePlaying
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.FoldedPost
import com.linkedout.app.data.mute.MutedWordStore
import com.linkedout.app.data.mute.mutedWordIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.linkedout.app.ui.component.ScrollUpButton
import com.linkedout.app.ui.component.ZoneGap
import com.linkedout.app.ui.component.rememberHaptics
import com.linkedout.app.ui.component.rememberInlineTarget
import com.linkedout.app.ui.component.relativeTime
import com.linkedout.app.ui.icon.LinkedOutIcons
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * One account: a banner, the profile in its own zone, then its posts.
 *
 * The Replies and Media tabs are gone. They were a Nitter shape that never
 * meant anything here: the guest profile page is one document, and the tab
 * read the same page again through the same call, so the two extra tabs cost
 * a request each to show a subset of what was already on screen.
 *
 * The profile zone is always there, even before anything loaded, so you can
 * follow an account whose page is momentarily unreachable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    handle: String,
    kind: AccountKind = AccountKind.PERSON,
    onBack: () -> Unit,
    onOpenPost: (Post) -> Unit,
    onOpenProfile: (String, AccountKind) -> Unit,
    viewModel: FeedViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    RejectOnFailure(state.error)
    val followed by viewModel.followed.collectAsState()
    val isFollowing = followed.any { it.handle.equals(handle, ignoreCase = true) }
    val uriHandler = LocalUriHandler.current
    val downloader: MediaDownloader = koinInject()
    val settingsStore: SettingsStore = koinInject()
    val settings by settingsStore.settings.collectAsState()
    // The posts Home has seen go by, dimmed here too (point 71); unknown until the file is read.
    val readPosts: ReadPosts = koinInject()
    val read by readPosts.state.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var confirmUnfollow by remember { mutableStateOf(false) }
    if (confirmUnfollow) {
        ZoneAlertDialog(
            onDismissRequest = { confirmUnfollow = false },
            // As AccountsScreen's Unfollow dialog (point 78).
            refuseObscuredTaps = true,
            title = { Text("Unfollow?") },
            confirmButton = {
                QuietButton(onClick = {
                    confirmUnfollow = false
                    haptics.done()
                    viewModel.toggleFollow()
                }) { Text("Unfollow") }
            },
            dismissButton = { QuietButton(onClick = { confirmUnfollow = false }) { Text("Cancel") } }
        )
    }
    var viewing by remember { mutableStateOf<Pair<List<MediaItem>, Int>?>(null) }

    val feed = state.feed
    val name = feed?.displayName?.takeIf { it.isNotBlank() && it != handle }
    // Add to home screen (point 88), offered only where the launcher can pin (Infinity's ShortcutManager through
    // androidx's ShortcutManagerCompat), as Frontr's FeedScreen.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
    val context = LocalContext.current
    val canPin = remember(context) { ShortcutManagerCompat.isRequestPinShortcutSupported(context) }

    viewing?.let { (media, index) ->
        // The viewer holds the pictures only (the avatar belongs to no
        // post): the post carrying them gives its address and its id, which
        // finds the saved copy. The avatar has none and so no saved copy.
        val owner = feed?.posts?.firstOrNull { post -> post.media == media }
        MediaViewer(
            postId = owner?.id.orEmpty(),
            media = media,
            startIndex = index,
            onDownload = { downloader.download(it, handle, owner?.permalink) },
            onDismiss = { viewing = null }
        )
    }

    LaunchedEffect(handle, kind) { viewModel.load(handle, kind) }

    val shown = feed?.posts.orEmpty()
    val mutedWords by koinInject<MutedWordStore>().items.collectAsState()
    var revealed by remember { mutableStateOf(setOf<String>()) }

    val shouldLoadMore by remember(shown.size) {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            shown.isNotEmpty() && last >= shown.size - 5
        }
    }
    LaunchedEffect(shouldLoadMore, state.canLoadMore, state.pagingFailed) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    val inline = rememberInlineTarget(
        listState = listState,
        posts = shown,
        keyOf = { it.id },
        paused = viewing != null
    )
    val motion = MaterialTheme.motionScheme
    // In glass, the list is recorded as it scrolls, for the way back to the
    // top to bend it as Home's does.
    val look = LocalGlass.current
    val listBackdrop = rememberGlassBackdrop()
    // The profile keeps its header alone, as Frontr's and MTGA's profile pages: no name bar once the header has
    // scrolled away, no scroll behaviour, the list full screen and the header's banner under the status bar. The
    // system back leaves the page. Frontr's FeedScreen has no top bar:
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
    // not ported: FeedScreen (the screen is this file's own, only the page without a bar is taken)
    CompositionLocalProvider(LocalInlinePlaying provides inline) {
        Box(Modifier.fillMaxSize()) {
            // The pull as Home's: LinkedOut's own mark (PullIndicator) under the status bar, as TimelineScreen wires it.
            // The mark is Home's own: while the first load runs (no feed yet) the page's load mark shows alone.
            // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/timeline/TimelineScreen.kt#TimelineScreen
            // not ported: TimelineScreen (the screen is Home's; only its pull box and indicator are taken)
            val pull = rememberPullToRefreshState()
            val pulling = state.loading && feed != null
            PullToRefreshBox(
                isRefreshing = pulling,
                onRefresh = viewModel::refresh,
                modifier = Modifier.fillMaxSize(),
                state = pull,
                indicator = {
                    PullIndicator(
                        state = pull,
                        isRefreshing = pulling,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = statusBarTop())
                    )
                }
            ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (look != null) Modifier.glassSource(listBackdrop, look) else Modifier),
                // The header starts at the window's top, its banner under the status bar, so the top is not padded.
                // The readable inset is on the rows, not the list, so a drag in the margins of a wide window scrolls
                // too and the banner stays edge to edge (MTGA's FeedScreen).
                contentPadding = PaddingValues(bottom = navigationBarBottom())
            ) {
                item(key = "header") {
                    ProfileHeader(
                        handle = handle,
                        name = name,
                        kind = kind,
                        feed = feed,
                        isFollowing = isFollowing,
                        onToggleFollow = {
                        // Following answers at once; unfollowing asks first, a stray
                        // tap on "Following" must not drop an account.
                        if (isFollowing) {
                            confirmUnfollow = true
                        } else {
                            haptics.done()
                            viewModel.toggleFollow()
                        }
                    },
                        // LinkedIn signs its picture addresses: a larger size in the path answers 403 (checked with
                        // curl -sI on a cached avatar and banner), so the viewer gets the address as given.
                        onOpenAvatar = { url ->
                            viewing = listOf(MediaItem(previewUrl = url, downloadUrl = url, type = MediaType.PHOTO)) to 0
                        },
                        // Shell.tsx onPressBanner opens the lightbox: the viewer gets the banner.
                        // https://github.com/bluesky-social/social-app/blob/main/src/screens/Profile/Header/Shell.tsx#onPressBanner
                        // not ported: the lightbox's own moderation and alt text (LinkedIn banners carry none)
                        onOpenBanner = { url ->
                            viewing = listOf(MediaItem(previewUrl = url, downloadUrl = url, type = MediaType.PHOTO)) to 0
                        },
                        onAddToHome = if (canPin) {
                            { scope.launch { requestPinShortcut(context, handle, kind, name, profileIcon(context, feed?.avatarUrl)) } }
                        } else null,
                        onAddToContacts = {
                            startOrSay(context, getNewContactIntent(handle, kind, name, feed), "No contacts app")
                        }
                    )
                }

                // The profile's load mark for the first load, in the page under the header; a refresh of a profile
                // already shown has the pull's own mark.
                if (state.loading && feed == null) {
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                    item(key = "loading") {
                        Box(Modifier.fillMaxWidth().padding(48.dp).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()), contentAlignment = Alignment.Center) {
                            LoadingMark(size = 72.dp)
                        }
                    }
                }

                state.error?.let {
                    item(key = "error") {
                        ErrorPanel(
                            // Centred in the room under the header when no post is under it, one gutter (the readable inset).
                            // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
                            modifier = (if (shown.isEmpty()) Modifier.fillParentMaxHeight(0.5f) else Modifier)
                                .padding(horizontal = LocalReadableInset.current).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()),
                            error = it,
                            onRetry = viewModel::refresh
                        )
                    }
                }

                if (shown.isEmpty()) {
                    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/feed/FeedScreen.kt#FeedScreen
                    // not ported: FeedScreen (the screen is this file's own, only the empty branch is changed)
                    // The page was read and LinkedIn shows a visitor no post: one line on the page, no zone (it does
                    // nothing). Not while loading, not with an error, as the draft shows.
                    if (feed != null && !state.loading && state.error == null) {
                        item(key = "noPosts") {
                            // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/EmptyZone.kt#EmptyZone
                            // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
                            // not ported: FeedScreen (the screen is this file's own; Frontr's :307-310 empty branch is taken)
                            // Frontr's empty sub: a title and one line in the middle of the room under the header.
                            EmptyZone(
                                title = "No posts yet",
                                message = "LinkedIn shows none to guests",
                                modifier = Modifier.fillParentMaxHeight(0.5f).padding(horizontal = LocalReadableInset.current).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                            )
                        }
                    }
                    return@LazyColumn
                }

                items(shown, key = { it.id }) { post ->
                    // https://raw.githubusercontent.com/bluesky-social/social-app/main/src/components/moderation/PostHider.tsx#PostHider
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
                        Box(Modifier.padding(horizontal = LocalReadableInset.current).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())) {
                            FoldedPost(mutedWord, onShow = { revealed = revealed + post.id })
                        }
                        return@items
                    }
                    PostCard(
                        post = post,
                        onClick = { onOpenPost(post) },
                        onOpenLink = { uriHandler.openUri(it) },
                        onDownload = { downloader.download(it, post.authorHandle, post.permalink) },
                        showStats = settings.showCounts,
                        read = read.ready && post.id in read.ids,
                        // A profile's own posts do not open the profile already shown; a repost or a quote of someone else does.
                        onOpenProfile = onOpenProfile.takeIf { !post.authorHandle.equals(handle, ignoreCase = true) },
                        onOpenMedia = { index -> viewing = post.media to index },
                        // Posts arrive and merge while the list is on screen: a card slides into its row, as MTGA's.
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                        modifier = Modifier.padding(horizontal = LocalReadableInset.current).animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())
                    )
                }

                item(key = "footer") {
                    // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/feed/FeedScreen.kt#FeedScreen
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedContentSamples.kt#SimpleAnimatedContentSample
                    // The footer's states (mark, button, text) cross through nothing, as the draft shows (MTGA's Crossfade, here
                    // the fade through of the other swaps): animateContentSize is the one animator of the height, so
                    // AnimatedContent's own size change snaps.
                    // not ported: FeedScreen (the screen is this file's own, only the footer and the animated items are taken)
                    // not ported: simpleAnimatedContentSample (the sample's function; its AnimatedContent is used here, inline)
                    // not ported: foo, bar, baz (the sample's own demo functions)
                    // The fades read the theme's expressive effects springs (Suite U19, 2026-12-03), as Frontr's FeedScreen.
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                    val footer = when {
                        state.loadingMore -> FeedFooter.Loading
                        state.canLoadMore -> if (state.pagingFailed) FeedFooter.Retry else FeedFooter.More
                        else -> FeedFooter.End
                    }
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/src/commonMain/kotlin/androidx/compose/animation/AnimationModifier.kt#animateContentSize
                    Box(
                        modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()).fillMaxWidth().padding(horizontal = LocalReadableInset.current).animateContentSize(motion.defaultSpatialSpec()).padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                        AnimatedContent(
                            targetState = footer,
                            transitionSpec = {
                                (fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()))
                                    .using(SizeTransform(clip = false) { _, _ -> snap() })
                            },
                            label = "feedFooter"
                        ) { shown ->
                            when (shown) {
                                FeedFooter.Loading -> LoadingMark(size = 28.dp)
                                FeedFooter.Retry, FeedFooter.More -> BoldButton(onClick = { viewModel.loadMore(manual = true) }) {
                                    Text(if (shown == FeedFooter.Retry) "Try again" else "Load older posts")
                                }
                                // The end of a list says nothing (requests.md point 58).
                                FeedFooter.End -> Spacer(Modifier.height(0.dp))
                            }
                        }
                    }
                }
            }
            }

            val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
            CompositionLocalProvider(LocalGlassBackdrop provides listBackdrop.takeIf { look != null }) {
                ScrollUpButton(
                    visible = scrolled,
                    icon = LinkedOutIcons.ArrowUp,
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyListState.kt#animateScrollToItem
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/FloatingActionButton.kt#animateFloatingActionButton
                    alignment = Alignment.BottomCenter,
                    // Centred over the cards, in either thumb's reach (requests.md point 61).
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp + navigationBarBottom())
                )
            }
        }
    }
}

/** The lines of a profile's about shown before Show more. */
internal const val ABOUT_LINES = 4

/**
 * A profile's header, compact as Bluesky's and MTGA's: the banner edge to edge from the window's top (status bar
 * shadow kept), the avatar at the start overlapping it in a ring of the page's colour, Follow at the end below the
 * banner, then at the start the name, the headline, the followers, the about text, and the location, company and
 * school (a company: its location and its website) on wrapping lines. The banner obeys the media policy (held: its
 * ground only). [LocalReadableInset] narrows the text part only.
 * Ports:
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/feed/ProfileHeader.kt#ProfileHeader
 * https://github.com/bluesky-social/social-app/blob/main/src/screens/Profile/Header/ProfileHeaderStandard.tsx#ProfileHeaderStandard
 * not ported: joined, following and posts counts, the verified mark, the X avatar and banner suffix rewrites, the X
 * script names, compactCount (LinkedIn's guest page has none of these; numbers are formatted by the app's own)
 * not ported: ProfileHeaderStandard's labeler, block, mute, subscribe and message buttons (a reader has no account)
 * not ported: onPressFollow (the follow runs through onToggleFollow)
 * not ported: onPressUnfollow (the existing Unfollow dialog in FeedScreen asks first)
 * not ported: onRequestHide (moderation, LinkedIn has no labels)
 * not ported: headerStandardButtons (FollowButton is its one button, a reader has no account for the others)
 * not ported: unblockAccount (a reader has no account)
 * not ported: pin (a reader has no account)
 * not ported: pinInitialHash (web page hash)
 * not ported: measureScrollMarginTop, watchScrollMarginTop (web scroll offset)
 * not ported: shouldUseProfileLightStatusBar (the status bar's icons are the app's, set in MainActivity)
 * not ported: profileBannerSafeAreaCoverHeight (web safe area, the inset is read from WindowInsets.statusBars)
 */
// Internal so the screenshot tests draw the real header (point 65's pictures with the glass off).
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileHeader(
    handle: String,
    name: String?,
    kind: AccountKind,
    feed: Feed?,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit,
    onOpenAvatar: (String) -> Unit,
    onOpenBanner: (String) -> Unit,
    /** Pins the profile on the phone's home screen; null where the launcher cannot. */
    onAddToHome: (() -> Unit)? = null,
    /** Hands the profile to the phone's contacts app; null draws no button. */
    onAddToContacts: (() -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val hold = rememberMediaPolicy().hold
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val readable = LocalReadableInset.current
    val banner = feed?.bannerUrl
    val avatar = feed?.avatarUrl
    val company = kind == AccountKind.COMPANY
    Box(Modifier.fillMaxWidth()) {
        // Shell.tsx onPressBanner: only a banner that exists opens the lightbox (here MediaViewer). Without one, a
        // gradient of the theme's surface colours stands in.
        Box(
            Modifier.fillMaxWidth().height(ProfileBannerHeight)
                .semantics { contentDescription = "Banner" }
                .clickable(enabled = banner != null, role = Role.Image) { banner?.let(onOpenBanner) }
                .background(
                    Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                )
        ) {
            // The banner is a picture like any other, so Wi-Fi only holds it too.
            if (banner != null && !hold) {
                AsyncImage(
                    model = banner,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(ProfileBannerHeight)
                )
            }
        }
        // Bluesky's StatusBarShadow: rgba(0,0,0,0.5) to transparent, the height of the inset.
        Box(
            Modifier.fillMaxWidth().height(inset).background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent))
            )
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth()) {
                // GrowableAvatar: top 104, left 10, width 94, size 90: a ring of the page's colour around the avatar.
                Box(
                    Modifier.padding(top = AvatarTop, start = AvatarLeft + readable)
                        .size(AvatarSize + AvatarRing * 2)
                        .background(MaterialTheme.colorScheme.background, CircleShape)
                        .clip(CircleShape)
                        .semantics { contentDescription = "Profile picture" }
                        // Shell.tsx onPressAvi: only an avatar that exists opens the lightbox.
                        .clickable(enabled = avatar != null, role = Role.Image) { avatar?.let(onOpenAvatar) },
                    contentAlignment = Alignment.Center
                ) {
                    Avatar(url = avatar, name = name ?: handle, size = AvatarSize)
                }
                // The buttons row: justify_end, px_lg 16, pt_md 12 below the banner.
                // A flow starting right of the avatar's ring: at 200 % text the round actions and Follow wrap onto a second
                // line instead of being cut or reaching the avatar.
                // Add to home screen before Follow, only where the launcher can pin, as Frontr's header row (point 88):
                // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/ProfileHeader.kt#ProfileHeader
                // Add to contacts beside it (point 91).
                FlowRow(
                    Modifier.align(Alignment.TopEnd)
                        .padding(
                            top = ProfileBannerHeight + 8.dp,
                            start = AvatarLeft + AvatarSize + AvatarRing * 2 + 8.dp + readable,
                            end = 16.dp + readable
                        ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    if (onAddToHome != null) {
                        BoldIconButton(onClick = onAddToHome) {
                            Icon(LinkedOutIcons.AddToHomeScreenRounded, contentDescription = "Add to home screen")
                        }
                    }
                    if (onAddToContacts != null) {
                        BoldIconButton(onClick = onAddToContacts) {
                            Icon(LinkedOutIcons.ContactPageRounded, contentDescription = "Add to contacts")
                        }
                    }
                    FollowButton(following = isFollowing, onClick = onToggleFollow)
                }
            }
            Spacer(Modifier.height(4.dp))
            Column(
                Modifier.padding(start = 16.dp + readable, end = 16.dp + readable),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // DisplayName.tsx: the name wraps, capped here at 2 lines; a company's the same.
                    // The name, the headline and the bio come from the network: their first strong letter sets their
                    // direction (point 71), the headline and the bio on the page's width so a short Arabic one sits on
                    // the right, as MTGA's ProfileHeader.
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
                    Text(
                        name ?: "@$handle",
                        style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Content),
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    // The headline: one or two lines; a company's industry (its currentCompany) in the same place.
                    (if (company) feed?.currentCompany else feed?.headline)?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                feed?.stats?.followers?.let { ProfileHeaderMetrics(it) }
                // The about text as the bio, folded at ABOUT_LINES with Show more once it overflows and Show less once
                // open (point 89), as a post's body (point 73): Frontr's PostCard, kept per profile.
                // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#PostCard
                feed?.bio?.let { bio ->
                    var expanded by rememberSaveable(handle) { mutableStateOf(false) }
                    var lineCount by remember(bio) { mutableIntStateOf(0) }
                    var hasSupportingTextOverflowed by remember(bio) { mutableStateOf(false) }
                    val showMore = showsMoreAction(expanded, lineCount, hasSupportingTextOverflowed, ABOUT_LINES)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
                    ) {
                        Text(
                            bio,
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                            overflow = TextOverflow.Clip,
                            maxLines = if (expanded) Int.MAX_VALUE else ABOUT_LINES,
                            onTextLayout = {
                                lineCount = it.lineCount
                                hasSupportingTextOverflowed = it.hasVisualOverflow
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (showMore) {
                            QuietButton(onClick = { expanded = !expanded }) {
                                Text(if (expanded) "Show less" else "Show more")
                            }
                        }
                    }
                }
                val place = feed?.location
                val employer = if (company) null else feed?.currentCompany
                val school = feed?.school
                val site = if (company) feed?.website else null
                if (place != null || employer != null || school != null || site != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (place != null || employer != null || school != null) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // The place opens the phone's maps app (point 87), a tap as the website's row below.
                                place?.let {
                                    ProfileItem(
                                        LinkedOutIcons.LocationOnRounded, "Location", it,
                                        modifier = Modifier.clickable(role = Role.Button) {
                                            startOrSay(context, getViewPostalAddressIntent(it), "No maps app")
                                        }
                                    )
                                }
                                employer?.let { ProfileItem(LinkedOutIcons.DomainRounded, "Company", it) }
                                school?.let { ProfileItem(LinkedOutIcons.SchoolRounded, "School", it) }
                            }
                        }
                        // A company's website, on its own row: one line, in the primary, opened through the link sheet.
                        site?.let {
                            ProfileItem(
                                LinkedOutIcons.LinkRounded, "Website",
                                it.removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/'),
                                MaterialTheme.colorScheme.primary,
                                Modifier.clickable { uriHandler.openUri(it) },
                                singleLine = true
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

// https://github.com/TwidereProject/TwidereX-Android/blob/develop/common/src/commonMain/kotlin/com/twidere/twiderex/component/UserComponent.kt#ProfileItem
// an icon (16 dp here) then the text; one wrapping line.
@Composable
private fun ProfileItem(
    icon: ImageVector,
    description: String,
    text: String,
    textColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.size(4.dp))
        Text(
            text, style = MaterialTheme.typography.bodyMedium, color = textColor,
            maxLines = if (singleLine) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

// https://github.com/bluesky-social/social-app/blob/main/src/screens/Profile/Header/Metrics.tsx#ProfileHeaderMetrics
// the followers on one line (LinkedIn has no following or posts count on the guest card), a flow so 200 % wraps.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileHeaderMetrics(followers: Long) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // The word from the raw count, as Bluesky's Metrics plural(): one follower, other followers.
        MetricsItem(
            // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-lint/src/main/java/androidx/compose/ui/lint/NonObservableLocaleDetector.kt#NonObservableLocaleDetector
            String.format(LocalLocale.current.platformLocale, "%,d", followers),
            pluralStringResource(R.plurals.profile_followers, followers.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        )
    }
}

// https://github.com/bluesky-social/social-app/blob/main/src/screens/Profile/Header/Metrics.tsx#ProfileHeaderMetrics
// the count bold, its word in the contrast medium colour.
@Composable
private fun MetricsItem(primaryText: String, secondaryText: String) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$primaryText ") }
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(secondaryText) }
        },
        style = MaterialTheme.typography.bodyMedium
    )
}

// layout.ts PROFILE_BANNER_HEIGHT, Shell.tsx GrowableAvatar (top 104, left 10, width 94, size 90)
private val ProfileBannerHeight: Dp = 150.dp
private val AvatarSize: Dp = 90.dp
private val AvatarRing: Dp = 2.dp
private val AvatarTop: Dp = 104.dp
private val AvatarLeft: Dp = 10.dp

private enum class FeedFooter { Loading, Retry, More, End }

// Hands an intent to the phone and says so when no app answers, as SharedDocuments.view tells a missing PDF reader.
// https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/core/media/SharedDocuments.kt#view
// not ported: view's typed first attempt (platform: only a PDF reader is typed)
// not ported: toast (platform: a tap already runs on the main thread)
internal fun startOrSay(context: Context, intent: Intent, missing: String) {
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, missing, Toast.LENGTH_SHORT).show()
    }
}

// The place on the maps app, as AOSP Contacts opens a postal address (point 87).
// https://android.googlesource.com/platform/packages/apps/Contacts/+/refs/heads/main/src/com/android/contacts/util/StructuredPostalUtils.java#getViewPostalAddressIntent
// not ported: getViewPostalAddressDirectionsIntent (point 87)
// not ported: getPostalAddressDirectionsUri (point 87)
internal fun getViewPostalAddressIntent(postalAddress: String): Intent =
    Intent(Intent.ACTION_VIEW, getPostalAddressUri(postalAddress))

internal fun getPostalAddressUri(postalAddress: String): Uri =
    Uri.parse("geo:0,0?q=" + Uri.encode(postalAddress))

// A new contact in the phone's contacts app, as AOSP Dialer's IntentUtil builds it: ACTION_INSERT on the contacts'
// address, filled with the name, the job title and the company, and the profile's address as a website row (point 91).
// The contacts app asks before it saves. A company keeps its name in the company field only.
// https://android.googlesource.com/platform/packages/apps/Dialer/+/refs/heads/main/java/com/android/dialer/util/IntentUtil.java#getNewContactIntent
// not ported: getSendSmsIntent (point 91)
// not ported: getAddToExistingContactIntent (point 91)
internal fun getNewContactIntent(): Intent =
    Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

internal fun getNewContactIntent(handle: String, kind: AccountKind, name: String?, feed: Feed?): Intent {
    val intent = getNewContactIntent()
    val person = kind == AccountKind.PERSON
    populateContactIntent(
        intent,
        name = name ?: handle,
        jobTitle = if (person) feed?.headline else null,
        company = if (person) feed?.currentCompany else name ?: handle,
        website = profileAddress(handle, kind)
    )
    return intent
}

private fun populateContactIntent(intent: Intent, name: String, jobTitle: String?, company: String?, website: String) {
    intent.putExtra(ContactsContract.Intents.Insert.NAME, name)
    if (jobTitle != null) {
        intent.putExtra(ContactsContract.Intents.Insert.JOB_TITLE, jobTitle)
    }
    if (company != null) {
        intent.putExtra(ContactsContract.Intents.Insert.COMPANY, company)
    }
    val row = ContentValues().apply {
        put(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE)
        put(ContactsContract.CommonDataKinds.Website.URL, website)
    }
    intent.putParcelableArrayListExtra(ContactsContract.Intents.Insert.DATA, arrayListOf(row))
}

// The profile's public linkedin.com address, the one MainActivity's VIEW filter reads (LinkedInLink's builders).
internal fun profileAddress(handle: String, kind: AccountKind): String =
    if (kind == AccountKind.PERSON) LinkedInLink.profileUrl(handle) else LinkedInLink.companyUrl(handle, kind.segment)

// Ported from Infinity's subreddit/shortcut/ShortcutManager.getInfo through Frontr's getInfo: the shortcut's intent to
// the app's own activity, its package set, a new task, the id "<package>.shortcut.<...>", always badged with the app's
// icon. As Frontr's, the intent is an explicit VIEW of the page's public address, so it goes through the app's link
// handling and opens that person's or company's page only; the label is the profile's name (point 88).
// Taken from Infinity, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#getInfo
// not ported: ViewSubredditDetailActivity's EXTRA_SUBREDDIT_NAME_KEY and ACTION_MAIN (platform: the address carries the profile)
internal fun getInfo(context: Context, handle: String, kind: AccountKind, name: String?, icon: IconCompat): ShortcutInfoCompat {
    val shortcut = Intent(Intent.ACTION_VIEW, Uri.parse(profileAddress(handle, kind)), context, MainActivity::class.java)
    shortcut.setPackage(context.packageName)
    shortcut.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    val shortcutId = context.packageName + ".shortcut." + kind.segment + "." + handle
    return ShortcutInfoCompat.Builder(context, shortcutId)
        .setIntent(shortcut)
        .setShortLabel(name ?: handle)
        .setAlwaysBadged()
        .setIcon(icon)
        .build()
}

// Ported from Frontr's requestPinShortcut, itself Infinity's ShortcutManager.requestPinShortcut: androidx's
// ShortcutManagerCompat.requestPinShortcut with no callback, asked only where isRequestPinShortcutSupported is true, so
// the launcher shows its own confirmation. Taken from Infinity, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#requestPinShortcut
// not ported: the dynamic shortcut calls, savers and listeners (platform: androidx's own class is called)
internal fun requestPinShortcut(context: Context, handle: String, kind: AccountKind, name: String?, icon: IconCompat): Boolean {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
    return ShortcutManagerCompat.requestPinShortcut(context, getInfo(context, handle, kind, name, icon), null)
}

// The shortcut's icon, Frontr's communityIcon: the avatar through the app's image loader (every picture goes through the
// isolated decoder, SafeCoilDecoder) at the launcher's icon size, made an adaptive bitmap as getIconMaxWidth's note says:
// the visible size times 1 + 2 * AdaptiveIconDrawable.getExtraInsetFraction(), the picture in its middle. No avatar, or
// none decoded: the app's own mark. Taken from Infinity, AGPL-3.0: this part stays under AGPL-3.0.
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#communityIcon
// not ported: communityIcon (in FeedScreen.kt#profileIcon)
// not ported: Glide's request (platform: Coil's loader replaces Glide)
internal suspend fun profileIcon(context: Context, url: String?): IconCompat {
    val visible = ShortcutManagerCompat.getIconMaxWidth(context)
    val icon = url?.let {
        runCatching {
            val request = ImageRequest.Builder(context).data(it).size(visible).allowHardware(false).build()
            (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image?.toBitmap()
        }.getOrNull()
    } ?: return IconCompat.createWithResource(context, R.mipmap.ic_launcher)
    val size = (visible * (1 + 2 * AdaptiveIconDrawable.getExtraInsetFraction())).roundToInt()
    val inset = (size - visible) / 2
    val adaptive = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    Canvas(adaptive).drawBitmap(icon, null, Rect(inset, inset, inset + visible, inset + visible), Paint(Paint.FILTER_BITMAP_FLAG))
    return IconCompat.createWithAdaptiveBitmap(adaptive)
}

// Follow as Material 3 Expressive's medium button with a leading icon, a clickable Row, no Material control, as MTGA's:
// 56 dp high, its container a glass pane (BoldButton's own zone: GlassTarget, glassZone), the primary filling it for
// Follow and going out by alpha only for Following (a fade to Color.Transparent would pass through grey).
// https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/feed/ProfileHeader.kt#FollowButton
// https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedContentSamples.kt#SimpleAnimatedContentSample
// not ported: ContainerShapeSquare and the Selected shapes (no toggle here), disabled and elevation tokens.
// not ported: textStyleFor (its one case here, titleMedium from the medium height up, is the Text's style below)
// not ported: simpleAnimatedContentSample (the sample's function; its AnimatedContent is used here, inline)
// not ported: foo, bar, baz (the sample's own demo functions)
// Once followed, its only border is OutlinedButton's own (Suite U19, 2026-12-03), as Frontr's FollowButton:
// outlinedButtonBorder's width and colour.
// https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Button.kt#outlinedButtonBorder
// The press morph and the fades read the theme's motion scheme; Button's own morph takes DefaultEffects "to prevent any
// bounce in this component", so the corner does too.
// https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Button.kt#L252-L260
// https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
@Composable
internal fun FollowButton(following: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val glass = LocalGlass.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val density = LocalDensity.current
    val height = ButtonMediumContainerHeight
    // ContainerShapeRound (CornerFull) morphs to PressedContainerShape (CornerMedium = ShapeDefaults.Medium).
    val full = with(density) { height.toPx() / 2 }
    val medium = ShapeDefaults.Medium.topStart.toPx(Size(full * 2, full * 2), density)
    // The follow button's corner, fill, line and text colour move on the scheme's default effects spring.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
    val corner by animateFloatAsState(
        targetValue = if (pressed) medium else full,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "followCorner"
    )
    val border = ButtonDefaults.outlinedButtonBorder(enabled = true)
    // The fill is read in the draw block: no recomposition per frame. Same hue, alpha only.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
    val container = animateFloatAsState(if (following) 0f else 1f, motionScheme.defaultEffectsSpec(), label = "followContainer")
    val borderAlpha = animateFloatAsState(if (following) 1f else 0f, motionScheme.defaultEffectsSpec(), label = "followLine")
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
    val contentColor by animateColorAsState(
        if (following) colors.primary else colors.onPrimary,
        motionScheme.defaultEffectsSpec(),
        label = "followContent"
    )
    GlassTarget(Modifier) {
        Row(
            Modifier
                .heightIn(min = height)
                .then(if (glass != null) Modifier.glassZone(CircleShape, glass, lens = 1f) else Modifier)
                .graphicsLayer {
                    this.shape = RoundedCornerShape(corner)
                    clip = true
                }
                .drawBehind {
                    val outline = RoundedCornerShape(corner).createOutline(size, layoutDirection, this)
                    drawOutline(outline, colors.primary, alpha = container.value)
                    // Doubled: the clip above keeps only the stroke's inner half, the outlined button's full width.
                    drawOutline(outline, border.brush, alpha = borderAlpha.value, style = Stroke(border.width.toPx() * 2f))
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = contentColor),
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = ButtonMediumLeadingSpace),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon and label fade through, the width follows without clipping (SizeTransform(clip = false)).
            // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
            AnimatedContent(
                targetState = following,
                transitionSpec = {
                    (fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec()))
                        .using(SizeTransform(clip = false, sizeAnimationSpec = { _, _ -> motionScheme.defaultSpatialSpec() }))
                },
                label = "followLabel"
            ) { isFollowing ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (isFollowing) LinkedOutIcons.Check else LinkedOutIcons.PersonAddRounded,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonMediumIconSize),
                        tint = contentColor
                    )
                    Spacer(Modifier.width(ButtonMediumIconLabelSpace))
                    // textStyleFor: titleMedium from the medium height up.
                    Text(if (isFollowing) "Following" else "Follow", style = MaterialTheme.typography.titleMedium, color = contentColor)
                }
            }
        }
    }
}

// ButtonMediumTokens
private val ButtonMediumContainerHeight: Dp = 56.dp
private val ButtonMediumIconLabelSpace: Dp = 8.dp
private val ButtonMediumIconSize: Dp = 24.dp
private val ButtonMediumLeadingSpace: Dp = 24.dp
