package akin.tual.ads

/** Reklam sağlayıcı. Reklamsız derlemede [NoAds]; reklamlı derlemede AdMob (Android `src/ads`, iPhone `Ads/AdMobBridge.swift`). */
interface AdProvider {
  val enabled: Boolean
  /** Onay formunu gerekirse gösterir, ardından reklamları hazırlar. Birden çok çağrılabilir. */
  fun start()
  /** Bölümler arası tam ekran reklam. Hazır değilse false: oyun beklemeden sürer. */
  fun showInterstitial(): Boolean
  /** Uygulamaya geri dönünce çıkan reklam */
  fun showAppOpen(): Boolean
  /** İsteyenin izlediği ödüllü reklam. [onReward] yalnız sonuna kadar izlenince çağrılır. Hazır değilse false. */
  fun showRewarded(onReward: () -> Unit): Boolean
  /** Avrupa'da zorunlu "reklam tercihleri" formu; gerekmiyorsa null */
  val privacyOptions: (() -> Unit)?
}

object NoAds : AdProvider {
  override val enabled = false
  override fun start() {}
  override fun showInterstitial() = false
  override fun showAppOpen() = false
  override fun showRewarded(onReward: () -> Unit) = false
  override val privacyOptions: (() -> Unit)? = null
}

/** Reklamların ne zaman çıkacağı. Sıklığı değiştirmek için yalnız buradaki sayılar değişir. */
object AdPlan {
  /** İlk bu kadar bölüm geçişinde tam ekran reklam yok */
  const val FREE_PASSES = 5
  /** Sonra her bu kadar geçişte bir */
  const val EVERY = 2
  /** İki tam ekran reklam arka arkaya gelmesin */
  const val MIN_GAP_MS = 30_000L
  /** Dönüş reklamı ancak bu kadar ayrı kalınınca çıkar: mesaja bakıp dönen oyuncu reklam görmez */
  const val MIN_AWAY_MS = 5 * 60_000L

  /** [passed]: bu geçişle birlikte toplam bölüm geçişi, [last]: son reklamın çıktığı geçiş */
  fun interstitialDue(passed: Int, last: Int, now: Long, lastAdAt: Long) = passed - maxOf(last, FREE_PASSES) >= EVERY && now - lastAdAt >= MIN_GAP_MS
  fun appOpenDue(now: Long, awaySince: Long, lastAdAt: Long) = now - awaySince >= MIN_AWAY_MS && now - lastAdAt >= MIN_GAP_MS
}
