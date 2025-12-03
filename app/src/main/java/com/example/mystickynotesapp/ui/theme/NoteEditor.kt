package com.example.mystickynotesapp.ui.theme

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import com.example.mystickynotesapp.model.LocationReminder
import com.example.mystickynotesapp.model.Note
import com.example.mystickynotesapp.util.ReminderManager
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditor(
    note: Note?,
    onSave: (Note) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val reminderManager = ReminderManager(context)

    var content by remember { mutableStateOf(note?.content ?: "") }
    var selectedColor by remember { mutableStateOf(note?.color ?: "yellow") }
    var reminderTime by remember { mutableStateOf(note?.reminderTime) }
    var location by remember { mutableStateOf(note?.location) }
    var locationQuery by remember { mutableStateOf(note?.location?.address ?: "") }

    // Launcher for location permission
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchDeviceLocation(context) { loc ->
                if (loc != null) {
                    location = loc
                    locationQuery = loc.address ?: ""
                }
            }
        }
    }

    // Auto-fetch location for new notes if permission granted
    LaunchedEffect(Unit) {
        if (note == null && location == null) {
            when {
                ActivityCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED -> {
                    fetchDeviceLocation(context) { loc ->
                        if (loc != null) {
                            location = loc
                            locationQuery = loc.address ?: ""
                        }
                    }
                }
                else -> locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Text(
                text = if (note == null) "New Note" else "Edit Note",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(Modifier.fillMaxWidth()) {

                // Content
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Note Content") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                // Color Picker
                Text("Choose Color:")
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                    listOf("yellow", "blue", "green", "pink").forEach { colorName ->
                        val color = when (colorName) {
                            "blue" -> Color(0xFF90CAF9)
                            "green" -> Color(0xFFA5D6A7)
                            "pink" -> Color(0xFFF8BBD0)
                            else -> Color(0xFFFFFF8A)
                        }
                        Box(
                            Modifier
                                .size(40.dp)
                                .background(color, MaterialTheme.shapes.medium)
                                .clickable { selectedColor = colorName }
                                .then(
                                    if (selectedColor == colorName)
                                        Modifier.border(
                                            3.dp,
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.shapes.medium
                                        )
                                    else Modifier
                                )
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Date & Time Picker
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = reminderTime?.let {
                            SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(it))
                        } ?: "",
                        onValueChange = {},
                        enabled = false,
                        label = { Text("Date & Time") },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val cal = Calendar.getInstance()
                        android.app.DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                cal.set(y, m, d)
                                android.app.TimePickerDialog(
                                    context,
                                    { _, h, min ->
                                        cal.set(Calendar.HOUR_OF_DAY, h)
                                        cal.set(Calendar.MINUTE, min)
                                        reminderTime = cal.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }) {
                        Text("Pick")
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Manual Location Entry (optional)
                OutlinedTextField(
                    value = locationQuery,
                    onValueChange = { locationQuery = it },
                    label = { Text("Enter Location (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        lookupLatLng(context, locationQuery) { latLng ->
                            if (latLng != null) {
                                location = LocationReminder(
                                    latitude = latLng.first,
                                    longitude = latLng.second,
                                    address = locationQuery
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (location != null) "Change Location" else "Set Location")
                }

                location?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Location: ${it.address ?: "Unknown"}",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val finalNote = note?.copy(
                    content = content.trim(),
                    color = selectedColor,
                    reminderTime = reminderTime,
                    location = location
                ) ?: Note(
                    content = content.trim(),
                    color = selectedColor,
                    reminderTime = reminderTime,
                    location = location
                )

                onSave(finalNote)
                reminderManager.scheduleTimeReminder(finalNote)
                reminderManager.scheduleLocationReminder(finalNote)
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancel) { Text("Cancel") }
        }
    )
}

// Lookup by typed address
private fun lookupLatLng(
    context: Context,
    address: String,
    onResult: (Pair<Double, Double>?) -> Unit
) {
    if (address.isBlank()) {
        onResult(null)
        return
    }

    CoroutineScope(Dispatchers.IO).launch {
        try {
            val results = Geocoder(context).getFromLocationName(address, 1)
            withContext(Dispatchers.Main) {
                if (!results.isNullOrEmpty())
                    onResult(results[0].latitude to results[0].longitude)
                else onResult(null)
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) { onResult(null) }
        }
    }
}

// Auto-fetch device location
private fun fetchDeviceLocation(context: Context, onResult: (LocationReminder?) -> Unit) {
    // LocationServices is resolved by the play-services-location dependency
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    if (ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED &&
        ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED
    ) {
        onResult(null)
        return
    }

    fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
        val location = loc?.let {
            val address = try {
                Geocoder(context).getFromLocation(it.latitude, it.longitude, 1)
                    ?.firstOrNull()?.getAddressLine(0)
            } catch (e: Exception) {
                null
            }
            LocationReminder(
                latitude = it.latitude,
                longitude = it.longitude,
                address = address ?: "Unknown location"
            )
        }
        onResult(location)
    }
}