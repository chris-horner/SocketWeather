package codes.chrishorner.socketweather.test

import codes.chrishorner.socketweather.data.DeviceLocation
import codes.chrishorner.socketweather.data.Location
import java.time.ZoneId

object TestData {
  val deviceLocation1 = DeviceLocation(-37.798336, 144.978468)
  val deviceLocation2 = DeviceLocation(-37.829855, 144.886371)
  val location1 = Location(
    id = "1",
    name = "Fakezroy",
    state = "VIC",
    latitude = deviceLocation1.latitude,
    longitude = deviceLocation1.longitude,
    timezone = ZoneId.of("Australia/Melbourne"),
    forecastGridX = 553,
    forecastGridY = 144,
    stationId = "86338",
    localityAac = "VIC_PT042",
  )
  val location2 = Location(
    id = "2",
    name = "Mockswood",
    state = "VIC",
    latitude = deviceLocation2.latitude,
    longitude = deviceLocation2.longitude,
    timezone = ZoneId.of("Australia/Melbourne"),
    forecastGridX = 551,
    forecastGridY = 143,
    stationId = "87031",
    localityAac = "VIC_PT042",
  )
}
