package com.linkedout.app

import com.linkedout.app.ui.glass.LocalGlass
import com.linkedout.app.ui.glass.glassGround
import com.linkedout.app.ui.glass.rememberGlassLook
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.activity.compose.LocalActivity
import com.linkedout.app.data.settings.Settings
import androidx.compose.runtime.CompositionLocalProvider
import com.linkedout.app.ui.component.LocalLeftHanded
import android.content.Intent
import android.graphics.Color
import android.widget.Toast
import com.linkedout.app.core.link.LinkRouter
import org.koin.android.ext.android.inject
import android.os.Bundle
import android.os.Looper
import com.linkedout.app.core.web.WebViewStartup
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.linkedout.app.data.settings.SettingsStore
import com.linkedout.app.data.settings.ThemeMode
import org.koin.compose.koinInject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.linkedout.app.feature.challenge.ChallengeBackstage
import com.linkedout.app.feature.challenge.ChallengeOverlay
import com.linkedout.app.navigation.LinkedOutApp
import com.linkedout.app.ui.theme.DisplayPrefs
import com.linkedout.app.ui.theme.LinkedOutTheme

class MainActivity : ComponentActivity() {

    private val links: LinkRouter by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Only on a real launch. A recreated activity already showed its link.
        if (savedInstanceState == null) receive(intent)
        // The WebView engine starts up once the main thread is idle, after the first frame, so a wall met later
        // finds Chromium loaded (WebViewStartup). Not before the frame: a cold start pays nothing for it.
        Looper.myQueue().addIdleHandler {
            WebViewStartup.initializeWebView(applicationContext)
            false
        }
        setContent {
            val store: SettingsStore = koinInject()
            val settings by store.settings.collectAsState()
            LinkedOutSurface(settings, under = { ChallengeBackstage() }, over = { ChallengeOverlay() }) {
                LinkedOutApp()
            }
        }
    }

    /** singleTask: a link tapped elsewhere while LinkedOut runs arrives here. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receive(intent)
    }

    private fun receive(intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_SEND) return
        if (links.offer(intent)) return
        val url = intent.dataString
        if (action == Intent.ACTION_VIEW && url != null) {
            // A LinkedIn page LinkedOut has no screen for, a job, a group or a
            // search. Hand it on rather than leaving the reader stuck here.
            LinkRouter.openOutside(this, url)
        } else {
            Toast.makeText(this, "No LinkedIn profile or post in what was shared", Toast.LENGTH_SHORT).show()
        }
    }
}

/**
 * The frame the whole app draws in: the theme chosen in Settings, the bars' icons, glass over Material You, the page's
 * text colour and the page's ground with its ambient light. Its own function so the tests draw the app's frame from
 * stored settings and every picture through it, [dynamicColor] off there for a fixed palette. Ported from Notes'
 * https://raw.githubusercontent.com/213YaZ786/Notes/main/app/src/main/java/com/yaz/notes/MainActivity.kt#NotesSurface
 * and MTGA's (quiet glass, the user 2026-11-01):
 * https://github.com/213YaZ786/MTGA/blob/main/app/src/main/java/com/mtga/app/MainActivity.kt#MainActivity
 * Text and icons with no colour of their own take the page's text colour, as Material's Surface provides its content
 * colour to what it holds (LocalContentColor provides contentColor); without it Compose draws them in Material's
 * default black, unreadable by night.
 * https://raw.githubusercontent.com/androidx/androidx/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Surface.kt#Surface
 * [under] and [over] are the hidden check and its status.
 * not ported: onCreate (in MainActivity.kt#MainActivity)
 * not ported: onNewIntent (in MainActivity.kt#MainActivity)
 * not ported: receive (in MainActivity.kt#MainActivity)
 * not ported: Surface (platform: no container drawn here)
 */
@Composable
internal fun LinkedOutSurface(
    settings: Settings,
    dynamicColor: Boolean = true,
    under: @Composable () -> Unit = {},
    over: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Status and navigation bar icons follow the app's theme, not only
    // the system's, so a forced light theme keeps dark icons.
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(dark) {
        activity?.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
        )
        onDispose { }
    }

    LinkedOutTheme(
        darkTheme = dark,
        dynamicColor = dynamicColor,
        pureBlack = settings.pureBlack,
        textScale = settings.textScale,
        display = DisplayPrefs(
            compact = settings.compactPosts,
            squareAvatars = settings.squareAvatars
        )
    ) {
        // Glass over Material You: the look for this theme, or none
        // when the reader turned it off, and the page's ground with
        // its ambient light under everything.
        val look = rememberGlassLook(MaterialTheme.colorScheme, settings.glass, quiet = true)
        // https://github.com/213YaZ786/Dialer/blob/main/app/src/main/java/com/yaz/dialer/ui/theme/DialerSurface.kt#DialerSurface
        CompositionLocalProvider(
            LocalGlass provides look,
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            LocalLeftHanded provides settings.leftHanded
        ) {
            Box(Modifier.fillMaxSize()) {
                // Order matters. The check runs underneath the app, which
                // hides it and takes every touch, and its status sits on top.
                // The page's ground is painted on the app, not under the
                // check: the screens are see through so the ambient light
                // shows, and the ground is what keeps the check hidden.
                under()
                Box(Modifier.fillMaxSize().glassGround(look, MaterialTheme.colorScheme.background)) {
                    content()
                }
                over()
            }
        }
    }
}
