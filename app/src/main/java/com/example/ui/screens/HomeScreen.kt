package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AsmaAssistantState
import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaSettings
import com.example.data.model.SmartToolType
import com.example.ui.components.AsmaAnimatedPortraitFrame
import com.example.ui.components.AsmaLivingOrb
import com.example.ui.components.AsmaSectionHeader
import com.example.ui.theme.*

@Composable
fun HomeScreen(
    settings: AsmaSettings,
    emotion: AsmaEmotion,
    assistantState: AsmaAssistantState,
    lastReply: String,
    rmsLevel: Float,
    onTapAsma: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenLooks: () -> Unit,
    onQuickCommand: (String) -> Unit,
    onToggleTorch: () -> Unit,
    onOpenTool: (SmartToolType) -> Unit
) {
    val scroll = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 124.dp)
        ) {
            // Instant opening branding: large "Asma AI" + "Made in Pakistan"
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 38.sp,
                    brush = Brush.linearGradient(listOf(TextWhite, OrbPeach, SoftLavender))
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("home_title_asma")
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.made_in_pakistan),
                style = MaterialTheme.typography.labelMedium,
                color = OrbGoldRing,
                letterSpacing = 1.8.sp,
                modifier = Modifier.testTag("home_made_in_pakistan")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Mood / Emotion / Guard status pill
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (settings.guardModeActive) "Guard Mode Active" else "${settings.mood.title} • ${emotion.label}",
                    dotColor = if (settings.guardModeActive) GuardEmerald else emotion.glowColor
                )
                StatusPill(
                    text = settings.look.title,
                    dotColor = settings.look.auraColor,
                    onClick = onOpenLooks
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Full portrait frame with glowing rim (confirmed preference!)
            if (settings.showAvatarOnHome) {
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(3f / 4f)
                ) {
                    AsmaAnimatedPortraitFrame(
                        look = settings.look,
                        emotion = emotion,
                        assistantState = assistantState,
                        glowIntensity = settings.orbGlowIntensity,
                        onTap = onTapAsma,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Subtle bottom caption inside portrait vignette
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        AsmaLivingOrb(
                            assistantState = assistantState,
                            emotionColor = emotion.glowColor,
                            rmsLevel = rmsLevel,
                            size = 42.dp,
                            orbStyle = settings.orbStyle,
                            showOuterHalo = false,
                            onClick = onOpenVoice
                        )
                        Text(
                            text = when (assistantState) {
                                AsmaAssistantState.LISTENING -> "Listening to you..."
                                AsmaAssistantState.SPEAKING -> "Tap me to interrupt"
                                AsmaAssistantState.THINKING -> "Thinking..."
                                AsmaAssistantState.GUARDED -> "Guarding your phone"
                                AsmaAssistantState.IDLE -> "Say \"${settings.wakeWord}\" or tap me"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(20.dp))
                AsmaLivingOrb(
                    assistantState = assistantState,
                    emotionColor = emotion.glowColor,
                    rmsLevel = rmsLevel,
                    size = 170.dp,
                    orbStyle = settings.orbStyle,
                    onClick = onTapAsma
                )
                Spacer(modifier = Modifier.height(20.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Latest spoken/local reply preview card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ContainerPlum.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, OutlinePurple.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenVoice)
            ) {
                Text(
                    text = lastReply,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }

            // Quick Actions row
            AsmaSectionHeader(title = "QUICK ACTIONS", modifier = Modifier.align(Alignment.Start))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    QuickActionChip("Torch", Icons.Rounded.FlashlightOn, EmotionHappy, onToggleTorch)
                }
                item {
                    QuickActionChip(
                        if (settings.guardModeActive) "Guard On" else "Guard Phone",
                        Icons.Rounded.Security,
                        if (settings.guardModeActive) GuardEmerald else RoyalViolet
                    ) { onQuickCommand(if (settings.guardModeActive) "guard mode off" else "take care of my phone") }
                }
                item {
                    QuickActionChip("Read Screen", Icons.Rounded.Visibility, EmotionCalm) {
                        onQuickCommand("read screen")
                    }
                }
                item {
                    QuickActionChip("Looks (10)", Icons.Rounded.Palette, OrbPink, onOpenLooks)
                }
                item {
                    QuickActionChip("Remind Me", Icons.Rounded.NotificationsActive, ActiveOrange) {
                        onOpenTool(SmartToolType.REMINDERS)
                    }
                }
            }

            // Smart Tools Grid
            AsmaSectionHeader(title = "ASMA STUDIO & DISCOVER", modifier = Modifier.align(Alignment.Start))
            val tools = buildList {
                add(SmartToolType.DEVELOPER_MODE to Icons.Rounded.Code)
                add(SmartToolType.WHITEBOARD_TEACHER to Icons.Rounded.School)
                add(SmartToolType.DISCOVER to Icons.Rounded.AutoAwesome)
                add(SmartToolType.JARVIS_HUD to Icons.Rounded.Security)
                add(SmartToolType.VISUAL_LENS to Icons.Rounded.Visibility)
                add(SmartToolType.TRANSLATOR to Icons.Rounded.Translate)
                if (settings.missionModeEnabled) add(SmartToolType.MISSION to Icons.Rounded.Flag)
                if (settings.targetModeEnabled) add(SmartToolType.TARGET to Icons.Rounded.TrackChanges)
                add(SmartToolType.SKETCH_BOARD to Icons.Rounded.Brush)
                add(SmartToolType.CREATE_ART to Icons.Rounded.Palette)
                add(SmartToolType.DEEP_RESEARCH to Icons.Rounded.Search)
                add(SmartToolType.IDEAS to Icons.Rounded.Lightbulb)
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tools.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { (tool, icon) ->
                            ToolTileCard(
                                title = tool.title,
                                subtitle = tool.subtitle,
                                icon = icon,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenTool(tool) }
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    dotColor: Color,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = CircleShape,
        color = ContainerPlum.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, OutlinePurple.copy(alpha = 0.8f)),
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = TextWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ContainerPlum,
        border = BorderStroke(1.dp, OutlinePurple),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag("quick_action_${label.lowercase().replace(" ", "_")}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = TextWhite)
        }
    }
}

@Composable
private fun ToolTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ContainerPlum.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, OutlinePurple.copy(alpha = 0.8f)),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("tool_card_${title.lowercase().replace(" ", "_")}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(TilePurple, TilePurpleDeep)))
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextWhite,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
