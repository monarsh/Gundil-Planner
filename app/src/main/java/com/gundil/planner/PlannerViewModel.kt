package com.gundil.planner

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gundil.planner.core.PlannerGraph
import com.gundil.planner.core.TimeText
import com.gundil.planner.core.data.TemperatureUnit
import com.gundil.planner.core.model.EventPlace
import com.gundil.planner.core.model.GeoResult
import com.gundil.planner.core.model.Place
import com.gundil.planner.core.model.PlannerEvent
import com.gundil.planner.core.update.AppUpdate
import com.gundil.planner.core.weather.EventWeather
import com.gundil.planner.core.weather.Forecast
import com.gundil.planner.core.weather.RangeWeather
import com.gundil.planner.core.weather.WeatherSummary
import com.gundil.planner.update.ApkInstaller
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** State of the self-update flow. */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val update: AppUpdate) : UpdateState
    data class Downloading(val update: AppUpdate, val progress: Float) : UpdateState
    data class ReadyToInstall(val update: AppUpdate, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModel(app: Application) : AndroidViewModel(app) {
    private val graph = PlannerGraph.get(app)
    private val events = graph.database.events()
    private val placesDao = graph.database.places()
    private val settings = graph.settings

    val selectedDate = MutableStateFlow(LocalDate.now())
    val visibleMonth = MutableStateFlow(YearMonth.now())
    val unit: StateFlow<TemperatureUnit> = settings.unit
    val autoUpdateCheck: StateFlow<Boolean> = settings.autoUpdateCheck
    val includePrereleases: StateFlow<Boolean> = settings.includePrereleases

    /** Events for the visible month, plus a week either side for the grid edges. */
    val monthEvents: StateFlow<List<PlannerEvent>> = visibleMonth.flatMapLatest { m ->
        val from = TimeText.startOfDay(m.atDay(1).minusDays(7))
        val to = TimeText.startOfDay(m.atEndOfMonth().plusDays(8))
        events.observeRange(from, to)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val places: StateFlow<List<Place>> = placesDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Weather per event id, for all places of the event. */
    private val _eventWeather = MutableStateFlow<Map<Long, EventWeather>>(emptyMap())
    val eventWeather: StateFlow<Map<Long, EventWeather>> = _eventWeather

    /** Daytime (08:00–20:00) weather per day for the default place. */
    private val _dailyWeather = MutableStateFlow<Map<LocalDate, WeatherSummary>>(emptyMap())
    val dailyWeather: StateFlow<Map<LocalDate, WeatherSummary>> = _dailyWeather

    /** Weather for the next 3 hours per saved place id. */
    private val _placeWeather = MutableStateFlow<Map<Long, RangeWeather>>(emptyMap())
    val placeWeather: StateFlow<Map<Long, RangeWeather>> = _placeWeather

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState

    /** One-off messages for a snackbar. */
    val message = MutableStateFlow<String?>(null)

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
        maybeAutoCheckUpdate()
    }

    // ---------- Weather ----------

    private fun loadEventWeather(list: List<PlannerEvent>) {
        list.forEach { e ->
            if (_eventWeather.value[e.id]?.places?.map { it.place } != e.places) {
                _eventWeather.update { it + (e.id to EventWeather.loading(e.places)) }
            }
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

    /** Weather preview for the editor: all chosen places over the chosen time range. */
    suspend fun previewWeather(places: List<EventPlace>, start: Long, end: Long): EventWeather =
        graph.weather.forPlaces(places, start, end)

    // ---------- Calendar ----------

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

    // ---------- Places ----------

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

    suspend fun searchPlaces(query: String): Result<List<GeoResult>> = runCatching { graph.geocoding.search(query) }

    /** Name for a map point. Falls back to coordinates when offline. */
    suspend fun describePoint(lat: Double, lon: Double): GeoResult =
        graph.geocoding.reverse(lat, lon)
            ?: GeoResult("Pinned place", String.format(java.util.Locale.US, "%.4f, %.4f", lat, lon), lat, lon)

    // ---------- Settings ----------

    fun setUnit(unit: TemperatureUnit) = settings.setUnit(unit)
    fun setAutoUpdateCheck(enabled: Boolean) = settings.setAutoUpdateCheck(enabled)
    fun setIncludePrereleases(enabled: Boolean) = settings.setIncludePrereleases(enabled)

    // ---------- Export and import ----------

    fun exportTo(uri: Uri, includeEvents: Boolean) = viewModelScope.launch {
        runCatching {
            val text = graph.backup.export(BuildConfig.VERSION_NAME, includeEvents)
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
            }
        }.onSuccess { message.value = "Exported settings" + if (includeEvents) ", places and events." else " and places." }
            .onFailure { message.value = "Export failed: ${it.message}" }
    }

    fun importFrom(uri: Uri) = viewModelScope.launch {
        runCatching {
            val text = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            }
            graph.backup.import(text)
        }.onSuccess { r ->
            message.value = "Imported settings, ${r.placesAdded} new places and ${r.eventsAdded} new events."
            refreshWeather()
        }.onFailure { message.value = "Import failed: ${it.message}" }
    }

    // ---------- Self update ----------

    private fun maybeAutoCheckUpdate() {
        if (!settings.autoUpdateCheck.value) return
        if (System.currentTimeMillis() - settings.lastUpdateCheckMillis < 24 * Forecast.HOUR_MS) return
        checkForUpdate(silent = true)
    }

    fun checkForUpdate(silent: Boolean = false) = viewModelScope.launch {
        if (!silent) _updateState.value = UpdateState.Checking
        runCatching { graph.updates.check(BuildConfig.VERSION_NAME, settings.includePrereleases.value) }
            .onSuccess { u ->
                settings.lastUpdateCheckMillis = System.currentTimeMillis()
                _updateState.value = when {
                    u != null -> UpdateState.Available(u)
                    silent -> UpdateState.Idle
                    else -> UpdateState.UpToDate
                }
            }
            .onFailure { if (!silent) _updateState.value = UpdateState.Failed(it.message ?: "Update check failed") }
    }

    fun downloadUpdate(update: AppUpdate) = viewModelScope.launch {
        _updateState.value = UpdateState.Downloading(update, 0f)
        runCatching {
            ApkInstaller.download(getApplication(), update.apkUrl, update.apkName) { p ->
                _updateState.value = UpdateState.Downloading(update, p)
            }
        }.onSuccess { _updateState.value = UpdateState.ReadyToInstall(update, it) }
            .onFailure { _updateState.value = UpdateState.Failed(it.message ?: "Download failed") }
    }

    fun dismissUpdate() {
        _updateState.value = UpdateState.Idle
    }
}
