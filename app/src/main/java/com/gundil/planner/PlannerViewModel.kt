package com.gundil.planner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gundil.planner.core.PlannerGraph
import com.gundil.planner.core.TimeText
import com.gundil.planner.core.data.TemperatureUnit
import com.gundil.planner.core.model.GeoResult
import com.gundil.planner.core.model.Place
import com.gundil.planner.core.model.PlannerEvent
import com.gundil.planner.core.weather.Forecast
import com.gundil.planner.core.weather.RangeWeather
import com.gundil.planner.core.weather.WeatherSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModel(app: Application) : AndroidViewModel(app) {
    private val graph = PlannerGraph.get(app)
    private val events = graph.database.events()
    private val placesDao = graph.database.places()

    val selectedDate = MutableStateFlow(LocalDate.now())
    val visibleMonth = MutableStateFlow(YearMonth.now())
    val unit: StateFlow<TemperatureUnit> = graph.settings.unit

    /** Events for the visible month, plus a week either side for the grid edges. */
    val monthEvents: StateFlow<List<PlannerEvent>> = visibleMonth.flatMapLatest { m ->
        val from = TimeText.startOfDay(m.atDay(1).minusDays(7))
        val to = TimeText.startOfDay(m.atEndOfMonth().plusDays(8))
        events.observeRange(from, to)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val places: StateFlow<List<Place>> = placesDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Weather per event id. */
    private val _eventWeather = MutableStateFlow<Map<Long, RangeWeather>>(emptyMap())
    val eventWeather: StateFlow<Map<Long, RangeWeather>> = _eventWeather

    /** Daytime (08:00–20:00) weather per day for the default place. */
    private val _dailyWeather = MutableStateFlow<Map<LocalDate, WeatherSummary>>(emptyMap())
    val dailyWeather: StateFlow<Map<LocalDate, WeatherSummary>> = _dailyWeather

    /** Weather for the next 3 hours per place id. */
    private val _placeWeather = MutableStateFlow<Map<Long, RangeWeather>>(emptyMap())
    val placeWeather: StateFlow<Map<Long, RangeWeather>> = _placeWeather

    init {
        viewModelScope.launch {
            combine(monthEvents, unit) { list, _ -> list }.collect { loadEventWeather(it) }
        }
        viewModelScope.launch {
            combine(places, unit) { list, _ -> list }.collect { list ->
                loadDailyWeather(list.firstOrNull { it.isDefault } ?: list.firstOrNull())
                loadPlaceWeather(list)
            }
        }
    }

    private fun loadEventWeather(list: List<PlannerEvent>) {
        list.forEach { e ->
            _eventWeather.update { it + (e.id to RangeWeather.Loading) }
            viewModelScope.launch {
                val w = graph.weather.forEvent(e)
                _eventWeather.update { it + (e.id to w) }
            }
        }
    }

    private fun loadPlaceWeather(list: List<Place>) {
        val now = System.currentTimeMillis()
        list.forEach { p ->
            viewModelScope.launch {
                val w = graph.weather.forRange(p.latitude, p.longitude, now, now + 3 * Forecast.HOUR_MS)
                _placeWeather.update { it + (p.id to w) }
            }
        }
    }

    private suspend fun loadDailyWeather(place: Place?) {
        if (place == null) {
            _dailyWeather.value = emptyMap()
            return
        }
        val forecast = runCatching { graph.weather.forecast(place.latitude, place.longitude) }.getOrNull() ?: return
        val today = LocalDate.now()
        _dailyWeather.value = (0L..15L).mapNotNull { offset ->
            val day = today.plusDays(offset)
            val start = TimeText.startOfDay(day) + 8 * Forecast.HOUR_MS
            val r = forecast.summarise(start, start + 12 * Forecast.HOUR_MS)
            (r as? RangeWeather.Ready)?.let { day to it.summary }
        }.toMap()
    }

    fun refreshWeather() {
        graph.weather.clearCache()
        loadEventWeather(monthEvents.value)
        loadPlaceWeather(places.value)
        viewModelScope.launch {
            loadDailyWeather(places.value.firstOrNull { it.isDefault } ?: places.value.firstOrNull())
        }
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        visibleMonth.value = YearMonth.from(date)
    }

    fun showMonth(month: YearMonth) {
        visibleMonth.value = month
    }

    fun eventsOn(date: LocalDate, list: List<PlannerEvent>): List<PlannerEvent> {
        val start = TimeText.startOfDay(date)
        val end = TimeText.startOfDay(date.plusDays(1))
        return list.filter { it.endMillis > start && it.startMillis < end }
    }

    fun saveEvent(event: PlannerEvent) = viewModelScope.launch { events.upsert(event) }
    fun deleteEvent(event: PlannerEvent) = viewModelScope.launch { events.delete(event) }

    fun addPlace(result: GeoResult, name: String) = viewModelScope.launch {
        placesDao.insertAndMaybeDefault(
            Place(name = name.ifBlank { result.name }, address = result.detail, latitude = result.latitude, longitude = result.longitude)
        )
    }

    fun deletePlace(place: Place) = viewModelScope.launch {
        placesDao.delete(place)
        if (place.isDefault) placesDao.getAll().firstOrNull()?.let { placesDao.setDefault(it.id) }
    }

    fun setDefaultPlace(place: Place) = viewModelScope.launch { placesDao.setDefault(place.id) }

    fun setUnit(unit: TemperatureUnit) {
        graph.settings.setUnit(unit)
    }

    suspend fun searchPlaces(query: String): Result<List<GeoResult>> = runCatching { graph.geocoding.search(query) }

    /** Weather preview for the editor: location plus time range before the event is saved. */
    suspend fun previewWeather(lat: Double, lon: Double, start: Long, end: Long): RangeWeather =
        graph.weather.forRange(lat, lon, start, end)
}
