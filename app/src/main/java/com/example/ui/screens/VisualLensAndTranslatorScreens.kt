package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.engine.OnDeviceMlKitEngine
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Real Visual / Neural Lens powered by CameraX live viewfinder + on-device ML Kit:
 * OCR (Latin + Devanagari), Object Detection, Image Labeling, Barcode/QR Scanning.
 */
@Composable
fun VisualLensScreen(
    onSaveSummaryNote: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var scanText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var useDevanagari by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    fun processBitmap(bmp: Bitmap) {
        scope.launch {
            busy = true
            val res = OnDeviceMlKitEngine.analyzeBitmap(bmp, useDevanagariOcr = useDevanagari)
            scanText = res.toReadableSummary()
            busy = false
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.let { processBitmap(it) }
                }
            } catch (_: Exception) {
                scanText = "Could not open selected image."
            }
        }
    }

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
                Text("Visual / Neural Lens", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                Text("On-device ML Kit OCR, objects, labels & QR", style = MaterialTheme.typography.bodyMedium, color = SoftLavender)
            }
        }

        // Script selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !useDevanagari,
                onClick = { useDevanagari = false },
                label = { Text("Latin / English OCR") }
            )
            FilterChip(
                selected = useDevanagari,
                onClick = { useDevanagari = true },
                label = { Text("Hindi / Devanagari OCR") }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Live CameraX preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(24.dp))
        ) {
            AndroidView(
                factory = { ctx ->
                    val view = PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                    val future = ProcessCameraProvider.getInstance(ctx)
                    future.addListener({
                        try {
                            val provider = future.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(view.surfaceProvider)
                            }
                            val cap = ImageCapture.Builder().build()
                            imageCapture = cap
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, cap)
                        } catch (_: Exception) {
                            scanText = "Grant Camera permission in Settings to use live lens, or tap Pick Image."
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    view
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val cap = imageCapture ?: return@Button
                    cap.takePicture(
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                val bmp = image.toBitmap()
                                image.close()
                                processBitmap(bmp)
                            }

                            override fun onError(exception: ImageCaptureException) {
                                scanText = "Capture failed: ${exception.message}"
                            }
                        }
                    )
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan Live")
            }
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                border = BorderStroke(1.dp, SoftLavender),
                modifier = Modifier.weight(1f).height(50.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = SoftLavender)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pick Image", color = SoftLavender)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (busy) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                CircularProgressIndicator(color = OrbPeach, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Analyzing on-device...", color = TextGrey)
            }
        }

        if (scanText.isNotBlank()) {
            Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Lens Result (On-Device)", style = MaterialTheme.typography.titleMedium, color = OrbGoldRing)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(scanText, style = MaterialTheme.typography.bodyLarge, color = TextWhite)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onSaveSummaryNote(scanText) },
                        border = BorderStroke(1.dp, SoftLavender)
                    ) {
                        Text("Save to Call & Notes", color = SoftLavender)
                    }
                }
            }
        }
    }
}

/**
 * Real-time on-device Translator backed by ML Kit Language ID + Offline Translation packs.
 */
@Composable
fun TranslatorScreen(
    onSpeakTranslation: (String) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var srcCode by remember { mutableStateOf("en") }
    var dstCode by remember { mutableStateOf("ur") }
    var detected by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val langs = listOf("en" to "English", "ur" to "Urdu", "hi" to "Hindi", "ar" to "Arabic", "fa" to "Persian", "tr" to "Turkish", "fr" to "French", "es" to "Spanish")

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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Column {
                Text("Real-Time Translator", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                Text("On-device ML Kit translation packs", style = MaterialTheme.typography.bodyMedium, color = SoftLavender)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text(langs.firstOrNull { it.first == srcCode }?.second ?: srcCode, color = TextWhite, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                val t = srcCode
                srcCode = dstCode
                dstCode = t
            }) { Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap languages", tint = ActiveOrange) }
            Text(langs.firstOrNull { it.first == dstCode }?.second ?: dstCode, color = OrbPeach, modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            langs.take(4).forEach { (code, name) ->
                FilterChip(selected = dstCode == code, onClick = { dstCode = code }, label = { Text(name) })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Text to translate") },
            minLines = 3,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                scope.launch {
                    busy = true
                    detected = OnDeviceMlKitEngine.detectLanguage(input)
                    val res = OnDeviceMlKitEngine.translateOffline(input, if (detected != "und") detected else srcCode, dstCode)
                    output = res.getOrElse { "First-time language pack needs internet once: ${it.message}" }
                    busy = false
                }
            },
            enabled = !busy && input.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = RoyalViolet),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            if (busy) CircularProgressIndicator(color = TextWhite, modifier = Modifier.size(20.dp))
            else Text("Translate Offline / On-Device")
        }

        if (output.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(22.dp), color = ContainerPlum, border = BorderStroke(1.dp, OutlinePurple), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (detected.isNotBlank() && detected != "und") {
                        Text("Detected: $detected → $dstCode", style = MaterialTheme.typography.labelSmall, color = SoftLavender)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(output, style = MaterialTheme.typography.titleMedium, color = TextWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { onSpeakTranslation(output) }, border = BorderStroke(1.dp, OrbPeach)) {
                        Text("Speak Translation", color = OrbPeach)
                    }
                }
            }
        }
    }
}
