package codes.chrishorner.socketweather.data

import codes.chrishorner.socketweather.test.Fixtures
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant

class BomJsonParsingTest {

  @Test fun `autocomplete decodes`() {
    val response = Fixtures.parse<PlaceSearchResponse>("autocomplete_fitzroy.json")
    val candidates = response.candidates!!
    assertThat(candidates).hasSize(7)
    assertThat(candidates[0]).isEqualTo(
      PlaceSearchResponse.Candidate(
        id = "o2089501965",
        name = "Fitzroy",
        state = "VIC",
        postcode = PlaceSearchResponse.Postcode("3065"),
        type = "place",
      )
    )
    // Weather stations have no postcode.
    assertThat(candidates[2].type).isEqualTo("bom_stn")
    assertThat(candidates[2].postcode).isNull()
  }

  @Test fun `place details decodes`() {
    val place = Fixtures.parse<PlaceResponse>("place_details.json").place!!
    assertThat(place.id).isEqualTo("o246581746")
    assertThat(place.name).isEqualTo("Fitzroy North")
    assertThat(place.state).isNull()
    assertThat(place.coordinate).isEqualTo(ApiCoordinate(latitude = -37.783332, longitude = 144.983707))
    assertThat(place.timezone).isEqualTo("Australia/Melbourne")
    assertThat(place.gridcells?.forecast).isEqualTo(ApiGridCells.GridCell(553, 144))
    val hierarchy = place.location_hierarchy!!
    assertThat(hierarchy.nearest?.id).isEqualTo("86338")
    assertThat(hierarchy.nearby).hasSize(10)
    assertThat(hierarchy.locality_fcst?.aac).isEqualTo("VIC_PT042")
    assertThat(hierarchy.state?.abbrev).isEqualTo("VIC")
  }

  @Test fun `coordinate search decodes`() {
    val place = Fixtures.parse<PlaceResponse>("search_coordinate.json").place!!
    assertThat(place.id).isEqualTo("o246581746")
    assertThat(place.state).isEqualTo("VIC")
    assertThat(place.gridcells?.forecast).isEqualTo(ApiGridCells.GridCell(553, 144))
    assertThat(place.location_hierarchy?.nearest?.id).isEqualTo("86338")
  }

  @Test fun `observations decode`() {
    val obs = Fixtures.parse<ObservationsResponse>("observations_latest.json").obs!!
    assertThat(obs.temp).isEqualTo(
      ObservationsResponse.Temp(
        dry_bulb_1min_cel = 26.5,
        apparent_1min_cel = 26.39,
        rel_hum_percent = 53.0,
        dry_bulb_min_cel = 13.7,
        dry_bulb_max_cel = 28.9,
      )
    )
    assertThat(obs.wind).isEqualTo(ObservationsResponse.Wind(speed_10m_mps = 2.881, dirn_10m_ord = "SSW"))
  }

  @Test fun `daily forecast decodes`() {
    val days = Fixtures.parse<DailyForecastResponse>("forecast_daily.json").fcst!!.daily!!
    assertThat(days).hasSize(8)
    val today = days[0]
    assertThat(today.date_utc).isEqualTo(Instant.parse("2026-12-11T13:00:00Z"))
    val surfAir = today.atm!!.surf_air!!
    assertThat(surfAir.temp_max_cel).isWithin(0.0001).of(32.6)
    assertThat(surfAir.temp_min_cel).isWithin(0.0001).of(14.2)
    assertThat(surfAir.precip?.any_probability_percent).isEqualTo(4.0)
    assertThat(surfAir.weather?.icon_code).isEqualTo(1)
    assertThat(surfAir.radiation).isEqualTo(
      DailyForecastResponse.Radiation(
        uv_clear_sky_max_code = 12.99379,
        uv_period_start = Instant.parse("2026-12-11T21:50:00Z"),
        uv_period_end = Instant.parse("2026-12-12T06:40:00Z"),
      )
    )
    // The last day is sparse.
    val lastDay = days[7].atm!!.surf_air!!
    assertThat(lastDay.temp_max_cel).isNull()
    assertThat(lastDay.weather?.icon_code).isNull()
  }

  @Test fun `3-hourly forecast decodes`() {
    val days = Fixtures.parse<ThreeHourlyForecastResponse>("forecast_3hourly.json").fcst!!
    assertThat(days).hasSize(8)
    val first = days[0].blocks!!.first()
    assertThat(first.start_time_utc).isEqualTo(Instant.parse("2026-12-12T00:00:00Z"))
    assertThat(first.end_time_utc).isEqualTo(Instant.parse("2026-12-12T03:00:00Z"))
    assertThat(first.atm?.surf_air?.precip?.precip_any_probability_percent).isEqualTo(1.0)
    assertThat(first.atm?.surf_air?.weather?.icon_code).isEqualTo(1)
  }

  @Test fun `1-hourly forecast decodes`() {
    val days = Fixtures.parse<OneHourlyForecastResponse>("forecast_1hourly.json").fcst!!
    assertThat(days.sumOf { it.hours!!.size }).isEqualTo(168)
    val first = days[0].hours!!.first()
    assertThat(first.time_utc).isEqualTo(Instant.parse("2026-12-12T01:00:00Z"))
    assertThat(first.atm?.surf_air?.temp_cel).isEqualTo(26.0)
  }

  @Test fun `astro decodes`() {
    val days = Fixtures.parse<AstroResponse>("forecast_astro.json").fcst!!.daily!!
    assertThat(days).hasSize(8)
    assertThat(days[0]).isEqualTo(
      AstroResponse.Day(
        date_utc = Instant.parse("2026-12-11T13:00:00Z"),
        astro = AstroResponse.Astro(
          sunrise_utc = Instant.parse("2026-12-11T18:51:38Z"),
          sunset_utc = Instant.parse("2026-12-12T09:35:59Z"),
        ),
      )
    )
  }

  @Test fun `texts decode`() {
    val days = Fixtures.parse<TextsResponse>("forecast_texts.json").fcst!!.daily!!
    assertThat(days).hasSize(7)
    assertThat(days[0].date_utc).isEqualTo(Instant.parse("2026-12-11T13:00:00Z"))
    val weather = days[0].atm!!.surf_air!!.weather!!
    assertThat(weather.precis_text).isEqualTo("Sunny.")
    assertThat(weather.locality_text).startsWith("Sunny. Winds easterly 15 to 20 km/h")
  }

  @Test fun `null lists decode as null`() {
    val response = DataConfig.moshi.adapter(PlaceSearchResponse::class.java).fromJson("""{"candidates":null}""")
    assertThat(response).isEqualTo(PlaceSearchResponse(candidates = null))
  }
}
