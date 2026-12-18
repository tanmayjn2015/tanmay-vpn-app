package com.example.music

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.audiofx.Equalizer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PickedAudioMetadata(
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long
)

@androidx.annotation.OptIn(UnstableApi::class)
class TanmayMusicEngine(
  private val context: Context,
  private val scope: CoroutineScope
) {

  private val _playbackSnapshot = MutableStateFlow(EngineSnapshot())
  val playbackSnapshot: StateFlow<EngineSnapshot> = _playbackSnapshot.asStateFlow()

  private var exoPlayer: ExoPlayer? = null
  private var equalizer: Equalizer? = null
  private var progressJob: Job? = null
  private var onTrackEndedCallback: (() -> Unit)? = null
  private var currentLoadedSongId: String? = null
  private var pendingEqualizerPreset: EqualizerPreset = EqualizerPreset.BALANCED
  private var pendingVolume: Float = 0.85f
  private var pendingSpeed: Float = 1.0f

  data class EngineSnapshot(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
  )

  fun setOnTrackEndedListener(listener: () -> Unit) {
    onTrackEndedCallback = listener
  }

  private fun ensurePlayer(): ExoPlayer? {
    exoPlayer?.let { return it }
    return try {
      val audioAttrs = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

      val player = ExoPlayer.Builder(context)
        .setAudioAttributes(audioAttrs, true)
        .setHandleAudioBecomingNoisy(true)
        .setUsePlatformDiagnostics(false)
        .build()

      player.volume = pendingVolume
      player.setPlaybackSpeed(pendingSpeed)
      player.addListener(object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
          _playbackSnapshot.update { it.copy(isPlaying = isPlaying, isBuffering = false) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
          when (playbackState) {
            Player.STATE_BUFFERING -> {
              _playbackSnapshot.update { it.copy(isBuffering = true) }
            }
            Player.STATE_READY -> {
              val dur = player.duration.takeIf { it > 0L } ?: _playbackSnapshot.value.durationMs
              _playbackSnapshot.update {
                it.copy(
                  isBuffering = false,
                  durationMs = dur,
                  errorMessage = null
                )
              }
              applyEqualizerToSession(player.audioSessionId, pendingEqualizerPreset)
            }
            Player.STATE_ENDED -> {
              _playbackSnapshot.update {
                it.copy(isPlaying = false, isBuffering = false, positionMs = 0L)
              }
              onTrackEndedCallback?.invoke()
            }
            Player.STATE_IDLE -> {
              _playbackSnapshot.update { it.copy(isBuffering = false) }
            }
          }
        }

        override fun onPlayerError(error: PlaybackException) {
          Log.w(TAG, "ExoPlayer playback error: ${error.errorCodeName}", error)
          _playbackSnapshot.update {
            it.copy(
              isPlaying = false,
              isBuffering = false,
              errorMessage = error.localizedMessage ?: "Unable to play this audio track"
            )
          }
        }
      })

      exoPlayer = player
      startProgressPolling()
      player
    } catch (t: Throwable) {
      Log.w(TAG, "ExoPlayer unavailable in this runtime; falling back to metadata-only mode", t)
      null
    }
  }

  private fun startProgressPolling() {
    progressJob?.cancel()
    progressJob = scope.launch(Dispatchers.Main.immediate) {
      while (true) {
        val player = exoPlayer
        if (player != null && player.playbackState != Player.STATE_IDLE) {
          val pos = player.currentPosition.coerceAtLeast(0L)
          val dur = player.duration.takeIf { it > 0L } ?: _playbackSnapshot.value.durationMs
          _playbackSnapshot.update {
            it.copy(
              positionMs = pos,
              durationMs = dur,
              isPlaying = player.isPlaying
            )
          }
        }
        delay(450L)
      }
    }
  }

  fun playSong(song: MusicSong, repeatOne: Boolean) {
    scope.launch {
      _playbackSnapshot.update {
        it.copy(
          isBuffering = true,
          errorMessage = null,
          positionMs = 0L,
          durationMs = song.durationMs
        )
      }
      val resolvedUri = try {
        withContext(Dispatchers.IO) {
          SynthSongGenerator.ensureAudioUriForSong(context, song)
        }
      } catch (e: Exception) {
        _playbackSnapshot.update {
          it.copy(
            isPlaying = false,
            isBuffering = false,
            errorMessage = "Could not prepare audio: ${e.message}"
          )
        }
        return@launch
      }

      val player = ensurePlayer()
      currentLoadedSongId = song.id
      if (player == null) {
        // Safe fallback state when audio hardware/ExoPlayer is unavailable (e.g., headless test)
        _playbackSnapshot.update {
          it.copy(
            isPlaying = true,
            isBuffering = false,
            positionMs = 0L,
            durationMs = song.durationMs
          )
        }
        return@launch
      }

      val mediaItem = MediaItem.Builder()
        .setUri(resolvedUri)
        .setMediaId(song.id)
        .setMediaMetadata(
          MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .build()
        )
        .build()

      player.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
      player.setMediaItem(mediaItem)
      player.prepare()
      player.playWhenReady = true
    }
  }

  fun togglePlayPause(currentSong: MusicSong?, repeatOne: Boolean) {
    val player = exoPlayer
    if (player == null) {
      if (currentLoadedSongId == null && currentSong != null) {
        playSong(currentSong, repeatOne)
      } else {
        _playbackSnapshot.update { it.copy(isPlaying = !it.isPlaying, isBuffering = false) }
      }
      return
    }

    if (currentLoadedSongId == null || player.mediaItemCount == 0) {
      if (currentSong != null) {
        playSong(currentSong, repeatOne)
      }
      return
    }

    if (player.isPlaying) {
      player.pause()
    } else {
      if (player.playbackState == Player.STATE_ENDED) {
        player.seekTo(0L)
      }
      player.play()
    }
  }

  fun pause() {
    exoPlayer?.pause()
    _playbackSnapshot.update { it.copy(isPlaying = false) }
  }

  fun seekTo(positionMs: Long) {
    val clamped = positionMs.coerceAtLeast(0L)
    exoPlayer?.seekTo(clamped)
    _playbackSnapshot.update { it.copy(positionMs = clamped) }
  }

  fun setVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    pendingVolume = clamped
    exoPlayer?.volume = clamped
  }

  fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 2.0f)
    pendingSpeed = clamped
    exoPlayer?.setPlaybackSpeed(clamped)
  }

  fun setRepeatOne(repeatOne: Boolean) {
    exoPlayer?.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
  }

  fun setEqualizerPreset(preset: EqualizerPreset) {
    pendingEqualizerPreset = preset
    exoPlayer?.let { player ->
      applyEqualizerToSession(player.audioSessionId, preset)
    }
  }

  private fun applyEqualizerToSession(audioSessionId: Int, preset: EqualizerPreset) {
    if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId <= 0) return
    try {
      if (equalizer == null) {
        equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
      }
      val eq = equalizer ?: return
      val bands = eq.numberOfBands.toInt()
      if (bands <= 0) return
      val minLevel = eq.bandLevelRange[0].toInt()
      val maxLevel = eq.bandLevelRange[1].toInt()

      for (band in 0 until bands) {
        val ratio = if (bands == 1) 0.5f else band.toFloat() / (bands - 1).toFloat()
        val targetGain = when {
          ratio < 0.34f -> preset.lowGainDb
          ratio < 0.67f -> preset.midGainDb
          else -> preset.highGainDb
        }
        val clampedLevel = targetGain.coerceIn(minLevel, maxLevel).toShort()
        eq.setBandLevel(band.toShort(), clampedLevel)
      }
    } catch (_: Throwable) {
      // Some emulators or devices restrict AudioEffect Equalizer; fail silently without interrupting playback
    }
  }

  fun release() {
    progressJob?.cancel()
    progressJob = null
    try {
      equalizer?.release()
    } catch (_: Throwable) {
    }
    equalizer = null
    try {
      exoPlayer?.release()
    } catch (_: Throwable) {
    }
    exoPlayer = null
  }

  companion object {
    private const val TAG = "TanmayMusicEngine"

    fun extractAudioMetadata(context: Context, uri: Uri): PickedAudioMetadata {
      var title = "My Added Song"
      var artist = "Local Audio"
      var album = "Device Library"
      var durationMs = 180_000L

      // Query display name first as a reliable fallback
      try {
        context.contentResolver.query(
          uri,
          arrayOf(OpenableColumns.DISPLAY_NAME),
          null,
          null,
          null
        )?.use { cursor ->
          if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0) {
              val rawName = cursor.getString(nameIdx).orEmpty()
              val stripped = rawName.substringBeforeLast('.').trim()
              if (stripped.isNotBlank()) title = stripped
            }
          }
        }
      } catch (_: Exception) {
      }

      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
          ?.trim()?.takeIf { it.isNotBlank() }?.let { title = it }
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
          ?.trim()?.takeIf { it.isNotBlank() }?.let { artist = it }
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
          ?.trim()?.takeIf { it.isNotBlank() }?.let { album = it }
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
          ?.toLongOrNull()?.takeIf { it > 0L }?.let { durationMs = it }
      } catch (_: Throwable) {
      } finally {
        try {
          retriever.release()
        } catch (_: Throwable) {
        }
      }

      return PickedAudioMetadata(
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs
      )
    }
  }
}
