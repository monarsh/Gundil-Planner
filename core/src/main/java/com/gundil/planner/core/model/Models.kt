package com.gundil.planner.core.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A saved location the user can reuse for events and weather checks. */
@Entity(tableName = "places")
data class Place(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val latitude: Double,
    val longitude: Double,
    val isDefault: Boolean = false,
)

/** A planned event with a time range and an optional location. */
@Entity(tableName = "events")
data class PlannerEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val startMillis: Long,
    val endMillis: Long,
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val colorIndex: Int = 0,
) {
    val hasLocation: Boolean get() = latitude != null && longitude != null
}

/** A search result from the geocoding service. */
data class GeoResult(
    val name: String,
    val detail: String,
    val latitude: Double,
    val longitude: Double,
)
