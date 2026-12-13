package codes.chrishorner.socketweather.data

import com.google.common.truth.Truth.assertThat
import com.squareup.moshi.JsonAdapter
import kotlinx.coroutines.runBlocking
import org.junit.Test
import java.time.ZoneId

class JsonParsingTest {

  private val adapter: JsonAdapter<LocationSelection> = DataConfig.moshi.adapter(LocationSelection::class.java)

  @Test fun `FollowMe LocationSelection serialises and deserialises`() {
    val json = adapter.toJson(LocationSelection.FollowMe)
    val deserialised: LocationSelection? = adapter.fromJson(json)
    assert(deserialised is LocationSelection.FollowMe)
    assertThat(deserialised).isEqualTo(LocationSelection.FollowMe)
  }

  @Test fun `Static LocationSelection serialises and deserialises`() {
    val location = Location(
      id = "o2089501965",
      name = "Fakezroy",
      state = "VIC",
      latitude = -37.801038,
      longitude = 144.979261,
      timezone = ZoneId.of("Australia/Melbourne"),
      forecastGridX = 553,
      forecastGridY = 144,
      stationId = "86338",
      localityAac = "VIC_PT042",
    )

    val selectedLocation = LocationSelection.Static(location)
    val json = adapter.toJson(selectedLocation)
    val deserialised: LocationSelection? = adapter.fromJson(json)
    assertThat(deserialised).isEqualTo(selectedLocation)
  }

  @Test fun `None LocationSelection serialises and deserialises`() {
    val json = adapter.toJson(LocationSelection.None)
    val deserialised: LocationSelection? = adapter.fromJson(json)
    assertThat(deserialised).isEqualTo(LocationSelection.None)
  }

  // Saved data from the old `api.weather.bom.gov.au` will fail to decode and the store should fall back to its default.
  private val oldStaticSelection = """
    {
      "type": "Static",
      "location": {
        "id": "Fakezroy-r1r0gnd",
        "geohash": "r1r0gnd",
        "name": "Fakezroy",
        "state": "VIC",
        "latitude": -37.80052185058594,
        "longitude": 144.97901916503906,
        "timezone": "Australia/Melbourne"
      }
    }
  """.trimIndent()

  @Test fun `old Static selection resets to None`() = runBlocking {
    val serializer = MoshiSerializer<LocationSelection>(DataConfig.moshi, LocationSelection.None)
    val result = serializer.readFrom(oldStaticSelection.byteInputStream())
    assertThat(result).isEqualTo(LocationSelection.None)
  }

  @Test fun `old saved selections reset to empty`() = runBlocking {
    val serializer = MoshiSerializer<Set<LocationSelection>>(DataConfig.moshi, emptySet())
    val json = """[{"type":"FollowMe"},$oldStaticSelection]"""
    val result = serializer.readFrom(json.byteInputStream())
    assertThat(result).isEmpty()
  }

  @Test fun `old FollowMe selection still decodes`() = runBlocking {
    val serializer = MoshiSerializer<LocationSelection>(DataConfig.moshi, LocationSelection.None)
    val result = serializer.readFrom("""{"type":"FollowMe"}""".byteInputStream())
    assertThat(result).isEqualTo(LocationSelection.FollowMe)
  }
}
