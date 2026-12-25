package com.example.ui.screens

import android.app.WallpaperManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AsmaSettings
import com.example.engine.WhiteboardSolver
import com.example.ui.theme.*
import java.io.File

@Composable
fun WhiteboardTeacherScreen(
    onSpeakStep: (String) -> Unit,
    onBack: () -> Unit
) {
    var question by remember { mutableStateOf("2x + 6 = 14") }
    var steps by remember { mutableStateOf(WhiteboardSolver.solve("2x + 6 = 14")) }
    var visibleCount by remember { mutableIntStateOf(steps.size) }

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
            Column {
                Text("Whiteboard Teacher", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                Text("Step-by-step math & study solver", style = MaterialTheme.typography.bodyMedium, color = GuardEmerald)
            }
        }

        OutlinedTextField(
            value = question,
            onValueChange = { question = it },
            label = { Text("Enter math or study question") },
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    steps = WhiteboardSolver.solve(question)
                    visibleCount = 1
                    steps.firstOrNull()?.let { onSpeakStep(it.spokenExplanation) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GuardEmerald),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = VoidPlum)
                Text("Teach Step-by-Step", color = VoidPlum, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    if (visibleCount < steps.size) {
                        visibleCount++
                        onSpeakStep(steps[visibleCount - 1].spokenExplanation)
                    }
                },
                border = BorderStroke(1.dp, OrbGoldRing)
            ) { Text("Next", color = OrbGoldRing) }
        }

        Spacer(Modifier.height(14.dp))

        // Chalkboard / Whiteboard surface
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF10241D),
            border = BorderStroke(3.dp, Color(0xFFD2A679)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(18.dp)) {
                Text("ASMA WHITEBOARD", color = Color(0xFFFFE599), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                steps.take(visibleCount).forEach { st ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x22FFFFFF), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text("Step ${st.number}: ${st.title}", color = Color(0xFF9BE7C4), fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(st.expression, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(st.spokenExplanation, color = Color(0xFFD8F3E5), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun SosAndProfileScreen(
    settings: AsmaSettings,
    onSaveProfile: (String, String, String) -> Unit,
    onStatus: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var userName by remember(settings.userName) { mutableStateOf(settings.userName) }
    var sosName by remember(settings.sosContactName) { mutableStateOf(settings.sosContactName) }
    var sosPhone by remember(settings.sosContactPhone) { mutableStateOf(settings.sosContactPhone) }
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
            Text("Profile, SOS & Wallpaper", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
        }

        Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(userName, { userName = it }, label = { Text("Your Name") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sosName, { sosName = it }, label = { Text("SOS Emergency Contact Name") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(sosPhone, { sosPhone = it }, label = { Text("SOS Phone Number") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onSaveProfile(userName, sosName, sosPhone)
                        onStatus("Profile & SOS contact saved locally.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Profile & SOS") }
            }
        }

        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val target = sosPhone.ifBlank { "15" }
                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(target)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(dial)
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmotionAngry),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Icon(Icons.Rounded.Call, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("SOS Emergency Dial (${sosPhone.ifBlank { "15 / Pick" }})", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                try {
                    val wm = WallpaperManager.getInstance(context)
                    val bmp = BitmapFactory.decodeResource(context.resources, settings.look.imageRes)
                    if (bmp != null) {
                        wm.setBitmap(bmp)
                        onStatus("Wallpaper changed to ${settings.look.title}!")
                    }
                } catch (e: Exception) {
                    onStatus("Could not set wallpaper: ${e.message}")
                }
            },
            border = BorderStroke(1.dp, OrbGoldRing),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = OrbGoldRing)
            Spacer(Modifier.width(8.dp))
            Text("Set Current Asma Look as Wallpaper", color = OrbGoldRing)
        }
    }
}

@Composable
fun CrashReportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val file = remember { File(context.filesDir, "asma_crash_report.txt") }
    var text by remember { mutableStateOf(if (file.exists()) file.readText() else "No crashes recorded locally. Your app is running cleanly!") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Text("Local Crash Report", style = MaterialTheme.typography.headlineMedium, color = TextWhite, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                if (file.exists()) file.delete()
                text = "Crash log cleared."
            }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = TextGrey) }
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0E0A18),
            border = BorderStroke(1.dp, OutlinePurple),
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            Box(modifier = Modifier.verticalScroll(rememberScrollState()).padding(14.dp)) {
                Text(text, color = TextGrey, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }
    }
}
