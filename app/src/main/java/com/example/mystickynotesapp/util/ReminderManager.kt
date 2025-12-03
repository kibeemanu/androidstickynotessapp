package com.example.mystickynotesapp.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.mystickynotesapp.model.Note


class ReminderManager(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)


    fun scheduleTimeReminder(note: Note) {
        note.reminderTime?.let { triggerTime ->

            cancelTimeReminder(note.id)

            val intent = Intent(context, NotificationReceiver::class.java).apply {
                putExtra("note_id", note.id)
                putExtra("note_content", note.content)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                note.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
        }
    }


    fun scheduleLocationReminder(note: Note) {
        note.location?.let {
            GeofenceHelper.addGeofence(context, note)
        }
    }


    fun cancelTimeReminder(noteId: String) {
        val intent = Intent(context, NotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }


    fun cancelLocationReminder(noteId: String) {
        GeofenceHelper.removeGeofence(context, noteId)
    }


    fun cancelAll(note: Note) {
        cancelTimeReminder(note.id)
        cancelLocationReminder(note.id)
    }
}