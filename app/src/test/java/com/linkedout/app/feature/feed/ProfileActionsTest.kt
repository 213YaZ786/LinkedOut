package com.linkedout.app.feature.feed

import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.core.graphics.drawable.IconCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.MainActivity
import com.linkedout.app.R
import com.linkedout.app.core.common.AppError
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.core.model.Feed
import com.linkedout.app.core.model.JobDetail
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.jobs.JobDetailContent
import com.linkedout.app.feature.jobs.JobDetailUiState
import com.linkedout.app.feature.jobs.createCalendarEventIntent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Points 87, 88, 91, 92: the intents the profile's and the offer's actions build, read as the phone gets them (action,
 * data, extras), the shortcut's id, label and intent, the buttons drawn only where they apply, and the header's row
 * at 200 % text on a phone. Set up as this app's ContentDirectionTest (Koin with the app's module, the app's own frame).
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/ui/component/ContentDirectionTest.kt#ContentDirectionTest
 * The intents are the sources of the main code:
 * https://android.googlesource.com/platform/packages/apps/Contacts/+/refs/heads/main/src/com/android/contacts/util/StructuredPostalUtils.java#getViewPostalAddressIntent
 * https://android.googlesource.com/platform/packages/apps/Dialer/+/refs/heads/main/java/com/android/dialer/util/IntentUtil.java#getNewContactIntent
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#getInfo
 * https://github.com/google/google-ctf/blob/master/2020/quals/pwn-app-ads/app/ads-impl/src/main/java/com/ads/sdk/impl/webview/AdWebViewClient.java#L73-L79
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class ProfileActionsTest {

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

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val feed = Feed(
        handle = "jane-doe",
        displayName = "Jane Doe",
        posts = emptyList(),
        fetchedFromHost = "www.linkedin.com",
        fetchedAtMillis = 0L,
        location = "Paris, France",
        currentCompany = "Acme",
        headline = "Nurse at Acme"
    )

    private val offer = JobDetail(
        id = "4001",
        title = "Registered nurse",
        company = "Acme Hospital",
        location = "Lyon, France",
        description = "Night shifts.",
        url = "https://www.linkedin.com/jobs/view/4001"
    )

    private fun rows(intent: Intent): List<ContentValues> =
        intent.getParcelableArrayListExtra(ContactsContract.Intents.Insert.DATA, ContentValues::class.java).orEmpty()

    // The place: ACTION_VIEW on geo:0,0?q= the place, encoded (point 87).
    @Test
    fun thePlaceOpensTheMapsAppOnAGeoQuery() {
        val intent = getViewPostalAddressIntent("Paris, France")
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("geo:0,0?q=Paris%2C%20France", intent.dataString)
    }

    // A tap on the place's row starts that intent.
    @Test
    fun aTapOnThePlaceStartsTheMapsIntent() {
        show { ProfileHeader("jane-doe", "Jane Doe", AccountKind.PERSON, feed, false, {}, {}, {}) }
        compose.onNodeWithText("Paris, France").performClick()
        val started = shadowOf(compose.activity).nextStartedActivity
        assertNotNull(started)
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("geo:0,0?q=Paris%2C%20France", started.dataString)
    }

    // A person: name, job title, employer, and the public address as a website row (point 91).
    @Test
    fun aPersonsContactCarriesNameTitleCompanyAndWebsite() {
        val intent = getNewContactIntent("jane-doe", AccountKind.PERSON, "Jane Doe", feed)
        assertEquals(Intent.ACTION_INSERT, intent.action)
        assertEquals(ContactsContract.Contacts.CONTENT_URI, intent.data)
        assertEquals("Jane Doe", intent.getStringExtra(ContactsContract.Intents.Insert.NAME))
        assertEquals("Nurse at Acme", intent.getStringExtra(ContactsContract.Intents.Insert.JOB_TITLE))
        assertEquals("Acme", intent.getStringExtra(ContactsContract.Intents.Insert.COMPANY))
        val website = rows(intent).single()
        assertEquals(ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE, website.getAsString(ContactsContract.Data.MIMETYPE))
        assertEquals("https://www.linkedin.com/in/jane-doe", website.getAsString(ContactsContract.CommonDataKinds.Website.URL))
    }

    // A company keeps its name in the company field only, its page is the website row.
    @Test
    fun aCompanysContactKeepsItsNameInTheCompanyFieldOnly() {
        val intent = getNewContactIntent("acme", AccountKind.COMPANY, "Acme", feed)
        assertEquals("Acme", intent.getStringExtra(ContactsContract.Intents.Insert.NAME))
        assertEquals("Acme", intent.getStringExtra(ContactsContract.Intents.Insert.COMPANY))
        assertFalse(intent.hasExtra(ContactsContract.Intents.Insert.JOB_TITLE))
        assertEquals(
            "https://www.linkedin.com/company/acme",
            rows(intent).single().getAsString(ContactsContract.CommonDataKinds.Website.URL)
        )
    }

    // Without a name the handle stands in, as the header does.
    @Test
    fun aProfileWithoutANameUsesItsHandle() {
        val intent = getNewContactIntent("jane-doe", AccountKind.PERSON, null, null)
        assertEquals("jane-doe", intent.getStringExtra(ContactsContract.Intents.Insert.NAME))
        assertFalse(intent.hasExtra(ContactsContract.Intents.Insert.COMPANY))
    }

    // The shortcut: an id per page, the profile's name as label, a VIEW of its public address into MainActivity (point 88).
    @Test
    fun theShortcutOpensTheProfilesPageInTheApp() {
        val icon = IconCompat.createWithResource(context, R.mipmap.ic_launcher)
        val info = getInfo(context, "jane-doe", AccountKind.PERSON, "Jane Doe", icon)
        assertEquals(context.packageName + ".shortcut.in.jane-doe", info.id)
        assertEquals("Jane Doe", info.shortLabel.toString())
        val intent = info.intent
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://www.linkedin.com/in/jane-doe", intent.dataString)
        assertEquals(ComponentName(context, MainActivity::class.java), intent.component)
        assertEquals(context.packageName, intent.`package`)
    }

    // The launcher starts the shortcut from another app: with enforceIntentFilter an explicit intent must match a filter of
    // MainActivity. A copy without its component, its package set to the app's, must resolve to MainActivity.
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#getInfo
    private fun resolvesToMainActivity(kind: AccountKind, handle: String) {
        val icon = IconCompat.createWithResource(context, R.mipmap.ic_launcher)
        val copy = Intent(getInfo(context, handle, kind, null, icon).intent).setComponent(null).setPackage(context.packageName)
        val found = context.packageManager.queryIntentActivities(copy, PackageManager.MATCH_DEFAULT_ONLY)
        assertEquals(listOf(MainActivity::class.java.name), found.map { it.activityInfo.name })
    }

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#getInfo
    @Test
    fun aPersonsShortcutMatchesMainActivitysViewFilter() = resolvesToMainActivity(AccountKind.PERSON, "jane-doe")

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/feature/feed/FeedScreen.kt#getInfo
    @Test
    fun aCompanysShortcutMatchesMainActivitysViewFilter() = resolvesToMainActivity(AccountKind.COMPANY, "acme")

    @Test
    fun aCompanysShortcutHasItsOwnIdAndAddress() {
        val icon = IconCompat.createWithResource(context, R.mipmap.ic_launcher)
        val info = getInfo(context, "acme", AccountKind.COMPANY, null, icon)
        assertEquals(context.packageName + ".shortcut.company.acme", info.id)
        assertEquals("acme", info.shortLabel.toString())
        assertEquals("https://www.linkedin.com/company/acme", info.intent.dataString)
    }

    // The offer: ACTION_INSERT on the events' address, no time given (point 92).
    @Test
    fun theOffersEventCarriesTitleDescriptionAndPlaceButNoTime() {
        val intent = createCalendarEventIntent(offer)
        assertEquals(Intent.ACTION_INSERT, intent.action)
        assertEquals(CalendarContract.Events.CONTENT_URI, intent.data)
        assertEquals("Apply: Registered nurse, Acme Hospital", intent.getStringExtra(CalendarContract.Events.TITLE))
        assertEquals("https://www.linkedin.com/jobs/view/4001", intent.getStringExtra(CalendarContract.Events.DESCRIPTION))
        assertEquals("Lyon, France", intent.getStringExtra(CalendarContract.Events.EVENT_LOCATION))
        assertFalse(intent.hasExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME))
        assertFalse(intent.hasExtra(CalendarContract.EXTRA_EVENT_END_TIME))
    }

    @Test
    fun anOfferWithoutCompanyOrPlaceLeavesThemOut() {
        val intent = createCalendarEventIntent(offer.copy(company = "", location = ""))
        assertEquals("Apply: Registered nurse", intent.getStringExtra(CalendarContract.Events.TITLE))
        assertFalse(intent.hasExtra(CalendarContract.Events.EVENT_LOCATION))
    }

    // The offer's round button hands that intent to the phone.
    @Test
    fun theOffersCalendarButtonStartsTheEventIntent() {
        show {
            JobDetailContent(
                id = offer.id,
                state = JobDetailUiState(loading = false, detail = offer),
                kept = false,
                onToggleSave = {},
                onRetry = {},
                onOpenCompany = { _, _ -> }
            )
        }
        compose.onNodeWithContentDescription("Add to calendar").performClick()
        val started = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Intent.ACTION_INSERT, started.action)
        assertEquals(CalendarContract.Events.CONTENT_URI, started.data)
    }

    // The buttons exist only where they apply: no pin button where the launcher cannot pin.
    @Test
    fun noPinButtonWhereTheLauncherCannotPin() {
        show { ProfileHeader("jane-doe", "Jane Doe", AccountKind.PERSON, feed, false, {}, {}, {}, onAddToHome = null) }
        compose.onAllNodesWithContentDescription("Add to home screen").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Add to contacts").assertCountEquals(0)
    }

    @Test
    fun theButtonsAreDrawnWhereTheyApply() {
        show {
            ProfileHeader(
                "jane-doe", "Jane Doe", AccountKind.PERSON, feed, false, {}, {}, {},
                onAddToHome = {}, onAddToContacts = {}
            )
        }
        compose.onAllNodesWithContentDescription("Add to home screen").assertCountEquals(1)
        compose.onAllNodesWithContentDescription("Add to contacts").assertCountEquals(1)
    }

    // The header's row at 200 % text on a 360 dp phone: every button inside the window, none nearer to the right edge
    // than the gutter (16 dp), and none over the avatar's side.
    @Test
    fun theHeadersRowAt200PercentTextKeepsTheGutter() {
        val savedQualifiers = RuntimeEnvironment.getQualifiers()
        val savedFontScale = RuntimeEnvironment.getFontScale()
        try {
            RuntimeEnvironment.setQualifiers("w360dp-h760dp-xhdpi")
            RuntimeEnvironment.setFontScale(2f)
            show {
                ProfileHeader(
                    "jane-doe", "Jane Doe", AccountKind.PERSON, feed, false, {}, {}, {},
                    onAddToHome = {}, onAddToContacts = {}
                )
            }
            val width = compose.onRoot().fetchSemanticsNode().boundsInRoot.width
            val gutter = 16 * compose.density.density
            val bounds = listOf(
                compose.onNodeWithContentDescription("Add to home screen").fetchSemanticsNode().boundsInRoot,
                compose.onNodeWithContentDescription("Add to contacts").fetchSemanticsNode().boundsInRoot,
                compose.onNodeWithText("Follow", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            )
            bounds.forEach {
                assertTrue("$it right of ${width - gutter}", it.right <= width - gutter + 0.5f)
                assertTrue("$it left of 0", it.left >= 0f)
            }
            val avatar = (94 + 10 + 8) * compose.density.density
            bounds.forEach { assertTrue("$it over the avatar", it.left >= avatar - 0.5f) }
        } finally {
            RuntimeEnvironment.setQualifiers(savedQualifiers)
            if (RuntimeEnvironment.getFontScale() != savedFontScale) RuntimeEnvironment.setFontScale(savedFontScale)
        }
    }

    // Point 89: the about folded at ABOUT_LINES with Show more, opened with Show less, folded again by a second tap.
    // Taken from the card's own test, ShowMoreTest:
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/ui/component/ShowMoreTest.kt#ShowMoreTest
    private fun withAbout(lines: Int) = feed.copy(bio = (1..lines).joinToString("\n") { "About line $it" })

    private fun aboutHeader(about: Feed) = show {
        ProfileHeader("jane-doe", "Jane Doe", AccountKind.PERSON, about, false, {}, {}, {})
    }

    @Test
    fun aLongAboutIsFoldedAtFourLinesWithShowMore() {
        aboutHeader(withAbout(12))
        compose.onNodeWithText("Show more").assertExists()
        assertTrue(compose.onAllNodesWithText("Show less").fetchSemanticsNodes().isEmpty())
        val about = compose.onNode(hasText("About line 1", substring = true)).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        about.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertTrue("folded", layouts.single().hasVisualOverflow)
        assertEquals(ABOUT_LINES, layouts.single().lineCount)
    }

    @Test
    fun aShortAboutHasNoButton() {
        aboutHeader(withAbout(2))
        assertTrue(compose.onAllNodesWithText("Show more").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Show less").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun aTapOpensTheAboutAndASecondFoldsIt() {
        aboutHeader(withAbout(12))
        compose.onNodeWithText("Show more").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.onNodeWithText("Show less").assertExists()
        assertTrue(compose.onAllNodesWithText("Show more").fetchSemanticsNodes().isEmpty())
        // The opened header is taller than the test window: the tap goes through the semantics, not a touch.
        compose.onNodeWithText("Show less").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.onNodeWithText("Show more").assertExists()
    }

    private fun show(content: @Composable () -> Unit) {
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) { content() }
            }
        }
        compose.waitForIdle()
    }
}
