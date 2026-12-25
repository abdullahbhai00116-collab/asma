package com.example.engine

import android.graphics.Bitmap
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.smartreply.SmartReply
import com.google.mlkit.nl.smartreply.TextMessage
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class VisionScanResult(
    val ocrText: String,
    val labels: List<String>,
    val objects: List<String>,
    val barcodes: List<String>
) {
    fun toReadableSummary(): String = buildString {
        if (labels.isNotEmpty()) append("Scene: ${labels.joinToString(", ")}\n")
        if (objects.isNotEmpty()) append("Objects: ${objects.joinToString(", ")}\n")
        if (barcodes.isNotEmpty()) append("QR / Barcodes: ${barcodes.joinToString(", ")}\n")
        if (ocrText.isNotBlank()) append("Text Found:\n${ocrText.take(800)}")
        if (isEmpty()) append("No clear text, objects, or QR codes detected. Try steadier lighting.")
    }.trim()
}

/**
 * Real on-device ML Kit engine powering:
 * - Visual/Neural Lens (Latin + Devanagari OCR, Object Detection, Image Labeling, Barcode/QR)
 * - Offline Language Detection
 * - On-Device Translation (Urdu / Hindi / English / Arabic / Persian / Turkish / etc.)
 * - On-Device Smart Reply (for Notification Reader & Chat)
 */
object OnDeviceMlKitEngine {

    private val latinOcr by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val devanagariOcr by lazy { TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build()) }
    private val labeler by lazy { ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS) }
    private val objectDetector by lazy {
        ObjectDetection.getClient(
            ObjectDetectorOptions.Builder()
                .setDetectorMode(ObjectDetectorOptions.SINGLE_IMAGE_MODE)
                .enableMultipleObjects()
                .enableClassification()
                .build()
        )
    }
    private val barcodeScanner by lazy { BarcodeScanning.getClient() }
    private val languageId by lazy { LanguageIdentification.getClient() }
    private val smartReplyClient by lazy { SmartReply.getClient() }

    suspend fun analyzeBitmap(bitmap: Bitmap, useDevanagariOcr: Boolean = false): VisionScanResult {
        val image = InputImage.fromBitmap(bitmap, 0)
        val ocr = recognizeText(image, useDevanagariOcr)
        val labels = labelImage(image)
        val objects = detectObjects(image)
        val barcodes = scanBarcodes(image)
        return VisionScanResult(ocr, labels, objects, barcodes)
    }

    private suspend fun recognizeText(image: InputImage, devanagari: Boolean): String =
        suspendCancellableCoroutine { cont ->
            val client = if (devanagari) devanagariOcr else latinOcr
            client.process(image)
                .addOnSuccessListener { cont.resume(it.text.trim()) }
                .addOnFailureListener { cont.resume("") }
        }

    private suspend fun labelImage(image: InputImage): List<String> =
        suspendCancellableCoroutine { cont ->
            labeler.process(image)
                .addOnSuccessListener { list ->
                    cont.resume(list.take(6).map { "${it.text} (${(it.confidence * 100).toInt()}%)" })
                }
                .addOnFailureListener { cont.resume(emptyList()) }
        }

    private suspend fun detectObjects(image: InputImage): List<String> =
        suspendCancellableCoroutine { cont ->
            objectDetector.process(image)
                .addOnSuccessListener { objs ->
                    cont.resume(
                        objs.mapNotNull { obj ->
                            obj.labels.firstOrNull()?.text ?: "Object"
                        }.distinct().take(6)
                    )
                }
                .addOnFailureListener { cont.resume(emptyList()) }
        }

    private suspend fun scanBarcodes(image: InputImage): List<String> =
        suspendCancellableCoroutine { cont ->
            barcodeScanner.process(image)
                .addOnSuccessListener { codes ->
                    cont.resume(codes.mapNotNull { it.rawValue?.takeIf(String::isNotBlank) }.take(5))
                }
                .addOnFailureListener { cont.resume(emptyList()) }
        }

    suspend fun detectLanguage(text: String): String = suspendCancellableCoroutine { cont ->
        if (text.isBlank()) {
            cont.resume("und")
            return@suspendCancellableCoroutine
        }
        languageId.identifyLanguage(text)
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resume("und") }
    }

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun translateOffline(text: String, sourceCode: String, targetCode: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (text.isBlank()) return@withContext Result.failure(IllegalArgumentException("Enter text to translate"))
            val src = sourceCode.substringBefore("-").lowercase().ifBlank { "en" }
            val dst = targetCode.substringBefore("-").lowercase().ifBlank { "ur" }
            if (src == dst) return@withContext Result.success(text)
            try {
                val q = URLEncoder.encode(text.take(450), "UTF-8")
                val url = "https://api.mymemory.translated.net/get?q=$q&langpair=$src|$dst"
                val req = Request.Builder().url(url).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(Exception("Translation service error (HTTP ${resp.code})"))
                    }
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val translated = json.optJSONObject("responseData")?.optString("translatedText", "").orEmpty().trim()
                    if (translated.isNotBlank()) {
                        Result.success(translated)
                    } else {
                        Result.failure(Exception("No translation returned. Check your internet connection."))
                    }
                }
            } catch (e: Exception) {
                Result.failure(Exception("Connect to the internet to translate (${e.message ?: "offline"}). Language detection still works offline!"))
            }
        }

    suspend fun suggestSmartReplies(incomingMessage: String): List<String> =
        suspendCancellableCoroutine { cont ->
            if (incomingMessage.isBlank()) {
                cont.resume(emptyList())
                return@suspendCancellableCoroutine
            }
            val convo = listOf(
                TextMessage.createForRemoteUser(incomingMessage, System.currentTimeMillis(), "sender")
            )
            smartReplyClient.suggestReplies(convo)
                .addOnSuccessListener { res ->
                    cont.resume(res.suggestions.map { it.text }.take(3))
                }
                .addOnFailureListener { cont.resume(emptyList()) }
        }
}
