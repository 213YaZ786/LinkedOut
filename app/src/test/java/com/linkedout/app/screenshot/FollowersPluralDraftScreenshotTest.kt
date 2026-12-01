package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.di.appModule
import com.linkedout.app.ui.component.statusBarTop
import java.util.Locale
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
 * DRAFT for the user's yes (requests.md point 50), nothing of app/src/main changes: the profile header's followers
 * line takes the singular. The word is chosen in the test from the raw count with a plain when (the app will read it
 * from a plurals resource, as Yiḍ's point 27); the line is FeedScreen's ProfileHeaderMetrics and MetricsItem redrawn.
 * followers_plural_one: 1 follower. followers_plural_many: 2,400 followers (the count formatted as FeedScreen does).
 * Edge pictures (200 % text, 360 dp phone): both lines.
 * Ports (the frame structure: capture and captureEdge, Koin started for the page):
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/NoPostsLineDraftScreenshotTest.kt#NoPostsLineDraftScreenshotTest
 * The line is the local redraw of FeedScreen's:
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/feed/FeedScreen.kt#ProfileHeaderMetrics
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/feed/FeedScreen.kt#MetricsItem
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class FollowersPluralDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    @Test
    fun one() = capture("followers_plural_one") { Screen(1L) }

    @Test
    fun many() = capture("followers_plural_many") { Screen(2_400L) }

    @Test
    fun oneEdge() = captureEdge("followers_plural_one") { Screen(1L) }

    @Test
    fun manyEdge() = captureEdge("followers_plural_many") { Screen(2_400L) }

    @Composable
    private fun Screen(followers: Long) {
        Column(Modifier.fillMaxSize().padding(top = statusBarTop()).padding(16.dp)) {
            ProfileHeaderMetrics(followers)
        }
    }

    // The word from the raw count: the draft's stand-in for pluralStringResource.
    private fun word(count: Long) = if (count == 1L) "follower" else "followers"

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun ProfileHeaderMetrics(followers: Long) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MetricsItem(String.format(Locale.getDefault(), "%,d", followers), word(followers))
        }
    }

    @Composable
    private fun MetricsItem(primaryText: String, secondaryText: String) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$primaryText ") }
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(secondaryText) }
            },
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
