package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.local.MissionItemEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TriggerEntity
import com.example.data.model.AgentStep
import com.example.data.model.ResearchSource
import com.example.data.model.SmartToolType
import com.example.ui.theme.*
import java.io.File
import java.io.FileOutputStream

private data class DrawStroke(val color: Color, val points: List<Offset>)

@Composable
fun SmartToolHostScreen(
    tool: SmartToolType,
    missions: List<MissionItemEntity>,
    targets: List<MissionItemEntity>,
    reminders: List<ReminderEntity>,
    triggers: List<TriggerEntity>,
    dailyInsight: String,
    toolOutput: String,
    toolBusy: Boolean,
    artFile: File?,
    researchSources: List<ResearchSource> = emptyList(),
    agentSteps: List<AgentStep> = emptyList(),
    onRunAiTool: (SmartToolType, String) -> Unit,
    onAddMission: (String, String) -> Unit,
    onToggleMission: (MissionItemEntity) -> Unit,
    onDeleteMission: (MissionItemEntity) -> Unit,
    onAddReminder: (String, Int) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onAddTrigger: (String, String, String) -> Unit,
    onToggleTrigger: (TriggerEntity) -> Unit,
    onDeleteTrigger: (TriggerEntity) -> Unit,
    onSaveSketch: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ContainerPlum,
        unfocusedContainerColor = ContainerPlum,
        focusedBorderColor = SoftLavender,
        unfocusedBorderColor = OutlinePurple,
        focusedTextColor = TextWhite,
        unfocusedTextColor = TextWhite
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Text(tool.title, style = MaterialTheme.typography.headlineMedium, color = TextWhite)
        }

        when (tool) {
            SmartToolType.SKETCH_BOARD -> SketchBoardContent(onSaveSketch)
            SmartToolType.MISSION, SmartToolType.TARGET -> {
                val mode = if (tool == SmartToolType.MISSION) "MISSION" else "TARGET"
                val items = if (mode == "MISSION") missions else targets
                var input by remember { mutableStateOf("") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Add a new ${tool.title.lowercase()}...", color = TextMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (input.isNotBlank()) {
                                onAddMission(mode, input)
                                input = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                        modifier = Modifier.height(52.dp)
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Add") }
                }
                if (agentSteps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ContainerPlum,
                        border = BorderStroke(1.dp, if (agentSteps.any { it.needsConfirm }) ActiveOrange else SoftLavender),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                            Text("Autonomous Plan Steps", style = MaterialTheme.typography.titleSmall, color = OrbGoldRing)
                            agentSteps.forEach { st ->
                                val tint = if (st.needsConfirm) ActiveOrange else TextWhite
                                Text(
                                    "${st.index}. ${st.description} [${st.status}]",
                                    color = tint,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(items, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ContainerPlum,
                            border = BorderStroke(1.dp, OutlinePurple),
                            modifier = Modifier.fillMaxWidth().clickable { onToggleMission(item) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Icon(
                                    if (item.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (item.completed) GuardEmerald else TextGrey
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, color = TextWhite)
                                    if (item.detail.isNotBlank()) {
                                        Text(item.detail, color = TextGrey, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                IconButton(onClick = { onDeleteMission(item) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextGrey)
                                }
                            }
                        }
                    }
                }
            }
            SmartToolType.REMINDERS -> {
                var title by remember { mutableStateOf("") }
                var mins by remember { mutableStateOf("10") }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Reminder title") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(mins, { mins = it.filter(Char::isDigit) }, label = { Text("Minutes from now") }, colors = fieldColors, modifier = Modifier.weight(1f))
                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    onAddReminder(title, mins.toIntOrNull()?.coerceAtLeast(1) ?: 10)
                                    title = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                            modifier = Modifier.height(52.dp)
                        ) { Text("Set") }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(reminders, key = { it.id }) { rem ->
                        Surface(shape = RoundedCornerShape(18.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Text(rem.title, color = TextWhite, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteReminder(rem) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextGrey)
                                }
                            }
                        }
                    }
                }
            }
            SmartToolType.TRIGGERS -> {
                var phrase by remember { mutableStateOf("") }
                var payload by remember { mutableStateOf("") }
                var action by remember { mutableStateOf("SPEAK") }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(phrase, { phrase = it }, label = { Text("When I say...") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(payload, { payload = it }, label = { Text("App name or reply text") }, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("SPEAK", "OPEN_APP", "TORCH_ON", "LOCK").forEach { act ->
                            Surface(
                                shape = CircleShape,
                                color = if (action == act) SelectedPillPlum else ContainerPlum,
                                border = BorderStroke(1.dp, if (action == act) SoftLavender else OutlinePurple),
                                modifier = Modifier.clickable { action = act }.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text(act, color = TextWhite, style = MaterialTheme.typography.labelSmall) }
                        }
                    }
                    Button(
                        onClick = {
                            if (phrase.isNotBlank()) {
                                onAddTrigger(phrase, action, payload)
                                phrase = ""
                                payload = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Auto Trigger") }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(triggers, key = { it.id }) { trig ->
                        Surface(shape = RoundedCornerShape(18.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("\"${trig.phrase}\"", color = TextWhite)
                                    Text("${trig.actionType}: ${trig.actionPayload}", color = TextGrey, style = MaterialTheme.typography.labelSmall)
                                }
                                Switch(checked = trig.enabled, onCheckedChange = { onToggleTrigger(trig) })
                                IconButton(onClick = { onDeleteTrigger(trig) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = TextGrey)
                                }
                            }
                        }
                    }
                }
            }
            SmartToolType.DAILY_INSIGHT -> {
                Surface(shape = RoundedCornerShape(24.dp), color = ContainerPlum, border = BorderStroke(1.dp, OrbGoldRing), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Today's Insight", style = MaterialTheme.typography.titleLarge, color = OrbGoldRing)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(dailyInsight, style = MaterialTheme.typography.bodyLarge, color = TextWhite)
                    }
                }
            }
            else -> {
                var query by remember { mutableStateOf("") }
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Ask ${tool.title}") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onRunAiTool(tool, query) },
                        enabled = !toolBusy && query.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (toolBusy) CircularProgressIndicator(color = TextWhite, modifier = Modifier.size(20.dp))
                        else Text("Run ${tool.title}", color = TextWhite)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    if (tool == SmartToolType.CREATE_ART && artFile != null && artFile.exists()) {
                        AsyncImage(
                            model = artFile,
                            contentDescription = "Generated artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(22.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    if (toolOutput.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(20.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
                            Text(toolOutput, color = TextWhite, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                        }
                    }
                    if (researchSources.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Verified Sources (${researchSources.size})", style = MaterialTheme.typography.titleSmall, color = OrbGoldRing)
                        Spacer(modifier = Modifier.height(6.dp))
                        researchSources.forEach { src ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ContainerPlum,
                                border = BorderStroke(1.dp, OutlinePurple),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(src.title, color = TextWhite, style = MaterialTheme.typography.labelLarge)
                                    if (src.snippet.isNotBlank()) {
                                        Text(src.snippet, color = TextGrey, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (src.url.isNotBlank()) {
                                        Text(src.url, color = SoftLavender, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SketchBoardContent(onSaveSketch: (String, String) -> Unit) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(OrbPink) }
    val palette = listOf(Color.White, OrbPink, OrbPeach, OrbGoldRing, SoftLavender, EmotionCalm, GuardEmerald)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            palette.forEach { c ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(if (selectedColor == c) 3.dp else 1.dp, if (selectedColor == c) ActiveOrange else OutlinePurple, CircleShape)
                        .clickable { selectedColor = c }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF140D22))
                .border(1.dp, OutlinePurple, RoundedCornerShape(24.dp))
                .pointerInput(selectedColor) {
                    detectDragGestures(
                        onDragStart = { start -> currentPoints = listOf(start) },
                        onDrag = { change, _ ->
                            change.consume()
                            currentPoints = currentPoints + change.position
                        },
                        onDragEnd = {
                            if (currentPoints.isNotEmpty()) {
                                strokes.add(DrawStroke(selectedColor, currentPoints))
                                currentPoints = emptyList()
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                (strokes + DrawStroke(selectedColor, currentPoints)).forEach { st ->
                    if (st.points.size >= 2) {
                        val path = Path().apply {
                            moveTo(st.points.first().x, st.points.first().y)
                            st.points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(path, st.color, style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        }

        fun exportBitmapFile(): File {
            val bmp = Bitmap.createBitmap(1080, 1080, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(bmp)
            canvas.drawColor(android.graphics.Color.parseColor("#140D22"))
            strokes.forEach { st ->
                if (st.points.size >= 2) {
                    val paint = Paint().apply {
                        color = st.color.toArgb()
                        strokeWidth = 10f
                        isAntiAlias = true
                        strokeCap = Paint.Cap.ROUND
                        style = Paint.Style.STROKE
                    }
                    for (i in 0 until st.points.lastIndex) {
                        canvas.drawLine(st.points[i].x, st.points[i].y, st.points[i + 1].x, st.points[i + 1].y, paint)
                    }
                }
            }
            val dir = File(context.cacheDir, "sketches").apply { mkdirs() }
            val file = File(dir, "asma_sketch_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            return file
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Undo, contentDescription = null, tint = TextWhite)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Undo", color = TextWhite)
            }
            Button(
                onClick = {
                    val f = exportBitmapFile()
                    onSaveSketch("Sketch", f.absolutePath)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save")
            }
            Button(
                onClick = {
                    val f = exportBitmapFile()
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Share Sketch"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = ActiveOrange),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = VoidPlum)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Share", color = VoidPlum)
            }
        }
    }
}
