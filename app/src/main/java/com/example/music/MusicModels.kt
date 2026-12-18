package com.example.music

enum class MusicSourceType(val badgeLabel: String) {
  BUILTIN_SYNTH("Built-in"),
  CUSTOM_SYNTH("Composed"),
  DEVICE_FILE("Device"),
  STREAM_URL("Stream")
}

enum class MusicMood(val label: String) {
  FOCUS("Deep Focus"),
  CHILL("Lo-Fi Chill"),
  SYNTHWAVE("Cyber Synth"),
  AMBIENT("Night Tunnel"),
  CUSTOM("My Songs")
}

enum class RepeatModeOption(val label: String) {
  OFF("Off"),
  ALL("Repeat All"),
  ONE("Repeat One")
}

enum class EqualizerPreset(
  val label: String,
  val lowGainDb: Int,
  val midGainDb: Int,
  val highGainDb: Int
) {
  BALANCED("Balanced", 0, 0, 0),
  BASS_BOOST("Bass Boost", 450, 50, 100),
  VOCAL_CLARITY("Vocal Clear", -100, 350, 250),
  NIGHT_SHIELD("Night Soft", -250, 100, -150)
}

enum class MusicalKeyScale(
  val label: String,
  val rootHz: Double,
  val intervals: List<Int>
) {
  A_MINOR("A Minor", 220.0, listOf(0, 3, 7, 10, 12, 15, 19)),
  C_MINOR("C Minor", 261.63, listOf(0, 3, 7, 10, 12, 14, 15)),
  D_DORIAN("D Dorian", 293.66, listOf(0, 3, 7, 9, 12, 14, 17)),
  F_MAJOR("F Major", 174.61, listOf(0, 4, 7, 11, 12, 16, 19)),
  G_LYDIAN("G Lydian", 196.0, listOf(0, 4, 7, 11, 14, 16, 19))
}

data class MusicSong(
  val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val mood: MusicMood,
  val durationMs: Long,
  val sourceType: MusicSourceType,
  val uriString: String,
  val bpm: Int = 90,
  val keyScale: MusicalKeyScale = MusicalKeyScale.A_MINOR,
  val isFavorite: Boolean = false,
  val accentTone: String = "cyan"
)

data class MusicPlayerUiState(
  val songs: List<MusicSong> = emptyList(),
  val currentSongId: String? = null,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val shuffleEnabled: Boolean = false,
  val repeatMode: RepeatModeOption = RepeatModeOption.ALL,
  val volume: Float = 0.85f,
  val playbackSpeed: Float = 1.0f,
  val equalizerPreset: EqualizerPreset = EqualizerPreset.BALANCED,
  val sleepTimerMinutesRemaining: Int? = null,
  val searchQuery: String = "",
  val selectedMoodFilter: MusicMood? = null,
  val favoritesOnly: Boolean = false,
  val errorMessage: String? = null
) {
  val currentSong: MusicSong?
    get() = songs.firstOrNull { it.id == currentSongId } ?: songs.firstOrNull()

  val filteredSongs: List<MusicSong>
    get() {
      val q = searchQuery.trim().lowercase()
      return songs.filter { song ->
        val matchesMood = selectedMoodFilter == null || song.mood == selectedMoodFilter
        val matchesFav = !favoritesOnly || song.isFavorite
        val matchesQuery = q.isBlank() ||
          song.title.lowercase().contains(q) ||
          song.artist.lowercase().contains(q) ||
          song.album.lowercase().contains(q) ||
          song.mood.label.lowercase().contains(q)
        matchesMood && matchesFav && matchesQuery
      }
    }
}
