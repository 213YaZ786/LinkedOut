package com.linkedout.app.screenshot

import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Feed
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.data.accounts.AccountStore
import com.linkedout.app.data.cache.FeedCache
import com.linkedout.app.data.read.ReadPosts
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.di.appModule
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
 * The frame of every picture drawn by the app's own screens (requests.md point 94): the app's Koin module started over a
 * clean files directory, no request ever sent (every answer a 404), the launch refresh off and the welcome seen, and the
 * accounts and their cached feeds written to the app's own stores before the screen is drawn, as the view models read
 * them on a phone. Written as this app's ScrolledPagesScreenshotTest (its answered module, startKoinOnce, follow, posts
 * and ago):
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/ScrolledPagesScreenshotTest.kt#ScrolledPagesScreenshotTest
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
abstract class RealScreenBase : ScreenshotBase() {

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
        app<SettingsStore>().update { it.copy(launchRefresh = SyncFrequency.NEVER, welcomeSeen = true, keepPlace = false) }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    protected inline fun <reified T : Any> app(): T = GlobalContext.get().get()

    // Ages sit in the middle of their hour, so the picture does not move between recording and comparing.
    protected fun ago(hours: Long) = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(hours) - TimeUnit.MINUTES.toMillis(30)

    protected fun posts(handle: String, name: String, kind: AccountKind, count: Int = 4, firstHoursAgo: Long = 1): List<Post> {
        val base = 7_392_000_000_000_000_000L + (handle.hashCode().toLong() and 0xFFFFL) * 1_000L
        return (1..count).map { n ->
            val id = (base + n).toString()
            Post(
                id = id,
                authorHandle = handle,
                authorKind = kind,
                authorName = name,
                text = "Excited to share what the team has been building this year, update number $n.",
                publishedAtMillis = ago(firstHoursAgo + n - 1),
                permalink = "https://www.linkedin.com/posts/${handle}_activity-$id-abcd",
                stats = PostStats(replies = 2, reposts = 5, likes = 40)
            )
        }
    }

    // AccountsScreenshotTest's follow: the account, its name, its folder and its cached feed.
    protected fun follow(
        handle: String,
        name: String,
        kind: AccountKind = AccountKind.PERSON,
        folder: String = "Main",
        headline: String = "CEO at Google and Alphabet",
        posts: List<Post> = posts(handle, name, kind)
    ) {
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
                    posts = posts,
                    fetchedFromHost = "www.linkedin.com",
                    fetchedAtMillis = System.currentTimeMillis(),
                    headline = headline.takeIf { kind == AccountKind.PERSON },
                    currentCompany = headline.takeIf { kind != AccountKind.PERSON }
                )
            )
        }
    }

    // Everything unread until the read marks are back from the disk.
    protected fun marksReady() = runBlocking { withTimeout(5_000) { app<ReadPosts>().state.first { it.ready } } }

    // The screen has read the stores: [text] is on it.
    protected fun waitFor(text: String) {
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodes(hasText(text, substring = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
    }

    protected fun awaiting(text: String): () -> Unit = { waitFor(text) }
}
