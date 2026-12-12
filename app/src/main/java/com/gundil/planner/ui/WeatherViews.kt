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
import com.gundil.planner.core.weather.RangeWeather
import com.gundil.planner.core.weather.WeatherSummary
import kotlin.math.roundToInt

/** Full weather block for an event or a preview: summary, advice and an hourly strip. */
@Composable
fun WeatherPanel(weather: RangeWeather, modifier: Modifier = Modifier) {
    OutlinedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Weather for this time range", style = MaterialTheme.typography.titleSmall)
            when (weather) {
                is RangeWeather.Ready -> ReadyWeather(weather.summary)
                else -> Text(weather.shortText, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ReadyWeather(s: WeatherSummary) {
    Text("${s.worstCondition.emoji} ${s.worstCondition.label}", style = MaterialTheme.typography.headlineSmall)
    Text(
        "${s.temperatureText} · up to ${s.maxPrecipitationProbability}% rain · " +
            "${"%.1f".format(s.totalPrecipitationMm)} mm · wind up to ${s.maxWindKmh.roundToInt()} km/h",
        style = MaterialTheme.typography.bodyMedium,
    )
    s.advisories.forEach { advice ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
            Text("⚠️ $advice", Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
        }
    }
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
