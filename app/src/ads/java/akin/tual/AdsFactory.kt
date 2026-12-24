package akin.tual

import akin.tual.ads.AdProvider
import android.app.Activity
import android.app.Application
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlin.concurrent.thread

fun createAds(app: Application): AdProvider = AdMob(app as TualApplication)

private const val HOUR = 3_600_000L

/** AdMob + Google UMP. Onay alınmadan hiçbir reklam isteği yapılmaz. */
private class AdMob(private val app: TualApplication) : AdProvider {
  override val enabled = true
  private var started = false; private var ready = false; private var showing = false
  /** Hazır reklam ve yüklendiği an; bayat reklam gösterilmez (geçiş 1, dönüş 4 saat). */
  private var interstitial: Pair<InterstitialAd, Long>? = null
  private var appOpen: Pair<AppOpenAd, Long>? = null
  private var rewarded: Pair<RewardedAd, Long>? = null
  private val activity: Activity? get() = app.platform.activity
  private val consent get() = UserMessagingPlatform.getConsentInformation(app)

  override fun start() {
    val a = activity ?: return
    if (started) return
    started = true
    consent.requestConsentInfoUpdate(a, ConsentRequestParameters.Builder().build(), { UserMessagingPlatform.loadAndShowConsentFormIfRequired(a) { init() } }, { init() })
  }

  private fun init() {
    if (!consent.canRequestAds() || ready) return
    MobileAds.setRequestConfiguration(RequestConfiguration.Builder().setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T).build())
    thread { MobileAds.initialize(app) { activity?.runOnUiThread { ready = true; loadInterstitial(); loadAppOpen(); loadRewarded() } } }
  }

  private fun now() = SystemClock.elapsedRealtime()

  private fun loadInterstitial() {
    interstitial = null
    InterstitialAd.load(app, BuildConfig.ADMOB_INTERSTITIAL_ID, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
      override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad to now(); ad.fullScreenContentCallback = closing(::loadInterstitial) }
      override fun onAdFailedToLoad(e: LoadAdError) { interstitial = null }
    })
  }

  private fun loadAppOpen() {
    appOpen = null
    AppOpenAd.load(app, BuildConfig.ADMOB_APP_OPEN_ID, AdRequest.Builder().build(), object : AppOpenAd.AppOpenAdLoadCallback() {
      override fun onAdLoaded(ad: AppOpenAd) { appOpen = ad to now(); ad.fullScreenContentCallback = closing(::loadAppOpen) }
      override fun onAdFailedToLoad(e: LoadAdError) { appOpen = null }
    })
  }

  private fun loadRewarded() {
    rewarded = null
    RewardedAd.load(app, BuildConfig.ADMOB_REWARDED_ID, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
      override fun onAdLoaded(ad: RewardedAd) { rewarded = ad to now(); ad.fullScreenContentCallback = closing(::loadRewarded) }
      override fun onAdFailedToLoad(e: LoadAdError) { rewarded = null }
    })
  }

  private fun closing(reload: () -> Unit) = object : FullScreenContentCallback() {
    override fun onAdDismissedFullScreenContent() { showing = false; reload() }
    override fun onAdFailedToShowFullScreenContent(e: AdError) { showing = false; reload() }
  }

  /** Reklam yoksa ya da bayatsa yenisini ister ve false döner: sıradaki fırsatta hazır olur. */
  override fun showInterstitial(): Boolean {
    val a = activity; val (ad, at) = interstitial ?: return false.also { if (ready) loadInterstitial() }
    if (now() - at > HOUR) { loadInterstitial(); return false }
    if (a == null || showing) return false
    showing = true; interstitial = null; ad.show(a)
    return true
  }

  override fun showAppOpen(): Boolean {
    val a = activity; val (ad, at) = appOpen ?: return false.also { if (ready) loadAppOpen() }
    if (now() - at > 4 * HOUR) { loadAppOpen(); return false }
    if (a == null || showing) return false
    showing = true; appOpen = null; ad.show(a)
    return true
  }

  override fun showRewarded(onReward: () -> Unit): Boolean {
    val a = activity; val (ad, at) = rewarded ?: return false.also { if (ready) loadRewarded() }
    if (now() - at > HOUR) { loadRewarded(); return false }
    if (a == null || showing) return false
    showing = true; rewarded = null; ad.show(a) { onReward() }
    return true
  }

  override val privacyOptions: (() -> Unit)?
    get() = if (consent.privacyOptionsRequirementStatus != ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED) null
    else ({ activity?.let { a -> UserMessagingPlatform.showPrivacyOptionsForm(a) {} } })
}
