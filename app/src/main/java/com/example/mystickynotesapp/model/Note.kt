package com.example.mystickynotesapp.model

import android.os.Parcelable
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.parcelize.Parcelize
import java.util.Date

@Parcelize
data class Note(

    val id: String = "",

    val userId: String = "",

    val content: String = "",
    val color: String = "yellow",
    @ServerTimestamp
    val timestamp: Date? = null,

    val reminderTime: Long? = null,
    val location: LocationReminder? = null
) : Parcelable

@Parcelize
data class LocationReminder(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radius: Float = 100f,
    val address: String? = null
) : Parcelable {
    override fun toString(): String = address ?: "(${"%.5f".format(latitude)}, ${"%.5f".format(longitude)})"
}