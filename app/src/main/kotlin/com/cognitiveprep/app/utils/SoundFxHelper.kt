package com.cognitiveprep.app.utils

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Lightweight harmonic study chimes using pure PCM AudioTrack with strict lifecycle cleanup.
 */
object SoundFxHelper {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val trackMutex = Mutex()
  private var activeJob: Job? = null

  fun playTap() = playTones(listOf(660.0 to 38), volume = 0.08f)
  fun playFlip() = playTones(listOf(520.0 to 42, 680.0 to 48), volume = 0.09f)
  fun playCorrect() = playTones(listOf(587.33 to 75, 880.0 to 130), volume = 0.13f)
  fun playCelebration() = playTones(listOf(523.25 to 85, 659.25 to 85, 783.99 to 150), volume = 0.14f)

  private fun playTones(notes: List<Pair<Double, Int>>, volume: Float) {
    val prev = activeJob
    prev?.cancel()
    activeJob = scope.launch {
      trackMutex.withLock {
        runCatching {
        val sampleRate = 22050
        val totalSamples = notes.sumOf { (_, ms) -> (sampleRate * ms) / 1000 }
        if (totalSamples <= 0) return@runCatching
        val pcm = ShortArray(totalSamples)
        var offset = 0
        for ((freq, ms) in notes) {
          val count = (sampleRate * ms) / 1000
          for (i in 0 until count) {
            val envIn = (i / (sampleRate * 0.008f)).coerceAtMost(1f)
            val envOut = ((count - i) / (sampleRate * 0.025f)).coerceIn(0f, 1f)
            val wave = sin(2.0 * PI * freq * i / sampleRate)
            pcm[offset + i] = (wave * Short.MAX_VALUE * volume * envIn * envOut).toInt().toShort()
          }
          offset += count
        }

        val minBuf = AudioTrack.getMinBufferSize(
          sampleRate,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(pcm.size * 2)
        val bufferBytes = maxOf(pcm.size * 2, minBuf)

        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(bufferBytes)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

        try {
          if (track.state != AudioTrack.STATE_INITIALIZED) return@runCatching
          val written = track.write(pcm, 0, pcm.size)
          if (written <= 0 || track.state != AudioTrack.STATE_INITIALIZED) return@runCatching
          track.play()
          val totalMs = notes.sumOf { it.second.toLong() } + 80L
          delay(totalMs)
        } finally {
          runCatching {
            if (track.state == AudioTrack.STATE_INITIALIZED && track.playState == AudioTrack.PLAYSTATE_PLAYING) {
              track.stop()
            }
          }
          runCatching { track.release() }
        }
      }
      }
    }
  }
}
