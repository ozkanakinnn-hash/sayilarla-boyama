package akin.tual

import akin.tual.platform.AndroidPlatform
import android.app.Activity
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
  val state by lazy { AppState(platform, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate), ads = createAds(this)).also { it.load() } }

  /** Reklam ekranı da bu uygulamanın ekranıdır: arka plan ancak hiçbir ekran görünmüyorken başlar. */
  override fun onCreate() {
    super.onCreate()
    registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
      private var visible = 0
      override fun onActivityStarted(a: Activity) { if (visible++ == 0) state.onForeground() }
      override fun onActivityStopped(a: Activity) { if (--visible == 0) state.onBackground() }
      override fun onActivityCreated(a: Activity, b: Bundle?) {}
      override fun onActivityResumed(a: Activity) {}
      override fun onActivityPaused(a: Activity) {}
      override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
      override fun onActivityDestroyed(a: Activity) {}
    })
  }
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
  override fun onDestroy() { if (host.platform.activity === this) host.platform.activity = null; super.onDestroy() }
}
