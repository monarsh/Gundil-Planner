package com.gundil.planner.core.weather

import com.gundil.planner.core.data.TemperatureUnit
import kotlin.math.roundToInt

/** One hour of forecast data. */
data class HourlyWeather(
    val epochSeconds: Long,
    val temperature: Double,
    val apparentTemperature: Double,
    val precipitationProbability: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val condition: WeatherCondition,
)

/** Forecast for a location, in one temperature unit. */
data class Forecast(
    val latitude: Double,
    val longitude: Double,
    val unit: TemperatureUnit,
    val hours: List<HourlyWeather>,
    val fetchedAtMillis: Long,
) {
    val coversUntilMillis: Long get() = (hours.lastOrNull()?.epochSeconds ?: 0L) * 1000 + HOUR_MS

    /** Summarises the forecast for a time range. Returns a non-[RangeWeather.Ready] state if no data covers it. */
    fun summarise(startMillis: Long, endMillis: Long, nowMillis: Long = System.currentTimeMillis()): RangeWeather {
        if (endMillis < nowMillis - HOUR_MS) return RangeWeather.Past
        if (startMillis >= coversUntilMillis) return RangeWeather.TooFar
        val fromSec = (startMillis / HOUR_MS) * HOUR_S
        val toSec = maxOf(endMillis / 1000, fromSec)
        val slice = hours.filter { it.epochSeconds in fromSec..toSec }
        if (slice.isEmpty()) return RangeWeather.Unavailable
        return RangeWeather.Ready(WeatherSummary.of(slice, unit))
    }

    companion object {
        const val HOUR_MS = 3_600_000L
        const val HOUR_S = 3_600L
    }
}

/** Aggregated weather over a time range. */
data class WeatherSummary(
    val hours: List<HourlyWeather>,
    val unit: TemperatureUnit,
    val minTemp: Double,
    val maxTemp: Double,
    val maxPrecipitationProbability: Int,
    val totalPrecipitationMm: Double,
    val maxWindKmh: Double,
    val worstCondition: WeatherCondition,
    val maxApparentTemp: Double = maxTemp,
) {
    val temperatureText: String
        get() {
            val lo = minTemp.roundToInt()
            val hi = maxTemp.roundToInt()
            return if (lo == hi) "$lo${unit.symbol}" else "$lo–$hi${unit.symbol}"
        }

    /** Short one-line text, for example "🌧️ Rain · 14–17°C · 80% rain". */
    val shortText: String
        get() = "${worstCondition.emoji} ${worstCondition.label} · $temperatureText · $maxPrecipitationProbability% rain"

    /** Practical advice for the user. */
    val advisories: List<String>
        get() = buildList {
            val maxC = toCelsius(maxTemp)
            val minC = toCelsius(minTemp)
            if (worstCondition == WeatherCondition.THUNDERSTORM) add("Thunderstorm risk. Plan an indoor option.")
            if (maxPrecipitationProbability >= 60 || totalPrecipitationMm >= 2.0) add("Rain is likely. Bring an umbrella.")
            else if (maxPrecipitationProbability >= 30) add("Rain is possible. Keep an umbrella near.")
            if (worstCondition == WeatherCondition.SNOW || worstCondition == WeatherCondition.FREEZING_RAIN)
                add("Snow or ice is possible. Allow extra travel time.")
            if (maxWindKmh >= 40) add("Strong wind (${maxWindKmh.roundToInt()} km/h). Secure loose items.")
            val feelsC = toCelsius(maxApparentTemp)
            if (feelsC >= 40) add("Feels like ${maxApparentTemp.roundToInt()}${unit.symbol}. Avoid long outdoor activity.")
            else if (maxC >= 32) add("Hot weather. Drink water and find shade.")
            if (minC <= 2) add("Near-freezing temperatures. Wear warm clothes.")
            if (worstCondition == WeatherCondition.FOG) add("Fog is possible. Drive with care.")
        }

    private fun toCelsius(t: Double) = if (unit == TemperatureUnit.FAHRENHEIT) (t - 32) * 5 / 9 else t

    companion object {
        fun of(hours: List<HourlyWeather>, unit: TemperatureUnit): WeatherSummary {
            require(hours.isNotEmpty())
            return WeatherSummary(
                hours = hours,
                unit = unit,
                minTemp = hours.minOf { it.temperature },
                maxTemp = hours.maxOf { it.temperature },
                maxPrecipitationProbability = hours.maxOf { it.precipitationProbability },
                totalPrecipitationMm = hours.sumOf { it.precipitationMm },
                maxWindKmh = hours.maxOf { it.windSpeedKmh },
                worstCondition = hours.maxBy { it.condition.severity }.condition,
                maxApparentTemp = hours.maxOf { it.apparentTemperature },
            )
        }
    }
}

/** Weather state for an event time range. */
sealed interface RangeWeather {
    data object Loading : RangeWeather
    data object NoLocation : RangeWeather
    data object Past : RangeWeather
    data object TooFar : RangeWeather
    data object Unavailable : RangeWeather
    data class Error(val message: String) : RangeWeather
    data class Ready(val summary: WeatherSummary) : RangeWeather

    /** Short text for lists and car screens. */
    val shortText: String
        get() = when (this) {
            Loading -> "Loading weather…"
            NoLocation -> "No location set"
            Past -> "Event has ended"
            TooFar -> "Forecast shows up to 16 days ahead"
            Unavailable -> "No forecast for this time"
            is Error -> "Weather offline: $message"
            is Ready -> summary.shortText
        }
}
