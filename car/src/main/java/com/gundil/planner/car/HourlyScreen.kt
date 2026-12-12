package com.gundil.planner.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.gundil.planner.core.TimeText
import com.gundil.planner.core.weather.WeatherSummary
import kotlin.math.roundToInt

/** Hour-by-hour weather across an event time range. */
class HourlyScreen(
    carContext: CarContext,
    private val title: String,
    private val summary: WeatherSummary,
) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        summary.hours.take(MAX_ROWS).forEach { h ->
            list.addItem(
                Row.Builder()
                    .setTitle("${TimeText.hour(h.epochSeconds)}  ${h.condition.emoji} ${h.temperature.roundToInt()}${summary.unit.symbol}")
                    .addText("${h.condition.label} · ${h.precipitationProbability}% rain · ${h.windSpeedKmh.roundToInt()} km/h wind")
                    .build()
            )
        }
        return ListTemplate.Builder()
            .setTitle(title)
            .setHeaderAction(Action.BACK)
            .setSingleList(list.build())
            .build()
    }

    private companion object {
        const val MAX_ROWS = 6
    }
}
