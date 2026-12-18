package com.example.music

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MusicPlayerController(
  private val context: Context,
  private val scope: CoroutineScope,
  private val onNotice: (String) -> Unit
) {

  private val repository = MusicLibraryRepository(context)
  private val engine = TanmayMusicEngine(context, scope)

  private data class LocalUiControlState(
    val currentSongId: String? = null,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.ALL,
    val sleepTimerMinutesRemaining: Int? = null,
    val searchQuery: String = "",
    val selectedMoodFilter: MusicMood? = null,
    val favoritesOnly: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val pendingCustomSongs: List<MusicSong> = emptyList(),
    val removedSongIds: Set<String> = emptySet()
  )

  private val localControl = MutableStateFlow(LocalUiControlState())
  private var sleepTimerJob: Job? = null

  val uiState: StateFlow<MusicPlayerUiState> = combine(
    repository.musicPrefsFlow,
    engine.playbackSnapshot,
    localControl
  ) { prefs, snapshot, controls ->
    val mergedCustom = (controls.pendingCustomSongs + prefs.customSongs)
      .distinctBy { it.id }
      .filterNot { controls.removedSongIds.contains(it.id) }
    val allSongs = (mergedCustom + SynthSongGenerator.builtInSongs).map { song ->
      song.copy(isFavorite = prefs.favoriteSongIds.contains(song.id))
    }
    val activeSongId = controls.currentSongId
      ?: prefs.lastPlayedSongId?.takeIf { id -> allSongs.any { it.id == id } }
      ?: allSongs.firstOrNull()?.id
    val activeSong = allSongs.firstOrNull { it.id == activeSongId }

    MusicPlayerUiState(
      songs = allSongs,
      currentSongId = activeSongId,
      isPlaying = snapshot.isPlaying,
      isBuffering = snapshot.isBuffering,
      positionMs = snapshot.positionMs,
      durationMs = snapshot.durationMs.takeIf { it > 0L } ?: activeSong?.durationMs ?: 0L,
      shuffleEnabled = controls.shuffleEnabled,
      repeatMode = controls.repeatMode,
      volume = prefs.volume,
      playbackSpeed = controls.playbackSpeed,
      equalizerPreset = prefs.equalizerPreset,
      sleepTimerMinutesRemaining = controls.sleepTimerMinutesRemaining,
      searchQuery = controls.searchQuery,
      selectedMoodFilter = controls.selectedMoodFilter,
      favoritesOnly = controls.favoritesOnly,
      errorMessage = snapshot.errorMessage
    )
  }.stateIn(
    scope = scope,
    started = SharingStarted.Eagerly,
    initialValue = MusicPlayerUiState(
      songs = SynthSongGenerator.builtInSongs,
      currentSongId = SynthSongGenerator.builtInSongs.firstOrNull()?.id,
      durationMs = SynthSongGenerator.builtInSongs.firstOrNull()?.durationMs ?: 0L
    )
  )

  init {
    engine.setOnTrackEndedListener {
      handleTrackEnded()
    }
  }

  private fun handleTrackEnded() {
    val state = uiState.value
    when (state.repeatMode) {
      RepeatModeOption.ONE -> {
        state.currentSong?.let { song ->
          engine.playSong(song, repeatOne = true)
        }
      }
      RepeatModeOption.ALL -> {
        playNext(wrapAround = true)
      }
      RepeatModeOption.OFF -> {
        val queue = state.songs
        val idx = queue.indexOfFirst { it.id == state.currentSongId }
        if (idx in 0 until queue.lastIndex) {
          playSong(queue[idx + 1].id)
        }
      }
    }
  }

  fun playSong(songId: String) {
    val state = uiState.value
    val target = state.songs.firstOrNull { it.id == songId } ?: return
    localControl.update { it.copy(currentSongId = target.id) }
    engine.setVolume(state.volume)
    engine.setEqualizerPreset(state.equalizerPreset)
    engine.playSong(target, repeatOne = state.repeatMode == RepeatModeOption.ONE)
    scope.launch {
      repository.setLastPlayedSong(target.id)
    }
  }

  fun togglePlayPause() {
    val state = uiState.value
    val current = state.currentSong
    engine.setVolume(state.volume)
    engine.setEqualizerPreset(state.equalizerPreset)
    engine.togglePlayPause(current, repeatOne = state.repeatMode == RepeatModeOption.ONE)
  }

  fun playNext(wrapAround: Boolean = true) {
    val state = uiState.value
    val queue = state.songs
    if (queue.isEmpty()) return

    val nextSong = if (state.shuffleEnabled && queue.size > 1) {
      val candidates = queue.filterNot { it.id == state.currentSongId }
      candidates.random()
    } else {
      val currentIndex = queue.indexOfFirst { it.id == state.currentSongId }
      val nextIdx = if (currentIndex < 0) 0 else currentIndex + 1
      when {
        nextIdx < queue.size -> queue[nextIdx]
        wrapAround -> queue.first()
        else -> return
      }
    }
    playSong(nextSong.id)
  }

  fun playPrevious() {
    val state = uiState.value
    val queue = state.songs
    if (queue.isEmpty()) return
    if (state.positionMs > 4_000L) {
      seekTo(0L)
      return
    }
    val currentIndex = queue.indexOfFirst { it.id == state.currentSongId }
    val prevIdx = if (currentIndex <= 0) queue.lastIndex else currentIndex - 1
    playSong(queue[prevIdx].id)
  }

  fun seekTo(positionMs: Long) {
    engine.seekTo(positionMs)
  }

  fun toggleShuffle() {
    localControl.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
  }

  fun cycleRepeatMode() {
    val next = when (localControl.value.repeatMode) {
      RepeatModeOption.ALL -> RepeatModeOption.ONE
      RepeatModeOption.ONE -> RepeatModeOption.OFF
      RepeatModeOption.OFF -> RepeatModeOption.ALL
    }
    localControl.update { it.copy(repeatMode = next) }
    engine.setRepeatOne(next == RepeatModeOption.ONE)
  }

  fun setVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    engine.setVolume(clamped)
    scope.launch {
      repository.setVolume(clamped)
    }
  }

  fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
    localControl.update { it.copy(playbackSpeed = clamped) }
    engine.setPlaybackSpeed(clamped)
    onNotice("Playback speed: ${clamped}x")
  }

  fun playRandomSong() {
    val songs = uiState.value.songs
    if (songs.isEmpty()) return
    val pool = songs.filterNot { it.id == uiState.value.currentSongId }.ifEmpty { songs }
    playSong(pool.random().id)
  }

  fun setEqualizerPreset(preset: EqualizerPreset) {
    engine.setEqualizerPreset(preset)
    scope.launch {
      repository.setEqualizerPreset(preset)
    }
    onNotice("Audio EQ: ${preset.label}")
  }

  fun setSleepTimer(minutes: Int?) {
    sleepTimerJob?.cancel()
    if (minutes == null || minutes <= 0) {
      localControl.update { it.copy(sleepTimerMinutesRemaining = null) }
      onNotice("Music sleep timer cleared")
      return
    }
    localControl.update { it.copy(sleepTimerMinutesRemaining = minutes) }
    onNotice("Music sleep timer set for $minutes min")
    sleepTimerJob = scope.launch {
      var remaining = minutes
      while (remaining > 0) {
        delay(60_000L)
        remaining -= 1
        localControl.update {
          it.copy(sleepTimerMinutesRemaining = if (remaining > 0) remaining else null)
        }
      }
      engine.pause()
      onNotice("Sleep timer finished — music paused")
    }
  }

  fun updateSearchQuery(query: String) {
    localControl.update { it.copy(searchQuery = query) }
  }

  fun selectMoodFilter(mood: MusicMood?) {
    localControl.update { it.copy(selectedMoodFilter = mood) }
  }

  fun toggleFavoritesOnly() {
    localControl.update { it.copy(favoritesOnly = !it.favoritesOnly) }
  }

  fun toggleFavorite(songId: String) {
    scope.launch {
      repository.toggleFavorite(songId)
    }
  }

  fun addDeviceSongFromUri(uri: Uri) {
    scope.launch {
      try {
        try {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
          )
        } catch (_: SecurityException) {
        } catch (_: UnsupportedOperationException) {
        }

        val metadata = withContext(Dispatchers.IO) {
          TanmayMusicEngine.extractAudioMetadata(context, uri)
        }
        val song = MusicSong(
          id = "device_${System.currentTimeMillis()}",
          title = metadata.title,
          artist = metadata.artist,
          album = metadata.album,
          mood = MusicMood.CUSTOM,
          durationMs = metadata.durationMs,
          sourceType = MusicSourceType.DEVICE_FILE,
          uriString = uri.toString(),
          bpm = 100,
          accentTone = "green"
        )
        localControl.update {
          it.copy(
            currentSongId = song.id,
            pendingCustomSongs = listOf(song) + it.pendingCustomSongs.filterNot { s -> s.id == song.id },
            removedSongIds = it.removedSongIds - song.id
          )
        }
        repository.addCustomSong(song)
        engine.playSong(song, repeatOne = uiState.value.repeatMode == RepeatModeOption.ONE)
        onNotice("Added song: ${song.title}")
      } catch (e: Exception) {
        onNotice("Could not add song file: ${e.message ?: "Invalid audio"}")
      }
    }
  }

  fun addStreamSong(
    title: String,
    artist: String,
    rawUrl: String,
    mood: MusicMood = MusicMood.CUSTOM
  ): Boolean {
    val cleanUrl = rawUrl.trim()
    val parsed = Uri.parse(cleanUrl)
    val scheme = parsed.scheme?.lowercase().orEmpty()
    if ((scheme != "https" && scheme != "http") || parsed.host.isNullOrBlank()) {
      onNotice("Enter a valid https:// or http:// audio song URL")
      return false
    }
    val cleanTitle = title.trim().ifBlank { parsed.lastPathSegment?.substringBeforeLast('.') ?: "Custom Stream" }
    val cleanArtist = artist.trim().ifBlank { parsed.host ?: "Audio Stream" }
    val song = MusicSong(
      id = "stream_${System.currentTimeMillis()}",
      title = cleanTitle,
      artist = cleanArtist,
      album = "Online Streams",
      mood = mood,
      durationMs = 180_000L,
      sourceType = MusicSourceType.STREAM_URL,
      uriString = cleanUrl,
      bpm = 100,
      accentTone = "cyan"
    )
    localControl.update {
      it.copy(
        currentSongId = song.id,
        pendingCustomSongs = listOf(song) + it.pendingCustomSongs.filterNot { s -> s.id == song.id },
        removedSongIds = it.removedSongIds - song.id
      )
    }
    scope.launch {
      repository.addCustomSong(song)
      engine.playSong(song, repeatOne = uiState.value.repeatMode == RepeatModeOption.ONE)
      onNotice("Added stream song: ${song.title}")
    }
    return true
  }

  fun composeCustomSynthSong(
    title: String,
    artist: String,
    mood: MusicMood,
    bpm: Int,
    scale: MusicalKeyScale
  ): Boolean {
    val cleanTitle = title.trim()
    if (cleanTitle.isBlank()) {
      onNotice("Enter a song title before creating your custom track")
      return false
    }
    val songId = "custom_${System.currentTimeMillis()}"
    val draftSong = MusicSong(
      id = songId,
      title = cleanTitle,
      artist = artist.trim().ifBlank { "Tanmay Studio" },
      album = "Personal Studio",
      mood = mood,
      durationMs = 22_000L,
      sourceType = MusicSourceType.CUSTOM_SYNTH,
      uriString = "synth://$songId",
      bpm = bpm.coerceIn(55, 150),
      keyScale = scale,
      accentTone = "magenta"
    )
    localControl.update {
      it.copy(
        currentSongId = draftSong.id,
        pendingCustomSongs = listOf(draftSong) + it.pendingCustomSongs.filterNot { s -> s.id == draftSong.id },
        removedSongIds = it.removedSongIds - draftSong.id
      )
    }
    scope.launch {
      val created = withContext(Dispatchers.IO) {
        SynthSongGenerator.ensureAudioUriForSong(context, draftSong)
        draftSong
      }
      repository.addCustomSong(created)
      engine.playSong(created, repeatOne = uiState.value.repeatMode == RepeatModeOption.ONE)
      onNotice("Created & playing \"${created.title}\" (${created.bpm} BPM)")
    }
    return true
  }

  fun removeCustomSong(songId: String) {
    val currentId = uiState.value.currentSongId
    if (currentId == songId) {
      engine.pause()
    }
    localControl.update {
      it.copy(
        currentSongId = if (currentId == songId) SynthSongGenerator.builtInSongs.firstOrNull()?.id else it.currentSongId,
        pendingCustomSongs = it.pendingCustomSongs.filterNot { s -> s.id == songId },
        removedSongIds = it.removedSongIds + songId
      )
    }
    scope.launch {
      repository.removeCustomSong(songId)
      onNotice("Removed song from library")
    }
  }

  fun release() {
    sleepTimerJob?.cancel()
    engine.release()
  }
}
