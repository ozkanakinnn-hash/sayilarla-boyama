package akin.tual

import akin.tual.ads.AdProvider
import akin.tual.ads.NoAds
import akin.tual.platform.IosPlatform
import androidx.compose.ui.window.ComposeUIViewController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import platform.UIKit.UIViewController

/** Swift tarafındaki AdMob köprüsü (`iosApp/iosApp/Ads/AdMobBridge.swift`). Reklamsız derlemede verilmez. */
interface IosAdBridge {
  fun start()
  fun showInterstitial(): Boolean
  fun showAppOpen(): Boolean
  /** Ödül kazanılınca Swift [onRewarded] çağırır */
  fun showRewarded(): Boolean
  fun privacyOptionsRequired(): Boolean
  fun showPrivacyOptions()
}

private class IosAds(private val bridge: IosAdBridge) : AdProvider {
  override val enabled = true
  override fun start() = bridge.start()
  override fun showInterstitial() = bridge.showInterstitial()
  override fun showAppOpen() = bridge.showAppOpen()
  override fun showRewarded(onReward: () -> Unit): Boolean { reward = onReward; return bridge.showRewarded() }
  override val privacyOptions: (() -> Unit)? get() = if (bridge.privacyOptionsRequired()) ({ bridge.showPrivacyOptions() }) else null
}

private var app: AppState? = null
private var reward: (() -> Unit)? = null

fun MainViewController(ads: IosAdBridge?): UIViewController {
  val state = app ?: AppState(IosPlatform, CoroutineScope(SupervisorJob() + Dispatchers.Main), ads = ads?.let(::IosAds) ?: NoAds).also { app = it; it.load() }
  return ComposeUIViewController { TualApp(state) }
}

/** Uygulama arka plana geçerken ve geri dönünce Swift tarafından çağrılır. */
fun onBackground() { app?.onBackground() }
fun onForeground() { app?.onForeground() }
/** Ödüllü reklam sonuna kadar izlendi. Ödül bir kez verilir. */
fun onRewarded() { reward?.invoke(); reward = null }
