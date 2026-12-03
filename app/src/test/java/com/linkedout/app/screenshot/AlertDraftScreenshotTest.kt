package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.common.AppError
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
import com.linkedout.app.ui.component.BannerAction
import com.linkedout.app.ui.component.FailureDialog
import com.linkedout.app.ui.component.GlassTarget
import com.linkedout.app.ui.component.MenuPill
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.glass.glassZone
import com.linkedout.app.ui.icon.LinkedOutIcons
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Home after a tap on the red triangle, drawn by the app's own dialog: the reader kit's FailureDialog
 * (ui/component/FailureDialog.kt), as TimelineScreen.kt calls it, site = "LinkedIn", item = "profile",
 * items = "profiles". One pane centred over Home (ZoneAlertDialog's BlurBehind), its title from the blame most failed
 * profiles share (core/common/AppError.kt, Blame), the count alone, Close and Try again; no profile listed. The dialog
 * is a real window, so every picture is the window's, as Roborazzi's WindowCaptureTest takes it (ScreenshotBase's
 * capture with window = true).
 * https://github.com/takahirom/roborazzi/blob/main/sample-android/src/test/java/com/github/takahirom/roborazzi/sample/WindowCaptureTest.kt#WindowCaptureTest
 * As Frontr's AlertDraftScreenshotTest draws it now.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/AlertDraftScreenshotTest.kt#AlertDraftScreenshotTest
 * Pictures: alert_centre_host (Blame.HOST, "LinkedIn is blocking guests") and alert_centre_offline (Blame.DEVICE,
 * "You are offline").
 * not ported: Frontr's HomeBehind and alert_now (LinkedOut draws its capsule's Home once), captureEdgeWindow (no
 * edge picture was kept for this draft); the old AlertOverScreen, AlertPane, the stack blur and the dialog's widths (a
 * copy of the pane, its blur and dim drawn by hand: the real dialog's window and BlurBehind draw them).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class AlertDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The card writes the age against the clock, so the posts are dated from it.
    private val now = System.currentTimeMillis()

    private val unread = Post(
        id = "7392000000000000001",
        authorHandle = "sundarpichai",
        authorName = "Sundar Pichai",
        text = "Excited to share what the team has been building this year. More soon.",
        publishedAtMillis = now - 2 * 60 * 60 * 1000,
        permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
        stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
    )

    private val read = Post(
        id = "7392000000000000002",
        authorHandle = "microsoft",
        authorName = "Microsoft",
        text = "Three things we learned shipping accessibility features to a billion people.",
        publishedAtMillis = now - 26 * 60 * 60 * 1000,
        permalink = "https://www.linkedin.com/posts/microsoft_activity-7392000000000000002-efgh",
        stats = PostStats(replies = 41, reposts = 97, likes = 2_100)
    )

    // Twelve of the forty followed profiles failed. Blame.HOST: LinkedIn refused or asked to slow down.
    private val hostErrors = List(4) { AppError.RateLimited(host = "www.linkedin.com", retryAfterSeconds = 60) } +
        List(4) { AppError.ClientRefused(host = "www.linkedin.com", status = 999) } +
        List(4) { AppError.ServerError(host = "www.linkedin.com", status = 503) }

    // Blame.DEVICE: no network at all, no profile is to blame.
    private val offlineErrors = List(3) { AppError.Offline }

    @Test
    fun alertCentreHost() = capture("alert_centre_host", window = true) {
        Screen()
        Failure(hostErrors)
    }

    @Test
    fun alertCentreOffline() = capture("alert_centre_offline", window = true) {
        Screen()
        Failure(offlineErrors)
    }

    // TimelineScreen.kt's call: forty profiles followed.
    @Composable
    private fun Failure(failed: List<AppError>) {
        FailureDialog(
            failed = failed,
            followed = 40,
            silentDownloads = false,
            site = "LinkedIn",
            onRetry = {},
            onDismiss = {},
            item = "profile",
            items = "profiles"
        )
    }

    // BannerAction in glass draws its icon in the accent and ignores [tint]; for the draft the alert is a faithful copy
    // of its glass branch whose icon takes the error colour (see HomeTopDraftScreenshotTest).
    @Composable
    private fun AlertAction(onClick: () -> Unit) {
        val glass = LocalGlass.current
        GlassTarget(Modifier) {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = if (glass == null) MaterialTheme.colorScheme.errorContainer else Color.Transparent,
                modifier = if (glass == null) Modifier else Modifier.glassZone(CircleShape, glass, lens = 1f)
            ) {
                Box(Modifier.size(BannerActionSize), contentAlignment = Alignment.Center) {
                    Icon(
                        LinkedOutIcons.Warning,
                        contentDescription = "What went wrong",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    // The header, then the posts (the first of them is the list's first item).
    @Composable
    private fun Screen() {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            HeaderRow()
            Spacer(Modifier.height(4.dp))
            PostCard(post = unread, onClick = {}, onOpenLink = {}, onDownload = {}, unread = true)
            PostCard(post = read, onClick = {}, onOpenLink = {}, onDownload = {})
        }
    }

    // Variant c: a slot, the feed pill with the age beside it, a slot; the alert at the left, Search at the right.
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun HeaderRow() {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = BannerActionSize + 16.dp)
                .padding(horizontal = 16.dp, vertical = BannerGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(BannerActionSize), contentAlignment = Alignment.Center) { AlertAction(onClick = {}) }
            Box(Modifier.weight(1f).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    MenuPill(
                        icon = LinkedOutIcons.Folder,
                        label = "All",
                        expanded = false,
                        trailingIcon = LinkedOutIcons.ExpandMore,
                        onClick = {}
                    )
                    Text(
                        "Updated 1h ago",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(Modifier.size(BannerActionSize), contentAlignment = Alignment.Center) {
                BannerAction(icon = LinkedOutIcons.Search, label = "Search saved posts", onClick = {})
            }
        }
    }

    // ScreenBanner's BannerGap and BannerActionSize (private there).
    private val BannerGap = 8.dp
    private val BannerActionSize = 44.dp
}
