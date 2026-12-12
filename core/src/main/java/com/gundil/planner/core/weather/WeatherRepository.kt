package com.gundil.planner.core.weather

import com.gundil.planner.core.data.Settings
import com.gundil.planner.core.data.TemperatureUnit
import com.gundil.planner.core.model.EventPlace
import com.gundil.planner.core.model.PlannerEvent
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Loads hourly forecasts from Open-Meteo (free, no API key) and caches them per location.
 */
class WeatherRepository(private val settings: Settings) {
    private val cache = HashMap<String, Forecast>()
    private val mutex = Mutex()

    suspend fun forecast(latitude: Double, longitude: Double, forceRefresh: Boolean = false): Forecast {
        val unit = settings.unit.value
        val key = String.format(Locale.US, "%.2f,%.2f,%s", latitude, longitude, unit.name)
        mutex.withLock {
            val cached = cache[key]
            if (!forceRefresh && cached != null &&
                System.currentTimeMillis() - cached.fetchedAtMillis < CACHE_TTL_MS
            ) return cached
        }
        val fresh = fetch(latitude, longitude, unit)
        mutex.withLock { cache[key] = fresh }
        return fresh
    }

    /** Weather for every place of an event over its time range. Loads places in parallel. Never throws. */
    suspend fun forEvent(event: PlannerEvent): EventWeather =
        forPlaces(event.places, event.startMillis, event.endMillis)

    /** Weather for many places over one time range. Never throws. */
    suspend fun forPlaces(places: List<EventPlace>, startMillis: Long, endMillis: Long): EventWeather = coroutineScope {
        EventWeather(
            places.map { p ->
                async { PlaceWeather(p, forRange(p.latitude, p.longitude, startMillis, endMillis)) }
            }.awaitAll()
        )
    }

    /** Weather for a location over a time range. Never throws. */
    suspend fun forRange(latitude: Double, longitude: Double, startMillis: Long, endMillis: Long): RangeWeather =
        if (endMillis < System.currentTimeMillis() - Forecast.HOUR_MS) RangeWeather.Past
        else try {
            forecast(latitude, longitude).summarise(startMillis, endMillis)
        } catch (e: Exception) {
            RangeWeather.Error(e.message ?: e.javaClass.simpleName)
        }

    fun clearCache() {
        cache.clear()
    }

    private suspend fun fetch(lat: Double, lon: Double, unit: TemperatureUnit): Forecast =
        withContext(Dispatchers.IO) {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                    "&hourly=temperature_2m,apparent_temperature,precipitation_probability,precipitation,weather_code,wind_speed_10m" +
                    "&temperature_unit=%s&wind_speed_unit=kmh&timeformat=unixtime&timezone=auto&forecast_days=16&past_days=1",
                lat, lon, unit.apiValue,
            )
            parseForecast(httpGet(url), lat, lon, unit)
        }

    companion object {
        private const val CACHE_TTL_MS = 30 * 60 * 1000L
        internal val json = Json { ignoreUnknownKeys = true }

        fun parseForecast(body: String, lat: Double, lon: Double, unit: TemperatureUnit): Forecast {
            val h = json.decodeFromString<ForecastDto>(body).hourly
            val hours = h.time.indices.mapNotNull { i ->
                val temp = h.temperature.getOrNull(i) ?: return@mapNotNull null
                HourlyWeather(
                    epochSeconds = h.time[i],
                    temperature = temp,
                    apparentTemperature = h.apparent.getOrNull(i) ?: temp,
                    precipitationProbability = h.precipProbability.getOrNull(i) ?: 0,
                    precipitationMm = h.precipitation.getOrNull(i) ?: 0.0,
                    windSpeedKmh = h.wind.getOrNull(i) ?: 0.0,
                    condition = WeatherCondition.fromCode(h.code.getOrNull(i) ?: -1),
                )
            }
            return Forecast(lat, lon, unit, hours, System.currentTimeMillis())
        }
    }
}

/** Identifies the app to free public APIs, as their usage policies ask. */
const val USER_AGENT = "GundilPlanner/1 (Android app)"

fun httpGet(url: String): String {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 10_000
    conn.readTimeout = 15_000
    conn.setRequestProperty("User-Agent", USER_AGENT)
    conn.setRequestProperty("Accept-Language", "en,ms")
    try {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        return text
    } finally {
        conn.disconnect()
    }
}

@Serializable
internal data class ForecastDto(val hourly: HourlyDto)

@Serializable
internal data class HourlyDto(
    val time: List<Long> = emptyList(),
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("apparent_temperature") val apparent: List<Double?> = emptyList(),
    @SerialName("precipitation_probability") val precipProbability: List<Int?> = emptyList(),
    @SerialName("precipitation") val precipitation: List<Double?> = emptyList(),
    @SerialName("weather_code") val code: List<Int?> = emptyList(),
    @SerialName("wind_speed_10m") val wind: List<Double?> = emptyList(),
)
