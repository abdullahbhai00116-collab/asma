package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AsmaAssistantState
import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaSettings
import com.example.ui.components.AsmaAnimatedPortraitFrame
import com.example.ui.components.AsmaLivingOrb
import com.example.ui.theme.*

@Composable
fun VoiceScreen(
    settings: AsmaSettings,
    emotion: AsmaEmotion,
    assistantState: AsmaAssistantState,
    partialTranscript: String,
    lastReply: String,
    rmsLevel: Float,
    onInterruptAndListen: () -> Unit,
    onOpenVoicePicker: () -> Unit,
    onOpenMoodPicker: () -> Unit,
    onOpenLooksPicker: () -> Unit
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 22.dp)
                .padding(top = 10.dp, bottom = 114.dp)
        ) {
            Text(
                text = when (assistantState) {
                    AsmaAssistantState.LISTENING -> "Listening..."
                    AsmaAssistantState.SPEAKING -> "Speaking • Tap Asma to Stop"
                    AsmaAssistantState.THINKING -> "Thinking..."
                    AsmaAssistantState.GUARDED -> "Guard Mode Active"
                    AsmaAssistantState.IDLE -> "Asma Voice"
                },
                style = MaterialTheme.typography.titleLarge,
                color = TextWhite,
                modifier = Modifier.testTag("voice_state_label")
            )
            Text(
                text = "${settings.mood.title} • ${emotion.label} • ${settings.voice.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftLavender
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Full portrait frame with glowing rim (confirmed Phase 1 choice)
            AsmaAnimatedPortraitFrame(
                look = settings.look,
                emotion = emotion,
                assistantState = assistantState,
                glowIntensity = settings.orbGlowIntensity,
                onTap = onInterruptAndListen,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(3f / 4f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Transcript / live reply card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ContainerPlum.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, OutlinePurple),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (assistantState == AsmaAssistantState.LISTENING && partialTranscript.isNotBlank()) {
                        "\"$partialTranscript\""
                    } else {
                        lastReply
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive orb control + quick switcher pills
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                VoiceQuickPill("Mood", onOpenMoodPicker)
                AsmaLivingOrb(
                    assistantState = assistantState,
                    emotionColor = emotion.glowColor,
                    rmsLevel = rmsLevel,
                    size = 72.dp,
                    orbStyle = settings.orbStyle,
                    onClick = onInterruptAndListen,
                    modifier = Modifier.testTag("voice_screen_orb")
                )
                VoiceQuickPill("Voice", onOpenVoicePicker)
                VoiceQuickPill("Look", onOpenLooksPicker)
            }
        }
    }
}

@Composable
private fun VoiceQuickPill(label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = ElevatedPlum,
        border = BorderStroke(1.dp, OutlinePurple),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag("voice_pill_${label.lowercase()}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextWhite)
        }
    }
}
