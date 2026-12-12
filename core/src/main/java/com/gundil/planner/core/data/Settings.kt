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

    private val _autoUpdateCheck = MutableStateFlow(prefs.getBoolean(KEY_AUTO_UPDATE, true))
    /** Check GitHub for a new version when the app opens (at most once a day). */
    val autoUpdateCheck: StateFlow<Boolean> = _autoUpdateCheck

    private val _includePrereleases = MutableStateFlow(prefs.getBoolean(KEY_PRERELEASE, true))
    /** Offer pre-release versions (alpha, beta) as updates. */
    val includePrereleases: StateFlow<Boolean> = _includePrereleases

    var lastUpdateCheckMillis: Long
        get() = prefs.getLong(KEY_LAST_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_CHECK, value).apply()

    fun setUnit(unit: TemperatureUnit) {
        prefs.edit().putString(KEY_UNIT, unit.name).apply()
        _unit.value = unit
    }

    fun setAutoUpdateCheck(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_UPDATE, enabled).apply()
        _autoUpdateCheck.value = enabled
    }

    fun setIncludePrereleases(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PRERELEASE, enabled).apply()
        _includePrereleases.value = enabled
    }

    private companion object {
        const val KEY_UNIT = "temperature_unit"
        const val KEY_AUTO_UPDATE = "auto_update_check"
        const val KEY_PRERELEASE = "include_prereleases"
        const val KEY_LAST_CHECK = "last_update_check"
    }
}
