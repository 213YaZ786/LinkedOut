package com.linkedout.app.screenshot

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.core.model.QuotedPost
import com.linkedout.app.di.appModule
import com.linkedout.app.ui.component.PostCard
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Test protocol: Roborazzi (https://github.com/takahirom/roborazzi) on Robolectric, as Now in Android's
// core/screenshot-testing and this app's ScreenshotBase; ported from MTGA's ArabicQuoteScreenshotTest (its point 81, local
// commit f56fa62), the cards drawn as this app's PostCardScreenshotTest draws them, the right-to-left layout as its
// arabicRtl provides LocalLayoutDirection.
/**
 * Point 72: quotes whose author's name is Arabic, drawn by the real PostCard over fixed data, in a left-to-right layout
 * (post_card_arabic_quote) and in a right-to-left one, an Arabic phone (post_card_arabic_quote_rtl): an Arabic post
 * quoting an Arabic name, a Latin post quoting a long Arabic name with a long handle (the name stops at 70 % of the row,
 * the handle is cut first), and a Latin post quoting an account with no name (its handle alone). Every "@handle" reads
 * from the left in both layouts. Each on a phone and a tablet by day and by night, then at 200 % text and on a 360 dp
 * phone.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ArabicQuoteScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The card writes the age against the clock, so the posts are dated from it: the words stay "2h", "3h" and "5h".
    private val now = System.currentTimeMillis()

    private fun post(
        id: String,
        handle: String,
        name: String,
        text: String,
        hoursAgo: Int,
        quoted: QuotedPost,
        kind: AccountKind = AccountKind.PERSON
    ) = Post(
        id = id,
        authorHandle = handle,
        authorKind = kind,
        authorName = name,
        text = text,
        publishedAtMillis = now - hoursAgo * 60 * 60 * 1000L,
        permalink = "https://www.linkedin.com/posts/${handle}_activity-$id-abcd",
        quoted = quoted,
        stats = PostStats(replies = 18, reposts = 4, likes = 640)
    )

    private val arabicQuotingArabic = post(
        "7392000000000000201", "aljazeera", "الجزيرة",
        "افتتاح مكتبة جديدة في وسط المدينة. تفتح المكتبة أبوابها يوم السبت، مع قاعة للقراءة مفتوحة للجميع.", 2,
        QuotedPost(
            handle = "layla-alhusseini",
            name = "ليلى الحسيني",
            text = "شكرا على الخبر، سأكون هناك يوم السبت.",
            permalink = "https://www.linkedin.com/posts/layla-alhusseini_activity-7392000000000000200-efgh"
        ),
        kind = AccountKind.COMPANY
    )

    private val latinQuotingLongArabic = post(
        "7392000000000000202", "nasa", "NASA",
        "Our partners share the first pictures from the new observatory.", 3,
        QuotedPost(
            handle = "maroc-espace-recherche-astronomique",
            name = "الوكالة المغربية لعلوم الفضاء والأبحاث الفلكية",
            text = "الصور الأولى من المرصد الجديد في جبال الأطلس.",
            permalink = "https://www.linkedin.com/posts/maroc-espace-recherche-astronomique_activity-7392000000000000199-ijkl"
        ),
        kind = AccountKind.COMPANY
    )

    private val latinQuotingNoName = post(
        "7392000000000000203", "marie-k", "Marie K",
        "Read this before the weekend.", 5,
        QuotedPost(
            handle = "noura-writes",
            name = "",
            text = "قراءة ممتعة لنهاية الأسبوع.",
            permalink = "https://www.linkedin.com/posts/noura-writes_activity-7392000000000000198-mnop"
        )
    )

    @Composable
    private fun Cards() {
        // Taller than the window: it scrolls as in the app, else the last card is squeezed.
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(arabicQuotingArabic, latinQuotingLongArabic, latinQuotingNoName).forEach {
                PostCard(post = it, onClick = {}, onOpenLink = {}, onDownload = {})
            }
        }
    }

    @Composable
    private fun RightToLeft(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { content() }
    }

    @Test
    fun arabicQuote() = capture("post_card_arabic_quote") { Cards() }

    @Test
    fun arabicQuoteEdge() = captureEdge("post_card_arabic_quote") { Cards() }

    @Test
    fun arabicQuoteRtl() = capture("post_card_arabic_quote_rtl") { RightToLeft { Cards() } }

    @Test
    fun arabicQuoteRtlEdge() = captureEdge("post_card_arabic_quote_rtl") { RightToLeft { Cards() } }
}
