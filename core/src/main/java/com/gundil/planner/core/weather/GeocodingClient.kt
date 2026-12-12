package com.gundil.planner.core.weather

import com.gundil.planner.core.model.GeoResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.net.URLEncoder

/** Place search through the Open-Meteo geocoding API (free, no API key). */
class GeocodingClient {
    suspend fun search(query: String): List<GeoResult> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val url = "https://geocoding-api.open-meteo.com/v1/search?count=10&language=en&format=json&name=" +
            URLEncoder.encode(q, "UTF-8")
        parse(httpGet(url))
    }

    companion object {
        fun parse(body: String): List<GeoResult> =
            WeatherRepository.json.decodeFromString<GeoResponse>(body).results.orEmpty().map {
                GeoResult(
                    name = it.name,
                    detail = listOfNotNull(it.admin1, it.country).filter { s -> s.isNotBlank() }.joinToString(", "),
                    latitude = it.latitude,
                    longitude = it.longitude,
                )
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
