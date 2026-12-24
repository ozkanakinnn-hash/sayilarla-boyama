// Yalnızca project.ads.yml ile üretilen projede derlenir; reklamsız yayında SDK da bu kod da yoktur.
#if canImport(GoogleMobileAds)
  import GoogleMobileAds
  import Shared
  import UIKit
  import UserMessagingPlatform

  /// AdMob + Google UMP. Onay alınmadan hiçbir reklam isteği yapılmaz. İzleme izni istenmez, reklamlar kişiselleştirilmez.
  final class AdMobBridge: NSObject, IosAdBridge, FullScreenContentDelegate {
    private var started = false
    private var ready = false
    private var showing = false
    private var interstitial: (ad: InterstitialAd, at: Date)?
    private var appOpen: (ad: AppOpenAd, at: Date)?
    private var rewarded: (ad: RewardedAd, at: Date)?

    private func id(_ key: String) -> String { Bundle.main.object(forInfoDictionaryKey: key) as? String ?? "" }
    private var top: UIViewController? {
      var c = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.flatMap(\.windows).first(where: \.isKeyWindow)?.rootViewController
      while let next = c?.presentedViewController { c = next }
      return c
    }

    func start() {
      guard !started else { return }
      started = true
      ConsentInformation.shared.requestConsentInfoUpdate(with: RequestParameters()) { [weak self] _ in
        guard let self, let top = self.top else { return }
        ConsentForm.loadAndPresentIfRequired(from: top) { _ in self.begin() }
      }
    }

    private func begin() {
      guard ConsentInformation.shared.canRequestAds, !ready else { return }
      MobileAds.shared.requestConfiguration.maxAdContentRating = .teen
      MobileAds.shared.start { [weak self] _ in
        DispatchQueue.main.async {
          self?.ready = true
          self?.loadInterstitial()
          self?.loadAppOpen()
          self?.loadRewarded()
        }
      }
    }

    private func request() -> Request {
      let r = Request()
      let extras = Extras()
      extras.additionalParameters = ["npa": "1"]
      r.register(extras)
      return r
    }

    private func loadInterstitial() {
      interstitial = nil
      InterstitialAd.load(with: id("AdInterstitialID"), request: request()) { [weak self] ad, _ in
        guard let self, let ad else { return }
        ad.fullScreenContentDelegate = self
        self.interstitial = (ad, Date())
      }
    }

    private func loadAppOpen() {
      appOpen = nil
      AppOpenAd.load(with: id("AdAppOpenID"), request: request()) { [weak self] ad, _ in
        guard let self, let ad else { return }
        ad.fullScreenContentDelegate = self
        self.appOpen = (ad, Date())
      }
    }

    private func loadRewarded() {
      rewarded = nil
      RewardedAd.load(with: id("AdRewardedID"), request: request()) { [weak self] ad, _ in
        guard let self, let ad else { return }
        ad.fullScreenContentDelegate = self
        self.rewarded = (ad, Date())
      }
    }

    /// Reklam yoksa ya da bayatsa (1 saat) yenisini ister ve false döner: sıradaki fırsatta hazır olur.
    func showInterstitial() -> Bool {
      guard let ready = interstitial, Date().timeIntervalSince(ready.at) < 3600 else {
        if self.ready { loadInterstitial() }
        return false
      }
      guard !showing, let top else { return false }
      showing = true
      interstitial = nil
      ready.ad.present(from: top)
      return true
    }

    func showAppOpen() -> Bool {
      guard let ready = appOpen, Date().timeIntervalSince(ready.at) < 4 * 3600 else {
        if self.ready { loadAppOpen() }
        return false
      }
      guard !showing, let top else { return false }
      showing = true
      appOpen = nil
      ready.ad.present(from: top)
      return true
    }

    func showRewarded() -> Bool {
      guard let ready = rewarded, Date().timeIntervalSince(ready.at) < 3600 else {
        if self.ready { loadRewarded() }
        return false
      }
      guard !showing, let top else { return false }
      showing = true
      rewarded = nil
      ready.ad.present(from: top) { MainViewControllerKt.onRewarded() }
      return true
    }

    private func closed(_ ad: FullScreenPresentingAd) {
      showing = false
      if ad is AppOpenAd { loadAppOpen() } else if ad is RewardedAd { loadRewarded() } else { loadInterstitial() }
    }
    func adDidDismissFullScreenContent(_ ad: FullScreenPresentingAd) { closed(ad) }
    func ad(_ ad: FullScreenPresentingAd, didFailToPresentFullScreenContentWithError error: Error) { closed(ad) }

    func privacyOptionsRequired() -> Bool { ConsentInformation.shared.privacyOptionsRequirementStatus == .required }
    func showPrivacyOptions() { if let top { ConsentForm.presentPrivacyOptionsForm(from: top) { _ in } } }
  }
#endif
