package com.linkedout.app.feature.post

import androidx.compose.animation.Crossfade
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Icon
import com.linkedout.app.feature.settings.SettingsIcons
import com.linkedout.app.ui.component.BoldIconButton
import com.linkedout.app.ui.component.FloatingFrame
import com.linkedout.app.ui.component.StatsRow
import com.linkedout.app.ui.component.plus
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
import androidx.compose.ui.text.style.TextDirection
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
import com.linkedout.app.ui.component.PageGutter
import com.linkedout.app.ui.component.compactCount
import com.linkedout.app.ui.component.contextLine
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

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

    // No top bar and no arrow (Frontr's point 54, LinkedOut's 68): the system back returns, Share and Copy link are among
    // the post's own buttons. The page's ground is painted under the whole app, see MainActivity; the list scrolls full
    // screen with no fade at its top (point 70, Frontr's point 78): every row shows up to the window's top, under the
    // status bar. PostPage turns FloatingFrame's softEdge off, the kit's own switch, as
    // View.setVerticalFadingEdgeEnabled(false)
    // (https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/view/View.java#setVerticalFadingEdgeEnabled).
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
    // (Frontr's :137-176; onBack stays in the route's signature).
    val listState = rememberLazyListState()
    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
    // The page's states cross into each other as the draft shows (the mark, "can't be shown", the post).
    // not ported: CrossfadeSample (the sample's function; its Crossfade is used here, inline)
    // not ported: "Page A", "Page B" (the sample's own pages)
    Box(Modifier.fillMaxSize()) {
        Crossfade(targetState = post != null, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "postPage") { known ->
            if (known && post != null) {
                PostPage(
                    listState = listState,
                    post = post,
                    thread = state.thread,
                    onOpenProfile = onOpenProfile,
                    onOpenPost = onOpenPost,
                    onRetry = viewModel::retryThread,
                    shareLink = viewModel.shareLink(post)
                )
            } else {
                // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                Crossfade(
                    targetState = state.missing,
                    modifier = Modifier.fillMaxSize(),
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "postMissing"
                ) { missing ->
                    Box(Modifier.fillMaxSize()) {
                        if (missing) {
                            val error = (state.thread as? ThreadState.Failed)?.error
                            Text(
                                // The headline, then its one line under it when it has one (Frontr's :160-171).
                                (error as? AppError.PostUnavailable)
                                    ?.present()?.let { listOf(it.headline, it.explanation).filter(String::isNotBlank).joinToString("\n") }
                                    ?: "This post can't be shown\nNot saved on this phone",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.Center).padding(32.dp)
                            )
                        } else {
                            LoadingMark(Modifier.align(Alignment.Center), size = 72.dp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The page itself, the screen's pieces over data handed in (the screenshot test draws it with fixed data): the frame
 * with no fade at its top, rows running under the status bar (point 70), then the conversation. The frame is the one
 * SearchScreen uses; the body is PostDetailScreen's former Scaffold content, as Frontr's PostPage, ported from
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostPage
 * and https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
 * not ported: PostDetailScreen (it is the screen above, kept as this file's own), ReplyCard (it lives in
 * ConversationView below); loadingMore, failedMore and onLoadMore (LinkedIn's guest page has no more-comments partial).
 */
@Composable
internal fun PostPage(
    listState: LazyListState,
    post: Post,
    thread: ThreadState,
    onOpenProfile: (handle: String, kind: AccountKind) -> Unit,
    onOpenPost: (Post) -> Unit,
    onRetry: () -> Unit,
    shareLink: String
) {
    FloatingFrame(
        bottom = navigationBarBottom(),
        scroll = listState,
        softEdge = false,
        top = {}
    ) { padding ->
        ConversationView(
            listState = listState,
            contentPadding = padding,
            post = post,
            thread = thread,
            onOpenProfile = onOpenProfile,
            onOpenPost = onOpenPost,
            onRetry = onRetry,
            shareLink = shareLink
        )
    }
}

/**
 * The post in the middle of its conversation: what it answers above, then
 * the post itself in full, the author's own thread, and the replies.
 */
@Composable
private fun ConversationView(
    listState: LazyListState,
    contentPadding: PaddingValues,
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
            // The post's own page always shows the whole text.
            // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
            limitLines = false,
            modifier = modifier
        )
    }

    // The list under FloatingFrame's padding, the post 16 dp under the status bar (Frontr's ConversationView :271-281).
    val motion = MaterialTheme.motionScheme
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        // Horizontal padding rather than a narrower list, so a drag in the
        // margins of a wide window scrolls too.
        contentPadding = PaddingValues(
            start = LocalReadableInset.current,
            end = LocalReadableInset.current,
            top = PageGutter
        ).plus(contentPadding)
    ) {
        // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/samples/src/main/java/androidx/compose/foundation/samples/LazyDslSamples.kt#AnimateItemSample
        // Every item keeps its key and takes Modifier.animateItem: replies, labels and the single-purpose rows (loading,
        // failed, no replies, more) fade and move in and out as the thread arrives.
        // not ported: AnimateItemSample (the sample's function; its animateItem is used here, on our own items)
        // not ported: Add new item and Shuffle buttons, the list of strings (the sample's own demo)
        val ancestors = conversation?.ancestors.orEmpty()
        if (ancestors.isNotEmpty()) {
            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
            item(key = "earlier") { SectionLabel("Earlier in the conversation", Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())) }
            items(ancestors, key = { "a" + it.id }) { ReplyCard(it, Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())) }
        }

        // The cards of earlier posts carry their own margin; the post sits on the page's gutter (Frontr's :282-300).
        item(key = "main") {
            PostBody(
                modifier = Modifier.padding(horizontal = PageGutter),
                post = post,
                showCounts = settings.showCounts,
                onOpenProfile = onOpenProfile,
                onOpenMedia = { index -> viewing = post to index },
                shareLink = shareLink
            )
        }

        val continuation = conversation?.continuation.orEmpty()
        if (continuation.isNotEmpty()) {
            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
            item(key = "threadlabel") { SectionLabel("Thread", Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())) }
            items(continuation, key = { "t" + it.id }) { ReplyCard(it, Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec())) }
        }

        // What the replies area says, it says centred in the space left, as Frontr's :308-358 (fillParentMaxHeight); the
        // heading "N replies" once, over the replies themselves.
        when (thread) {
            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
            ThreadState.Loading -> item(key = "loading") {
                Row(
                    modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()).fillParentMaxHeight(0.5f).fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LoadingMark(size = 28.dp)
                    Text("Loading replies", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
            is ThreadState.Failed -> item(key = "failed") {
                val presentation = thread.error.present()
                Column(
                    modifier = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()).padding(horizontal = PageGutter).fillParentMaxHeight(0.5f).fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                ) {
                    // A saved post that is gone from LinkedIn: say so plainly. There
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
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                    item(key = "noreplies") {
                        Box(
                            Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()).fillParentMaxHeight(0.5f).fillMaxWidth().padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No replies yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // No heading: the replies are counted once, in the post's row.
                    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
                    chains.forEachIndexed { chainIndex, chain ->
                        chain.forEachIndexed { index, reply ->
                            item(key = "r$chainIndex-${reply.id}") {
                                // Answers inside a chain sit slightly in, so the
                                // exchange reads as one conversation.
                                ReplyCard(reply, Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()).then(if (index > 0) Modifier.padding(start = 24.dp) else Modifier))
                            }
                        }
                    }
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation/src/commonMain/kotlin/androidx/compose/foundation/lazy/LazyItemScope.kt#animateItem
                    item(key = "more") {
                        Box(Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec(), motion.defaultEffectsSpec()).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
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

// On the bare ground: the ink read over the halos.
// https://raw.githubusercontent.com/213YaZ786/Contacts/main/app/src/main/java/com/yaz/contacts/ui/glass/Glass.kt#glassLookOf
// not ported: glassLookOf (in app/src/main/java/com/linkedout/app/ui/glass/Glass.kt#glassLookOf)
@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalGlass.current?.headingTint ?: MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostBody(
    modifier: Modifier = Modifier,
    post: Post,
    showCounts: Boolean,
    onOpenProfile: (handle: String, kind: AccountKind) -> Unit,
    onOpenMedia: (Int) -> Unit,
    shareLink: String
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val downloader: MediaDownloader = koinInject()

    // The post straight on the page (Frontr's :567-571): it is no tap target as a whole, so no zone around it.
        Column(
            modifier = modifier.fillMaxWidth(),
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
                    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostDetailScreen
                    // The same key as the card's avatar: it flies to here.
                    Avatar(url = post.avatarUrl, name = post.authorName, size = 48.dp, sharedKey = post.id)
                    Column {
                        // A name from the network takes its own direction (point 71, as PostCard's NameRow).
                        Text(
                            post.authorName.ifBlank { "@${post.authorHandle}" },
                            style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // The handle takes its own direction (point 72, as MTGA's PostBody, its point 81): its first
                        // strong letter is the handle's, so it reads "@name" in a right-to-left layout too, never "name@".
                        // The full date has its own line under the post, so the handle stands alone here.
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
                        Text(
                            "@${post.authorHandle}",
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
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
                // The text's first strong letter sets its direction, on the page's width (point 71):
                // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
                // The replies are PostCards, which do the same.
                SelectionContainer {
                    Text(
                        annotated,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp,
                            lineHeight = 27.sp,
                            textDirection = TextDirection.Content
                        ),
                        modifier = Modifier.fillMaxWidth()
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

            // One row (Frontr's :684-715): the feed card's StatsRow, called as it is, the counts on the start side, three
            // round actions on the end side; when the line is full the actions drop under the counts, still at the end
            // (the weighted item takes the rest of its line). The replies follow 16 dp under it.
            // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/post/PostDetailScreen.kt#PostBody
            val url = postUrl(post)
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                post.stats?.takeIf { showCounts }?.let { StatsRow(it) }
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Share and copy hand out the post's linkedin.com address.
                    BoldIconButton(onClick = { share(context, shareLink) }) {
                        Icon(LinkedOutIcons.Share, contentDescription = "Share")
                    }
                    // Straight to the LinkedIn app or a browser. Through the app's own link handler
                    // this would land back on this screen.
                    BoldIconButton(onClick = { LinkRouter.openOutside(context, url) }) {
                        Icon(Globe, contentDescription = "Open on LinkedIn")
                    }
                    BoldIconButton(onClick = { copy(context, shareLink) }) {
                        Icon(SettingsIcons.Link, contentDescription = "Copy link")
                    }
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

/**
 * Material public, for Open on LinkedIn (LinkedOutIcons has no globe), from Frontr's icon set, with its build.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/icon/FrontrIcons.kt#Globe
 * not ported: FrontrIcons' other icons (LinkedOutIcons has its own), build's autoMirror (only ArrowBack mirrors).
 */
private val Globe: ImageVector by lazy {
    build(
        "Globe",
        "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM11,19.93" +
            "c-3.95,-0.49 -7,-3.85 -7,-7.93 0,-0.62 0.08,-1.21 0.21,-1.79L9,15v1c0,1.1 0.9,2 2,2v1.93z" +
            "M17.9,17.39c-0.26,-0.81 -1,-1.39 -1.9,-1.39h-1v-3c0,-0.55 -0.45,-1 -1,-1L8,12v-2h2" +
            "c0.55,0 1,-0.45 1,-1L11,7h2c1.1,0 2,-0.9 2,-2v-0.41c2.93,1.19 5,4.06 5,7.41 0,2.08 -0.8,3.97 -2.1,5.39z"
    )
}

/**
 * FrontrIcons' build: a 24 dp icon from one path in a 24 viewport.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/icon/FrontrIcons.kt#build
 */
private fun build(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(
            pathData = PathParser().parsePathString(pathData).toNodes(),
            fill = SolidColor(Color.Black)
        )
    }.build()

/** The post's own address, for "Open on LinkedIn". */
private fun postUrl(post: Post): String =
    ShareLink.forPost(post.authorHandle, post.id, post.permalink)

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
