package com.linkedout.app.screenshot

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.R
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Feed
import com.linkedout.app.core.model.Post
import com.linkedout.app.core.model.PostStats
import com.linkedout.app.core.model.ProfileStats
import com.linkedout.app.feature.feed.ProfileHeader
import com.linkedout.app.di.appModule
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.Avatar
import com.linkedout.app.ui.component.BannerAction
import com.linkedout.app.ui.component.BoldButton
import com.linkedout.app.ui.component.PostCard
import com.linkedout.app.ui.component.Zone
import com.linkedout.app.ui.component.ZoneGap
import com.linkedout.app.ui.component.statusBarTop
import com.linkedout.app.ui.icon.LinkedOutIcons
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
 * The profile header's pictures (requests.md points 37 and 89), drawn by the app's own ProfileHeader over fixed data:
 * the banner edge to edge from the window's top, the avatar in its ring, Follow, the name, the headline, the followers,
 * the about folded at four lines with Show more, then location, company and school, and a company's website.
 * Frames: profile_header_linkedout_draft_person, _company, _following, _long, _pull (the pull of LinkedOut's own mark,
 * 72 dp with no disc, over the banner, the card unchanged under it), _today (ProfileZone's redraw of today's card, for
 * the comparison), each on phone and tablet, light and dark, and the edge pictures (200 % text, 360 dp phone) of the
 * person, the long one and the company.
 * Ports:
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/test/java/com/mtga/app/screenshot/ProfileHeaderDraftScreenshotTest.kt#ProfileHeaderDraftScreenshotTest
 * The pull layer and the mark stand-in are the local draft's (LoadingMark does not draw on Robolectric), the today card
 * its redraw of ProfileZone:
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/PullLoadDraftScreenshotTest.kt#ProposedIndicator
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/PullLoadDraftScreenshotTest.kt#MarkStandIn
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/feed/FeedScreen.kt#ProfileZone
 * not ported: the MTGA draft's own mockup of the header (its Follow button, metrics and icons: the real ProfileHeader is
 * drawn instead, in LinkedOut's FeedScreen.kt#ProfileHeader), the pull's snapshotFlow, haptic tick and animated hold
 * (platform: a picture feels nothing, Robolectric holds the clock still).
 */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ProfileHeaderLinkedOutDraftScreenshotTest : ScreenshotBase() {

    // PostCard reads the post marks through Koin.
    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The cards write the age against the clock, so the data is dated from it, as the other drafts do.
    private val now = System.currentTimeMillis()

    private fun posts(content: HeaderContent) = listOf(
        Post(
            id = "7392000000000000011",
            authorHandle = content.handle,
            authorName = content.name,
            text = "Merci aux équipes qui ont fait de cette semaine une réussite, sur chaque site et à chaque poste.",
            publishedAtMillis = now - 3 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/${content.handle}_activity-7392000000000000011-abcd",
            stats = PostStats(replies = 12, reposts = 31, likes = 540)
        ),
        Post(
            id = "7392000000000000012",
            authorHandle = content.handle,
            authorName = content.name,
            text = "Trois enseignements de notre démarche qualité, partagés avec celles et ceux qui la portent.",
            publishedAtMillis = now - 2 * 24 * 60 * 60 * 1000,
            permalink = "https://www.linkedin.com/posts/${content.handle}_activity-7392000000000000012-efgh",
            stats = PostStats(replies = 4, reposts = 9, likes = 210)
        )
    )

    // The page's data as the real header reads it: a company keeps its industry in currentCompany and its address in
    // website, as LinkedInSource's parser fills a Feed. Frontr's UserPageScreenshotTest builds its page the same way:
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/UserPageScreenshotTest.kt#subPagePlain
    private fun feedOf(content: HeaderContent) = Feed(
        handle = content.handle,
        displayName = content.name,
        posts = posts(content),
        fetchedFromHost = "www.linkedin.com",
        fetchedAtMillis = now,
        bio = content.about,
        location = content.location,
        currentCompany = if (content.website != null) content.headline else content.currentCompany,
        school = content.school,
        website = content.website,
        stats = ProfileStats(followers = content.followers.filter { it.isDigit() }.toLong()),
        headline = if (content.website != null) null else content.headline
    )

    // A person at rest: the headline, two lines of about, location, company and school.
    @Test
    fun person() = capture("profile_header_linkedout_draft_person") { Screen(following = false, content = PersonContent) }

    // A company: its industry under the name, a website on its own row, an about folded at four lines.
    @Test
    fun company() = capture("profile_header_linkedout_draft_company") { Screen(following = false, content = CompanyContent) }

    // The second state of the button: Following.
    @Test
    fun followingState() = capture("profile_header_linkedout_draft_following") { Screen(following = true, content = PersonContent) }

    // Long content: a two line name, a long headline and location, an about folded at four lines.
    @Test
    fun long() = capture("profile_header_linkedout_draft_long") { Screen(following = false, content = LongContent) }

    // The profile pulled down: LinkedOut's own mark, 72 dp with no disc, over the banner, the card unchanged under it.
    @Test
    fun pull() = capture("profile_header_linkedout_draft_pull") {
        Box(Modifier.fillMaxSize()) {
            Screen(following = false, content = PersonContent)
            PullIndicator(fraction = 1f, refreshing = false, modifier = Modifier.align(Alignment.TopCenter).padding(top = statusBarTop()))
        }
    }

    // A person's page, followed, "Glass effects" off: stock Material 3 (Suite U19), drawn by the app's own ProfileHeader
    // (Follow as Material's outlined button) over its posts. Frontr's subPagePlain with ScreenshotBase's plain:
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/screenshot/UserPageScreenshotTest.kt#subPagePlain
    @Test
    fun profilePlain() = capture("profile_page", plain = true) { Screen(following = true, content = PersonContent) }

    // Today's card, ProfileZone, for the comparison.
    @Test
    fun today() = capture("profile_header_linkedout_draft_today") { Today(content = PersonContent) }

    // Edge: 200 % text and a 360 dp phone.
    @Test
    fun edge() = captureEdge("profile_header_linkedout_draft_person") { Screen(following = false, content = PersonContent) }

    @Test
    fun companyEdge() = captureEdge("profile_header_linkedout_draft_company") { Screen(following = false, content = CompanyContent) }

    // The same long content at 200 % text and a 360 dp phone.
    @Test
    fun longEdge() = captureEdge("profile_header_linkedout_draft_long") { Screen(following = false, content = LongContent) }

    // The app's own header over its posts, a company when it has a website.
    @Composable
    private fun Screen(following: Boolean, content: HeaderContent) {
        Column(Modifier.fillMaxSize()) {
            ProfileHeader(
                handle = content.handle,
                name = content.name,
                kind = if (content.website != null) AccountKind.COMPANY else AccountKind.PERSON,
                feed = feedOf(content),
                isFollowing = following,
                onToggleFollow = {},
                onOpenAvatar = {},
                onOpenBanner = {},
                onAddToHome = {},
                onAddToContacts = {}
            )
            Column(
                Modifier.padding(horizontal = LocalReadableInset.current),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                posts(content).forEach { PostCard(post = it, onClick = {}, onOpenLink = {}, onDownload = {}) }
            }
        }
    }

    // Today: the card under the status bar, then the posts.
    @Composable
    private fun Today(content: HeaderContent) {
        Column(Modifier.fillMaxSize().padding(top = statusBarTop())) {
            ProfileCard(content)
            Column(
                Modifier.padding(horizontal = LocalReadableInset.current),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                posts(content).forEach { PostCard(post = it, onClick = {}, onOpenLink = {}, onDownload = {}) }
            }
        }
    }

    /**
     * FeedScreen.kt's ProfileZone with fixed data, as PullLoadDraftScreenshotTest redraws it: Back top left, Refresh top
     * right, the avatar, the name, the handle and Follow, centred, inset 12 dp in the card.
     * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/main/java/com/linkedout/app/feature/feed/FeedScreen.kt#ProfileZone
     */
    @Composable
    private fun ProfileCard(content: HeaderContent) {
        Zone(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = ZoneGap)
        ) {
            Box {
                Box(Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 12.dp)) {
                    BannerAction(icon = LinkedOutIcons.ArrowBack, label = "Back", onClick = {})
                }
                Box(Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 12.dp)) {
                    BannerAction(icon = LinkedOutIcons.Refresh, label = "Refresh", onClick = {})
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Avatar(url = null, name = content.name, size = 88.dp)
                    Text(content.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(
                        "@${content.handle}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    BoldButton(onClick = {}, filled = true, modifier = Modifier.padding(top = 8.dp)) { Text("Follow") }
                }
            }
        }
    }

    // The proposal's pull layer as PullLoadDraftScreenshotTest draws it: no Surface, no glass, no shadow; the mark alone
    // at 72 dp sliding down from the top edge by fraction x threshold.
    // https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/PullLoadDraftScreenshotTest.kt#ProposedIndicator
    @Composable
    private fun PullIndicator(fraction: Float, refreshing: Boolean, modifier: Modifier) {
        val threshold = PullToRefreshDefaults.PositionalThreshold
        Box(
            modifier.graphicsLayer {
                translationY = fraction * threshold.toPx() - this.size.height
                alpha = maxOf((fraction * 2f).coerceIn(0f, 1f), if (refreshing) 1f else 0f)
            }
        ) {
            MarkStandIn(72.dp)
        }
    }

    // LoadingMark's two bitmaps as plain images, at any size: the running mark's place in a picture.
    @Composable
    private fun MarkStandIn(size: Dp) {
        val body = ImageBitmap.imageResource(R.drawable.lo_mark_body)
        val shine = ImageBitmap.imageResource(R.drawable.lo_mark_shine)
        Box(Modifier.size(size)) {
            Image(body, contentDescription = null, modifier = Modifier.fillMaxSize())
            Image(shine, contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }
}

// The fields of LinkedIn's Feed (core/model Post.kt): displayName, avatarUrl, bannerUrl, bio, location, currentCompany,
// school, headline (a company's industry), stats.followers; the website of a company.
private class HeaderContent(
    val name: String, val handle: String, val headline: String?, val about: String?, val location: String?,
    val currentCompany: String?, val school: String?, val website: String?, val followers: String
)

private val PersonContent = HeaderContent(
    "Marie Dupont", "marie-dupont", "Directrice des soins, CHU de Nantes",
    "Je dirige la direction des soins du CHU de Nantes depuis 2019. Ancienne infirmière anesthésiste, je travaille " +
        "sur la qualité des parcours et la formation des équipes soignantes.",
    "Nantes, Pays de la Loire", "CHU de Nantes", "Université de Nantes", null, "1 204"
)

private val CompanyContent = HeaderContent(
    "CHU de Nantes", "chu-nantes", "Hospitals and Health Care",
    "Le CHU de Nantes est le premier employeur de la région. Il accueille chaque année plus de 700 000 patients dans " +
        "ses hôpitaux, forme les professionnels de santé de demain et conduit des programmes de recherche reconnus au " +
        "niveau international. Nos équipes sont engagées au quotidien pour l'accès aux soins de tous.",
    "Nantes, Pays de la Loire", null, null, "chu-nantes.fr", "49 851"
)

private val LongContent = HeaderContent(
    "Marie-Hélène Dupont-Lefebvre de la Roche-Saint-Aubin, Directrice générale adjointe", "marie-helene-dupont-lefebvre",
    "Directrice générale adjointe chargée de la qualité, de la sécurité des soins et de la gestion des risques, Centre " +
        "hospitalier universitaire de Nantes et groupement hospitalier de territoire Loire-Atlantique",
    "Depuis plus de vingt ans au service des patients et des équipes, sur trois sites et dans quatre régions. Je " +
        "travaille sur la qualité des parcours, la formation des professionnels, la gestion des risques et le dialogue " +
        "avec les usagers. Les opinions exprimées ici n'engagent que moi, et je réponds à chaque message.",
    "Nantes, Pays de la Loire, France, et déplacements fréquents dans toute la région Grand Ouest",
    "Centre hospitalier universitaire de Nantes", "École des hautes études en santé publique de Rennes", null,
    "12 345"
)
