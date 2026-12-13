package codes.chrishorner.socketweather.data

import com.squareup.moshi.JsonDataException
import java.time.DateTimeException
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

// In December 2026 BOM ended access to the old api.weather.bom.gov.au endpoint.
// This file serves as some mappings from the new types to the old while we work out a better solution.

/**
 * How many entries to show in the hourly graph and widget. Entries are three hours apart, so
 * this covers 48 hours.
 */
const val MAX_HOURLY_FORECASTS = 16
private const val HOURLY_FORECAST_STEP = 3

/**
 * Map a BOM icon code to a descriptor understood by `weatherIconRes()`.
 * BOM changed their API from using a String code to an integer.
 */
fun iconDescriptorFor(iconCode: Int?): String? = when (iconCode) {
  1 -> "sunny"
  2 -> "clear"
  3 -> "mostly_sunny"
  4 -> "cloudy"
  6 -> "hazy"
  8 -> "light_rain"
  9 -> "windy"
  10 -> "fog"
  11 -> "shower"
  12 -> "rain"
  13 -> "dusty"
  14 -> "frost"
  15 -> "snow"
  16 -> "storm"
  17 -> "light_shower"
  18 -> "heavy_shower"
  19 -> "cyclone"
  else -> null
}

/**
 * Build a [Location] from a place returned by place details or coordinate search.
 */
fun Place.toLocation(): Location {
  val hierarchy = location_hierarchy
  return Location(
    id = id.required("place.id"),
    name = name.required("place.name"),
    state = (state ?: hierarchy?.state?.abbrev).required("place.state"),
    latitude = coordinate?.latitude.required("place.coordinate.latitude"),
    longitude = coordinate?.longitude.required("place.coordinate.longitude"),
    timezone = timezone.required("place.timezone").toZoneId(),
    forecastGridX = gridcells?.forecast?.x.required("place.gridcells.forecast.x"),
    forecastGridY = gridcells?.forecast?.y.required("place.gridcells.forecast.y"),
    stationId = (hierarchy?.nearest?.id ?: hierarchy?.nearby?.firstOrNull()?.id)
      .required("place.location_hierarchy.nearest"),
    localityAac = hierarchy?.locality_fcst?.aac.required("place.location_hierarchy.locality_fcst"),
  )
}

fun PlaceResponse.toLocation(): Location = place.required("place").toLocation()

/**
 * Search results, excluding anything that isn't a place (such as weather stations).
 */
fun PlaceSearchResponse.toSearchResults(): List<SearchResult> {
  return candidates.orEmpty()
    .filter { it.type == "place" }
    .mapNotNull { candidate ->
      SearchResult(
        id = candidate.id ?: return@mapNotNull null,
        name = candidate.name ?: return@mapNotNull null,
        postcode = candidate.postcode?.name,
        state = candidate.state ?: return@mapNotNull null,
      )
    }
}

/**
 * Whether [time] falls outside daylight hours according to [astro]. Unknown means day.
 */
fun isNight(astro: AstroResponse, time: Instant): Boolean {
  val day = astro.fcst?.daily.orEmpty().firstOrNull { day ->
    val start = day.date_utc ?: return@firstOrNull false
    start <= time && time < start + Duration.ofDays(1)
  }
  val sunrise = day?.astro?.sunrise_utc ?: return false
  val sunset = day.astro.sunset_utc ?: return false
  return time !in sunrise..<sunset
}

fun buildForecast(
  location: Location,
  observations: ObservationsResponse,
  daily: DailyForecastResponse,
  threeHourly: ThreeHourlyForecastResponse,
  oneHourly: OneHourlyForecastResponse,
  astro: AstroResponse,
  texts: TextsResponse,
  now: Instant,
): Forecast {
  val obsTemp = observations.obs?.temp
  val obsWind = observations.obs?.wind
  val currentTemp = obsTemp?.dry_bulb_1min_cel.required("obs.temp.dry_bulb_1min_cel")

  val dateForecasts = buildDateForecasts(daily, texts, location.timezone, now)
  val todayForecast = dateForecasts.first()

  return Forecast(
    updateTime = now,
    location = location,
    iconDescriptor = todayForecast.icon_descriptor,
    night = isNight(astro, now),
    currentTemp = currentTemp.toFloat(),
    tempFeelsLike = obsTemp?.apparent_1min_cel?.toFloat(),
    humidity = obsTemp?.rel_hum_percent?.roundToInt(),
    wind = obsWind?.speed_10m_mps?.let { mps ->
      Wind(speed_kilometre = mpsToKph(mps), direction = obsWind.dirn_10m_ord)
    },
    highTemp = todayForecast.temp_max ?: obsTemp?.dry_bulb_max_cel?.roundToInt() ?: currentTemp.roundToInt(),
    lowTemp = todayForecast.temp_min ?: obsTemp?.dry_bulb_min_cel?.roundToInt() ?: currentTemp.roundToInt(),
    todayForecast = todayForecast,
    hourlyForecasts = buildHourlyForecasts(oneHourly, threeHourly, astro, now),
    upcomingForecasts = dateForecasts.drop(1),
  )
}

/**
 * Today's forecast followed by upcoming days. Days before today (in [zone]) are dropped.
 *
 * Upcoming days without a max temperature or icon are also dropped. BOM's last day is usually
 * like this, with little more than a min temperature. Today is always kept, since [buildForecast]
 * has fallbacks for its missing values.
 */
fun buildDateForecasts(
  daily: DailyForecastResponse,
  texts: TextsResponse,
  zone: ZoneId,
  now: Instant,
): List<DateForecast> {
  val today = now.atZone(zone).toLocalDate()
  val textsByDate = texts.fcst?.daily.orEmpty()
    .filter { it.date_utc != null }
    .associateBy { it.date_utc }

  val forecasts = daily.fcst?.daily.orEmpty().mapNotNull { day ->
    val date = day.date_utc ?: return@mapNotNull null
    if (date.atZone(zone).toLocalDate() < today) return@mapNotNull null

    val surfAir = day.atm?.surf_air
    val radiation = surfAir?.radiation
    val textWeather = textsByDate[date]?.atm?.surf_air?.weather

    DateForecast(
      date = date,
      temp_min = surfAir?.temp_min_cel?.roundToInt(),
      temp_max = surfAir?.temp_max_cel?.roundToInt(),
      extended_text = textWeather?.locality_text,
      short_text = textWeather?.precis_text,
      icon_descriptor = iconDescriptorFor(surfAir?.weather?.icon_code),
      rain = Rain(chance = surfAir?.precip?.any_probability_percent?.roundToInt() ?: 0),
      uv = Uv(
        max_index = radiation?.uv_clear_sky_max_code?.roundToInt(),
        start_time = radiation?.uv_period_start,
        end_time = radiation?.uv_period_end,
      ),
    )
  }

  if (forecasts.isEmpty()) throw JsonDataException("Daily forecast has no entries for today or later.")
  val upcoming = forecasts.drop(1).filter { it.temp_max != null && it.icon_descriptor != null }
  return listOf(forecasts.first()) + upcoming
}

/**
 * Hourly temperatures joined with 3-hourly rain and icons, three hours apart and starting
 * from the current hour.
 */
fun buildHourlyForecasts(
  oneHourly: OneHourlyForecastResponse,
  threeHourly: ThreeHourlyForecastResponse,
  astro: AstroResponse,
  now: Instant,
): List<HourlyForecast> {
  val currentHour = now.truncatedTo(ChronoUnit.HOURS)
  val blocks = threeHourly.fcst.orEmpty().flatMap { it.blocks.orEmpty() }

  return oneHourly.fcst.orEmpty()
    .flatMap { it.hours.orEmpty() }
    .filter { hour -> hour.time_utc?.let { it >= currentHour } ?: false }
    .filterIndexed { index, _ -> index % HOURLY_FORECAST_STEP == 0 }
    .mapNotNull { hour ->
      val time = hour.time_utc!!
      val temp = hour.atm?.surf_air?.temp_cel ?: return@mapNotNull null
      val block = blocks.firstOrNull { block ->
        val start = block.start_time_utc
        val end = block.end_time_utc
        start != null && end != null && start <= time && time < end
      } ?: return@mapNotNull null
      val blockSurfAir = block.atm?.surf_air

      HourlyForecast(
        time = time,
        temp = temp.roundToInt(),
        rain = Rain(chance = blockSurfAir?.precip?.precip_any_probability_percent?.roundToInt() ?: 0),
        icon_descriptor = iconDescriptorFor(blockSurfAir?.weather?.icon_code),
        is_night = isNight(astro, time),
      )
    }
    .take(MAX_HOURLY_FORECASTS)
}

private fun mpsToKph(mps: Double): Int = (mps * 3.6).roundToInt()

private fun String.toZoneId(): ZoneId = try {
  ZoneId.of(this)
} catch (e: DateTimeException) {
  throw JsonDataException("Invalid timezone '$this'.", e)
}

private fun <T : Any> T?.required(name: String): T = this ?: throw JsonDataException("Missing required field $name.")
