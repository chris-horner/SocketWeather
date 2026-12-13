package codes.chrishorner.socketweather.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.time.Instant

@JsonClass(generateAdapter = true)
data class ApiCoordinate(
  val latitude: Double?,
  val longitude: Double?,
)

@JsonClass(generateAdapter = true)
data class ApiGridCells(val forecast: GridCell?) {
  @JsonClass(generateAdapter = true)
  data class GridCell(val x: Int?, val y: Int?)
}

@JsonClass(generateAdapter = true)
data class ApiIconWeather(val icon_code: Int?)

@JsonClass(generateAdapter = true)
data class PlaceSearchResponse(val candidates: List<Candidate>?) {

  @JsonClass(generateAdapter = true)
  data class Candidate(
    val id: String?,
    val name: String?,
    val state: String?,
    val postcode: Postcode?,
    val type: String?,
  )

  @JsonClass(generateAdapter = true)
  data class Postcode(val name: String?)
}

@JsonClass(generateAdapter = true)
data class PlaceResponse(val place: Place?)

@JsonClass(generateAdapter = true)
data class Place(
  val id: String?,
  val name: String?,
  /** Present in coordinate search responses, but missing from place details. */
  val state: String?,
  val coordinate: ApiCoordinate?,
  val timezone: String?,
  val gridcells: ApiGridCells?,
  val location_hierarchy: LocationHierarchy?,
) {

  @JsonClass(generateAdapter = true)
  data class LocationHierarchy(
    val nearest: Station?,
    val nearby: List<Station>?,
    val locality_fcst: Area?,
    val state: State?,
  )

  @JsonClass(generateAdapter = true)
  data class Station(val id: String?)

  @JsonClass(generateAdapter = true)
  data class Area(val aac: String?)

  @JsonClass(generateAdapter = true)
  data class State(val abbrev: String?)
}

@JsonClass(generateAdapter = true)
data class ObservationsResponse(val obs: Observations?) {

  @JsonClass(generateAdapter = true)
  data class Observations(val temp: Temp?, val wind: Wind?)

  @JsonClass(generateAdapter = true)
  data class Temp(
    val dry_bulb_1min_cel: Double?,
    val apparent_1min_cel: Double?,
    val rel_hum_percent: Double?,
    val dry_bulb_min_cel: Double?,
    val dry_bulb_max_cel: Double?,
  )

  @JsonClass(generateAdapter = true)
  data class Wind(
    val speed_10m_mps: Double?,
    val dirn_10m_ord: String?,
  )
}

@JsonClass(generateAdapter = true)
data class DailyForecastResponse(val fcst: Fcst?) {

  @JsonClass(generateAdapter = true)
  data class Fcst(val daily: List<Day>?)

  @JsonClass(generateAdapter = true)
  data class Day(val date_utc: Instant?, val atm: Atm?)

  @JsonClass(generateAdapter = true)
  data class Atm(val surf_air: SurfAir?)

  @JsonClass(generateAdapter = true)
  data class SurfAir(
    val temp_max_cel: Double?,
    val temp_min_cel: Double?,
    val precip: Precip?,
    val weather: ApiIconWeather?,
    val radiation: Radiation?,
  )

  @JsonClass(generateAdapter = true)
  data class Precip(val any_probability_percent: Double?)

  @JsonClass(generateAdapter = true)
  data class Radiation(
    val uv_clear_sky_max_code: Double?,
    val uv_period_start: Instant?,
    val uv_period_end: Instant?,
  )
}

@JsonClass(generateAdapter = true)
data class ThreeHourlyForecastResponse(val fcst: List<Day>?) {

  @JsonClass(generateAdapter = true)
  data class Day(@Json(name = "3hourly") val blocks: List<Block>?)

  @JsonClass(generateAdapter = true)
  data class Block(
    val start_time_utc: Instant?,
    val end_time_utc: Instant?,
    val atm: Atm?,
  )

  @JsonClass(generateAdapter = true)
  data class Atm(val surf_air: SurfAir?)

  @JsonClass(generateAdapter = true)
  data class SurfAir(val precip: Precip?, val weather: ApiIconWeather?)

  @JsonClass(generateAdapter = true)
  data class Precip(val precip_any_probability_percent: Double?)
}

@JsonClass(generateAdapter = true)
data class OneHourlyForecastResponse(val fcst: List<Day>?) {

  @JsonClass(generateAdapter = true)
  data class Day(@Json(name = "1hourly") val hours: List<Hour>?)

  @JsonClass(generateAdapter = true)
  data class Hour(val time_utc: Instant?, val atm: Atm?)

  @JsonClass(generateAdapter = true)
  data class Atm(val surf_air: SurfAir?)

  @JsonClass(generateAdapter = true)
  data class SurfAir(val temp_cel: Double?)
}

@JsonClass(generateAdapter = true)
data class AstroResponse(val fcst: Fcst?) {

  @JsonClass(generateAdapter = true)
  data class Fcst(val daily: List<Day>?)

  @JsonClass(generateAdapter = true)
  data class Day(val date_utc: Instant?, val astro: Astro?)

  @JsonClass(generateAdapter = true)
  data class Astro(val sunrise_utc: Instant?, val sunset_utc: Instant?)
}

@JsonClass(generateAdapter = true)
data class TextsResponse(val fcst: Fcst?) {

  @JsonClass(generateAdapter = true)
  data class Fcst(val daily: List<Day>?)

  @JsonClass(generateAdapter = true)
  data class Day(val date_utc: Instant?, val atm: Atm?)

  @JsonClass(generateAdapter = true)
  data class Atm(val surf_air: SurfAir?)

  @JsonClass(generateAdapter = true)
  data class SurfAir(val weather: Weather?)

  @JsonClass(generateAdapter = true)
  data class Weather(val locality_text: String?, val precis_text: String?)
}
