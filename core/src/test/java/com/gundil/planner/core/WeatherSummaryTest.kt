package com.gundil.planner.core

import com.gundil.planner.core.data.TemperatureUnit
import com.gundil.planner.core.weather.GeocodingClient
import com.gundil.planner.core.weather.RangeWeather
import com.gundil.planner.core.weather.WeatherCondition
import com.gundil.planner.core.weather.WeatherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherSummaryTest {
    private val base = 1_800_000_000L // epoch seconds, on an hour boundary
    private val body = """
        {"hourly":{
          "time":[${base},${base + 3600},${base + 7200},${base + 10800}],
          "temperature_2m":[10.0,12.5,15.0,11.0],
          "apparent_temperature":[9.0,11.0,14.0,10.0],
          "precipitation_probability":[10,70,40,0],
          "precipitation":[0.0,1.5,0.8,0.0],
          "weather_code":[1,63,95,3],
          "wind_speed_10m":[5.0,20.0,45.0,10.0]
        }}
    """.trimIndent()

    @Test
    fun summarisesOnlyHoursInRange() {
        val forecast = WeatherRepository.parseForecast(body, 0.0, 0.0, TemperatureUnit.CELSIUS)
        val result = forecast.summarise((base + 3600) * 1000, (base + 7200) * 1000, nowMillis = base * 1000)
        val s = (result as RangeWeather.Ready).summary
        assertEquals(2, s.hours.size)
        assertEquals(12.5, s.minTemp, 0.0)
        assertEquals(15.0, s.maxTemp, 0.0)
        assertEquals(70, s.maxPrecipitationProbability)
        assertEquals(WeatherCondition.THUNDERSTORM, s.worstCondition)
        assertTrue(s.advisories.any { it.contains("umbrella") })
        assertTrue(s.advisories.any { it.contains("wind") })
    }

    @Test
    fun rangeBeyondForecastIsTooFar() {
        val forecast = WeatherRepository.parseForecast(body, 0.0, 0.0, TemperatureUnit.CELSIUS)
        val far = (base + 86_400 * 30) * 1000
        assertEquals(RangeWeather.TooFar, forecast.summarise(far, far + 3_600_000, nowMillis = base * 1000))
    }

    @Test
    fun pastRangeIsPast() {
        val forecast = WeatherRepository.parseForecast(body, 0.0, 0.0, TemperatureUnit.CELSIUS)
        val now = (base + 86_400) * 1000
        assertEquals(RangeWeather.Past, forecast.summarise(base * 1000, base * 1000 + 3_600_000, nowMillis = now))
    }

    @Test
    fun parsesGeocoding() {
        val r = GeocodingClient.parse("""{"results":[{"name":"Kuala Lumpur","latitude":3.14,"longitude":101.69,"country":"Malaysia","admin1":"Kuala Lumpur"}]}""")
        assertEquals("Kuala Lumpur", r.single().name)
        assertEquals("Kuala Lumpur, Malaysia", r.single().detail)
    }
}
