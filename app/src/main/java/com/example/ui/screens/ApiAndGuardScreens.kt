package com.example.ui.screens

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsAccessibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AiProvider
import com.example.data.model.AsmaSettings
import com.example.service.AsmaAccessibilityService
import com.example.service.AsmaGuardAdminReceiver
import com.example.ui.components.AsmaSectionHeader
import com.example.ui.components.AsmaSettingsGroup
import com.example.ui.components.AsmaSettingsRow
import com.example.ui.theme.*

@Composable
fun ApiKeysScreen(
    settings: AsmaSettings,
    onSave: ((AsmaSettings) -> AsmaSettings) -> Unit,
    onBack: () -> Unit
) {
    var provider by remember(settings.aiProvider) { mutableStateOf(settings.aiProvider) }
    var geminiKey by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
    var geminiModel by remember(settings.geminiModel) { mutableStateOf(settings.geminiModel) }
    var groqKey by remember(settings.groqApiKey) { mutableStateOf(settings.groqApiKey) }
    var groqModel by remember(settings.groqModel) { mutableStateOf(settings.groqModel) }
    var openRouterKey by remember(settings.openRouterApiKey) { mutableStateOf(settings.openRouterApiKey) }
    var openRouterModel by remember(settings.openRouterModel) { mutableStateOf(settings.openRouterModel) }
    var elevenKey by remember(settings.elevenLabsApiKey) { mutableStateOf(settings.elevenLabsApiKey) }
    var elevenVoiceId by remember(settings.elevenLabsVoiceId) { mutableStateOf(settings.elevenLabsVoiceId) }
    var elevenEnabled by remember(settings.elevenLabsEnabled) { mutableStateOf(settings.elevenLabsEnabled) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = DeepPlum,
        unfocusedContainerColor = DeepPlum,
        focusedBorderColor = SoftLavender,
        unfocusedBorderColor = OutlinePurple,
        focusedTextColor = TextWhite,
        unfocusedTextColor = TextWhite
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 96.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Text("API Keys & Connections", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
        }

        // Honest voice notice
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ContainerPlum,
            border = BorderStroke(1.dp, OrbGoldRing.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Without an API key, Asma's local feelings, phone commands, and your phone's built-in voice work instantly. For realistic live voice and deep AI replies, add your own free Gemini, Groq, OpenRouter, or ElevenLabs key below. Keys stay strictly on this phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextWhite,
                modifier = Modifier.padding(14.dp)
            )
        }

        AsmaSectionHeader("SELECT AI PROVIDER (FREE FIRST)")
        AsmaSettingsGroup {
            AiProvider.entries.forEachIndexed { idx, p ->
                AsmaSettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = p.label,
                    subtitle = p.subtitle,
                    showDivider = idx != AiProvider.entries.lastIndex,
                    trailing = {
                        if (provider == p) Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = ActiveOrange)
                    },
                    onClick = { provider = p }
                )
            }
        }

        AsmaSectionHeader("GEMINI FREE KEY")
        Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                OutlinedTextField(geminiKey, { geminiKey = it }, label = { Text("Gemini API Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(geminiModel, { geminiModel = it }, label = { Text("Model") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
            }
        }

        AsmaSectionHeader("GROQ FREE KEY")
        Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                OutlinedTextField(groqKey, { groqKey = it }, label = { Text("Groq API Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(groqModel, { groqModel = it }, label = { Text("Model") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
            }
        }

        AsmaSectionHeader("ELEVENLABS FREE KEY (OPTIONAL VOICE)")
        Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Use ElevenLabs Voice", color = TextWhite, modifier = Modifier.weight(1f))
                    Switch(checked = elevenEnabled, onCheckedChange = { elevenEnabled = it }, colors = SwitchDefaults.colors(checkedTrackColor = RoyalViolet))
                }
                OutlinedTextField(elevenKey, { elevenKey = it }, label = { Text("ElevenLabs API Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(elevenVoiceId, { elevenVoiceId = it }, label = { Text("Voice ID") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
            }
        }

        AsmaSectionHeader("OPENROUTER FREE KEY")
        Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                OutlinedTextField(openRouterKey, { openRouterKey = it }, label = { Text("OpenRouter API Key") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(openRouterModel, { openRouterModel = it }, label = { Text("Model") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = {
                onSave {
                    it.copy(
                        aiProvider = provider,
                        geminiApiKey = geminiKey,
                        geminiModel = geminiModel,
                        groqApiKey = groqKey,
                        groqModel = groqModel,
                        openRouterApiKey = openRouterKey,
                        openRouterModel = openRouterModel,
                        elevenLabsApiKey = elevenKey,
                        elevenLabsVoiceId = elevenVoiceId,
                        elevenLabsEnabled = elevenEnabled
                    )
                }
                onBack()
            },
            colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("Save Keys Locally", color = TextWhite, fontWeight = FontWeight.Bold)
        }

        AsmaSectionHeader("STEP-BY-STEP FREE API KEY GUIDE")
        Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                Text("1. Gemini Free Key: Open Google AI Studio in your browser, create a free API key, copy it, and paste it above.", color = TextGrey, style = MaterialTheme.typography.bodyMedium)
                Text("2. Groq Free Key: Create a free account on Groq Cloud Console, generate an API key for fast Llama replies, and paste it above.", color = TextGrey, style = MaterialTheme.typography.bodyMedium)
                Text("3. ElevenLabs Free Key: Sign up for ElevenLabs free tier, copy your API key + preferred Voice ID, and toggle ElevenLabs On.", color = TextGrey, style = MaterialTheme.typography.bodyMedium)
                Text("4. OpenRouter Free Key: Generate an OpenRouter key and pick any model ending in ':free'.", color = TextGrey, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun PermissionsAndGuardScreen(
    settings: AsmaSettings,
    isEnrolling: Boolean,
    onEnrollSample: () -> Unit,
    onResetVoice: () -> Unit,
    onToggleGuard: (Boolean) -> Unit,
    onTestIntruder: () -> Unit,
    onStartOrb: () -> Unit,
    onStopOrb: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
    val adminComp = ComponentName(context, AsmaGuardAdminReceiver::class.java)
    val adminActive = dpm?.isAdminActive(adminComp) == true
    val accessActive = AsmaAccessibilityService.isRunning
    val overlayActive = Settings.canDrawOverlays(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 96.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Text("Phone Control & Guard", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
        }

        AsmaSectionHeader("BOSS / GUARD MODE")
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ContainerPlum,
            border = BorderStroke(1.dp, if (settings.guardModeActive) GuardEmerald else OutlinePurple),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = if (settings.guardModeActive) GuardEmerald else SoftLavender)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Guard Mode Protection", style = MaterialTheme.typography.titleMedium, color = TextWhite, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.guardModeActive,
                        onCheckedChange = onToggleGuard,
                        colors = SwitchDefaults.colors(checkedTrackColor = GuardEmerald)
                    )
                }
                Text(
                    text = "Owner voice enrolled: ${settings.ownerVoiceSamples}/3 recordings. Say \"Take care of my phone, I am just coming back from the washroom\" to arm Guard Mode.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextGrey
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onEnrollSample,
                        enabled = !isEnrolling,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEnrolling) "Recording..." else "Record Voice")
                    }
                    OutlinedButton(onClick = onResetVoice, border = BorderStroke(1.dp, OutlinePurple)) {
                        Text("Reset", color = TextGrey)
                    }
                }
                OutlinedButton(
                    onClick = onTestIntruder,
                    border = BorderStroke(1.dp, ActiveOrange.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Test Non-Boss Command (\"Open YouTube\")", color = ActiveOrange)
                }
            }
        }

        AsmaSectionHeader("SYSTEM PERMISSIONS")
        AsmaSettingsGroup {
            AsmaSettingsRow(
                icon = Icons.Rounded.SettingsAccessibility,
                title = "Screen Control (Accessibility)",
                subtitle = if (accessActive) "Enabled — read, tap, type, scroll, screenshot & lock" else "Tap to enable Asma AI Screen Control",
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            )
            AsmaSettingsRow(
                icon = Icons.Rounded.Security,
                title = "Guard Lock (Device Admin)",
                subtitle = if (adminActive) "Enabled — voice phone lock active" else "Tap to allow Asma AI to lock your phone",
                onClick = {
                    val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComp)
                        putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Allows Asma AI to lock the screen during Guard Mode or voice command.")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            )
            AsmaSettingsRow(
                icon = Icons.Rounded.Layers,
                title = "Floating Circular Orb",
                subtitle = if (overlayActive) "Permission granted — start/stop orb below" else "Tap to grant Display Over Other Apps",
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
            )
            AsmaSettingsRow(
                icon = Icons.Rounded.Keyboard,
                title = "Asma AI Voice Keyboard",
                subtitle = "Open Android keyboard settings to turn on",
                showDivider = false,
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onStartOrb,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("Start Orb Service") }
            OutlinedButton(
                onClick = onStopOrb,
                border = BorderStroke(1.dp, OutlinePurple),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text("Stop Orb", color = TextGrey) }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
            },
            border = BorderStroke(1.dp, SoftLavender),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("Switch Active Keyboard", color = SoftLavender) }
    }
}
