package com.example.music

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import java.io.IOException
import java.util.WeakHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private object MusicDataStoreHolder {
  private val lock = Any()
  private val stores = WeakHashMap<Context, DataStore<Preferences>>()

  fun get(context: Context): DataStore<Preferences> {
    val appContext = context.applicationContext ?: context
    synchronized(lock) {
      return stores.getOrPut(appContext) {
        PreferenceDataStoreFactory.create(
          corruptionHandler = ReplaceFileCorruptionHandler(
            produceNewData = { emptyPreferences() }
          ),
          produceFile = { appContext.preferencesDataStoreFile("tanmay_music_library") }
        )
      }
    }
  }
}

private val Context.musicDataStore: DataStore<Preferences>
  get() = MusicDataStoreHolder.get(this)

data class StoredMusicPreferences(
  val customSongs: List<MusicSong> = emptyList(),
  val favoriteSongIds: Set<String> = emptySet(),
  val lastPlayedSongId: String? = null,
  val volume: Float = 0.85f,
  val equalizerPreset: EqualizerPreset = EqualizerPreset.BALANCED
)

class MusicLibraryRepository(private val context: Context) {

  private object Keys {
    val CUSTOM_SONGS_JSON = stringPreferencesKey("custom_songs_json")
    val FAVORITE_SONG_IDS = stringSetPreferencesKey("favorite_song_ids")
    val LAST_SONG_ID = stringPreferencesKey("last_song_id")
    val VOLUME = floatPreferencesKey("music_volume")
    val EQ_PRESET = stringPreferencesKey("music_eq_preset")
  }

  val musicPrefsFlow: Flow<StoredMusicPreferences> = context.musicDataStore.data
    .catch { exception ->
      if (exception is IOException) {
        Log.w(TAG, "Error reading music library preferences", exception)
        emit(emptyPreferences())
      } else {
        throw exception
      }
    }
    .map { prefs ->
      StoredMusicPreferences(
        customSongs = decodeSongs(prefs[Keys.CUSTOM_SONGS_JSON].orEmpty()),
        favoriteSongIds = prefs[Keys.FAVORITE_SONG_IDS] ?: emptySet(),
        lastPlayedSongId = prefs[Keys.LAST_SONG_ID],
        volume = (prefs[Keys.VOLUME] ?: 0.85f).coerceIn(0f, 1f),
        equalizerPreset = prefs[Keys.EQ_PRESET]?.let { name ->
          EqualizerPreset.entries.firstOrNull { it.name == name }
        } ?: EqualizerPreset.BALANCED
      )
    }

  suspend fun addCustomSong(song: MusicSong) {
    safeEdit { prefs ->
      val current = decodeSongs(prefs[Keys.CUSTOM_SONGS_JSON].orEmpty())
      val updated = listOf(song) + current.filterNot { it.id == song.id }
      prefs[Keys.CUSTOM_SONGS_JSON] = encodeSongs(updated)
      prefs[Keys.LAST_SONG_ID] = song.id
    }
  }

  suspend fun removeCustomSong(songId: String) {
    safeEdit { prefs ->
      val current = decodeSongs(prefs[Keys.CUSTOM_SONGS_JSON].orEmpty())
      val updated = current.filterNot { it.id == songId }
      prefs[Keys.CUSTOM_SONGS_JSON] = encodeSongs(updated)
      val favs = (prefs[Keys.FAVORITE_SONG_IDS] ?: emptySet()).toMutableSet()
      if (favs.remove(songId)) {
        prefs[Keys.FAVORITE_SONG_IDS] = favs
      }
    }
  }

  suspend fun toggleFavorite(songId: String) {
    safeEdit { prefs ->
      val favs = (prefs[Keys.FAVORITE_SONG_IDS] ?: emptySet()).toMutableSet()
      if (!favs.add(songId)) favs.remove(songId)
      prefs[Keys.FAVORITE_SONG_IDS] = favs
    }
  }

  suspend fun setLastPlayedSong(songId: String) {
    safeEdit { prefs ->
      prefs[Keys.LAST_SONG_ID] = songId
    }
  }

  suspend fun setVolume(volume: Float) {
    safeEdit { prefs ->
      prefs[Keys.VOLUME] = volume.coerceIn(0f, 1f)
    }
  }

  suspend fun setEqualizerPreset(preset: EqualizerPreset) {
    safeEdit { prefs ->
      prefs[Keys.EQ_PRESET] = preset.name
    }
  }

  private suspend fun safeEdit(
    block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit
  ) {
    try {
      context.musicDataStore.edit(block)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Failed updating music library preferences", e)
    }
  }

  companion object {
    private const val TAG = "MusicLibraryRepo"

    fun encodeSongs(songs: List<MusicSong>): String {
      val array = JSONArray()
      songs.forEach { song ->
        val obj = JSONObject()
        obj.put("id", song.id)
        obj.put("title", song.title)
        obj.put("artist", song.artist)
        obj.put("album", song.album)
        obj.put("mood", song.mood.name)
        obj.put("durationMs", song.durationMs)
        obj.put("sourceType", song.sourceType.name)
        obj.put("uriString", song.uriString)
        obj.put("bpm", song.bpm)
        obj.put("keyScale", song.keyScale.name)
        obj.put("accentTone", song.accentTone)
        array.put(obj)
      }
      return array.toString()
    }

    fun decodeSongs(json: String): List<MusicSong> {
      if (json.isBlank()) return emptyList()
      return try {
        val array = JSONArray(json)
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").ifBlank { continue }
            val uriString = obj.optString("uriString").ifBlank { continue }
            val sourceType = obj.optString("sourceType").let { name ->
              MusicSourceType.entries.firstOrNull { it.name == name } ?: MusicSourceType.DEVICE_FILE
            }
            val mood = obj.optString("mood").let { name ->
              MusicMood.entries.firstOrNull { it.name == name } ?: MusicMood.CUSTOM
            }
            val scale = obj.optString("keyScale").let { name ->
              MusicalKeyScale.entries.firstOrNull { it.name == name } ?: MusicalKeyScale.A_MINOR
            }
            add(
              MusicSong(
                id = id,
                title = obj.optString("title").ifBlank { "Untitled Song" },
                artist = obj.optString("artist").ifBlank { "Unknown Artist" },
                album = obj.optString("album").ifBlank { "Added Tracks" },
                mood = mood,
                durationMs = obj.optLong("durationMs", 30_000L).coerceAtLeast(1_000L),
                sourceType = sourceType,
                uriString = uriString,
                bpm = obj.optInt("bpm", 96),
                keyScale = scale,
                accentTone = obj.optString("accentTone", "magenta")
              )
            )
          }
        }
      } catch (_: Exception) {
        emptyList()
      }
    }
  }
}
