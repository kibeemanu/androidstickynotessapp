package com.example.mystickynotesapp.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.mystickynotesapp.model.Note

fun scheduleNotification(context: Context, note: Note) {
    note.reminderTime?.let { timeInMillis ->
        val intent = Intent(context, NotificationReceiver::class.java).apply {
            putExtra("note_content", note.content)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            note.hashCode(), // unique ID per note
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            timeInMillis,
            pendingIntent
        )
    }
}
