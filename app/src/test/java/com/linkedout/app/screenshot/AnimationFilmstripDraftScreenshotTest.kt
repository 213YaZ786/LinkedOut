package com.linkedout.app.screenshot

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect as AndroidRect
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.feature.accounts.AccountCard
import com.linkedout.app.feature.accounts.AccountRow
import com.linkedout.app.feature.accounts.FolderZone
import com.linkedout.app.feature.feed.FollowButton
import com.linkedout.app.feature.timeline.TimelineFooter
import com.linkedout.app.feature.timeline.TimelineUiState
import com.linkedout.app.ui.component.Zone
import com.linkedout.app.ui.component.ZoneGap
import com.linkedout.app.ui.glass.glassGround
import com.linkedout.app.ui.glass.rememberGlassLook
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Motion shown in a still (requests.md points 29, 30 and 94): a filmstrip per case, the test clock stopped
 * (mainClock.autoAdvance = false), advanced to each instant, each frame captured with captureToImage, as the compose
 * testing guide does for animations
 * https://developer.android.com/develop/ui/compose/testing/time-manipulation
 * and joined in one bitmap saved with Roborazzi's Bitmap capture. One row, the app's own composable: anim_follow_draft
 * (FollowButton, Follow to Following), anim_footer_draft (TimelineFooter, the older page loaded), anim_folders_draft
 * (FolderZone open, an account filed in it) and anim_rows_draft (AccountCard's rows in the list's LazyColumn, one leaves and
 * one comes in, each with the Modifier.animateItem() AccountsScreen gives it).
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/test/java/com/mtga/app/screenshot/AnimationFilmstripDraftScreenshotTest.kt#AnimationFilmstripDraftScreenshotTest
 * not ported: the drafts' "today" rows and their proposed copies (Follow, Footer, FooterContent, FolderRow, Rows, Swap,
 * fadeThrough, MarkStandIn, Account: point 94, copies of pieces the app now draws itself), and the cases alert, clear,
 * state, count, pill, viewer and placeholder with their pictures anim_{alert,clear,state,count,pill,viewer,placeholder}_draft
 * (platform: each is an inline branch of a screen driven by a view model, a network state or the media player, with no
 * composable of its own to draw from fixed data; LoadingMark does not draw on Robolectric, so the footer's loading frame
 * shows its room only)
 */
@OptIn(ExperimentalRoborazziApi::class, ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class AnimationFilmstripDraftScreenshotTest : ScreenshotBase() {

    private val standard = listOf(0, 50, 100, 150, 200, 300, 450)

    private val options = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f)
    )

    private var pictures = 0

    // One row: the piece composed on a fixed stage, the change triggered ([go] true), a frame at each instant.
    private fun row(
        night: Boolean,
        times: List<Int>,
        width: Int,
        height: Int,
        content: @Composable (go: Boolean) -> Unit
    ): List<Bitmap> {
        val go = mutableStateOf(false)
        val picture = pictures++
        compose.mainClock.autoAdvance = false
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                // The app's own frame, as MainActivity and ScreenshotBase draw it.
                LinkedOutSurface(Settings(themeMode = if (night) ThemeMode.DARK else ThemeMode.LIGHT), dynamicColor = false) {
                    androidx.compose.runtime.key(picture) {
                        // The stage is a fixed sample, not the app's root: its own ground, sized to it, keeps every
                        // picture's ambient light where it was.
                        val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                        Box(
                            Modifier
                                .testTag("stage")
                                .size(width.dp, height.dp)
                                .clipToBounds()
                                .glassGround(look, MaterialTheme.colorScheme.background)
                        ) { content(go.value) }
                    }
                }
            }
        }
        compose.waitForIdle()
        // The first composition and its enter animations settle on the stopped clock before the change.
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.runOnIdle { go.value = true }
        val frames = mutableListOf<Bitmap>()
        var elapsed = 0
        times.forEach { t ->
            compose.mainClock.advanceTimeBy((t - elapsed).toLong())
            elapsed = t
            frames += compose.onNodeWithTag("stage").captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        }
        compose.mainClock.autoAdvance = true
        return frames
    }

    // The frames joined, the ms under each.
    private fun sheet(name: String, night: Boolean, times: List<Int>, frames: List<Bitmap>) {
        val scale = 0.6f
        val w = (frames[0].width * scale).toInt()
        val h = (frames[0].height * scale).toInt()
        val ms = 40
        val gap = 12
        val sheet = Bitmap.createBitmap((w + gap) * times.size + gap, h + ms + gap, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        canvas.drawColor(if (night) 0xFF000000.toInt() else 0xFFFFFFFF.toInt())
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (night) 0xFFFFFFFF.toInt() else 0xFF000000.toInt(); textSize = 26f }
        val smooth = Paint(Paint.FILTER_BITMAP_FLAG)
        frames.forEachIndexed { i, frame ->
            val left = gap + i * (w + gap)
            canvas.drawBitmap(frame, null, AndroidRect(left, gap, left + w, gap + h), smooth)
            canvas.drawText("${times[i]} ms", left + 4f, gap + h + 28f, text)
        }
        sheet.captureRoboImage("src/test/screenshots/anim_${name}_draft_${if (night) "dark" else "light"}.png", roborazziOptions = options)
    }

    private fun film(name: String, width: Int, height: Int, times: List<Int> = standard, content: @Composable (Boolean) -> Unit) {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        listOf(false, true).forEach { night ->
            sheet(name, night, times, row(night, times, width, height, content))
        }
    }

    // FeedScreen's profile button: Follow turns to Following, the corner, fill, line and text on the scheme's spring.
    @Test
    fun follow() = film("follow", 200, 80) { following ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { FollowButton(following = following, onClick = {}) }
    }

    // TimelineScreen's footer: the page arrived, the mark gives way to the button.
    @Test
    fun footer() = film("footer", 320, 150) { loaded ->
        Column(Modifier.fillMaxWidth()) {
            Zone(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = ZoneGap)) {
                Text("The last post of the page", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
            TimelineFooter(state = TimelineUiState(canLoadMore = true, loadingMore = !loaded), onLoadMore = {})
        }
    }

    private fun account(handle: String, name: String, folder: String = "Main") =
        AccountRow(handle, AccountKind.PERSON, name, null, null, folder, headline = "in/$handle")

    // A folder's zone open on one account: filed in the folder, its count, its label and its check change.
    @Test
    fun folders() = film("folders", 360, 150) { filed ->
        FolderZone(
            name = "Recruiters",
            rows = listOf(account("satyanadella", "Satya Nadella", if (filed) "Recruiters" else "Main")),
            open = true,
            onToggle = {},
            onRename = {},
            onDelete = {},
            onFile = {}
        )
    }

    // An unfollow removes a row and another comes in: the rows around move to their places.
    @Test
    fun rows() = film("rows", 360, 250) { unfollowed ->
        val visible = if (unfollowed) {
            listOf(account("maryb", "Mary Barra"), account("satyanadella", "Satya Nadella"), account("sundarpichai", "Sundar Pichai"))
        } else {
            listOf(account("satyanadella", "Satya Nadella"), account("billgates", "Bill Gates"), account("sundarpichai", "Sundar Pichai"))
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(visible, key = { it.handle }) { row ->
                AccountCard(modifier = Modifier.animateItem(), row = row, onClick = {}, onFile = {}, onUnfollow = {})
            }
        }
    }
}
