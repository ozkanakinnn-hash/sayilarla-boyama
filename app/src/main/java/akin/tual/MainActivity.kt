package akin.tual

import akin.tual.platform.AndroidPlatform
import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TualApplication : Application() {
  val platform by lazy { AndroidPlatform(this, BuildConfig.VERSION_NAME) }
  val state by lazy { AppState(platform, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)).also { it.load() } }
}

@OptIn(ExperimentalComposeUiApi::class)
class MainActivity : ComponentActivity() {
  private val host get() = application as TualApplication

  override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    host.platform.activity = this
    setContent { Box(Modifier.semantics { testTagsAsResourceId = true }) { TualApp(host.state) } }
  }
  override fun onStop() { host.state.flush(); super.onStop() }
  override fun onDestroy() { if (host.platform.activity === this) host.platform.activity = null; super.onDestroy() }
}
