package com.gundil.planner.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import com.gundil.planner.core.PlannerGraph
import com.gundil.planner.core.model.Place
import com.gundil.planner.core.weather.RangeWeather
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

/** Saved places with weather for the next 3 hours. */
class PlacesScreen(carContext: CarContext) : Screen(carContext) {
    private val graph = PlannerGraph.get(carContext)
    private var items: List<Pair<Place, RangeWeather>>? = null

    init {
        lifecycleScope.launch {
            val places = graph.database.places().getAll()
            val now = System.currentTimeMillis()
            items = places.map { p ->
                async { p to graph.weather.forRange(p.latitude, p.longitude, now, now + 3 * 3_600_000L) }
            }.awaitAll()
            invalidate()
        }
    }

    override fun onGetTemplate(): Template {
        val builder = ListTemplate.Builder().setTitle("Places").setHeaderAction(Action.BACK)
        val data = items ?: return builder.setLoading(true).build()
        val list = ItemList.Builder().setNoItemsMessage("Add places in the phone app")
        data.take(MAX_ROWS).forEach { (place, weather) ->
            list.addItem(
                Row.Builder()
                    .setTitle(if (place.isDefault) "★ ${place.name}" else place.name)
                    .addText("Next 3 h: ${weather.shortText}")
                    .build()
            )
        }
        return builder.setSingleList(list.build()).build()
    }

    private companion object {
        const val MAX_ROWS = 6
    }
}
