package com.linkedout.app.feature.post

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.Color
import com.linkedout.app.feature.BarAction
import com.linkedout.app.ui.component.BarTitle
import com.linkedout.app.ui.component.FloatingTopBar
import com.linkedout.app.ui.component.plus
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import com.linkedout.app.ui.component.navigationBarBottom
import com.linkedout.app.ui.component.RejectOnFailure
import com.linkedout.app.ui.component.LoadingMark
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.theme.zone
import androidx.compose.foundation.layout.PaddingValues
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.PostCard
import androidx.compose.ui.res.pluralStringResource
import com.linkedout.app.R
import com.linkedout.app.core.common.present
import com.linkedout.app.core.common.AppError
import androidx.compose.material3.TextButton
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import com.linkedout.app.ui.component.pageCanScroll
import androidx.compose.foundation.layout.size
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linkedout.app.core.media.MediaDownloader
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.core.link.LinkRouter
import com.linkedout.app.core.link.ShareLink
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.feature.media.MediaViewer
import com.linkedout.app.ui.component.Avatar
import com.linkedout.app.ui.component.ContextLine
import com.linkedout.app.ui.component.DocumentBlock
import com.linkedout.app.ui.component.LinkCardBlock
import com.linkedout.app.ui.component.NoteBlock
import com.linkedout.app.ui.component.PollBlock
import com.linkedout.app.ui.component.MediaBlock
import com.linkedout.app.ui.component.QuoteBlock
import com.linkedout.app.ui.component.InnerZoneShape
import com.linkedout.app.ui.component.Zone
import com.linkedout.app.ui.component.ZoneGap
import com.linkedout.app.ui.component.PageGutter
import com.linkedout.app.ui.component.compactCount
import com.linkedout.app.ui.component.contextLine
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.foundation.layout.WindowInsets

/**
 * One post, read in full. Everything comes from the local cache, so opening a
 * post is instant and costs no request. Text is selectable, mentions open the
 * profile in the app, links open the real URL, and sharing uses the x.com
 * address so the recipient needs nothing special to open it.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    id: String,
    from: String?,
    onBack: () -> Unit,
    onOpenProfile: (handle: String, kind: AccountKind) -> Unit,
    onOpenPost: (Post) -> Unit,
    viewModel: PostDetailViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsState()
    RejectOnFailure((state.thread as? ThreadState.Failed)?.error)
    val context = LocalContext.current

    LaunchedEffect(id) { viewModel.load(id, from) }

    val post = state.post

    Scaffold(
        // The page's ground is painted under the whole app, see MainActivity.
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        // The NavHost's own Scaffold already stands clear of the status and
        // navigation bars. A nested Scaffold applies them a second time, which
        // is where the empty band above and below the content came from. The
        // page below owns them once, in its own padding.
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
        // The page's states cross into each other as the draft shows (the mark, "can't be shown", the post). The bar of
        // the waiting page stays put and only what is under it crosses, so two bars never blend.
        // not ported: CrossfadeSample (the sample's function; its Crossfade is used here, inline)
        // not ported: "Page A", "Page B" (the sample's own pages)
        Box(Modifier.fillMaxSize()) {
            Crossfade(targetState = post != null, animationSpec = tween(200), label = "postPage") { known ->
                if (known && post != null) {
                    ConversationView(
                        onBack = onBack,
                        onShare = { share(context, viewModel.shareLink(post)) },
                        post = post,
                        thread = state.thread,
                        onOpenProfile = onOpenProfile,
                        onOpenPost = onOpenPost,
                        onRetry = viewModel::retryThread,
                        shareLink = viewModel.shareLink(post)
                    )
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(
                            start = LocalReadableInset.current,
                            end = LocalReadableInset.current,
                            bottom = navigationBarBottom()
                        )
                    ) {
                        // A way back while the post loads and when it is gone.
                        PostBar(onBack = onBack, onShare = null)
                        Crossfade(
                            targetState = state.missing,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            animationSpec = tween(200),
                            label = "postMissing"
                        ) { missing ->
                            Box(Modifier.fillMaxSize()) {
                                if (missing) {
                                    val error = (state.thread as? ThreadState.Failed)?.error
                                    Text(
                                        // LinkedIn's own reason when the page gave one, a deletion
                                        // or a profile gone private, rather than a guess.
                                        (error as? AppError.PostUnavailable)
                                            ?.present()?.let { "${it.headline}. ${it.explanation}" }
                                            ?: "This post can't be shown. It may have been deleted, and it is not saved on this phone.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.align(Alignment.Center).padding(32.dp)
                                    )
                                } else {
                                    LoadingMark(Modifier.align(Alignment.Center), size = 96.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The page's top: the floating bar with "Post", a Back and Share once the post is known.
 * Ported from MTGA's PostDetailScreen bar
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/post/PostDetailScreen.kt#PostDetailScreen
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun PostBar(onBack: () -> Unit, onShare: (() -> Unit)?, scrollBehavior: TopAppBarScrollBehavior? = null) {
    FloatingTopBar(
        scrollBehavior = scrollBehavior,
        title = { BarTitle("Post") },
        navigationIcon = { BarAction(LinkedOutIcons.ArrowBack, "Back", onBack) },
        actions = {
            // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedVisibilitySamples.kt#AnimatedVisibilityWithBooleanVisibleParamNoReceiver
            // Share arrives once the post is known; the last action is kept so an exit still has its click.
            // not ported: AnimatedVisibilityWithBooleanVisibleParamNoReceiver (the sample's function; its AnimatedVisibility is used here, inline)
            // not ported: the sample's Box with clickable toggle, cornerRadius transition and scaleOut (its own demo: Share only fades)
            var lastShare by remember { mutableStateOf(onShare) }
            if (onShare != null) lastShare = onShare
            AnimatedVisibility(visible = onShare != null, enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
                lastShare?.let { BarAction(LinkedOutIcons.Share, "Share", it) }
            }
        }
    )
}

/**
 * The post in the middle of its conversation: what it answers above, then
 * the post itself in full, the author's own thread, and the replies.
 */
// Internal so PostDetailScreenshotTest draws the real page with fixed data, the screen itself needing its ViewModel.
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun ConversationView(
    onBack: () -> Unit,
    onShare: () -> Unit,
    post: Post,
    thread: ThreadState,
    onOpenProfile: (handle: String, kind: AccountKind) -> Unit,
    onOpenPost: (Post) -> Unit,
    onRetry: () -> Unit,
    shareLink: String
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val downloader: MediaDownloader = koinInject()
    val settingsStore: SettingsStore = koinInject()
    val settings by settingsStore.settings.collectAsState()
    var viewing by remember { mutableStateOf<Pair<Post, Int>?>(null) }
    val conversation = (thread as? ThreadState.Ready)?.conversation

    viewing?.let { (shown, index) ->
        MediaViewer(
            postId = shown.id,
            media = shown.media,
            startIndex = index,
            onDownload = { downloader.download(it, shown.authorHandle, shown.permalink) },
            onDismiss = { viewing = null }
        )
    }

    @Composable
    fun ReplyCard(item: Post, modifier: Modifier = Modifier) {
        PostCard(
            post = item,
            onClick = { onOpenPost(item) },
            onOpenLink = { uriHandler.openUri(it) },
            onDownload = { downloader.download(it, item.authorHandle, item.permalink) },
            showStats = settings.showCounts,
            onOpenProfile = onOpenProfile,
            onOpenMedia = { index -> viewing = item to index },
            modifier = modifier
        )
    }

    // Ported from MTGA's PostDetailScreen: the bar folds away going down and returns going up, the list full screen
    // (https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/post/PostDetailScreen.kt#PostDetailScreen).
    // The status and navigation bars are the list's own, the Scaffold takes none (the bar clears the status bar itself).
    // A page that fits does not fold it (pageCanScroll, read at each drag); it returns only at the list's top, never over
    // the comments (requests.md point 60).
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/AppBar.kt#exitUntilCollapsedScrollBehavior
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(canScroll = { pageCanScroll(listState) })
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { PostBar(onBack = onBack, onShare = onShare, scrollBehavior = scrollBehavior) }
    ) { padding ->
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = LocalReadableInset.current,
            end = LocalReadableInset.current,
            bottom = navigationBarBottom()
        ).plus(padding)
    ) {
        // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/samples/src/main/java/androidx/compose/foundation/samples/LazyDslSamples.kt#AnimateItemSample
        // Every item keeps its key and takes Modifier.animateItem(): replies, labels and the single-purpose rows (loading,
        // failed, no replies, more) fade and move in and out as the thread arrives.
        // not ported: AnimateItemSample (the sample's function; its animateItem is used here, on our own items)
        // not ported: Add new item and Shuffle buttons, the list of strings (the sample's own demo)
        val ancestors = conversation?.ancestors.orEmpty()
        if (ancestors.isNotEmpty()) {
            item(key = "earlier") { SectionLabel("Earlier in the conversation", Modifier.animateItem()) }
            items(ancestors, key = { "a" + it.id }) { ReplyCard(it, Modifier.animateItem()) }
        }

        item(key = "main") {
            PostBody(
                post = post,
                showCounts = settings.showCounts,
                onOpenProfile = onOpenProfile,
                onOpenMedia = { index -> viewing = post to index },
                shareLink = shareLink
            )
        }

        val continuation = conversation?.continuation.orEmpty()
        if (continuation.isNotEmpty()) {
            item(key = "threadlabel") { SectionLabel("Thread", Modifier.animateItem()) }
            items(continuation, key = { "t" + it.id }) { ReplyCard(it, Modifier.animateItem()) }
        }

        item(key = "replieslabel") { SectionLabel("Replies", Modifier.animateItem()) }

        when (thread) {
            ThreadState.Loading -> item(key = "loading") {
                Row(
                    modifier = Modifier.animateItem().fillMaxWidth().padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LoadingMark(size = 22.dp)
                    Text("Loading replies", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            is ThreadState.Failed -> item(key = "failed") {
                val presentation = thread.error.present()
                Column(
                    modifier = Modifier.animateItem().fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // A saved post that is gone from X: say so plainly. There
                    // are no replies to fetch and retrying changes nothing.
                    val gone = thread.error as? AppError.PostUnavailable
                    Text(
                        if (gone != null) "No longer available on LinkedIn" else "Replies couldn't be loaded",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        if (gone != null) presentation.explanation else presentation.headline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    // The wall is passed by the engine or not at all, so the
                    // only thing left for a reader to do is ask again.
                    if (gone == null) {
                        BoldButton(onClick = onRetry) { Text("Try again") }
                    }
                }
            }

            is ThreadState.Ready -> {
                val chains = thread.conversation.replies
                if (chains.isEmpty()) {
                    item(key = "noreplies") {
                        Text(
                            "No replies yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.animateItem().fillMaxWidth().padding(24.dp)
                        )
                    }
                } else {
                    chains.forEachIndexed { chainIndex, chain ->
                        chain.forEachIndexed { index, reply ->
                            item(key = "r$chainIndex-${reply.id}") {
                                // Answers inside a chain sit slightly in, so the
                                // exchange reads as one conversation.
                                ReplyCard(reply, Modifier.animateItem().then(if (index > 0) Modifier.padding(start = 24.dp) else Modifier))
                            }
                        }
                    }
                    item(key = "more") {
                        Box(Modifier.animateItem().fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            BoldButton(onClick = { LinkRouter.openOutside(context, postUrl(post)) }) {
                                Text("See all comments on LinkedIn")
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostBody(
    post: Post,
    showCounts: Boolean,
    onOpenProfile: (handle: String, kind: AccountKind) -> Unit,
    onOpenMedia: (Int) -> Unit,
    shareLink: String
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val downloader: MediaDownloader = koinInject()

    Zone(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PageGutter, vertical = ZoneGap)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            post.contextLine()?.let { ContextLine(it) }

            // Same fill as the zone it sits in, so the author row reads as a
            // tappable line and not as a second box drawn inside the first.
            Surface(
                // The author's kind rides with the handle, so a page opens as a company at once and the feed
                // does not spend a 404 on /in/ first.
                onClick = { onOpenProfile(post.authorHandle, post.authorKind) },
                shape = InnerZoneShape,
                // See through: this is a tap target on the zone, not a second
                // card inside the first one.
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Avatar(url = post.avatarUrl, name = post.authorName, size = 48.dp)
                    Column {
                        Text(
                            post.authorName.ifBlank { "@${post.authorHandle}" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "@${post.authorHandle}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (post.text.isNotBlank()) {
                val linkColor = MaterialTheme.colorScheme.primary
                val annotated = remember(post.id, post.text, post.links, linkColor) {
                    linkify(post.text, post.links, linkColor) { onOpenProfile(it, AccountKind.PERSON) }
                }
                SelectionContainer {
                    Text(
                        annotated,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 27.sp)
                    )
                }
            }

            if (post.media.isNotEmpty()) {
                MediaBlock(
                    post = post,
                    onDownload = { downloader.download(it, post.authorHandle, post.permalink) },
                    onOpen = onOpenMedia
                )
            }

            post.document?.let { DocumentBlock(it, post.authorHandle) }

            // Nitter's order: poll, link card, quote, then the note.
            post.poll?.let { PollBlock(it) }

            post.card?.let { card ->
                LinkCardBlock(card = card, onClick = { card.url?.let(uriHandler::openUri) })
            }

            post.quoted?.let { quote ->
                QuoteBlock(
                    handle = quote.handle,
                    name = quote.name,
                    text = quote.text,
                    avatarUrl = quote.avatarUrl,
                    note = quote.note,
                    onClick = { uriHandler.openUri(quote.permalink) }
                )
            }

            post.note?.let { note ->
                val noteLinkColor = MaterialTheme.colorScheme.primary
                val noteText = remember(post.id, note, noteLinkColor) {
                    linkify(note.text, note.links, noteLinkColor) { onOpenProfile(it, AccountKind.PERSON) }
                }
                SelectionContainer { NoteBlock(note, text = noteText) }
            }

            fullDate(post.publishedAtMillis)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            post.stats?.takeIf { showCounts }?.let { stats ->
                StatsLine(stats)
            }

            val url = postUrl(post)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Straight to X or a browser. Through the app's own link handler
                // this would land back on this screen.
                BoldButton(filled = true, onClick = { LinkRouter.openOutside(context, url) }) { Text("Open on LinkedIn") }
                // Share and copy follow the reader's choice, x.com or Nitter.
                BoldButton(onClick = { share(context, shareLink) }) { Text("Share") }
                BoldButton(onClick = { copy(context, shareLink) }) { Text("Copy link") }
            }
        }
    }
}

/**
 * Every count the source gave, spelled out. Counts it did not give are not guessed. One Text per count in a wrapping
 * row, so a count and its word never part, as Bluesky's post page lays its counts out (a wrapping row, column gap 16,
 * row gap 8) in FlowRow's spaced arrangement:
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/screens/PostThread/components/ThreadItemAnchor.tsx#ThreadItemAnchor
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/foundation/foundation-layout/samples/src/main/java/androidx/compose/foundation/layout/samples/FlowRowSample.kt#SimpleFlowRow
 * not ported: ThreadItemAnchor's date row, likes sheet, bookmark and quote counts; SimpleFlowRow's weights and maxItemsInEachRow
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StatsLine(stats: PostStats) {
    val parts = listOfNotNull(
        stats.replies?.let { pluralStringResource(R.plurals.stat_replies, it, compactCount(it)) },
        stats.reposts?.let { pluralStringResource(R.plurals.stat_reposts, it, compactCount(it)) },
        stats.likes?.let { pluralStringResource(R.plurals.stat_likes, it, compactCount(it)) },
        stats.views?.let { pluralStringResource(R.plurals.stat_views, it, compactCount(it)) }
    )
    if (parts.isEmpty()) return
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        parts.forEach { part ->
            Text(
                part,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

/** The post's own address, for "Open on LinkedIn". */
private fun postUrl(post: Post): String =
    ShareLink.forPost(post.authorHandle, post.id, post.permalink)

private fun fullDate(millis: Long): String? {
    if (millis <= 0L) return null
    return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(millis))
}

private fun share(context: Context, url: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
    }
    runCatching { context.startActivity(Intent.createChooser(send, null)) }
}

/** Android 13 and later confirm the copy themselves, so no toast is added. */
private fun copy(context: Context, url: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("Post link", url))
}
