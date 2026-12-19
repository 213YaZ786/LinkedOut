package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.feature.post.StatsLine
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.statusBarTop
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A post's counts, each kept with its word (requests.md points 52 and 94): stats_flow_draft is the app's own StatsLine, a
 * FlowRow of whole items, one Text per count, as Bluesky's post page lays its counts out
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/screens/PostThread/components/ThreadItemAnchor.tsx#ThreadItemAnchor
 * The words are the app's plurals stat_*; 128 replies, 412 reposts, 2400 likes, 58000 views, with its 200 % text and
 * 360 dp phone edges.
 * not ported: stats_flow_now and its JoinedStats (point 94: a copy of the line the app no longer draws),
 * ThreadItemAnchor's date and time row, likes sheet, bookmark and quote counts, translation and labels (the post page's
 * other blocks)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class StatsFlowDraftScreenshotTest : ScreenshotBase() {

    private val stats = PostStats(replies = 128, reposts = 412, likes = 2_400, views = 58_000)

    @Test
    fun draft() = capture("stats_flow_draft") { Frame { StatsLine(stats) } }

    @Test
    fun draftEdge() = captureEdge("stats_flow_draft") { Frame { StatsLine(stats) } }

    @Composable
    private fun Frame(content: @Composable () -> Unit) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = statusBarTop() + 24.dp, start = 16.dp + LocalReadableInset.current, end = 16.dp + LocalReadableInset.current)
        ) { content() }
    }
}
