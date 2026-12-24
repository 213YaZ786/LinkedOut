package com.linkedout.app.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.core.model.AccountKind
import com.linkedout.app.di.appModule
import com.linkedout.app.feature.accounts.AccountCard
import com.linkedout.app.feature.accounts.AccountRow
import com.linkedout.app.feature.accounts.CandidateCard
import com.linkedout.app.navigation.LocalReadableInset
import com.linkedout.app.ui.component.PageGutter
import java.util.concurrent.TimeUnit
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
 * Requests.md point 105: the rows of Accounts on the kit's ListCapsule, Dialer's Recents card. The app's own AccountCard
 * and CandidateCard with fixed data: unread, never read, a very long name, an Arabic name, then a profile not followed.
 * https://raw.githubusercontent.com/213YaZ786/Dialer/main/app/src/main/java/com/yaz/dialer/feature/recents/RecentsScreen.kt#CallLine
 * not ported: callBack, CallButton (platform: Dialer's calling classes are in no other app)
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class AccountsCapsuleDraftScreenshotTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    // The middle of the hour, so the age does not move between recording and comparing.
    private fun ago(hours: Long) = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(hours) - TimeUnit.MINUTES.toMillis(30)

    private fun row(handle: String, kind: AccountKind, name: String, headline: String, lastPostMillis: Long?, unread: Int) =
        AccountRow(
            handle = handle, kind = kind, name = name, avatarUrl = null,
            lastPostMillis = lastPostMillis, headline = headline, unread = unread
        )

    private val rows = listOf(
        row("sundarpichai", AccountKind.PERSON, "Sundar Pichai", "CEO at Google and Alphabet", ago(2), 3),
        // Never read: no age, no badge.
        row("chu-nantes", AccountKind.COMPANY, "CHU de Nantes", "Hospitals and Health Care", null, 0),
        row(
            "maria-fernanda", AccountKind.PERSON, "Maria Fernanda de los Angeles Rodriguez Villanueva y Santamaria",
            "Head of International Partnerships and Development", ago(36), 12
        ),
        row("abdelrahman", AccountKind.PERSON, "عبد الرحمن بن عبد العزيز", "مهندس برمجيات", ago(84), 1)
    )

    @Composable
    private fun Cards() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // The page scrolls, as Accounts' list does: at 200 % the cards are taller than the window.
                .verticalScroll(rememberScrollState())
                .systemBarsPadding()
                .padding(horizontal = PageGutter + LocalReadableInset.current),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { AccountCard(row = it, onClick = {}, onFile = {}, onUnfollow = {}) }
            CandidateCard(handle = "marie-dupont", kind = AccountKind.PERSON, onOpen = {}, onFollow = {})
        }
    }

    @Test
    fun draft() = capture("accounts_capsule_draft") { Cards() }

    @Test
    fun draftEdge() = captureEdge("accounts_capsule_draft") { Cards() }
}
