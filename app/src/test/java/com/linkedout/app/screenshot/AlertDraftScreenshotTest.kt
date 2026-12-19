package com.linkedout.app.screenshot

import androidx.compose.runtime.Composable
import com.linkedout.app.core.common.AppError
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.feature.timeline.TimelineScreen
import com.linkedout.app.ui.component.FailureDialog
import org.junit.Before
import org.junit.Test

/**
 * Home after a tap on the red triangle (requests.md points 11 and 94), drawn by the app's own TimelineScreen over its
 * followed accounts, and over it the app's own dialog, the reader kit's FailureDialog (ui/component/FailureDialog.kt), as
 * TimelineScreen.kt calls it, site = "LinkedIn", item = "profile", items = "profiles". One pane centred over Home
 * (ZoneAlertDialog's BlurBehind), its title from the blame most failed profiles share (core/common/AppError.kt, Blame),
 * the count alone, Close and Try again; no profile listed. The dialog is a real window, so every picture is the window's,
 * as Roborazzi's WindowCaptureTest takes it (ScreenshotBase's capture with window = true).
 * https://github.com/takahirom/roborazzi/blob/main/sample-android/src/test/java/com/github/takahirom/roborazzi/sample/WindowCaptureTest.kt#WindowCaptureTest
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/AlertDraftScreenshotTest.kt#AlertDraftScreenshotTest
 * Pictures: alert_centre_host (Blame.HOST, "LinkedIn is blocking guests") and alert_centre_offline (Blame.DEVICE,
 * "You are offline").
 * not ported: the drafts' Screen, HeaderRow and AlertAction (point 94: a copy of Home's top, the capsule being the app's
 * own TimelineScreen's now), Frontr's HomeBehind and alert_now, captureEdgeWindow
 */
class AlertDraftScreenshotTest : RealScreenBase() {

    @Before
    fun followed() {
        follow("sundarpichai", "Sundar Pichai", AccountKind.PERSON, "Main", "CEO at Google and Alphabet")
        follow("microsoft", "Microsoft", AccountKind.COMPANY, "Tech", "Software Development")
        marksReady()
    }

    // Twelve of the forty followed profiles failed. Blame.HOST: LinkedIn refused or asked to slow down.
    private val hostErrors = List(4) { AppError.RateLimited(host = "www.linkedin.com", retryAfterSeconds = 60) } +
        List(4) { AppError.ClientRefused(host = "www.linkedin.com", status = 999) } +
        List(4) { AppError.ServerError(host = "www.linkedin.com", status = 503) }

    // Blame.DEVICE: no network at all, no profile is to blame.
    private val offlineErrors = List(3) { AppError.Offline }

    @Test
    fun alertCentreHost() = capture("alert_centre_host", window = true, interact = awaiting("update number 1.")) {
        Home()
        Failure(hostErrors)
    }

    @Test
    fun alertCentreOffline() = capture("alert_centre_offline", window = true, interact = awaiting("update number 1.")) {
        Home()
        Failure(offlineErrors)
    }

    @Composable
    private fun Home() = TimelineScreen(
        onOpenAccounts = {}, onOpenPost = {}, onOpenSearch = {}, onOpenFolders = {}, onOpenProfile = { _, _ -> }
    )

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
}
