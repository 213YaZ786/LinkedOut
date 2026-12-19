package com.linkedout.app.screenshot

import androidx.activity.compose.setContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.ui.component.LocalNavAnimatedScope
import com.linkedout.app.ui.component.LocalSharedTransitionScope
import com.linkedout.app.ui.component.sharedPostElement
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * Point 81: the page's entry and the avatar's flight, drawn at set times of the main clock (stopped, advanced to each
 * instant, then captured), as AnimationFilmstripDraftScreenshotTest takes its frames, the times being 0, 1/3, 2/3 of the
 * spring and the settled page. The NavHost's transitions and the shared layer are LinkedOutNavHost's, the key
 * "avatar-" + the post's id is the card's and the post page's. The avatar boxes are plain squares carrying
 * sharedPostElement, so their bounds can be read after it (Avatar's own box holds the picture inside).
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/navigation/FrontrApp.kt#FrontrNavHost
 * https://developer.android.com/develop/ui/compose/testing/time-manipulation
 */
@OptIn(ExperimentalRoborazziApi::class, ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class NavEntryFlightFilmstripTest {

    @get:org.junit.Rule
    val compose = androidx.compose.ui.test.junit4.createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val options = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0f)
    )

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/navigation/FrontrApp.kt#FrontrNavHost
    // The list page holds the card's avatar at the top left, the post page its own at another place and size.
    private fun stage(night: Boolean, onController: (NavHostController) -> Unit) {
        compose.activity.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                LinkedOutSurface(Settings(themeMode = if (night) ThemeMode.DARK else ThemeMode.LIGHT), dynamicColor = false) {
                    val navController = rememberNavController()
                    onController(navController)
                    val motionScheme = MaterialTheme.motionScheme
                    SharedTransitionLayout {
                        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                            NavHost(
                                navController = navController,
                                startDestination = "list",
                                modifier = Modifier.fillMaxSize(),
                                enterTransition = {
                                    scaleIn(initialScale = 0.94f, animationSpec = motionScheme.defaultSpatialSpec()) +
                                        fadeIn(animationSpec = motionScheme.defaultEffectsSpec())
                                },
                                exitTransition = { fadeOut(animationSpec = motionScheme.defaultEffectsSpec()) },
                                popEnterTransition = { fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) },
                                popExitTransition = {
                                    scaleOut(targetScale = 0.94f, animationSpec = motionScheme.defaultSpatialSpec()) +
                                        fadeOut(animationSpec = motionScheme.defaultEffectsSpec())
                                }
                            ) {
                                composable("list") {
                                    CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                                            Text("Home", modifier = Modifier.align(Alignment.Center))
                                            Box(
                                                Modifier
                                                    .offset(24.dp, 96.dp)
                                                    .size(44.dp)
                                                    .sharedPostElement("avatar-42")
                                                    .testTag("card-avatar")
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                }
                                composable("post") {
                                    CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
                                            Text("Post", modifier = Modifier.align(Alignment.Center))
                                            Box(
                                                Modifier
                                                    .offset(160.dp, 300.dp)
                                                    .size(48.dp)
                                                    .sharedPostElement("avatar-42")
                                                    .testTag("post-avatar")
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun bounds(tag: String): Rect =
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode("no node $tag").boundsInRoot

    // https://developer.android.com/develop/ui/compose/testing/time-manipulation
    @Test
    fun theAvatarFliesFromTheCardToThePostAsThePageEnters() = flight(night = false)

    // https://developer.android.com/develop/ui/compose/testing/time-manipulation
    @Test
    fun theAvatarFliesFromTheCardToThePostAsThePageEntersByNight() = flight(night = true)

    // https://developer.android.com/develop/ui/compose/testing/time-manipulation
    private fun flight(night: Boolean) {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        run {
            var controller: NavHostController? = null
            compose.mainClock.autoAdvance = false
            stage(night) { controller = it }
            compose.mainClock.advanceTimeByFrame()
            compose.mainClock.advanceTimeBy(1000)
            val card = bounds("card-avatar")
            compose.runOnIdle { controller!!.navigate("post") }
            // The first frame of the entry is time 0.
            compose.mainClock.advanceTimeByFrame()
            compose.mainClock.advanceTimeByFrame()
            compose.mainClock.advanceTimeBy(16)
            // The page's spring is read as 600 ms: its thirds and the settled page.
            val times = listOf(0, 200, 400, 1200)
            val seen = mutableListOf<Rect>()
            var elapsed = 0
            times.forEach { t ->
                val step = t - elapsed
                if (step > 0) compose.mainClock.advanceTimeBy(step.toLong())
                elapsed = t
                seen += bounds("post-avatar")
                compose.onRoot().captureRoboImage(
                    "src/test/screenshots/nav_entry_${t}ms_${if (night) "dark" else "light"}.png",
                    roborazziOptions = options
                )
            }
            val target = seen.last()
            // It starts at the card's place, ends at the post's own, and is between at the two thirds.
            assertTrue("start $seen vs card $card", abs(seen[0].center.x - card.center.x) < abs(target.center.x - card.center.x) / 3)
            assertTrue("settled $target", abs(target.width - 48f * RuntimeEnvironment.getApplication().resources.displayMetrics.density) < 2f)
            assertTrue("moved $seen", seen[1].center.x > seen[0].center.x && seen[2].center.x > seen[1].center.x)
            assertTrue("arrived $seen", seen[3].center.x >= seen[2].center.x && seen[3].center.y >= seen[2].center.y)
            compose.mainClock.autoAdvance = true
        }
    }
}
