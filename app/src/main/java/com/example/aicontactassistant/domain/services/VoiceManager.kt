package com.example.aicontactassistant.domain.services

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Build
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

sealed class VoiceState {
    object Idle       : VoiceState()
    object Listening  : VoiceState()
    data class Result(val text: String)  : VoiceState()
    data class Error(val message: String): VoiceState()
}

/**
 * Manages Android SpeechRecognizer + TextToSpeech as a single injectable service.
 * Must be initialised on the main thread.
 */
@Singleton
class VoiceManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _voiceState = MutableStateFlow<VoiceState>(VoiceState.Idle)
    val voiceState: StateFlow<VoiceState> = _voiceState

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("VoiceManager", "Unhandled coroutine exception", throwable)
    }
    
    private val mainScope = CoroutineScope(Dispatchers.Main + SupervisorJob() + exceptionHandler)
    
    private var initDeferred = CompletableDeferred<Boolean>()
    private var isInitializing = false
    private var nextStartIsLongTimeout = false

    @Synchronized
    fun init() {
        if (isInitializing) return
        
        // If already initialized, just ensure everything is healthy
        if (speechRecognizer != null && tts != null && ttsReady) return

        isInitializing = true
        if (initDeferred.isCompleted) {
            initDeferred = CompletableDeferred()
        }
        
        mainScope.launch {
            try {
                if (tts == null) {
                    tts = TextToSpeech(context) { status ->
                        if (status == TextToSpeech.SUCCESS) {
                            tts?.language = Locale.US
                            ttsReady = true
                            setupTtsListener()
                            Log.d("VoiceManager", "TTS Initialized successfully")
                        } else {
                            Log.e("VoiceManager", "TTS Initialization failed with status: $status")
                        }
                    }
                }

                if (SpeechRecognizer.isRecognitionAvailable(context)) {
                    recreateRecognizer()
                    initDeferred.complete(true)
                } else {
                    Log.e("VoiceManager", "Speech recognition NOT available on this device")
                    _voiceState.value = VoiceState.Error("Voice recognition not available")
                    initDeferred.complete(false)
                }
            } catch (e: Exception) {
                Log.e("VoiceManager", "Initialization failed", e)
                _voiceState.value = VoiceState.Error("Initialization failed")
                initDeferred.complete(false)
            } finally {
                isInitializing = false
            }
        }
    }

    private fun recreateRecognizer() {
        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(createRecognitionListener())
            }
            Log.d("VoiceManager", "SpeechRecognizer created/recreated")
        } catch (e: Exception) {
            Log.e("VoiceManager", "Failed to recreate SpeechRecognizer", e)
        }
    }

    private fun createRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            Log.d("VoiceManager", "onReadyForSpeech")
            _voiceState.value = VoiceState.Listening
        }
        override fun onBeginningOfSpeech() {
            Log.d("VoiceManager", "onBeginningOfSpeech")
        }
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
            Log.d("VoiceManager", "onEndOfSpeech")
        }
        override fun onError(error: Int) {
            val msg = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH          -> "No speech detected"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT    -> "Listening timed out"
                SpeechRecognizer.ERROR_AUDIO             -> "Audio error — check microphone"
                SpeechRecognizer.ERROR_NETWORK           -> "Network error — check internet"
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT   -> "Network timeout"
                SpeechRecognizer.ERROR_SERVER            -> "Server error"
                SpeechRecognizer.ERROR_CLIENT            -> "Client error"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission denied"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY   -> "Voice recognizer is busy"
                else -> "Speech error ($error)"
            }
            Log.w("VoiceManager", "Speech recognition error: $msg ($error)")
            
            // Handle timeout by retrying if we were expecting a confirmation
            if (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT && nextStartIsLongTimeout) {
                Log.d("VoiceManager", "Timeout during confirmation, retrying...")
                mainScope.launch {
                    delay(500)
                    startListening()
                }
                return
            }

            // If it's a critical client error or busy, try to recreate the recognizer
            if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || 
                error == SpeechRecognizer.ERROR_CLIENT ||
                error == SpeechRecognizer.ERROR_AUDIO) {
                Log.d("VoiceManager", "Critical error, recreating recognizer and retrying...")
                recreateRecognizer()
                mainScope.launch {
                    delay(500)
                    startListening()
                }
                return
            }

            // For other errors, update state so UI can show it
            _voiceState.value = VoiceState.Error(msg)
            
            // Auto-reset to Idle after a short delay on error to allow retry
            mainScope.launch {
                delay(2500)
                if (_voiceState.value is VoiceState.Error) {
                    _voiceState.value = VoiceState.Idle
                }
            }
        }
        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            Log.d("VoiceManager", "onResults: $text")
            if (text.isNotEmpty()) {
                _voiceState.value = VoiceState.Result(text)
            } else {
                _voiceState.value = VoiceState.Idle
            }
        }
        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            if (text.isNotEmpty()) {
                Log.d("VoiceManager", "onPartialResults: $text")
            }
        }
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun isNetworkAvailable(): Boolean {
        return try {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = connectivityManager?.activeNetwork ?: return false
            val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
            when {
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
                activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
                else -> false
            }
        } catch (e: Exception) {
            Log.w("VoiceManager", "Failed to check network status", e)
            true // Assume available if check fails to avoid blocking the mic
        }
    }

    fun startListening(isLongTimeout: Boolean = false) {
        mainScope.launch {
            if (_voiceState.value == VoiceState.Listening) {
                Log.d("VoiceManager", "Already listening, ignoring start request")
                return@launch
            }

            // Use provided flag or the stored one
            val longTimeout = isLongTimeout || nextStartIsLongTimeout
            nextStartIsLongTimeout = false // Reset after use

            // Set state immediately to show UI pulse
            _voiceState.value = VoiceState.Listening

            if (speechRecognizer == null) {
                init()
                try {
                    val success = initDeferred.await()
                    if (!success || speechRecognizer == null) {
                        Log.e("VoiceManager", "startListening: initialization failed")
                        _voiceState.value = VoiceState.Error("Mic initialization failed")
                        return@launch
                    }
                } catch (e: Exception) {
                    Log.e("VoiceManager", "Error waiting for initialization", e)
                    _voiceState.value = VoiceState.Error("Mic initialization error")
                    return@launch
                }
            }

            // Check if we are offline and if the device might need internet
            if (!isNetworkAvailable()) {
                Log.i("VoiceManager", "Network unavailable, attempting offline recognition")
            }
            
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString())
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    
                    // Add calling package
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                    
                    // Noise reduction hints (standard keys)
                    putExtra("android.speech.extra.DICTATION_MODE", true)

                    if (longTimeout) {
                        // Request longer listening period for confirmation
                        // These are the standard extras for Google Speech Recognizer
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 5000L)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
                        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
                    }
                }
                
                Log.d("VoiceManager", "Starting speech recognition (longTimeout=$longTimeout)...")
                // Ensure we cancel any existing session before starting a new one
                speechRecognizer?.cancel()
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e("VoiceManager", "Failed to start listening", e)
                _voiceState.value = VoiceState.Error("Could not start microphone")
            }
        }
    }

    fun stopListening() {
        mainScope.launch {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.w("VoiceManager", "Error stopping listener: ${e.message}")
            } finally {
                if (_voiceState.value == VoiceState.Listening) {
                    _voiceState.value = VoiceState.Idle
                }
            }
        }
    }

    fun speak(text: String, isExpectConfirmation: Boolean = false) {
        if (!ttsReady || tts == null) {
            Log.w("VoiceManager", "TTS not ready, attempting initialization: $text")
            init() // Try to initialize if not ready
            return
        }
        
        nextStartIsLongTimeout = isExpectConfirmation
        
        mainScope.launch {
            // Stop listening before speaking to prevent assistant from hearing itself
            stopListening()

            try {
                val utteranceId = "utterance_${System.currentTimeMillis()}"
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            } catch (e: Exception) {
                Log.e("VoiceManager", "TTS speak failed", e)
            }
        }
    }

    private fun setupTtsListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                Log.d("VoiceManager", "TTS started: $utteranceId")
            }

            override fun onDone(utteranceId: String?) {
                Log.d("VoiceManager", "TTS finished: $utteranceId. Restarting mic...")
                // Automatically restart the microphone when the assistant finishes speaking
                // Use mainScope to ensure it's on the main thread and won't crash
                mainScope.launch {
                    delay(300) // Small delay to avoid hearing the end of the TTS
                    startListening()
                }
            }

            override fun onError(utteranceId: String?) {
                Log.e("VoiceManager", "TTS error: $utteranceId")
            }
        })
    }

    fun resetState() {
        _voiceState.value = VoiceState.Idle
    }

    fun shutdown() {
        mainScope.launch {
            try {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
                tts?.stop()
                tts?.shutdown()
            } catch (e: Exception) {
                Log.w("VoiceManager", "Error during shutdown: ${e.message}")
            } finally {
                speechRecognizer = null
                tts = null
                ttsReady = false
                _voiceState.value = VoiceState.Idle
            }
        }
    }
}
