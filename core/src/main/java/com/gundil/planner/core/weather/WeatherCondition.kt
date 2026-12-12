package com.gundil.planner.core.weather

/** WMO weather interpretation codes, as used by Open-Meteo. */
enum class WeatherCondition(val label: String, val emoji: String, val severity: Int) {
    CLEAR("Clear", "☀️", 0),
    MAINLY_CLEAR("Mainly clear", "🌤️", 1),
    PARTLY_CLOUDY("Partly cloudy", "⛅", 2),
    OVERCAST("Overcast", "☁️", 3),
    FOG("Fog", "🌫️", 4),
    DRIZZLE("Drizzle", "🌦️", 5),
    SHOWERS("Rain showers", "🌦️", 6),
    RAIN("Rain", "🌧️", 7),
    HEAVY_RAIN("Heavy rain", "🌧️", 8),
    SNOW("Snow", "🌨️", 9),
    FREEZING_RAIN("Freezing rain", "🧊", 10),
    THUNDERSTORM("Thunderstorm", "⛈️", 11),
    UNKNOWN("Unknown", "❔", -1);

    companion object {
        fun fromCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1 -> MAINLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57, 66, 67 -> FREEZING_RAIN
            61, 63 -> RAIN
            65 -> HEAVY_RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            80, 81, 82 -> SHOWERS
            95, 96, 99 -> THUNDERSTORM
            else -> UNKNOWN
        }
    }
}
