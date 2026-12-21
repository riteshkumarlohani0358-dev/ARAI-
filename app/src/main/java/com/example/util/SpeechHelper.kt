package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class SpeechHelper(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false

    private val _speakingKey = MutableStateFlow<String?>(null)
    val speakingKey: StateFlow<String?> = _speakingKey.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                ready = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        _speakingKey.value = null
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speakingKey.value = null
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _speakingKey.value = null
                    }
                })
            }
        }
    }

    fun toggleSpeak(key: String, rawText: String, rate: Float = 1.0f) {
        if (_speakingKey.value == key) {
            stop()
            return
        }
        val engine = tts ?: return
        if (!ready) return
        val cleanText = stripMarkdownForSpeech(rawText).take(3500)
        if (cleanText.isBlank()) return
        engine.setSpeechRate(rate.coerceIn(0.75f, 1.5f))
        _speakingKey.value = key
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        tts?.stop()
        _speakingKey.value = null
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        _speakingKey.value = null
    }

    private fun stripMarkdownForSpeech(input: String): String {
        return input
            .replace(Regex("```[a-zA-Z0-9_+.-]*\\n[\\s\\S]*?```"), " Code block omitted. ")
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
            .replace(Regex("\\*([^*]+)\\*"), "$1")
            .replace(Regex("^#{1,6}\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("^[-*]\\s+", RegexOption.MULTILINE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
