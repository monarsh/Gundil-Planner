package com.gundil.planner.core.backup

import com.gundil.planner.core.data.PlannerDatabase
import com.gundil.planner.core.data.Settings
import com.gundil.planner.core.data.TemperatureUnit
import com.gundil.planner.core.model.EventPlace
import com.gundil.planner.core.model.Place
import com.gundil.planner.core.model.PlannerEvent
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Backup file format. Version 1. */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = 1,
    val appVersion: String = "",
    val exportedAtMillis: Long = 0,
    val settings: BackupSettings = BackupSettings(),
    val places: List<BackupPlace> = emptyList(),
    val events: List<BackupEvent>? = null,
) {
    companion object {
        const val FORMAT = "gundil-planner-backup"
    }
}

@Serializable
data class BackupSettings(
    val temperatureUnit: String = TemperatureUnit.CELSIUS.name,
    val autoUpdateCheck: Boolean = true,
    val includePrereleases: Boolean = true,
)

@Serializable
data class BackupPlace(
    val name: String,
    val address: String = "",
    val latitude: Double,
    val longitude: Double,
    val isDefault: Boolean = false,
)

@Serializable
data class BackupEvent(
    val title: String,
    val notes: String = "",
    val startMillis: Long,
    val endMillis: Long,
    val places: List<EventPlace> = emptyList(),
    val colorIndex: Int = 0,
)

data class ImportResult(val placesAdded: Int, val eventsAdded: Int, val settingsApplied: Boolean)

/** Exports and imports settings, saved places and (optionally) events as JSON. */
class BackupManager(private val db: PlannerDatabase, private val settings: Settings) {

    suspend fun export(appVersion: String, includeEvents: Boolean): String {
        val file = BackupFile(
            appVersion = appVersion,
            exportedAtMillis = System.currentTimeMillis(),
            settings = BackupSettings(
                temperatureUnit = settings.unit.value.name,
                autoUpdateCheck = settings.autoUpdateCheck.value,
                includePrereleases = settings.includePrereleases.value,
            ),
            places = db.places().getAll().map { BackupPlace(it.name, it.address, it.latitude, it.longitude, it.isDefault) },
            events = if (includeEvents) {
                db.events().getRange(Long.MIN_VALUE, Long.MAX_VALUE)
                    .map { BackupEvent(it.title, it.notes, it.startMillis, it.endMillis, it.places, it.colorIndex) }
            } else null,
        )
        return json.encodeToString(file)
    }

    /** Merges a backup: applies settings, adds places and events that do not exist yet. */
    suspend fun import(text: String): ImportResult {
        val file = runCatching { json.decodeFromString<BackupFile>(text) }
            .getOrElse { throw IllegalArgumentException("This is not a Gundil Planner backup file.") }
        require(file.format == BackupFile.FORMAT) { "This is not a Gundil Planner backup file." }

        runCatching { TemperatureUnit.valueOf(file.settings.temperatureUnit) }.getOrNull()?.let { settings.setUnit(it) }
        settings.setAutoUpdateCheck(file.settings.autoUpdateCheck)
        settings.setIncludePrereleases(file.settings.includePrereleases)

        val placeDao = db.places()
        val existing = placeDao.getAll()
        var placesAdded = 0
        var defaultId: Long? = null
        file.places.forEach { p ->
            val match = existing.firstOrNull { it.toEventPlace().sameSpot(p.latitude, p.longitude) }
            val id = match?.id ?: placeDao.upsert(Place(name = p.name, address = p.address, latitude = p.latitude, longitude = p.longitude))
                .also { placesAdded++ }
            if (p.isDefault) defaultId = id
        }
        defaultId?.let { placeDao.setDefault(it) }
            ?: run { if (existing.isEmpty()) placeDao.getAll().firstOrNull()?.let { placeDao.setDefault(it.id) } }

        var eventsAdded = 0
        file.events?.let { events ->
            val eventDao = db.events()
            val current = eventDao.getRange(Long.MIN_VALUE, Long.MAX_VALUE)
            events.forEach { e ->
                val dup = current.any { it.title == e.title && it.startMillis == e.startMillis && it.endMillis == e.endMillis }
                if (!dup && e.endMillis > e.startMillis) {
                    eventDao.upsert(PlannerEvent(title = e.title, notes = e.notes, startMillis = e.startMillis,
                        endMillis = e.endMillis, places = e.places, colorIndex = e.colorIndex))
                    eventsAdded++
                }
            }
        }
        return ImportResult(placesAdded, eventsAdded, settingsApplied = true)
    }

    companion object {
        val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
    }
}
