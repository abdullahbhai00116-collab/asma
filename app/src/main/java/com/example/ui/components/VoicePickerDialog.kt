package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AsmaVoice
import com.example.ui.theme.*

/**
 * Exact voice picker sheet/dialog design:
 * - Large dark-purple rounded sheet over dimmed background
 * - Exact voice order: Aoede (Breezy), Kore (Firm), Zephyr (Bright), Leda (Youthful),
 *   Callirhoe (Easy-going), Autonoe (Bright), Despina (Smooth), Erinome
 * - Large purple circular play buttons to preview each voice
 * - Selected voice row is a lighter purple pill with a checkmark
 * - Bottom has ONLY two text buttons: "Cancel" and "Use <VoiceName>" (no full-width purple button)
 */
@Composable
fun VoicePickerDialog(
    currentVoice: AsmaVoice,
    isSpeaking: Boolean,
    onPreviewVoice: (AsmaVoice) -> Unit,
    onStopPreview: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmVoice: (AsmaVoice) -> Unit
) {
    var tempSelected by remember(currentVoice) { mutableStateOf(currentVoice) }
    var previewingVoice by remember { mutableStateOf<AsmaVoice?>(null) }

    Dialog(
        onDismissRequest = {
            onStopPreview()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color(0xFF1A102E),
                border = BorderStroke(1.2.dp, OutlinePurple),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .testTag("voice_picker_dialog")
            ) {
                Column(modifier = Modifier.padding(top = 22.dp, bottom = 10.dp)) {
                    Column(modifier = Modifier.padding(horizontal = 22.dp)) {
                        Text(
                            text = "Choose Asma's Voice",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap the play button to preview before choosing. Realistic live voice requires a Gemini or ElevenLabs key; otherwise your phone's voice plays.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextGrey
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 14.dp)
                    ) {
                        items(AsmaVoice.entries, key = { it.id }) { voice ->
                            val selected = voice == tempSelected
                            val playingThis = isSpeaking && previewingVoice == voice
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(
                                        if (selected) SelectedPillPlum else Color.Transparent
                                    )
                                    .clickable { tempSelected = voice }
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("voice_row_${voice.id}")
                            ) {
                                // Large purple circular play preview button
                                IconButton(
                                    onClick = {
                                        if (playingThis) {
                                            previewingVoice = null
                                            onStopPreview()
                                        } else {
                                            previewingVoice = voice
                                            onPreviewVoice(voice)
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(RoyalViolet, TilePurple)
                                            )
                                        )
                                        .testTag("voice_play_${voice.id}")
                                ) {
                                    Icon(
                                        imageVector = if (playingThis) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = "Preview ${voice.displayName}",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = voice.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextWhite,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    if (voice.displayName != "Erinome") {
                                        Text(
                                            text = voice.tone,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selected) SoftLavender else TextGrey
                                        )
                                    }
                                }

                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = TextWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Bottom bar: ONLY two text buttons — "Cancel" and "Use <Name>"
                    Row(
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp)
                    ) {
                        TextButton(
                            onClick = {
                                onStopPreview()
                                onDismiss()
                            },
                            modifier = Modifier.testTag("voice_picker_cancel")
                        ) {
                            Text(
                                text = "Cancel",
                                color = TextGrey,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                onStopPreview()
                                onConfirmVoice(tempSelected)
                            },
                            modifier = Modifier.testTag("voice_picker_confirm")
                        ) {
                            Text(
                                text = "Use ${tempSelected.displayName}",
                                color = SoftLavender,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
