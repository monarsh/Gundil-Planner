package com.gundil.planner.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.gundil.planner.core.weather.EventWeather
import com.gundil.planner.core.weather.RangeWeather

/** One row per event place with its weather. Tap to navigate, or to see hourly weather. */
class PlaceWeatherListScreen(
    carContext: CarContext,
    private val title: String,
    private val weather: EventWeather,
    private val navigateOnClick: Boolean,
) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        weather.places.take(MAX_ROWS).forEach { pw ->
            val row = Row.Builder()
                .setTitle(pw.place.name)
                .addText(pw.weather.shortText)
            val ready = pw.weather as? RangeWeather.Ready
            when {
                navigateOnClick -> row.setOnClickListener { navigate(carContext, pw.place) }
                ready != null -> row.setOnClickListener {
                    screenManager.push(HourlyScreen(carContext, pw.place.name, ready.summary))
                }
            }
            list.addItem(row.build())
        }
        return ListTemplate.Builder()
            .setTitle(if (navigateOnClick) "Navigate to" else title)
            .setHeaderAction(Action.BACK)
            .setSingleList(list.build())
            .build()
    }

    private companion object {
        const val MAX_ROWS = 6
    }
}
