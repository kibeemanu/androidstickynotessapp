package com.example.mystickynotesapp.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getStringExtra("note_id") ?: return
        val trigger = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("note_id", noteId)
            putExtra("note_content", "You are near your note!")
        }
        context.sendBroadcast(trigger)
    }
}