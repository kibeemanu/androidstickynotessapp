package com.example.mystickynotesapp.ui.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.mystickynotesapp.model.Note
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun NoteCard(note: Note, onEdit: () -> Unit, onDelete: () -> Unit) {
    val bg = when (note.color) {
        "blue" -> Color(0xFF90CAF9)
        "green" -> Color(0xFFA5D6A7)
        "pink" -> Color(0xFFF8BBD0)
        else -> Color(0xFFFFFF8A) // Yellow
    }

    val overdue = note.reminderTime?.let { it < System.currentTimeMillis() } == true
    val borderColor = if (overdue) MaterialTheme.colorScheme.error else Color.Transparent

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(6.dp)
            .border(2.dp, borderColor, MaterialTheme.shapes.medium)
            .clickable { onEdit() },
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Note Content (null-safe)
            Text(
                text = note.content ?: "No content",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))

            // Reminder Info Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time Reminder (null-safe)
                note.reminderTime?.let { time ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = if (overdue) MaterialTheme.colorScheme.error else LocalContentColor.current,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
                                .format(Date(time)),
                            color = if (overdue) MaterialTheme.colorScheme.error else LocalContentColor.current,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                // Location Reminder (null-safe)
                note.location?.let { location ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = location.address ?: "Unknown location",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Edit & Delete Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}