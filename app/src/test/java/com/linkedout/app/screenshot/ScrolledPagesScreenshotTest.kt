package com.linkedout.app.screenshot

import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Feed
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.core.network.HostThrottle
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.data.cache.FeedCache
import com.linkedout.app.data.linkedin.LinkedInHost
import com.linkedout.app.data.read.ReadPosts
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.feed.FeedScreen
import com.linkedout.app.feature.timeline.TimelineScreen
import com.linkedout.app.ui.component.SyncFrequency
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 70 (3): Home and a profile's page as the app draws them (TimelineScreen and FeedScreen with their own view models
 * from the app's Koin module), each drawn once scrolled by a swipe under a 48 dp status bar, phone by day and by night.
 * The accounts and their cached feeds are the app's own stores filled before the screen is drawn, as
 * AccountsScreenshotTest's follow fills them
 * (https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/AccountsScreenshotTest.kt#follow),
 * fifteen posts each. Home reads them from the disk (the launch's refresh off). A profile reads them, then asks LinkedIn:
 * the host is put in a cooldown first, so HostThrottle refuses at once and no request is made (the page shows its
 * "Asked to slow down" panel), and the app's HttpClient is the one Frontr's TabTopTest builds, an OkHttp interceptor
 * answering every request, so nothing could leave the test anyway
 * (https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/navigation/TabTopTest.kt#start).
 * The scroll as the post page's
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostPageScreenshotTest.kt#scrolled
 * not ported: AccountsScreenshotTest's empty and filled pictures (Accounts is not one of these pages), Frontr's
 * RedditApi in the module (LinkedOut's client sits under ChallengeGateway).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ScrolledPagesScreenshotTest : ScreenshotBase() {

    // Every request answered 404 here, none sent.
    private val answered = module {
        single<HttpClient> {
            HttpClient(OkHttp) {
                expectSuccess = false
                engine {
                    addInterceptor { chain ->
                        Response.Builder()
                            .request(chain.request())
                            .protocol(Protocol.HTTP_1_1)
                            .code(404)
                            .message("Not Found")
                            .body("".toResponseBody("text/html".toMediaType()))
                            .build()
                    }
                }
            }
        }
    }

    @Before
    fun startKoinOnce() {
        RuntimeEnvironment.getApplication().filesDir.listFiles()?.forEach { it.deleteRecursively() }
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule, answered)
        }
        // Home opens at its top for each picture (keepPlace off), not where the day's swipe left it.
        app<SettingsStore>().update {
            it.copy(launchRefresh = SyncFrequency.NEVER, welcomeSeen = true, keepPlace = false)
        }
        // A cooldown far longer than HostThrottle waits inline: the profile's refresh fails at once, with no request.
        app<HostThrottle>().penalise(LinkedInHost.HOST, retryAfterSeconds = 3_600L)
        follow("sundarpichai", "Sundar Pichai", AccountKind.PERSON, "Main", "CEO at Google and Alphabet")
        follow("microsoft", "Microsoft", AccountKind.COMPANY, "Tech", "Software Development")
        // Everything unread until the read marks are back from the disk.
        runBlocking { withTimeout(5_000) { app<ReadPosts>().state.first { it.ready } } }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private inline fun <reified T : Any> app(): T = GlobalContext.get().get()

    // Ages sit in the middle of their hour, so the picture does not move between recording and comparing.
    private fun ago(hours: Long) = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(hours) - TimeUnit.MINUTES.toMillis(30)

    private fun posts(handle: String, name: String, kind: AccountKind) = (1..POSTS).map { n ->
        val id = (if (handle == "microsoft") 7_392_000_000_000_000_200L else 7_392_000_000_000_000_100L) + n
        Post(
            id = id.toString(),
            authorHandle = handle,
            authorKind = kind,
            authorName = name,
            text = if (handle == "microsoft") {
                "Three things we learned shipping accessibility features to a billion people, part $n."
            } else {
                "Excited to share what the team has been building this year, update number $n."
            },
            publishedAtMillis = ago(n.toLong()) - if (handle == "microsoft") 600_000L else 0L,
            permalink = "https://www.linkedin.com/posts/${handle}_activity-$id-abcd",
            stats = PostStats(replies = 2, reposts = 5, likes = 40)
        )
    }

    // AccountsScreenshotTest's follow: the account, its name, its folder and its cached feed.
    private fun follow(handle: String, name: String, kind: AccountKind, folder: String, headline: String) {
        val store = app<AccountStore>()
        store.add(handle, kind)
        store.updateDisplayName(handle, name)
        store.createFolder(folder)
        store.setFolder(handle, folder)
        runBlocking {
            app<FeedCache>().write(
                Feed(
                    handle = handle,
                    displayName = name,
                    posts = posts(handle, name, kind),
                    fetchedFromHost = "www.linkedin.com",
                    fetchedAtMillis = System.currentTimeMillis(),
                    headline = headline.takeIf { kind == AccountKind.PERSON },
                    currentCompany = headline.takeIf { kind != AccountKind.PERSON }
                )
            )
        }
    }

    // The page is read, then swiped.
    private fun readThenSwipe(text: String) {
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        statusBarThenSwipe()
    }

    @Test
    fun home() = capture("home_scrolled", interact = { readThenSwipe("update number 1.") }, phoneOnly = true) {
        TimelineScreen(onOpenAccounts = {}, onOpenPost = {}, onOpenSearch = {}, onOpenFolders = {}, onOpenProfile = { _, _ -> })
    }

    // Read once the refresh has failed, so no pull mark turns in the picture.
    @Test
    fun profile() = capture("profile_scrolled", interact = { readThenSwipe("Asked to slow down") }, phoneOnly = true) {
        FeedScreen(handle = "sundarpichai", kind = AccountKind.PERSON, onBack = {}, onOpenPost = {}, onOpenProfile = { _, _ -> })
    }

    private companion object {
        const val POSTS = 15
    }
}
