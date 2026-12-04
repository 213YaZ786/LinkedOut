package com.linkedout.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Conversation
import com.linkedout.app.core.model.Feed
import com.linkedout.app.core.model.LinkCard
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.QuotedPost
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.feed.ProfileHeader
import com.linkedout.app.feature.post.PostPage
import com.linkedout.app.feature.post.ThreadState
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
 * Point 72: every "@handle" takes its own direction too, so it reads "@name" in a right-to-left layout (an Arabic phone)
 * as in a left-to-right one, never "name@"; a quote's header is Bluesky's PostMeta row, the name and the handle two
 * Texts, so an Arabic name reads from the right with its handle from the left beside it, the name at most 70 % of the
 * row and the handle shrinking first.
 * https://github.com/androidx/androidx/blob/androidx-main/compose/ui/ui-text/src/commonMain/kotlin/androidx/compose/ui/text/style/TextDirection.kt#Content
 * https://github.com/bluesky-social/social-app/blob/main/src/view/com/util/PostMeta.tsx#PostMeta
 * not ported: Ltr, Rtl, ContentOrLtr, ContentOrRtl, Unspecified (the app needs Content only).
 * Ported from MTGA's ContentDirectionTest (its points 80 and 81, local commit f56fa62), set up as this app's
 * PostCardHeaderTapTest (Koin with the app's module, the theme and glass look around the card), each text's
 * TextLayoutResult read through its node's GetTextLayoutResult action.
 * The right-to-left layout is LocalLayoutDirection given once per test, as MTGA's, Yid's and Frontr's ContentDirectionTest
 * give it; each right-to-left test also reads something that only that layout gives (a header on the right-hand side, a
 * quote's handle on its name's left), so it cannot pass in a left-to-right one.
 * not ported: MTGA's thePostPagesHandleAndDateAreApart (LinkedOut's post page writes its full date on a line of its own
 * under the post, never after the handle; its handle alone is read here); a profile's "@handle" under its name (LinkedOut
 * shows the handle only in the name's place when there is no name, read here in both layouts).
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

    // The quoted author's name in Arabic, its handle in Latin letters, as LinkedIn gives them.
    private val quoted = QuotedPost(
        handle = "layla-alhusseini",
        name = "ليلى الحسيني",
        text = "شكرا على الخبر.",
        permalink = "https://www.linkedin.com/posts/layla-alhusseini_activity-7392000000000000010-qrst"
    )

    private val arabicQuoting = arabic.copy(id = "7392000000000000013", quoted = quoted)

    private fun show(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutTheme(darkTheme = false, dynamicColor = false) {
                    val look = rememberGlassLook(MaterialTheme.colorScheme, true, quiet = true)
                    CompositionLocalProvider(
                        LocalGlass provides look,
                        LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                        LocalLayoutDirection provides direction
                    ) {
                        content()
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun card(post: Post, direction: LayoutDirection = LayoutDirection.Ltr) = show(direction) {
        PostCard(post = post, onClick = {}, onOpenLink = {}, onDownload = {})
    }

    private fun layoutOf(text: String): TextLayoutResult {
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single()
    }

    private fun boundsOf(text: String): Rect = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    // The direction a text from the network is laid out in, which it must ask as TextDirection.Content: the node's
    // GetTextLayoutResult lays the text out again with its style unresolved (androidx
    // ParagraphLayoutCache.slowCreateTextLayoutResultOrNull), where a text with no direction reads its first strong letter
    // too, so the paragraph's direction alone would not tell a Content text from one left to the layout's direction.
    private fun directionOf(text: String): ResolvedTextDirection {
        val layout = layoutOf(text)
        assertEquals("$text asks its own direction", TextDirection.Content, layout.layoutInput.style.textDirection)
        return layout.getParagraphDirection(0)
    }

    private fun rootWidth() = compose.onRoot().fetchSemanticsNode().boundsInRoot.width

    // One short line on its own width: it ends at the right edge and leaves room on the left.
    private fun assertFromTheRight(layout: TextLayoutResult) {
        assertEquals(ResolvedTextDirection.Rtl, layout.getParagraphDirection(0))
        assertEquals(1, layout.lineCount)
        assertEquals(layout.size.width.toFloat(), layout.getLineRight(0), 1f)
        assertTrue("the line starts at ${layout.getLineLeft(0)} px", layout.getLineLeft(0) > 0f)
    }

    @Test
    fun anArabicPostIsLaidOutFromTheRight() {
        card(arabic)
        val card = arabic.card!!
        assertFromTheRight(layoutOf(arabic.text))
        assertFromTheRight(layoutOf(card.title))
        assertFromTheRight(layoutOf(card.description!!))
        assertFromTheRight(layoutOf(arabic.quoted!!.text))
        assertEquals(ResolvedTextDirection.Rtl, layoutOf(arabic.authorName).getParagraphDirection(0))
        // Point 72: its handle still reads from the left.
        assertEquals(ResolvedTextDirection.Ltr, directionOf("@aljazeera"))
    }

    @Test
    fun aLatinPostIsLaidOutFromTheLeft() {
        card(latin)
        val body = layoutOf(latin.text)
        assertEquals(ResolvedTextDirection.Ltr, body.getParagraphDirection(0))
        assertEquals(1, body.lineCount)
        assertEquals(0f, body.getLineLeft(0), 1f)
        assertTrue("the line ends at ${body.getLineRight(0)} px", body.getLineRight(0) < body.size.width)
        assertEquals(ResolvedTextDirection.Ltr, layoutOf(latin.authorName).getParagraphDirection(0))
        assertEquals(ResolvedTextDirection.Ltr, directionOf("@microsoft"))
        // In a left-to-right layout the header starts on the left.
        assertTrue(boundsOf("@microsoft").left < rootWidth() / 2)
    }

    // Point 72, an Arabic phone: the header starts on the right, the Latin post still reads from the left, and its
    // "@handle" keeps its "@" in front.
    @Test
    fun inARightToLeftLayoutALatinPostKeepsItsHandleWhole() {
        card(latin, LayoutDirection.Rtl)
        assertTrue("the header starts on the right", boundsOf("@microsoft").right > rootWidth() / 2)
        assertEquals(ResolvedTextDirection.Ltr, directionOf("@microsoft"))
        assertEquals(ResolvedTextDirection.Ltr, directionOf(latin.text))
        assertEquals(0f, layoutOf(latin.text).getLineLeft(0), 1f)
    }

    @Test
    fun inARightToLeftLayoutAnArabicPostKeepsItsHandleWhole() {
        card(arabic, LayoutDirection.Rtl)
        assertTrue("the header starts on the right", boundsOf("@aljazeera").right > rootWidth() / 2)
        assertEquals(ResolvedTextDirection.Ltr, directionOf("@aljazeera"))
        assertEquals(ResolvedTextDirection.Rtl, directionOf(arabic.text))
        assertEquals(ResolvedTextDirection.Rtl, directionOf(arabic.authorName))
    }

    // Point 72: the quote's name and handle are two Texts (one Text "name  @handle" would not be found by either alone),
    // the Arabic name from the right, the handle from the left, after the name on the layout's end side.
    @Test
    fun aQuotesNameAndHandleTakeTheirOwnDirections() {
        card(arabicQuoting)
        val handle = "@${quoted.handle}"
        assertEquals(ResolvedTextDirection.Rtl, directionOf(quoted.name))
        assertEquals(ResolvedTextDirection.Ltr, directionOf(handle))
        assertTrue("the handle sits right of the name", boundsOf(handle).left >= boundsOf(quoted.name).right)
        assertFromTheRight(layoutOf(quoted.text))
    }

    @Test
    fun inARightToLeftLayoutAQuotesHandleFollowsItsNameOnTheLeft() {
        card(arabicQuoting, LayoutDirection.Rtl)
        val handle = "@${quoted.handle}"
        assertEquals(ResolvedTextDirection.Rtl, directionOf(quoted.name))
        assertEquals(ResolvedTextDirection.Ltr, directionOf(handle))
        assertTrue("the handle sits left of the name", boundsOf(handle).right <= boundsOf(quoted.name).left)
        assertFromTheRight(layoutOf(quoted.text))
    }

    // PostMeta's maxWidth: '70%' and flexShrink: 10: a long name stops at 70 % of the row on one line, the handle takes
    // the rest and is cut first.
    @Test
    fun aLongQuoteNameTakesAtMostSeventyPercent() {
        val long = quoted.copy(name = "ليلى بنت عبد الرحمن الحسيني من مدينة الدار البيضاء الكبرى", handle = "layla-bint-abdulrahman-alhusseini")
        card(arabicQuoting.copy(quoted = long))
        val handle = "@${long.handle}"
        val name = boundsOf(long.name)
        val row = boundsOf(handle).right - name.left
        assertEquals(0.7f * row, name.width, 2f)
        assertEquals(1, layoutOf(long.name).lineCount)
        assertTrue(layoutOf(long.name).isLineEllipsized(0))
        assertEquals(1, layoutOf(handle).lineCount)
        assertTrue(layoutOf(handle).isLineEllipsized(0))
    }

    // PostMeta writes the handle as the name when there is none, then again; here the handle shows once, alone, whole
    // in a right-to-left layout.
    @Test
    fun aQuoteWithoutANameShowsItsHandleOnce() {
        card(arabicQuoting.copy(quoted = quoted.copy(name = "")), LayoutDirection.Rtl)
        val handle = "@${quoted.handle}"
        assertEquals(1, compose.onAllNodesWithText(handle, useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(ResolvedTextDirection.Ltr, directionOf(handle))
        assertTrue("the handle starts on the right", boundsOf(handle).right > rootWidth() / 2)
    }

    // The post's own page: "@handle" from the left under the Arabic name from the right, in both layouts.
    private fun page(direction: LayoutDirection) = show(direction) {
        PostPage(
            listState = rememberLazyListState(),
            post = arabic,
            thread = ThreadState.Ready(Conversation(emptyList(), arabic, emptyList(), emptyList(), host = "www.linkedin.com")),
            onOpenProfile = { _, _ -> },
            onOpenPost = {},
            onRetry = {},
            shareLink = arabic.permalink
        )
    }

    @Test
    fun thePostPagesHandleReadsFromTheLeft() {
        page(LayoutDirection.Ltr)
        assertEquals(ResolvedTextDirection.Ltr, directionOf("@aljazeera"))
        assertTrue("the handle starts on the left", boundsOf("@aljazeera").left < rootWidth() / 2)
        assertEquals(ResolvedTextDirection.Rtl, directionOf(arabic.authorName))
    }

    @Test
    fun inARightToLeftLayoutThePostPageKeepsItsHandleWhole() {
        page(LayoutDirection.Rtl)
        assertEquals(ResolvedTextDirection.Ltr, directionOf("@aljazeera"))
        assertTrue("the handle starts on the right", boundsOf("@aljazeera").right > rootWidth() / 2)
        assertEquals(ResolvedTextDirection.Rtl, directionOf(arabic.authorName))
    }

    // A profile: with no name its "@handle" stands in the name's place, from the left in both layouts; an Arabic name
    // from the right.
    private fun profile(direction: LayoutDirection, name: String?) {
        val feed = Feed(
            handle = "aljazeera",
            displayName = name.orEmpty(),
            posts = emptyList(),
            fetchedFromHost = "www.linkedin.com",
            fetchedAtMillis = 0L
        )
        show(direction) {
            ProfileHeader(
                handle = feed.handle,
                name = name,
                kind = AccountKind.COMPANY,
                feed = feed,
                isFollowing = false,
                onToggleFollow = {},
                onOpenAvatar = {},
                onOpenBanner = {}
            )
        }
    }

    @Test
    fun aProfilesHandleReadsFromTheLeft() {
        profile(LayoutDirection.Ltr, name = null)
        assertEquals(ResolvedTextDirection.Ltr, directionOf("@aljazeera"))
        assertTrue("the handle starts on the left", boundsOf("@aljazeera").left < rootWidth() / 2)
    }

    @Test
    fun inARightToLeftLayoutAProfileKeepsItsHandleWhole() {
        profile(LayoutDirection.Rtl, name = null)
        assertTrue("the handle starts on the right", boundsOf("@aljazeera").right > rootWidth() / 2)
        assertEquals(ResolvedTextDirection.Ltr, directionOf("@aljazeera"))
    }

    @Test
    fun inARightToLeftLayoutAProfilesArabicNameReadsFromTheRight() {
        profile(LayoutDirection.Rtl, name = arabic.authorName)
        assertTrue("the name starts on the right", boundsOf(arabic.authorName).right > rootWidth() / 2)
        assertEquals(ResolvedTextDirection.Rtl, directionOf(arabic.authorName))
    }
}
