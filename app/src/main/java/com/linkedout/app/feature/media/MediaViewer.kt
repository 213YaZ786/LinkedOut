package com.linkedout.app.feature.media

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.linkedout.app.core.debug.RequestLog
import com.linkedout.app.core.media.MediaSource
import com.linkedout.app.core.media.VideoCache
import com.linkedout.app.core.media.rememberMediaSource
import com.linkedout.app.core.model.MediaItem
import com.linkedout.app.core.model.MediaType
import com.linkedout.app.data.repository.VideoSources
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.BoldIconButton
import com.linkedout.app.ui.component.FloatingRoundButton
import com.linkedout.app.ui.component.GlassVideo
import com.linkedout.app.ui.component.MediaViewerFrame
import com.linkedout.app.ui.component.SafePlayer
import com.linkedout.app.ui.component.ZoomableImage
import com.linkedout.app.ui.component.rememberMediaPolicy
import com.linkedout.app.ui.icon.LinkedOutIcons
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import androidx.media3.common.MediaItem as PlayableItem

/**
 * Full screen viewer for the media of one post.
 *
 * Swipe sideways between attachments, pinch or double tap to zoom a photo,
 * swipe down (or back) to close, tap to hide the buttons and the player
 * controls. Videos play through Media3 ExoPlayer, GIFs loop muted like on X.
 * The download button saves the current attachment.
 *
 * The frame (dialog, pager, close, tap to hide) is the reader kit's
 * MediaViewerFrame; the pages and the download are this app's.
 */
@Composable
fun MediaViewer(
    /** The post the media belongs to, so a saved copy can be found. */
    postId: String,
    media: List<MediaItem>,
    startIndex: Int,
    onDownload: (MediaItem) -> Unit,
    onDismiss: () -> Unit
) {
    if (media.isEmpty()) return

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // The save button needs the same address the player needed, and for a
    // video opened from a profile that address is not on the item: the
    // profile page names the video and carries only its cover. Resolving
    // it here rather than inside the page means the button no longer
    // depends on whether the player happened to resolve it first.
    val sources: VideoSources = koinInject()
    var resolving by remember { mutableStateOf(false) }

    MediaViewerFrame(
        count = media.size,
        startIndex = startIndex,
        onDismiss = onDismiss,
        actions = { current ->
            FloatingRoundButton(
                icon = LinkedOutIcons.Download,
                label = "Save to Downloads",
                onClick = {
                    if (resolving) return@FloatingRoundButton
                    val item = media[current]
                    if (item.playable || item.sourcePostId == null) {
                        onDownload(item)
                    } else {
                        resolving = true
                        scope.launch {
                            // Cached for the life of the process, so a
                            // video already watched costs no request here.
                            val found = sources.sourceFor(item.sourcePostId)
                            resolving = false
                            if (found == null) {
                                // Saving the cover under a video's name is
                                // worse than saying no: it looks like it
                                // worked until the file is opened.
                                Toast.makeText(
                                    context,
                                    "LinkedIn did not give this video's address",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                onDownload(item.copy(downloadUrl = found, playable = true))
                            }
                        }
                    }
                }
            )
        }
    ) { index, active, onZoomChanged ->
        val item = media[index]
        // The saved copy when there is one, so a post read on the train
        // opens without touching the network.
        // https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/feature/media/MediaViewer.kt#MediaViewer
        val saved = rememberMediaSource(postId, index, item)
        when (item.type) {
            MediaType.PHOTO -> ZoomableImage(model = saved.playback, onZoomChanged = onZoomChanged)
            MediaType.VIDEO, MediaType.GIF -> VideoPage(item = item, saved = saved, active = active)
        }
    }
}

/**
 * One player per page, created when the page is composed and released when
 * it leaves. Plays only while its page is current and the app is in front.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun VideoPage(item: MediaItem, saved: MediaSource, active: Boolean) {
    val context = LocalContext.current
    val log: RequestLog = koinInject()
    val sources: VideoSources = koinInject()
    val videoCache: VideoCache = koinInject()
    val uriHandler = LocalUriHandler.current
    val policy = rememberMediaPolicy()
    val isGif = item.type == MediaType.GIF

    // A video the profile page named without carrying its address. The post's
    // own page has it, so it is fetched here, once, and only because the reader
    // opened this video. Everything below then behaves as if the address had
    // been there all along.
    var fetched by remember(item.downloadUrl) { mutableStateOf<String?>(null) }
    var looking by remember(item.downloadUrl) { mutableStateOf(false) }
    var lost by remember(item.downloadUrl) { mutableStateOf(false) }
    // A saved copy the reader deleted since fails to open: the network
    // address takes over for this page.
    var fellBack by remember(item.downloadUrl, saved.playback) { mutableStateOf(false) }
    // A video saved on the phone plays from its file and never asks the
    // network for its address first.
    val local = saved.offline && !fellBack
    val source = if (local) saved.playback else if (item.playable) item.downloadUrl else fetched

    LaunchedEffect(item.downloadUrl, item.sourcePostId, item.playable, local) {
        if (local || item.playable || item.sourcePostId == null || fetched != null) return@LaunchedEffect
        looking = true
        val found = sources.sourceFor(item.sourcePostId)
        looking = false
        if (found == null) lost = true else fetched = found
    }

    var failed by remember(source) { mutableStateOf(false) }

    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
    // The text while the address is fetched, the failed pane and the player cross into each other as the draft shows.
    // The last address is remembered so the failed pane and the player's exit still have it. The player's lines stay
    // below, unmoved, inside the "Player" branch that closes at the end of this function.
    // not ported: CrossfadeSample (the sample's function; its Crossfade is used here, inline)
    // not ported: "Page A", "Page B" (the sample's own pages)
    var shownSource by remember { mutableStateOf(source) }
    if (source != null) shownSource = source
    val screen = if (source == null) "Fetching" else if (failed) "Failed" else "Player"
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
    Crossfade(targetState = screen, modifier = Modifier.fillMaxSize(), animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) { screen ->
        when (screen) {
            "Fetching" -> Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AsyncImage(
                    model = saved.preview,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    when {
                        looking -> "Fetching the video"
                        lost || item.sourcePostId == null -> "LinkedIn did not give this video"
                        else -> "Fetching the video"
                    },
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
            "Failed" -> shownSource?.let { address ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("This video can't be played here", color = Color.White)
                    BoldButton(onClick = { uriHandler.openUri(address) }, filled = true) {
                        Text("Open in browser")
                    }
                }
            }
            "Player" -> shownSource?.let { source ->

    // On mobile data with Wi-Fi only on, nothing is fetched until the reader
    // taps play. Otherwise the player prepares as soon as the page exists.
    // A saved file costs no data, so "Wi-Fi only" never holds it back.
    var started by remember(source) { mutableStateOf(!policy.hold || local) }
    var tappedPlay by remember(source) { mutableStateOf(false) }
    // GIFs have no sound. Videos follow the setting, and the button below.
    var muted by remember(source) { mutableStateOf(isGif || policy.startMuted) }

    val exo = remember(source) {
        // One cache behind the network, so a video seen online plays again offline.
        SafePlayer.build(context, videoCache.dataSourceFactory()).apply {
            setMediaItem(PlayableItem.fromUri(source))
            if (isGif) repeatMode = Player.REPEAT_MODE_ALL
        }
    }

    DisposableEffect(exo) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (local) {
                    fellBack = true
                    return
                }
                failed = true
                // Recorded with its address. Until now the failure was a
                // boolean and the reason died with it, so "the video does not
                // play" could be a refused request, an unsupported container
                // or a poster image handed to a player. The log now says which.
                log.record(
                    kind = RequestLog.Kind.MEDIA,
                    url = source,
                    outcome = "failed",
                    detail = "${error.errorCodeName}: ${error.message ?: "no message"}" +
                        (error.cause?.let { " / ${it::class.java.simpleName}: ${it.message}" } ?: "")
                )
            }
        }
        exo.addListener(listener)
        onDispose {
            exo.removeListener(listener)
            exo.release()
        }
    }

    LaunchedEffect(exo, started) {
        if (started && exo.playbackState == Player.STATE_IDLE) exo.prepare()
    }

    LaunchedEffect(exo, muted) {
        SafePlayer.sound(exo, !muted)
    }

    // GIFs always loop. Videos start alone only when autoplay is on, or when
    // the reader just tapped play. With autoplay off the controls' own play
    // button does the rest.
    val playsAlone = isGif || policy.autoplay || tappedPlay
    LifecycleResumeEffect(exo, active, started, playsAlone) {
        if (started && exo.playbackState == Player.STATE_IDLE) exo.prepare()
        if (active && started && playsAlone) exo.play()
        onPauseOrDispose { exo.pause() }
    }
    // Out of sight it stops loading too (a paused player goes on downloading); it goes on from the same place.
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) { exo.stop() }

    Box(Modifier.fillMaxSize()) {
        GlassVideo(
            player = exo,
            muted = muted,
            onMutedChange = { muted = it },
            controls = item.type == MediaType.VIDEO && started
        )

        // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedVisibilitySamples.kt#AnimatedVisibilityWithBooleanVisibleParamNoReceiver
        // The Play block fades in and, once started, fades out a little smaller, as the draft shows.
        // not ported: AnimatedVisibilityWithBooleanVisibleParamNoReceiver (the sample's function; its AnimatedVisibility is used here, inline)
        // not ported: the sample's clickable Box toggle and cornerRadius transition (its own demo)
        AnimatedVisibility(
            visible = !started,
            modifier = Modifier.align(Alignment.Center),
            // The fades on the theme's default effects spring, the shrink on its default spatial spring (Suite U19).
            // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
            // The scale at Menu.kt's ClosedScaleTarget:
            // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Menu.kt#DropdownMenuContent
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                scaleOut(MaterialTheme.motionScheme.defaultSpatialSpec(), targetScale = 0.8f)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BoldIconButton(
                    onClick = {
                        started = true
                        tappedPlay = true
                    },
                    modifier = Modifier.size(72.dp)
                ) {
                    Icon(
                        LinkedOutIcons.Play,
                        contentDescription = "Play",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Text(
                    "Mobile data, Wi-Fi only is on",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
            }
            else -> Unit
        }
    }
}
