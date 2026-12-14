package codes.chrishorner.socketweather

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import codes.chrishorner.socketweather.debug.ComposeDebugDrawer
import codes.chrishorner.socketweather.styles.SocketWeatherTheme

@Composable
fun RootContainer(content: @Composable () -> Unit) {
  val settingsStore = LocalContext.current.appSingletons.stores.settings
  val settings by remember(settingsStore) { settingsStore.data }.collectAsState()

  SocketWeatherTheme(dynamicColor = settings.useDynamicColors) {
    ComposeDebugDrawer {
      Box(modifier = Modifier.fillMaxSize()) {
        content()
      }
    }
  }
}
