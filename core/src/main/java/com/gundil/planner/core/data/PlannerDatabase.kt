package com.gundil.planner.core.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import com.gundil.planner.core.model.Place
import com.gundil.planner.core.model.PlannerEvent
import kotlinx.coroutines.flow.Flow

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

@Database(entities = [PlannerEvent::class, Place::class], version = 1, exportSchema = false)
abstract class PlannerDatabase : RoomDatabase() {
    abstract fun events(): EventDao
    abstract fun places(): PlaceDao

    companion object {
        fun build(context: Context): PlannerDatabase =
            Room.databaseBuilder(context, PlannerDatabase::class.java, "gundil-planner.db").build()
    }
}
