package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.ReminderEntity
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    messages: List<ChatMessageEntity>,
    memories: List<MemoryEntity>,
    reminders: List<ReminderEntity>,
    onClearChat: () -> Unit,
    onDeleteMemory: (MemoryEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SurfacePlum,
            title = { Text("Clear conversation history?", color = TextWhite) },
            text = { Text("All saved chat messages on this device will be permanently removed.", color = TextGrey) },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearChat()
                }) { Text("Delete", color = EmotionAngry) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel", color = TextGrey) }
            }
        )
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 104.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text("History & Memory", style = MaterialTheme.typography.headlineMedium, color = TextWhite, modifier = Modifier.weight(1f))
                if (tabIndex == 0 && messages.isNotEmpty()) {
                    IconButton(onClick = { showClearDialog = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear history", tint = TextGrey)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Chats", "Memories", "Reminders").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SelectedPillPlum,
                            selectedLabelColor = TextWhite,
                            containerColor = ContainerPlum,
                            labelColor = TextGrey
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = tabIndex == idx,
                            borderColor = OutlinePurple,
                            selectedBorderColor = SoftLavender
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (tabIndex == 0) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextGrey) },
                    placeholder = { Text("Search messages...", color = TextMuted) },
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
                val filtered = messages.filter {
                    search.isBlank() || it.text.contains(search, ignoreCase = true)
                }.reversed()
                if (filtered.isEmpty()) {
                    EmptyHistoryBox("No saved conversations yet.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.id }) { msg ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ContainerPlum,
                                border = BorderStroke(1.dp, OutlinePurple.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            if (msg.role == "user") "You" else "Asma AI (${msg.sourceLabel})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (msg.role == "user") SoftLavender else OrbPeach
                                        )
                                        Text(fmt.format(Date(msg.timestamp)), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = TextWhite, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            } else if (tabIndex == 1) {
                if (memories.isEmpty()) {
                    EmptyHistoryBox("Say \"My name is...\" or \"Remember that...\" and Asma will keep it here.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(memories, key = { it.id }) { mem ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ContainerPlum,
                                border = BorderStroke(1.dp, OutlinePurple),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mem.keyLabel, style = MaterialTheme.typography.labelLarge, color = SoftLavender)
                                        Text(mem.valueText, style = MaterialTheme.typography.bodyLarge, color = TextWhite)
                                    }
                                    IconButton(onClick = { onDeleteMemory(mem) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = TextGrey)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (reminders.isEmpty()) {
                    EmptyHistoryBox("No reminders yet. Open Quick Actions > Remind Me to schedule one.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        items(reminders, key = { it.id }) { rem ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = ContainerPlum,
                                border = BorderStroke(1.dp, OutlinePurple),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rem.title, style = MaterialTheme.typography.titleMedium, color = TextWhite)
                                        Text(fmt.format(Date(rem.triggerTimeMillis)), style = MaterialTheme.typography.bodyMedium, color = SoftLavender)
                                    }
                                    IconButton(onClick = { onDeleteReminder(rem) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder", tint = TextGrey)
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
private fun EmptyHistoryBox(text: String) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(28.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = TextMuted, modifier = Modifier.size(38.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = TextGrey)
        }
    }
}
