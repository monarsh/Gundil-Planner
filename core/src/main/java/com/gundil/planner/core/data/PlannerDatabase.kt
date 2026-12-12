package com.gundil.planner.core.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gundil.planner.core.model.EventPlace
import com.gundil.planner.core.model.Place
import com.gundil.planner.core.model.PlannerEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Dao
interface EventDao {
    @Query("SELECT * FROM events WHERE endMillis > :fromMillis AND startMillis < :toMillis ORDER BY startMillis")
    fun observeRange(fromMillis: Long, toMillis: Long): Flow<List<PlannerEvent>>

    @Query("SELECT * FROM events WHERE endMillis > :fromMillis AND startMillis < :toMillis ORDER BY startMillis")
    suspend fun getRange(fromMillis: Long, toMillis: Long): List<PlannerEvent>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun get(id: Long): PlannerEvent?

    @Upsert
    suspend fun upsert(event: PlannerEvent): Long

    @Delete
    suspend fun delete(event: PlannerEvent)
}

@Dao
interface PlaceDao {
    @Query("SELECT * FROM places ORDER BY isDefault DESC, name")
    fun observeAll(): Flow<List<Place>>

    @Query("SELECT * FROM places ORDER BY isDefault DESC, name")
    suspend fun getAll(): List<Place>

    @Upsert
    suspend fun upsert(place: Place): Long

    @Delete
    suspend fun delete(place: Place)

    @Query("UPDATE places SET isDefault = (id = :id)")
    suspend fun setDefault(id: Long)

    @Transaction
    suspend fun insertAndMaybeDefault(place: Place): Long {
        val first = getAll().isEmpty()
        val id = upsert(place.copy(isDefault = false))
        if (first || place.isDefault) setDefault(id)
        return id
    }
}

class Converters {
    @TypeConverter
    fun placesToJson(places: List<EventPlace>): String = placesJson.encodeToString(places)

    @TypeConverter
    fun jsonToPlaces(json: String?): List<EventPlace> =
        if (json.isNullOrBlank()) emptyList() else runCatching { placesJson.decodeFromString<List<EventPlace>>(json) }.getOrDefault(emptyList())

    companion object {
        val placesJson = Json { ignoreUnknownKeys = true }
    }
}

@Database(entities = [PlannerEvent::class, Place::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class PlannerDatabase : RoomDatabase() {
    abstract fun events(): EventDao
    abstract fun places(): PlaceDao

    companion object {
        fun build(context: Context): PlannerDatabase =
            Room.databaseBuilder(context, PlannerDatabase::class.java, "gundil-planner.db")
                .addMigrations(MIGRATION_1_2)
                .build()

        /** Version 1 had one location per event. Version 2 stores a list of places as JSON. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE events_new (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, " +
                        "notes TEXT NOT NULL, startMillis INTEGER NOT NULL, endMillis INTEGER NOT NULL, " +
                        "places TEXT NOT NULL, colorIndex INTEGER NOT NULL)"
                )
                val converters = Converters()
                db.query("SELECT id, title, notes, startMillis, endMillis, locationName, latitude, longitude, colorIndex FROM events").use { c ->
                    while (c.moveToNext()) {
                        val places = if (!c.isNull(6) && !c.isNull(7)) {
                            listOf(EventPlace(c.getString(5) ?: "Place", "", c.getDouble(6), c.getDouble(7)))
                        } else emptyList()
                        val values = ContentValues().apply {
                            put("id", c.getLong(0))
                            put("title", c.getString(1))
                            put("notes", c.getString(2))
                            put("startMillis", c.getLong(3))
                            put("endMillis", c.getLong(4))
                            put("places", converters.placesToJson(places))
                            put("colorIndex", c.getInt(8))
                        }
                        db.insert("events_new", SQLiteDatabase.CONFLICT_REPLACE, values)
                    }
                }
                db.execSQL("DROP TABLE events")
                db.execSQL("ALTER TABLE events_new RENAME TO events")
            }
        }
    }
}
