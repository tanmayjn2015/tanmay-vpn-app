package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.music.EqualizerPreset
import com.example.music.MusicMood
import com.example.music.MusicPlayerUiState
import com.example.music.MusicSong
import com.example.music.MusicSourceType
import com.example.music.MusicalKeyScale
import com.example.music.RepeatModeOption
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalVpnColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private enum class AddSongMode(val label: String) {
  DEVICE("Device File"),
  STREAM("Stream URL"),
  COMPOSE("Create Song")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicPlayerScreen(
  state: MusicPlayerUiState,
  onBack: () -> Unit,
  onPlaySong: (String) -> Unit,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onSelectEqualizer: (EqualizerPreset) -> Unit,
  onSelectSleepTimer: (Int?) -> Unit,
  onSearchChange: (String) -> Unit,
  onSelectMoodFilter: (MusicMood?) -> Unit,
  onToggleFavoritesOnly: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  onAddDeviceSongUri: (Uri) -> Unit,
  onAddStreamSong: (title: String, artist: String, url: String, mood: MusicMood) -> Boolean,
  onComposeCustomSong: (
    title: String,
    artist: String,
    mood: MusicMood,
    bpm: Int,
    scale: MusicalKeyScale
  ) -> Boolean,
  onRemoveSong: (String) -> Unit,
  modifier: Modifier = Modifier,
  onSelectPlaybackSpeed: (Float) -> Unit = {},
  onMixRandomSong: () -> Unit = {}
) {
  BackHandler(onBack = onBack)

  val vpnColors = LocalVpnColors.current
  var showAddSongDialog by remember { mutableStateOf(false) }
  var addSongInitialMode by remember { mutableStateOf(AddSongMode.DEVICE) }

  val audioFilePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      onAddDeviceSongUri(uri)
    }
  }

  val currentSong = state.currentSong
  val safeDuration = state.durationMs.coerceAtLeast(1_000L)
  val clampedPosition = state.positionMs.coerceIn(0L, safeDuration)

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 680.dp)
        .fillMaxSize()
    ) {
      // Pinned Header Bar with Back + Add Song CTA
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("music_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back to VPN",
              tint = MaterialTheme.colorScheme.onBackground
            )
          }
          Spacer(modifier = Modifier.width(4.dp))
          Column {
            Text(
              text = "Music & Song Studio",
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "${state.songs.size} tracks • Lossless Synth + Device Audio",
              style = MaterialTheme.typography.labelMedium,
              color = vpnColors.telemetryCyan
            )
          }
        }

        Button(
          onClick = {
            addSongInitialMode = AddSongMode.DEVICE
            showAddSongDialog = true
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = vpnColors.protectedGreen,
            contentColor = MaterialTheme.colorScheme.background
          ),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier.testTag("add_song_button")
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Add song",
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add Song", fontWeight = FontWeight.Bold)
        }
      }

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .testTag("music_library_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
      // Now Playing Neon Stage
      item {
        NeonGlassCard(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("music_now_playing_card"),
          shape = MaterialTheme.shapes.large,
          glowAccent = if (state.isPlaying) vpnColors.protectedGreen else vpnColors.telemetryCyan,
          secondaryAccent = vpnColors.accentMagenta,
          borderWidth = 1.5.dp
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              StatusPillBadge(
                text = when {
                  state.isBuffering -> "LOADING AUDIO"
                  state.isPlaying -> "NOW PLAYING"
                  else -> "PAUSED"
                },
                accentColor = if (state.isPlaying) vpnColors.protectedGreen else vpnColors.telemetryCyan,
                containerColor = if (state.isPlaying) {
                  vpnColors.protectedGreenContainer
                } else {
                  vpnColors.telemetryCyanContainer
                }
              )

              currentSong?.let { song ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                  StatusPillBadge(
                    text = song.sourceType.badgeLabel.uppercase(),
                    accentColor = vpnColors.accentMagenta,
                    containerColor = vpnColors.accentMagenta.copy(alpha = 0.14f)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  IconButton(
                    onClick = { onToggleFavorite(song.id) },
                    modifier = Modifier.testTag("favorite_current_song_button")
                  ) {
                    Icon(
                      imageVector = if (song.isFavorite) {
                        Icons.Rounded.Favorite
                      } else {
                        Icons.Rounded.FavoriteBorder
                      },
                      contentDescription = "Favorite current song",
                      tint = if (song.isFavorite) vpnColors.accentMagenta else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Animated Vinyl & Equalizer Visualizer
            MusicSpectrumStage(
              isPlaying = state.isPlaying,
              primaryColor = vpnColors.telemetryCyan,
              secondaryColor = vpnColors.protectedGreen,
              tertiaryColor = vpnColors.accentMagenta
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = currentSong?.title ?: "Select a Song",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("now_playing_title")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = currentSong?.let {
                "${it.artist} • ${it.mood.label} • ${it.bpm} BPM"
              } ?: "Tap any song below or add your own",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )

            state.errorMessage?.let { err ->
              Spacer(modifier = Modifier.height(10.dp))
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = vpnColors.dangerCrimsonContainer,
                border = BorderStroke(1.dp, vpnColors.dangerCrimson.copy(alpha = 0.6f))
              ) {
                Text(
                  text = err,
                  style = MaterialTheme.typography.bodySmall,
                  color = vpnColors.dangerCrimson,
                  modifier = Modifier.padding(10.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Seek Bar
            Slider(
              value = clampedPosition.toFloat(),
              onValueChange = { onSeekTo(it.toLong()) },
              valueRange = 0f..safeDuration.toFloat(),
              colors = SliderDefaults.colors(
                thumbColor = vpnColors.protectedGreen,
                activeTrackColor = vpnColors.protectedGreen,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("music_seek_slider")
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = formatTrackTime(clampedPosition),
                style = MaterialTheme.typography.labelSmall,
                color = vpnColors.telemetryCyan
              )
              Text(
                text = formatTrackTime(safeDuration),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Transport Controls (All >= 48dp touch targets)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly,
              verticalAlignment = Alignment.CenterVertically
            ) {
              IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.testTag("music_shuffle_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Shuffle,
                  contentDescription = "Toggle shuffle",
                  tint = if (state.shuffleEnabled) {
                    vpnColors.protectedGreen
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  }
                )
              }

              IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag("music_prev_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.SkipPrevious,
                  contentDescription = "Previous song",
                  tint = MaterialTheme.colorScheme.onBackground,
                  modifier = Modifier.size(30.dp)
                )
              }

              Surface(
                shape = CircleShape,
                color = vpnColors.protectedGreen,
                modifier = Modifier
                  .size(58.dp)
                  .clip(CircleShape)
                  .clickable(onClick = onTogglePlayPause)
                  .testTag("music_play_pause_button")
              ) {
                Box(contentAlignment = Alignment.Center) {
                  if (state.isBuffering) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(26.dp),
                      strokeWidth = 2.5.dp,
                      color = MaterialTheme.colorScheme.background
                    )
                  } else {
                    Icon(
                      imageVector = if (state.isPlaying) {
                        Icons.Rounded.Pause
                      } else {
                        Icons.Rounded.PlayArrow
                      },
                      contentDescription = if (state.isPlaying) "Pause music" else "Play music",
                      tint = MaterialTheme.colorScheme.background,
                      modifier = Modifier.size(32.dp)
                    )
                  }
                }
              }

              IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("music_next_button")
              ) {
                Icon(
                  imageVector = Icons.Rounded.SkipNext,
                  contentDescription = "Next song",
                  tint = MaterialTheme.colorScheme.onBackground,
                  modifier = Modifier.size(30.dp)
                )
              }

              IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.testTag("music_repeat_button")
              ) {
                val repeatIcon = if (state.repeatMode == RepeatModeOption.ONE) {
                  Icons.Rounded.RepeatOne
                } else {
                  Icons.Rounded.Repeat
                }
                Icon(
                  imageVector = repeatIcon,
                  contentDescription = "Cycle repeat mode (${state.repeatMode.label})",
                  tint = if (state.repeatMode != RepeatModeOption.OFF) {
                    vpnColors.telemetryCyan
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  }
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Volume Control
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Volume",
                tint = vpnColors.telemetryCyan,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Slider(
                value = state.volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                  thumbColor = vpnColors.telemetryCyan,
                  activeTrackColor = vpnColors.telemetryCyan
                ),
                modifier = Modifier
                  .weight(1f)
                  .testTag("music_volume_slider")
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "${(state.volume * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Equalizer & Sleep Timer Presets
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Equalizer,
                contentDescription = "Equalizer",
                tint = vpnColors.accentMagenta,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Equalizer Preset",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              EqualizerPreset.entries.forEach { preset ->
                val selected = state.equalizerPreset == preset
                FilterChip(
                  selected = selected,
                  onClick = { onSelectEqualizer(preset) },
                  label = { Text(preset.label) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = vpnColors.telemetryCyanContainer,
                    selectedLabelColor = vpnColors.telemetryCyan
                  )
                )
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = "Sleep Timer",
                tint = vpnColors.warningAmber,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = state.sleepTimerMinutesRemaining?.let {
                  "Sleep Timer • ${it}m left"
                } ?: "Sleep Timer",
                style = MaterialTheme.typography.labelMedium,
                color = if (state.sleepTimerMinutesRemaining != null) {
                  vpnColors.warningAmber
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                }
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf<Int?>(null, 15, 30, 60).forEach { mins ->
                val selected = (mins == null && state.sleepTimerMinutesRemaining == null) ||
                  (mins != null && state.sleepTimerMinutesRemaining == mins)
                FilterChip(
                  selected = selected,
                  onClick = { onSelectSleepTimer(mins) },
                  label = { Text(if (mins == null) "Off" else "${mins}m") },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = vpnColors.warningAmberContainer,
                    selectedLabelColor = vpnColors.warningAmber
                  )
                )
              }
            }

          }
        }
      }

      // Playback Speed & Random Mix Strip (dedicated item for crisp scrolling)
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("music_speed_mix_card"),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, vpnColors.protectedGreen.copy(alpha = 0.35f))
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Playback Speed (${state.playbackSpeed}x)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              TextButton(
                onClick = onMixRandomSong,
                modifier = Modifier.testTag("music_mix_random_button")
              ) {
                Text("Mix Track", color = vpnColors.protectedGreen)
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                FilterChip(
                  selected = kotlin.math.abs(state.playbackSpeed - spd) < 0.01f,
                  onClick = { onSelectPlaybackSpeed(spd) },
                  label = { Text("${spd}x") },
                  modifier = Modifier.testTag("speed_chip_${spd}"),
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = vpnColors.protectedGreenContainer,
                    selectedLabelColor = vpnColors.protectedGreen
                  )
                )
              }
            }
          }
        }
      }

      // Quick Add Song Actions Strip
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("music_quick_add_strip"),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, vpnColors.telemetryCyan.copy(alpha = 0.35f))
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = "Add songs",
                tint = vpnColors.protectedGreen,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Add Music & Custom Songs",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              OutlinedButton(
                onClick = { audioFilePickerLauncher.launch(arrayOf("audio/*")) },
                modifier = Modifier.testTag("quick_pick_device_song_btn")
              ) {
                Icon(
                  imageVector = Icons.Rounded.AudioFile,
                  contentDescription = "Pick audio file",
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Device Audio")
              }
              OutlinedButton(
                onClick = {
                  addSongInitialMode = AddSongMode.STREAM
                  showAddSongDialog = true
                },
                modifier = Modifier.testTag("quick_add_stream_song_btn")
              ) {
                Icon(
                  imageVector = Icons.Rounded.Public,
                  contentDescription = "Add stream URL",
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Stream URL")
              }
              OutlinedButton(
                onClick = {
                  addSongInitialMode = AddSongMode.COMPOSE
                  showAddSongDialog = true
                },
                modifier = Modifier.testTag("quick_compose_song_btn")
              ) {
                Icon(
                  imageVector = Icons.Rounded.MusicNote,
                  contentDescription = "Compose song",
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create Song")
              }
            }
          }
        }
      }

      // Search & Mood Filters
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            label = { Text("Search songs, artists, or moods") },
            leadingIcon = {
              Icon(Icons.Rounded.Search, contentDescription = "Search songs")
            },
            trailingIcon = {
              if (state.searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                }
              }
            },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("music_search_input")
          )

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = state.selectedMoodFilter == null && !state.favoritesOnly,
                onClick = {
                  onSelectMoodFilter(null)
                  if (state.favoritesOnly) onToggleFavoritesOnly()
                },
                label = { Text("All (${state.songs.size})") }
              )
            }
            item {
              FilterChip(
                selected = state.favoritesOnly,
                onClick = onToggleFavoritesOnly,
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Favorites",
                    modifier = Modifier.size(15.dp)
                  )
                },
                label = { Text("Favorites") }
              )
            }
            items(MusicMood.entries) { mood ->
              FilterChip(
                selected = state.selectedMoodFilter == mood,
                onClick = {
                  onSelectMoodFilter(if (state.selectedMoodFilter == mood) null else mood)
                },
                label = { Text(mood.label) }
              )
            }
          }
        }
      }

      // Song List
      val displayedSongs = state.filteredSongs
      if (displayedSongs.isEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "No matching songs found",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Clear filters or tap Add Song to import or create a new track.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      } else {
        items(displayedSongs, key = { it.id }) { song ->
          val isCurrent = song.id == currentSong?.id
          SongRowCard(
            song = song,
            isCurrent = isCurrent,
            isPlaying = isCurrent && state.isPlaying,
            onPlay = { onPlaySong(song.id) },
            onToggleFavorite = { onToggleFavorite(song.id) },
            onDelete = if (song.sourceType != MusicSourceType.BUILTIN_SYNTH) {
              { onRemoveSong(song.id) }
            } else {
              null
            }
          )
        }
      }

      item { Spacer(modifier = Modifier.height(24.dp)) }
      }
    }
  }

  if (showAddSongDialog) {
    AddSongDialog(
      initialMode = addSongInitialMode,
      onDismiss = { showAddSongDialog = false },
      onPickDeviceAudio = {
        showAddSongDialog = false
        audioFilePickerLauncher.launch(arrayOf("audio/*"))
      },
      onAddStreamSong = { title, artist, url, mood ->
        val added = onAddStreamSong(title, artist, url, mood)
        if (added) showAddSongDialog = false
        added
      },
      onComposeCustomSong = { title, artist, mood, bpm, scale ->
        val created = onComposeCustomSong(title, artist, mood, bpm, scale)
        if (created) showAddSongDialog = false
        created
      }
    )
  }
}

@Composable
private fun MusicSpectrumStage(
  isPlaying: Boolean,
  primaryColor: Color,
  secondaryColor: Color,
  tertiaryColor: Color
) {
  val transition = rememberInfiniteTransition(label = "music_visualizer")
  val phase by transition.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2400, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "wave_phase"
  )

  Canvas(
    modifier = Modifier
      .fillMaxWidth()
      .height(78.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f))
  ) {
    val barCount = 24
    val spacing = size.width / (barCount + 1)
    val maxBarHeight = size.height * 0.74f
    val activePhase = if (isPlaying) phase else 0.7f

    for (i in 0 until barCount) {
      val wave = if (isPlaying) {
        0.35f + 0.65f * ((sin(activePhase + i * 0.55f) + 1f) * 0.5f)
      } else {
        0.18f + 0.22f * ((sin(i * 0.7f) + 1f) * 0.5f)
      }
      val barH = (maxBarHeight * wave).coerceAtLeast(8.dp.toPx())
      val x = spacing * (i + 1) - 4.dp.toPx()
      val y = (size.height - barH) / 2f
      val color = when (i % 3) {
        0 -> primaryColor
        1 -> secondaryColor
        else -> tertiaryColor
      }
      drawRoundRect(
        color = color.copy(alpha = if (isPlaying) 0.92f else 0.45f),
        topLeft = Offset(x, y),
        size = Size(8.dp.toPx(), barH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
      )
    }

    drawCircle(
      color = secondaryColor.copy(alpha = if (isPlaying) 0.22f else 0.08f),
      radius = size.height * 0.42f,
      style = Stroke(width = 1.5.dp.toPx())
    )
  }
}

@Composable
private fun SongRowCard(
  song: MusicSong,
  isCurrent: Boolean,
  isPlaying: Boolean,
  onPlay: () -> Unit,
  onToggleFavorite: () -> Unit,
  onDelete: (() -> Unit)?
) {
  val vpnColors = LocalVpnColors.current
  val accent = when {
    isCurrent -> vpnColors.protectedGreen
    song.accentTone == "magenta" -> vpnColors.accentMagenta
    song.accentTone == "green" -> vpnColors.protectedGreen
    song.accentTone == "amber" -> vpnColors.warningAmber
    else -> vpnColors.telemetryCyan
  }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onPlay)
      .testTag("song_item_${song.id}"),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(
      containerColor = if (isCurrent) {
        vpnColors.protectedGreenContainer.copy(alpha = 0.35f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    ),
    border = BorderStroke(
      width = if (isCurrent) 1.5.dp else 1.dp,
      color = if (isCurrent) vpnColors.protectedGreen.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outlineVariant
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            Brush.linearGradient(
              listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.1f))
            )
          )
          .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = when {
            isPlaying -> Icons.Rounded.GraphicEq
            isCurrent -> Icons.Rounded.PlayArrow
            else -> Icons.Rounded.MusicNote
          },
          contentDescription = song.title,
          tint = accent,
          modifier = Modifier.size(22.dp)
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = song.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
          color = if (isCurrent) vpnColors.protectedGreen else MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${song.artist} • ${song.mood.label} • ${formatTrackTime(song.durationMs)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = song.sourceType.badgeLabel,
          style = MaterialTheme.typography.labelSmall,
          color = accent
        )
      }

      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier.testTag("fav_song_${song.id}")
      ) {
        Icon(
          imageVector = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          contentDescription = "Favorite ${song.title}",
          tint = if (song.isFavorite) vpnColors.accentMagenta else MaterialTheme.colorScheme.onSurfaceVariant
        )
      }

      if (onDelete != null) {
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("delete_song_${song.id}")
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Remove ${song.title}",
            tint = vpnColors.dangerCrimson
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSongDialog(
  initialMode: AddSongMode,
  onDismiss: () -> Unit,
  onPickDeviceAudio: () -> Unit,
  onAddStreamSong: (title: String, artist: String, url: String, mood: MusicMood) -> Boolean,
  onComposeCustomSong: (
    title: String,
    artist: String,
    mood: MusicMood,
    bpm: Int,
    scale: MusicalKeyScale
  ) -> Boolean
) {
  val vpnColors = LocalVpnColors.current
  var selectedMode by remember(initialMode) { mutableStateOf(initialMode) }

  var streamTitle by remember { mutableStateOf("") }
  var streamArtist by remember { mutableStateOf("") }
  var streamUrl by remember { mutableStateOf("") }
  var streamMood by remember { mutableStateOf(MusicMood.CUSTOM) }

  var composeTitle by remember { mutableStateOf("") }
  var composeArtist by remember { mutableStateOf("Tanmay Studio") }
  var composeMood by remember { mutableStateOf(MusicMood.CHILL) }
  var composeBpm by remember { mutableFloatStateOf(96f) }
  var composeScale by remember { mutableStateOf(MusicalKeyScale.A_MINOR) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "Add Music / Song",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        val tabs = AddSongMode.entries
        TabRow(selectedTabIndex = tabs.indexOf(selectedMode)) {
          tabs.forEach { mode ->
            Tab(
              selected = selectedMode == mode,
              onClick = { selectedMode = mode },
              text = { Text(mode.label, maxLines = 1) },
              modifier = Modifier.testTag("add_song_tab_${mode.name.lowercase()}")
            )
          }
        }

        when (selectedMode) {
          AddSongMode.DEVICE -> {
            Text(
              text = "Pick any MP3, WAV, M4A, AAC, FLAC, or OGG song stored on your phone using Android's secure file picker (no storage permissions needed).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            NeonGradientButton(
              onClick = onPickDeviceAudio,
              gradientColors = listOf(vpnColors.protectedGreen, vpnColors.telemetryCyan),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("dialog_pick_device_audio_btn")
            ) {
              Text(
                text = "Choose Audio File",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.background
              )
            }
          }

          AddSongMode.STREAM -> {
            OutlinedTextField(
              value = streamTitle,
              onValueChange = { streamTitle = it },
              label = { Text("Song Title") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("add_stream_title_input")
            )
            OutlinedTextField(
              value = streamArtist,
              onValueChange = { streamArtist = it },
              label = { Text("Artist (optional)") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("add_stream_artist_input")
            )
            OutlinedTextField(
              value = streamUrl,
              onValueChange = { streamUrl = it },
              label = { Text("Audio URL (https://...)") },
              placeholder = { Text("https://example.com/song.mp3") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("add_stream_url_input")
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              MusicMood.entries.forEach { mood ->
                FilterChip(
                  selected = streamMood == mood,
                  onClick = { streamMood = mood },
                  label = { Text(mood.label) }
                )
              }
            }
            NeonGradientButton(
              onClick = { onAddStreamSong(streamTitle, streamArtist, streamUrl, streamMood) },
              gradientColors = listOf(vpnColors.telemetryCyan, vpnColors.accentMagenta),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("confirm_add_stream_btn")
            ) {
              Text(
                text = "Add & Play Stream",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.background
              )
            }
          }

          AddSongMode.COMPOSE -> {
            OutlinedTextField(
              value = composeTitle,
              onValueChange = { composeTitle = it },
              label = { Text("New Song Name") },
              placeholder = { Text("Midnight Neon Vibe") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("compose_song_title_input")
            )
            OutlinedTextField(
              value = composeArtist,
              onValueChange = { composeArtist = it },
              label = { Text("Artist / Creator") },
              singleLine = true,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("compose_song_artist_input")
            )
            Text(
              text = "Tempo: ${composeBpm.toInt()} BPM",
              style = MaterialTheme.typography.labelMedium,
              color = vpnColors.telemetryCyan
            )
            Slider(
              value = composeBpm,
              onValueChange = { composeBpm = it },
              valueRange = 60f..145f
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              MusicalKeyScale.entries.forEach { scale ->
                FilterChip(
                  selected = composeScale == scale,
                  onClick = { composeScale = scale },
                  label = { Text(scale.label) }
                )
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              listOf(MusicMood.CHILL, MusicMood.SYNTHWAVE, MusicMood.FOCUS, MusicMood.AMBIENT).forEach { mood ->
                FilterChip(
                  selected = composeMood == mood,
                  onClick = { composeMood = mood },
                  label = { Text(mood.label) }
                )
              }
            }
            NeonGradientButton(
              onClick = {
                onComposeCustomSong(
                  composeTitle,
                  composeArtist,
                  composeMood,
                  composeBpm.toInt(),
                  composeScale
                )
              },
              gradientColors = listOf(vpnColors.protectedGreen, vpnColors.telemetryCyan),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("confirm_compose_song_btn")
            ) {
              Text(
                text = "Create & Play Song",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.background
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Close")
      }
    }
  )
}

fun formatTrackTime(durationMs: Long): String {
  val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
  val mins = totalSec / 60L
  val secs = totalSec % 60L
  return String.format(Locale.US, "%d:%02d", mins, secs)
}
