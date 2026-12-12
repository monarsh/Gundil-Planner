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
import com.gundil.planner.core.model.EventPlace
import com.gundil.planner.core.model.PlannerEvent
import com.gundil.planner.core.weather.EventWeather
import java.util.Locale

/** Event details with combined weather for all places, advice and navigation. */
class EventDetailScreen(
    carContext: CarContext,
    private val event: PlannerEvent,
    private val weather: EventWeather,
) : Screen(carContext) {

    override fun onGetTemplate(): Template {
        val pane = Pane.Builder()
        pane.addRow(Row.Builder().setTitle("When").addText(TimeText.range(event.startMillis, event.endMillis)).build())
        pane.addRow(
            Row.Builder().setTitle(if (event.places.size > 1) "Places (${event.places.size})" else "Place")
                .addText(event.places.joinToString(" → ") { it.name }.ifEmpty { "No places set" })
                .build()
        )
        pane.addRow(Row.Builder().setTitle("Weather").addText(weather.shortText).build())
        pane.addRow(
            Row.Builder().setTitle("Advice").addText(weather.advisories.firstOrNull() ?: "No weather warnings.").build()
        )

        if (event.places.isNotEmpty()) {
            pane.addAction(
                Action.Builder().setTitle("Navigate")
                    .setOnClickListener {
                        if (event.places.size == 1) navigate(carContext, event.places[0])
                        else screenManager.push(PlaceWeatherListScreen(carContext, event.title, weather, navigateOnClick = true))
                    }
                    .build()
            )
            pane.addAction(
                Action.Builder().setTitle("By place")
                    .setOnClickListener {
                        screenManager.push(PlaceWeatherListScreen(carContext, event.title, weather, navigateOnClick = false))
                    }
                    .build()
            )
        }
        return PaneTemplate.Builder(pane.build())
            .setTitle(event.title)
            .setHeaderAction(Action.BACK)
            .build()
    }
}

/** Opens the car's navigation app for a place. */
internal fun navigate(carContext: CarContext, place: EventPlace) {
    val label = Uri.encode(place.name)
    val uri = Uri.parse(
        String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)", place.latitude, place.longitude, place.latitude, place.longitude, label)
    )
    try {
        carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, uri))
    } catch (e: Exception) {
        CarToast.makeText(carContext, "No navigation app found", CarToast.LENGTH_LONG).show()
    }
}
