package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.JobCard
import com.linkedout.app.core.model.LinkCard
import com.linkedout.app.core.model.MediaItem
import com.linkedout.app.core.model.MediaType
import com.linkedout.app.core.model.Poll
import com.linkedout.app.core.model.PollOption
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostKind
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.core.model.SharedDocument
import com.linkedout.app.di.appModule
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.Avatar
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.Zone
import com.linkedout.app.ui.component.ZoneGap
import com.linkedout.app.ui.component.ZoneSurface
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
 * DRAFT for the user's yes (requests.md point 57), nothing of app/src/main changes: no text under 14 sp. The type scale
 * is LinkedOutTypography over Material 3's (Typography.kt#Typography), with the proposed change made inside the test by
 * Typography.copy: bodySmall takes bodyMedium's size and line height, labelSmall and labelMedium take labelLarge's,
 * every weight kept. Drawn with the real PostCard (a repost with a video badge and counts; a document "PDF, 12 pages",
 * a link card with its host and description, a poll's votes) and faithful copies of the private pieces: the held media
 * placeholder (PostCard.kt HeldMedia), an Activity log entry (DebugLogScreen.kt:170-205), a Folders card with its count
 * (FoldersScreen.kt:207-240) and a Jobs card (JobsScreen.kt JobCardZone).
 * Pictures: text_size_post_now and _draft, text_size_more_now and _draft, text_size_small_now and _draft (phone and
 * tablet, light and dark), with _edge_font200 and _edge_narrow for the drafts.
 * Ported from PostCardScreenshotTest (its Koin start and its sample posts):
 * https://raw.githubusercontent.com/213YaZ786/LinkedOut/main/app/src/test/java/com/linkedout/app/screenshot/PostCardScreenshotTest.kt#PostCardScreenshotTest
 * Typography: https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Typography.kt#Typography
 * not ported: Typography's other members (its deprecated styles, the emphasized set, copy's unchanged parameters), the
 * ScreenBanner, the PostCardScreenshotTest's cards test
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class TextSizeDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val now = System.currentTimeMillis()

    // A repost: the context line, a video with its badge, the counts.
    private val reposted = Post(
        id = "7392000000000000001", authorHandle = "sundarpichai", authorName = "Sundar Pichai", relatedHandle = "microsoft",
        kind = PostKind.REPOST,
        text = "Excited to share what the team has been building this year. More soon.",
        publishedAtMillis = now - 2 * 60 * 60 * 1000,
        permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
        media = listOf(MediaItem("https://media.licdn.com/example.jpg", "https://media.licdn.com/example.mp4", MediaType.VIDEO, durationLabel = "1:24")),
        stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
    )

    // A document, a link card with host and description, a poll with its votes.
    private val rich = Post(
        id = "7392000000000000002", authorHandle = "microsoft", authorName = "Microsoft",
        text = "Three things we learned shipping accessibility features to a billion people.",
        publishedAtMillis = now - 26 * 60 * 60 * 1000,
        permalink = "https://www.linkedin.com/posts/microsoft_activity-7392000000000000002-efgh",
        document = SharedDocument(title = "Accessibility report 2026", pageCount = 12, manifestUrl = "https://media.licdn.com/dms/document/example"),
        card = LinkCard(
            title = "Accessibility at Microsoft", description = "How the teams test every release with people who use assistive tools.",
            destination = "microsoft.com", imageUrl = null, url = "https://www.microsoft.com/accessibility", isArticle = true
        ),
        poll = Poll(
            options = listOf(PollOption("Screen reader", 54, leader = true), PollOption("Voice control", 31), PollOption("Switch access", 15)),
            votes = 1_204
        ),
        stats = PostStats(replies = 41, reposts = 97, likes = 2_100)
    )

    @Test
    fun postNow() = capture("text_size_post_now") { Post1() }

    @Test
    fun postDraft() = capture("text_size_post_draft") { Proposed { Post1() } }

    @Test
    fun postDraftEdge() = captureEdge("text_size_post_draft") { Proposed { Post1() } }

    @Test
    fun moreNow() = capture("text_size_more_now") { Post2() }

    @Test
    fun moreDraft() = capture("text_size_more_draft") { Proposed { Post2() } }

    @Test
    fun moreDraftEdge() = captureEdge("text_size_more_draft") { Proposed { Post2() } }

    @Test
    fun smallNow() = capture("text_size_small_now") { Small() }

    @Test
    fun smallDraft() = capture("text_size_small_draft") { Proposed { Small() } }

    @Test
    fun smallDraftEdge() = captureEdge("text_size_small_draft") { Proposed { Small() } }

    // The scale with the three small styles raised: size and line height of the one above, weight kept.
    // https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Typography.kt#Typography
    @Composable
    private fun Proposed(content: @Composable () -> Unit) {
        val current: Typography = MaterialTheme.typography
        val proposed = current.copy(
            bodySmall = current.bodySmall.copy(fontSize = current.bodyMedium.fontSize, lineHeight = current.bodyMedium.lineHeight),
            labelMedium = current.labelMedium.copy(fontSize = current.labelLarge.fontSize, lineHeight = current.labelLarge.lineHeight),
            labelSmall = current.labelSmall.copy(fontSize = current.labelLarge.fontSize, lineHeight = current.labelLarge.lineHeight)
        )
        MaterialTheme(colorScheme = MaterialTheme.colorScheme, shapes = MaterialTheme.shapes, typography = proposed, content = content)
    }

    @Composable
    private fun Post1() {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PostCard(post = reposted, onClick = {}, onOpenLink = {}, onDownload = {})
            // HeldMedia (private in PostCard.kt): the placeholder of a picture waiting for a tap on mobile data.
            Zone(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Photo, tap to load", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Mobile data, Wi-Fi only is on", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    @Composable
    private fun Post2() {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = LocalReadableInset.current)) {
            PostCard(post = rich, onClick = {}, onOpenLink = {}, onDownload = {})
        }
    }

    // An Activity log entry, a Folders card and a Jobs card, as DebugLogScreen, FoldersScreen and JobsScreen draw them.
    @Composable
    private fun Small() {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp + LocalReadableInset.current),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ZoneSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = ShapeDefaults.Large,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("12:00:48  PAGE  ok", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "https://www.linkedin.com/in/satyanadella/",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "http 200, 2140ms, 412880 bytes",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("12 posts read", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
            Zone(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("News", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("3 accounts", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    BoldButton(onClick = {}) { Text("Rename") }
                    BoldButton(onClick = {}) { Text("Open") }
                }
            }
            DraftJobCard(
                JobCard(id = "1", title = "Senior Research Engineer Surgical Algorithms", company = "Cochlear", location = "Paris", url = ""),
                "2 days ago",
                "Actively hiring"
            )
        }
    }
}

// JobsScreen's JobCardZone (private there, JobsScreen.kt:375-410): the age is written by the caller, "Paris, 2 days ago".
@Composable
internal fun DraftJobCard(card: JobCard, posted: String, badge: String?) {
    Zone(modifier = Modifier.fillMaxWidth().padding(vertical = ZoneGap)) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Avatar(url = card.logoUrl, name = card.company.ifBlank { card.title }, size = 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(card.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(card.company, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(card.location, posted).joinToString(", "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                badge?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1)
                }
            }
        }
    }
}
