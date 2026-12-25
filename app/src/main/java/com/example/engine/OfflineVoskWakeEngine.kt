package com.example.engine

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * REAL on-device offline speech recognition & wake word engine backed by Vosk (libvosk.so).
 * To keep the APK strictly between 50 and 60 MB with real capabilities only, the optional
 * ~40 MB official AlphaCephei model (vosk-model-small-en-us-0.15) is downloaded on-demand
 * into private app storage (filesDir/vosk-en) with live progress and zip-slip protection.
 */
class OfflineVoskWakeEngine(private val context: Context) : RecognitionListener {

    private var model: Model? = null
    private var speechService: SpeechService? = null
    private var targetWakeWord: String = "hey asma"
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val modelDir: File
        get() = File(context.filesDir, "vosk-en")

    private val _isModelReady = MutableStateFlow(false)
    val isModelReady: StateFlow<Boolean> = _isModelReady.asStateFlow()

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _statusText = MutableStateFlow(
        if (isModelInstalled()) "Offline Vosk model downloaded & ready"
        else "Tap Download Offline Model (~40 MB) or use instant Android voice"
    )
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _lastTranscript = MutableStateFlow("")
    val lastTranscript: StateFlow<String> = _lastTranscript.asStateFlow()

    private var onWakeDetected: (() -> Unit)? = null
    private var onOfflineTranscript: ((String) -> Unit)? = null

    fun setWakeWord(word: String) {
        targetWakeWord = word.trim().lowercase(Locale.ROOT).ifEmpty { "hey asma" }
    }

    fun isModelInstalled(): Boolean {
        val dir = modelDir
        return dir.exists() && File(dir, "am/final.mdl").exists()
    }

    /**
     * Loads the already-downloaded Vosk model lazily so app cold-start stays INSTANT.
     */
    fun ensureModelLoaded(onReady: (() -> Unit)? = null) {
        if (model != null) {
            _isModelReady.value = true
            onReady?.invoke()
            return
        }
        if (!isModelInstalled()) {
            _isModelReady.value = false
            _statusText.value = "Offline model not downloaded yet (~40 MB). Tap Download in Wake Word settings."
            return
        }
        _statusText.value = "Loading on-device Vosk model..."
        ioScope.launch {
            try {
                val loaded = Model(modelDir.absolutePath)
                model = loaded
                _isModelReady.value = true
                _statusText.value = "Offline Vosk engine ready (no internet needed)"
                onReady?.invoke()
            } catch (e: Exception) {
                _isModelReady.value = false
                _statusText.value = "Offline model load failed: ${e.message}"
            }
        }
    }

    /**
     * Downloads and extracts the official open-source Vosk small English model into app private storage.
     */
    fun downloadModel(onComplete: ((Boolean) -> Unit)? = null) {
        if (_isDownloading.value) return
        if (isModelInstalled()) {
            ensureModelLoaded { onComplete?.invoke(true) }
            return
        }
        _isDownloading.value = true
        _statusText.value = "Downloading offline Vosk model (0%)..."
        ioScope.launch {
            val zipFile = File(context.cacheDir, "vosk_small_en.zip")
            try {
                val client = OkHttpClient.Builder()
                    .connectTimeout(20, TimeUnit.SECONDS)
                    .readTimeout(90, TimeUnit.SECONDS)
                    .build()
                val req = Request.Builder().url(OFFICIAL_MODEL_URL).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("HTTP ${resp.code}")
                    }
                    val body = resp.body ?: throw IOException("Empty response")
                    val total = body.contentLength()
                    var downloaded = 0L
                    var lastPct = -1
                    body.byteStream().use { input ->
                        FileOutputStream(zipFile).use { out ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                out.write(buf, 0, read)
                                downloaded += read
                                if (total > 0) {
                                    val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                                    if (pct != lastPct && (pct % 5 == 0 || pct == 100)) {
                                        lastPct = pct
                                        _statusText.value = "Downloading offline Vosk model ($pct%)..."
                                    }
                                }
                            }
                        }
                    }
                }
                _statusText.value = "Unpacking offline Vosk model..."
                val destDir = modelDir
                destDir.deleteRecursively()
                destDir.mkdirs()
                val destCanonical = destDir.canonicalPath + File.separator

                ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        // Strip the top-level archive folder (e.g. vosk-model-small-en-us-0.15/...)
                        val stripped = entry.name.substringAfter("/", "")
                        if (stripped.isNotBlank()) {
                            val outFile = File(destDir, stripped)
                            if (!outFile.canonicalPath.startsWith(destCanonical)) {
                                throw SecurityException("Unsafe zip entry: ${entry.name}")
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    zis.copyTo(fos)
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                zipFile.delete()
                _isDownloading.value = false
                if (isModelInstalled()) {
                    ensureModelLoaded { onComplete?.invoke(true) }
                } else {
                    _statusText.value = "Download finished but model files were incomplete."
                    onComplete?.invoke(false)
                }
            } catch (e: Exception) {
                zipFile.delete()
                _isDownloading.value = false
                _isModelReady.value = false
                _statusText.value = "Download failed: ${e.message ?: "Check internet connection"}"
                onComplete?.invoke(false)
            }
        }
    }

    fun startWakeListening(wakeWord: String, onWake: () -> Unit) {
        setWakeWord(wakeWord)
        onWakeDetected = onWake
        onOfflineTranscript = null
        ensureModelLoaded {
            startRecognizerInternal()
        }
    }

    fun startOfflineDictation(onResult: (String) -> Unit) {
        onWakeDetected = null
        onOfflineTranscript = onResult
        ensureModelLoaded {
            startRecognizerInternal()
        }
    }

    private fun startRecognizerInternal() {
        val m = model ?: return
        stop()
        try {
            val recognizer = Recognizer(m, 16000.0f)
            speechService = SpeechService(recognizer, 16000.0f).apply {
                startListening(this@OfflineVoskWakeEngine)
            }
            _isListening.value = true
            _statusText.value = "Listening offline for \"$targetWakeWord\""
        } catch (e: IOException) {
            _isListening.value = false
            _statusText.value = "Mic busy or unavailable: ${e.message}"
        } catch (e: Exception) {
            _isListening.value = false
            _statusText.value = "Cannot start offline mic: ${e.message}"
        }
    }

    fun stop() {
        try {
            speechService?.stop()
            speechService?.shutdown()
        } catch (_: Exception) {
        }
        speechService = null
        _isListening.value = false
    }

    override fun onPartialResult(hypothesis: String?) {
        val text = extractField(hypothesis, "partial")
        if (text.isNotBlank()) {
            _lastTranscript.value = text
            checkWake(text)
        }
    }

    override fun onResult(hypothesis: String?) {
        val text = extractField(hypothesis, "text")
        if (text.isNotBlank()) {
            _lastTranscript.value = text
            if (!checkWake(text)) {
                onOfflineTranscript?.invoke(text)
            }
        }
    }

    override fun onFinalResult(hypothesis: String?) {
        val text = extractField(hypothesis, "text")
        if (text.isNotBlank()) {
            _lastTranscript.value = text
            onOfflineTranscript?.invoke(text)
        }
    }

    override fun onError(exception: Exception?) {
        _isListening.value = false
        _statusText.value = exception?.message ?: "Offline listener stopped"
    }

    override fun onTimeout() {
        _isListening.value = false
    }

    private fun checkWake(text: String): Boolean {
        val wake = onWakeDetected ?: return false
        if (matchesWakeWord(text, targetWakeWord)) {
            _statusText.value = "Wake word detected offline!"
            wake()
            return true
        }
        return false
    }

    companion object {
        const val OFFICIAL_MODEL_URL =
            "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"

        fun matchesWakeWord(transcript: String, customWakeWord: String = "hey asma"): Boolean {
            val low = transcript.trim().lowercase(Locale.ROOT)
            if (low.isBlank()) return false
            val custom = customWakeWord.trim().lowercase(Locale.ROOT)
            val aliases = buildSet {
                if (custom.length >= 4) add(custom)
                add("hey asma")
                add("hi asma")
                add("hey asmaa")
                add("hi asmaa")
                add("hey osma")
                add("hi osma")
                add("hy asma")
                add("salam asma")
            }
            return aliases.any { low.contains(it) }
        }
    }

    private fun extractField(json: String?, key: String): String {
        if (json.isNullOrBlank()) return ""
        return try {
            JSONObject(json).optString(key, "").trim()
        } catch (_: Exception) {
            ""
        }
    }

    fun release() {
        stop()
        try {
            model?.close()
        } catch (_: Exception) {
        }
        model = null
    }
}
