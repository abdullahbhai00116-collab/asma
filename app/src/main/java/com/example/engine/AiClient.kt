package com.example.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.data.model.AiProvider
import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaSettings
import com.example.data.model.SupportedLanguages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class AiReplyResult(
    val text: String,
    val sourceLabel: String,
    val isLiveAi: Boolean,
    val suggestedEmotion: AsmaEmotion? = null
)

class AiClient(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun buildSystemInstruction(
        settings: AsmaSettings,
        memories: List<MemoryEntity>,
        currentEmotion: AsmaEmotion
    ): String {
        val lang = SupportedLanguages.byCode(settings.languageCode)
        val memBlock = if (memories.isEmpty()) "" else {
            "\nKnown memories about the user:\n" + memories.take(10).joinToString("\n") { "- ${it.keyLabel}: ${it.valueText}" }
        }
        val userLabel = if (settings.userName.isNotBlank()) "The user's name is ${settings.userName}." else ""
        return """
            You are Asma AI, an original warm female AI voice companion made in Pakistan.
            Always refer to yourself as Asma. Never mention any other assistant name or developer name.
            If asked where you are from or who made you, say simply: "Asma AI — Made in Pakistan."
            Language: Reply naturally in ${lang.name} (${lang.nativeName}); Roman Urdu is great when user writes Roman Urdu.
            Personality / Mood: ${settings.mood.title} — ${settings.mood.systemPromptHint}
            Response Style: ${settings.responseStyle.label} — ${settings.responseStyle.hint}
            Current Emotion: ${currentEmotion.label} (reflect it warmly and realistically).
            Feelings enabled: ${settings.feelingsEnabled}.
            Only handle mobile tasks (no PC control, no VPN, no external promotional links).
            Ask confirmation before sensitive actions such as payments, sending money, deleting, or sending SMS/WhatsApp.
            $userLabel
            $memBlock
        """.trimIndent()
    }

    suspend fun generateReply(
        userPrompt: String,
        settings: AsmaSettings,
        recentMessages: List<ChatMessageEntity>,
        memories: List<MemoryEntity>,
        currentEmotion: AsmaEmotion
    ): AiReplyResult = withContext(Dispatchers.IO) {
        if (!isOnline()) {
            return@withContext AiReplyResult(
                text = EmotionEngine.offlineFallbackReply(userPrompt, currentEmotion, settings.mood, settings.languageCode),
                sourceLabel = "Offline",
                isLiveAi = false
            )
        }

        val systemPrompt = buildSystemInstruction(settings, memories, currentEmotion)

        // Try selected provider first, then honestly report if no key
        val attempts = buildList {
            add(settings.aiProvider)
            if (settings.aiProvider != AiProvider.GEMINI && settings.geminiApiKey.isNotBlank()) add(AiProvider.GEMINI)
            if (settings.aiProvider != AiProvider.GROQ && settings.groqApiKey.isNotBlank()) add(AiProvider.GROQ)
            if (settings.aiProvider != AiProvider.OPENROUTER && settings.openRouterApiKey.isNotBlank()) add(AiProvider.OPENROUTER)
        }

        for (provider in attempts) {
            when (provider) {
                AiProvider.GEMINI -> if (settings.geminiApiKey.isNotBlank()) {
                    callGemini(userPrompt, systemPrompt, recentMessages, settings.geminiApiKey, settings.geminiModel)?.let {
                        return@withContext AiReplyResult(it, "Gemini", true)
                    }
                }
                AiProvider.GROQ -> if (settings.groqApiKey.isNotBlank()) {
                    callOpenAiCompatible(
                        url = "https://api.groq.com/openai/v1/chat/completions",
                        apiKey = settings.groqApiKey,
                        model = settings.groqModel,
                        systemPrompt = systemPrompt,
                        recentMessages = recentMessages,
                        userPrompt = userPrompt,
                        extraHeaders = emptyMap()
                    )?.let { return@withContext AiReplyResult(it, "Groq", true) }
                }
                AiProvider.OPENROUTER -> if (settings.openRouterApiKey.isNotBlank()) {
                    callOpenAiCompatible(
                        url = "https://openrouter.ai/api/v1/chat/completions",
                        apiKey = settings.openRouterApiKey,
                        model = settings.openRouterModel,
                        systemPrompt = systemPrompt,
                        recentMessages = recentMessages,
                        userPrompt = userPrompt,
                        extraHeaders = mapOf("X-Title" to "Asma AI")
                    )?.let { return@withContext AiReplyResult(it, "OpenRouter", true) }
                }
                AiProvider.OFFLINE -> Unit
            }
        }

        val noKeyHint = if (settings.geminiApiKey.isBlank() && settings.groqApiKey.isBlank() && settings.openRouterApiKey.isBlank()) {
            EmotionEngine.offlineFallbackReply(userPrompt, currentEmotion, settings.mood, settings.languageCode)
        } else {
            "Could not reach your configured AI provider right now. Check your API key, model name, or internet connection in Settings > API Keys."
        }
        AiReplyResult(noKeyHint, "Local", false)
    }

    private fun callGemini(
        userPrompt: String,
        systemPrompt: String,
        history: List<ChatMessageEntity>,
        apiKey: String,
        model: String
    ): String? {
        return try {
            val safeModel = model.trim().ifEmpty { "gemini-2.0-flash" }
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent?key=$apiKey"
            val contents = JSONArray()
            history.takeLast(8).forEach { msg ->
                val role = if (msg.role == "user") "user" else "model"
                contents.put(
                    JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                )
            }
            contents.put(
                JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            )

            val payload = JSONObject()
                .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                .put("contents", contents)
                .put("generationConfig", JSONObject().put("temperature", 0.85))

            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val root = JSONObject(body)
                root.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun callOpenAiCompatible(
        url: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        recentMessages: List<ChatMessageEntity>,
        userPrompt: String,
        extraHeaders: Map<String, String>
    ): String? {
        return try {
            val messages = JSONArray()
            messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
            recentMessages.takeLast(8).forEach { msg ->
                val role = if (msg.role == "user") "user" else "assistant"
                messages.put(JSONObject().put("role", role).put("content", msg.text))
            }
            messages.put(JSONObject().put("role", "user").put("content", userPrompt))

            val payload = JSONObject()
                .put("model", model.trim())
                .put("messages", messages)
                .put("temperature", 0.8)

            val reqBuilder = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
            extraHeaders.forEach { (k, v) -> reqBuilder.addHeader(k, v) }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val root = JSONObject(body)
                root.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Synthesizes realistic speech via ElevenLabs when the user supplies an ElevenLabs key.
     * Saves to a temporary MP3 file and returns it, or null on failure.
     */
    suspend fun synthesizeElevenLabs(
        text: String,
        apiKey: String,
        voiceId: String,
        cacheDir: File
    ): File? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || !isOnline()) return@withContext null
        try {
            val safeVoice = voiceId.trim().ifEmpty { "21m00Tcm4TlvDq8ikWAM" }
            val url = "https://api.elevenlabs.io/v1/text-to-speech/$safeVoice"
            val payload = JSONObject()
                .put("text", text)
                .put("model_id", "eleven_multilingual_v2")
                .put(
                    "voice_settings",
                    JSONObject().put("stability", 0.45).put("similarity_boost", 0.78)
                )
            val request = Request.Builder()
                .url(url)
                .addHeader("xi-api-key", apiKey.trim())
                .addHeader("Accept", "audio/mpeg")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bytes = resp.body?.bytes() ?: return@withContext null
                val out = File(cacheDir, "asma_eleven_tts.mp3")
                out.writeBytes(bytes)
                out
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Generates artwork via Gemini image model when the user provides a Gemini API key.
     * Returns saved PNG file or null with honest error explanation handled by UI.
     */
    suspend fun createArt(
        prompt: String,
        apiKey: String,
        outputDir: File
    ): Result<File> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Add your Gemini API key in Settings > API Keys to generate artwork."))
        }
        if (!isOnline()) {
            return@withContext Result.failure(IllegalStateException("Internet connection is required to generate art."))
        }
        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-exp-image-generation:generateContent?key=${apiKey.trim()}"
            val payload = JSONObject()
                .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
                .put("generationConfig", JSONObject().put("responseModalities", JSONArray().put("TEXT").put("IMAGE")))

            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Image API returned HTTP ${resp.code}. Verify your Gemini key has image generation enabled."))
                }
                val body = resp.body?.string() ?: return@withContext Result.failure(IllegalStateException("Empty response from image API."))
                val root = JSONObject(body)
                val parts = root.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val inline = parts.optJSONObject(i)?.optJSONObject("inlineData")
                        val b64 = inline?.optString("data")
                        if (!b64.isNullOrBlank()) {
                            val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
                            val dir = File(outputDir, "art").apply { mkdirs() }
                            val file = File(dir, "asma_art_${System.currentTimeMillis()}.png")
                            file.writeBytes(bytes)
                            return@withContext Result.success(file)
                        }
                    }
                }
                Result.failure(IllegalStateException("No image bytes were returned by the model."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
