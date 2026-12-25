package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiProvider
import com.example.data.model.AsmaLook
import com.example.data.model.AsmaMood
import com.example.data.model.AsmaSettings
import com.example.data.model.AsmaVoice
import com.example.data.model.ResponseStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.asmaDataStore: DataStore<Preferences> by preferencesDataStore(name = "asma_settings_v1")

class AsmaPreferencesRepository(private val context: Context) {

    private object Keys {
        val ASSISTANT_NAME = stringPreferencesKey("assistant_name")
        val USER_NAME = stringPreferencesKey("user_name")
        val MOOD = stringPreferencesKey("mood")
        val LANGUAGE = stringPreferencesKey("language_code")
        val RESPONSE_STYLE = stringPreferencesKey("response_style")
        val VOICE = stringPreferencesKey("voice")
        val VOICE_MODEL_DISPLAY = stringPreferencesKey("voice_model_display")
        val ELEVEN_LABS_ENABLED = booleanPreferencesKey("eleven_labs_enabled")
        val ELEVEN_LABS_VOICE_ID = stringPreferencesKey("eleven_labs_voice_id")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
        val VOICE_VOLUME = intPreferencesKey("voice_volume")
        val FEELINGS_ENABLED = booleanPreferencesKey("feelings_enabled")
        val LOOK = stringPreferencesKey("look")
        val ORB_GLOW = floatPreferencesKey("orb_glow")
        val SHOW_AVATAR_HOME = booleanPreferencesKey("show_avatar_home")
        val WAKE_WORD = stringPreferencesKey("wake_word")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val GUARD_MODE = booleanPreferencesKey("guard_mode")
        val OWNER_SAMPLES = intPreferencesKey("owner_samples")
        val OWNER_FINGERPRINT = stringPreferencesKey("owner_fingerprint")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val GEMINI_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GROQ_KEY = stringPreferencesKey("groq_api_key")
        val GROQ_MODEL = stringPreferencesKey("groq_model")
        val OPENROUTER_KEY = stringPreferencesKey("openrouter_api_key")
        val OPENROUTER_MODEL = stringPreferencesKey("openrouter_model")
        val ELEVEN_KEY = stringPreferencesKey("eleven_labs_api_key")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val INTERRUPTION = booleanPreferencesKey("interruption_enabled")
        val DAILY_INSIGHT_DATE = stringPreferencesKey("daily_insight_date")
        val DAILY_INSIGHT_TEXT = stringPreferencesKey("daily_insight_text")
        val MISSION_ENABLED = booleanPreferencesKey("mission_enabled")
        val TARGET_ENABLED = booleanPreferencesKey("target_enabled")
    }

    val settingsFlow: Flow<AsmaSettings> = context.asmaDataStore.data.map { p ->
        AsmaSettings(
            assistantName = p[Keys.ASSISTANT_NAME] ?: "Asma AI",
            userName = p[Keys.USER_NAME] ?: "",
            mood = AsmaMood.fromId(p[Keys.MOOD] ?: AsmaMood.DEFAULT.id),
            languageCode = p[Keys.LANGUAGE] ?: "ur-PK",
            responseStyle = ResponseStyle.fromId(p[Keys.RESPONSE_STYLE] ?: ResponseStyle.DEFAULT.id),
            voice = AsmaVoice.fromId(p[Keys.VOICE] ?: AsmaVoice.DEFAULT.id),
            voiceModelDisplay = p[Keys.VOICE_MODEL_DISPLAY] ?: "Gemini Live",
            elevenLabsEnabled = p[Keys.ELEVEN_LABS_ENABLED] ?: false,
            elevenLabsVoiceId = p[Keys.ELEVEN_LABS_VOICE_ID] ?: "21m00Tcm4TlvDq8ikWAM",
            speechSpeed = p[Keys.SPEECH_SPEED] ?: 0.85f,
            voiceVolume = p[Keys.VOICE_VOLUME] ?: 65,
            feelingsEnabled = p[Keys.FEELINGS_ENABLED] ?: true,
            look = AsmaLook.fromId(p[Keys.LOOK] ?: AsmaLook.DEFAULT.id),
            orbGlowIntensity = p[Keys.ORB_GLOW] ?: 0.85f,
            showAvatarOnHome = p[Keys.SHOW_AVATAR_HOME] ?: true,
            wakeWord = p[Keys.WAKE_WORD] ?: "Hey Asma",
            wakeWordEnabled = p[Keys.WAKE_WORD_ENABLED] ?: true,
            guardModeActive = p[Keys.GUARD_MODE] ?: false,
            ownerVoiceSamples = p[Keys.OWNER_SAMPLES] ?: 0,
            ownerVoiceFingerprint = p[Keys.OWNER_FINGERPRINT] ?: "",
            aiProvider = AiProvider.fromId(p[Keys.AI_PROVIDER] ?: AiProvider.GEMINI.id),
            geminiApiKey = p[Keys.GEMINI_KEY] ?: "",
            geminiModel = p[Keys.GEMINI_MODEL] ?: "gemini-2.0-flash",
            groqApiKey = p[Keys.GROQ_KEY] ?: "",
            groqModel = p[Keys.GROQ_MODEL] ?: "llama-3.3-70b-versatile",
            openRouterApiKey = p[Keys.OPENROUTER_KEY] ?: "",
            openRouterModel = p[Keys.OPENROUTER_MODEL] ?: "meta-llama/llama-3.3-70b-instruct:free",
            elevenLabsApiKey = p[Keys.ELEVEN_KEY] ?: "",
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            interruptionEnabled = p[Keys.INTERRUPTION] ?: true,
            dailyInsightDate = p[Keys.DAILY_INSIGHT_DATE] ?: "",
            dailyInsightText = p[Keys.DAILY_INSIGHT_TEXT] ?: "",
            missionModeEnabled = p[Keys.MISSION_ENABLED] ?: true,
            targetModeEnabled = p[Keys.TARGET_ENABLED] ?: true
        )
    }

    suspend fun update(transform: (AsmaSettings) -> AsmaSettings) {
        context.asmaDataStore.edit { p ->
            val current = AsmaSettings(
                assistantName = p[Keys.ASSISTANT_NAME] ?: "Asma AI",
                userName = p[Keys.USER_NAME] ?: "",
                mood = AsmaMood.fromId(p[Keys.MOOD] ?: AsmaMood.DEFAULT.id),
                languageCode = p[Keys.LANGUAGE] ?: "ur-PK",
                responseStyle = ResponseStyle.fromId(p[Keys.RESPONSE_STYLE] ?: ResponseStyle.DEFAULT.id),
                voice = AsmaVoice.fromId(p[Keys.VOICE] ?: AsmaVoice.DEFAULT.id),
                voiceModelDisplay = p[Keys.VOICE_MODEL_DISPLAY] ?: "Gemini Live",
                elevenLabsEnabled = p[Keys.ELEVEN_LABS_ENABLED] ?: false,
                elevenLabsVoiceId = p[Keys.ELEVEN_LABS_VOICE_ID] ?: "21m00Tcm4TlvDq8ikWAM",
                speechSpeed = p[Keys.SPEECH_SPEED] ?: 0.85f,
                voiceVolume = p[Keys.VOICE_VOLUME] ?: 65,
                feelingsEnabled = p[Keys.FEELINGS_ENABLED] ?: true,
                look = AsmaLook.fromId(p[Keys.LOOK] ?: AsmaLook.DEFAULT.id),
                orbGlowIntensity = p[Keys.ORB_GLOW] ?: 0.85f,
                showAvatarOnHome = p[Keys.SHOW_AVATAR_HOME] ?: true,
                wakeWord = p[Keys.WAKE_WORD] ?: "Hey Asma",
                wakeWordEnabled = p[Keys.WAKE_WORD_ENABLED] ?: true,
                guardModeActive = p[Keys.GUARD_MODE] ?: false,
                ownerVoiceSamples = p[Keys.OWNER_SAMPLES] ?: 0,
                ownerVoiceFingerprint = p[Keys.OWNER_FINGERPRINT] ?: "",
                aiProvider = AiProvider.fromId(p[Keys.AI_PROVIDER] ?: AiProvider.GEMINI.id),
                geminiApiKey = p[Keys.GEMINI_KEY] ?: "",
                geminiModel = p[Keys.GEMINI_MODEL] ?: "gemini-2.0-flash",
                groqApiKey = p[Keys.GROQ_KEY] ?: "",
                groqModel = p[Keys.GROQ_MODEL] ?: "llama-3.3-70b-versatile",
                openRouterApiKey = p[Keys.OPENROUTER_KEY] ?: "",
                openRouterModel = p[Keys.OPENROUTER_MODEL] ?: "meta-llama/llama-3.3-70b-instruct:free",
                elevenLabsApiKey = p[Keys.ELEVEN_KEY] ?: "",
                onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
                interruptionEnabled = p[Keys.INTERRUPTION] ?: true,
                dailyInsightDate = p[Keys.DAILY_INSIGHT_DATE] ?: "",
                dailyInsightText = p[Keys.DAILY_INSIGHT_TEXT] ?: "",
                missionModeEnabled = p[Keys.MISSION_ENABLED] ?: true,
                targetModeEnabled = p[Keys.TARGET_ENABLED] ?: true
            )
            val updated = transform(current)
            p[Keys.ASSISTANT_NAME] = updated.assistantName
            p[Keys.USER_NAME] = updated.userName
            p[Keys.MOOD] = updated.mood.id
            p[Keys.LANGUAGE] = updated.languageCode
            p[Keys.RESPONSE_STYLE] = updated.responseStyle.id
            p[Keys.VOICE] = updated.voice.id
            p[Keys.VOICE_MODEL_DISPLAY] = updated.voiceModelDisplay
            p[Keys.ELEVEN_LABS_ENABLED] = updated.elevenLabsEnabled
            p[Keys.ELEVEN_LABS_VOICE_ID] = updated.elevenLabsVoiceId
            p[Keys.SPEECH_SPEED] = updated.speechSpeed.coerceIn(0.5f, 1.8f)
            p[Keys.VOICE_VOLUME] = updated.voiceVolume.coerceIn(0, 100)
            p[Keys.FEELINGS_ENABLED] = updated.feelingsEnabled
            p[Keys.LOOK] = updated.look.id
            p[Keys.ORB_GLOW] = updated.orbGlowIntensity.coerceIn(0.2f, 1f)
            p[Keys.SHOW_AVATAR_HOME] = updated.showAvatarOnHome
            p[Keys.WAKE_WORD] = updated.wakeWord.trim().ifEmpty { "Hey Asma" }
            p[Keys.WAKE_WORD_ENABLED] = updated.wakeWordEnabled
            p[Keys.GUARD_MODE] = updated.guardModeActive
            p[Keys.OWNER_SAMPLES] = updated.ownerVoiceSamples
            p[Keys.OWNER_FINGERPRINT] = updated.ownerVoiceFingerprint
            p[Keys.AI_PROVIDER] = updated.aiProvider.id
            p[Keys.GEMINI_KEY] = updated.geminiApiKey.trim()
            p[Keys.GEMINI_MODEL] = updated.geminiModel.trim().ifEmpty { "gemini-2.0-flash" }
            p[Keys.GROQ_KEY] = updated.groqApiKey.trim()
            p[Keys.GROQ_MODEL] = updated.groqModel.trim().ifEmpty { "llama-3.3-70b-versatile" }
            p[Keys.OPENROUTER_KEY] = updated.openRouterApiKey.trim()
            p[Keys.OPENROUTER_MODEL] = updated.openRouterModel.trim().ifEmpty { "meta-llama/llama-3.3-70b-instruct:free" }
            p[Keys.ELEVEN_KEY] = updated.elevenLabsApiKey.trim()
            p[Keys.ONBOARDING_DONE] = updated.onboardingCompleted
            p[Keys.INTERRUPTION] = updated.interruptionEnabled
            p[Keys.DAILY_INSIGHT_DATE] = updated.dailyInsightDate
            p[Keys.DAILY_INSIGHT_TEXT] = updated.dailyInsightText
            p[Keys.MISSION_ENABLED] = updated.missionModeEnabled
            p[Keys.TARGET_ENABLED] = updated.targetModeEnabled
        }
    }
}
