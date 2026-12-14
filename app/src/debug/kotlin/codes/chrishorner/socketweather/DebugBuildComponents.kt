package codes.chrishorner.socketweather

import android.app.Application
import android.os.StrictMode
import android.os.StrictMode.ThreadPolicy
import androidx.annotation.MainThread
import codes.chrishorner.socketweather.data.DataConfig
import codes.chrishorner.socketweather.data.DebugDeviceLocator
import codes.chrishorner.socketweather.data.DebugNetworkComponents
import codes.chrishorner.socketweather.data.DeviceLocation
import codes.chrishorner.socketweather.data.DeviceLocator
import codes.chrishorner.socketweather.data.NetworkComponents
import codes.chrishorner.socketweather.data.Store

object CurrentBuildTypeComponents : BuildTypeComponents by DebugBuildComponents

@MainThread
private object DebugBuildComponents : BuildTypeComponents {

  private var deviceLocator: DebugDeviceLocator? = null

  override fun createDeviceLocator(app: Application, lastKnownLocation: Store<DeviceLocation?>): DeviceLocator {
    deviceLocator?.let { return it }
    return DebugDeviceLocator(app, lastKnownLocation).also { deviceLocator = it }
  }

  private var networkComponents: DebugNetworkComponents? = null

  override fun createNetworkComponents(app: Application): NetworkComponents {
    networkComponents?.let { return it }

    // OkHttp eagerly builds its SSLContext and reports that as a StrictMode slow call.
    return allowMainThreadSlowCalls {
      DebugNetworkComponents(app, DataConfig.API_ENDPOINT, DataConfig.moshi)
    }.also { networkComponents = it }
  }
}

private inline fun <R> allowMainThreadSlowCalls(block: () -> R): R {
  val originalPolicy = StrictMode.getThreadPolicy()
  StrictMode.setThreadPolicy(ThreadPolicy.Builder(originalPolicy).permitCustomSlowCalls().build())
  try {
    return block()
  } finally {
    StrictMode.setThreadPolicy(originalPolicy)
  }
}
