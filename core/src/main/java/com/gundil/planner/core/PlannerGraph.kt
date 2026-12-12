package com.gundil.planner.core

import android.content.Context
import com.gundil.planner.core.backup.BackupManager
import com.gundil.planner.core.data.PlannerDatabase
import com.gundil.planner.core.update.UpdateChecker
import com.gundil.planner.core.data.Settings
import com.gundil.planner.core.weather.GeocodingClient
import com.gundil.planner.core.weather.WeatherRepository

/** Manual dependency container shared by phone, Android Auto and Android Automotive. */
class PlannerGraph private constructor(context: Context) {
    val database = PlannerDatabase.build(context)
    val settings = Settings(context)
    val weather = WeatherRepository(settings)
    val geocoding = GeocodingClient()
    val backup = BackupManager(database, settings)
    val updates = UpdateChecker()

    companion object {
        @Volatile private var instance: PlannerGraph? = null

        fun get(context: Context): PlannerGraph =
            instance ?: synchronized(this) {
                instance ?: PlannerGraph(context.applicationContext).also { instance = it }
            }
    }
}
