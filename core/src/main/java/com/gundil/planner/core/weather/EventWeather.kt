package com.gundil.planner.core.weather

import com.gundil.planner.core.model.EventPlace

/** Weather for one place of an event. */
data class PlaceWeather(val place: EventPlace, val weather: RangeWeather)

/**
 * Weather for an event across all of its places.
 * [combined] merges every place: the worst condition, the full temperature range and the highest rain chance.
 */
data class EventWeather(val places: List<PlaceWeather>) {

    private val ready: List<Pair<EventPlace, WeatherSummary>> =
        places.mapNotNull { pw -> (pw.weather as? RangeWeather.Ready)?.let { pw.place to it.summary } }

    val combined: RangeWeather
        get() = when {
            places.isEmpty() -> RangeWeather.NoLocation
            ready.isNotEmpty() -> RangeWeather.Ready(
                WeatherSummary.of(ready.flatMap { it.second.hours }, ready.first().second.unit)
            )
            else -> places.first().weather
        }

    /** The place with the worst weather, if any forecast is ready. */
    val worstPlace: EventPlace?
        get() = ready.maxByOrNull { it.second.worstCondition.severity * 1000 + it.second.maxPrecipitationProbability }?.first

    val shortText: String
        get() {
            val base = combined.shortText
            return if (ready.size > 1) "$base · ${places.size} places" else base
        }

    /** Advice merged across places, for example "Rain is likely. Bring an umbrella. (KLCC, Genting Highlands)". */
    val advisories: List<String>
        get() {
            val byAdvice = LinkedHashMap<String, MutableList<String>>()
            ready.forEach { (place, s) -> s.advisories.forEach { byAdvice.getOrPut(it) { mutableListOf() }.add(place.name) } }
            return byAdvice.map { (advice, names) -> if (places.size > 1) "$advice (${names.joinToString(", ")})" else advice }
        }

    companion object {
        val NONE = EventWeather(emptyList())
        fun loading(places: List<EventPlace>) = EventWeather(places.map { PlaceWeather(it, RangeWeather.Loading) })
    }
}
