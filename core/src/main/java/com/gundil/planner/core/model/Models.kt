package com.gundil.planner.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/** A saved location the user can reuse for events and weather checks. */
@Entity(tableName = "places")
data class Place(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val latitude: Double,
    val longitude: Double,
    val isDefault: Boolean = false,
) {
    fun toEventPlace() = EventPlace(name, address, latitude, longitude)
}

/** One place attached to an event. An event can have many places. */
@Serializable
data class EventPlace(
    val name: String,
    val detail: String = "",
    val latitude: Double,
    val longitude: Double,
) {
    /** True if both places point to the same spot (about 100 m). */
    fun sameSpot(lat: Double, lon: Double): Boolean =
        kotlin.math.abs(latitude - lat) < 0.001 && kotlin.math.abs(longitude - lon) < 0.001
}

/** A planned event with a time range and zero or more places. */
@Entity(tableName = "events")
data class PlannerEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val startMillis: Long,
    val endMillis: Long,
    val places: List<EventPlace> = emptyList(),
    val colorIndex: Int = 0,
) {
    val hasPlaces: Boolean get() = places.isNotEmpty()

    /** Short place text, for example "KLCC +2". */
    val placesText: String?
        get() = when (places.size) {
            0 -> null
            1 -> places[0].name
            else -> "${places[0].name} +${places.size - 1}"
        }
}

/** A search result from a place search service. */
data class GeoResult(
    val name: String,
    val detail: String,
    val latitude: Double,
    val longitude: Double,
) {
    fun toEventPlace() = EventPlace(name, detail, latitude, longitude)
}
