package com.gundil.planner.core

import com.gundil.planner.core.data.Converters
import com.gundil.planner.core.data.TemperatureUnit
import com.gundil.planner.core.model.EventPlace
import com.gundil.planner.core.model.MalaysiaPlaces
import com.gundil.planner.core.update.SemVer
import com.gundil.planner.core.update.UpdateChecker
import com.gundil.planner.core.weather.EventWeather
import com.gundil.planner.core.weather.GeocodingClient
import com.gundil.planner.core.weather.HourlyWeather
import com.gundil.planner.core.weather.PlaceWeather
import com.gundil.planner.core.weather.RangeWeather
import com.gundil.planner.core.weather.WeatherCondition
import com.gundil.planner.core.weather.WeatherSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiPlaceAndUpdateTest {
    private fun hour(t: Double, rain: Int, c: WeatherCondition) =
        HourlyWeather(0, t, t, rain, 0.0, 5.0, c)

    private fun ready(vararg h: HourlyWeather) = RangeWeather.Ready(WeatherSummary.of(h.toList(), TemperatureUnit.CELSIUS))

    private val klcc = EventPlace("KLCC", "", 3.1579, 101.7116)
    private val genting = EventPlace("Genting Highlands", "", 3.4236, 101.7932)

    @Test
    fun combinesWeatherAcrossPlaces() {
        val w = EventWeather(
            listOf(
                PlaceWeather(klcc, ready(hour(33.0, 10, WeatherCondition.PARTLY_CLOUDY))),
                PlaceWeather(genting, ready(hour(18.0, 80, WeatherCondition.RAIN))),
            )
        )
        val s = (w.combined as RangeWeather.Ready).summary
        assertEquals(18.0, s.minTemp, 0.0)
        assertEquals(33.0, s.maxTemp, 0.0)
        assertEquals(80, s.maxPrecipitationProbability)
        assertEquals(WeatherCondition.RAIN, s.worstCondition)
        assertEquals(genting, w.worstPlace)
        assertTrue(w.advisories.any { it.contains("umbrella") && it.contains("Genting Highlands") })
        assertTrue(w.shortText.endsWith("2 places"))
    }

    @Test
    fun noPlacesMeansNoLocation() {
        assertEquals(RangeWeather.NoLocation, EventWeather.NONE.combined)
    }

    @Test
    fun placesRoundTripThroughConverter() {
        val c = Converters()
        assertEquals(listOf(klcc, genting), c.jsonToPlaces(c.placesToJson(listOf(klcc, genting))))
        assertEquals(emptyList<EventPlace>(), c.jsonToPlaces(null))
    }

    @Test
    fun semverOrdersPrereleases() {
        val order = listOf("0.1.0-alpha.1", "0.1.0-alpha.2", "0.1.0-alpha.10", "0.1.0-beta.1", "0.1.0", "0.2.0-alpha.1", "1.0.0")
            .map { SemVer.parse(it)!! }
        assertEquals(order, order.shuffled().sorted())
        assertEquals("0.2.0-alpha.1", SemVer.parse("v0.2.0-alpha.1").toString())
    }

    @Test
    fun picksNewestPhoneApk() {
        val json = """[
          {"tag_name":"v0.2.0-alpha.1","prerelease":true,"html_url":"h","assets":[
            {"name":"gundil-planner-automotive-0.2.0-alpha.1.apk","browser_download_url":"a"},
            {"name":"gundil-planner-phone-0.2.0-alpha.1.apk","browser_download_url":"p"}]},
          {"tag_name":"v0.1.0-alpha.1","prerelease":true,"html_url":"h","assets":[
            {"name":"gundil-planner-phone-0.1.0-alpha.1.apk","browser_download_url":"old"}]}
        ]"""
        val releases = UpdateChecker.parseReleases(json)
        val update = UpdateChecker.pickUpdateForTest(releases, "0.1.0-alpha.1", true)
        assertEquals("0.2.0-alpha.1", update?.version)
        assertEquals("p", update?.apkUrl)
        assertNull(UpdateChecker.pickUpdateForTest(releases, "0.1.0-alpha.1", false))
        assertNull(UpdateChecker.pickUpdateForTest(releases, "0.2.0-alpha.1", true))
    }

    @Test
    fun parsesNominatim() {
        val body = """[{"lat":"3.1491540","lon":"101.7129531","name":"Pavilion Kuala Lumpur",
          "display_name":"Pavilion Kuala Lumpur, 168, Jalan Bukit Bintang, Bukit Bintang, Kuala Lumpur, 55100, Malaysia",
          "address":{"suburb":"Bukit Bintang","city":"Kuala Lumpur","state":"Kuala Lumpur"}}]"""
        val r = GeocodingClient.parseNominatim(body).single()
        assertEquals("Pavilion Kuala Lumpur", r.name)
        assertEquals("Bukit Bintang, Kuala Lumpur", r.detail)
        assertEquals(3.149154, r.latitude, 1e-6)
    }

    @Test
    fun malaysiaPresetsAreInsideMalaysia() {
        MalaysiaPlaces.all.forEach {
            assertTrue(it.name, it.latitude in MalaysiaPlaces.SOUTH..MalaysiaPlaces.NORTH)
            assertTrue(it.name, it.longitude in MalaysiaPlaces.WEST..MalaysiaPlaces.EAST)
        }
        assertTrue(MalaysiaPlaces.filter("sabah").size >= 3)
    }
}
