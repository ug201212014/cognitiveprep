package com.cognitiveprep.app.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioSpeaker(context: Context) {
  private var tts: TextToSpeech? = null
  private var ready = false
  private var initFailed = false
  private var pendingAction: (() -> Unit)? = null

  private val _isPlaying = MutableStateFlow(false)
  val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

  private val _hindiVoiceUnavailable = MutableStateFlow(false)
  val hindiVoiceUnavailable: StateFlow<Boolean> = _hindiVoiceUnavailable.asStateFlow()

  @Volatile private var disposed = false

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
          override fun onStart(utteranceId: String?) { _isPlaying.value = true }
          override fun onDone(utteranceId: String?) {
            if (utteranceId == "cp_last") _isPlaying.value = false
          }
          @Deprecated("Deprecated in Java")
          override fun onError(utteranceId: String?) { _isPlaying.value = false }
          override fun onError(utteranceId: String?, errorCode: Int) { _isPlaying.value = false }
        })
        pendingAction?.invoke()
        pendingAction = null
      } else {
        ready = false
        initFailed = true
        pendingAction = null
        _isPlaying.value = false
        runCatching { tts?.shutdown() }
        tts = null
      }
    }
  }

  fun speak(text: String, fallbackEnglish: String = text, isHindi: Boolean = false) {
    if (text.isBlank() || initFailed) {
      _isPlaying.value = false
      return
    }
    val action = {
      val engine = tts
      if (engine == null || initFailed) {
        _isPlaying.value = false
      } else {
        val hindiOk = applyLanguage(engine, isHindi)
        val spoken = if (isHindi && !hindiOk) fallbackEnglish else text
        engine.setSpeechRate(0.95f)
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

  fun speakPlaylist(
    items: List<String>,
    fallbackEnglishItems: List<String> = items,
    isHindi: Boolean = false,
  ) {
    val nonBlank = items.filter { it.isNotBlank() }
    if (nonBlank.isEmpty() || initFailed) {
      _isPlaying.value = false
      return
    }
    val action = {
      val engine = tts
      if (engine == null || initFailed) {
        _isPlaying.value = false
      } else {
        val hindiOk = applyLanguage(engine, isHindi)
        val chosen = (if (isHindi && !hindiOk) fallbackEnglishItems.filter { it.isNotBlank() } else nonBlank)
          .ifEmpty { nonBlank }
        engine.setSpeechRate(0.96f)
        var queuedCount = 0
        chosen.forEachIndexed { idx, line ->
          val mode = if (queuedCount == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
          val res = engine.speak(line, mode, null, "cp_item_$idx")
          if (res != TextToSpeech.ERROR) {
            queuedCount++
            if (idx < chosen.lastIndex) {
              engine.playSilentUtterance(650L, TextToSpeech.QUEUE_ADD, "cp_pause_$idx")
            }
          }
        }
        // Only advertise active playback if the terminal cp_last utterance was actually accepted
        if (queuedCount == 0) {
          _isPlaying.value = false
        } else {
          // Ensure a terminal silent marker with cp_last always fires onDone even if last speak errored
          engine.playSilentUtterance(50L, TextToSpeech.QUEUE_ADD, "cp_last")
          _isPlaying.value = true
        }
      }
    }
    if (ready) action() else if (tts != null) {
      pendingAction = action
      _isPlaying.value = true
    } else {
      _isPlaying.value = false
    }
  }

  private fun applyLanguage(engine: TextToSpeech, isHindi: Boolean): Boolean {
    if (!isHindi) {
      _hindiVoiceUnavailable.value = false
      engine.setLanguage(Locale.US)
      return true
    }
    val res = engine.setLanguage(Locale.forLanguageTag("hi-IN"))
    val unavailable = res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED
    _hindiVoiceUnavailable.value = unavailable
    if (unavailable) {
      engine.setLanguage(Locale.US)
      return false
    }
    return true
  }

  fun clearHindiWarning() { _hindiVoiceUnavailable.value = false }

  fun stop() {
    pendingAction = null
    tts?.stop()
    _isPlaying.value = false
  }

  fun shutdown() {
    disposed = true
    pendingAction = null
    ready = false
    runCatching { tts?.stop() }
    runCatching { tts?.shutdown() }
    tts = null
    _isPlaying.value = false
  }
}
