package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.example.data.model.AsmaAssistantState
import com.example.data.model.AsmaSettings
import com.example.engine.DevLogCard
import com.example.engine.DevProject
import com.example.engine.DevStage
import com.example.engine.DeveloperEngine
import com.example.ui.components.AsmaLivingOrb
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlin.math.cos
import kotlin.math.sin

private enum class DevTab(val label: String) {
    FORGE("3D Forge"),
    FILES("Code"),
    PREVIEW("Preview"),
    TERMINAL("Terminal"),
    TOOLS("Tools"),
    PROJECTS("Projects")
}

@Composable
fun DeveloperModeScreen(
    settings: AsmaSettings,
    initialPrompt: String = "Ek cafe ki animated website banao",
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(DevTab.FORGE) }
    var prompt by remember { mutableStateOf(initialPrompt) }
    var voiceEditInput by remember { mutableStateOf("") }
    var fullScreenPreview by remember { mutableStateOf(false) }

    var project by remember { mutableStateOf(DeveloperEngine.generateScaffoldProject(initialPrompt)) }
    var selectedFileIdx by remember { mutableIntStateOf(0) }
    var logs by remember { mutableStateOf(DeveloperEngine.buildPlannedLogCards(initialPrompt, project.stack)) }
    var activeStage by remember { mutableStateOf(DevStage.FINISHING) }
    var isBuilding by remember { mutableStateOf(false) }
    var savedProjects by remember { mutableStateOf(DeveloperEngine.listSavedProjects(context)) }
    var terminalText by remember { mutableStateOf("[asma-forge] Ready. Say or type a website/app prompt to forge live.\n") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = DeepPlum,
        unfocusedContainerColor = DeepPlum,
        focusedBorderColor = SoftLavender,
        unfocusedBorderColor = OutlinePurple,
        focusedTextColor = TextWhite,
        unfocusedTextColor = TextWhite
    )

    fun startBuild(buildPrompt: String) {
        if (buildPrompt.isBlank() || isBuilding) return
        scope.launch {
            isBuilding = true
            activeTab = DevTab.FORGE
            val built = DeveloperEngine.generateScaffoldProject(buildPrompt)
            val planned = DeveloperEngine.buildPlannedLogCards(buildPrompt, built.stack)
            logs = emptyList()
            terminalText += "\n$ forge build \"${buildPrompt.trim()}\" (${built.stack})\n"
            for (card in planned) {
                activeStage = card.stage
                logs = logs + card
                terminalText += "[${card.timestamp}] [${card.stage.label}] ${card.title}\n"
                delay(180L)
            }
            project = built
            selectedFileIdx = 0
            DeveloperEngine.saveProject(context, built)
            savedProjects = DeveloperEngine.listSavedProjects(context)
            terminalText += "Saved to private storage: asma_dev_projects/${built.id}\n"
            isBuilding = false
            onSpeak("Maine ${built.name} bana di hai! Preview open karke dekhein ya color change karne ke liye bolein.")
        }
    }

    fun applyEdit(instruction: String) {
        if (instruction.isBlank()) return
        val res = DeveloperEngine.applyVoiceEdit(project, instruction)
        project = res.project
        logs = logs + res.logCard
        terminalText += "[edit] ${res.logCard.detail}\n"
        DeveloperEngine.saveProject(context, res.project)
        savedProjects = DeveloperEngine.listSavedProjects(context)
        voiceEditInput = ""
        onSpeak(res.spokenReply)
    }

    if (fullScreenPreview) {
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            SafeHtmlPreview(html = DeveloperEngine.getPreviewHtml(project), modifier = Modifier.fillMaxSize())
            Surface(
                shape = CircleShape,
                color = VoidPlum.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, OrbGoldRing),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .clickable { fullScreenPreview = false }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Icon(Icons.Rounded.FullscreenExit, contentDescription = "Exit full screen", tint = TextWhite)
                    Spacer(Modifier.width(4.dp))
                    Text("Exit", color = TextWhite)
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 14.dp)
            .padding(bottom = 16.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Developer Mode • 3D Forge", style = MaterialTheme.typography.titleLarge, color = TextWhite)
                Text("Senior Dev & Teacher • Asma AI", style = MaterialTheme.typography.labelMedium, color = OrbGoldRing)
            }
            AsmaLivingOrb(
                assistantState = if (isBuilding) AsmaAssistantState.THINKING else AsmaAssistantState.IDLE,
                emotionColor = if (isBuilding) EmotionCalm else OrbPink,
                size = 42.dp,
                orbStyle = settings.orbStyle
            )
        }

        // Prompt bar
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text("Ek cafe ki animated website banao...", color = TextMuted) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f).testTag("dev_prompt_input")
            )
            Button(
                onClick = { startBuild(prompt) },
                enabled = !isBuilding,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                modifier = Modifier.height(52.dp).testTag("dev_build_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = "Build")
            }
        }

        Spacer(Modifier.height(8.dp))

        // Tab strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            DevTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label, maxLines = 1) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        when (activeTab) {
            DevTab.FORGE -> {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Live 3D rotating hologram forge canvas
                    Forge3DViewport(
                        activeStage = activeStage,
                        isBuilding = isBuilding,
                        projectName = project.name,
                        accentHex = project.accentHex
                    )

                    // Stage progress chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        DevStage.entries.forEach { st ->
                            val reached = st.ordinal <= activeStage.ordinal
                            Surface(
                                shape = CircleShape,
                                color = if (reached) SelectedPillPlum else ContainerPlum,
                                border = BorderStroke(1.dp, if (reached) OrbGoldRing else OutlinePurple)
                            ) {
                                Text(st.label, color = if (reached) TextWhite else TextGrey, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    // Senior developer teacher summary
                    if (project.teacherSummary.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ContainerPlum,
                            border = BorderStroke(1.dp, OrbGoldRing.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Asma (Senior Dev & Teacher)", style = MaterialTheme.typography.labelLarge, color = OrbGoldRing)
                                Spacer(Modifier.height(4.dp))
                                Text(project.teacherSummary, style = MaterialTheme.typography.bodyMedium, color = TextWhite)
                            }
                        }
                    }

                    // Live stream log cards
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val (fixedProj, checkLogs) = DeveloperEngine.inspectAndAutoFix(project)
                                project = fixedProj
                                logs = checkLogs + logs
                                terminalText += checkLogs.joinToString("\n") { "[${it.status}] ${it.title}: ${it.detail}" } + "\n"
                            },
                            border = BorderStroke(1.dp, GuardEmerald),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.BugReport, contentDescription = null, tint = GuardEmerald, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Check & Fix", color = GuardEmerald)
                        }
                        Button(
                            onClick = { activeTab = DevTab.PREVIEW },
                            colors = ButtonDefaults.buttonColors(containerColor = OrbPink),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Live Preview", color = VoidPlum, fontWeight = FontWeight.Bold)
                        }
                    }

                    logs.forEach { card ->
                        val tint = when (card.status) {
                            "ERROR" -> EmotionAngry
                            "FIXED" -> GuardEmerald
                            else -> SoftLavender
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ContainerPlum,
                            border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("[${card.stage.label}] ${card.title}", color = TextWhite, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(card.status, color = tint, style = MaterialTheme.typography.labelSmall)
                                }
                                Text(card.detail, color = TextGrey, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            DevTab.FILES -> {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        project.files.forEachIndexed { idx, file ->
                            FilterChip(
                                selected = selectedFileIdx == idx,
                                onClick = { selectedFileIdx = idx },
                                label = { Text(file.path.substringAfterLast('/')) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    val file = project.files.getOrNull(selectedFileIdx) ?: project.files.first()
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0E0A18),
                        border = BorderStroke(1.dp, OutlinePurple),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(12.dp)) {
                            Text("${file.path} (${file.language.uppercase()})", color = OrbGoldRing, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(file.content, color = Color(0xFFE7DEFF), fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }
                }
            }

            DevTab.PREVIEW -> {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = voiceEditInput,
                            onValueChange = { voiceEditInput = it },
                            placeholder = { Text("Say/type edit: color green kar do", color = TextMuted) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f).testTag("dev_voice_edit_input")
                        )
                        Button(onClick = { applyEdit(voiceEditInput) }, colors = ButtonDefaults.buttonColors(containerColor = GuardEmerald)) {
                            Text("Edit", color = VoidPlum, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { fullScreenPreview = true }) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "Full screen preview", tint = TextWhite)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("color green kar do", "color gold kar do", "light mode", "dark mode", "font bada karo").forEach { quick ->
                            Surface(
                                shape = CircleShape,
                                color = ElevatedPlum,
                                border = BorderStroke(1.dp, OutlinePurple),
                                modifier = Modifier.clickable { applyEdit(quick) }
                            ) { Text(quick, color = TextWhite, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
                        }
                    }
                    SafeHtmlPreview(
                        html = DeveloperEngine.getPreviewHtml(project),
                        modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)).border(1.dp, OutlinePurple, RoundedCornerShape(18.dp))
                    )
                }
            }

            DevTab.TERMINAL -> {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0A0F14),
                        border = BorderStroke(1.dp, GuardEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                            Text(terminalText, color = GuardEmerald, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { terminalText += "$ ls files\n" + project.files.joinToString("\n") { "  " + it.path } + "\n" },
                            border = BorderStroke(1.dp, OutlinePurple),
                            modifier = Modifier.weight(1f)
                        ) { Text("ls files", color = TextWhite) }
                        OutlinedButton(
                            onClick = {
                                val (fp, ls) = DeveloperEngine.inspectAndAutoFix(project)
                                project = fp
                                terminalText += ls.joinToString("\n") { "[${it.status}] ${it.title}" } + "\n"
                            },
                            border = BorderStroke(1.dp, GuardEmerald),
                            modifier = Modifier.weight(1f)
                        ) { Text("run check", color = GuardEmerald) }
                        OutlinedButton(onClick = { terminalText = "[asma-forge] Cleared.\n" }, border = BorderStroke(1.dp, OutlinePurple)) {
                            Text("clear", color = TextGrey)
                        }
                    }
                }
            }

            DevTab.TOOLS -> {
                DevToolboxTab(fieldColors = fieldColors, modifier = Modifier.weight(1f))
            }

            DevTab.PROJECTS -> {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                DeveloperEngine.saveProject(context, project)
                                savedProjects = DeveloperEngine.listSavedProjects(context)
                                terminalText += "[save] Saved ${project.name}\n"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save")
                        }
                        Button(
                            onClick = {
                                val zip = DeveloperEngine.exportProjectZip(context, project)
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zip)
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/zip"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "Export Project ZIP"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ActiveOrange),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = VoidPlum, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Export ZIP", color = VoidPlum, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text("Saved locally on this phone (${savedProjects.size}). GitHub commit/push & deploy only happen with your explicit permission.", style = MaterialTheme.typography.bodySmall, color = TextGrey)
                    savedProjects.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ContainerPlum,
                            border = BorderStroke(1.dp, OutlinePurple),
                            modifier = Modifier.fillMaxWidth().clickable {
                                project = p
                                selectedFileIdx = 0
                                activeTab = DevTab.PREVIEW
                            }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, color = TextWhite, fontWeight = FontWeight.SemiBold)
                                    Text("${p.stack} • ${p.files.size} files • ${p.accentHex}", color = TextGrey, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = {
                                    DeveloperEngine.deleteProject(context, p.id)
                                    savedProjects = DeveloperEngine.listSavedProjects(context)
                                }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextGrey) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Forge3DViewport(
    activeStage: DevStage,
    isBuilding: Boolean,
    projectName: String,
    accentHex: String
) {
    val accent = remember(accentHex) {
        try { Color(android.graphics.Color.parseColor(accentHex)) } catch (_: Exception) { OrbPink }
    }
    val transition = rememberInfiniteTransition(label = "forge3d")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (isBuilding) 3500 else 8000, easing = LinearEasing)),
        label = "forgeAngle"
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0D0819),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth().height(175.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val rad = Math.toRadians(angle.toDouble())
                val r = 52.dp.toPx()

                // Rotating 3D wireframe cube projection
                val verts = listOf(
                    Triple(-1f, -1f, -1f), Triple(1f, -1f, -1f),
                    Triple(1f, 1f, -1f), Triple(-1f, 1f, -1f),
                    Triple(-1f, -1f, 1f), Triple(1f, -1f, 1f),
                    Triple(1f, 1f, 1f), Triple(-1f, 1f, 1f)
                ).map { (x, y, z) ->
                    val rx = x * cos(rad) - z * sin(rad)
                    val rz = x * sin(rad) + z * cos(rad)
                    val ry = y * cos(rad * 0.6) - rz * sin(rad * 0.6)
                    val pz = (y * sin(rad * 0.6) + rz * cos(rad * 0.6)) + 3.2
                    val scale = r * 2.1f / pz.toFloat()
                    Offset(cx + rx.toFloat() * scale, cy + ry.toFloat() * scale)
                }
                val edges = listOf(
                    0 to 1, 1 to 2, 2 to 3, 3 to 0,
                    4 to 5, 5 to 6, 6 to 7, 7 to 4,
                    0 to 4, 1 to 5, 2 to 6, 3 to 7
                )
                edges.forEach { (a, b) ->
                    drawLine(accent.copy(alpha = 0.85f), verts[a], verts[b], strokeWidth = 2.6f)
                }
                drawCircle(
                    brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent), Offset(cx, cy), r * 1.4f),
                    radius = r * 1.4f,
                    center = Offset(cx, cy)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)) {
                Text(projectName, color = TextWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Stage: ${activeStage.label} ${if (isBuilding) "• Building..." else "• Ready"}", color = accent, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SafeHtmlPreview(html: String, modifier: Modifier = Modifier) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#0B0714"))
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.cacheMode = WebSettings.LOAD_NO_CACHE
                webChromeClient = android.webkit.WebChromeClient()
                webViewClient = object : android.webkit.WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: android.webkit.WebResourceRequest?
                    ): Boolean = true
                }
                tag = html.hashCode()
                loadDataWithBaseURL("https://localhost/", html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            val h = html.hashCode()
            if (webView.tag != h) {
                webView.tag = h
                webView.loadDataWithBaseURL("https://localhost/", html, "text/html", "UTF-8", null)
            }
        },
        modifier = modifier
    )
}

@Composable
private fun DevToolboxTab(
    fieldColors: androidx.compose.material3.TextFieldColors,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var jsonInput by remember { mutableStateOf("{\"name\":\"Asma AI\",\"madeIn\":\"Pakistan\",\"version\":3}") }
    var regexPattern by remember { mutableStateOf("\\b[A-Z][a-z]+\\b") }
    var regexSample by remember { mutableStateOf("Asma AI built in Pakistan with Compose") }
    var apiUrl by remember { mutableStateOf("https://api.github.com/zen") }
    var output by remember { mutableStateOf("") }

    Column(modifier = modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(jsonInput, { jsonInput = it }, label = { Text("JSON / Input") }, minLines = 2, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { output = DeveloperEngine.formatJson(jsonInput).getOrElse { "Invalid JSON: ${it.message}" } }, modifier = Modifier.weight(1f)) { Text("Format JSON") }
            OutlinedButton(onClick = { output = DeveloperEngine.convertJsonToKotlin(jsonInput) }, modifier = Modifier.weight(1f)) { Text("→ Kotlin", color = TextWhite) }
            OutlinedButton(onClick = { output = DeveloperEngine.convertJsonToTypeScript(jsonInput) }, modifier = Modifier.weight(1f)) { Text("→ TS", color = TextWhite) }
        }
        OutlinedTextField(regexPattern, { regexPattern = it }, label = { Text("Regex Pattern") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(regexSample, { regexSample = it }, label = { Text("Regex Test Text") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { output = DeveloperEngine.testRegex(regexPattern, regexSample) }, modifier = Modifier.fillMaxWidth()) {
            Text("Run Regex Tester", color = SoftLavender)
        }
        OutlinedTextField(apiUrl, { apiUrl = it }, label = { Text("API Tester GET URL") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = {
            scope.launch {
                output = withContext(Dispatchers.IO) {
                    try {
                        val req = Request.Builder().url(apiUrl.trim()).get().build()
                        OkHttpClient().newCall(req).execute().use { resp ->
                            "HTTP ${resp.code}\n${resp.body?.string()?.take(800).orEmpty()}"
                        }
                    } catch (e: Exception) {
                        "API error: ${e.message}"
                    }
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Test GET API", color = EmotionCalm) }

        if (output.isNotBlank()) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF0E0A18), border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
                Text(output, color = GuardEmerald, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
        }
    }
}
