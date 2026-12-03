package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.Conversation
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.di.appModule
import androidx.compose.foundation.lazy.rememberLazyListState
import com.linkedout.app.feature.post.PostPage
import com.linkedout.app.feature.post.ThreadState
import com.linkedout.app.ui.component.Avatar
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.Zone
import com.linkedout.app.ui.component.ZoneGap
import com.linkedout.app.ui.component.statusBarTop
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
 * DRAFT for the user's yes (requests.md point 51), nothing of app/src/main changes: the post page's counts line.
 * stats_space_now: the real ConversationView, as PostDetailScreenshotTest draws it, a line above and below the counts.
 * stats_space_redraw_now: the card's column redrawn below with both lines, to show the redraw is the real card.
 * stats_space_proposed: the same redraw without the two HorizontalDivider, the counts set apart by the column's own
 * 12 dp gap, no line, no zone.
 * Edge pictures (200 % text, 360 dp phone): the redraw with the lines and the proposed one.
 * Ports (the frame structure: the Screen, capture and captureEdge, Koin started for the page; the shape of a
 * screenshot test is Now in Android's core/screenshot-testing):
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/NoPostsLineDraftScreenshotTest.kt#NoPostsLineDraftScreenshotTest
 * The card's column is the local redraw of PostBody and StatsLine:
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/post/PostDetailScreen.kt#PostBody
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/post/PostDetailScreen.kt#StatsLine
 * not ported: ContextLine, MediaBlock, DocumentBlock, PollBlock, LinkCardBlock, QuoteBlock, NoteBlock (this post has none),
 * the author row's Surface and tap, SelectionContainer and linkify (nothing to tap here), fullDate, postUrl, share and
 * copy (the buttons do nothing in a picture).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class StatsSpaceDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val main = Post(
        id = "7392000000000000001",
        authorHandle = "sundarpichai",
        authorName = "Sundar Pichai",
        text = "Excited to share what the team has been building this year. More soon. " +
            "Thank you to everyone who tested early versions and sent us their notes.",
        publishedAtMillis = 1_762_164_000_000L,
        permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
        stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
    )

    @Test
    fun now() = capture("stats_space_now") {
        PostPage(
            listState = rememberLazyListState(),
            post = main,
            thread = ThreadState.Ready(
                Conversation(
                    ancestors = emptyList(),
                    main = main,
                    continuation = emptyList(),
                    replies = emptyList(),
                    host = "www.linkedin.com"
                )
            ),
            onOpenProfile = { _, _ -> },
            onOpenPost = {},
            onRetry = {},
            shareLink = main.permalink
        )
    }

    @Test
    fun redrawNow() = capture("stats_space_redraw_now") { Screen(lines = true) }

    @Test
    fun proposed() = capture("stats_space_proposed") { Screen(lines = false) }

    @Test
    fun redrawNowEdge() = captureEdge("stats_space_redraw_now") { Screen(lines = true) }

    @Test
    fun proposedEdge() = captureEdge("stats_space_proposed") { Screen(lines = false) }

    @Composable
    private fun Screen(lines: Boolean) {
        Column(Modifier.fillMaxSize().padding(top = statusBarTop())) { Card(lines) }
    }

    /** PostBody's zone and column, 12 dp between its blocks, with or without the two lines around the counts. */
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun Card(lines: Boolean) {
        Zone(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = ZoneGap)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Avatar(url = main.avatarUrl, name = main.authorName, size = 48.dp)
                    Column {
                        Text(
                            main.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "@${main.authorHandle}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(main.text, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 27.sp))
                Text(
                    "Nov 3, 2025, 10:00 AM",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (lines) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    "128 replies   412 reposts   9.3K likes",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (lines) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoldButton(filled = true, onClick = {}) { Text("Open on LinkedIn") }
                    BoldButton(onClick = {}) { Text("Share") }
                    BoldButton(onClick = {}) { Text("Copy link") }
                }
            }
        }
    }
}
