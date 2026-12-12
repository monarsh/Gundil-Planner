package com.gundil.planner.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.SectionedItemList
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import com.gundil.planner.core.PlannerGraph
import com.gundil.planner.core.TimeText
import com.gundil.planner.core.model.PlannerEvent
import com.gundil.planner.core.weather.EventWeather
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Upcoming events for the next 7 days, grouped by day, with weather for each event. */
class AgendaScreen(carContext: CarContext) : Screen(carContext) {
    private val graph = PlannerGraph.get(carContext)
    private var items: List<Pair<PlannerEvent, EventWeather>>? = null

    init {
        lifecycleScope.launch { load() }
    }

    private suspend fun load() {
        val now = System.currentTimeMillis()
        val until = TimeText.startOfDay(LocalDate.now().plusDays(7))
        val events = graph.database.events().getRange(now, until)
        items = events.map { it to EventWeather.loading(it.places) }
        invalidate()
        items = events.map { e -> lifecycleScope.async { e to graph.weather.forEvent(e) } }.awaitAll()
        invalidate()
    }

    override fun onGetTemplate(): Template {
        val builder = ListTemplate.Builder()
            .setTitle("Gundil Planner")
            .setHeaderAction(Action.APP_ICON)
            .setActionStrip(
                ActionStrip.Builder()
                    .addAction(
                        Action.Builder().setTitle("Places")
                            .setOnClickListener { screenManager.push(PlacesScreen(carContext)) }
                            .build()
                    )
                    .addAction(
                        Action.Builder().setTitle("Refresh")
                            .setOnClickListener {
                                graph.weather.clearCache()
                                lifecycleScope.launch { load() }
                            }
                            .build()
                    )
                    .build()
            )
        val data = items
        if (data == null) return builder.setLoading(true).build()
        if (data.isEmpty()) {
            return builder.setSingleList(
                ItemList.Builder().setNoItemsMessage("No events in the next 7 days").build()
            ).build()
        }
        val today = LocalDate.now()
        data.groupBy { TimeText.date(it.first.startMillis).coerceAtLeast(today) }
            .toSortedMap()
            .entries.take(MAX_SECTIONS)
            .forEach { (day, rows) ->
                val list = ItemList.Builder()
                rows.take(MAX_ROWS).forEach { (event, weather) ->
                    val place = event.placesText?.let { " · $it" }.orEmpty()
                    list.addItem(
                        Row.Builder()
                            .setTitle(event.title)
                            .addText(TimeText.range(event.startMillis, event.endMillis) + place)
                            .addText(if (event.hasPlaces) weather.shortText else "No places set")
                            .setOnClickListener { screenManager.push(EventDetailScreen(carContext, event, weather)) }
                            .build()
                    )
                }
                builder.addSectionedList(SectionedItemList.create(list.build(), TimeText.relativeDay(day, today)))
            }
        return builder.build()
    }

    private companion object {
        const val MAX_SECTIONS = 4
        const val MAX_ROWS = 6
    }
}
