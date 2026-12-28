package com.example.data

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceAssistant"

class VoiceAssistantManager(context: Context) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceStatusNote = MutableStateFlow<String?>(null)
    val voiceStatusNote: StateFlow<String?> = _voiceStatusNote.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            currentOnSpeakDone?.invoke()
                            currentOnSpeakDone = null
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            currentOnSpeakDone?.invoke()
                            currentOnSpeakDone = null
                        }
                    })
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "TTS initialization failed", e)
        }
    }

    private var currentOnSpeakDone: (() -> Unit)? = null

    fun startListening(
        languageCode: String,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Speech recognition service is not available on this device.")
            return
        }
        val lang = AppLanguages.byCode(languageCode)
        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _partialTranscript.value = ""
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech heard. Please try again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap to speak."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Network needed for voice recognition."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Microphone permission required."
                            else -> "Voice input error ($error)."
                        }
                        onError(msg)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val text = matches?.firstOrNull().orEmpty().trim()
                        _partialTranscript.value = ""
                        if (text.isNotBlank()) onResult(text)
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        _partialTranscript.value = partial
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.speechLocale)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang.speechLocale)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isListening.value = false
            _rmsLevel.value = 0f
            Log.e(TAG, "Failed to start listening", e)
            onError(e.localizedMessage ?: "Voice recognition unavailable.")
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _rmsLevel.value = 0f
    }

    fun speak(
        text: String,
        languageCode: String,
        speechRate: Float = 0.95f,
        onDone: (() -> Unit)? = null,
    ) {
        val engine = tts ?: run {
            onDone?.invoke()
            return
        }
        if (!ttsReady) {
            onDone?.invoke()
            return
        }
        val cleanText = text
            .replace(Regex("[*#_`~>]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3500)
        if (cleanText.isBlank()) {
            onDone?.invoke()
            return
        }

        val lang = AppLanguages.byCode(languageCode)
        val candidates = listOf(lang.speechLocale) + lang.ttsFallbackLocales + listOf("en-US")
        var selectedLocale: Locale = Locale.US
        var exactMatch = false
        for (tag in candidates) {
            val locale = Locale.forLanguageTag(tag)
            val availability = engine.isLanguageAvailable(locale)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                selectedLocale = locale
                exactMatch = tag.equals(lang.speechLocale, ignoreCase = true) ||
                    locale.language.equals(lang.code, ignoreCase = true)
                break
            }
        }
        _voiceStatusNote.value = if (!exactMatch && lang.code == "ps") {
            "Using closest available voice (${selectedLocale.displayName}) because native Pashto TTS voice pack is not installed on this device."
        } else {
            null
        }
        engine.language = selectedLocale
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.5f))
        currentOnSpeakDone = onDone
        _isSpeaking.value = true
        val utteranceId = UUID.randomUUID().toString()
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        currentOnSpeakDone = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    fun release() {
        stopListening()
        stopSpeaking()
        try {
            speechRecognizer?.destroy()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        tts = null
    }
}
