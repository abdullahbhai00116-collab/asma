package com.example.engine

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaSettings
import com.example.data.model.AsmaVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Manages real SpeechRecognizer (with interruption/barge-in), TextToSpeech
 * (speed, volume, voice pitch/tone, emotion modulation), ElevenLabs MP3 playback,
 * and acoustic owner voice enrollment/verification for Guard Mode.
 */
class VoiceEngine(
    private val context: Context,
    private val aiClient: AiClient,
    private val scope: CoroutineScope
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaPlayer: MediaPlayer? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private var onFinalTranscript: ((String) -> Unit)? = null
    private var onSpeechError: ((String) -> Unit)? = null

    init {
        try {
            tts = TextToSpeech(context, this)
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }
            })
        }
    }

    fun speak(
        text: String,
        settings: AsmaSettings,
        emotion: AsmaEmotion = AsmaEmotion.CALM,
        voiceOverride: AsmaVoice? = null
    ) {
        stopSpeaking()
        if (text.isBlank()) return
        val voice = voiceOverride ?: settings.voice

        // Use ElevenLabs only when explicitly enabled AND key present
        if (settings.elevenLabsEnabled && settings.elevenLabsApiKey.isNotBlank() && aiClient.isOnline()) {
            _isSpeaking.value = true
            scope.launch {
                val mp3 = aiClient.synthesizeElevenLabs(
                    text = text,
                    apiKey = settings.elevenLabsApiKey,
                    voiceId = settings.elevenLabsVoiceId,
                    cacheDir = context.cacheDir
                )
                if (mp3 != null && mp3.exists()) {
                    playAudioFile(mp3, settings.voiceVolume)
                } else {
                    speakLocalTts(text, settings, emotion, voice)
                }
            }
            return
        }

        speakLocalTts(text, settings, emotion, voice)
    }

    private fun playAudioFile(file: File, volumePercent: Int) {
        try {
            val vol = (volumePercent.coerceIn(0, 100) / 100f)
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setVolume(vol, vol)
                setOnCompletionListener {
                    _isSpeaking.value = false
                    it.release()
                }
                setOnErrorListener { mp, _, _ ->
                    _isSpeaking.value = false
                    mp.release()
                    true
                }
                prepare()
                start()
            }
            _isSpeaking.value = true
        } catch (_: Exception) {
            _isSpeaking.value = false
        }
    }

    private fun speakLocalTts(
        text: String,
        settings: AsmaSettings,
        emotion: AsmaEmotion,
        voice: AsmaVoice
    ) {
        val engine = tts ?: return
        if (!ttsReady) return

        val parts = settings.languageCode.split("-")
        val locale = if (parts.size >= 2) Locale(parts[0], parts[1]) else Locale.forLanguageTag(settings.languageCode)
        val avail = engine.isLanguageAvailable(locale)
        engine.language = if (avail >= TextToSpeech.LANG_AVAILABLE) locale else Locale.US

        val emotionPitch = if (settings.feelingsEnabled) emotion.pitchDelta else 0f
        val emotionRate = if (settings.feelingsEnabled) emotion.rateDelta else 0f
        val finalPitch = (voice.ttsPitch + emotionPitch).coerceIn(0.65f, 1.5f)
        val finalRate = (settings.speechSpeed * voice.ttsRateMultiplier + emotionRate).coerceIn(0.55f, 1.8f)

        engine.setPitch(finalPitch)
        engine.setSpeechRate(finalRate)

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, (settings.voiceVolume.coerceIn(0, 100) / 100f))
        }
        _isSpeaking.value = true
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "asma_${System.currentTimeMillis()}")
    }

    /**
     * Immediate interruption ("Tokna"): halts TTS and ElevenLabs audio at once.
     */
    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (_: Exception) {
        }
        _isSpeaking.value = false
    }

    /**
     * Starts real SpeechRecognizer listening. Automatically interrupts speech if Asma is speaking.
     */
    fun startListening(
        languageCode: String,
        interruptSpeaking: Boolean = true,
        onResult: (String) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        if (interruptSpeaking) stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition service is not available on this device.")
            return
        }
        onFinalTranscript = onResult
        onSpeechError = onError

        scope.launch(Dispatchers.Main) {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _isListening.value = true
                            _partialTranscript.value = ""
                        }

                        override fun onBeginningOfSpeech() {
                            if (_isSpeaking.value) stopSpeaking()
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) = Unit

                        override fun onEndOfSpeech() {
                            _isListening.value = false
                            _rmsLevel.value = 0f
                        }

                        override fun onError(error: Int) {
                            _isListening.value = false
                            _rmsLevel.value = 0f
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error"
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission needed"
                                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network needed for speech model (enable offline speech in phone settings)"
                                SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that clearly"
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out"
                                else -> "Voice listener stopped"
                            }
                            onSpeechError?.invoke(msg)
                        }

                        override fun onResults(results: Bundle?) {
                            _isListening.value = false
                            _rmsLevel.value = 0f
                            val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val text = list?.firstOrNull()?.trim().orEmpty()
                            _partialTranscript.value = text
                            if (text.isNotBlank()) onFinalTranscript?.invoke(text)
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val list = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            _partialTranscript.value = list?.firstOrNull()?.trim().orEmpty()
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) = Unit
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
                speechRecognizer?.startListening(intent)
                _isListening.value = true
            } catch (e: Exception) {
                _isListening.value = false
                onError(e.message ?: "Unable to start microphone")
            }
        }
    }

    fun stopListening() {
        scope.launch(Dispatchers.Main) {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (_: Exception) {
            }
            _isListening.value = false
            _rmsLevel.value = 0f
        }
    }

    fun release() {
        stopSpeaking()
        stopListening()
        try {
            tts?.shutdown()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
    }
}

/**
 * Lightweight on-device acoustic voiceprint profiler for Boss / Guard Mode.
 * Computes RMS energy, zero-crossing rate, peak ratio, and 3 band energies
 * from real AudioRecord PCM data across 2-3 enrollment samples.
 */
object OwnerVoiceVerifier {
    private const val SAMPLE_RATE = 16000
    private const val DURATION_MS = 2200

    @SuppressLint("MissingPermission")
    suspend fun recordVoiceSignature(): Result<FloatArray> = withContext(Dispatchers.IO) {
        try {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(SAMPLE_RATE / 4)

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                return@withContext Result.failure(IllegalStateException("Microphone unavailable"))
            }

            val totalSamples = (SAMPLE_RATE * DURATION_MS) / 1000
            val pcm = ShortArray(totalSamples)
            var offset = 0
            recorder.startRecording()
            while (offset < totalSamples) {
                val read = recorder.read(pcm, offset, (totalSamples - offset).coerceAtMost(minBuf))
                if (read > 0) offset += read else break
            }
            recorder.stop()
            recorder.release()

            Result.success(extractFeatures(pcm, offset.coerceAtLeast(1)))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun extractFeatures(pcm: ShortArray, count: Int): FloatArray {
        var sumSq = 0.0
        var zeroCross = 0
        var maxAbs = 0
        var lowDiff = 0.0
        var midDiff = 0.0
        var highDiff = 0.0

        for (i in 1 until count) {
            val cur = pcm[i].toInt()
            val prev = pcm[i - 1].toInt()
            sumSq += (cur * cur).toDouble()
            val a = abs(cur)
            if (a > maxAbs) maxAbs = a
            if ((cur >= 0 && prev < 0) || (cur < 0 && prev >= 0)) zeroCross++
            val d1 = abs(cur - prev).toDouble()
            if (i % 4 == 0) lowDiff += d1
            if (i % 2 == 0) midDiff += d1
            highDiff += d1
        }
        val rms = sqrt(sumSq / count).toFloat() / 32768f
        val zcr = zeroCross.toFloat() / count.toFloat()
        val crest = if (rms > 0.0001f) (maxAbs / 32768f) / rms else 0f
        val lowNorm = (lowDiff / count / 32768.0).toFloat()
        val midNorm = (midDiff / count / 32768.0).toFloat()
        val highNorm = (highDiff / count / 32768.0).toFloat()
        return floatArrayOf(rms * 10f, zcr * 5f, crest * 0.2f, lowNorm * 15f, midNorm * 10f, highNorm * 8f)
    }

    fun encode(features: FloatArray): String = features.joinToString(",") { String.format(Locale.US, "%.4f", it) }

    fun decode(encoded: String): FloatArray? {
        if (encoded.isBlank()) return null
        return try {
            encoded.split(",").map { it.trim().toFloat() }.toFloatArray().takeIf { it.size == 6 }
        } catch (_: Exception) {
            null
        }
    }

    fun mergeSignatures(existing: FloatArray?, sample: FloatArray, existingCount: Int): FloatArray {
        if (existing == null || existing.size != sample.size || existingCount <= 0) return sample
        return FloatArray(sample.size) { i ->
            (existing[i] * existingCount + sample[i]) / (existingCount + 1)
        }
    }

    fun similarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size) return 0f
        var dot = 0f
        var na = 0f
        var nb = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            na += a[i] * a[i]
            nb += b[i] * b[i]
        }
        val denom = sqrt(na * nb)
        return if (denom > 0.00001f) (dot / denom).coerceIn(0f, 1f) else 0f
    }
}
