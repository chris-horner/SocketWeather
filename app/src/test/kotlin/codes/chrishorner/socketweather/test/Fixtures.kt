package codes.chrishorner.socketweather.test

import codes.chrishorner.socketweather.data.DataConfig
import com.squareup.moshi.adapter
import okio.buffer
import okio.source

/**
 * Real BOM API responses saved in `src/test/resources/bom/`.
 */
object Fixtures {
  inline fun <reified T> parse(name: String): T {
    val stream = Fixtures::class.java.classLoader!!.getResourceAsStream("bom/$name")
      ?: error("Missing fixture bom/$name")

    return DataConfig.moshi.adapter<T>().fromJson(stream.source().buffer())
      ?: error("Fixture bom/$name decoded to null")
  }
}
