package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.LinkCard
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.core.model.QuotedPost
import com.linkedout.app.di.appModule
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.ScreenBanner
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
 * Home's banner and two post cards as drawn on a phone and a tablet, by day and by night, with fixed posts:
 * the first one arrived since the last visit (the dot at the end of its name line), the second one read.
 * Written as SettingsScreenshotTest (Koin started with the app's module, since a card asks for the post marks)
 * https://github.com/213YaZ786/Language/blob/main/app/src/test/java/com/yaz/language/screenshot/WelcomeScreenshotTest.kt#WelcomeScreenshotTest
 * (fixed data handed to the screen, the capture itself ScreenshotBase's).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class PostCardScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The card writes the age against the clock, so the posts are dated from it: the words stay "2h" and "1d".
    private val now = System.currentTimeMillis()

    private val unread = Post(
        id = "7392000000000000001",
        authorHandle = "sundarpichai",
        authorName = "Sundar Pichai",
        text = "Excited to share what the team has been building this year. More soon.",
        publishedAtMillis = now - 2 * 60 * 60 * 1000,
        permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000001-abcd",
        stats = PostStats(replies = 128, reposts = 412, likes = 9_300)
    )

    private val read = Post(
        id = "7392000000000000002",
        authorHandle = "microsoft",
        authorName = "Microsoft",
        text = "Three things we learned shipping accessibility features to a billion people.",
        publishedAtMillis = now - 26 * 60 * 60 * 1000,
        permalink = "https://www.linkedin.com/posts/microsoft_activity-7392000000000000002-efgh",
        stats = PostStats(replies = 41, reposts = 97, likes = 2_100)
    )

    @Test
    fun cards() = capture("home_cards") {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            ScreenBanner(title = "Home", subtitle = "All accounts")
            Spacer(Modifier.height(8.dp))
            PostCard(post = unread, onClick = {}, onOpenLink = {}, onDownload = {}, unread = true)
            PostCard(post = read, onClick = {}, onOpenLink = {}, onDownload = {})
        }
    }

    // Point 71 (2): a post already read under one not read, as Home lays them out; the read one's text in
    // onSurfaceVariant, its name line, counts and time unchanged, "Read" in its state for TalkBack. Its handle is long
    // enough to be cut, so the picture shows the comma after it, opening the time (point 71 (5)).
    // Ported from MTGA's TimeLineDraftScreenshotTest.read, itself after
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/PostCardScreenshotTest.kt#cards
    // (a Column under the system bars, the real cards with fixed data, the first unread).
    // not ported: cards' ScreenBanner (Home's top is not this picture's subject) and its comment card (Reddit's).
    private val readPost = read.copy(
        authorHandle = "microsoft-accessibility-and-inclusive-design-team",
        text = "Three things we learned shipping accessibility features to a billion people.\n\nRead an hour ago, " +
            "its text dimmed, its counts as they were."
    )

    @Composable
    private fun ReadCards() {
        Column(Modifier.fillMaxSize().systemBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PostCard(post = unread, onClick = {}, onOpenLink = {}, onDownload = {}, unread = true)
            PostCard(post = readPost, onClick = {}, onOpenLink = {}, onDownload = {}, read = true)
        }
    }

    @Test
    fun read() = capture("home_read", interact = {
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Read")).assertExists()
    }) { ReadCards() }

    @Test
    fun readEdge() = captureEdge("home_read") { ReadCards() }

    // Point 71 (6): a post written in Arabic in the app's left-to-right layout, its author's name, text, link card and
    // quote laid out from the right by their first strong letter, over a Latin post laid out from the left; then the
    // same two cards in a right-to-left layout (an Arabic phone).
    // https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
    private val arabicPost = Post(
        id = "7392000000000000011",
        authorHandle = "aljazeera",
        authorKind = AccountKind.COMPANY,
        authorName = "الجزيرة",
        text = "تغطية مباشرة من غزة.",
        publishedAtMillis = now - 3 * 60 * 60 * 1000,
        permalink = "https://www.linkedin.com/posts/aljazeera_activity-7392000000000000011-ijkl",
        card = LinkCard(
            title = "تقرير خاص عن الطاقة الشمسية",
            description = "أرقام العام كاملة.",
            destination = "aljazeera.net",
            imageUrl = null,
            url = "https://www.aljazeera.net/"
        ),
        quoted = QuotedPost(
            handle = "noura-alsaadi",
            name = "نورة السعدي",
            text = "شكرا لكل الفريق.",
            permalink = "https://www.linkedin.com/posts/noura-alsaadi_activity-7392000000000000012-mnop"
        ),
        stats = PostStats(replies = 12, reposts = 30, likes = 410)
    )

    @Composable
    private fun ArabicCards() {
        Column(Modifier.fillMaxSize().systemBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PostCard(post = arabicPost, onClick = {}, onOpenLink = {}, onDownload = {})
            PostCard(post = unread, onClick = {}, onOpenLink = {}, onDownload = {})
        }
    }

    @Test
    fun arabic() = capture("home_card_arabic") { ArabicCards() }

    @Test
    fun arabicRtl() = capture("home_card_arabic_rtl") {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { ArabicCards() }
    }
}
