package com.gundil.planner.core.weather

import com.gundil.planner.core.model.GeoResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.net.URLEncoder
import java.util.Locale

/**
 * Place search focused on Malaysia.
 *
 * Primary: OpenStreetMap Nominatim, limited to Malaysia (`countrycodes=my`). OSM data is current
 * and includes malls, parks, schools, stations and streets.
 * Backup: Open-Meteo geocoding with `countryCode=MY` (towns and cities).
 */
class GeocodingClient {
    private val nominatimLock = Mutex()
    private var lastNominatimCall = 0L

    suspend fun search(query: String): List<GeoResult> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val osm = runCatching { searchOsm(q) }
        val list = osm.getOrNull().orEmpty()
        if (list.isNotEmpty()) return@withContext list
        val fallback = runCatching { searchOpenMeteo(q) }
        fallback.getOrNull()?.let { return@withContext it }
        throw (osm.exceptionOrNull() ?: fallback.exceptionOrNull() ?: IllegalStateException("Search failed"))
    }

    /** Name for a point on the map, for example a long-press. Returns null if offline. */
    suspend fun reverse(lat: Double, lon: Double): GeoResult? = withContext(Dispatchers.IO) {
        runCatching {
            throttle()
            val url = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=18&addressdetails=1&lat=%.6f&lon=%.6f",
                lat, lon,
            )
            parseNominatimItem(WeatherRepository.json.decodeFromString<NominatimItem>(httpGet(url)))
                ?.copy(latitude = lat, longitude = lon)
        }.getOrNull()
    }

    private suspend fun searchOsm(q: String): List<GeoResult> {
        throttle()
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=12" +
            "&countrycodes=my&q=" + URLEncoder.encode(q, "UTF-8")
        return parseNominatim(httpGet(url))
    }

    private fun searchOpenMeteo(q: String): List<GeoResult> {
        val url = "https://geocoding-api.open-meteo.com/v1/search?count=10&language=en&format=json&countryCode=MY&name=" +
            URLEncoder.encode(q, "UTF-8")
        return parse(httpGet(url))
    }

    /** Nominatim policy: at most 1 request per second. */
    private suspend fun throttle() = nominatimLock.withLock {
        val wait = 1100 - (System.currentTimeMillis() - lastNominatimCall)
        if (wait > 0) delay(wait)
        lastNominatimCall = System.currentTimeMillis()
    }

    companion object {
        /** Parses Open-Meteo geocoding results. */
        fun parse(body: String): List<GeoResult> =
            WeatherRepository.json.decodeFromString<GeoResponse>(body).results.orEmpty().map {
                GeoResult(
                    name = it.name,
                    detail = listOfNotNull(it.admin1, it.country).filter { s -> s.isNotBlank() }.joinToString(", "),
                    latitude = it.latitude,
                    longitude = it.longitude,
                )
            }

        /** Parses Nominatim search results. */
        fun parseNominatim(body: String): List<GeoResult> =
            WeatherRepository.json.decodeFromString<List<NominatimItem>>(body)
                .mapNotNull { parseNominatimItem(it) }
                .distinctBy { "${it.name}|${it.detail}" }

        internal fun parseNominatimItem(item: NominatimItem): GeoResult? {
            val lat = item.lat?.toDoubleOrNull() ?: return null
            val lon = item.lon?.toDoubleOrNull() ?: return null
            val parts = item.displayName.orEmpty().split(", ").map { it.trim() }.filter { it.isNotEmpty() }
            val name = item.name?.takeIf { it.isNotBlank() } ?: parts.firstOrNull() ?: return null
            val a = item.address
            val area = listOfNotNull(
                a?.suburb, a?.city ?: a?.town ?: a?.village ?: a?.county, a?.state,
            ).filter { it.isNotBlank() && it != name }.distinct()
            val detail = (if (area.isNotEmpty()) area else parts.drop(1).filter { it != "Malaysia" }.take(3))
                .joinToString(", ")
            return GeoResult(name, detail, lat, lon)
        }
    }
}

@Serializable
internal data class GeoResponse(val results: List<GeoDto>? = null)

@Serializable
internal data class GeoDto(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null,
)

@Serializable
internal data class NominatimItem(
    val lat: String? = null,
    val lon: String? = null,
    val name: String? = null,
    @kotlinx.serialization.SerialName("display_name") val displayName: String? = null,
    val address: NominatimAddress? = null,
)

@Serializable
internal data class NominatimAddress(
    val suburb: String? = null,
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val county: String? = null,
    val state: String? = null,
)
