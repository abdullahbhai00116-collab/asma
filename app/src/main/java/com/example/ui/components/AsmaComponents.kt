package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AsmaAssistantState
import com.example.data.model.AsmaEmotion
import com.example.data.model.AsmaLook
import com.example.data.model.OrbStyle
import com.example.ui.theme.*

enum class AsmaTab(val route: String, val label: String) {
    HOME("home", "Home"),
    CHAT("chat", "Chat"),
    VOICE("voice", "Voice"),
    HISTORY("history", "History"),
    SETTINGS("settings", "Settings")
}

@Composable
fun AsmaEdgeGlowOverlay(
    visible: Boolean,
    glowColor: Color,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val transition = rememberInfiniteTransition(label = "edgeGlow")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "edgeAlpha"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val stroke = (5.dp).toPx()
        drawRoundRect(
            brush = Brush.sweepGradient(
                colors = listOf(glowColor.copy(alpha = alpha), OrbPeach.copy(alpha = alpha * 0.8f), RoyalViolet.copy(alpha = alpha), glowColor.copy(alpha = alpha))
            ),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            style = Stroke(width = stroke)
        )
    }
}

@Composable
fun AsmaAtmosphericBackground(
    accentColor: Color = RoyalViolet,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(700),
        label = "bgAccent"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(VoidPlum, DeepPlum, Color(0xFF150C26), VoidPlum)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(animatedAccent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.24f),
                        radius = size.width * 0.9f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.24f),
                    radius = size.width * 0.9f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(OrbPink.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.78f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.78f),
                    radius = size.width * 0.65f
                )
            },
        content = content
    )
}

/**
 * Full portrait frame with glowing rim (confirmed Phase 1 preference).
 * 3D-style gentle floating, breathing scale, slight tilt, emotion glow aura,
 * faster pulse while speaking/listening, and tap-to-interrupt ("Tokna").
 */
@Composable
fun AsmaAnimatedPortraitFrame(
    look: AsmaLook,
    emotion: AsmaEmotion,
    assistantState: AsmaAssistantState,
    glowIntensity: Float,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {}
) {
    val isActive = assistantState == AsmaAssistantState.LISTENING || assistantState == AsmaAssistantState.SPEAKING
    val pulseDuration = when (assistantState) {
        AsmaAssistantState.SPEAKING -> 620
        AsmaAssistantState.LISTENING -> 820
        AsmaAssistantState.THINKING -> 1150
        AsmaAssistantState.GUARDED -> 1400
        AsmaAssistantState.IDLE -> 2800
    }

    val transition = rememberInfiniteTransition(label = "asmaPortrait")
    val breathScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isActive) 1.035f else 1.016f,
        animationSpec = infiniteRepeatable(
            animation = tween(pulseDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )
    val floatY by transition.animateFloat(
        initialValue = if (isActive) -7f else -4f,
        targetValue = if (isActive) 7f else 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 1800 else 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val tiltZ by transition.animateFloat(
        initialValue = look.baseTiltDeg - if (isActive) 1.6f else 0.7f,
        targetValue = look.baseTiltDeg + if (isActive) 1.6f else 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 2200 else 4400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tiltZ"
    )
    val auraPulse by transition.animateFloat(
        initialValue = 0.48f,
        targetValue = if (isActive) 0.96f else 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(pulseDuration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraPulse"
    )

    val rimColor by animateColorAsState(
        targetValue = when (assistantState) {
            AsmaAssistantState.GUARDED -> GuardEmerald
            AsmaAssistantState.LISTENING -> OrbPink
            AsmaAssistantState.THINKING -> SoftLavender
            AsmaAssistantState.SPEAKING -> emotion.glowColor
            AsmaAssistantState.IDLE -> emotion.glowColor.copy(alpha = 0.85f)
        },
        animationSpec = tween(420),
        label = "rimColor"
    )

    val previewPainter = if (LocalInspectionMode.current) painterResource(look.imageRes) else null
    val shape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                translationY = floatY
                scaleX = breathScale
                scaleY = breathScale
                rotationZ = tiltZ
            }
            .drawBehind {
                // Multi-layered soft outer rim glow
                val g = glowIntensity.coerceIn(0.2f, 1f) * auraPulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(rimColor.copy(alpha = 0.52f * g), Color.Transparent),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * 0.68f
                    ),
                    radius = size.maxDimension * 0.68f
                )
            }
            .clip(shape)
            .border(
                width = if (isActive) 2.5.dp else 1.75.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        rimColor.copy(alpha = 0.95f),
                        OrbGoldRing.copy(alpha = 0.75f),
                        look.auraColor.copy(alpha = 0.88f)
                    )
                ),
                shape = shape
            )
            .background(SurfacePlum)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = rimColor.copy(alpha = 0.3f)),
                role = Role.Button,
                onClickLabel = "Tap Asma to interrupt and listen",
                onClick = onTap
            )
            .semantics {
                contentDescription = "Asma AI look ${look.title}, emotion ${emotion.label}. Tap to stop speaking and listen."
            }
            .testTag("asma_portrait_frame")
    ) {
        AsyncImage(
            model = look.imageRes,
            contentDescription = "Asma AI ${look.title}",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .aspectRatio(3f / 4f)
        )
        // Subtle inner rim vignette so text badges always remain crisp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, VoidPlum.copy(alpha = 0.72f))
                    )
                )
        )
    }
}

/**
 * Pure glowing peach/pink orb with thin gold ring — NO mic icon or cartoon rings!
 */
@Composable
fun AsmaLivingOrb(
    assistantState: AsmaAssistantState,
    emotionColor: Color = OrbPink,
    rmsLevel: Float = 0f,
    size: Dp = 64.dp,
    orbStyle: OrbStyle = OrbStyle.CLASSIC,
    modifier: Modifier = Modifier,
    showOuterHalo: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val active = assistantState == AsmaAssistantState.LISTENING ||
        assistantState == AsmaAssistantState.SPEAKING ||
        assistantState == AsmaAssistantState.THINKING

    val speedMs = when (assistantState) {
        AsmaAssistantState.SPEAKING -> 580
        AsmaAssistantState.LISTENING -> 760
        AsmaAssistantState.THINKING -> 1050
        AsmaAssistantState.GUARDED -> 1300
        AsmaAssistantState.IDLE -> 2400
    }

    val transition = rememberInfiniteTransition(label = "livingOrb")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f + (rmsLevel * 0.12f),
        animationSpec = infiniteRepeatable(tween(speedMs, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orbPulse"
    )
    val shimmer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (active) 2200 else 5000, easing = LinearEasing), RepeatMode.Restart),
        label = "orbShimmer"
    )

    val coreColor by animateColorAsState(
        targetValue = when (assistantState) {
            AsmaAssistantState.GUARDED -> GuardEmerald
            AsmaAssistantState.THINKING -> RoyalViolet
            AsmaAssistantState.SPEAKING -> emotionColor
            else -> OrbPink
        },
        animationSpec = tween(420),
        label = "orbCoreColor"
    )

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(bounded = false, radius = size * 0.65f, color = OrbPeach.copy(alpha = 0.4f)),
            role = Role.Button,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .then(clickableMod)
            .semantics {
                contentDescription = "Asma AI living orb, status ${assistantState.name.lowercase()}"
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = if (active) pulse else 1f + (pulse - 1f) * 0.45f
                    scaleY = if (active) pulse else 1f + (pulse - 1f) * 0.45f
                }
        ) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            if (showOuterHalo) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(coreColor.copy(alpha = if (active) 0.55f else 0.34f), Color.Transparent),
                        center = center,
                        radius = r * 1.45f
                    ),
                    radius = r * 1.45f,
                    center = center
                )
            }

            // Luminous sphere customized by OrbStyle (Classic / Energy / Neon)
            val hx = center.x + (kotlin.math.cos(shimmer * 6.283f).toFloat() * r * 0.16f)
            val hy = center.y - r * 0.24f + (kotlin.math.sin(shimmer * 6.283f).toFloat() * r * 0.08f)
            val sphereColors = when (orbStyle) {
                OrbStyle.CLASSIC -> listOf(Color(0xFFFFE4D6), OrbPeach, coreColor, Color(0xFF7B3FA8))
                OrbStyle.ENERGY -> listOf(Color.White, Color(0xFFFFB733), OrbPink, RoyalViolet)
                OrbStyle.NEON -> listOf(Color(0xFFD6FFFF), Color(0xFF2AC9C9), RoyalViolet, Color(0xFFFF4D9E))
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = sphereColors,
                    center = Offset(hx, hy),
                    radius = r * 1.18f
                ),
                radius = r * 0.88f,
                center = center
            )

            // Soft glass specular glint
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.52f), Color.Transparent),
                    center = Offset(center.x - r * 0.26f, center.y - r * 0.3f),
                    radius = r * 0.38f
                ),
                radius = r * 0.38f,
                center = Offset(center.x - r * 0.26f, center.y - r * 0.3f)
            )

            // Thin gold ring
            drawCircle(
                color = OrbGoldRing.copy(alpha = 0.92f),
                radius = r * 0.92f,
                center = center,
                style = Stroke(width = (1.6.dp).toPx())
            )
        }
    }
}

/**
 * Floating rounded pill bottom navigation:
 * Home | Chat | Raised Peach/Pink Glowing Orb with Thin Gold Ring | History | Settings
 * Selected tab uses orange highlight with an orange underline below it.
 */
@Composable
fun AsmaFloatingBottomBar(
    currentTab: AsmaTab,
    assistantState: AsmaAssistantState,
    emotionColor: Color,
    orbStyle: OrbStyle = OrbStyle.CLASSIC,
    onSelectTab: (AsmaTab) -> Unit,
    onOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(86.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // Pill bar container
            Surface(
                shape = RoundedCornerShape(34.dp),
                color = Color(0xE81A112E),
                border = BorderStroke(1.dp, OutlinePurple.copy(alpha = 0.85f)),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .align(Alignment.BottomCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomNavItem(
                        tab = AsmaTab.HOME,
                        selected = currentTab == AsmaTab.HOME,
                        selectedIcon = Icons.Rounded.Home,
                        unselectedIcon = Icons.Outlined.Home,
                        onClick = { onSelectTab(AsmaTab.HOME) },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavItem(
                        tab = AsmaTab.CHAT,
                        selected = currentTab == AsmaTab.CHAT,
                        selectedIcon = Icons.Rounded.ChatBubble,
                        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
                        onClick = { onSelectTab(AsmaTab.CHAT) },
                        modifier = Modifier.weight(1f)
                    )
                    // Space reserved for raised center orb
                    Spacer(modifier = Modifier.width(74.dp))
                    BottomNavItem(
                        tab = AsmaTab.HISTORY,
                        selected = currentTab == AsmaTab.HISTORY,
                        selectedIcon = Icons.Rounded.History,
                        unselectedIcon = Icons.Outlined.History,
                        onClick = { onSelectTab(AsmaTab.HISTORY) },
                        modifier = Modifier.weight(1f)
                    )
                    BottomNavItem(
                        tab = AsmaTab.SETTINGS,
                        selected = currentTab == AsmaTab.SETTINGS,
                        selectedIcon = Icons.Rounded.Settings,
                        unselectedIcon = Icons.Outlined.Settings,
                        onClick = { onSelectTab(AsmaTab.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Raised peach/pink glowing orb with thin gold ring (no mic icon / no cartoon rings)
            AsmaLivingOrb(
                assistantState = assistantState,
                emotionColor = emotionColor,
                size = 66.dp,
                orbStyle = orbStyle,
                onClick = onOrbClick,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 2.dp)
                    .shadow(16.dp, CircleShape, ambientColor = OrbPink, spotColor = OrbPeach)
                    .testTag("bottom_nav_orb")
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    tab: AsmaTab,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = ActiveOrange
    val tint = if (selected) activeColor else TextGrey.copy(alpha = 0.78f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = activeColor.copy(alpha = 0.2f)),
                role = Role.Tab,
                onClick = onClick
            )
            .testTag("nav_tab_${tab.route}")
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(23.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 20.dp else 0.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) activeColor else Color.Transparent)
        )
    }
}

/**
 * Sparkle section header matching the exact Settings aesthetic ("HOW SHE SOUNDS", "LISTENING", etc.).
 */
@Composable
fun AsmaSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = SoftLavender,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = SoftLavender,
            letterSpacing = 1.4.sp
        )
    }
}

/**
 * ONE large dark rounded container holding all rows in a Settings section with a thin purple outline.
 */
@Composable
fun AsmaSettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = ContainerPlum.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, OutlinePurple),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun AsmaSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    showDivider: Boolean = true,
    accentColor: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    testTag: String = "",
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = SoftLavender.copy(alpha = 0.16f)),
                    onClick = onClick
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accentColor ?: TilePurple,
                                (accentColor ?: TilePurpleDeep).copy(alpha = 0.85f)
                            )
                        )
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextGrey,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (trailing != null) {
                trailing()
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextGrey,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = SubtleDivider,
                thickness = 1.dp,
                modifier = Modifier.padding(start = 74.dp, end = 16.dp)
            )
        }
    }
}
