package codes.chrishorner.socketweather.data

import com.squareup.moshi.JsonClass
import dev.zacsweers.moshix.sealed.annotations.TypeLabel
import java.time.Instant
import java.time.ZoneId

@JsonClass(generateAdapter = true, generator = "sealed:type")
sealed class LocationSelection {
  @TypeLabel("FollowMe")
  object FollowMe : LocationSelection()
  @TypeLabel("Static")
  @JsonClass(generateAdapter = true)
  data class Static(val location: Location) : LocationSelection()
  @TypeLabel("None")
  object None : LocationSelection()
}

@JsonClass(generateAdapter = true)
data class Location(
  /** BOM place ID, e.g. "o246581746". */
  val id: String,
  val name: String,
  val state: String,
  val latitude: Double,
  val longitude: Double,
  val timezone: ZoneId,
  val forecastGridX: Int,
  val forecastGridY: Int,
  /** Observation station ID, e.g. "86338". */
  val stationId: String,
  /** Area code used for text forecasts, e.g. "VIC_PT042". */
  val localityAac: String,
)

data class SearchResult(
  val id: String,
  val name: String,
  val postcode: String?,
  val state: String,
)

@JsonClass(generateAdapter = true)
data class Wind(val speed_kilometre: Int, val direction: String?)

@JsonClass(generateAdapter = true)
data class Rain(val chance: Int)

@JsonClass(generateAdapter = true)
data class Uv(val max_index: Int?, val start_time: Instant?, val end_time: Instant?)

@JsonClass(generateAdapter = true)
data class DateForecast(
  val date: Instant,
  val temp_min: Int?,
  val temp_max: Int?,
  val extended_text: String?,
  val short_text: String?,
  val icon_descriptor: String?,
  val rain: Rain,
  val uv: Uv,
)

@JsonClass(generateAdapter = true)
data class HourlyForecast(
  val time: Instant,
  val temp: Int,
  val rain: Rain,
  val icon_descriptor: String?,
  val is_night: Boolean,
)

@JsonClass(generateAdapter = true)
data class Forecast(
  val updateTime: Instant,
  val location: Location,
  val iconDescriptor: String?,
  val night: Boolean,
  val currentTemp: Float,
  val tempFeelsLike: Float?,
  val humidity: Int?,
  val wind: Wind?,
  val highTemp: Int,
  val lowTemp: Int,
  val todayForecast: DateForecast,
  val hourlyForecasts: List<HourlyForecast>,
  val upcomingForecasts: List<DateForecast>
)

@JsonClass(generateAdapter = true)
data class DeviceLocation(val latitude: Double, val longitude: Double)

enum class ForecastError {
  /**
   * Nothing went wrong determining the location or making a request to the API, but it
   * responded with something malformed.
   */
  DATA,
  /**
   * This means a communication error occurred between the app and API.
   */
  NETWORK,
  /**
   * Something went wrong resolving the location for the forecast.
   */
  LOCATION,
  /**
   * Tried to load a forecast using a location that's outside of Australia.
   */
  NOT_AUSTRALIA,
}

@JsonClass(generateAdapter = true)
data class RainTimestamp(val timestamp: String, val label: String)

@JsonClass(generateAdapter = true)
data class Settings(
  val useDynamicColors: Boolean = false,
)
