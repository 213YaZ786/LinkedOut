package com.linkedout.app.ui.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.combinedClickable
import com.linkedout.app.ui.theme.innerZone
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import com.linkedout.app.ui.theme.LocalDisplayPrefs
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import com.linkedout.app.R
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import androidx.compose.runtime.LaunchedEffect
import com.linkedout.app.core.media.rememberMediaSource
import com.linkedout.app.data.repository.VideoSources
import com.linkedout.app.core.model.CommunityNote
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.LinkCard
import com.linkedout.app.core.model.MediaItem
import com.linkedout.app.core.model.MediaType
import com.linkedout.app.core.model.Poll
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostKind
import com.linkedout.app.core.model.SharedDocument
import com.linkedout.app.core.media.SharedDocuments
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.koin.compose.koinInject
import java.util.concurrent.TimeUnit

// Every cross fade and fade of the card reads the theme's default effects spring (Suite U19, 2026-12-03).
// https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme

/**
 * A post, laid out the way a reader expects one: who, when, what, then the
 * media, then the numbers. Media carries its own download control, since
 * saving a picture is the single most common thing people want from a client
 * like this and burying it in a long press is hostile.
 *
 * The card is a [Zone], so it has its own fill and its own rounded corners,
 * and the list needs no rule between two posts. A post that arrived since
 * the last visit wears a small dot, at the end of its name line, until the reader has scrolled past it.
 *
 * The zone drawn twice and the dot of the name line are ported from MTGA's card:
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/ui/component/PostCard.kt#PostCard
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/ui/component/PostCard.kt#NameRow
 */
@Composable
fun PostCard(
    post: Post,
    onClick: () -> Unit,
    onOpenLink: (String) -> Unit,
    onDownload: (MediaItem) -> Unit,
    onOpenMedia: (index: Int) -> Unit = {},
    showStats: Boolean = true,
    unread: Boolean = false,
    /** Already read (ReadPosts): in a feed the text is dimmed; the post's own page leaves it false (point 71). */
    read: Boolean = false,
    /** Opens the author (a person's profile, a company's page) from the name row and the photo; null leaves the header without a tap. */
    onOpenProfile: ((String, AccountKind) -> Unit)? = null,
    /** The words typed in Search, marked in the text; empty marks nothing. */
    marks: String = "",
    /** In a feed a body longer than [MAX_POST_LINES] is cut there with Show more; the post's own page passes false. */
    limitLines: Boolean = true,
    modifier: Modifier = Modifier
) {
    val compact = LocalDisplayPrefs.current.compact
    // A tap opens the post, a long press the pill of actions, see PostActions.
    val tap = rememberHaptics()
    val actions = rememberPostActions(post, onDownload)
    // A long body opened by Show more, kept per post and shared with the long press's copy, as Frontr's PostCard:
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#PostCard
    var expanded by rememberSaveable(post.id) { mutableStateOf(false) }
    // The zone is drawn twice, as MTGA's PostCard draws it (itself as SMS's ThreadScreen.kt draws its bubble:
    // in place, and again as the held copy without click handlers): [outer] places it, [clicks] is what the column
    // answers to. MTGA's third argument, the copy flag, only stops the avatar flying to the opened post, and
    // LinkedOut has no shared element, so it is not ported.
    val zone: @Composable (Modifier, Modifier, Boolean) -> Unit = { outer, clicks, copy ->
    Zone(
        modifier = outer
    ) {
        Column(
            clicks.padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            post.contextLine()?.let { ContextLine(it) }

            // LinkedIn's post: the avatar and the author in a header, then the text on the whole width of the card
            // (the layout validated on a mockup, 2026-11-07). X, Threads and Bluesky keep the text in the column
            // beside the avatar, which is what LinkedOut had.
            // The photo and the name row are the author's tap target, as LinkedIn's own post (ported from PostDetailScreen's
            // header, which opens the author the same way); combinedClickable keeps the long press of the card's menu.
            // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/feature/post/PostDetailScreen.kt#PostDetailScreen
            val headerTap = if (onOpenProfile != null && !copy) {
                Modifier
                    .clip(ShapeDefaults.Large)
                    .combinedClickable(
                        onClick = { tap.tick(); onOpenProfile(post.authorHandle, post.authorKind) },
                        onLongClick = actions::open
                    )
            } else Modifier
            Row(
                modifier = headerTap,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(
                    post.avatarUrl, post.authorName, size = if (compact) 36.dp else 44.dp,
                    sharedKey = if (copy) null else post.id
                )

                NameRow(post, unread, Modifier.weight(1f))
            }

            // A read post's text (point 71), as Infinity's onBindViewHolder (AGPL-3.0, this part stays under it):
            // https://github.com/Docile-Alligator/Infinity-For-Reddit/blob/master/app/src/main/java/ml/docilealligator/infinityforreddit/adapters/PostRecyclerViewAdapter.java#L678-L690
            // `if (mHandleReadPost && post.isRead()) titleTextView.setTextColor(mReadPostTitleColor)`: here the theme's
            // onSurfaceVariant on the text, as Frontr's PostCard sets it on its title and body
            // (https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#PostCard);
            // the name line, the media and the counts keep their colours. A LinkedIn post has no title: its text is the body.
            // not ported: setItemViewBackgroundColor (the card's ground stays the zone's), mDisplaySubredditName's icon
            // load through Glide (the card's Avatar draws the author's picture already), getItem and currentPosition (a
            // list row); Frontr's title, ContentHider and onOpenUser (a LinkedIn post has no title, spoiler or u/ name).
            val readPostTitleColor = if (read) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified
            if (post.text.isNotBlank()) {
                // The words typed in Search marked, as Frontr's PostCard draws its body (rememberMarkedText).
                // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/ui/ui-text/samples/src/main/java/androidx/compose/ui/text/samples/AnnotatedStringBuilderSamples.kt#AnnotatedStringBuilderWithStyleSample
                // The text's first strong letter sets its direction (point 71), as a TextView's firstStrong does:
                // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
                // Unspecified resolves to the layout's Ltr (TextStyle.kt resolveTextDirection). The whole width lets
                // the paragraph's Start put a short Arabic line on the right, as a match_parent TextView does.
                // A long text folded at MAX_POST_LINES, Show more once it overflows, Show less once open: Frontr's
                // PostCard (Magisk's expanded flag, Thunderbird's overflow test, Bluesky's MAX_POST_LINES), posts here
                // reach 3,000 characters.
                // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#PostCard
                var lineCount by remember(post.text) { mutableIntStateOf(0) }
                var hasSupportingTextOverflowed by remember(post.text) { mutableStateOf(false) }
                val showMore = limitLines && showsMoreAction(expanded, lineCount, hasSupportingTextOverflowed)
                // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/src/commonMain/kotlin/androidx/compose/animation/AnimationModifier.kt#animateContentSize
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        rememberMarkedText(post.text, marks),
                        color = readPostTitleColor,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                        overflow = TextOverflow.Clip,
                        maxLines = if (expanded || !limitLines) Int.MAX_VALUE else MAX_POST_LINES,
                        onTextLayout = {
                            lineCount = it.lineCount
                            hasSupportingTextOverflowed = it.hasVisualOverflow
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (showMore) {
                        QuietButton(onClick = { if (!copy) expanded = !expanded }) {
                            Text(if (expanded) "Show less" else "Show more")
                        }
                    }
                }
            }

            if (post.media.isNotEmpty()) {
                MediaBlock(post = post, onDownload = onDownload, onOpen = onOpenMedia)
            }

            post.document?.let { DocumentBlock(it, post.authorHandle) }

            // Nitter's order: poll, link card, quote, then the note.
            post.poll?.let { PollBlock(it) }

            post.card?.let { card ->
                LinkCardBlock(card = card, onClick = { card.url?.let(onOpenLink) })
            }

            post.quoted?.let { quote ->
                QuoteBlock(
                    handle = quote.handle,
                    name = quote.name,
                    text = quote.text,
                    avatarUrl = quote.avatarUrl,
                    note = quote.note,
                    onClick = { onOpenLink(quote.permalink) }
                )
            }

            post.note?.let { NoteBlock(it, maxLines = 6) }

            if (showStats) post.stats?.let { StatsRow(it) }
        }
    }
    }
    // TalkBack says "Read" in the card's state, as the text's colour shows it (Frontr's PostCard, a string here).
    val readState = stringResource(R.string.post_read)
    Box(modifier) {
        // The tracker sits on the zone itself, after the padding, so its bounds are the zone HoldMenu lifts.
        zone(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = PageGutter, vertical = ZoneGap)
                .then(actions.tracker),
            Modifier
                .combinedClickable(onClick = { tap.tick(); onClick() }, onLongClick = actions::open)
                .then(if (read) Modifier.semantics { stateDescription = readState } else Modifier),
            false
        )
        // The copy plays no film of its own: the inline player stays in the card below it.
        PostActionsOverlay(actions) {
            CompositionLocalProvider(LocalInlinePlaying provides null) { zone(Modifier.fillMaxWidth(), Modifier, true) }
        }
    }
}

@Composable
internal fun Avatar(
    url: String?,
    name: String,
    size: Dp = 44.dp,
    /** Post id when this avatar should fly to the opened post, null otherwise. */
    sharedKey: String? = null
) {
    val shape = if (LocalDisplayPrefs.current.squareAvatars) RoundedCornerShape(size * 0.22f) else CircleShape
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#Avatar
    // The avatar flies from the card to the opened post under the key "avatar-" + the post's id (sharedPostElement).
    Box(
        modifier = Modifier
            .size(size)
            .let { if (sharedKey != null) it.sharedPostElement("avatar-$sharedKey") else it }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        // An address that is refused looks the same to the reader as an
        // account with no picture, so both land on the silhouette rather than
        // on an empty circle. The initial was there before and said nothing
        // useful on a repost, where the letter belonged to whoever was quoted.
        var failed by remember(url) { mutableStateOf(false) }
        // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
        // The picture and the silhouette cross into each other when the address is refused, as the draft shows.
        // not ported: CrossfadeSample (the sample's function; its Crossfade is used here, inline)
        // not ported: "Page A", "Page B" (the sample's own pages)
        Crossfade(targetState = url != null && !failed, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "avatarGhost") { screen ->
            if (screen && url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onState = { state -> if (state is AsyncImagePainter.State.Error) failed = true },
                    modifier = Modifier.size(size)
                )
            } else {
                AvatarGhost(size)
            }
        }
    }
}

@Composable
private fun NameRow(post: Post, unread: Boolean, modifier: Modifier = Modifier) {
    // The header's text column, name over handle. LinkedIn puts the headline on the second line: LinkedOut shows
    // the handle and the time there, the headline when the profile parser gives it.
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // A name from the network takes its own direction (point 71, TextDirection.kt#Content as the body).
            Text(
                post.authorName,
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            // Arrived since the last visit and not yet scrolled past. The dot sits on
            // the line it marks, centred on it, as Fossify Messages' unread_count_badge (https://github.com/FossifyOrg/Messages/blob/main/app/src/main/res/layout/item_conversation.xml).
            NewDot(unread, Modifier.padding(start = 8.dp))
        }
        // Handle and time joined with a comma, as AOSP Dialer's CallLogEntryText.java (https://android.googlesource.com/platform/packages/apps/Dialer/+/refs/heads/main/java/com/android/dialer/calllogutils/CallLogEntryText.java).
        // The handle shrinks, the time never does, as Bluesky's PostMeta (flexShrink on the handle, the time whole)
        // https://raw.githubusercontent.com/bluesky-social/social-app/main/src/view/com/util/PostMeta.tsx#PostMeta
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The handle takes its own direction (point 72, as MTGA's NameRow, its point 81): its first strong letter is
            // the handle's, so it reads "@name" in a right-to-left layout too, never "name@". The time after it is the
            // app's own words and keeps the layout's direction.
            // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
            Text(
                "@${post.authorHandle}",
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            // The comma starts the time, outside the clipped handle, which cut its tail (point 71, Frontr's point 62),
            // as Frontr's NameRow sets ", $time" after "u/$author":
            // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#NameRow
            // not ported: NameRow's exactTouch, commentUser and onOpenUser (the whole header opens the profile here),
            // relatedHandle's "u/" line (LinkedIn names the author by its handle).
            Text(
                ", ${relativeTime(post.publishedAtMillis)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
internal fun ContextLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

/** Stands in for a picture or video that waits for a tap on mobile data. */
@Composable
private fun HeldMedia(type: MediaType, modifier: Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            if (type == MediaType.PHOTO) LinkedOutIcons.Download else LinkedOutIcons.Play,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            when (type) {
                MediaType.PHOTO -> "Photo"
                MediaType.GIF -> "GIF"
                MediaType.VIDEO -> "Video"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Mobile data, Wi-Fi only is on",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun MediaBlock(post: Post, onDownload: (MediaItem) -> Unit, onOpen: (Int) -> Unit) {
    // Compact trades some picture for a list that moves faster.
    val ratio = if (LocalDisplayPrefs.current.compact) 2f else 16f / 9f
    val hold = rememberMediaPolicy().hold
    val haptics = rememberHaptics()
    // Only the first video or GIF of the post chosen by the list plays inline.
    val inlineIndex = if (LocalInlinePlaying.current == post.id) {
        post.media.indexOfFirst { it.type != MediaType.PHOTO }
    } else {
        -1
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        post.media.forEachIndexed { index, item ->
            // Wi-Fi only on a metered network: nothing is fetched until the
            // reader taps. One tap loads the preview, the next opens it.
            var revealed by remember(item.previewUrl) { mutableStateOf(false) }
            val waiting = hold && !revealed
            // The saved copy when there is one, so a post read on the train
            // opens with no network. It redraws when a download lands under
            // it: the source is keyed on the store's version.
            // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/ui/component/PostCard.kt#MediaBlock
            val source = rememberMediaSource(post.id, index, item)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(InnerZoneShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    // The placeholder says what waits ("Photo"), TalkBack says what the tap does.
                    .clickable(onClickLabel = if (waiting) "Load" else "Open") { if (waiting) revealed = true else onOpen(index) }
            ) {
                // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
                // The held placeholder and the picture cross into each other on the tap, as the draft shows.
                // not ported: CrossfadeSample (the sample's function; its Crossfade is used here, inline)
                // not ported: "Page A", "Page B" (the sample's own pages)
                Crossfade(targetState = waiting, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "heldMedia") { screen ->
                if (screen) {
                    HeldMedia(item.type, Modifier.fillMaxWidth().aspectRatio(ratio))
                } else {
                    AsyncImage(
                        // The saved copy when there is one, the address
                        // otherwise. A post read offline still shows its
                        // pictures, and a downloaded one costs no request.
                        model = source.preview,
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().aspectRatio(ratio)
                    )
                    if (index == inlineIndex) {
                        // A profile page draws a cover and a play badge for
                        // each video and carries no address for any of them.
                        // The post's own page has it, so the one video the
                        // list has chosen to play asks for it, and only that
                        // one: reading a profile with eight videos used to
                        // mean eight requests at once, against a host that
                        // refuses when it has had enough, for films nobody
                        // may watch. Answers are kept for the run, so
                        // scrolling away and back costs nothing.
                        val sources: VideoSources = koinInject()
                        // A video saved on the phone plays from its file first and
                        // never asks the network for its address.
                        var playing by remember(item.downloadUrl, source.playback) {
                            mutableStateOf(
                                if (source.offline) source.playback else item.downloadUrl.takeIf { item.playable }
                            )
                        }
                        LaunchedEffect(post.id, item.playable, source.offline) {
                            if (playing == null) playing = sources.sourceFor(post.id)
                        }
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedVisibilitySamples.kt#AnimatedVisibilityWithBooleanVisibleParamNoReceiver
                        // The video fades in over its cover instead of popping, as the draft shows.
                        // not ported: AnimatedVisibilityWithBooleanVisibleParamNoReceiver (the sample's function; its AnimatedVisibility is used here, inline)
                        // not ported: the sample's clickable Box toggle, cornerRadius transition and exit (its own demo: the video only fades in)
                        // Package-qualified: the enclosing Column's ColumnScope.AnimatedVisibility must not be picked from inside the Box.
                        androidx.compose.animation.AnimatedVisibility(
                            visible = playing != null,
                            modifier = Modifier.matchParentSize(),
                            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                            exit = ExitTransition.None
                        ) {
                            playing?.let { address ->
                                InlineVideo(
                                    url = address,
                                    onClick = { onOpen(index) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
                }

                if (item.type != MediaType.PHOTO) {
                    Text(
                        item.durationLabel ?: if (item.type == MediaType.GIF) "GIF" else "Video",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .background(
                                MaterialTheme.colorScheme.surface,
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                IconButton(
                    onClick = {
                        // The file will land somewhere the reader cannot see,
                        // so the phone says it has been asked for.
                        haptics.done()
                        onDownload(item)
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .size(32.dp)
                ) {
                    Icon(
                        LinkedOutIcons.Download,
                        contentDescription = "Save to Downloads",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuoteBlock(
    handle: String,
    name: String,
    text: String,
    onClick: () -> Unit,
    avatarUrl: String? = null,
    note: CommunityNote? = null
) {
    Zone(
        onClick = onClick,
        shape = InnerZoneShape,
        color = MaterialTheme.colorScheme.innerZone,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // The person whose words these are, with their own face. The card
            // above shows whoever reposted or reacted, and on a profile that
            // is most of them, so without this the reader sees one picture and
            // two names and has to work out which is which.
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(avatarUrl, name, size = 24.dp)
                PostMeta(handle = handle, displayName = name)
            }
            if (text.isNotBlank()) {
                // The quoted text takes its own direction on the quote's width (point 71, TextDirection.kt#Content).
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            note?.let { NoteBlock(it, maxLines = 3) }
        }
    }
}

// The quote's header as Bluesky's PostMeta lays out a post's author (point 72, MTGA's point 81): the display name and the
// handle are two Texts in a row (a.flex_row, a.align_end), so each takes the direction of its own first strong letter: an
// Arabic name reads from the right and "@handle" stays whole beside it, where one Text "name  @handle" turned the whole
// line right to left. The name is measured first and never shrinks (a.flex_shrink_0) up to 70 % of the row (maxWidth:
// '70%'), the handle takes the rest and shrinks first (flexShrink: 10), each on one line (numberOfLines={1}) with an
// ellipsis. PostMeta writes the handle as the display name when there is none (author.displayName || author.handle), then
// the handle again; here a blank name shows the handle alone. NON_BREAKING_SPACE before the handle becomes a start
// padding, which turns with the layout's direction (a space inside a left-to-right handle would sit on its far side in a
// right-to-left layout).
// https://github.com/bluesky-social/social-app/blob/main/src/view/com/util/PostMeta.tsx#PostMeta
// https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
// In Compose, the row is the card's NameRow as Frontr writes it (a Text then the one that shrinks, weight(1f, fill =
// false), each maxLines = 1 with TextOverflow.Ellipsis, the style copied with its textDirection), and the 70 % is read
// from the incoming constraints as androidx's sample reads maxHeight inside BoxWithConstraints.
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#NameRow
// https://github.com/androidx/androidx/blob/androidx-main/compose/foundation/foundation-layout/samples/src/main/java/androidx/compose/foundation/layout/samples/BoxWithConstraintsSample.kt#BoxWithConstraintsSample
// The style stays the quote's own (labelLarge in onSurfaceVariant, smaller than the card's): PostMeta's text_md,
// font_semi_bold and t.atoms.text are what the card's own NameRow draws for its author.
// Ported from MTGA's PostMeta (its local commit f56fa62).
// not ported: onBeforePressAuthor (the whole quote is one tap that opens it, no profile cache to warm), onBeforePressPost
// (same), PreviewableUserAvatar (showAvatar: QuoteBlock's row draws the face before this one with the app's Avatar, as
// PostMeta sets it outside the name's View, so the 70 % is of the name's row), ProfileBadges (LinkedIn's guest page gives
// no badge), TimeElapsed (a quote carries no date), forceLTR (bidi.ts wraps the name in U+202A and U+202C, each Text takes
// TextDirection.Content instead), sanitizeDisplayName (no moderation labels on LinkedIn), sanitizeHandle (the handle
// comes plain), ProfileHoverCard (no hover on a phone), MaybeLinkText (linkDisabled: not a link of its own), memo
// (Compose skips an unchanged call itself)
// not ported: Ltr, Rtl, ContentOrLtr, ContentOrRtl, Unspecified, valueOf, isSpecified, takeOrElse (the app needs Content
// only; Compose resolves the rest itself)
// not ported: NameRow (this file has its own, only its row of two Texts is taken), BoxWithConstraintsSample (its boxes;
// only maxHeight read inside BoxWithConstraints is taken, as maxWidth)
@Composable
private fun PostMeta(handle: String, displayName: String, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Content)
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    if (displayName.isBlank()) {
        Text("@$handle", style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)
        return
    }
    BoxWithConstraints(modifier) {
        val maxNameWidth = maxWidth * 0.7f
        // a.align_end meets the two on their baseline: an Arabic name's font is taller than the Latin handle's, so their
        // bottoms would leave the handle lower than the name.
        Row {
            Text(
                displayName,
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alignByBaseline().widthIn(max = maxNameWidth)
            )
            Text(
                "@$handle",
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alignByBaseline().weight(1f, fill = false).padding(start = 4.dp)
            )
        }
    }
}

/**
 * A community note, set apart from the post it qualifies. [text] replaces the
 * plain note text when the caller has made its links tappable. The block has
 * no click of its own, so a tap on it in a list still opens the post.
 */
@Composable
internal fun NoteBlock(note: CommunityNote, text: AnnotatedString? = null, maxLines: Int = Int.MAX_VALUE) {
    Zone(
        shape = InnerZoneShape,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(LinkedOutIcons.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Community note", style = MaterialTheme.typography.labelLarge)
            }
            if (text != null) {
                Text(text, style = MaterialTheme.typography.bodyMedium, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
            } else {
                Text(note.text, style = MaterialTheme.typography.bodyMedium, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * A link preview. Large cards put the picture on top, small ones beside the
 * text, as Nitter lays them out. The picture follows the media policy: on a
 * metered network with Wi-Fi only on, nothing is fetched until the reader
 * taps the placeholder, and a tap on the text still opens the link.
 */
@Composable
internal fun LinkCardBlock(card: LinkCard, onClick: () -> Unit) {
    val hold = rememberMediaPolicy().hold
    var revealed by remember(card.imageUrl) { mutableStateOf(false) }
    val image = card.imageUrl
    val waiting = hold && !revealed

    Zone(
        onClick = onClick,
        shape = InnerZoneShape,
        color = MaterialTheme.colorScheme.innerZone,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (card.large || image == null) {
            Column {
                if (image != null) {
                    val ratio = if (LocalDisplayPrefs.current.compact) 2.4f else 1.91f
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(ratio)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
                        // The held image and the picture cross into each other on the tap, as the draft shows.
                        // not ported: CrossfadeSample (the sample's function; its Crossfade is used here, inline)
                        // not ported: "Page A", "Page B" (the sample's own pages)
                        Crossfade(
                            targetState = waiting,
                            modifier = Modifier.matchParentSize(),
                            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                            label = "heldCard"
                        ) { screen ->
                            if (screen) {
                                HeldCardImage(Modifier.matchParentSize().clickable(onClickLabel = "Load") { revealed = true })
                            } else {
                                AsyncImage(
                                    model = image,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                        }
                        if (card.isArticle) ArticleBadge(Modifier.align(Alignment.BottomStart).padding(8.dp))
                    }
                }
                LinkCardText(card, Modifier.padding(12.dp))
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(84.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
                    // The same swap beside the text.
                    // not ported: CrossfadeSample (the sample's function; its Crossfade is used here, inline)
                    // not ported: "Page A", "Page B" (the sample's own pages)
                    Crossfade(
                        targetState = waiting,
                        modifier = Modifier.matchParentSize(),
                        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                        label = "heldCardSide"
                    ) { screen ->
                        if (screen) {
                            HeldCardImage(Modifier.matchParentSize().clickable(onClickLabel = "Load") { revealed = true }, short = true)
                        } else {
                            AsyncImage(
                                model = image,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                    }
                }
                LinkCardText(card, Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
    }
}

/**
 * A shared PDF or slide deck: its cover, its title and its length. A tap
 * opens the file in whatever reads PDFs on the phone, the button beside it
 * saves it to Downloads. Both look the file up at that moment, since its
 * address expires and the manifest that leads to it does not.
 */
@Composable
internal fun DocumentBlock(document: SharedDocument, authorHandle: String) {
    val documents: SharedDocuments = koinInject()
    val haptics = rememberHaptics()
    val hold = rememberMediaPolicy().hold
    var revealed by remember(document.coverUrl) { mutableStateOf(false) }
    val cover = document.coverUrl

    Zone(
        onClick = {
            haptics.tick()
            documents.open(document)
        },
        shape = InnerZoneShape,
        color = MaterialTheme.colorScheme.innerZone,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 72.dp, height = 96.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
                // The held cover and the cover cross into each other on the tap (null: no cover).
                // not ported: CrossfadeSample (the sample's function; its Crossfade is used here, inline)
                // not ported: "Page A", "Page B" (the sample's own pages)
                Crossfade(
                    targetState = if (cover == null) null else hold && !revealed,
                    modifier = Modifier.matchParentSize(),
                    animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                    label = "heldCover"
                ) { screen ->
                    when (screen) {
                        null -> Unit
                        true ->
                            HeldCardImage(Modifier.matchParentSize().clickable(onClickLabel = "Load") { revealed = true }, short = true)
                        false -> AsyncImage(
                            model = cover,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
            }
            Column(
                Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // The document's title from the network takes its own direction (point 71, TextDirection.kt#Content).
                Text(
                    document.title,
                    style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    documentLength(document.pageCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BoldIconButton(onClick = {
                haptics.done()
                documents.save(document, authorHandle)
            }) {
                Icon(LinkedOutIcons.Download, contentDescription = "Save the document")
            }
        }
    }
}

private fun documentLength(pages: Int?): String = when (pages) {
    null -> "PDF"
    1 -> "PDF, 1 page"
    else -> "PDF, $pages pages"
}

@Composable
private fun LinkCardText(card: LinkCard, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // The host said once, as the title when they are equal (point 83),
        // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/ui/component/PostCard.kt#LinkCardText
        card.destination?.takeIf { it != card.title }?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (card.isArticle && card.imageUrl == null) {
            ArticleBadge(Modifier)
        }
        // The page's title and text take their own direction on the card's width (point 71, TextDirection.kt#Content).
        Text(
            card.title,
            style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        card.description?.takeIf { it.isNotBlank() }?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HeldCardImage(modifier: Modifier, short: Boolean = false) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            LinkedOutIcons.Download,
            contentDescription = if (short) "Preview" else null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        if (!short) {
            Text(
                "Preview",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ArticleBadge(modifier: Modifier) {
    Text(
        "Article",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/**
 * A poll, read only. Each choice is a bar filled to its share, the leading
 * one in the accent colour. Voting needs an account, so there is nothing to tap.
 */
@Composable
internal fun PollBlock(poll: Poll) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        poll.options.forEach { option ->
            val fill = if (option.leader) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                // The fill sits in its own box: under matchParentSize the width
                // is fixed, and a fraction would be clamped back to full width.
                Box(Modifier.matchParentSize()) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(option.percent / 100f)
                            .background(fill)
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        option.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (option.leader) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (option.leader) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${option.percent}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (option.leader) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (option.leader) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }
        pollInfo(poll)?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun pollInfo(poll: Poll): String? {
    val votes = poll.votes?.let { if (it == 1L) "1 vote" else "%,d votes".format(it) }
    // Joined with a comma, as AOSP Dialer's CallLogEntryText.java joinSecondaryTextComponents (https://android.googlesource.com/platform/packages/apps/Dialer/+/refs/heads/main/java/com/android/dialer/calllogutils/CallLogEntryText.java).
    return listOfNotNull(votes, poll.status).joinToString(", ").ifBlank { null }
}

@Composable
internal fun StatsRow(stats: com.linkedout.app.core.model.PostStats) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        stats.replies?.let { Stat(LinkedOutIcons.Comment, it) }
        stats.reposts?.let { Stat(LinkedOutIcons.Repost, it) }
        stats.likes?.let { Stat(LinkedOutIcons.Heart, it) }
    }
}

@Composable
private fun Stat(icon: androidx.compose.ui.graphics.vector.ImageVector, value: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            compactCount(value),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

internal fun Post.contextLine(): String? = when {
    isPinned -> "Pinned"
    // The card carries the original author, so this line names whoever put it
    // in front of you. When they added words of their own they are the author
    // instead, the original sits in the quoted card, and there is nothing to
    // announce.
    kind == PostKind.REPOST -> relatedHandle?.let { "Reposted by $it" }
    kind == PostKind.REACTION -> relatedHandle?.let { "Liked by $it" }
    kind == PostKind.REPLY -> relatedHandle?.let { "Replying to @$it" } ?: "Reply"
    else -> null
}

internal fun compactCount(value: Int): String = when {
    value >= 1_000_000 -> "${value / 100_000 / 10.0}M"
    value >= 1_000 -> "${value / 100 / 10.0}K"
    else -> value.toString()
}

/** Compact relative time. Absolute weeks take over past a week. */
internal fun relativeTime(millis: Long): String {
    if (millis <= 0L) return ""
    val delta = System.currentTimeMillis() - millis
    if (delta < 0) return "now"

    val minutes = TimeUnit.MILLISECONDS.toMinutes(delta)
    val hours = TimeUnit.MILLISECONDS.toHours(delta)
    val days = TimeUnit.MILLISECONDS.toDays(delta)

    return when {
        minutes < 1 -> "now"
        minutes < 60 -> "${minutes}m"
        hours < 24 -> "${hours}h"
        days < 7 -> "${days}d"
        else -> "${days / 7}w"
    }
}

/** Bluesky's MAX_POST_LINES: a feed's card shows at most this many lines of a post's text before Show more. */
// https://github.com/bluesky-social/social-app/blob/main/src/lib/constants.ts#MAX_POST_LINES
// not ported: FEEDBACK_FORM_URL, GIF_KLIPY_FEATURED, GIF_KLIPY_SEARCH (platform: Bluesky's own services)
// not ported: IS_PROD_SERVICE, IS_TEST_USER (platform: Bluesky's own accounts)
// not ported: LINK_FAVICON_PROXY, LINK_META_PROXY (platform: Bluesky's own proxies)
// not ported: PROD_DEFAULT_FEED, STAGING_DEFAULT_FEED (platform: Bluesky's own feeds)
const val MAX_POST_LINES = 25

/**
 * Whether a card's text carries its action: folded only when the text overflows its [MAX_POST_LINES], opened while
 * the whole text is longer than the limit.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/PostCard.kt#showsMoreAction
 * https://github.com/thunderbird/thunderbird-android/blob/main/feature/notification/api/src/androidMain/kotlin/net/thunderbird/feature/notification/api/ui/BannerInlineNotificationListHost.kt#BannerInlineItem
 * not ported: BannerInlineItem (platform: its banner, actions and test tags; only its overflow test is taken)
 */
internal fun showsMoreAction(
    expanded: Boolean,
    lineCount: Int,
    hasSupportingTextOverflowed: Boolean,
    limit: Int = MAX_POST_LINES
): Boolean =
    if (expanded) lineCount > limit else hasSupportingTextOverflowed
