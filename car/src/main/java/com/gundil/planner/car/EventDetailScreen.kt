package com.gundil.planner.car

import android.content.Intent
import android.net.Uri
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.gundil.planner.core.TimeText
import com.gundil.planner.core.model.PlannerEvent
import com.gundil.planner.core.weather.RangeWeather
import java.util.Locale

/** Event details with weather advice and a navigation action. */
class EventDetailScreen(
    carContext: CarContext,
    private val event: PlannerEvent,
    private val weather: RangeWeather,
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val pane = Pane.Builder()
        pane.addRow(Row.Builder().setTitle("When").addText(TimeText.range(event.startMillis, event.endMillis)).build())
        pane.addRow(Row.Builder().setTitle("Where").addText(event.locationName ?: "No location set").build())
        pane.addRow(Row.Builder().setTitle("Weather").addText(weather.shortText).build())
        if (weather is RangeWeather.Ready) {
            val advice = weather.summary.advisories.firstOrNull() ?: "No weather warnings."
            pane.addRow(Row.Builder().setTitle("Advice").addText(advice).build())
        }

        val lat = event.latitude
        val lon = event.longitude
        if (lat != null && lon != null) {
            pane.addAction(
                Action.Builder().setTitle("Navigate")
                    .setOnClickListener {
                        val label = Uri.encode(event.locationName ?: event.title)
                        val uri = Uri.parse(String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)", lat, lon, lat, lon, label))
                        try {
                            carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, uri))
                        } catch (e: Exception) {
                            CarToast.makeText(carContext, "No navigation app found", CarToast.LENGTH_LONG).show()
                        }
                    }
                    .build()
            )
        }
        if (weather is RangeWeather.Ready) {
            pane.addAction(
                Action.Builder().setTitle("Hourly")
                    .setOnClickListener { screenManager.push(HourlyScreen(carContext, event.title, weather.summary)) }
                    .build()
            )
        }
        return PaneTemplate.Builder(pane.build())
            .setTitle(event.title)
            .setHeaderAction(Action.BACK)
            .build()
    }
}
