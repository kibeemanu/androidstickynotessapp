package com.example.mystickynotesapp.util

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import com.example.mystickynotesapp.model.Note
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices


object GeofenceHelper {

    private const val TAG = "GeofenceHelper"
    private const val DEFAULT_RADIUS = 150f


    private fun getGeofencePendingIntent(context: Context, noteId: String): PendingIntent {
        val intent = Intent(context, GeofenceReceiver::class.java).apply {
            putExtra("note_id", noteId)
        }
        return PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }


    fun addGeofence(context: Context, note: Note) {
        note.location?.let { location ->
            val radius = location.radius.coerceAtLeast(DEFAULT_RADIUS)

            // Check required permissions
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.e(TAG, "ACCESS_FINE_LOCATION permission missing. Geofence not added.")
                return
            }

            val geofence = Geofence.Builder()
                .setRequestId(note.id)
                .setCircularRegion(location.latitude, location.longitude, radius)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .build()

            val request = GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofence(geofence)
                .build()

            val pendingIntent = getGeofencePendingIntent(context, note.id)

            try {
                LocationServices.getGeofencingClient(context)
                    .addGeofences(request, pendingIntent)
                    .addOnSuccessListener {
                        Log.d(TAG, "Geofence added: ${note.id} at ${location.address} (radius: ${radius}m)")
                    }
                    .addOnFailureListener { e ->
                        Log.e(TAG, "Failed to add geofence for note ${note.id}: ${e.message}", e)
                    }
            } catch (e: SecurityException) {
                Log.e(TAG, "SecurityException: Geofence add failed due to missing permission.", e)
            }
        }
    }


    fun removeGeofence(context: Context, noteId: String) {
        try {
            LocationServices.getGeofencingClient(context)
                .removeGeofences(listOf(noteId))
                .addOnSuccessListener {
                    Log.d(TAG, "Geofence removed: $noteId")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Failed to remove geofence $noteId: ${e.message}", e)
                }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException: Geofence remove failed.", e)
        }
    }
}