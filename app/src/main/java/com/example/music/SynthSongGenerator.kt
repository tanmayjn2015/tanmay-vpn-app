package com.example.music

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

object SynthSongGenerator {

  private const val SAMPLE_RATE = 22050
  private const val CHANNELS = 1
  private const val BITS_PER_SAMPLE = 16

  val builtInSongs: List<MusicSong> = listOf(
    MusicSong(
      id = "builtin_cyber_lofi",
      title = "Cyber Shield Lo-Fi",
      artist = "Tanmay Audio Lab",
      album = "Encrypted Focus Vol. 1",
      mood = MusicMood.CHILL,
      durationMs = 20_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_cyber_lofi",
      bpm = 82,
      keyScale = MusicalKeyScale.A_MINOR,
      accentTone = "cyan"
    ),
    MusicSong(
      id = "builtin_neon_horizon",
      title = "Neon Horizon Drive",
      artist = "Tanmay Audio Lab",
      album = "Encrypted Focus Vol. 1",
      mood = MusicMood.SYNTHWAVE,
      durationMs = 18_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_neon_horizon",
      bpm = 108,
      keyScale = MusicalKeyScale.C_MINOR,
      accentTone = "magenta"
    ),
    MusicSong(
      id = "builtin_midnight_tunnel",
      title = "Midnight Tunnel Drift",
      artist = "Tanmay Audio Lab",
      album = "Zero-Leak Sessions",
      mood = MusicMood.AMBIENT,
      durationMs = 22_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_midnight_tunnel",
      bpm = 72,
      keyScale = MusicalKeyScale.D_DORIAN,
      accentTone = "green"
    ),
    MusicSong(
      id = "builtin_deep_focus",
      title = "Deep Focus Aurora",
      artist = "Tanmay Audio Lab",
      album = "Zero-Leak Sessions",
      mood = MusicMood.FOCUS,
      durationMs = 24_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_deep_focus",
      bpm = 68,
      keyScale = MusicalKeyScale.F_MAJOR,
      accentTone = "cyan"
    ),
    MusicSong(
      id = "builtin_emerald_pulse",
      title = "Emerald Pulse Beat",
      artist = "Tanmay Audio Lab",
      album = "Cipher Rhythms",
      mood = MusicMood.SYNTHWAVE,
      durationMs = 18_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_emerald_pulse",
      bpm = 114,
      keyScale = MusicalKeyScale.G_LYDIAN,
      accentTone = "green"
    ),
    MusicSong(
      id = "builtin_starlight_cipher",
      title = "Starlight Cipher Calm",
      artist = "Tanmay Audio Lab",
      album = "Cipher Rhythms",
      mood = MusicMood.AMBIENT,
      durationMs = 20_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_starlight_cipher",
      bpm = 76,
      keyScale = MusicalKeyScale.A_MINOR,
      accentTone = "amber"
    ),
    MusicSong(
      id = "builtin_quantum_rain",
      title = "Quantum Rain Ambient",
      artist = "Tanmay Audio Lab",
      album = "Zero-Leak Sessions",
      mood = MusicMood.AMBIENT,
      durationMs = 22_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_quantum_rain",
      bpm = 64,
      keyScale = MusicalKeyScale.D_DORIAN,
      accentTone = "cyan"
    ),
    MusicSong(
      id = "builtin_obsidian_drive",
      title = "Obsidian Bass Drive",
      artist = "Tanmay Audio Lab",
      album = "Cipher Rhythms",
      mood = MusicMood.SYNTHWAVE,
      durationMs = 19_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_obsidian_drive",
      bpm = 122,
      keyScale = MusicalKeyScale.C_MINOR,
      accentTone = "magenta"
    ),
    MusicSong(
      id = "builtin_zero_trust_piano",
      title = "Zero-Trust Serenity",
      artist = "Tanmay Audio Lab",
      album = "Encrypted Focus Vol. 2",
      mood = MusicMood.FOCUS,
      durationMs = 24_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_zero_trust_piano",
      bpm = 70,
      keyScale = MusicalKeyScale.F_MAJOR,
      accentTone = "green"
    ),
    MusicSong(
      id = "builtin_tokyo_neon",
      title = "Tokyo Neon Nights",
      artist = "Tanmay Audio Lab",
      album = "Encrypted Focus Vol. 2",
      mood = MusicMood.CHILL,
      durationMs = 21_000L,
      sourceType = MusicSourceType.BUILTIN_SYNTH,
      uriString = "synth://builtin_tokyo_neon",
      bpm = 92,
      keyScale = MusicalKeyScale.G_LYDIAN,
      accentTone = "amber"
    )
  )

  fun ensureAudioUriForSong(context: Context, song: MusicSong): Uri {
    if (song.sourceType == MusicSourceType.DEVICE_FILE ||
      song.sourceType == MusicSourceType.STREAM_URL
    ) {
      return Uri.parse(song.uriString)
    }

    val musicDir = File(context.filesDir, "tanmay_music").apply { mkdirs() }
    val safeId = song.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    val targetFile = File(musicDir, "$safeId.wav")
    if (!targetFile.exists() || targetFile.length() < 1024L) {
      writeSynthesizedSongWav(
        file = targetFile,
        durationMs = song.durationMs.coerceIn(10_000L, 45_000L),
        bpm = song.bpm.coerceIn(55, 150),
        scale = song.keyScale,
        seed = song.id.hashCode()
      )
    }
    return Uri.fromFile(targetFile)
  }

  fun createCustomSynthSong(
    context: Context,
    title: String,
    artist: String,
    mood: MusicMood,
    bpm: Int,
    scale: MusicalKeyScale,
    durationSec: Int = 20
  ): MusicSong {
    val cleanTitle = title.trim().ifBlank { "Custom Synth Track" }
    val cleanArtist = artist.trim().ifBlank { "Tanmay Creator" }
    val safeId = "custom_${System.currentTimeMillis()}"
    val durationMs = durationSec.coerceIn(10, 45) * 1000L
    val musicDir = File(context.filesDir, "tanmay_music").apply { mkdirs() }
    val targetFile = File(musicDir, "$safeId.wav")
    writeSynthesizedSongWav(
      file = targetFile,
      durationMs = durationMs,
      bpm = bpm.coerceIn(55, 150),
      scale = scale,
      seed = (cleanTitle + safeId).hashCode()
    )
    return MusicSong(
      id = safeId,
      title = cleanTitle,
      artist = cleanArtist,
      album = "Personal Studio",
      mood = mood,
      durationMs = durationMs,
      sourceType = MusicSourceType.CUSTOM_SYNTH,
      uriString = Uri.fromFile(targetFile).toString(),
      bpm = bpm.coerceIn(55, 150),
      keyScale = scale,
      accentTone = "magenta"
    )
  }

  fun writeSynthesizedSongWav(
    file: File,
    durationMs: Long,
    bpm: Int,
    scale: MusicalKeyScale,
    seed: Int
  ) {
    val totalSamples = ((durationMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(SAMPLE_RATE)
    val pcmBytes = ByteArray(totalSamples * 2)

    val beatSec = 60.0 / bpm.toDouble()
    val eighthSec = beatSec / 2.0
    val barSec = beatSec * 4.0
    val intervals = scale.intervals
    val root = scale.rootHz
    val progOffsets = listOf(0, 3, 2, 1)
    val patternShift = (seed and 0x7FFFFFFF) % intervals.size

    var idx = 0
    val totalSec = durationMs / 1000.0
    var lastBarIndex = -1
    var lastStepIndex = -1
    var bassOmega = 0.0
    var thirdOmega = 0.0
    var fifthOmega = 0.0
    var melodyOmega = 0.0
    var progStep = 0

    for (i in 0 until totalSamples) {
      val t = i.toDouble() / SAMPLE_RATE.toDouble()

      val masterEnv = when {
        t < 0.35 -> t / 0.35
        t > totalSec - 0.5 -> ((totalSec - t) / 0.5).coerceAtLeast(0.0)
        else -> 1.0
      }

      val barIndex = (t / barSec).toInt()
      if (barIndex != lastBarIndex) {
        lastBarIndex = barIndex
        progStep = progOffsets[barIndex % progOffsets.size]
        val bassSemitone = intervals[(progStep + patternShift) % 3] - 12
        bassOmega = 2.0 * PI * semitoneFreq(root, bassSemitone)
        thirdOmega = 2.0 * PI * semitoneFreq(root, intervals[1])
        fifthOmega = 2.0 * PI * semitoneFreq(root, intervals[2])
      }
      val barPos = (t % barSec) / barSec
      val padEnv = sin(PI * barPos)

      val padSample = (
        0.24 * sin(bassOmega * t) +
          0.14 * sin(thirdOmega * t) +
          0.12 * sin(fifthOmega * t)
        ) * padEnv

      val stepIndex = (t / eighthSec).toInt()
      if (stepIndex != lastStepIndex) {
        lastStepIndex = stepIndex
        val noteIdx = (stepIndex * 2 + progStep + patternShift) % intervals.size
        melodyOmega = 2.0 * PI * semitoneFreq(root, intervals[noteIdx] + 12)
      }
      val stepPos = (t % eighthSec) / eighthSec
      val noteEnv = exp(-4.8 * stepPos) * (stepPos / 0.04).coerceAtMost(1.0)
      val melodySample = (
        0.22 * sin(melodyOmega * t) +
          0.07 * sin(2.0 * melodyOmega * t)
        ) * noteEnv

      val beatIndex = (t / beatSec).toInt()
      val beatPos = t % beatSec
      val kickSample = if (beatIndex % 2 == 0 && beatPos < 0.14) {
        val kFreq = 110.0 * exp(-18.0 * beatPos) + 42.0
        0.18 * sin(2.0 * PI * kFreq * beatPos) * exp(-16.0 * beatPos)
      } else {
        0.0
      }

      val mixed = ((padSample + melodySample + kickSample) * masterEnv).coerceIn(-0.92, 0.92)
      val pcmVal = (mixed * 32767.0).toInt().toShort()
      pcmBytes[idx++] = (pcmVal.toInt() and 0xFF).toByte()
      pcmBytes[idx++] = ((pcmVal.toInt() ushr 8) and 0xFF).toByte()
    }

    val header = createWavHeader(pcmBytes.size)
    FileOutputStream(file).use { out ->
      out.write(header)
      out.write(pcmBytes)
    }
  }

  private fun semitoneFreq(baseHz: Double, semitones: Int): Double {
    return baseHz * 2.0.pow(semitones / 12.0)
  }

  private fun createWavHeader(dataSize: Int): ByteArray {
    val byteRate = SAMPLE_RATE * CHANNELS * (BITS_PER_SAMPLE / 8)
    val buffer = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
    buffer.putInt(36 + dataSize)
    buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
    buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
    buffer.putInt(16)
    buffer.putShort(1.toShort())
    buffer.putShort(CHANNELS.toShort())
    buffer.putInt(SAMPLE_RATE)
    buffer.putInt(byteRate)
    buffer.putShort((CHANNELS * (BITS_PER_SAMPLE / 8)).toShort())
    buffer.putShort(BITS_PER_SAMPLE.toShort())
    buffer.put("data".toByteArray(Charsets.US_ASCII))
    buffer.putInt(dataSize)
    return buffer.array()
  }
}
