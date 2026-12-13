package codes.chrishorner.socketweather.data

import codes.chrishorner.socketweather.data.ApiGridCells.GridCell
import retrofit2.mock.BehaviorDelegate
import retrofit2.mock.MockRetrofit
import retrofit2.mock.create
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.sin

/**
 * Offline stand-in for [WeatherApi]. Values are based on real responses for Fitzroy, VIC, and
 * all times are generated relative to now.
 */
class MockWeatherApi(mockRetrofit: MockRetrofit) : WeatherApi {

  private val delegate: BehaviorDelegate<WeatherApi> = mockRetrofit.create()

  override suspend fun searchForPlace(name: String): PlaceSearchResponse {
    return delegate.returningResponse(placeSearchResponse).searchForPlace(name)
  }

  override suspend fun placeDetails(id: String): PlaceResponse {
    return delegate.returningResponse(PlaceResponse(place(includeState = false))).placeDetails(id)
  }

  @OptIn(RawCoordinateEndpoint::class)
  override suspend fun searchByCoordinate(coordinate: String): PlaceResponse {
    return delegate.returningResponse(PlaceResponse(place(includeState = true))).searchByCoordinate(coordinate)
  }

  override suspend fun latestObservations(stationId: String): ObservationsResponse {
    return delegate.returningResponse(observations).latestObservations(stationId)
  }

  override suspend fun dailyForecast(x: Int, y: Int, timezone: String): DailyForecastResponse {
    return delegate.returningResponse(generateDaily(ZoneId.of(timezone))).dailyForecast(x, y, timezone)
  }

  override suspend fun threeHourlyForecast(x: Int, y: Int, timezone: String): ThreeHourlyForecastResponse {
    return delegate.returningResponse(generateThreeHourly(ZoneId.of(timezone))).threeHourlyForecast(x, y, timezone)
  }

  override suspend fun oneHourlyForecast(x: Int, y: Int, timezone: String): OneHourlyForecastResponse {
    return delegate.returningResponse(generateOneHourly(ZoneId.of(timezone))).oneHourlyForecast(x, y, timezone)
  }

  @OptIn(RawCoordinateEndpoint::class)
  override suspend fun astro(lon: String, lat: String): AstroResponse {
    return delegate.returningResponse(generateAstro(zone)).astro(lon, lat)
  }

  override suspend fun texts(aac: String, timezone: String): TextsResponse {
    return delegate.returningResponse(generateTexts(ZoneId.of(timezone))).texts(aac, timezone)
  }

  private companion object MockData {

    val zone: ZoneId = ZoneId.of("Australia/Melbourne")

    val placeSearchResponse = PlaceSearchResponse(
      candidates = listOf(
        PlaceSearchResponse.Candidate(
          id = "o2089501965",
          name = "Fakezroy",
          state = "VIC",
          postcode = PlaceSearchResponse.Postcode("3065"),
          type = "place",
        ),
        PlaceSearchResponse.Candidate(
          id = "3093",
          name = "Fakezroy Crossing",
          state = "WA",
          postcode = null,
          type = "bom_stn",
        ),
        PlaceSearchResponse.Candidate(
          id = "o250736012",
          name = "Fakezroy",
          state = "SA",
          postcode = PlaceSearchResponse.Postcode("5082"),
          type = "place",
        ),
      )
    )

    fun place(includeState: Boolean) = Place(
      id = "o2089501965",
      name = "Fakezroy",
      state = if (includeState) "VIC" else null,
      coordinate = ApiCoordinate(latitude = -37.801038, longitude = 144.979261),
      timezone = zone.id,
      gridcells = ApiGridCells(GridCell(x = 553, y = 144)),
      location_hierarchy = Place.LocationHierarchy(
        nearest = Place.Station("86338"),
        nearby = listOf(Place.Station("86038"), Place.Station("86068")),
        locality_fcst = Place.Area("VIC_PT042"),
        state = Place.State("VIC"),
      ),
    )

    val observations = ObservationsResponse(
      obs = ObservationsResponse.Observations(
        temp = ObservationsResponse.Temp(
          dry_bulb_1min_cel = 17.0,
          apparent_1min_cel = 15.8,
          rel_hum_percent = 98.0,
          dry_bulb_min_cel = 12.4,
          dry_bulb_max_cel = 19.2,
        ),
        wind = ObservationsResponse.Wind(speed_10m_mps = 0.833, dirn_10m_ord = "NW"),
      )
    )

    private class MockDay(
      val max: Double?,
      val min: Double?,
      val rainChance: Double?,
      val iconCode: Int?,
      val uv: Double?,
      val shortText: String?,
      val longText: String?,
    )

    private val days = listOf(
      MockDay(
        max = 22.4, min = 13.6, rainChance = 4.0, iconCode = 6, uv = 12.99379,
        shortText = "Hazy.",
        longText = "Partly cloudy. Areas of haze. Winds southerly 20 to 30 km/h decreasing to 15 to 20 km/h in the evening.",
      ),
      MockDay(
        max = 27.1, min = 14.2, rainChance = 2.0, iconCode = 6, uv = 13.57312,
        shortText = "Hazy.",
        longText = "Mostly sunny. The chance of fog about the outer southeast suburbs in the early morning. Areas of haze. Winds southerly 15 to 20 km/h increasing to 25 km/h before turning east to southeasterly 15 to 20 km/h during the day.",
      ),
      MockDay(
        max = 28.3, min = 15.0, rainChance = 8.0, iconCode = 3, uv = 13.18252,
        shortText = "Partly cloudy.",
        longText = "Mostly sunny. The chance of fog in the early morning, mainly over the western suburbs. Light winds becoming southerly 20 to 30 km/h in the early afternoon.",
      ),
      MockDay(
        max = 23.2, min = 15.4, rainChance = 12.0, iconCode = 4, uv = 12.8864,
        shortText = "Cloudy.",
        longText = "Cloudy. Winds southerly 15 to 25 km/h.",
      ),
      MockDay(
        max = 26.0, min = 13.1, rainChance = 3.0, iconCode = 1, uv = null,
        shortText = "Sunny.",
        longText = "Sunny. Winds southerly 15 to 20 km/h becoming light during the evening.",
      ),
      MockDay(
        max = 37.2, min = 14.4, rainChance = 17.0, iconCode = 3, uv = null,
        shortText = "Hot. Mostly sunny.",
        longText = "Hot and mostly sunny. Light winds becoming north to northwesterly 15 to 20 km/h during the morning.",
      ),
      MockDay(
        max = 39.6, min = 24.3, rainChance = 62.0, iconCode = 16, uv = null,
        shortText = "Hot. Possible storm.",
        longText = "Very hot. Partly cloudy. Medium (60%) chance of showers, most likely later in the day. The chance of a thunderstorm. Winds northerly 25 to 40 km/h shifting cooler southwesterly 20 to 30 km/h later in the day.",
      ),
      // Like the real API, the last day is sparse and has no text forecast. The app drops it.
      MockDay(
        max = null, min = 18.7, rainChance = null, iconCode = null, uv = null,
        shortText = null,
        longText = null,
      ),
    )

    /** Icon codes and rain chances cycled through by the 3-hourly forecast. */
    private val threeHourlyPattern = listOf(
      1 to 1.0, 3 to 4.0, 3 to 13.0, 11 to 33.0, 17 to 52.0, 8 to 38.0, 3 to 11.0, 2 to 3.0,
      2 to 1.0, 1 to 0.0, 4 to 7.0, 12 to 71.0, 18 to 84.0, 11 to 45.0, 6 to 6.0, 2 to 2.0,
    )

    private fun localMidnight(zone: ZoneId, plusDays: Long): Instant {
      return LocalDate.now(zone).plusDays(plusDays).atStartOfDay(zone).toInstant()
    }

    private fun localTime(zone: ZoneId, plusDays: Long, time: LocalTime): Instant {
      return LocalDate.now(zone).plusDays(plusDays).atTime(time).atZone(zone).toInstant()
    }

    fun generateDaily(zone: ZoneId) = DailyForecastResponse(
      fcst = DailyForecastResponse.Fcst(
        daily = days.mapIndexed { index, day ->
          val dayIndex = index.toLong()
          DailyForecastResponse.Day(
            date_utc = localMidnight(zone, dayIndex),
            atm = DailyForecastResponse.Atm(
              DailyForecastResponse.SurfAir(
                temp_max_cel = day.max,
                temp_min_cel = day.min,
                precip = DailyForecastResponse.Precip(day.rainChance),
                weather = ApiIconWeather(day.iconCode),
                radiation = DailyForecastResponse.Radiation(
                  uv_clear_sky_max_code = day.uv,
                  uv_period_start = day.uv?.let { localTime(zone, dayIndex, LocalTime.of(8, 50)) },
                  uv_period_end = day.uv?.let { localTime(zone, dayIndex, LocalTime.of(17, 40)) },
                ),
              )
            ),
          )
        }
      )
    )

    fun generateTexts(zone: ZoneId) = TextsResponse(
      fcst = TextsResponse.Fcst(
        daily = days.mapIndexedNotNull { index, day ->
          if (day.shortText == null && day.longText == null) return@mapIndexedNotNull null
          TextsResponse.Day(
            date_utc = localMidnight(zone, index.toLong()),
            atm = TextsResponse.Atm(
              TextsResponse.SurfAir(TextsResponse.Weather(locality_text = day.longText, precis_text = day.shortText))
            ),
          )
        }
      )
    )

    fun generateAstro(zone: ZoneId) = AstroResponse(
      fcst = AstroResponse.Fcst(
        daily = days.indices.map { index ->
          val dayIndex = index.toLong()
          AstroResponse.Day(
            date_utc = localMidnight(zone, dayIndex),
            astro = AstroResponse.Astro(
              sunrise_utc = localTime(zone, dayIndex, LocalTime.of(6, 0)),
              sunset_utc = localTime(zone, dayIndex, LocalTime.of(20, 30)),
            ),
          )
        }
      )
    )

    fun generateOneHourly(zone: ZoneId): OneHourlyForecastResponse {
      val start = Instant.now().truncatedTo(ChronoUnit.HOURS).minus(Duration.ofHours(1))
      val hours = (0 until 168).map { index ->
        val time = start.plus(Duration.ofHours(index.toLong()))
        val localHour = time.atZone(zone).hour
        // Coolest around 3am, warmest around 3pm.
        val temp = 19.5 + 6.5 * sin(2 * PI * (localHour - 9) / 24)
        OneHourlyForecastResponse.Hour(
          time_utc = time,
          atm = OneHourlyForecastResponse.Atm(OneHourlyForecastResponse.SurfAir(temp_cel = temp)),
        )
      }
      return OneHourlyForecastResponse(
        fcst = hours
          .groupBy { it.time_utc!!.atZone(zone).toLocalDate() }
          .values
          .map { OneHourlyForecastResponse.Day(it) }
      )
    }

    fun generateThreeHourly(zone: ZoneId): ThreeHourlyForecastResponse {
      val now = Instant.now()
      val startOfUtcDay = now.truncatedTo(ChronoUnit.DAYS)
      val hoursIntoDay = Duration.between(startOfUtcDay, now).toHours()
      val start = startOfUtcDay.plus(Duration.ofHours(hoursIntoDay - hoursIntoDay % 3))

      val blocks = (0 until 57).map { index ->
        val blockStart = start.plus(Duration.ofHours(index * 3L))
        val (iconCode, rainChance) = threeHourlyPattern[index % threeHourlyPattern.size]
        ThreeHourlyForecastResponse.Block(
          start_time_utc = blockStart,
          end_time_utc = blockStart.plus(Duration.ofHours(3)),
          atm = ThreeHourlyForecastResponse.Atm(
            ThreeHourlyForecastResponse.SurfAir(
              precip = ThreeHourlyForecastResponse.Precip(rainChance),
              weather = ApiIconWeather(iconCode),
            )
          ),
        )
      }
      return ThreeHourlyForecastResponse(
        fcst = blocks
          .groupBy { it.start_time_utc!!.atZone(zone).toLocalDate() }
          .values
          .map { ThreeHourlyForecastResponse.Day(it) }
      )
    }
  }
}
