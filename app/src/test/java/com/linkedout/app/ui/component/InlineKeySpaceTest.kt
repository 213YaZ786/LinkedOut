package com.linkedout.app.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.linkedout.app.LinkedOutSurface
import com.linkedout.app.core.model.MediaItem
import com.linkedout.app.core.model.MediaType
import com.linkedout.app.core.model.Post
import com.linkedout.app.data.settings.Settings
import com.linkedout.app.data.settings.ThemeMode
import com.linkedout.app.di.appModule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * keySpace changes the playable set: the same posts under another folder's keys play again, which a plain
 * remember(posts) would leave on the old keys.
 * https://github.com/213YaZ786/Frontr/blob/main/app/src/main/java/com/frontr/app/ui/component/InlinePlayback.kt#rememberInlineTarget
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, sdk = [36])
class InlineKeySpaceTest {

    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    // Koin started with the app's module, as ShowMoreTest does (rememberMediaPolicy asks for it), after Frontr's
    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/ui/component/ShowMoreTest.kt#startKoinOnce
    @Before
    fun startKoinOnce() {
        startKoin {
            androidContext(compose.activity.applicationContext)
            modules(appModule)
        }
    }

    // https://github.com/213YaZ786/Frontr/blob/main/app/src/test/java/com/frontr/app/ui/component/ShowMoreTest.kt#stopKoinAgain
    @After
    fun stopKoinAgain() = stopKoin()

    private val video = Post(
        id = "7392000000000000009",
        authorHandle = "sundarpichai",
        authorName = "Sundar Pichai",
        text = "A video",
        publishedAtMillis = 0L,
        permalink = "https://www.linkedin.com/posts/sundarpichai_activity-7392000000000000009-abcd",
        media = listOf(MediaItem("https://media.licdn.com/p.jpg", "https://dms.licdn.com/v.mp4", MediaType.VIDEO))
    )

    @Test
    fun theFolderChangeRebuildsThePlayableKeys() {
        var folder by mutableStateOf("A")
        var target: String? = null
        compose.setContent {
            LinkedOutSurface(Settings(themeMode = ThemeMode.LIGHT), dynamicColor = false) {
                Column {
                    val listState = rememberLazyListState()
                    val posts = listOf(video)
                    // The key carries the folder, as Home's feedItemKey does; the posts themselves stay the same.
                    target = rememberInlineTarget(
                        listState = listState,
                        posts = posts,
                        keyOf = { folder + it.id },
                        paused = false,
                        keySpace = folder
                    )
                    LazyColumn(state = listState, modifier = Modifier.height(400.dp)) {
                        items(posts, key = { folder + it.id }) { Spacer(Modifier.fillMaxWidth().height(150.dp)) }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(video.id, target)
        folder = "B"
        compose.waitForIdle()
        assertEquals(video.id, target)
    }
}
