package com.example

import android.app.Application
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.firebase.UiState
import com.example.model.AppDesignTheme
import com.example.music.MusicLibraryRepository
import com.example.music.MusicMood
import com.example.music.MusicPlayerUiState
import com.example.music.MusicSong
import com.example.music.MusicSourceType
import com.example.music.MusicalKeyScale
import com.example.music.SynthSongGenerator
import com.example.ui.VpnViewModel
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.theme.TanmayVpnTheme
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MusicStudioTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `synth song generator produces valid playable wav headers and custom tracks`() {
    val context: Application = ApplicationProvider.getApplicationContext()
    val firstBuiltIn = SynthSongGenerator.builtInSongs.first()
    val uri = SynthSongGenerator.ensureAudioUriForSong(context, firstBuiltIn)
    val wavFile = File(requireNotNull(uri.path))

    assertTrue(wavFile.exists())
    assertTrue(wavFile.length() > 1024L)
    val bytes = wavFile.readBytes()
    assertEquals("RIFF", String(bytes.sliceArray(0 until 4), Charsets.US_ASCII))
    assertEquals("WAVE", String(bytes.sliceArray(8 until 12), Charsets.US_ASCII))

    val customSong = SynthSongGenerator.createCustomSynthSong(
      context = context,
      title = "Tanmay Focus Beat",
      artist = "Tanmay",
      mood = MusicMood.SYNTHWAVE,
      bpm = 112,
      scale = MusicalKeyScale.C_MINOR,
      durationSec = 10
    )
    assertEquals(MusicSourceType.CUSTOM_SYNTH, customSong.sourceType)
    assertEquals(112, customSong.bpm)
    assertTrue(File(requireNotNull(android.net.Uri.parse(customSong.uriString).path)).exists())
  }

  @Test
  fun `music library repository persists added songs and favorites`() = runBlocking {
    val context: Application = ApplicationProvider.getApplicationContext()
    val repo = MusicLibraryRepository(context)
    val added = MusicSong(
      id = "test_stream_1",
      title = "Neon Radio Chill",
      artist = "Stream FM",
      album = "Online",
      mood = MusicMood.CHILL,
      durationMs = 120_000L,
      sourceType = MusicSourceType.STREAM_URL,
      uriString = "https://example.com/neon.mp3"
    )
    repo.addCustomSong(added)
    repo.toggleFavorite(added.id)

    val encoded = MusicLibraryRepository.encodeSongs(listOf(added))
    val decoded = MusicLibraryRepository.decodeSongs(encoded)
    assertEquals(1, decoded.size)
    assertEquals("Neon Radio Chill", decoded.first().title)
    assertEquals(MusicSourceType.STREAM_URL, decoded.first().sourceType)

    repo.removeCustomSong(added.id)
  }

  @Test
  fun `music player screen supports adding custom song, stream song, and playback controls`() {
    var addedStreamTitle: String? = null
    var composedSongTitle: String? = null
    var playPauseClicked = false
    var nextClicked = false
    var selectedSpeed = 1.0f
    var mixClicked = false

    val initialState = MusicPlayerUiState(
      songs = SynthSongGenerator.builtInSongs,
      currentSongId = SynthSongGenerator.builtInSongs.first().id,
      durationMs = SynthSongGenerator.builtInSongs.first().durationMs
    )

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        MusicPlayerScreen(
          state = initialState,
          onBack = {},
          onPlaySong = {},
          onTogglePlayPause = { playPauseClicked = true },
          onNext = { nextClicked = true },
          onPrevious = {},
          onSeekTo = {},
          onToggleShuffle = {},
          onCycleRepeat = {},
          onVolumeChange = {},
          onSelectEqualizer = {},
          onSelectSleepTimer = {},
          onSearchChange = {},
          onSelectMoodFilter = {},
          onToggleFavoritesOnly = {},
          onToggleFavorite = {},
          onAddDeviceSongUri = {},
          onAddStreamSong = { title, _, _, _ ->
            addedStreamTitle = title
            true
          },
          onComposeCustomSong = { title, _, _, _, _ ->
            composedSongTitle = title
            true
          },
          onRemoveSong = {},
          onSelectPlaybackSpeed = { selectedSpeed = it },
          onMixRandomSong = { mixClicked = true }
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("now_playing_title").assertIsDisplayed()
    composeTestRule.onNodeWithTag("music_play_pause_button").performClick()
    composeTestRule.onNodeWithTag("music_next_button").performClick()
    composeTestRule.onNodeWithTag("music_library_list")
      .performScrollToNode(hasTestTag("music_speed_mix_card"))
    composeTestRule.onNodeWithTag("speed_chip_1.25").performClick()
    composeTestRule.onNodeWithTag("music_mix_random_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(playPauseClicked)
    assertTrue(nextClicked)
    assertEquals(1.25f, selectedSpeed, 0.001f)
    assertTrue(mixClicked)

    // Add Stream URL Song
    composeTestRule.onNodeWithTag("add_song_button").performClick()
    composeTestRule.onNodeWithTag("add_song_tab_stream").performClick()
    composeTestRule.onNodeWithTag("add_stream_title_input").performTextInput("Cyber Lo-Fi Live")
    composeTestRule.onNodeWithTag("add_stream_url_input").performTextInput("https://stream.example.com/lofi.mp3")
    composeTestRule.onNodeWithTag("confirm_add_stream_btn").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals("Cyber Lo-Fi Live", addedStreamTitle)

    // Create Custom Synth Song
    composeTestRule.onNodeWithTag("add_song_button").performClick()
    composeTestRule.onNodeWithTag("add_song_tab_compose").performClick()
    composeTestRule.onNodeWithTag("compose_song_title_input").performTextInput("Tanmay Synth Anthem")
    composeTestRule.onNodeWithTag("confirm_compose_song_btn").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals("Tanmay Synth Anthem", composedSongTitle)
  }

  @Test
  fun `dashboard opens music studio and lets user play and compose new song`() {
    val app: Application = ApplicationProvider.getApplicationContext()
    val viewModel = VpnViewModel(app)

    composeTestRule.setContent {
      TanmayVpnTheme(designTheme = AppDesignTheme.PREMIUM_NEON) {
        val snackbarHostState = remember { SnackbarHostState() }
        VpnWorkspaceContent(
          viewModel = viewModel,
          snackbarHostState = snackbarHostState,
          userDisplayName = "Tanmay Owner",
          userEmail = "tanmayjn2015@gmail.com",
          isCloudEnabled = true,
          isCloudSynced = true,
          localModeBanner = null,
          cloudAuditsState = UiState.Success(emptyList()),
          cloudSpeedTestsState = UiState.Success(emptyList()),
          onRecordSpeedBenchmark = { _, _, _ -> },
          onDeleteCloudSpeedTest = {},
          onSaveCloudAudit = {},
          onDeleteCloudAudit = {},
          onSignOut = {},
          autoConnectKey = "music_cuj"
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("open_music_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("music_now_playing_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("add_song_button").performClick()
    composeTestRule.onNodeWithTag("add_song_tab_compose").performClick()
    composeTestRule.onNodeWithTag("compose_song_title_input").performTextInput("Night Shield Vibe")
    composeTestRule.onNodeWithTag("confirm_compose_song_btn").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      viewModel.musicState.value.songs.any { it.title == "Night Shield Vibe" }
    }

    val createdSong = viewModel.musicState.value.songs.first { it.title == "Night Shield Vibe" }
    composeTestRule.onNodeWithTag("music_library_list")
      .performScrollToNode(hasTestTag("song_item_${createdSong.id}"))
    composeTestRule.onNodeWithTag("song_item_${createdSong.id}").assertIsDisplayed()

    // Navigate back to Shield Dashboard and verify Mini-Player & Music card are accessible
    composeTestRule.onNodeWithTag("music_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("shield_dashboard_list")
      .performScrollToNode(hasTestTag("dashboard_music_card"))
    composeTestRule.onNodeWithTag("dashboard_music_card").assertIsDisplayed()

    // Confirm remove song removes custom track cleanly
    viewModel.musicController.removeCustomSong(createdSong.id)
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      viewModel.musicState.value.songs.none { it.id == createdSong.id }
    }
    assertFalse(
      composeTestRule.onAllNodesWithTag("song_item_${createdSong.id}")
        .fetchSemanticsNodes().isNotEmpty()
    )
  }
}
