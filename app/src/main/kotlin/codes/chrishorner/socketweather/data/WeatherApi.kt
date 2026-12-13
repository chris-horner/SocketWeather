package codes.chrishorner.socketweather.data

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.Locale

interface WeatherApi {

  @GET("locations/places/autocomplete")
  suspend fun searchForPlace(@Query("name") name: String): PlaceSearchResponse

  @GET("locations/places/details/place/{id}?filter=nearby_type:bom_stn,elevation:500,capability:SENSOR_TEMPERATURE_DB&radius=100000&nearby_limit=10")
  suspend fun placeDetails(@Path("id") id: String): PlaceResponse

  /**
   * Call [searchByDeviceCoordinate] instead.
   */
  @RawCoordinateEndpoint
  @GET("locations/places/search?filter=type:place,nearby_type:bom_stn&radius=100000&website-sort=true")
  suspend fun searchByCoordinate(@Query("coordinate") coordinate: String): PlaceResponse

  @GET("observations/latest/{stationId}/atm/surf_air?include_qc_results=false")
  suspend fun latestObservations(@Path("stationId") stationId: String): ObservationsResponse

  @GET("forecasts/daily/{x}/{y}")
  suspend fun dailyForecast(
    @Path("x") x: Int,
    @Path("y") y: Int,
    @Query("timezone") timezone: String,
  ): DailyForecastResponse

  @GET("forecasts/3hourly/{x}/{y}")
  suspend fun threeHourlyForecast(
    @Path("x") x: Int,
    @Path("y") y: Int,
    @Query("timezone") timezone: String,
  ): ThreeHourlyForecastResponse

  @GET("forecasts/1hourly/{x}/{y}")
  suspend fun oneHourlyForecast(
    @Path("x") x: Int,
    @Path("y") y: Int,
    @Query("timezone") timezone: String,
  ): OneHourlyForecastResponse

  /**
   * Call [astroAt] instead.
   */
  @RawCoordinateEndpoint
  @GET("forecasts/astro/{lon}/{lat}")
  suspend fun astro(@Path("lon") lon: String, @Path("lat") lat: String): AstroResponse

  @GET("forecasts/texts")
  suspend fun texts(@Query("aac") aac: String, @Query("timezone") timezone: String): TextsResponse
}

/**
 * Marks [WeatherApi] endpoints whose coordinate arguments must be formatted a particular way.
 * Call the helpers ([searchByDeviceCoordinate] and [astroAt]) instead.
 */
@RequiresOptIn(
  message = "Use searchByDeviceCoordinate() or astroAt() instead.",
  level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
annotation class RawCoordinateEndpoint

@OptIn(RawCoordinateEndpoint::class)
suspend fun WeatherApi.searchByDeviceCoordinate(latitude: Double, longitude: Double): PlaceResponse {
  return searchByCoordinate("\"$longitude,$latitude\"")
}

/**
 * Sunrise and sunset times at a coordinate. Values are formatted to 3 decimal places.
 */
@OptIn(RawCoordinateEndpoint::class)
suspend fun WeatherApi.astroAt(latitude: Double, longitude: Double): AstroResponse {
  return astro(
    lon = String.format(Locale.US, "%.3f", longitude),
    lat = String.format(Locale.US, "%.3f", latitude),
  )
}
