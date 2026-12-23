package com.linkedout.app.feature.jobs

import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.di.appModule
import com.linkedout.app.navigation.ReadableScroll
import com.linkedout.app.screenshot.ScreenshotBase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Point 101: on the Jobs card each field keeps its shape, read on the drawn page by day and by night. A pixel inside the
 * field near its left end differs from the card's pixel just outside it at the same height.
 * The pixels are read from captureToImage, as androidx's SurfaceTest reads a drawn node
 * https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/androidDeviceTest/kotlin/androidx/compose/material3/SurfaceTest.kt
 * The page is framed and Koin started as this app's JobsScreenshotTest and ScreenshotBase do
 * https://github.com/213YaZ786/LinkedOut/blob/main/app/src/test/java/com/linkedout/app/screenshot/ScreenshotBase.kt#capture
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class JobsFieldShapeTest : ScreenshotBase() {

    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    @After
    fun stopKoinAgain() = stopKoin()

    @Test
    fun theFieldsOfTheCardKeepTheirShape() {
        RuntimeEnvironment.setQualifiers("w411dp-h914dp-420dpi")
        val read = listOf(false, true).flatMap { night ->
            compose.activity.setContent {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    val settings = Settings(themeMode = if (night) ThemeMode.DARK else ThemeMode.LIGHT)
                    LinkedOutSurface(settings, dynamicColor = false) {
                        key(night) {
                            ReadableScroll {
                                JobsContent(
                                    state = JobsUiState(),
                                    saved = emptyList(),
                                    setKeywords = {},
                                    setLocation = {},
                                    search = {},
                                    setFilters = {},
                                    loadMore = {},
                                    onOpenJob = {}
                                )
                            }
                        }
                    }
                }
            }
            compose.waitForIdle()
            val picture = compose.onRoot().captureToImage().asAndroidBitmap()
            val fields = compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes()
            assertEquals("the two fields of the card", 2, fields.size)
            val density = compose.activity.resources.displayMetrics.density
            fields.mapIndexed { index, field ->
                val bounds = field.boundsInRoot
                val y = bounds.center.y.roundToInt()
                val inside = picture.getPixel((bounds.left + 8 * density).roundToInt(), y)
                val outside = picture.getPixel((bounds.left - 4 * density).roundToInt(), y)
                val difference = listOf(16, 8, 0).fold(0) { most, shift ->
                    max(most, abs((inside shr shift and 0xFF) - (outside shr shift and 0xFF)))
                }
                val line = "${if (night) "night" else "day"} field $index inside #${Integer.toHexString(inside)} " +
                    "card #${Integer.toHexString(outside)} difference $difference"
                println(line)
                line to difference
            }
        }
        assertTrue(read.joinToString("; ") { it.first }, read.all { it.second >= 4 })
    }
}
