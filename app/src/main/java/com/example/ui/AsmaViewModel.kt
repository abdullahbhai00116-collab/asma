package com.example.ui

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AsmaApplication
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MeetingNoteEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MissionItemEntity
import com.example.data.local.NotificationLogEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SketchEntity
import com.example.data.local.TriggerEntity
import com.example.data.model.AgentStep
import com.example.data.model.AiProvider
import com.example.data.model.AsmaAssistantState
import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaLook
import com.example.data.model.AsmaMood
import com.example.data.model.AsmaSettings
import com.example.data.model.AsmaVoice
import com.example.data.model.OrbStyle
import com.example.data.model.PendingConfirmation
import com.example.data.model.ResearchSource
import com.example.data.model.ResponseStyle
import com.example.data.model.SmartToolType
import com.example.engine.CommandResult
import com.example.engine.EmotionEngine
import com.example.engine.OwnerVoiceVerifier
import com.example.service.AsmaFloatingOrbService
import com.example.service.AsmaReminderReceiver
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AsmaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AsmaApplication
    private val repo = app.repository
    private val aiClient = app.aiClient
    val voiceEngine = app.voiceEngine
    private val offlineWakeEngine = app.offlineWakeEngine
    private val commands = app.commandExecutor

    val settings: StateFlow<AsmaSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AsmaSettings())

    val messages: StateFlow<List<ChatMessageEntity>> = repo.messages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = repo.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repo.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val triggers: StateFlow<List<TriggerEntity>> = repo.triggers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val missions: StateFlow<List<MissionItemEntity>> = repo.observeMissions("MISSION")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val targets: StateFlow<List<MissionItemEntity>> = repo.observeMissions("TARGET")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sketches: StateFlow<List<SketchEntity>> = repo.sketches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val meetingNotes: StateFlow<List<MeetingNoteEntity>> = repo.meetingNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationLogs: StateFlow<List<NotificationLogEntity>> = repo.notificationLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val isListening: StateFlow<Boolean> = voiceEngine.isListening
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val rmsLevel: StateFlow<Float> = voiceEngine.rmsLevel

    val offlineWakeReady: StateFlow<Boolean> = offlineWakeEngine.isModelReady
    val offlineWakeDownloading: StateFlow<Boolean> = offlineWakeEngine.isDownloading
    val offlineWakeListening: StateFlow<Boolean> = offlineWakeEngine.isListening
    val offlineWakeStatus: StateFlow<String> = offlineWakeEngine.statusText

    private val _currentEmotion = MutableStateFlow(AsmaEmotion.CALM)
    val currentEmotion: StateFlow<AsmaEmotion> = _currentEmotion.asStateFlow()

    private val _assistantState = MutableStateFlow(AsmaAssistantState.IDLE)
    val assistantState: StateFlow<AsmaAssistantState> = _assistantState.asStateFlow()

    private val _lastReply = MutableStateFlow("Assalam-o-Alaikum! Main Asma hoon. Tap me anytime or say Hey Asma.")
    val lastReply: StateFlow<String> = _lastReply.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _activeTool = MutableStateFlow<SmartToolType?>(null)
    val activeTool: StateFlow<SmartToolType?> = _activeTool.asStateFlow()

    private val _generatedArtFile = MutableStateFlow<File?>(null)
    val generatedArtFile: StateFlow<File?> = _generatedArtFile.asStateFlow()

    private val _toolOutput = MutableStateFlow("")
    val toolOutput: StateFlow<String> = _toolOutput.asStateFlow()

    private val _toolBusy = MutableStateFlow(false)
    val toolBusy: StateFlow<Boolean> = _toolBusy.asStateFlow()

    private val _isEnrollingVoice = MutableStateFlow(false)
    val isEnrollingVoice: StateFlow<Boolean> = _isEnrollingVoice.asStateFlow()

    private val _researchSources = MutableStateFlow<List<ResearchSource>>(emptyList())
    val researchSources: StateFlow<List<ResearchSource>> = _researchSources.asStateFlow()

    private val _agentSteps = MutableStateFlow<List<AgentStep>>(emptyList())
    val agentSteps: StateFlow<List<AgentStep>> = _agentSteps.asStateFlow()

    init {
        viewModelScope.launch {
            voiceEngine.isSpeaking.collect { speaking ->
                if (speaking) {
                    _assistantState.value = AsmaAssistantState.SPEAKING
                } else if (_assistantState.value == AsmaAssistantState.SPEAKING) {
                    _assistantState.value = if (settings.value.guardModeActive) {
                        AsmaAssistantState.GUARDED
                    } else {
                        AsmaAssistantState.IDLE
                    }
                }
            }
        }
        viewModelScope.launch {
            voiceEngine.isListening.collect { listening ->
                if (listening) {
                    _assistantState.value = AsmaAssistantState.LISTENING
                } else if (_assistantState.value == AsmaAssistantState.LISTENING) {
                    _assistantState.value = if (settings.value.guardModeActive) {
                        AsmaAssistantState.GUARDED
                    } else {
                        AsmaAssistantState.IDLE
                    }
                }
            }
        }
        ensureDailyInsight()
    }

    private fun ensureDailyInsight() {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val s = settings.value
            if (s.dailyInsightDate != today || s.dailyInsightText.isBlank()) {
                val insights = listOf(
                    "Small honest steps taken today build unshakeable confidence tomorrow.",
                    "Speak gently to yourself—consistency matters more than perfection.",
                    "Protect your quiet morning hour for the one target that changes your week.",
                    "Curiosity paired with patience unlocks doors talent alone cannot.",
                    "Gratitude turns an ordinary day into calm momentum."
                )
                val pick = insights[Math.abs(today.hashCode()) % insights.size]
                repo.updateSettings { it.copy(dailyInsightDate = today, dailyInsightText = pick) }
            }
        }
    }

    /**
     * Tapping Asma or the Orb = instant interruption ("Tokna"):
     * stops her speaking immediately and begins listening.
     */
    fun interruptAndListen() {
        if (voiceEngine.isSpeaking.value) {
            voiceEngine.stopSpeaking()
            _statusBanner.value = "Stopped speaking — listening now."
        }
        if (voiceEngine.isListening.value) {
            voiceEngine.stopListening()
            return
        }
        startVoiceListening()
    }

    fun startVoiceListening() {
        val s = settings.value
        voiceEngine.startListening(
            languageCode = s.languageCode,
            interruptSpeaking = true,
            onResult = { transcript ->
                if (transcript.isNotBlank()) {
                    // Check if wake word prefix was spoken; strip it gracefully
                    val wake = s.wakeWord.trim()
                    val cleaned = if (wake.isNotBlank() && transcript.startsWith(wake, ignoreCase = true)) {
                        transcript.removePrefix(wake).trim().ifBlank { "Hey Asma" }
                    } else {
                        transcript
                    }
                    sendMessage(cleaned, isBossVerified = true)
                }
            },
            onError = { err ->
                _statusBanner.value = err
            }
        )
    }

    fun postStatus(message: String) {
        _statusBanner.value = message
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun openTool(tool: SmartToolType?) {
        _activeTool.value = tool
        _toolOutput.value = ""
        _researchSources.value = emptyList()
        _agentSteps.value = emptyList()
    }

    fun sendMessage(rawText: String, isBossVerified: Boolean = true, speakReply: Boolean = true) {
        val input = rawText.trim()
        if (input.isBlank()) return
        voiceEngine.stopSpeaking()

        viewModelScope.launch {
            val s = settings.value
            // Extract memory locally (name, preferences, notes)
            EmotionEngine.extractMemory(input)?.let { mem ->
                repo.saveMemory(mem.key, mem.value)
                if (mem.key == "User Name") {
                    repo.updateSettings { it.copy(userName = mem.value) }
                }
            }

            repo.addMessage(
                role = "user",
                text = input,
                emotionId = _currentEmotion.value.id,
                moodId = s.mood.id,
                sourceLabel = "You"
            )

            // 1. Check mobile control commands & Guard Mode first
            val enabledTriggers = repo.getEnabledTriggers()
            when (val cmd = commands.parseAndExecute(input, s.guardModeActive, isBossVerified, enabledTriggers)) {
                is CommandResult.GuardModeChanged -> {
                    repo.updateSettings { it.copy(guardModeActive = cmd.enabled) }
                    _assistantState.value = if (cmd.enabled) AsmaAssistantState.GUARDED else AsmaAssistantState.IDLE
                    _currentEmotion.value = if (cmd.enabled) AsmaEmotion.SERIOUSNESS else AsmaEmotion.HAPPY
                    deliverReply(cmd.reply, _currentEmotion.value, s, "Guard", speakReply)
                    return@launch
                }
                is CommandResult.NeedsConfirmation -> {
                    _pendingConfirmation.value = cmd.confirmation
                    _currentEmotion.value = AsmaEmotion.SERIOUSNESS
                    deliverReply(cmd.reply, _currentEmotion.value, s, "Command", speakReply)
                    return@launch
                }
                is CommandResult.TriggerTool -> {
                    val tool = SmartToolType.entries.firstOrNull { it.id == cmd.toolId }
                    if (tool != null) _activeTool.value = tool
                    deliverReply(cmd.reply, AsmaEmotion.HAPPY, s, "Command", speakReply)
                    return@launch
                }
                is CommandResult.Executed -> {
                    _currentEmotion.value = cmd.emotion
                    deliverReply(cmd.reply, cmd.emotion, s, "Command", speakReply)
                    return@launch
                }
                CommandResult.NotACommand -> Unit
            }

            // 2. Evaluate instant local emotions & feelings
            val emo = EmotionEngine.analyze(
                input = input,
                currentEmotion = _currentEmotion.value,
                mood = s.mood,
                feelingsEnabled = s.feelingsEnabled,
                userName = s.userName,
                languageCode = s.languageCode
            )
            _currentEmotion.value = emo.emotion

            if (emo.isEmotionalOverride && emo.localText != null) {
                deliverReply(emo.localText, emo.emotion, s, "Local", speakReply)
                return@launch
            }

            // 3. Call configured AI provider (free-first: Gemini / Groq / OpenRouter / Perplexity / OpenAI / Claude)
            val hasAnyKey = s.geminiApiKey.isNotBlank() || s.groqApiKey.isNotBlank() ||
                s.openRouterApiKey.isNotBlank() || s.perplexityApiKey.isNotBlank() ||
                s.openAiApiKey.isNotBlank() || s.claudeApiKey.isNotBlank()
            if (hasAnyKey && s.aiProvider != AiProvider.OFFLINE && aiClient.isOnline()) {
                _assistantState.value = AsmaAssistantState.THINKING
                val recent = repo.getRecentMessages(10)
                val mems = repo.getAllMemories()
                val res = aiClient.generateReply(input, s, recent, mems, emo.emotion)
                deliverReply(res.text, emo.emotion, s, res.sourceLabel, speakReply)
            } else {
                // Instant local reply (honestly noting offline/key status when not a direct feeling match)
                val replyText = emo.localText ?: EmotionEngine.offlineFallbackReply(
                    input = input,
                    emotion = emo.emotion,
                    mood = s.mood,
                    languageCode = s.languageCode
                )
                deliverReply(replyText, emo.emotion, s, "Local", speakReply)
            }
        }
    }

    private suspend fun deliverReply(
        text: String,
        emotion: AsmaEmotion,
        settings: AsmaSettings,
        sourceLabel: String,
        speak: Boolean
    ) {
        _lastReply.value = text
        repo.addMessage(
            role = "asma",
            text = text,
            emotionId = emotion.id,
            moodId = settings.mood.id,
            sourceLabel = sourceLabel
        )
        if (speak) {
            voiceEngine.speak(text, settings, emotion)
        }
    }

    fun confirmPendingAction() {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        val resultMsg = commands.executeConfirmedAction(pending)
        _statusBanner.value = resultMsg
        voiceEngine.speak(resultMsg, settings.value, AsmaEmotion.CALM)
    }

    fun cancelPendingAction() {
        _pendingConfirmation.value = null
        _statusBanner.value = "Action cancelled."
    }

    /**
     * Simulates an unauthorized speaker test inside Guard Mode settings/UI so the user can verify Guard Mode behavior safely.
     */
    fun triggerGuardIntruderTest() {
        val s = settings.value
        if (!s.guardModeActive) {
            _statusBanner.value = "Turn on Guard Mode first to test intruder blocking."
            return
        }
        sendMessage("Open YouTube", isBossVerified = false, speakReply = true)
    }

    fun enrollOwnerVoiceSample() {
        if (_isEnrollingVoice.value) return
        viewModelScope.launch {
            _isEnrollingVoice.value = true
            _statusBanner.value = "Recording your voice sample (2 seconds)..."
            val res = OwnerVoiceVerifier.recordVoiceSignature()
            res.onSuccess { sample ->
                val cur = settings.value
                val existing = OwnerVoiceVerifier.decode(cur.ownerVoiceFingerprint)
                val merged = OwnerVoiceVerifier.mergeSignatures(existing, sample, cur.ownerVoiceSamples)
                val newCount = (cur.ownerVoiceSamples + 1).coerceAtMost(3)
                repo.updateSettings {
                    it.copy(
                        ownerVoiceFingerprint = OwnerVoiceVerifier.encode(merged),
                        ownerVoiceSamples = newCount
                    )
                }
                _statusBanner.value = if (newCount >= 3) {
                    "Owner voice enrolled (3/3 samples saved)!"
                } else {
                    "Sample $newCount/3 saved. Record one more for stronger verification."
                }
            }.onFailure { err ->
                _statusBanner.value = "Voice recording failed: ${err.message ?: "Grant microphone permission first."}"
            }
            _isEnrollingVoice.value = false
        }
    }

    fun resetOwnerVoice() {
        viewModelScope.launch {
            repo.updateSettings { it.copy(ownerVoiceFingerprint = "", ownerVoiceSamples = 0, guardModeActive = false) }
            _statusBanner.value = "Owner voice profile cleared."
        }
    }

    // Settings mutators
    fun selectLook(look: AsmaLook) = viewModelScope.launch {
        repo.updateSettings { it.copy(look = look) }
        _statusBanner.value = "Look changed to ${look.title}."
    }

    fun selectVoice(voice: AsmaVoice) = viewModelScope.launch {
        repo.updateSettings { it.copy(voice = voice) }
        _statusBanner.value = "Voice set to ${voice.label}."
    }

    fun previewVoice(voice: AsmaVoice) {
        voiceEngine.speak(voice.sampleLine, settings.value, AsmaEmotion.HAPPY, voiceOverride = voice)
    }

    fun selectMood(mood: AsmaMood) = viewModelScope.launch {
        repo.updateSettings { it.copy(mood = mood) }
        _currentEmotion.value = when (mood) {
            AsmaMood.GF_MODE -> AsmaEmotion.LOVE
            AsmaMood.FUNNY -> AsmaEmotion.LAUGHTER
            AsmaMood.NAUTANKI -> AsmaEmotion.TEASING
            AsmaMood.PROFESSIONAL -> AsmaEmotion.SERIOUSNESS
            else -> AsmaEmotion.HAPPY
        }
        _statusBanner.value = "Mood changed to ${mood.title}."
    }

    fun setLanguage(code: String) = viewModelScope.launch {
        repo.updateSettings { it.copy(languageCode = code) }
    }

    fun setResponseStyle(style: ResponseStyle) = viewModelScope.launch {
        repo.updateSettings { it.copy(responseStyle = style) }
    }

    fun setSpeechSpeed(speed: Float) = viewModelScope.launch {
        repo.updateSettings { it.copy(speechSpeed = speed) }
    }

    fun setVoiceVolume(volume: Int) = viewModelScope.launch {
        repo.updateSettings { it.copy(voiceVolume = volume) }
    }

    fun setFeelingsEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(feelingsEnabled = enabled) }
    }

    fun setOrbGlow(glow: Float) = viewModelScope.launch {
        repo.updateSettings { it.copy(orbGlowIntensity = glow) }
    }

    fun setOrbStyle(style: OrbStyle) = viewModelScope.launch {
        repo.updateSettings { it.copy(orbStyle = style) }
    }

    fun setEdgeGlowEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(edgeGlowEnabled = enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(hapticsEnabled = enabled) }
    }

    fun setShowAvatarOnHome(show: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(showAvatarOnHome = show) }
    }

    fun setCallScreeningEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(callScreeningEnabled = enabled) }
    }

    fun setOfflineWakeWordEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(offlineWakeWordEnabled = enabled) }
        if (!enabled) {
            offlineWakeEngine.stop()
        }
    }

    fun startOfflineWakeWord() {
        val s = settings.value
        _statusBanner.value = "Starting offline Vosk wake listener for \"${s.wakeWord}\"..."
        offlineWakeEngine.startWakeListening(s.wakeWord) {
            viewModelScope.launch {
                _statusBanner.value = "Wake word \"${s.wakeWord}\" detected offline!"
                interruptAndListen()
            }
        }
    }

    fun downloadOfflineVoskModel() {
        offlineWakeEngine.downloadModel { ok ->
            viewModelScope.launch {
                _statusBanner.value = if (ok) {
                    "Offline Vosk model downloaded & ready!"
                } else {
                    "Offline model download failed. Check internet & try again."
                }
            }
        }
    }

    fun isOfflineVoskInstalled(): Boolean = offlineWakeEngine.isModelInstalled()

    fun stopOfflineWakeWord() {
        offlineWakeEngine.stop()
        _statusBanner.value = "Offline wake listener stopped."
    }

    fun speakPlainText(text: String) {
        if (text.isNotBlank()) {
            voiceEngine.speak(text, settings.value, _currentEmotion.value)
        }
    }

    fun setWakeWord(wake: String, enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(wakeWord = wake, wakeWordEnabled = enabled) }
        offlineWakeEngine.setWakeWord(wake)
        if (!enabled) {
            offlineWakeEngine.stop()
        }
    }

    fun setInterruptionEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(interruptionEnabled = enabled) }
    }

    fun setGuardMode(enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(guardModeActive = enabled) }
        _assistantState.value = if (enabled) AsmaAssistantState.GUARDED else AsmaAssistantState.IDLE
        val line = if (enabled) "Guard Mode enabled. I will protect your phone." else "Guard Mode turned off."
        _lastReply.value = line
        voiceEngine.speak(line, settings.value, if (enabled) AsmaEmotion.SERIOUSNESS else AsmaEmotion.HAPPY)
    }

    fun setOnlyMyVoiceSession(enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(onlyMyVoiceSessionEnabled = enabled) }
        _statusBanner.value = if (enabled) {
            if (settings.value.ownerVoiceSamples > 0) {
                "Only-My-Voice session active (${settings.value.ownerVoiceSamples}/3 samples enrolled)."
            } else {
                "Only-My-Voice enabled — record 2-3 voice samples below to lock sessions to your voice."
            }
        } else {
            "Only-My-Voice session lock turned off."
        }
    }

    fun setTouchGuard(enabled: Boolean) = viewModelScope.launch {
        repo.updateSettings { it.copy(touchGuardEnabled = enabled) }
        _statusBanner.value = if (enabled) "Touch Guard enabled." else "Touch Guard disabled."
    }

    fun updateFloatingOverlay(transform: (AsmaSettings) -> AsmaSettings) = viewModelScope.launch {
        repo.updateSettings(transform)
    }

    fun saveProfileAndSos(userName: String, sosName: String, sosPhone: String) = viewModelScope.launch {
        repo.updateSettings {
            it.copy(
                userName = userName.trim(),
                sosContactName = sosName.trim(),
                sosContactPhone = sosPhone.trim()
            )
        }
        if (userName.isNotBlank()) {
            repo.saveMemory("User Name", userName.trim())
        }
    }

    fun saveApiSettings(transform: (AsmaSettings) -> AsmaSettings) = viewModelScope.launch {
        repo.updateSettings(transform)
        _statusBanner.value = "API settings saved securely on this device."
    }

    fun completeOnboarding() = viewModelScope.launch {
        repo.updateSettings { it.copy(onboardingCompleted = true) }
    }

    fun speakOnboardingStep(text: String) {
        voiceEngine.speak(text, settings.value, AsmaEmotion.CARING)
    }

    // Quick device toggles
    fun toggleTorch() {
        val result = commands.setTorch(!commands.isTorchOn())
        if (result is CommandResult.Executed) {
            _statusBanner.value = result.reply
            voiceEngine.speak(result.reply, settings.value, result.emotion)
        }
    }

    fun triggerQuickCommand(text: String) = sendMessage(text, isBossVerified = true, speakReply = true)

    fun startFloatingOrbService() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, AsmaFloatingOrbService::class.java).apply {
            putExtra(AsmaFloatingOrbService.EXTRA_WAKE_WORD, settings.value.wakeWord)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
            _statusBanner.value = "Floating orb & background listener started."
        } catch (_: Exception) {
            _statusBanner.value = "Grant Overlay & Microphone permissions first."
        }
    }

    fun testSameScreenWake() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, AsmaFloatingOrbService::class.java).apply {
            action = AsmaFloatingOrbService.ACTION_TEST_WAKE
            putExtra(AsmaFloatingOrbService.EXTRA_WAKE_WORD, settings.value.wakeWord)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(intent)
            } else {
                ctx.startService(intent)
            }
            _statusBanner.value = "Testing same-screen wake (\"Kya kaam hai?\" + RGB edge glow)..."
        } catch (_: Exception) {
            _statusBanner.value = "Grant Display Over Other Apps permission first."
        }
    }

    fun stopFloatingOrbService() {
        val ctx = getApplication<Application>()
        ctx.stopService(Intent(ctx, AsmaFloatingOrbService::class.java))
        _statusBanner.value = "Floating orb stopped."
    }

    // Data CRUD
    fun clearChatHistory() = viewModelScope.launch {
        repo.clearChat()
        _statusBanner.value = "Conversation history cleared."
    }

    fun addReminder(title: String, minutesFromNow: Int) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val time = System.currentTimeMillis() + minutesFromNow * 60_000L
        val id = repo.addReminder(title.trim(), time)
        scheduleReminderAlarm(getApplication(), id.toInt(), title.trim(), time)
        _statusBanner.value = "Reminder set for $minutesFromNow min."
    }

    fun deleteReminder(reminder: ReminderEntity) = viewModelScope.launch { repo.deleteReminder(reminder) }

    private fun scheduleReminderAlarm(context: Context, reqCode: Int, title: String, timeMillis: Long) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, AsmaReminderReceiver::class.java).putExtra("title", title)
            val pi = PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.set(AlarmManager.RTC_WAKEUP, timeMillis, pi)
        } catch (_: Exception) {
        }
    }

    fun addTrigger(phrase: String, actionType: String, payload: String) = viewModelScope.launch {
        if (phrase.isBlank()) return@launch
        repo.addTrigger(phrase, actionType, payload)
        _statusBanner.value = "Trigger saved."
    }

    fun toggleTrigger(trigger: TriggerEntity) = viewModelScope.launch {
        repo.updateTrigger(trigger.copy(enabled = !trigger.enabled))
    }

    fun deleteTrigger(trigger: TriggerEntity) = viewModelScope.launch { repo.deleteTrigger(trigger) }

    fun addMissionOrTarget(mode: String, title: String, detail: String = "") = viewModelScope.launch {
        if (title.isBlank()) return@launch
        repo.addMissionItem(mode, title.trim(), detail.trim())
    }

    fun toggleMissionOrTarget(item: MissionItemEntity) = viewModelScope.launch { repo.toggleMissionItem(item) }
    fun deleteMissionOrTarget(item: MissionItemEntity) = viewModelScope.launch { repo.deleteMissionItem(item) }

    fun saveSketch(title: String, filePath: String) = viewModelScope.launch {
        repo.addSketch(title, filePath)
        _statusBanner.value = "Sketch saved to gallery & history."
    }

    fun deleteSketch(sketch: SketchEntity) = viewModelScope.launch { repo.deleteSketch(sketch) }

    fun deleteMemory(memory: MemoryEntity) = viewModelScope.launch { repo.deleteMemory(memory) }

    fun addMeetingNote(category: String, title: String, transcript: String) = viewModelScope.launch {
        val cleanBody = transcript.trim()
        val summary = when {
            cleanBody.isBlank() -> title.trim()
            cleanBody.length <= 160 -> cleanBody
            else -> cleanBody.take(157) + "..."
        }
        repo.addMeetingNote(category, title.trim().ifBlank { "Note" }, cleanBody, summary)
        _statusBanner.value = "Note saved locally."
    }

    fun deleteMeetingNote(note: MeetingNoteEntity) = viewModelScope.launch { repo.deleteMeetingNote(note) }

    fun clearNotificationLogs() = viewModelScope.launch {
        repo.clearNotificationLogs()
        _statusBanner.value = "Notification logs cleared."
    }

    fun planMission(mode: String, goal: String) = viewModelScope.launch {
        val clean = goal.trim()
        if (clean.isBlank()) return@launch
        val steps = aiClient.planAutonomousSteps(clean)
        _agentSteps.value = steps
        val summary = steps.joinToString(" • ") { "${it.index}. ${it.status}" }
        repo.addMissionItem(mode, clean, summary)
        _statusBanner.value = "Planned ${steps.size} steps for \"$clean\"."
    }

    // Smart AI tools (Deep Research with sources, Ideas, Image Search, Create Art)
    fun runAiToolPrompt(tool: SmartToolType, query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _toolBusy.value = true
            _toolOutput.value = ""
            _researchSources.value = emptyList()
            when (tool) {
                SmartToolType.CREATE_ART -> {
                    val res = aiClient.createArt(query, settings.value.geminiApiKey, getApplication<Application>().filesDir)
                    res.onSuccess { file ->
                        _generatedArtFile.value = file
                        _toolOutput.value = "Artwork created!"
                    }.onFailure { err ->
                        _toolOutput.value = err.message ?: "Could not create art."
                    }
                }
                SmartToolType.DEEP_RESEARCH, SmartToolType.IMAGE_SEARCH -> {
                    val res = aiClient.deepResearchWithSources(
                        query = query,
                        settings = settings.value,
                        imageSearchMode = tool == SmartToolType.IMAGE_SEARCH
                    )
                    _toolOutput.value = res.text
                    _researchSources.value = res.sources
                }
                else -> {
                    val prefix = when (tool) {
                        SmartToolType.IDEAS -> "Give 5 creative, practical ideas for: "
                        SmartToolType.VISUAL_LENS -> "Explain clearly what to check visually about: "
                        else -> ""
                    }
                    val res = aiClient.generateReply(
                        userPrompt = prefix + query,
                        settings = settings.value,
                        recentMessages = emptyList(),
                        memories = emptyList(),
                        currentEmotion = AsmaEmotion.CALM
                    )
                    _toolOutput.value = res.text
                }
            }
            _toolBusy.value = false
        }
    }

    override fun onCleared() {
        super.onCleared()
        // VoiceEngine lives on Application scope to support instant resume
    }
}
