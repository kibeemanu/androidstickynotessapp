package com.example.mystickynotesapp.util

import com.example.mystickynotesapp.model.Note
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObject

object FirebaseStorageHelper {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private fun getUserNotesCollection() = auth.currentUser?.uid?.let { uid ->
        db.collection("users").document(uid).collection("notes")
    }

    fun saveNote(note: Note, onComplete: (Boolean) -> Unit = {}) {
        getUserNotesCollection()?.document(note.id)?.set(note)
            ?.addOnSuccessListener { onComplete(true) }
            ?.addOnFailureListener { onComplete(false) }
    }

    fun deleteNote(noteId: String, onComplete: () -> Unit = {}) {
        getUserNotesCollection()?.document(noteId)?.delete()?.addOnCompleteListener { onComplete() }
    }

    fun listenToNotes(onNotesUpdate: (List<Note>) -> Unit) {
        getUserNotesCollection()?.addSnapshotListener { snapshot, e ->
            if (e != null) return@addSnapshotListener
            val notes = snapshot?.documents?.mapNotNull { it.toObject<Note>() } ?: emptyList()
            onNotesUpdate(notes)
        }
    }
}