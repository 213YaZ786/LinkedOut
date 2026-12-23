package com.linkedout.app.feature.connection

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.rememberLazyListState
import com.linkedout.app.ui.component.FloatingFrame
import com.linkedout.app.ui.component.FloatingTop
import com.linkedout.app.ui.component.PageGutter
import com.linkedout.app.ui.component.ZoneSurface
import com.linkedout.app.ui.component.navigationBarBottom
import com.linkedout.app.navigation.LocalReadableInset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import com.linkedout.app.ui.component.pageCanScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.linkedout.app.core.network.HostThrottle
import com.linkedout.app.data.linkedin.LinkedInHost
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.koin.compose.koinInject

/**
 * What this app talks to, and whether it is currently allowed to.
 *
 * This replaces Diagnostics, which existed to compare a pool of interchangeable
 * servers and pick a healthy one. There is no pool now and nothing to choose
 * between, so there is no health to report in that sense. What is worth showing
 * is the opposite: that there is exactly one host, named, and that nothing else
 * is contacted.
 *
 * Deliberately thin for now. The guest gateway is the next piece of work, and
 * its state, whether the referrer retry was needed and whether the offscreen
 * browser had to take over, is what belongs on this screen once it exists.
 */
private const val PAUSE_TICK_MS = 1_000L

// "Connection" bare and pinned in FloatingFrame's top, the page scrolling under it and fading out, as LinkedOut's
// SearchScreen.kt:139-144, from Frontr's
// https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
// No bar and no arrow: the system back leaves the page (onBack stays for the NavHost). The bar had no action to move.
// The throttle is a parameter so the screenshot test draws the real screen with a pause set.
// not ported: SearchScreen's field, results, MediaViewer and focusRequester (Connection has one pane of state).
@Composable
fun ConnectionScreen(onBack: () -> Unit, throttle: HostThrottle = koinInject()) {
    // The pause is watched while the screen shows and ends on its own: a value produced from the throttle, ticking until
    // the cooldown is over, so "Paused after a rate limit" leaves when the pause ends.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/runtime/runtime/samples/src/main/java/androidx/compose/runtime/samples/ProduceStateSamples.kt#ProduceState
    // not ported: ProduceStateSampleViewModel, Person, UiState (the sample's own model, here the throttle is the source)
    // not ported: ProduceStateAwaitDispose (the sample's second function; the throttle has no observer to dispose)
    val cooldownMs by produceState(throttle.cooldownRemainingMs(LinkedInHost.HOST), throttle) {
        while (true) {
            value = throttle.cooldownRemainingMs(LinkedInHost.HOST)
            if (value <= 0L) break
            delay(value.coerceAtMost(PAUSE_TICK_MS))
        }
    }

    val listState = rememberLazyListState()
    FloatingFrame(
        bottom = navigationBarBottom(),
        scroll = listState,
        softEdge = true,
        top = { FloatingTop("Connection") }
    ) { padding ->
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        // Horizontal padding rather than a narrower list, so a drag in
        // the margins of a wide window scrolls too.
        contentPadding = PaddingValues(
            start = LocalReadableInset.current,
            end = LocalReadableInset.current,
            top = padding.calculateTopPadding(),
            bottom = padding.calculateBottomPadding()
        )
    ) {
        item(key = "host") {
        Column(
            // One side gutter, PageGutter, as every page; the title's row above starts on the same line.
            modifier = Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ZoneSurface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("LinkedIn", style = MaterialTheme.typography.titleMedium)
                    // "Ready" and "Paused after a rate limit" cross through nothing, the draft's "pill" case: the old text
                    // out in 90 ms, the new one in after it, never clipped while the size changes.
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedContentSamples.kt#SimpleAnimatedContentSample
                    // not ported: simpleAnimatedContentSample (the sample's function; its AnimatedContent is used inline)
                    // not ported: foo, bar, baz (the sample's own demo functions)
                    val contentState = if (cooldownMs > 0) {
                        "Paused after a rate limit"
                    } else {
                        "Ready"
                    }
                    // The old line out on the theme's fast effects spring, the new one in on its default effects spring
                    // (Suite U19, 2026-12-03).
                    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                    val motionScheme = MaterialTheme.motionScheme
                    AnimatedContent(
                        contentState,
                        transitionSpec = {
                            (fadeIn(motionScheme.defaultEffectsSpec()) togetherWith fadeOut(motionScheme.fastEffectsSpec()))
                                .using(SizeTransform(clip = false, sizeAnimationSpec = { _, _ -> motionScheme.defaultSpatialSpec() }))
                        }
                    ) {
                        Text(text = it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            // The host, the selector set and how pages are read go to the activity log, never on the page (the user,
            // 2026-12-02, "ban, remove, everywhere").
        }
        }
    }
    }
}
