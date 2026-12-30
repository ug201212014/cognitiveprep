package com.cognitiveprep.app.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class AudioSpeaker(context: Context) {
  private var tts: TextToSpeech? = null
  private var ready = false

  init {
    tts = TextToSpeech(context.applicationContext) { status ->
      ready = status == TextToSpeech.SUCCESS
    }
  }

  fun speak(text: String, isHindi: Boolean = false) {
    if (!ready) return
    val locale = if (isHindi) Locale("hi", "IN") else Locale.US
    tts?.language = locale
    tts?.setSpeechRate(0.95f)
    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cognitiveprep_tts")
  }

  fun stop() {
    tts?.stop()
  }

  fun shutdown() {
    tts?.stop()
    tts?.shutdown()
    tts = null
  }
}
