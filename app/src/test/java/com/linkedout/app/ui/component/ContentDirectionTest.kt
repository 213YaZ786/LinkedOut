package com.linkedout.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.LinkCard
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.QuotedPost
import com.linkedout.app.di.appModule
import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.glass.rememberGlassLook
import com.linkedout.app.ui.theme.LinkedOutTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Point 71 (6): a post's text, its author's name, its link card and its quote take the direction of their first strong
 * letter, so an Arabic post is laid out from the right in a left-to-right app and a Latin one from the left.
 * https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
 * not ported: Ltr, Rtl, ContentOrLtr, ContentOrRtl, Unspecified (the app needs Content only).
 * Ported from MTGA's ContentDirectionTest (point 80), set up as this app's PostCardHeaderTapTest (Koin with the app's
 * module, the theme and glass look around the card), each text's TextLayoutResult read through its node's
 * GetTextLayoutResult action.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ContentDirectionTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    private val arabic = Post(
        id = "7392000000000000011",
        authorHandle = "aljazeera",
        authorKind = AccountKind.COMPANY,
        authorName = "الجزيرة",
        text = "تغطية مباشرة من غزة.",
        publishedAtMillis = 0L,
        permalink = "https://www.linkedin.com/posts/aljazeera_activity-7392000000000000011-ijkl",
        card = LinkCard(
            title = "تقرير خاص",
            description = "أرقام العام.",
            destination = "aljazeera.net",
            imageUrl = null,
            url = "https://www.aljazeera.net/"
        ),
        quoted = QuotedPost(
            handle = "noura-alsaadi",
            name = "نورة",
            text = "شكرا للفريق.",
            permalink = "https://www.linkedin.com/posts/noura-alsaadi_activity-7392000000000000012-mnop"
        )
    )

    private val latin = Post(
        id = "7392000000000000012",
        authorHandle = "microsoft",
        authorName = "Microsoft",
        text = "The team is on its way.",
        publishedAtMillis = 0L,
        permalink = "https://www.linkedin.com/posts/microsoft_activity-7392000000000000012-efgh"
    )

    private fun show(card: Post) {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutTheme(darkTheme = false, dynamicColor = false) {
                    val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                    CompositionLocalProvider(LocalGlass provides look, LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                        PostCard(post = card, onClick = {}, onOpenLink = {}, onDownload = {})
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single()
    }

    // One short line on its own width: it ends at the right edge and leaves room on the left.
    private fun assertFromTheRight(layout: TextLayoutResult) {
        assertEquals(ResolvedTextDirection.Rtl, layout.getParagraphDirection(0))
        assertEquals(1, layout.lineCount)
        assertEquals(layout.size.width.toFloat(), layout.getLineRight(0), 1f)
        assertTrue("the line starts at ${layout.getLineLeft(0)} px", layout.getLineLeft(0) > 0f)
    }

    @Test
    fun anArabicPostIsLaidOutFromTheRight() {
        show(arabic)
        val card = arabic.card!!
        assertFromTheRight(layoutOf(arabic.text))
        assertFromTheRight(layoutOf(card.title))
        assertFromTheRight(layoutOf(card.description!!))
        assertFromTheRight(layoutOf(arabic.quoted!!.text))
        assertEquals(ResolvedTextDirection.Rtl, layoutOf(arabic.authorName).getParagraphDirection(0))
    }

    @Test
    fun aLatinPostIsLaidOutFromTheLeft() {
        show(latin)
        val body = layoutOf(latin.text)
        assertEquals(ResolvedTextDirection.Ltr, body.getParagraphDirection(0))
        assertEquals(1, body.lineCount)
        assertEquals(0f, body.getLineLeft(0), 1f)
        assertTrue("the line ends at ${body.getLineRight(0)} px", body.getLineRight(0) < body.size.width)
        assertEquals(ResolvedTextDirection.Ltr, layoutOf(latin.authorName).getParagraphDirection(0))
    }
}
