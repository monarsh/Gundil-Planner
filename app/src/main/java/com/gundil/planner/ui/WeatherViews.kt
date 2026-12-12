package com.gundil.planner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gundil.planner.core.TimeText
import com.gundil.planner.core.weather.EventWeather
import com.gundil.planner.core.weather.RangeWeather
import com.gundil.planner.core.weather.WeatherSummary
import kotlin.math.roundToInt

/** Combined weather for all places of an event, then one panel per place. */
@Composable
fun EventWeatherPanels(weather: EventWeather, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (weather.places.isEmpty()) {
            WeatherPanel(RangeWeather.NoLocation, title = "Weather")
            return@Column
        }
        if (weather.places.size > 1) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("All ${weather.places.size} places", style = MaterialTheme.typography.titleSmall)
                    when (val c = weather.combined) {
                        is RangeWeather.Ready -> {
                            val s = c.summary
                            Text("${s.worstCondition.emoji} ${s.worstCondition.label}", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "${s.temperatureText} · up to ${s.maxPrecipitationProbability}% rain · wind up to ${s.maxWindKmh.roundToInt()} km/h",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            weather.worstPlace?.let {
                                Text("Worst weather: ${it.name}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        else -> Text(c.shortText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    weather.advisories.forEach { Advice(it) }
                }
            }
        }
        weather.places.forEachIndexed { i, pw ->
            val label = if (weather.places.size > 1) "${i + 1}. ${pw.place.name}" else pw.place.name
            WeatherPanel(pw.weather, title = label, subtitle = pw.place.detail, showAdvice = weather.places.size == 1)
        }
    }
}

@Composable
private fun Advice(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
        Text("⚠️ $text", Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
    }
}

/** Weather block for one place: summary, advice and an hourly strip. */
@Composable
fun WeatherPanel(
    weather: RangeWeather,
    modifier: Modifier = Modifier,
    title: String = "Weather for this time range",
    subtitle: String = "",
    showAdvice: Boolean = true,
) {
    OutlinedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when (weather) {
                is RangeWeather.Ready -> ReadyWeather(weather.summary, showAdvice)
                else -> Text(weather.shortText, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ReadyWeather(s: WeatherSummary, showAdvice: Boolean) {
    Text("${s.worstCondition.emoji} ${s.worstCondition.label}", style = MaterialTheme.typography.headlineSmall)
    Text(
        "${s.temperatureText} · up to ${s.maxPrecipitationProbability}% rain · " +
            "${"%.1f".format(s.totalPrecipitationMm)} mm · wind up to ${s.maxWindKmh.roundToInt()} km/h",
        style = MaterialTheme.typography.bodyMedium,
    )
    if (showAdvice) s.advisories.forEach { Advice(it) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(s.hours) { h ->
            Card {
                Column(Modifier.width(64.dp).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(TimeText.hour(h.epochSeconds), style = MaterialTheme.typography.labelSmall)
                    Text(h.condition.emoji, fontSize = 22.sp)
                    Text("${h.temperature.roundToInt()}${s.unit.symbol}", style = MaterialTheme.typography.labelLarge)
                    Text("💧${h.precipitationProbability}%", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
