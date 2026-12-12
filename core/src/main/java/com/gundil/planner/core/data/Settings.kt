package com.gundil.planner.core.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class TemperatureUnit(val apiValue: String, val symbol: String) {
    CELSIUS("celsius", "°C"),
    FAHRENHEIT("fahrenheit", "°F"),
}

/** Small preferences store for user settings. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _unit = MutableStateFlow(
        runCatching { TemperatureUnit.valueOf(prefs.getString(KEY_UNIT, null) ?: "") }
            .getOrDefault(TemperatureUnit.CELSIUS)
    )
    val unit: StateFlow<TemperatureUnit> = _unit

    fun setUnit(unit: TemperatureUnit) {
        prefs.edit().putString(KEY_UNIT, unit.name).apply()
        _unit.value = unit
    }

    private companion object {
        const val KEY_UNIT = "temperature_unit"
    }
}
