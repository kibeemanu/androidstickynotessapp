package com.example.mystickynotesapp.util

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.mystickynotesapp.MyApp

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val content = intent.getStringExtra("note_content") ?: "Reminder"
        val noteId = intent.getStringExtra("note_id")?.hashCode() ?: 0

        val notification = NotificationCompat.Builder(context, MyApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Note")
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .setAutoCancel(true)
            .build()

        context.getSystemService(NotificationManager::class.java).notify(noteId, notification)
    }
}