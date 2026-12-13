package codes.chrishorner.socketweather.data

import codes.chrishorner.socketweather.test.Fixtures
import com.google.common.truth.Truth.assertThat
import com.squareup.moshi.JsonDataException
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class BomMappingTest {

  private val now = Instant.parse("2026-12-12T02:00:00Z") // 1pm, 12 Dec, in Melbourne.
  private val melbourne = ZoneId.of("Australia/Melbourne")

  private val placeDetails = Fixtures.parse<PlaceResponse>("place_details.json")
  private val coordinateSearch = Fixtures.parse<PlaceResponse>("search_coordinate.json")
  private val autocomplete = Fixtures.parse<PlaceSearchResponse>("autocomplete_fitzroy.json")
  private val observations = Fixtures.parse<ObservationsResponse>("observations_latest.json")
  private val daily = Fixtures.parse<DailyForecastResponse>("forecast_daily.json")
  private val threeHourly = Fixtures.parse<ThreeHourlyForecastResponse>("forecast_3hourly.json")
  private val oneHourly = Fixtures.parse<OneHourlyForecastResponse>("forecast_1hourly.json")
  private val astro = Fixtures.parse<AstroResponse>("forecast_astro.json")
  private val texts = Fixtures.parse<TextsResponse>("forecast_texts.json")

  private val fitzroyNorth = Location(
    id = "o246581746",
    name = "Fitzroy North",
    state = "VIC",
    latitude = -37.783332,
    longitude = 144.983707,
    timezone = melbourne,
    forecastGridX = 553,
    forecastGridY = 144,
    stationId = "86338",
    localityAac = "VIC_PT042",
  )

  private fun forecast(
    observations: ObservationsResponse = this.observations,
    daily: DailyForecastResponse = this.daily,
    now: Instant = this.now,
  ) = buildForecast(fitzroyNorth, observations, daily, threeHourly, oneHourly, astro, texts, now)

  @Test fun `location from place details uses hierarchy state`() {
    assertThat(placeDetails.place!!.state).isNull()
    assertThat(placeDetails.toLocation()).isEqualTo(fitzroyNorth)
  }

  @Test fun `location from coordinate search uses place grid cell`() {
    // coordinate_information has a different grid cell (554, 144). The place's must win.
    assertThat(coordinateSearch.toLocation()).isEqualTo(fitzroyNorth)
  }

  @Test fun `location station falls back to first nearby station`() {
    val place = placeDetails.place!!
    val withoutNearest = place.copy(location_hierarchy = place.location_hierarchy!!.copy(nearest = null))
    assertThat(withoutNearest.toLocation().stationId).isEqualTo("86038")
  }

  @Test fun `search results exclude weather stations`() {
    val results = autocomplete.toSearchResults()
    assertThat(results.map { it.id }).containsExactly(
      "o2089501965", "o250736012", "bwa_pt027", "o6042482272", "o10560895322", "o246581746",
    ).inOrder()
    assertThat(results[2]).isEqualTo(
      SearchResult(id = "bwa_pt027", name = "Fitzroy Crossing", postcode = "6765", state = "WA")
    )
  }

  @Test fun `night is outside sunrise to sunset`() {
    val expected = mapOf(
      "2026-12-12T02:00:00Z" to false, // Afternoon.
      "2026-12-12T09:35:59Z" to true, // Sunset.
      "2026-12-12T10:00:00Z" to true, // After sunset.
      "2026-12-12T18:00:00Z" to true, // Before sunrise.
      "2026-12-12T18:51:48Z" to false, // Sunrise.
    )
    val actual = expected.keys.associateWith { isNight(astro, Instant.parse(it)) }
    assertThat(actual).isEqualTo(expected)
  }

  @Test fun `no matching astro day is day`() {
    assertThat(isNight(astro, Instant.parse("2027-01-01T12:00:00Z"))).isFalse()
    assertThat(isNight(AstroResponse(fcst = null), now)).isFalse()
    val nullTimes = AstroResponse(
      AstroResponse.Fcst(listOf(AstroResponse.Day(Instant.parse("2026-12-11T13:00:00Z"), AstroResponse.Astro(null, null))))
    )
    assertThat(isNight(nullTimes, Instant.parse("2026-12-12T12:00:00Z"))).isFalse()
  }

  @Test fun `days before today are dropped`() {
    // 1pm, 13 Dec, in Melbourne.
    val forecast = forecast(now = Instant.parse("2026-12-13T02:00:00Z"))
    assertThat(forecast.todayForecast.date).isEqualTo(Instant.parse("2026-12-12T13:00:00Z"))
    assertThat(forecast.upcomingForecasts).hasSize(5)
  }

  @Test fun `upcoming days missing a max temperature or icon are dropped`() {
    val days = daily.fcst!!.daily!!
    fun DailyForecastResponse.Day.withSurfAir(
      transform: DailyForecastResponse.SurfAir.() -> DailyForecastResponse.SurfAir,
    ) = copy(atm = atm!!.copy(surf_air = atm!!.surf_air!!.transform()))

    val modified = days.toMutableList()
    modified[1] = days[1].withSurfAir { copy(temp_max_cel = null) }
    modified[2] = days[2].withSurfAir { copy(weather = ApiIconWeather(icon_code = null)) }

    val forecast = forecast(daily = DailyForecastResponse(DailyForecastResponse.Fcst(modified)))
    assertThat(forecast.upcomingForecasts.map { it.date }).containsExactly(
      Instant.parse("2026-12-14T13:00:00Z"),
      Instant.parse("2026-12-15T13:00:00Z"),
      Instant.parse("2026-12-16T13:00:00Z"),
      Instant.parse("2026-12-17T13:00:00Z"),
    ).inOrder()
  }

  @Test fun `today is kept without a max temperature or icon`() {
    val today = daily.fcst!!.daily!![0]
    val sparseToday = today.copy(
      atm = today.atm!!.copy(surf_air = today.atm!!.surf_air!!.copy(temp_max_cel = null, weather = null))
    )
    val days = listOf(sparseToday) + daily.fcst!!.daily!!.drop(1)
    val forecast = forecast(daily = DailyForecastResponse(DailyForecastResponse.Fcst(days)))
    assertThat(forecast.todayForecast.date).isEqualTo(Instant.parse("2026-12-11T13:00:00Z"))
    assertThat(forecast.todayForecast.temp_max).isNull()
    assertThat(forecast.iconDescriptor).isNull()
  }

  @Test fun `no days left fails`() {
    assertThrows(JsonDataException::class.java) { forecast(now = Instant.parse("2026-12-20T02:00:00Z")) }
    assertThrows(JsonDataException::class.java) { forecast(daily = DailyForecastResponse(fcst = null)) }
  }

  @Test fun `date forecast maps fields`() {
    assertThat(forecast().todayForecast).isEqualTo(
      DateForecast(
        date = Instant.parse("2026-12-11T13:00:00Z"),
        temp_min = 14,
        temp_max = 33,
        extended_text = "Sunny. Winds easterly 15 to 20 km/h shifting south to southwesterly in the early afternoon then becoming light in the late evening.",
        short_text = "Sunny.",
        icon_descriptor = "sunny",
        rain = Rain(chance = 4),
        uv = Uv(
          max_index = 13,
          start_time = Instant.parse("2026-12-11T21:50:00Z"),
          end_time = Instant.parse("2026-12-12T06:40:00Z"),
        ),
      )
    )
  }

  @Test fun `text matches by date`() {
    val forecast = forecast()
    val tomorrow = forecast.upcomingForecasts[0]
    assertThat(tomorrow.short_text).isEqualTo("Shower or two.")
    assertThat(tomorrow.extended_text).startsWith("Partly cloudy. High chance of showers")
    assertThat(forecast.upcomingForecasts[5].short_text).isEqualTo("Partly cloudy.")
  }

  @Test fun `current conditions come from observations`() {
    val forecast = forecast()
    assertThat(forecast.currentTemp).isEqualTo(26.5f)
    assertThat(forecast.tempFeelsLike).isEqualTo(26.39f)
    assertThat(forecast.humidity).isEqualTo(53)
    // 2.881 m/s = 10.37 km/h
    assertThat(forecast.wind).isEqualTo(Wind(speed_kilometre = 10, direction = "SSW"))
    assertThat(forecast.iconDescriptor).isEqualTo("sunny")
    assertThat(forecast.night).isFalse()
    assertThat(forecast.highTemp).isEqualTo(33)
    assertThat(forecast.lowTemp).isEqualTo(14)
  }

  @Test fun `night uses now`() {
    // 9pm local, after sunset.
    assertThat(forecast(now = Instant.parse("2026-12-12T10:00:00Z")).night).isTrue()
  }

  @Test fun `missing optional observations are null`() {
    val obs = ObservationsResponse(
      ObservationsResponse.Observations(
        temp = ObservationsResponse.Temp(26.5, null, null, null, null),
        wind = ObservationsResponse.Wind(speed_10m_mps = null, dirn_10m_ord = "SSW"),
      )
    )
    val forecast = forecast(observations = obs)
    assertThat(forecast.tempFeelsLike).isNull()
    assertThat(forecast.humidity).isNull()
    assertThat(forecast.wind).isNull()
  }

  @Test fun `high and low fall back to observed extremes`() {
    val forecast = forecast(daily = dailyWithoutTodayTemps())
    assertThat(forecast.todayForecast.temp_max).isNull()
    assertThat(forecast.todayForecast.temp_min).isNull()
    assertThat(forecast.highTemp).isEqualTo(29) // 28.9
    assertThat(forecast.lowTemp).isEqualTo(14) // 13.7
  }

  @Test fun `high and low fall back to current temperature`() {
    val obsTemp = observations.obs!!.temp!!.copy(dry_bulb_max_cel = null, dry_bulb_min_cel = null)
    val obs = observations.copy(obs = observations.obs!!.copy(temp = obsTemp))
    val forecast = forecast(observations = obs, daily = dailyWithoutTodayTemps())
    assertThat(forecast.highTemp).isEqualTo(27) // 26.5
    assertThat(forecast.lowTemp).isEqualTo(27)
  }

  private fun dailyWithoutTodayTemps(): DailyForecastResponse {
    val days = daily.fcst!!.daily!!
    val today = days[0]
    val surfAir = today.atm!!.surf_air!!.copy(temp_max_cel = null, temp_min_cel = null)
    val newToday = today.copy(atm = today.atm!!.copy(surf_air = surfAir))
    return DailyForecastResponse(DailyForecastResponse.Fcst(listOf(newToday) + days.drop(1)))
  }

  @Test fun `hourly joins temperatures with 3-hourly rain and icons`() {
    val hourly = forecast().hourlyForecasts
    assertThat(hourly).hasSize(MAX_HOURLY_FORECASTS)

    fun entry(time: String, temp: Int, rain: Int, icon: String, night: Boolean) =
      HourlyForecast(Instant.parse(time), temp, Rain(rain), icon, night)

    assertThat(hourly.take(9)).containsExactly(
      entry("2026-12-12T02:00:00Z", temp = 29, rain = 1, icon = "sunny", night = false), // 28.5
      entry("2026-12-12T05:00:00Z", temp = 32, rain = 1, icon = "sunny", night = false),
      entry("2026-12-12T08:00:00Z", temp = 31, rain = 1, icon = "sunny", night = false),
      entry("2026-12-12T11:00:00Z", temp = 27, rain = 1, icon = "sunny", night = true),
      entry("2026-12-12T14:00:00Z", temp = 23, rain = 2, icon = "sunny", night = true),
      entry("2026-12-12T17:00:00Z", temp = 21, rain = 3, icon = "sunny", night = true),
      entry("2026-12-12T20:00:00Z", temp = 21, rain = 4, icon = "mostly_sunny", night = false),
      entry("2026-12-12T23:00:00Z", temp = 25, rain = 13, icon = "mostly_sunny", night = false),
      entry("2026-12-13T02:00:00Z", temp = 29, rain = 33, icon = "shower", night = false),
    ).inOrder()
    assertThat(hourly.last().time).isEqualTo(Instant.parse("2026-12-13T23:00:00Z"))
  }

  @Test fun `hourly starts from the current hour`() {
    val hourly = forecast(now = Instant.parse("2026-12-12T02:59:59Z")).hourlyForecasts
    assertThat(hourly.first().time).isEqualTo(Instant.parse("2026-12-12T02:00:00Z"))
  }

  @Test fun `hourly drops hours without a temperature or 3-hourly block`() {
    fun hour(time: String, temp: Double?) = OneHourlyForecastResponse.Hour(
      Instant.parse(time), OneHourlyForecastResponse.Atm(OneHourlyForecastResponse.SurfAir(temp))
    )
    val oneHourly = OneHourlyForecastResponse(
      listOf(
        OneHourlyForecastResponse.Day(
          listOf(
            hour("2026-12-12T02:00:00Z", 20.0),
            hour("2026-12-12T03:00:00Z", 20.0),
            hour("2026-12-12T04:00:00Z", 20.0),
            hour("2026-12-12T05:00:00Z", null), // No temperature.
            hour("2026-12-12T06:00:00Z", 20.0),
            hour("2026-12-12T07:00:00Z", 20.0),
            hour("2026-12-12T08:00:00Z", 21.0), // No block.
            hour("2026-12-12T09:00:00Z", 20.0),
            hour("2026-12-12T10:00:00Z", 20.0),
            hour("2026-12-12T11:00:00Z", 22.0),
          )
        )
      )
    )
    val threeHourly = ThreeHourlyForecastResponse(
      listOf(
        ThreeHourlyForecastResponse.Day(
          listOf(
            block("2026-12-12T00:00:00Z", "2026-12-12T06:00:00Z", rain = 10.4, icon = 3),
            block("2026-12-12T09:00:00Z", "2026-12-12T12:00:00Z", rain = null, icon = null),
          )
        )
      )
    )

    val hourly = buildHourlyForecasts(oneHourly, threeHourly, astro, now)
    assertThat(hourly).containsExactly(
      HourlyForecast(Instant.parse("2026-12-12T02:00:00Z"), 20, Rain(10), "mostly_sunny", false),
      HourlyForecast(Instant.parse("2026-12-12T11:00:00Z"), 22, Rain(0), null, true),
    ).inOrder()
  }

  private fun block(start: String, end: String, rain: Double?, icon: Int?) = ThreeHourlyForecastResponse.Block(
    start_time_utc = Instant.parse(start),
    end_time_utc = Instant.parse(end),
    atm = ThreeHourlyForecastResponse.Atm(
      ThreeHourlyForecastResponse.SurfAir(ThreeHourlyForecastResponse.Precip(rain), ApiIconWeather(icon))
    ),
  )
}
