package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.MeetingNoteEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.NotificationLogEntity
import com.example.data.model.AsmaAssistantState
import com.example.data.model.AsmaSettings
import com.example.data.model.OrbStyle
import com.example.data.model.SmartToolType
import com.example.ui.components.AsmaLivingOrb
import com.example.ui.components.AsmaSectionHeader
import com.example.ui.components.AsmaSettingsGroup
import com.example.ui.components.AsmaSettingsRow
import com.example.ui.theme.*

@Composable
fun DiscoverHubScreen(
    onOpenTool: (SmartToolType) -> Unit,
    onBack: () -> Unit
) {
    val entries = listOf(
        Triple(SmartToolType.DEVELOPER_MODE, Icons.Rounded.Code, EmotionCalm),
        Triple(SmartToolType.WHITEBOARD_TEACHER, Icons.Rounded.School, GuardEmerald),
        Triple(SmartToolType.JARVIS_HUD, Icons.Rounded.Speed, EmotionCalm),
        Triple(SmartToolType.VISUAL_LENS, Icons.Rounded.Visibility, OrbPink),
        Triple(SmartToolType.TRANSLATOR, Icons.Rounded.Translate, EmotionHappy),
        Triple(SmartToolType.MISSION, Icons.Rounded.Flag, RoyalViolet),
        Triple(SmartToolType.TARGET, Icons.Rounded.TrackChanges, ActiveOrange),
        Triple(SmartToolType.DEEP_RESEARCH, Icons.Rounded.Search, SoftLavender),
        Triple(SmartToolType.IMAGE_SEARCH, Icons.Rounded.AutoAwesome, EmotionCalm),
        Triple(SmartToolType.CREATE_ART, Icons.Rounded.Palette, OrbPink),
        Triple(SmartToolType.SKETCH_BOARD, Icons.Rounded.Brush, OrbPeach),
        Triple(SmartToolType.MEETING_NOTES, Icons.Rounded.NoteAlt, EmotionProud),
        Triple(SmartToolType.WORLD_MODEL, Icons.Rounded.Psychology, RoyalViolet),
        Triple(SmartToolType.CALL_ASSISTANT, Icons.Rounded.Call, GuardEmerald),
        Triple(SmartToolType.AURA_CONTROL, Icons.Rounded.AutoAwesome, OrbGoldRing),
        Triple(SmartToolType.IDEAS, Icons.Rounded.Lightbulb, EmotionHappy),
        Triple(SmartToolType.REMINDERS, Icons.Rounded.NotificationsActive, ActiveOrange),
        Triple(SmartToolType.TRIGGERS, Icons.Rounded.Security, SoftLavender),
        Triple(SmartToolType.DAILY_INSIGHT, Icons.Rounded.AutoAwesome, OrbGoldRing),
        Triple(SmartToolType.SOS_EMERGENCY, Icons.Rounded.Call, EmotionAngry),
        Triple(SmartToolType.CRASH_REPORT, Icons.Rounded.BugReport, TextGrey)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Column {
                Text("Discover All Tools", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                Text("Every AI capability & mobile mode in one place", style = MaterialTheme.typography.bodyMedium, color = TextGrey)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                pair.forEach { (tool, icon, tint) ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = ContainerPlum,
                        border = BorderStroke(1.dp, OutlinePurple),
                        modifier = Modifier.weight(1f).clickable { onOpenTool(tool) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.2f))
                            ) {
                                Icon(icon, contentDescription = tool.title, tint = tint, modifier = Modifier.size(22.dp))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(tool.title, style = MaterialTheme.typography.titleMedium, color = TextWhite, maxLines = 1)
                            Text(tool.subtitle, style = MaterialTheme.typography.labelSmall, color = TextGrey, maxLines = 1)
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun JarvisHudScreen(
    settings: AsmaSettings,
    onQuickCommand: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Column {
                Text("Jarvis Mobile Mode", style = MaterialTheme.typography.headlineMedium, color = EmotionCalm)
                Text("Mobile-only control HUD • No PC control", style = MaterialTheme.typography.bodyMedium, color = TextGrey)
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0E1B2A),
            border = BorderStroke(1.2.dp, EmotionCalm.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("STATUS: ONLINE", style = MaterialTheme.typography.labelMedium, color = GuardEmerald)
                Text("Voice Engine: ${settings.voice.label} • Wake: \"${settings.wakeWord}\"", color = TextWhite)
                Text("Guard Mode: ${if (settings.guardModeActive) "ARMED" else "STANDBY"}", color = if (settings.guardModeActive) GuardEmerald else SoftLavender)
            }
        }

        AsmaSectionHeader("MOBILE CONTROLS")
        val actions = listOf(
            Triple("Torch", Icons.Rounded.FlashlightOn) { onToggleTorch() },
            Triple("Volume +", Icons.Rounded.VolumeUp) { onQuickCommand("volume up") },
            Triple("Volume -", Icons.Rounded.VolumeUp) { onQuickCommand("volume down") },
            Triple("Wi-Fi", Icons.Rounded.Wifi) { onQuickCommand("wifi") },
            Triple("Bluetooth", Icons.Rounded.Speed) { onQuickCommand("bluetooth") },
            Triple("Screenshot", Icons.Rounded.Screenshot) { onQuickCommand("screenshot") },
            Triple("Read Screen", Icons.Rounded.Visibility) { onQuickCommand("read screen") },
            Triple("Lock Phone", Icons.Rounded.Lock) { onQuickCommand("mobile band kar do") }
        )
        actions.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                pair.forEach { (label, icon, act) ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ContainerPlum,
                        border = BorderStroke(1.dp, EmotionCalm.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f).clickable(onClick = act)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                            Icon(icon, contentDescription = label, tint = EmotionCalm)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(label, color = TextWhite, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuraControlScreen(
    settings: AsmaSettings,
    onUpdateOrbStyle: (OrbStyle) -> Unit,
    onUpdateGlow: (Float) -> Unit,
    onToggleEdgeGlow: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAvatar: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Text("Aura Control", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
        }

        Spacer(modifier = Modifier.height(10.dp))
        AsmaLivingOrb(
            assistantState = AsmaAssistantState.SPEAKING,
            emotionColor = OrbPink,
            size = 128.dp,
            orbStyle = settings.orbStyle
        )
        Spacer(modifier = Modifier.height(14.dp))

        AsmaSectionHeader("ORB STYLE", modifier = Modifier.align(Alignment.Start))
        AsmaSettingsGroup {
            OrbStyle.entries.forEachIndexed { i, style ->
                AsmaSettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = style.label,
                    subtitle = style.subtitle,
                    showDivider = i != OrbStyle.entries.lastIndex,
                    trailing = {
                        if (settings.orbStyle == style) Text("Active", color = ActiveOrange, fontWeight = FontWeight.Bold)
                    },
                    onClick = { onUpdateOrbStyle(style) }
                )
            }
        }

        AsmaSectionHeader("LIGHTING & FEEDBACK", modifier = Modifier.align(Alignment.Start))
        AsmaSettingsGroup {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Glow Intensity (${(settings.orbGlowIntensity * 100).toInt()}%)", color = TextWhite)
                Slider(
                    value = settings.orbGlowIntensity,
                    onValueChange = onUpdateGlow,
                    valueRange = 0.25f..1f,
                    colors = SliderDefaults.colors(thumbColor = OrbGoldRing, activeTrackColor = RoyalViolet)
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Edge Glow while Listening", color = TextWhite, modifier = Modifier.weight(1f))
                    Switch(checked = settings.edgeGlowEnabled, onCheckedChange = onToggleEdgeGlow, colors = SwitchDefaults.colors(checkedTrackColor = OrbPink))
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Haptic Touch Feedback", color = TextWhite, modifier = Modifier.weight(1f))
                    Switch(checked = settings.hapticsEnabled, onCheckedChange = onToggleHaptics, colors = SwitchDefaults.colors(checkedTrackColor = RoyalViolet))
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Show Portrait on Home", color = TextWhite, modifier = Modifier.weight(1f))
                    Switch(checked = settings.showAvatarOnHome, onCheckedChange = onToggleAvatar, colors = SwitchDefaults.colors(checkedTrackColor = RoyalViolet))
                }
            }
        }
    }
}

@Composable
fun CallAssistantAndNotesScreen(
    settings: AsmaSettings,
    notes: List<MeetingNoteEntity>,
    notifications: List<NotificationLogEntity>,
    onToggleScreening: (Boolean) -> Unit,
    onAddNote: (String, String, String) -> Unit,
    onDeleteNote: (MeetingNoteEntity) -> Unit,
    onClearNotifs: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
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
            .padding(bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Text("Call Assistant & Notes", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
        }

        Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Call Screening Assistant", color = TextWhite, modifier = Modifier.weight(1f))
                    Switch(checked = settings.callScreeningEnabled, onCheckedChange = onToggleScreening)
                }
                OutlinedButton(
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                    border = BorderStroke(1.dp, SoftLavender),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Enable Notification Reader & Smart Reply", color = SoftLavender) }
            }
        }

        AsmaSectionHeader("SAVE MEETING / CALL NOTE")
        Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(noteTitle, { noteTitle = it }, label = { Text("Title") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(noteBody, { noteBody = it }, label = { Text("Transcript / key points") }, minLines = 2, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (noteTitle.isNotBlank() || noteBody.isNotBlank()) {
                            onAddNote("MEETING", noteTitle.ifBlank { "Quick Note" }, noteBody)
                            noteTitle = ""
                            noteBody = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Summarize & Save Note") }
            }
        }

        AsmaSectionHeader("RECENT NOTES (${notes.size})")
        notes.forEach { n ->
            Surface(shape = RoundedCornerShape(18.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${n.category} • ${n.title}", color = OrbPeach, fontWeight = FontWeight.SemiBold)
                        Text(n.summary, color = TextWhite, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { onDeleteNote(n) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextGrey) }
                }
            }
        }

        if (notifications.isNotEmpty()) {
            AsmaSectionHeader("NOTIFICATIONS & SMART REPLIES")
            notifications.take(10).forEach { nl ->
                Surface(shape = RoundedCornerShape(16.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${nl.appName} • ${nl.sender}", color = SoftLavender, style = MaterialTheme.typography.labelLarge)
                        Text(nl.content, color = TextWhite, style = MaterialTheme.typography.bodyMedium)
                        if (nl.smartReply.isNotBlank()) {
                            Text("Smart replies: ${nl.smartReply}", color = GuardEmerald, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            OutlinedButton(onClick = onClearNotifs, border = BorderStroke(1.dp, OutlinePurple)) {
                Text("Clear Notification Logs", color = TextGrey)
            }
        }
    }
}

@Composable
fun WorldModelScreen(
    settings: AsmaSettings,
    memories: List<MemoryEntity>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Column {
                Text("World Model & Memory", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                Text("What Asma remembers locally about you", style = MaterialTheme.typography.bodyMedium, color = SoftLavender)
            }
        }

        Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OrbGoldRing), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("User: ${settings.userName.ifBlank { "Not introduced yet (say \"My name is...\")" }}", color = TextWhite, fontWeight = FontWeight.SemiBold)
                Text("Preferred Mood: ${settings.mood.title} • Look: ${settings.look.title}", color = TextGrey)
                Text("Daily Insight: ${settings.dailyInsightText}", color = SoftLavender, style = MaterialTheme.typography.bodyMedium)
            }
        }

        AsmaSectionHeader("SAVED FACTS & PREFERENCES (${memories.size})")
        if (memories.isEmpty()) {
            Text("No facts saved yet. Chat naturally and Asma will learn your name, likes, and notes locally.", color = TextGrey)
        } else {
            memories.forEach { m ->
                Surface(shape = RoundedCornerShape(16.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(m.keyLabel, color = OrbPeach, style = MaterialTheme.typography.labelLarge)
                        Text(m.valueText, color = TextWhite, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
