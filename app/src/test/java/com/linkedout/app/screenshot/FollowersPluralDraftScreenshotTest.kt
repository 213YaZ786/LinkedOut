package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Feed
import com.linkedout.app.core.model.ProfileStats
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.feed.ProfileHeader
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
 * The profile header's followers line takes the singular (requests.md points 50 and 94), drawn by the app's own
 * ProfileHeader over a feed with one follower and with 2,400, its words read from the plurals resource as the screen reads
 * them. followers_plural_one: 1 follower. followers_plural_many: 2,400 followers. Edge pictures (200 % text, 360 dp
 * phone): both lines. The frame is ProfileHeaderLinkedOutDraftScreenshotTest's Screen:
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/ProfileHeaderLinkedOutDraftScreenshotTest.kt#Screen
 * not ported: the drafts' own ProfileHeaderMetrics, MetricsItem and word (point 94: copies of FeedScreen.kt's)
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
        Column(Modifier.fillMaxSize()) {
            ProfileHeader(
                handle = "sundarpichai",
                name = "Sundar Pichai",
                kind = AccountKind.PERSON,
                feed = Feed(
                    handle = "sundarpichai",
                    displayName = "Sundar Pichai",
                    posts = emptyList(),
                    fetchedFromHost = "www.linkedin.com",
                    fetchedAtMillis = 1_764_590_400_000L,
                    headline = "CEO at Google and Alphabet",
                    stats = ProfileStats(followers = followers)
                ),
                isFollowing = false,
                onToggleFollow = {},
                onOpenAvatar = {},
                onOpenBanner = {},
                onAddToHome = {},
                onAddToContacts = {}
            )
        }
    }
}
