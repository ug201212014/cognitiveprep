package com.cognitiveprep.app.utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlaylistUtterance(
  val text: String,
  val fallbackEnglish: String,
  val isHindi: Boolean,
)

class AudioSpeaker(context: Context) {
  private val mainHandler = Handler(Looper.getMainLooper())
  private var tts: TextToSpeech? = null
  private var ready = false
  private var initFailed = false
  private var pendingAction: (() -> Unit)? = null

  private val _isPlaying = MutableStateFlow(false)
  val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

  private val _currentPlaylistIndex = MutableStateFlow<Int?>(null)
  val currentPlaylistIndex: StateFlow<Int?> = _currentPlaylistIndex.asStateFlow()

  private val _speechRate = MutableStateFlow(1.0f)
  val speechRate: StateFlow<Float> = _speechRate.asStateFlow()

  private val _hindiVoiceUnavailable = MutableStateFlow(false)
  val hindiVoiceUnavailable: StateFlow<Boolean> = _hindiVoiceUnavailable.asStateFlow()

  @Volatile private var disposed = false
  @Volatile private var activeQueue: List<PlaylistUtterance> = emptyList()
  @Volatile private var queuePos: Int = 0
  @Volatile private var queueGen: Int = 0

  init {
    tts = TextToSpeech(context.applicationContext) { status ->
      if (disposed) {
        runCatching { tts?.shutdown() }
        tts = null
        return@TextToSpeech
      }
      if (status == TextToSpeech.SUCCESS) {
        ready = true
        initFailed = false
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
          override fun onStart(utteranceId: String?) {
            _isPlaying.value = true
            if (utteranceId?.startsWith("cp_q_") == true) {
              val parts = utteranceId.removePrefix("cp_q_").split("_")
              val gen = parts.getOrNull(0)?.toIntOrNull()
              val idx = parts.getOrNull(1)?.toIntOrNull()
              if (gen == queueGen && idx != null) {
                _currentPlaylistIndex.value = idx
              }
            }
          }

          override fun onDone(utteranceId: String?) {
            if (utteranceId == "cp_last") {
              _isPlaying.value = false
              _currentPlaylistIndex.value = null
            } else if (utteranceId?.startsWith("cp_q_") == true) {
              val parts = utteranceId.removePrefix("cp_q_").split("_")
              val gen = parts.getOrNull(0)?.toIntOrNull()
              val idx = parts.getOrNull(1)?.toIntOrNull()
              if (gen == queueGen && idx != null) {
                mainHandler.post {
                  if (!disposed && gen == queueGen) {
                    val nextIdx = idx + 1
                    if (nextIdx in activeQueue.indices) {
                      queuePos = nextIdx
                      speakQueueAt(nextIdx, gen)
                    } else {
                      activeQueue = emptyList()
                      _isPlaying.value = false
                      _currentPlaylistIndex.value = null
                    }
                  }
                }
              }
            }
          }

          @Deprecated("Deprecated in Java")
          override fun onError(utteranceId: String?) {
            _isPlaying.value = false
            _currentPlaylistIndex.value = null
          }

          override fun onError(utteranceId: String?, errorCode: Int) {
            _isPlaying.value = false
            _currentPlaylistIndex.value = null
          }
        })
        pendingAction?.invoke()
        pendingAction = null
      } else {
        ready = false
        initFailed = true
        pendingAction = null
        _isPlaying.value = false
        _currentPlaylistIndex.value = null
        runCatching { tts?.shutdown() }
        tts = null
      }
    }
  }

  fun cycleSpeed(): Float {
    val next = when {
      _speechRate.value < 1.15f -> 1.25f
      _speechRate.value < 1.40f -> 1.5f
      else -> 1.0f
    }
    _speechRate.value = next
    tts?.setSpeechRate(next)
    return next
  }

  fun speak(text: String, fallbackEnglish: String = text, isHindi: Boolean = false) {
    if (text.isBlank() || initFailed) {
      _isPlaying.value = false
      _currentPlaylistIndex.value = null
      return
    }
    queueGen++
    activeQueue = emptyList()
    _currentPlaylistIndex.value = null
    val action = {
      val engine = tts
      if (engine == null || initFailed) {
        _isPlaying.value = false
      } else {
        val hindiOk = applyLanguage(engine, isHindi)
        val spoken = if (isHindi && !hindiOk) fallbackEnglish else text
        engine.setSpeechRate(_speechRate.value)
        _isPlaying.value = true
        val res = engine.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "cp_last")
        if (res == TextToSpeech.ERROR) _isPlaying.value = false
      }
    }
    if (ready) action() else if (tts != null) {
      pendingAction = action
      _isPlaying.value = true
    } else {
      _isPlaying.value = false
    }
  }

  fun speakPlaylist(items: List<PlaylistUtterance>, startIndex: Int = 0) {
    if (items.isEmpty() || initFailed) {
      _isPlaying.value = false
      _currentPlaylistIndex.value = null
      return
    }
    val safeStart = startIndex.coerceIn(0, items.lastIndex)
    val gen = ++queueGen
    activeQueue = items
    queuePos = safeStart
    val action = {
      speakQueueAt(safeStart, gen)
    }
    if (ready) action() else if (tts != null) {
      pendingAction = action
      _isPlaying.value = true
      _currentPlaylistIndex.value = safeStart
    } else {
      _isPlaying.value = false
    }
  }

  fun skipPlaylistTo(index: Int): Boolean {
    val queue = activeQueue
    if (queue.isEmpty() || index !in queue.indices) {
      stop()
      return false
    }
    val gen = ++queueGen
    queuePos = index
    speakQueueAt(index, gen)
    return true
  }

  private fun speakQueueAt(idx: Int, gen: Int) {
    val engine = tts
    val item = activeQueue.getOrNull(idx)
    if (engine == null || initFailed || item == null || gen != queueGen) {
      _isPlaying.value = false
      _currentPlaylistIndex.value = null
      return
    }
    val useHindi = item.isHindi
    val hindiOk = applyLanguage(engine, useHindi)
    val spoken = (if (useHindi && !hindiOk) item.fallbackEnglish else item.text).ifBlank { item.fallbackEnglish }
    if (spoken.isBlank()) {
      val nextIdx = idx + 1
      if (nextIdx in activeQueue.indices) speakQueueAt(nextIdx, gen) else stop()
      return
    }
    engine.setSpeechRate(_speechRate.value)
    _currentPlaylistIndex.value = idx
    _isPlaying.value = true
    val res = engine.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "cp_q_${gen}_$idx")
    if (res == TextToSpeech.ERROR) {
      _isPlaying.value = false
      _currentPlaylistIndex.value = null
    }
  }

  private fun applyLanguage(engine: TextToSpeech, isHindi: Boolean): Boolean {
    if (!isHindi) {
      _hindiVoiceUnavailable.value = false
      val inRes = engine.setLanguage(Locale.forLanguageTag("en-IN"))
      if (inRes == TextToSpeech.LANG_MISSING_DATA || inRes == TextToSpeech.LANG_NOT_SUPPORTED) {
        engine.setLanguage(Locale.US)
      }
      return true
    }
    val res = engine.setLanguage(Locale.forLanguageTag("hi-IN"))
    val unavailable = res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED
    _hindiVoiceUnavailable.value = unavailable
    if (unavailable) {
      val inRes = engine.setLanguage(Locale.forLanguageTag("en-IN"))
      if (inRes == TextToSpeech.LANG_MISSING_DATA || inRes == TextToSpeech.LANG_NOT_SUPPORTED) {
        engine.setLanguage(Locale.US)
      }
      return false
    }
    return true
  }

  fun clearHindiWarning() { _hindiVoiceUnavailable.value = false }

  fun stop() {
    queueGen++
    activeQueue = emptyList()
    pendingAction = null
    tts?.stop()
    _isPlaying.value = false
    _currentPlaylistIndex.value = null
  }

  fun shutdown() {
    disposed = true
    queueGen++
    activeQueue = emptyList()
    pendingAction = null
    ready = false
    runCatching { tts?.stop() }
    runCatching { tts?.shutdown() }
    tts = null
    _isPlaying.value = false
    _currentPlaylistIndex.value = null
  }
}
