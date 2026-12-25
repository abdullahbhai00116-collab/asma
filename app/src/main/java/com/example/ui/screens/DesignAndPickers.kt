package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AsmaLook
import com.example.data.model.AsmaMood
import com.example.data.model.SupportedLanguages
import com.example.ui.theme.*
import java.util.Locale

/**
 * Full-screen "Design - Asma Looks" picker using the confirmed two-column grid layout
 * with live glowing previews of all 10 exact Pakistani-dress look images.
 */
@Composable
fun AsmaLooksScreen(
    selectedLook: AsmaLook,
    onSelectLook: (AsmaLook) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp)
            .padding(bottom = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("looks_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text("Design - Asma Looks", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
                Text("Choose any of her 10 Pakistani-dress looks", style = MaterialTheme.typography.bodyMedium, color = TextGrey)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("looks_two_column_grid")
        ) {
            itemsIndexed(AsmaLook.entries, key = { _, l -> l.id }) { index, look ->
                val selected = look == selectedLook
                val num = String.format(Locale.US, "%02d", index + 1)
                val previewPainter = if (LocalInspectionMode.current) painterResource(look.imageRes) else null

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ContainerPlum,
                    border = BorderStroke(
                        width = if (selected) 2.5.dp else 1.dp,
                        brush = if (selected) {
                            Brush.linearGradient(listOf(OrbGoldRing, look.auraColor, OrbPink))
                        } else {
                            Brush.linearGradient(listOf(OutlinePurple, OutlinePurple))
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLook(look) }
                        .testTag("look_card_${look.id}")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(3f / 4f)
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        ) {
                            AsyncImage(
                                model = look.imageRes,
                                contentDescription = "$num ${look.title}",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .clip(CircleShape)
                                    .background(VoidPlum.copy(alpha = 0.72f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(num, style = MaterialTheme.typography.labelSmall, color = OrbGoldRing, fontWeight = FontWeight.Bold)
                            }
                            if (selected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(10.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(ActiveOrange)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Active look", tint = VoidPlum, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                text = look.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = look.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) SoftLavender else TextGrey,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MoodPickerScreen(
    selectedMood: AsmaMood,
    onSelectMood: (AsmaMood) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Text("Personality & Moods", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            items(AsmaMood.entries, key = { it.id }) { mood ->
                val selected = mood == selectedMood
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) SelectedPillPlum else ContainerPlum,
                    border = BorderStroke(1.dp, if (selected) mood.badgeColor else OutlinePurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectMood(mood)
                            onBack()
                        }
                        .testTag("mood_row_${mood.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(mood.badgeColor)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mood.title, style = MaterialTheme.typography.titleMedium, color = TextWhite)
                            Text(mood.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextGrey)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LanguagePickerScreen(
    selectedCode: String,
    onSelectLanguage: (String) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        SupportedLanguages.ALL.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.nativeName.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextWhite)
            }
            Text("Choose Language", style = MaterialTheme.typography.headlineMedium, color = TextWhite)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextGrey) },
            placeholder = { Text("Search Urdu, English, Arabic...", color = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ContainerPlum,
                unfocusedContainerColor = ContainerPlum,
                focusedBorderColor = SoftLavender,
                unfocusedBorderColor = OutlinePurple,
                focusedTextColor = TextWhite,
                unfocusedTextColor = TextWhite
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 96.dp)
        ) {
            items(filtered, key = { it.code }) { lang ->
                val selected = lang.code == selectedCode
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) SelectedPillPlum else ContainerPlum,
                    border = BorderStroke(1.dp, if (selected) SoftLavender else OutlinePurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectLanguage(lang.code)
                            onBack()
                        }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lang.name, style = MaterialTheme.typography.titleMedium, color = TextWhite)
                            Text(lang.nativeName, style = MaterialTheme.typography.bodyMedium, color = TextGrey)
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = ActiveOrange)
                        }
                    }
                }
            }
        }
    }
}
