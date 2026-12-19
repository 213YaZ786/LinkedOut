package com.linkedout.app.ui.component

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAudioManager

/**
 * The shared player's focus and headphones (requests.md point 77, P6). A player built by SafePlayer holds the default
 * audio attributes, does not ask the audio focus (a muted feed must not pause the user's music) and listens for the
 * headphones leaving. sound(true) asks the focus, sound(false) gives it up. Media3 does not expose handleAudioFocus,
 * so it is read where it shows: the focus request the system's AudioManager receives once the player plays, and the
 * receiver registered for ACTION_AUDIO_BECOMING_NOISY.
 * Ports:
 * https://github.com/androidx/media/blob/release/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/ExoPlayer.java#setHandleAudioBecomingNoisy
 * not ported: Media3's own tests of AudioFocusManager (platform: the library's tests need its internal classes)
 */
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, sdk = [36])
class SafePlayerSoundTest {

    private lateinit var context: Context
    private lateinit var player: ExoPlayer
    private lateinit var audio: ShadowAudioManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        audio = shadowOf(context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
        player = SafePlayer.build(context)
    }

    @After
    fun tearDown() {
        player.release()
    }

    // An address that never answers keeps the player buffering, which is when Media3 asks for the focus.
    private fun playsSomething() {
        player.setMediaItem(MediaItem.fromUri("http://127.0.0.1:9/never.mp4"))
        player.prepare()
        player.play()
        // Media3's playback thread asks the focus and answers on the main looper: give both a moment.
        repeat(20) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    // Robolectric's AudioManager records no request Media3 makes, so the focus is read by its effect: a player that
    // handles the focus pauses itself when the system refuses it, one that does not goes on.
    private fun systemRefusesTheFocus() {
        audio.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
    }

    @Test
    fun aBuiltPlayerAsksNoFocus() {
        assertEquals(AudioAttributes.DEFAULT, player.audioAttributes)
        systemRefusesTheFocus()
        playsSomething()
        assertTrue(player.playWhenReady)
    }

    @Test
    fun aBuiltPlayerListensForTheHeadphonesLeaving() {
        playsSomething()
        val registered = shadowOf(context as android.app.Application).registeredReceivers
            .any { it.intentFilter.hasAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY) }
        assertTrue(registered)
    }

    @Test
    fun theHeadphonesLeavingPauseTheFilm() {
        playsSomething()
        context.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(false, player.playWhenReady)
    }

    @Test
    fun soundOnAsksTheFocusAtFullVolume() {
        SafePlayer.sound(player, true)
        systemRefusesTheFocus()
        playsSomething()
        assertTrue(audio.lastAudioFocusRequest != null)
        assertEquals(1f, player.volume, 0f)
        assertEquals(false, player.playWhenReady)
    }

    @Test
    fun soundOffAsksNoFocusAtZeroVolume() {
        SafePlayer.sound(player, false)
        systemRefusesTheFocus()
        playsSomething()
        assertEquals(0f, player.volume, 0f)
        assertTrue(audio.lastAudioFocusRequest == null)
        assertTrue(player.playWhenReady)
    }

    // The same recipe as the tests above, sound on then off, after the setHandleAudioBecomingNoisy test's setup:
    // https://github.com/androidx/media/blob/release/libraries/exoplayer/src/main/java/androidx/media3/exoplayer/ExoPlayer.java#setAudioAttributes
    @Test
    fun soundOffAfterOnAsksNoFocusAgain() {
        SafePlayer.sound(player, true)
        SafePlayer.sound(player, false)
        systemRefusesTheFocus()
        playsSomething()
        assertEquals(0f, player.volume, 0f)
        assertTrue(audio.lastAudioFocusRequest == null)
        assertTrue(player.playWhenReady)
    }
}
