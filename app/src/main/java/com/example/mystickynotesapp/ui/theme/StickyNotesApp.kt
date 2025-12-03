package com.example.mystickynotesapp.ui

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import com.example.mystickynotesapp.model.LocationReminder
import com.example.mystickynotesapp.model.Note
import com.example.mystickynotesapp.ui.theme.NoteCard
import com.example.mystickynotesapp.ui.theme.NoteEditor
import com.example.mystickynotesapp.util.ReminderManager
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickyNotesApp() {
    val context = LocalContext.current
    val reminderManager = remember { ReminderManager(context) }
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()

    val userId = auth.currentUser?.uid ?: return

    var notes by remember { mutableStateOf(emptyList<Note>()) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var currentNote by remember { mutableStateOf<Note?>(null) }
    var searchQuery by remember { mutableStateOf(TextFieldValue("")) }

    val scope = rememberCoroutineScope()

    // THIS IS THE FIX: Load notes every time userId becomes available
    LaunchedEffect(userId) {
        scope.launch(Dispatchers.IO) {
            try {
                val snapshot = db.collection("notes")
                    .whereEqualTo("userId", userId)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .get()
                    .await()

                withContext(Dispatchers.Main) {
                    notes = snapshot.toObjects(Note::class.java)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // Auto-save to Firestore whenever notes change
    LaunchedEffect(notes) {
        scope.launch(Dispatchers.IO) {
            notes.forEach { note ->
                if (note.id.isNotEmpty()) {
                    db.collection("notes").document(note.id).set(note)
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchDeviceLocation(context) { loc ->
                currentNote = currentNote?.copy(location = loc)
            }
        }
    }

    val filteredNotes = notes.filter {
        it.content.contains(searchQuery.text.trim(), ignoreCase = true)
    }

    LaunchedEffect(notes) {
        notes.forEach { note ->
            note.reminderTime?.let { reminderManager.scheduleTimeReminder(note) }
            note.location?.let { reminderManager.scheduleLocationReminder(note) }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("My Sticky Notes") },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFFE8DEF8))
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    currentNote = null
                    isEditorOpen = true
                    if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED
                    ) {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    } else {
                        fetchDeviceLocation(context) { loc ->
                            currentNote = currentNote?.copy(location = loc)
                        }
                    }
                },
                containerColor = Color(0xFFD0BCFF)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Note")
            }
        },
        containerColor = Color(0xFFFAF7FF)
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search notes...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(16.dp))

            if (filteredNotes.isEmpty()) {
                Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text(
                        text = if (searchQuery.text.isEmpty()) "No notes yet" else "No results",
                        color = Color(0xFF9F7AEA)
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filteredNotes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            onEdit = {
                                currentNote = note
                                isEditorOpen = true
                            },
                            onDelete = {
                                reminderManager.cancelAll(note)
                                notes = notes.filter { it.id != note.id }
                                db.collection("notes").document(note.id).delete()
                            }
                        )
                    }
                }
            }
        }
    }

    if (isEditorOpen) {
        NoteEditor(
            note = currentNote,
            onSave = { newNote ->
                val finalNote = if (newNote.id.isEmpty()) {
                    newNote.copy(
                        id = UUID.randomUUID().toString(),
                        userId = userId
                        // @ServerTimestamp handles timestamp automatically
                    )
                } else newNote

                notes = if (notes.any { it.id == finalNote.id }) {
                    notes.map { if (it.id == finalNote.id) finalNote else it }
                } else notes + finalNote

                isEditorOpen = false
            },
            onCancel = { isEditorOpen = false }
        )
    }
}

private fun fetchDeviceLocation(context: android.content.Context, onResult: (LocationReminder?) -> Unit) {
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        != PackageManager.PERMISSION_GRANTED &&
        ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        != PackageManager.PERMISSION_GRANTED
    ) {
        onResult(null); return
    }
    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
        location?.let {
            val address = try {
                Geocoder(context).getFromLocation(it.latitude, it.longitude, 1)
                    ?.firstOrNull()?.getAddressLine(0)
            } catch (e: Exception) { null }
            onResult(LocationReminder(it.latitude, it.longitude, 100f, address))
        } ?: onResult(null)
    }
}