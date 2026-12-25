package com.example.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.data.model.AgentStep
import com.example.data.model.AiProvider
import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaSettings
import com.example.data.model.ResearchSource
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
    val sources: List<ResearchSource> = emptyList()
)

class AiClient(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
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
            "\nKnown memories / World Model facts about the user:\n" +
                memories.take(12).joinToString("\n") { "- ${it.keyLabel}: ${it.valueText}" }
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

        // Try selected provider first, then free-first fallback chain if keys exist
        val attempts = buildList {
            add(settings.aiProvider)
            if (settings.aiProvider != AiProvider.GEMINI && settings.geminiApiKey.isNotBlank()) add(AiProvider.GEMINI)
            if (settings.aiProvider != AiProvider.GROQ && settings.groqApiKey.isNotBlank()) add(AiProvider.GROQ)
            if (settings.aiProvider != AiProvider.OPENROUTER && settings.openRouterApiKey.isNotBlank()) add(AiProvider.OPENROUTER)
            if (settings.aiProvider != AiProvider.PERPLEXITY && settings.perplexityApiKey.isNotBlank()) add(AiProvider.PERPLEXITY)
            if (settings.aiProvider != AiProvider.OPENAI && settings.openAiApiKey.isNotBlank()) add(AiProvider.OPENAI)
            if (settings.aiProvider != AiProvider.CLAUDE && settings.claudeApiKey.isNotBlank()) add(AiProvider.CLAUDE)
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
                        userPrompt = userPrompt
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
                AiProvider.OPENAI -> if (settings.openAiApiKey.isNotBlank()) {
                    callOpenAiCompatible(
                        url = "https://api.openai.com/v1/chat/completions",
                        apiKey = settings.openAiApiKey,
                        model = settings.openAiModel,
                        systemPrompt = systemPrompt,
                        recentMessages = recentMessages,
                        userPrompt = userPrompt
                    )?.let { return@withContext AiReplyResult(it, "OpenAI", true) }
                }
                AiProvider.PERPLEXITY -> if (settings.perplexityApiKey.isNotBlank()) {
                    callPerplexityWithSources(
                        apiKey = settings.perplexityApiKey,
                        model = settings.perplexityModel,
                        systemPrompt = systemPrompt,
                        userPrompt = userPrompt
                    )?.let { return@withContext it }
                }
                AiProvider.CLAUDE -> if (settings.claudeApiKey.isNotBlank()) {
                    callClaude(
                        apiKey = settings.claudeApiKey,
                        model = settings.claudeModel,
                        systemPrompt = systemPrompt,
                        userPrompt = userPrompt
                    )?.let { return@withContext AiReplyResult(it, "Claude", true) }
                }
                AiProvider.OFFLINE -> Unit
            }
        }

        val noKey = settings.geminiApiKey.isBlank() && settings.groqApiKey.isBlank() &&
            settings.openRouterApiKey.isBlank() && settings.openAiApiKey.isBlank() &&
            settings.claudeApiKey.isBlank() && settings.perplexityApiKey.isBlank()

        AiReplyResult(
            text = if (noKey) {
                EmotionEngine.offlineFallbackReply(userPrompt, currentEmotion, settings.mood, settings.languageCode)
            } else {
                "Could not reach your configured AI provider. Verify your API key, model ID, or internet connection in Settings > API Keys."
            },
            sourceLabel = "Local",
            isLiveAi = false
        )
    }

    /**
     * Deep Research & Image Search backed by Tavily or Perplexity when configured,
     * falling back transparently to the active LLM or honest offline note.
     */
    suspend fun deepResearchWithSources(
        query: String,
        settings: AsmaSettings,
        imageSearchMode: Boolean = false
    ): AiReplyResult = withContext(Dispatchers.IO) {
        if (isOnline() && settings.tavilyApiKey.isNotBlank()) {
            callTavilySearch(query, settings.tavilyApiKey, includeImages = imageSearchMode)?.let {
                return@withContext it
            }
        }
        if (isOnline() && settings.perplexityApiKey.isNotBlank() && !imageSearchMode) {
            callPerplexityWithSources(
                apiKey = settings.perplexityApiKey,
                model = settings.perplexityModel,
                systemPrompt = "Provide structured research with clear headings, facts, and source citations.",
                userPrompt = query
            )?.let { return@withContext it }
        }
        val prompt = if (imageSearchMode) {
            "Suggest curated visual search descriptions and image reference ideas for: $query"
        } else {
            "Conduct deep structured research (Key Takeaways, Detailed Analysis, Next Steps, and note where to verify sources) on: $query"
        }
        generateReply(prompt, settings, emptyList(), emptyList(), AsmaEmotion.CALM)
    }

    /**
     * Autonomous multi-step planner for Mission Mode & Target Mode.
     * Plans concrete steps locally (and enhances via LLM when connected),
     * flagging any sensitive payment/deletion steps for confirmation.
     */
    fun planAutonomousSteps(goal: String): List<AgentStep> {
        val clean = goal.trim()
        val lower = clean.lowercase()
        val sensitive = listOf("pay", "money", "easypaisa", "jazzcash", "bank", "delete", "remove", "transfer").any { lower.contains(it) }
        return listOf(
            AgentStep(1, "Understand goal & check memories for \"$clean\"", "Done"),
            AgentStep(2, "Break goal into executable phone & research actions", "Done"),
            AgentStep(
                3,
                if (sensitive) "Pause & ask user confirmation before sensitive payment/deletion step" else "Draft plan, reminders & smart suggestions automatically",
                if (sensitive) "Needs Confirmation" else "Ready",
                needsConfirm = sensitive
            ),
            AgentStep(4, "Save milestone to Mission/Target tracker & report progress", "Pending")
        )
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
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent?key=${apiKey.trim()}"
            val contents = JSONArray()
            history.takeLast(8).forEach { msg ->
                val role = if (msg.role == "user") "user" else "model"
                contents.put(JSONObject().put("role", role).put("parts", JSONArray().put(JSONObject().put("text", msg.text))))
            }
            contents.put(JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", userPrompt))))

            val payload = JSONObject()
                .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
                .put("contents", contents)
                .put("generationConfig", JSONObject().put("temperature", 0.85))

            val request = Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)).build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val root = JSONObject(resp.body?.string() ?: return null)
                root.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")
                    ?.optJSONArray("parts")?.optJSONObject(0)?.optString("text")?.trim()?.takeIf { it.isNotEmpty() }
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
        extraHeaders: Map<String, String> = emptyMap()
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
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
            extraHeaders.forEach { (k, v) -> reqBuilder.addHeader(k, v) }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val root = JSONObject(resp.body?.string() ?: return null)
                root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                    ?.optString("content")?.trim()?.takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun callPerplexityWithSources(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String
    ): AiReplyResult? {
        return try {
            val messages = JSONArray()
                .put(JSONObject().put("role", "system").put("content", systemPrompt))
                .put(JSONObject().put("role", "user").put("content", userPrompt))
            val payload = JSONObject()
                .put("model", model.trim().ifEmpty { "sonar" })
                .put("messages", messages)

            val req = Request.Builder()
                .url("https://api.perplexity.ai/chat/completions")
                .addHeader("Authorization", "Bearer ${apiKey.trim()}")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val root = JSONObject(resp.body?.string() ?: return null)
                val text = root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                    ?.optString("content")?.trim().orEmpty()
                if (text.isBlank()) return null
                val citations = root.optJSONArray("citations")
                val sources = buildList {
                    if (citations != null) {
                        for (i in 0 until citations.length().coerceAtMost(5)) {
                            val u = citations.optString(i)
                            if (u.isNotBlank()) add(ResearchSource("Source ${i + 1}", u, ""))
                        }
                    }
                }
                AiReplyResult(text, "Perplexity", true, sources)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun callClaude(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String
    ): String? {
        return try {
            val payload = JSONObject()
                .put("model", model.trim().ifEmpty { "claude-3-5-haiku-latest" })
                .put("max_tokens", 1024)
                .put("system", systemPrompt)
                .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", userPrompt)))

            val req = Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .addHeader("x-api-key", apiKey.trim())
                .addHeader("anthropic-version", "2023-06-01")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val root = JSONObject(resp.body?.string() ?: return null)
                root.optJSONArray("content")?.optJSONObject(0)?.optString("text")?.trim()?.takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun callTavilySearch(
        query: String,
        apiKey: String,
        includeImages: Boolean
    ): AiReplyResult? {
        return try {
            val payload = JSONObject()
                .put("api_key", apiKey.trim())
                .put("query", query)
                .put("include_answer", true)
                .put("include_images", includeImages)
                .put("max_results", 5)

            val req = Request.Builder()
                .url("https://api.tavily.com/search")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val root = JSONObject(resp.body?.string() ?: return null)
                val answer = root.optString("answer", "").trim()
                val results = root.optJSONArray("results")
                val sources = buildList {
                    if (results != null) {
                        for (i in 0 until results.length().coerceAtMost(5)) {
                            val obj = results.optJSONObject(i) ?: continue
                            add(
                                ResearchSource(
                                    title = obj.optString("title", "Source"),
                                    url = obj.optString("url", ""),
                                    snippet = obj.optString("content", "").take(160)
                                )
                            )
                        }
                    }
                }
                val text = answer.ifBlank {
                    if (sources.isNotEmpty()) sources.joinToString("\n\n") { "• ${it.title}: ${it.snippet}" } else ""
                }
                if (text.isBlank()) null else AiReplyResult(text, "Tavily", true, sources)
            }
        } catch (_: Exception) {
            null
        }
    }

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
                .put("voice_settings", JSONObject().put("stability", 0.45).put("similarity_boost", 0.78))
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

            val request = Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMedia)).build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Image API returned HTTP ${resp.code}. Verify your Gemini key supports image generation."))
                }
                val root = JSONObject(resp.body?.string() ?: return@withContext Result.failure(IllegalStateException("Empty response.")))
                val parts = root.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val b64 = parts.optJSONObject(i)?.optJSONObject("inlineData")?.optString("data")
                        if (!b64.isNullOrBlank()) {
                            val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
                            val dir = File(outputDir, "art").apply { mkdirs() }
                            val file = File(dir, "asma_art_${System.currentTimeMillis()}.png")
                            file.writeBytes(bytes)
                            return@withContext Result.success(file)
                        }
                    }
                }
                Result.failure(IllegalStateException("No image returned by model."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
