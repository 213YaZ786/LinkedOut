package com.linkedout.app.feature.jobs

import android.content.Intent
import android.provider.CalendarContract
import com.linkedout.app.feature.feed.startOrSay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material3.LocalContentColor
import com.linkedout.app.ui.component.LoadingMark
import com.linkedout.app.ui.component.navigationBarBottom
import com.linkedout.app.ui.component.statusBarTop
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import com.linkedout.app.core.link.LinkRouter
import com.linkedout.app.core.link.LinkedInLink
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.JobDetail
import com.linkedout.app.data.marks.SavedJobs
import org.koin.compose.koinInject
import com.linkedout.app.data.linkedin.JobsParser
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.FloatingFrame
import com.linkedout.app.ui.component.FloatingTop
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.BoldIconButton
import com.linkedout.app.ui.component.ErrorPanel
import com.linkedout.app.ui.component.Zone
import com.linkedout.app.ui.component.ZoneGap
import com.linkedout.app.ui.component.LABEL_CONTRAST
import com.linkedout.app.ui.component.readableOver
import com.linkedout.app.ui.component.washedGround
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.theme.zone
import com.linkedout.app.ui.component.PageGutter
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.koin.androidx.compose.koinViewModel

/**
 * One offer: who, where, what kind of contract, and the whole description,
 * read from its guest page. Applying happens on LinkedIn, which is where the
 * button leads, outside the app.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun JobDetailScreen(
    id: String,
    onBack: () -> Unit,
    onOpenCompany: (handle: String, kind: AccountKind) -> Unit,
    viewModel: JobDetailViewModel = koinViewModel(),
    savedJobs: SavedJobs = koinInject()
) {
    val state by viewModel.state.collectAsState()
    val saved by savedJobs.saved.collectAsState()
    LaunchedEffect(id) { viewModel.load(id) }
    val offer = state.detail
    val kept = offer != null && saved.isSaved(offer.id)
    JobDetailContent(
        id = id,
        state = state,
        kept = kept,
        onToggleSave = { if (offer != null) savedJobs.toggle(offer) },
        onRetry = { viewModel.load(id, force = true) },
        onOpenCompany = onOpenCompany
    )
}

/**
 * [JobDetailScreen]'s page without its view model and saved offers store, as SearchContent beside SearchScreen, so the
 * screenshot test draws the real screen. Ported from LinkedOut's own
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/jobs/JobDetailScreen.kt#JobDetailScreen
 * "Offer" bare and pinned in FloatingFrame's top, the page scrolling under it and fading out (LinkedOut's
 * SearchScreen.kt:139-144), from Frontr's
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/search/SearchScreen.kt#SearchScreen
 * No bar and no arrow: the system back leaves the page. Save left the bar for the offer's own row of actions (Head).
 * not ported: SearchScreen (Frontr's search page: only its frame and pinned title are taken).
 * not ported: JobDetailScreen's ScreenBanner and BannerAction (the bar is gone, the title is FloatingTop's).
 */
@Composable
internal fun JobDetailContent(
    id: String,
    state: JobDetailUiState,
    kept: Boolean,
    onToggleSave: () -> Unit,
    onRetry: () -> Unit,
    onOpenCompany: (String, AccountKind) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    FloatingFrame(
        bottom = 24.dp + navigationBarBottom(),
        scroll = listState,
        softEdge = true,
        top = { FloatingTop("Offer") }
    ) { padding ->
    // The loading mark, the failure and the offer cross, as the draft's "state" case.
    // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/CrossfadeSample.kt#CrossfadeSample
    // not ported: crossfadeSample (the sample's function; its Text pages are the screen's own states here)
    // not ported: "A" and "B" (the sample's own pages)
    val screen = when {
        state.loading -> "Loading"
        state.detail == null -> "Failed"
        else -> "Offer"
    }
    // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
    Crossfade(targetState = screen, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()) { contentState ->
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = LocalReadableInset.current,
            end = LocalReadableInset.current,
            top = padding.calculateTopPadding(),
            bottom = padding.calculateBottomPadding()
        )
    ) {
        val detail = state.detail
        when (contentState) {
            "Loading" -> item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    LoadingMark(size = 72.dp)
                }
            }
            "Failed" -> item(key = "error") {
                // Centred in the room under the header, nothing is under it (half the list's height, as a profile's error).
                // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#FeedScreen
                // not ported: FeedScreen (the screen is Frontr's own; only the error's half height is taken)
                Column(
                    Modifier.fillParentMaxHeight(1f).padding(horizontal = PageGutter, vertical = ZoneGap),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
                ) {
                    state.error?.let { ErrorPanel(error = it, onRetry = onRetry) }
                    // The page itself may still open in a browser.
                    BoldButton(onClick = { LinkRouter.openOutside(context, JobsParser.jobUrl(id)) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Open on LinkedIn")
                    }
                }
            }
            // The offer may be gone from the state while its screen is still fading out: nothing is drawn then.
            else -> if (detail != null) {
                item(key = "head") {
                    Head(
                        detail,
                        kept = kept,
                        onApply = { LinkRouter.openOutside(context, detail.url) },
                        onToggleSave = onToggleSave,
                        onAddToCalendar = { startOrSay(context, createCalendarEventIntent(detail), "No calendar app") },
                        onOpenCompany = onOpenCompany
                    )
                }
                if (detail.criteria.isNotEmpty()) item(key = "criteria") { Criteria(detail.criteria) }
                if (detail.description.isNotBlank()) item(key = "description") { Description(detail.description) }
            }
        }
    }
    }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Head(
    detail: JobDetail,
    kept: Boolean,
    onApply: () -> Unit,
    onToggleSave: () -> Unit,
    onAddToCalendar: () -> Unit,
    onOpenCompany: (handle: String, kind: AccountKind) -> Unit
) {
    // The company is a tap when its address is a page the app shows (a company, a school or a showcase page); the
    // page's kind rides with the handle, as Accounts opens a profile. Otherwise it stays plain text.
    val company = LinkedInLink.parse(detail.companyUrl) as? LinkedInLink.Company
    // The company's name in the raw accent measured 4.22 on the washed ground. Its colour is taken by its ratio against
    // what lies under it: the ground, its wash from the top, the card, and the chip's own tint when it is a tap. The
    // accent is kept while it reaches 4.5, else its on colour, which keeps the hue.
    // https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/ui/component/ZoneSurface.kt#readableOver
    // not ported: readableOver (in https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/main/java/com/linkedout/app/ui/component/ZoneSurface.kt#readableOver)
    val glass = LocalGlass.current
    val scheme = MaterialTheme.colorScheme
    val card = if (glass == null) scheme.zone else washedGround(
        glass.halos.fold(glass.ground) { under, halo -> washedGround(under, halo.color) },
        glass.zoneTint
    )
    val chipTint = scheme.primary.copy(alpha = 0.12f)
    val companyColor = readableOver(
        if (company != null) washedGround(card, chipTint) else card,
        scheme.primary, scheme.onPrimaryContainer, LABEL_CONTRAST, third = scheme.onSurface
    )
    Zone(Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = ZoneGap)) {
        Column(
            Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Centred: the offer's name and owner are data, not rows of a list.
            Text(detail.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            if (detail.company.isNotBlank()) {
                if (company != null) {
                    // A small zone of its own, so that it reads as a tap (the validated mockup).
                    Zone(
                        shape = CircleShape,
                        color = chipTint,
                        onClick = { onOpenCompany(company.slug, AccountKind.ofSegment(company.segment)) }
                    ) {
                        Text(
                            detail.company,
                            style = MaterialTheme.typography.titleMedium,
                            color = companyColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    Text(detail.company, style = MaterialTheme.typography.titleMedium, color = companyColor, textAlign = TextAlign.Center)
                }
            }
            // Joined with a comma, as AOSP Dialer's CallLogEntryText.java joinSecondaryTextComponents (https://android.googlesource.com/platform/packages/apps/Dialer/+/refs/heads/main/java/com/android/dialer/calllogutils/CallLogEntryText.java).
            Text(
                listOfNotNull(detail.location.takeIf { it.isNotBlank() }, detail.postedAgo, detail.applicants.takeIf { it.isNotBlank() })
                    .joinToString(", "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            // One row of the offer's actions, as the post page's row of round actions (PostDetailScreen.kt:513-534):
            // Apply, then Save, the bookmark that was in the bar, in the accent while the offer is kept. A flow, so Save
            // drops under Apply at 200 % text or on a narrow phone instead of being cut.
            FlowRow(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                BoldButton(onClick = onApply, filled = true) {
                    Text("View and apply on LinkedIn", textAlign = TextAlign.Center)
                }
                // Save fades and scales in as the offer arrives, as it did in the bar, and its tint goes between the
                // button's colour and the accent instead of switching.
                // https://github.com/androidx/androidx/blob/androidx-main/compose/animation/animation/samples/src/main/java/androidx/compose/animation/samples/AnimatedVisibilitySamples.kt#AnimatedVisibilityWithBooleanVisibleParamNoReceiver
                // not ported: animatedVisibilityWithBooleanVisibleParamNoReceiver (the sample's function: its clickable Box,
                // the visible toggle and the corner radius transition are the sample's own demo)
                val visible = remember { MutableTransitionState(false) }.apply { targetState = true }
                AnimatedVisibility(
                    visibleState = visible,
                    // The scale on the theme's default spatial spring, as Frontr's NavHost scaleIn.
                    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/navigation/FrontrApp.kt#FrontrNavHost
                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                        scaleIn(initialScale = 0.8f, animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
                    exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                        scaleOut(targetScale = 0.8f, animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec())
                ) {
                    BoldIconButton(onClick = onToggleSave) {
                        // https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/MotionScheme.kt#MotionScheme
                        val tint by animateColorAsState(
                            if (kept) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                            label = "savedTint"
                        )
                        Icon(LinkedOutIcons.Bookmark, contentDescription = if (kept) "Saved" else "Save", tint = tint)
                    }
                }
                // Add to calendar beside Save (point 92): the calendar app asks the time and saves.
                BoldIconButton(onClick = onAddToCalendar) {
                    Icon(LinkedOutIcons.CalendarAddOnRounded, contentDescription = "Add to calendar")
                }
            }
        }
    }
}

// The calendar app's new event, as Google's ad kit builds it for a create-calendar-event request (only the intent's
// lines): ACTION_INSERT on the events' address with the title, the description and the location, here "Apply: <offer>,
// <company>", the offer's address and its place. No time is given, so the calendar app asks for it (point 92).
// https://github.com/google/google-ctf/blob/master/2020/quals/pwn-app-ads/app/ads-impl/src/main/java/com/ads/sdk/impl/webview/AdWebViewClient.java#L73-L79
// not ported: the begin and end times (point 92)
internal fun createCalendarEventIntent(detail: JobDetail): Intent {
    val title = listOf(detail.title, detail.company).filter { it.isNotBlank() }.joinToString(", ", prefix = "Apply: ")
    val description = detail.url
    val location = detail.location
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, title)
        .putExtra(CalendarContract.Events.DESCRIPTION, description)
    if (location.isNotBlank()) {
        intent.putExtra(CalendarContract.Events.EVENT_LOCATION, location)
    }
    return intent
}

@Composable
private fun Criteria(criteria: List<Pair<String, String>>) {
    Zone(Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = ZoneGap)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            criteria.forEach { (label, value) ->
                Column {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun Description(text: String) {
    Zone(Modifier.fillMaxWidth().padding(horizontal = PageGutter, vertical = ZoneGap)) {
        SelectionContainer {
            Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
        }
    }
}
