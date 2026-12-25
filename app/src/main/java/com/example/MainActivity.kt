package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.model.SmartToolType
import com.example.ui.AsmaViewModel
import com.example.ui.components.AsmaAtmosphericBackground
import com.example.ui.components.AsmaFloatingBottomBar
import com.example.ui.components.AsmaTab
import com.example.ui.components.VoicePickerDialog
import com.example.ui.screens.ApiKeysScreen
import com.example.ui.screens.AsmaLooksScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguagePickerScreen
import com.example.ui.screens.MoodPickerScreen
import com.example.ui.screens.OnboardingOverlay
import com.example.ui.screens.PermissionsAndGuardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartToolHostScreen
import com.example.ui.screens.VoiceScreen
import com.example.ui.theme.*

private enum class SettingsSubPage {
    NONE, LOOKS, MOODS, LANGUAGES, API_KEYS, PERMISSIONS_GUARD
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openVoiceImmediately = intent?.getBooleanExtra("open_voice", false) == true
        setContent {
            AsmaAITheme {
                AsmaRootApp(openVoiceInitially = openVoiceImmediately)
            }
        }
    }
}

@Composable
fun AsmaRootApp(
    openVoiceInitially: Boolean = false,
    vm: AsmaViewModel = viewModel()
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val memories by vm.memories.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val triggers by vm.triggers.collectAsStateWithLifecycle()
    val missions by vm.missions.collectAsStateWithLifecycle()
    val targets by vm.targets.collectAsStateWithLifecycle()
    val emotion by vm.currentEmotion.collectAsStateWithLifecycle()
    val assistantState by vm.assistantState.collectAsStateWithLifecycle()
    val isSpeaking by vm.isSpeaking.collectAsStateWithLifecycle()
    val isListening by vm.isListening.collectAsStateWithLifecycle()
    val partialTranscript by vm.partialTranscript.collectAsStateWithLifecycle()
    val rmsLevel by vm.rmsLevel.collectAsStateWithLifecycle()
    val lastReply by vm.lastReply.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val pendingConfirmation by vm.pendingConfirmation.collectAsStateWithLifecycle()
    val activeTool by vm.activeTool.collectAsStateWithLifecycle()
    val toolOutput by vm.toolOutput.collectAsStateWithLifecycle()
    val toolBusy by vm.toolBusy.collectAsStateWithLifecycle()
    val artFile by vm.generatedArtFile.collectAsStateWithLifecycle()
    val isEnrolling by vm.isEnrollingVoice.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(if (openVoiceInitially) AsmaTab.VOICE else AsmaTab.HOME) }
    var subPage by remember { mutableStateOf(SettingsSubPage.NONE) }
    var showVoicePicker by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showWakeDialog by remember { mutableStateOf(false) }
    var forceShowOnboarding by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        vm.startVoiceListening()
    }

    val requestCorePermissions = {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.SEND_SMS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearStatusBanner()
        }
    }

    // Back handling for nested sub-screens & tools
    BackHandler(enabled = activeTool != null || subPage != SettingsSubPage.NONE || currentTab != AsmaTab.HOME) {
        when {
            activeTool != null -> vm.openTool(null)
            subPage != SettingsSubPage.NONE -> subPage = SettingsSubPage.NONE
            currentTab != AsmaTab.HOME -> currentTab = AsmaTab.HOME
        }
    }

    AsmaAtmosphericBackground(accentColor = emotion.glowColor) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                activeTool != null -> {
                    SmartToolHostScreen(
                        tool = activeTool!!,
                        missions = missions,
                        targets = targets,
                        reminders = reminders,
                        triggers = triggers,
                        dailyInsight = settings.dailyInsightText.ifBlank {
                            "Small honest steps taken today build unshakeable confidence tomorrow."
                        },
                        toolOutput = toolOutput,
                        toolBusy = toolBusy,
                        artFile = artFile,
                        onRunAiTool = vm::runAiToolPrompt,
                        onAddMission = vm::addMissionOrTarget,
                        onToggleMission = vm::toggleMissionOrTarget,
                        onDeleteMission = vm::deleteMissionOrTarget,
                        onAddReminder = vm::addReminder,
                        onDeleteReminder = vm::deleteReminder,
                        onAddTrigger = vm::addTrigger,
                        onToggleTrigger = vm::toggleTrigger,
                        onDeleteTrigger = vm::deleteTrigger,
                        onSaveSketch = vm::saveSketch,
                        onBack = { vm.openTool(null) }
                    )
                }
                subPage == SettingsSubPage.LOOKS -> {
                    AsmaLooksScreen(
                        selectedLook = settings.look,
                        onSelectLook = vm::selectLook,
                        onBack = { subPage = SettingsSubPage.NONE }
                    )
                }
                subPage == SettingsSubPage.MOODS -> {
                    MoodPickerScreen(
                        selectedMood = settings.mood,
                        onSelectMood = vm::selectMood,
                        onBack = { subPage = SettingsSubPage.NONE }
                    )
                }
                subPage == SettingsSubPage.LANGUAGES -> {
                    LanguagePickerScreen(
                        selectedCode = settings.languageCode,
                        onSelectLanguage = vm::setLanguage,
                        onBack = { subPage = SettingsSubPage.NONE }
                    )
                }
                subPage == SettingsSubPage.API_KEYS -> {
                    ApiKeysScreen(
                        settings = settings,
                        onSave = vm::saveApiSettings,
                        onBack = { subPage = SettingsSubPage.NONE }
                    )
                }
                subPage == SettingsSubPage.PERMISSIONS_GUARD -> {
                    PermissionsAndGuardScreen(
                        settings = settings,
                        isEnrolling = isEnrolling,
                        onEnrollSample = vm::enrollOwnerVoiceSample,
                        onResetVoice = vm::resetOwnerVoice,
                        onToggleGuard = vm::setGuardMode,
                        onTestIntruder = vm::triggerGuardIntruderTest,
                        onStartOrb = vm::startFloatingOrbService,
                        onStopOrb = vm::stopFloatingOrbService,
                        onBack = { subPage = SettingsSubPage.NONE }
                    )
                }
                else -> {
                    when (currentTab) {
                        AsmaTab.HOME -> HomeScreen(
                            settings = settings,
                            emotion = emotion,
                            assistantState = assistantState,
                            lastReply = lastReply,
                            rmsLevel = rmsLevel,
                            onTapAsma = vm::interruptAndListen,
                            onOpenVoice = { currentTab = AsmaTab.VOICE },
                            onOpenLooks = { subPage = SettingsSubPage.LOOKS },
                            onQuickCommand = vm::triggerQuickCommand,
                            onToggleTorch = vm::toggleTorch,
                            onOpenTool = vm::openTool
                        )
                        AsmaTab.CHAT -> ChatScreen(
                            settings = settings,
                            messages = messages,
                            emotion = emotion,
                            isSpeaking = isSpeaking,
                            isListening = isListening,
                            pendingConfirmation = pendingConfirmation,
                            onSendText = { vm.sendMessage(it) },
                            onMicClick = vm::interruptAndListen,
                            onStopSpeaking = vm::stopSpeaking,
                            onConfirmAction = vm::confirmPendingAction,
                            onCancelAction = vm::cancelPendingAction
                        )
                        AsmaTab.VOICE -> VoiceScreen(
                            settings = settings,
                            emotion = emotion,
                            assistantState = assistantState,
                            partialTranscript = partialTranscript,
                            lastReply = lastReply,
                            rmsLevel = rmsLevel,
                            onInterruptAndListen = vm::interruptAndListen,
                            onOpenVoicePicker = { showVoicePicker = true },
                            onOpenMoodPicker = { subPage = SettingsSubPage.MOODS },
                            onOpenLooksPicker = { subPage = SettingsSubPage.LOOKS }
                        )
                        AsmaTab.HISTORY -> HistoryScreen(
                            messages = messages,
                            memories = memories,
                            reminders = reminders,
                            onClearChat = vm::clearChatHistory,
                            onDeleteMemory = vm::deleteMemory,
                            onDeleteReminder = vm::deleteReminder
                        )
                        AsmaTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onOpenVoicePicker = { showVoicePicker = true },
                            onOpenMoodPicker = { subPage = SettingsSubPage.MOODS },
                            onOpenLanguagePicker = { subPage = SettingsSubPage.LANGUAGES },
                            onOpenLooksPicker = { subPage = SettingsSubPage.LOOKS },
                            onOpenApiKeys = { subPage = SettingsSubPage.API_KEYS },
                            onOpenPermissionsGuard = { subPage = SettingsSubPage.PERMISSIONS_GUARD },
                            onOpenTriggers = { vm.openTool(SmartToolType.TRIGGERS) },
                            onOpenWakeWord = { showWakeDialog = true },
                            onOpenKeyboardSetup = { subPage = SettingsSubPage.PERMISSIONS_GUARD },
                            onToggleFeelings = vm::setFeelingsEnabled,
                            onToggleInterruption = vm::setInterruptionEnabled,
                            onToggleAvatarOnHome = vm::setShowAvatarOnHome,
                            onChangeSpeed = vm::setSpeechSpeed,
                            onChangeVolume = vm::setVoiceVolume,
                            onChangeOrbGlow = vm::setOrbGlow,
                            onChangeResponseStyle = vm::setResponseStyle,
                            onShowAbout = { showAboutDialog = true },
                            onReplayGuide = { forceShowOnboarding = true },
                            onOpenTool = vm::openTool
                        )
                    }
                }
            }

            // Floating rounded pill bottom navigation (visible on top-level tabs)
            if (activeTool == null && subPage == SettingsSubPage.NONE) {
                AsmaFloatingBottomBar(
                    currentTab = currentTab,
                    assistantState = assistantState,
                    emotionColor = emotion.glowColor,
                    onSelectTab = { currentTab = it },
                    onOrbClick = {
                        if (currentTab == AsmaTab.VOICE || isSpeaking) {
                            vm.interruptAndListen()
                        } else {
                            currentTab = AsmaTab.VOICE
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Snackbar feedback
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 104.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ElevatedPlum,
                    contentColor = TextWhite,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // Voice Picker Dialog
            if (showVoicePicker) {
                VoicePickerDialog(
                    currentVoice = settings.voice,
                    isSpeaking = isSpeaking,
                    onPreviewVoice = vm::previewVoice,
                    onStopPreview = vm::stopSpeaking,
                    onDismiss = { showVoicePicker = false },
                    onConfirmVoice = {
                        vm.selectVoice(it)
                        showVoicePicker = false
                    }
                )
            }

            // Wake Word Dialog
            if (showWakeDialog) {
                var draftWake by remember(settings.wakeWord) { mutableStateOf(settings.wakeWord) }
                var wakeOn by remember(settings.wakeWordEnabled) { mutableStateOf(settings.wakeWordEnabled) }
                AlertDialog(
                    onDismissRequest = { showWakeDialog = false },
                    containerColor = SurfacePlum,
                    title = { Text("Wake Word", color = TextWhite) },
                    text = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Enable Wake Word", color = TextWhite, modifier = Modifier.weight(1f))
                                Switch(checked = wakeOn, onCheckedChange = { wakeOn = it })
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = draftWake,
                                onValueChange = { draftWake = it },
                                label = { Text("Wake phrase") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedBorderColor = SoftLavender,
                                    unfocusedBorderColor = OutlinePurple
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Note: On Android, continuous wake-word listening uses the foreground orb service and your device's offline speech engine.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextGrey
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            vm.setWakeWord(draftWake, wakeOn)
                            showWakeDialog = false
                        }) { Text("Save", color = SoftLavender) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showWakeDialog = false }) { Text("Cancel", color = TextGrey) }
                    }
                )
            }

            // About Dialog (strictly "Asma AI" and "Made in Pakistan" only!)
            if (showAboutDialog) {
                AlertDialog(
                    onDismissRequest = { showAboutDialog = false },
                    containerColor = SurfacePlum,
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = settings.look.imageRes,
                                contentDescription = settings.look.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(48.dp).clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Asma AI", color = TextWhite)
                                Text("Made in Pakistan", style = MaterialTheme.typography.labelLarge, color = OrbGoldRing)
                            }
                        }
                    },
                    text = {
                        Text(
                            "Version 1.0 (Code 1)\nSelected Look: ${settings.look.title}\n\nYour conversations, memories, sketches, and API keys stay strictly on your device. No login, no license key, no VPN, and no external promotional links.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextGrey
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showAboutDialog = false }) { Text("Close", color = SoftLavender) }
                    }
                )
            }

            // First-time spoken + on-screen setup guidance (appears over instant Home — zero splash delay)
            if (!settings.onboardingCompleted || forceShowOnboarding) {
                OnboardingOverlay(
                    onSpeakStep = vm::speakOnboardingStep,
                    onRequestRuntimePermissions = requestCorePermissions,
                    onOpenPermissionsSettings = {
                        forceShowOnboarding = false
                        vm.completeOnboarding()
                        currentTab = AsmaTab.SETTINGS
                        subPage = SettingsSubPage.PERMISSIONS_GUARD
                    },
                    onComplete = {
                        forceShowOnboarding = false
                        vm.completeOnboarding()
                    }
                )
            }
        }
    }
}
