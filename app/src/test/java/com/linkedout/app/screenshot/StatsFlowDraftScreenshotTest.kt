package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.R
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.feature.post.StatsLine
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.compactCount
import com.linkedout.app.ui.component.statusBarTop
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * DRAFT for the user's yes (requests.md point 52), nothing of app/src/main changes: a post's counts, each kept with its word.
 * stats_flow_now: today's StatsLine, a copy of PostDetailScreen.kt:547-562 (one Text, the parts joined by three spaces).
 * stats_flow_draft: a FlowRow of whole items, one Text per count, as Bluesky's post page lays its counts out (a wrapping
 * row, column gap 16, row gap 8):
 * https://raw.githubusercontent.com/bluesky-social/social-app/main/src/screens/PostThread/components/ThreadItemAnchor.tsx#ThreadItemAnchor
 * in Compose's FlowRow, spaced and filling the width as its sample does:
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/foundation/foundation-layout/samples/src/main/java/androidx/compose/foundation/layout/samples/FlowRowSample.kt#SimpleFlowRow
 * The words are the app's plurals stat_*; 128 replies, 412 reposts, 2400 likes, 58000 views.
 * not ported: ThreadItemAnchor's date and time row, likes sheet, bookmark and quote counts, translation and labels
 * (the post page's other blocks); SimpleFlowRow's weights, maxItemsInEachRow and its sibling samples (a list of boxes,
 * not counts).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class StatsFlowDraftScreenshotTest : ScreenshotBase() {

    private val stats = PostStats(replies = 128, reposts = 412, likes = 2_400, views = 58_000)

    @Test
    fun now() = capture("stats_flow_now") { Frame { JoinedStats(stats) } }

    @Test
    fun draft() = capture("stats_flow_draft") { Frame { FlowStats(stats) } }

    @Test
    fun nowEdge() = captureEdge("stats_flow_now") { Frame { JoinedStats(stats) } }

    @Test
    fun draftEdge() = captureEdge("stats_flow_draft") { Frame { FlowStats(stats) } }

    @Composable
    private fun Frame(content: @Composable () -> Unit) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = statusBarTop() + 24.dp, start = 16.dp + LocalReadableInset.current, end = 16.dp + LocalReadableInset.current)
        ) { content() }
    }

    // The four counts with their words, as StatsLine reads them.
    @Composable
    private fun parts(stats: PostStats): List<String> = listOfNotNull(
        stats.replies?.let { pluralStringResource(R.plurals.stat_replies, it, compactCount(it)) },
        stats.reposts?.let { pluralStringResource(R.plurals.stat_reposts, it, compactCount(it)) },
        stats.likes?.let { pluralStringResource(R.plurals.stat_likes, it, compactCount(it)) },
        stats.views?.let { pluralStringResource(R.plurals.stat_views, it, compactCount(it)) }
    )

    // Today: PostDetailScreen.kt:547-562.
    @Composable
    private fun JoinedStats(stats: PostStats) {
        val parts = parts(stats)
        if (parts.isEmpty()) return
        Text(
            parts.joinToString("   "),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    // The draft is now the app's own StatsLine (PostDetailScreen), the FlowRow of whole items.
    @Composable
    private fun FlowStats(stats: PostStats) = StatsLine(stats)
}
