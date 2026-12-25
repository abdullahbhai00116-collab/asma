package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsAccessibility
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AsmaSettings
import com.example.data.model.ResponseStyle
import com.example.data.model.SmartToolType
import com.example.data.model.SupportedLanguages
import com.example.ui.components.AsmaSectionHeader
import com.example.ui.components.AsmaSettingsGroup
import com.example.ui.components.AsmaSettingsRow
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AsmaSettings,
    onOpenVoicePicker: () -> Unit,
    onOpenMoodPicker: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onOpenLooksPicker: () -> Unit,
    onOpenApiKeys: () -> Unit,
    onOpenPermissionsGuard: () -> Unit,
    onOpenTriggers: () -> Unit,
    onOpenWakeWord: () -> Unit,
    onOpenKeyboardSetup: () -> Unit,
    onToggleFeelings: (Boolean) -> Unit,
    onToggleInterruption: (Boolean) -> Unit,
    onToggleAvatarOnHome: (Boolean) -> Unit,
    onChangeSpeed: (Float) -> Unit,
    onChangeVolume: (Int) -> Unit,
    onChangeOrbGlow: (Float) -> Unit,
    onChangeResponseStyle: (ResponseStyle) -> Unit,
    onShowAbout: () -> Unit,
    onReplayGuide: () -> Unit,
    onOpenTool: (SmartToolType) -> Unit
) {
    val scroll = rememberScrollState()
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showVolumeDialog by remember { mutableStateOf(false) }
    var showStyleDialog by remember { mutableStateOf(false) }
    var showLookFeelDialog by remember { mutableStateOf(false) }

    val lang = SupportedLanguages.byCode(settings.languageCode)
    val previewPainter = if (LocalInspectionMode.current) painterResource(settings.look.imageRes) else null

    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = SurfacePlum,
            title = { Text("Speech Speed", color = TextWhite) },
            text = {
                Column {
                    Text(String.format(Locale.US, "%.2fx", settings.speechSpeed), color = OrbPeach, style = MaterialTheme.typography.headlineMedium)
                    Slider(
                        value = settings.speechSpeed,
                        onValueChange = onChangeSpeed,
                        valueRange = 0.6f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = OrbPeach, activeTrackColor = RoyalViolet)
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Done", color = SoftLavender) } }
        )
    }

    if (showVolumeDialog) {
        AlertDialog(
            onDismissRequest = { showVolumeDialog = false },
            containerColor = SurfacePlum,
            title = { Text("Voice Volume", color = TextWhite) },
            text = {
                Column {
                    Text("${settings.voiceVolume}%", color = OrbPeach, style = MaterialTheme.typography.headlineMedium)
                    Slider(
                        value = settings.voiceVolume.toFloat(),
                        onValueChange = { onChangeVolume(it.toInt()) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = OrbPeach, activeTrackColor = RoyalViolet)
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showVolumeDialog = false }) { Text("Done", color = SoftLavender) } }
        )
    }

    if (showStyleDialog) {
        AlertDialog(
            onDismissRequest = { showStyleDialog = false },
            containerColor = SurfacePlum,
            title = { Text("Response Style", color = TextWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResponseStyle.entries.forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (st == settings.responseStyle) SelectedPillPlum else ContainerPlum,
                            border = BorderStroke(1.dp, if (st == settings.responseStyle) SoftLavender else OutlinePurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onChangeResponseStyle(st)
                                    showStyleDialog = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(st.label, color = TextWhite, fontWeight = FontWeight.SemiBold)
                                Text(st.hint, color = TextGrey, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showStyleDialog = false }) { Text("Close", color = SoftLavender) } }
        )
    }

    if (showLookFeelDialog) {
        AlertDialog(
            onDismissRequest = { showLookFeelDialog = false },
            containerColor = SurfacePlum,
            title = { Text("Look & Feel (Orb / Avatar)", color = TextWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Show Asma Portrait on Home", color = TextWhite, modifier = Modifier.weight(1f))
                        Switch(
                            checked = settings.showAvatarOnHome,
                            onCheckedChange = onToggleAvatarOnHome,
                            colors = SwitchDefaults.colors(checkedTrackColor = RoyalViolet)
                        )
                    }
                    Text("Orb Glow Intensity (${(settings.orbGlowIntensity * 100).toInt()}%)", color = TextGrey)
                    Slider(
                        value = settings.orbGlowIntensity,
                        onValueChange = onChangeOrbGlow,
                        valueRange = 0.25f..1f,
                        colors = SliderDefaults.colors(thumbColor = OrbGoldRing, activeTrackColor = OrbPink)
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showLookFeelDialog = false }) { Text("Done", color = SoftLavender) } }
        )
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 120.dp)
        ) {
            // Settings Header showing chosen Asma Look
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = ContainerPlum,
                border = BorderStroke(1.dp, OutlinePurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenLooksPicker)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    AsyncImage(
                        model = settings.look.imageRes,
                        contentDescription = settings.look.title,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.dp, OrbGoldRing, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Asma AI", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                        Text("Made in Pakistan", style = MaterialTheme.typography.labelLarge, color = OrbGoldRing)
                        Text(
                            "${settings.look.title} • ${settings.mood.title} • ${settings.voice.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextGrey
                        )
                    }
                }
            }

            // Section 1: HOW SHE SOUNDS
            AsmaSectionHeader("HOW SHE SOUNDS")
            AsmaSettingsGroup {
                AsmaSettingsRow(
                    icon = Icons.Rounded.RecordVoiceOver,
                    title = "Voice",
                    subtitle = settings.voice.label,
                    testTag = "settings_row_voice",
                    onClick = onOpenVoicePicker
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Voice Model",
                    subtitle = settings.voiceModelDisplay,
                    onClick = onOpenApiKeys
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "ElevenLabs Voice",
                    subtitle = if (settings.elevenLabsEnabled && settings.elevenLabsApiKey.isNotBlank()) "On — custom realistic voice" else "Off - using Gemini's own voice",
                    onClick = onOpenApiKeys
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Speed,
                    title = "Speech Speed",
                    subtitle = String.format(Locale.US, "%.2fx", settings.speechSpeed),
                    onClick = { showSpeedDialog = true }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "Voice Volume",
                    subtitle = "${settings.voiceVolume}%",
                    showDivider = false,
                    onClick = { showVolumeDialog = true }
                )
            }

            // Section 2: LISTENING
            AsmaSectionHeader("LISTENING")
            AsmaSettingsGroup {
                AsmaSettingsRow(
                    icon = Icons.Rounded.Mic,
                    title = "Wake Word",
                    subtitle = if (settings.wakeWordEnabled) "\"Hey Asma\" / \"Hi Asma\" (offline Vosk ${if (settings.offlineWakeWordEnabled) "on" else "off"})" else "Off",
                    testTag = "settings_row_wake_word",
                    onClick = onOpenWakeWord
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Language,
                    title = "Language",
                    subtitle = "${lang.name} (${lang.nativeName})",
                    testTag = "settings_row_language",
                    onClick = onOpenLanguagePicker
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = "Interruption (Tokna)",
                    subtitle = if (settings.interruptionEnabled) "Stops speaking when you talk or tap her" else "Disabled",
                    showDivider = false,
                    trailing = {
                        Switch(
                            checked = settings.interruptionEnabled,
                            onCheckedChange = onToggleInterruption,
                            colors = SwitchDefaults.colors(checkedTrackColor = RoyalViolet)
                        )
                    },
                    onClick = { onToggleInterruption(!settings.interruptionEnabled) }
                )
            }

            // Section 3: IDENTITY & LOOK
            AsmaSectionHeader("IDENTITY & LOOK")
            AsmaSettingsGroup {
                AsmaSettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = "Design - Asma Looks",
                    subtitle = "${settings.look.title} (10 Pakistani-dress looks)",
                    accentColor = OrbPink,
                    testTag = "settings_row_looks",
                    onClick = onOpenLooksPicker
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.AutoFixHigh,
                    title = "Personality & Moods",
                    subtitle = "${settings.mood.title} • ${settings.mood.subtitle}",
                    testTag = "settings_row_mood",
                    onClick = onOpenMoodPicker
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Favorite,
                    title = "Feelings",
                    subtitle = if (settings.feelingsEnabled) "On — 24 deep emotions active" else "Off — neutral assistant",
                    trailing = {
                        Switch(
                            checked = settings.feelingsEnabled,
                            onCheckedChange = onToggleFeelings,
                            colors = SwitchDefaults.colors(checkedTrackColor = EmotionLove)
                        )
                    },
                    onClick = { onToggleFeelings(!settings.feelingsEnabled) }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Widgets,
                    title = "Response Style",
                    subtitle = settings.responseStyle.label,
                    onClick = { showStyleDialog = true }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Look & Feel",
                    subtitle = "Orb glow ${(settings.orbGlowIntensity * 100).toInt()}% • Portrait ${if (settings.showAvatarOnHome) "On" else "Orb Only"}",
                    onClick = { showLookFeelDialog = true }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Aura Control",
                    subtitle = "Orb style: ${settings.orbStyle.label} • Edge glow & haptics",
                    showDivider = false,
                    testTag = "settings_row_aura_control",
                    onClick = { onOpenTool(SmartToolType.AURA_CONTROL) }
                )
            }

            // Section 4: CONNECTIONS & AI
            AsmaSectionHeader("CONNECTIONS & AI")
            AsmaSettingsGroup {
                AsmaSettingsRow(
                    icon = Icons.Rounded.Key,
                    title = "API Keys & Connections",
                    subtitle = "${settings.aiProvider.label} • Gemini, Groq, OpenRouter, Perplexity, Tavily, OpenAI, Claude, ElevenLabs",
                    testTag = "settings_row_api_keys",
                    onClick = onOpenApiKeys
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Discover All Tools",
                    subtitle = "Visual Lens, Translator, Deep Research, Art & Sketch",
                    testTag = "settings_row_discover",
                    onClick = { onOpenTool(SmartToolType.DISCOVER) }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Code,
                    title = "Developer Mode (3D Forge)",
                    subtitle = "Live website/app builder, preview, terminal, ZIP export",
                    accentColor = EmotionCalm,
                    testTag = "settings_row_developer_mode",
                    onClick = { onOpenTool(SmartToolType.DEVELOPER_MODE) }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.School,
                    title = "Whiteboard Teacher",
                    subtitle = "Step-by-step math & study solver on chalkboard",
                    accentColor = GuardEmerald,
                    testTag = "settings_row_whiteboard",
                    onClick = { onOpenTool(SmartToolType.WHITEBOARD_TEACHER) }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Psychology,
                    title = "World Model & Memory",
                    subtitle = "Inspect facts & preferences Asma remembers locally",
                    showDivider = false,
                    testTag = "settings_row_world_model",
                    onClick = { onOpenTool(SmartToolType.WORLD_MODEL) }
                )
            }

            // Section 5: PHONE CONTROL & GUARD
            AsmaSectionHeader("PHONE CONTROL & GUARD")
            AsmaSettingsGroup {
                AsmaSettingsRow(
                    icon = Icons.Rounded.SettingsAccessibility,
                    title = "Phone Control / Permissions",
                    subtitle = "Accessibility, overlay, lock, torch, contacts & SMS",
                    testTag = "settings_row_permissions",
                    onClick = onOpenPermissionsGuard
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Speed,
                    title = "Jarvis Mobile Mode",
                    subtitle = "Mobile-only control HUD (no PC control)",
                    accentColor = EmotionCalm,
                    testTag = "settings_row_jarvis_hud",
                    onClick = { onOpenTool(SmartToolType.JARVIS_HUD) }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Call,
                    title = "Call Assistant & Notes",
                    subtitle = if (settings.callScreeningEnabled) "Call screening On • Summaries & smart replies" else "Screen calls, summarize & read notifications",
                    testTag = "settings_row_call_assistant",
                    onClick = { onOpenTool(SmartToolType.CALL_ASSISTANT) }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Security,
                    title = "Boss / Guard Mode",
                    subtitle = if (settings.guardModeActive) "ACTIVE • Owner samples: ${settings.ownerVoiceSamples}/3" else "Off • Owner voice samples: ${settings.ownerVoiceSamples}/3",
                    accentColor = if (settings.guardModeActive) GuardEmerald else TilePurple,
                    onClick = onOpenPermissionsGuard
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Keyboard,
                    title = "Asma AI Voice Keyboard",
                    subtitle = "Enable & switch to speak-to-type in any app",
                    onClick = onOpenKeyboardSetup
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Triggers & Quick Actions",
                    subtitle = "Custom voice phrases, reminders & shortcuts",
                    showDivider = false,
                    onClick = onOpenTriggers
                )
            }

            // Section 6: PRIVACY & ABOUT
            AsmaSectionHeader("PRIVACY & ABOUT")
            AsmaSettingsGroup {
                AsmaSettingsRow(
                    icon = Icons.Rounded.Security,
                    title = "Profile, SOS & Wallpaper",
                    subtitle = "Emergency contact dial & set Asma Look wallpaper",
                    accentColor = EmotionAngry,
                    testTag = "settings_row_sos",
                    onClick = { onOpenTool(SmartToolType.SOS_EMERGENCY) }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Crash Report (Local)",
                    subtitle = "View or clear local diagnostic logs on this phone",
                    testTag = "settings_row_crash_report",
                    onClick = { onOpenTool(SmartToolType.CRASH_REPORT) }
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Replay Setup Guide",
                    subtitle = "Asma speaks step-by-step setup instructions",
                    onClick = onReplayGuide
                )
                AsmaSettingsRow(
                    icon = Icons.Rounded.Info,
                    title = "Privacy & About",
                    subtitle = "Asma AI v3.1 • Made in Pakistan • Local-only data",
                    showDivider = false,
                    testTag = "settings_row_about",
                    onClick = onShowAbout
                )
            }
        }
    }
}
