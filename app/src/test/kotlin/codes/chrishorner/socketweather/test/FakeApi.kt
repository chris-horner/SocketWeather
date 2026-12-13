package codes.chrishorner.socketweather.test

import app.cash.turbine.Turbine
import codes.chrishorner.socketweather.data.ApiCoordinate
import codes.chrishorner.socketweather.data.ApiGridCells
import codes.chrishorner.socketweather.data.ApiIconWeather
import codes.chrishorner.socketweather.data.AstroResponse
import codes.chrishorner.socketweather.data.PlaceSearchResponse
import codes.chrishorner.socketweather.data.DailyForecastResponse
import codes.chrishorner.socketweather.data.Location
import codes.chrishorner.socketweather.data.ObservationsResponse
import codes.chrishorner.socketweather.data.OneHourlyForecastResponse
import codes.chrishorner.socketweather.data.Place
import codes.chrishorner.socketweather.data.PlaceResponse
import codes.chrishorner.socketweather.data.RawCoordinateEndpoint
import codes.chrishorner.socketweather.data.TextsResponse
import codes.chrishorner.socketweather.data.ThreeHourlyForecastResponse
import codes.chrishorner.socketweather.data.WeatherApi
import codes.chrishorner.socketweather.test.FakeApi.ResponseMode.DATA_ERROR
import codes.chrishorner.socketweather.test.FakeApi.ResponseMode.NETWORK_ERROR
import codes.chrishorner.socketweather.test.FakeApi.ResponseMode.SUCCESS
import codes.chrishorner.socketweather.test.FakeApi.ResponseMode.WAIT
import com.squareup.moshi.JsonDataException
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class FakeApi(private val clock: Clock) : WeatherApi {

  enum class ResponseMode { SUCCESS, NETWORK_ERROR, DATA_ERROR, WAIT }

  var responseMode: ResponseMode = SUCCESS
  private val nextResponseMode = Turbine<ResponseMode>()
  private val locations = listOf(TestData.location1, TestData.location2)

  fun continueWith(mode: ResponseMode) {
    responseMode = mode
    nextResponseMode.add(mode)
  }

  override suspend fun searchForPlace(name: String): PlaceSearchResponse {
    handleResponseMode()

    val places = locations.map {
      PlaceSearchResponse.Candidate(
        id = it.id,
        name = it.name,
        state = it.state,
        postcode = PlaceSearchResponse.Postcode("3000"),
        type = "place",
      )
    }
    // A weather station whose name also matches. It should be filtered out.
    val station = PlaceSearchResponse.Candidate(
      id = TestData.location1.stationId,
      name = "${TestData.location1.name} Station",
      state = "VIC",
      postcode = null,
      type = "bom_stn",
    )
    return PlaceSearchResponse(candidates = (places + station).filter { it.name!!.contains(name) })
  }

  override suspend fun placeDetails(id: String): PlaceResponse {
    handleResponseMode()
    val location = locations.firstOrNull { it.id == id } ?: throw IllegalArgumentException("Unknown id $id")
    // Like the real API, place details don't include `place.state`.
    return PlaceResponse(location.toPlace(includeState = false))
  }

  @OptIn(RawCoordinateEndpoint::class)
  override suspend fun searchByCoordinate(coordinate: String): PlaceResponse {
    handleResponseMode()
    require(coordinate.startsWith('"') && coordinate.endsWith('"')) { "Coordinate must be quoted: $coordinate" }
    val (lon, lat) = coordinate.trim('"').split(',').map { it.toDouble() }
    val location = locations.single { it.latitude == lat && it.longitude == lon }
    return PlaceResponse(location.toPlace(includeState = true))
  }

  override suspend fun latestObservations(stationId: String): ObservationsResponse {
    handleResponseMode()
    return ObservationsResponse(
      obs = ObservationsResponse.Observations(
        temp = ObservationsResponse.Temp(
          dry_bulb_1min_cel = 21.0,
          apparent_1min_cel = 20.0,
          rel_hum_percent = 98.0,
          dry_bulb_min_cel = 14.0,
          dry_bulb_max_cel = 22.0,
        ),
        wind = ObservationsResponse.Wind(speed_10m_mps = 0.0, dirn_10m_ord = "N"),
      )
    )
  }

  override suspend fun dailyForecast(x: Int, y: Int, timezone: String): DailyForecastResponse {
    handleResponseMode()
    val zone = ZoneId.of(timezone)
    val temps = listOf(18.0 to 20.0, 14.0 to 27.0, 15.0 to 28.0, 15.0 to 23.0, 13.0 to 26.0, 14.0 to 37.0, 24.0 to 40.0, 25.0 to 41.0)
    return DailyForecastResponse(
      fcst = DailyForecastResponse.Fcst(
        daily = temps.mapIndexed { index, (min, max) ->
          DailyForecastResponse.Day(
            date_utc = localMidnight(zone, index),
            atm = DailyForecastResponse.Atm(
              DailyForecastResponse.SurfAir(
                temp_max_cel = max,
                temp_min_cel = min,
                precip = DailyForecastResponse.Precip(if (index == 0) 80.0 else 5.0),
                weather = ApiIconWeather(if (index == 0) 11 else 6),
                radiation = DailyForecastResponse.Radiation(
                  uv_clear_sky_max_code = 13.0,
                  uv_period_start = localTime(zone, index, LocalTime.of(8, 50)),
                  uv_period_end = localTime(zone, index, LocalTime.of(17, 40)),
                ),
              )
            ),
          )
        }
      )
    )
  }

  override suspend fun threeHourlyForecast(x: Int, y: Int, timezone: String): ThreeHourlyForecastResponse {
    handleResponseMode()
    val start = Instant.now(clock).truncatedTo(ChronoUnit.HOURS)
    val blocks = (0 until 20).map { index ->
      val blockStart = start.plus(Duration.ofHours(index * 3L))
      ThreeHourlyForecastResponse.Block(
        start_time_utc = blockStart,
        end_time_utc = blockStart.plus(Duration.ofHours(3)),
        atm = ThreeHourlyForecastResponse.Atm(
          ThreeHourlyForecastResponse.SurfAir(
            precip = ThreeHourlyForecastResponse.Precip(0.0),
            weather = ApiIconWeather(3),
          )
        ),
      )
    }
    return ThreeHourlyForecastResponse(fcst = listOf(ThreeHourlyForecastResponse.Day(blocks)))
  }

  override suspend fun oneHourlyForecast(x: Int, y: Int, timezone: String): OneHourlyForecastResponse {
    handleResponseMode()
    val start = Instant.now(clock).truncatedTo(ChronoUnit.HOURS)
    val hours = (0 until 60).map { index ->
      OneHourlyForecastResponse.Hour(
        time_utc = start.plus(Duration.ofHours(index.toLong())),
        atm = OneHourlyForecastResponse.Atm(OneHourlyForecastResponse.SurfAir(temp_cel = 15.0 + index % 12)),
      )
    }
    return OneHourlyForecastResponse(fcst = listOf(OneHourlyForecastResponse.Day(hours)))
  }

  @OptIn(RawCoordinateEndpoint::class)
  override suspend fun astro(lon: String, lat: String): AstroResponse {
    handleResponseMode()
    val zone = ZoneId.of("Australia/Melbourne")
    return AstroResponse(
      fcst = AstroResponse.Fcst(
        daily = (0 until 8).map { index ->
          AstroResponse.Day(
            date_utc = localMidnight(zone, index),
            astro = AstroResponse.Astro(
              sunrise_utc = localTime(zone, index, LocalTime.of(6, 0)),
              sunset_utc = localTime(zone, index, LocalTime.of(20, 30)),
            ),
          )
        }
      )
    )
  }

  override suspend fun texts(aac: String, timezone: String): TextsResponse {
    handleResponseMode()
    val zone = ZoneId.of(timezone)
    return TextsResponse(
      fcst = TextsResponse.Fcst(
        daily = (0 until 7).map { index ->
          TextsResponse.Day(
            date_utc = localMidnight(zone, index),
            atm = TextsResponse.Atm(
              TextsResponse.SurfAir(
                TextsResponse.Weather(
                  locality_text = if (index == 0) "Partly cloudy. Afternoon showers." else "Hazy.",
                  precis_text = if (index == 0) "Showers." else "Hazy.",
                )
              )
            ),
          )
        }
      )
    )
  }

  private fun localMidnight(zone: ZoneId, plusDays: Int): Instant {
    return LocalDate.now(clock.withZone(zone)).plusDays(plusDays.toLong()).atStartOfDay(zone).toInstant()
  }

  private fun localTime(zone: ZoneId, plusDays: Int, time: LocalTime): Instant {
    return LocalDate.now(clock.withZone(zone)).plusDays(plusDays.toLong()).atTime(time).atZone(zone).toInstant()
  }

  private fun Location.toPlace(includeState: Boolean) = Place(
    id = id,
    name = name,
    state = if (includeState) state else null,
    coordinate = ApiCoordinate(latitude = latitude, longitude = longitude),
    timezone = timezone.id,
    gridcells = ApiGridCells(ApiGridCells.GridCell(x = forecastGridX, y = forecastGridY)),
    location_hierarchy = Place.LocationHierarchy(
      nearest = Place.Station(stationId),
      nearby = emptyList(),
      locality_fcst = Place.Area(localityAac),
      state = Place.State(state),
    ),
  )

  private suspend fun handleResponseMode(mode: ResponseMode = responseMode) {
    when (mode) {
      SUCCESS -> Unit
      NETWORK_ERROR -> throw IOException("FakeApi failure.")
      DATA_ERROR -> throw JsonDataException("FakeApi failure.")
      WAIT -> handleResponseMode(nextResponseMode.awaitItem())
    }
  }
}
