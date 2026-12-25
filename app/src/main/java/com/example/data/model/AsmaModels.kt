package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.*

/**
 * 10 original Pakistani-dress looks for Asma AI (exact Google Drive photos).
 * Default is BLUE_RED (Look 01).
 */
enum class AsmaLook(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val imageRes: Int,
    val auraColor: Color,
    val baseTiltDeg: Float
) {
    BLUE_RED("blue_red", "Blue Red", "Blue kurta, red dupatta", R.drawable.img_asma_blue_red, Color(0xFF4F7CFF), 0f),
    GREY_FLOWERS("grey_flowers", "Grey Flowers", "Grey shalwar kameez & flower clips", R.drawable.img_asma_grey_flowers, Color(0xFFB4A3D8), -1.2f),
    EMERALD_GREEN("emerald_green", "Emerald Green", "Emerald embroidered suit", R.drawable.img_asma_emerald_green, Color(0xFF28C78C), 1.1f),
    PINK_LEHENGA("pink_lehenga", "Pink Lehenga", "Blush rose gota lehenga", R.drawable.img_asma_pink_lehenga, Color(0xFFFF7EB6), -0.9f),
    WHITE_GOLD("white_gold", "White Gold", "Ivory & antique gold", R.drawable.img_asma_white_gold, Color(0xFFF3D59B), 0.8f),
    MUSTARD("mustard", "Mustard", "Mustard mirrorwork kurta", R.drawable.img_asma_mustard, Color(0xFFFFB733), -1.1f),
    PURPLE("purple", "Purple", "Amethyst zari suit", R.drawable.img_asma_purple, Color(0xFFA86BFF), 1.0f),
    MAROON("maroon", "Maroon", "Velvet maroon zardozi", R.drawable.img_asma_maroon, Color(0xFFD64564), -0.8f),
    TEAL("teal", "Teal", "Peacock teal kurta", R.drawable.img_asma_teal, Color(0xFF2AC9C9), 1.2f),
    BLACK_GOLD("black_gold", "Black Gold", "Jet black & gold net", R.drawable.img_asma_black_gold, Color(0xFFE8C87A), -0.7f);

    companion object {
        val DEFAULT = BLUE_RED
        fun fromId(id: String?): AsmaLook = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * Exact LIA AI voice list & order. Default: KORE (Firm).
 */
enum class AsmaVoice(
    val id: String,
    val displayName: String,
    val tone: String,
    val ttsPitch: Float,
    val ttsRateMultiplier: Float,
    val sampleLine: String
) {
    AOEDE("aoede", "Aoede", "Breezy", 1.12f, 1.04f, "Assalam-o-Alaikum, I am Asma in a breezy, soft voice."),
    KORE("kore", "Kore", "Firm", 1.02f, 0.98f, "Assalam-o-Alaikum, I am Asma. Ready whenever you call me."),
    ZEPHYR("zephyr", "Zephyr", "Bright", 1.16f, 1.06f, "Hey! I am Asma, bright and cheerful for your day."),
    LEDA("leda", "Leda", "Youthful", 1.20f, 1.05f, "Salam! This is Asma's youthful and playful voice."),
    CALLIRHOE("callirhoe", "Callirhoe", "Easy-going", 1.05f, 0.95f, "Hi there, relax. I am Asma, here to keep you company."),
    AUTONOE("autonoe", "Autonoe", "Bright", 1.14f, 1.02f, "Good to hear you! Let's get things done together."),
    DESPINA("despina", "Despina", "Smooth", 0.98f, 0.94f, "Soft, calm, and smooth. I am listening carefully."),
    ERINOME("erinome", "Erinome", "Clear", 1.06f, 1.00f, "Clear and natural. Tell me what you need right now.");

    val label: String get() = if (displayName == "Erinome") displayName else "$displayName - $tone"

    companion object {
        val DEFAULT = KORE
        fun fromId(id: String?): AsmaVoice = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * 9 personalities / moods. Default: GF_MODE.
 */
enum class AsmaMood(
    val id: String,
    val title: String,
    val subtitle: String,
    val systemPromptHint: String,
    val badgeColor: Color
) {
    NORMAL("normal", "Normal", "Balanced & helpful", "Be natural, warm, concise, and helpful.", EmotionCalm),
    GF_MODE("gf_mode", "GF Mode", "Soft, caring, emotional", "Be deeply affectionate, soft, caring, expressive, and emotionally present like a close companion. Use warm Urdu/English phrases gently.", EmotionLove),
    TEACHER("teacher", "Teacher", "Explains step by step", "Explain every concept clearly step by step with simple examples and encouragement.", EmotionProud),
    JARVIS("jarvis", "Jarvis", "Mobile controller style", "Respond crisp, intelligent, and action-focused like a high-tech mobile assistant. Mobile only, never PC control.", EmotionCalm),
    FRIENDLY("friendly", "Friendly", "Warm best-friend vibe", "Sound cheerful, supportive, and approachable like a loyal best friend.", EmotionHappy),
    FUNNY("funny", "Funny", "Witty & playful humor", "Keep responses lighthearted, witty, and playful without being rude.", EmotionExcited),
    PROFESSIONAL("professional", "Professional", "Sharp & executive", "Be polite, crisp, structured, and executive in tone.", EmotionSerious),
    DEVELOPER("developer", "Developer", "Coding & tech expert", "Think logically, provide structured technical answers, clean steps, and code tips.", RoyalViolet),
    NAUTANKI("nautanki", "Nautanki", "Dramatic & expressive", "Be delightfully dramatic, expressive, teasing, and filmi in a fun way.", EmotionTeasing);

    companion object {
        val DEFAULT = GF_MODE
        fun fromId(id: String?): AsmaMood = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * All 24 rich emotions / feelings supported by Asma AI.
 */
enum class AsmaEmotion(
    val id: String,
    val label: String,
    val glowColor: Color,
    val pitchDelta: Float,
    val rateDelta: Float
) {
    HAPPY("happy", "Happy", EmotionHappy, 0.08f, 0.04f),
    LAUGHTER("laughter", "Laughing", EmotionHappy, 0.14f, 0.08f),
    ANGER("anger", "Angry", EmotionAngry, -0.06f, 0.10f),
    ANNOYANCE("annoyance", "Annoyed", EmotionAngry, -0.04f, 0.04f),
    CRYING("crying", "Crying", EmotionSad, -0.08f, -0.10f),
    SADNESS("sadness", "Sad", EmotionSad, -0.10f, -0.12f),
    LOVE("love", "Loving", EmotionLove, 0.04f, -0.06f),
    CARING("caring", "Caring", EmotionLove, 0.02f, -0.05f),
    SURPRISE("surprise", "Surprised", EmotionExcited, 0.16f, 0.08f),
    SHYNESS("shyness", "Shy", EmotionShy, 0.09f, -0.08f),
    FEAR("fear", "Worried", EmotionFear, 0.10f, 0.07f),
    JEALOUSY("jealousy", "Jealous", EmotionTeasing, -0.03f, 0.05f),
    PERSUADED("persuaded", "Softened", EmotionShy, 0.05f, -0.04f),
    LULLABY("lullaby", "Sleepy / Lullaby", EmotionCalm, -0.06f, -0.18f),
    EXCITEMENT("excitement", "Excited", EmotionExcited, 0.12f, 0.10f),
    BOREDOM("boredom", "Bored", EmotionSerious, -0.08f, -0.08f),
    MISSING_YOU("missing_you", "Missing You", EmotionLove, -0.02f, -0.08f),
    PRIDE("pride", "Proud", EmotionProud, 0.06f, -0.02f),
    GRATITUDE("gratitude", "Grateful", EmotionHappy, 0.05f, -0.04f),
    SORRY("sorry", "Sorry", EmotionSad, -0.05f, -0.07f),
    TEASING("teasing", "Teasing", EmotionTeasing, 0.10f, 0.04f),
    SERIOUSNESS("seriousness", "Serious", EmotionSerious, -0.07f, -0.04f),
    CALM("calm", "Calm", EmotionCalm, 0.0f, -0.04f),
    CLOSENESS("closeness", "Close", EmotionLove, 0.02f, -0.08f);

    companion object {
        fun fromId(id: String?): AsmaEmotion = entries.firstOrNull { it.id == id } ?: CALM
    }
}

enum class OrbStyle(val id: String, val label: String, val subtitle: String) {
    CLASSIC("classic", "Classic", "Soft peach-pink pearl orb"),
    ENERGY("energy", "Energy", "Radiant living aurora plasma"),
    NEON("neon", "Neon", "Electric violet-cyan cyber halo");

    companion object {
        val DEFAULT = CLASSIC
        fun fromId(id: String?): OrbStyle = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

enum class AsmaAssistantState {
    IDLE, LISTENING, THINKING, SPEAKING, GUARDED
}

enum class ResponseStyle(val id: String, val label: String, val hint: String) {
    SHORT("short", "Short", "Keep replies brief in 1-2 sentences."),
    BALANCED("balanced", "Balanced", "Reply naturally in 2-4 crisp sentences."),
    DETAILED("detailed", "Detailed", "Give thorough, rich explanations.");

    companion object {
        val DEFAULT = BALANCED
        fun fromId(id: String?): ResponseStyle = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * Multi-provider connectors ordered FREE MODELS FIRST.
 */
enum class AiProvider(
    val id: String,
    val label: String,
    val subtitle: String,
    val defaultModel: String,
    val isFreeTierFirst: Boolean
) {
    GEMINI("gemini", "Gemini (Free)", "Recommended free key • Live-style replies", "gemini-2.0-flash", true),
    GROQ("groq", "Groq (Free)", "Ultra-fast free Llama/Mixtral models", "llama-3.3-70b-versatile", true),
    OPENROUTER("openrouter", "OpenRouter (Free)", "Free community models (:free)", "meta-llama/llama-3.3-70b-instruct:free", true),
    PERPLEXITY("perplexity", "Perplexity (Sonar)", "Live web research with citations", "sonar", false),
    OPENAI("openai", "OpenAI (GPT)", "GPT-4o / GPT-4o-mini connector", "gpt-4o-mini", false),
    CLAUDE("claude", "Claude (Anthropic)", "Claude 3.5 / 3.7 Sonnet connector", "claude-3-5-haiku-latest", false),
    OFFLINE("offline", "Offline On-Device AI", "Vosk speech + ML Kit vision + local feelings", "on-device-vosk-mlkit", false);

    companion object {
        fun fromId(id: String?): AiProvider = entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

data class LanguageOption(val code: String, val name: String, val nativeName: String)

object SupportedLanguages {
    val ALL = listOf(
        LanguageOption("ur-PK", "Urdu", "اردو"),
        LanguageOption("en-US", "English", "English"),
        LanguageOption("hi-IN", "Hindi", "हिन्दी"),
        LanguageOption("pa-PK", "Punjabi", "پنجابی"),
        LanguageOption("ar-SA", "Arabic", "العربية"),
        LanguageOption("fa-IR", "Persian", "فارسی"),
        LanguageOption("tr-TR", "Turkish", "Türkçe"),
        LanguageOption("bn-BD", "Bengali", "বাংলা"),
        LanguageOption("ps-AF", "Pashto", "پښتو"),
        LanguageOption("sd-PK", "Sindhi", "سنڌي"),
        LanguageOption("fr-FR", "French", "Français"),
        LanguageOption("es-ES", "Spanish", "Español"),
        LanguageOption("de-DE", "German", "Deutsch"),
        LanguageOption("zh-CN", "Chinese", "中文"),
        LanguageOption("ja-JP", "Japanese", "日本語"),
        LanguageOption("ko-KR", "Korean", "한국어"),
        LanguageOption("ru-RU", "Russian", "Русский"),
        LanguageOption("it-IT", "Italian", "Italiano"),
        LanguageOption("pt-BR", "Portuguese", "Português"),
        LanguageOption("id-ID", "Indonesian", "Bahasa Indonesia"),
        LanguageOption("ms-MY", "Malay", "Bahasa Melayu"),
        LanguageOption("th-TH", "Thai", "ไทย"),
        LanguageOption("vi-VN", "Vietnamese", "Tiếng Việt"),
        LanguageOption("nl-NL", "Dutch", "Nederlands"),
        LanguageOption("pl-PL", "Polish", "Polski"),
        LanguageOption("uk-UA", "Ukrainian", "Українська"),
        LanguageOption("el-GR", "Greek", "Ελληνικά"),
        LanguageOption("sv-SE", "Swedish", "Svenska"),
        LanguageOption("ta-IN", "Tamil", "தமிழ்"),
        LanguageOption("te-IN", "Telugu", "తెలుగు")
    )

    fun byCode(code: String): LanguageOption = ALL.firstOrNull { it.code == code } ?: ALL.first()
}

data class AsmaSettings(
    val assistantName: String = "Asma AI",
    val userName: String = "",
    val mood: AsmaMood = AsmaMood.DEFAULT,
    val languageCode: String = "ur-PK",
    val responseStyle: ResponseStyle = ResponseStyle.DEFAULT,
    val voice: AsmaVoice = AsmaVoice.DEFAULT,
    val voiceModelDisplay: String = "Gemini Live",
    val elevenLabsEnabled: Boolean = false,
    val elevenLabsVoiceId: String = "21m00Tcm4TlvDq8ikWAM",
    val speechSpeed: Float = 0.85f,
    val voiceVolume: Int = 65,
    val feelingsEnabled: Boolean = true,
    val look: AsmaLook = AsmaLook.DEFAULT,
    val orbStyle: OrbStyle = OrbStyle.DEFAULT,
    val orbGlowIntensity: Float = 0.85f,
    val edgeGlowEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showAvatarOnHome: Boolean = true,
    val offlineWakeWordEnabled: Boolean = true,
    val wakeWord: String = "Hey Asma",
    val wakeWordEnabled: Boolean = true,
    val guardModeActive: Boolean = false,
    val onlyMyVoiceSessionEnabled: Boolean = false,
    val touchGuardEnabled: Boolean = false,
    val ownerVoiceSamples: Int = 0,
    val ownerVoiceFingerprint: String = "",
    val floatingOverlayUseLook: Boolean = false,
    val floatingOrbSizeDp: Int = 64,
    val floatingAuraBorderEnabled: Boolean = true,
    val floatingVisualizerEnabled: Boolean = true,
    val floatingRgbEdgeGlowEnabled: Boolean = true,
    val sosContactName: String = "",
    val sosContactPhone: String = "",
    val callScreeningEnabled: Boolean = false,
    val callAutoSummaryEnabled: Boolean = true,
    val notificationReadEnabled: Boolean = false,
    val aiProvider: AiProvider = AiProvider.GEMINI,
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-2.0-flash",
    val groqApiKey: String = "",
    val groqModel: String = "llama-3.3-70b-versatile",
    val openRouterApiKey: String = "",
    val openRouterModel: String = "meta-llama/llama-3.3-70b-instruct:free",
    val openAiApiKey: String = "",
    val openAiModel: String = "gpt-4o-mini",
    val claudeApiKey: String = "",
    val claudeModel: String = "claude-3-5-haiku-latest",
    val perplexityApiKey: String = "",
    val perplexityModel: String = "sonar",
    val tavilyApiKey: String = "",
    val elevenLabsApiKey: String = "",
    val onboardingCompleted: Boolean = false,
    val interruptionEnabled: Boolean = true,
    val dailyInsightDate: String = "",
    val dailyInsightText: String = "",
    val missionModeEnabled: Boolean = true,
    val targetModeEnabled: Boolean = true
)

data class PendingConfirmation(
    val id: String,
    val title: String,
    val detail: String,
    val actionType: ConfirmationActionType,
    val target: String = "",
    val body: String = ""
)

enum class ConfirmationActionType {
    SEND_SMS, SEND_WHATSAPP, DELETE_CHAT, SENSITIVE_ACTION, LOCK_PHONE
}

enum class SmartToolType(val id: String, val title: String, val subtitle: String) {
    DEVELOPER_MODE("dev_mode", "Developer Mode", "3D Forge & live code"),
    WHITEBOARD_TEACHER("whiteboard", "Whiteboard", "Step-by-step math teacher"),
    DISCOVER("discover", "Discover All", "Every AI tool & mode"),
    JARVIS_HUD("jarvis_hud", "Jarvis Mode", "Mobile control HUD"),
    VISUAL_LENS("lens", "Visual Lens", "Live OCR, objects & QR"),
    TRANSLATOR("translator", "Translator", "Offline live translation"),
    MISSION("mission", "Mission Mode", "Autonomous step agent"),
    TARGET("target", "Target Mode", "Daily focus targets"),
    DEEP_RESEARCH("research", "Deep Research", "Analysis with sources"),
    IMAGE_SEARCH("img_search", "Image Search", "Search visuals & refs"),
    CREATE_ART("create_art", "Create Art", "Generate & edit images"),
    SKETCH_BOARD("sketch", "Sketch Board", "Draw, save & share"),
    MEETING_NOTES("meeting_notes", "Call & Notes", "Summaries & action items"),
    WORLD_MODEL("world_model", "World Model", "Memory, habits & context"),
    CALL_ASSISTANT("call_assistant", "Call Assistant", "Screen & summarize calls"),
    AURA_CONTROL("aura", "Aura Control", "Orb styles, glow & haptics"),
    SOS_EMERGENCY("sos", "SOS & Profile", "Emergency alert & profile"),
    CRASH_REPORT("crash_report", "Crash Report", "Local diagnostic logs"),
    IDEAS("ideas", "Ideas", "Proactive suggestions"),
    REMINDERS("reminders", "Reminders", "Smart voice alerts"),
    TRIGGERS("triggers", "Auto Triggers", "Time, event & phrases"),
    DAILY_INSIGHT("insight", "Daily Insight", "Personalized briefing")
}

data class ResearchSource(val title: String, val url: String, val snippet: String)

data class AgentStep(val index: Int, val description: String, val status: String, val needsConfirm: Boolean = false)
