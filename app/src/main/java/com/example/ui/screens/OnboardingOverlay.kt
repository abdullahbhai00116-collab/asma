package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

/**
 * First-time spoken + on-screen step-by-step guidance overlay.
 * Appears ONLY as a dismissible card over Home (zero splash delay!).
 */
@Composable
fun OnboardingOverlay(
    onSpeakStep: (String) -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onOpenPermissionsSettings: () -> Unit,
    onComplete: () -> Unit
) {
    val steps = listOf(
        "Assalam-o-Alaikum! Main Asma AI hoon — Made in Pakistan. First, let's grant Microphone, Contacts, Camera, SMS, and Notification permissions so I can listen, call, toggle torch, and set reminders.",
        "Second, in Settings > Phone Control, you can turn on Screen Control (Accessibility), Guard Lock (Device Admin), Floating Orb, and Asma AI Voice Keyboard whenever you want.",
        "Third, my local feelings, greetings, and phone commands work instantly offline. For realistic live voice and deep AI replies, add your free Gemini, Groq, OpenRouter, or ElevenLabs key in Settings > API Keys."
    )
    var index by remember { mutableIntStateOf(0) }

    LaunchedEffect(index) {
        onSpeakStep(steps[index])
    }

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .padding(horizontal = 18.dp, vertical = 32.dp)
            .testTag("onboarding_overlay")
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SurfacePlum,
            border = BorderStroke(1.2.dp, SoftLavender.copy(alpha = 0.8f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Welcome to Asma AI (${index + 1}/${steps.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = OrbPeach
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(steps[index], style = MaterialTheme.typography.bodyLarge, color = TextWhite)
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (index == 0) {
                        Button(
                            onClick = onRequestRuntimePermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                            modifier = Modifier.weight(1f)
                        ) { Text("Grant Permissions") }
                    } else if (index == 1) {
                        OutlinedButton(
                            onClick = onOpenPermissionsSettings,
                            border = BorderStroke(1.dp, SoftLavender),
                            modifier = Modifier.weight(1f)
                        ) { Text("Open Control Setup", color = SoftLavender) }
                    }
                    Button(
                        onClick = {
                            if (index < steps.lastIndex) index++ else onComplete()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ActiveOrange),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (index < steps.lastIndex) "Next" else "Start Asma AI", color = VoidPlum)
                    }
                }
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onComplete, modifier = Modifier.testTag("onboarding_skip")) {
                        Text("Skip for now", color = TextGrey)
                    }
                }
            }
        }
    }
}
