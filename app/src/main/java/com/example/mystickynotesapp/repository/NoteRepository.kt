package com.example.mystickynotesapp.repository

import android.util.Log
import com.example.mystickynotesapp.model.Note
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class NoteRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val notesCollection = db.collection("notes")

    suspend fun saveNote(note: Note) {

        val userId = auth.currentUser?.uid ?: run {
            Log.e("NoteRepository", "User not logged in. Cannot save note.")
            throw IllegalStateException("User must be logged in to save notes.")
        }

        val noteId = if (note.id.isBlank()) notesCollection.document().id else note.id


        val noteToSave = note.copy(id = noteId, userId = userId)

        try {
            notesCollection.document(noteId).set(noteToSave).await()
            Log.d("NoteRepository", "Note saved successfully with ID: $noteId")
        } catch (e: Exception) {
            Log.e("NoteRepository", "Error saving note: ${e.message}", e)
            throw e
        }
    }
}