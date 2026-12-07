package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.VoiceStatus
import com.example.model.VoiceTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

private const val TAG = "VoiceController"

class VoiceController(private val appContext: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _status = MutableStateFlow(VoiceStatus())
    val status: StateFlow<VoiceStatus> = _status.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var speechRate: Float = 1.0f

    private var speechRecognizer: SpeechRecognizer? = null
    private var activeResultCallback: ((String) -> Unit)? = null
    private var activeErrorCallback: ((String) -> Unit)? = null

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { initStatus ->
                isTtsReady = initStatus == TextToSpeech.SUCCESS
                if (isTtsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                _status.update { it.copy(speakingMessageId = utteranceId) }
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                _status.update { current ->
                                    if (current.speakingMessageId == utteranceId) {
                                        current.copy(speakingMessageId = null)
                                    } else {
                                        current
                                    }
                                }
                            }
                        }

                        @Deprecated("Deprecated in Android API")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                _status.update { it.copy(speakingMessageId = null) }
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post {
                                _status.update { it.copy(speakingMessageId = null) }
                            }
                        }
                    })
                } else {
                    Log.w(TAG, "TextToSpeech initialization returned status=$initStatus")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech engine", e)
        }
    }

    fun updateSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.75f, 1.35f)
        if (isTtsReady) {
            tts?.setSpeechRate(speechRate)
        }
    }

    fun toggleSpeak(messageId: String, text: String, localeTag: String) {
        if (_status.value.speakingMessageId == messageId) {
            stopSpeaking()
            return
        }
        speak(messageId, text, localeTag)
    }

    fun speak(messageId: String, text: String, localeTag: String) {
        val cleanText = text
            .replace(Regex("[*_`#]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanText.isEmpty()) return

        val engine = tts
        if (!isTtsReady || engine == null) {
            Log.w(TAG, "TTS not ready yet for message=$messageId")
            return
        }

        val desiredLocale = Locale.forLanguageTag(localeTag)
        val availability = engine.setLanguage(desiredLocale)
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallbackIndia = Locale.forLanguageTag("en-IN")
            val indiaAvail = engine.setLanguage(fallbackIndia)
            if (indiaAvail == TextToSpeech.LANG_MISSING_DATA || indiaAvail == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.US)
            }
        }
        engine.setSpeechRate(speechRate)
        _status.update { it.copy(speakingMessageId = messageId) }
        engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId)
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        }
        _status.update { it.copy(speakingMessageId = null) }
    }

    fun startListening(
        target: VoiceTarget,
        localeTag: String,
        unavailableMessage: String,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        mainHandler.post {
            stopSpeaking()
            if (_status.value.isListening && _status.value.activeTarget == target) {
                stopListeningInternal()
                return@post
            }
            stopListeningInternal()

            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                onError(unavailableMessage)
                return@post
            }

            try {
                activeResultCallback = onFinalResult
                activeErrorCallback = onError
                val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
                speechRecognizer = recognizer

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _status.update {
                            it.copy(
                                isListening = true,
                                activeTarget = target,
                                partialText = "",
                                rmsNormalized = 0.15f
                            )
                        }
                    }

                    override fun onBeginningOfSpeech() = Unit

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
                        _status.update { it.copy(rmsNormalized = normalized) }
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _status.update { it.copy(rmsNormalized = 0.1f) }
                    }

                    override fun onError(error: Int) {
                        val message = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Couldn't catch that clearly — please try speaking again."
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the mic when ready."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording issue. Please try again."
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Voice recognition needs a connection right now."
                            SpeechRecognizer.ERROR_CLIENT -> ""
                            else -> unavailableMessage
                        }
                        val cb = activeErrorCallback
                        cleanupRecognizerState()
                        if (message.isNotBlank()) {
                            cb?.invoke(message)
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val transcript = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                            .trim()
                        val cb = activeResultCallback
                        cleanupRecognizerState()
                        if (transcript.isNotEmpty()) {
                            cb?.invoke(transcript)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                            .trim()
                        if (partial.isNotEmpty()) {
                            _status.update { it.copy(partialText = partial) }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }

                _status.update {
                    it.copy(
                        isListening = true,
                        activeTarget = target,
                        partialText = "",
                        rmsNormalized = 0.12f
                    )
                }
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "SpeechRecognizer failed to start", e)
                cleanupRecognizerState()
                onError(unavailableMessage)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            stopListeningInternal()
        }
    }

    private fun stopListeningInternal() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error tearing down SpeechRecognizer", e)
        }
        cleanupRecognizerState()
    }

    private fun cleanupRecognizerState() {
        speechRecognizer = null
        activeResultCallback = null
        activeErrorCallback = null
        _status.update {
            it.copy(
                isListening = false,
                activeTarget = null,
                partialText = "",
                rmsNormalized = 0f
            )
        }
    }

    fun release() {
        mainHandler.post {
            stopListeningInternal()
        }
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        }
        tts = null
        isTtsReady = false
    }
}
