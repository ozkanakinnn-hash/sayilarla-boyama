# Reklamlar

Kod hazır, normal sürümde (`clean`) reklam SDK'sı uygulamaya hiç girmez. Reklamlı sürüm ayrı derlenir (`ads`).

## Ne zaman çıkar (`shared/.../ads/Ads.kt`, `AdPlan`)
- **Bölümler arası tam ekran:** bitiş ekranından sıradaki bölüme ya da listeye geçerken. İlk 5 geçişte hiç yok (`FREE_PASSES`), sonra her 2 geçişte bir (`EVERY`): 7., 9., 11. geçiş…
  Reklam hazır değilse oyun beklemez; reklam bir sonraki geçişe kalır.
- **Geri dönüş (uygulama açılışı reklamı):** uygulama arka plana atılıp **en az 5 dakika sonra** geri açılınca (`MIN_AWAY_MS`). İlk açılışta çıkmaz. Paylaşma ya da puanlama için bizim açtığımız sayfadan dönüşte çıkmaz. İki tam ekran reklam arasında en az 30 sn vardır (`MIN_GAP_MS`).
- **Ödüllü (isteğe bağlı):** ipucu bitince oyuncu isterse izler, 3 ipucu alır (`HINTS_PER_AD`). Yarıda bırakan almaz.
- `UserState.adFree` doğruysa hiçbiri çıkmaz ("Reklamsız" satışı için hazır yer; satın alma kodu henüz yok).

## Açmak için
1. AdMob'da iPhone ve Android uygulamalarını **ayrı ayrı** oluştur. Her biri için üç birim aç: **Geçiş** (Interstitial), **Uygulama açılışı** (App open) ve **Ödüllü** (Rewarded).
2. AdMob → Gizlilik ve mesajlaşma → Avrupa tüzükleri mesajını yayınla (kod formu gösterir).
3. iPhone: `iosApp/project.ads.yml` içindeki dört TEST kimliğini değiştir, `xcodegen generate --spec project.ads.yml` ile derle.
4. Android: `gradle.properties` içindeki dört `ADMOB_*` değerini doldur, `./gradlew :app:bundleAdsRelease`. Değer boşsa derleme durur.
5. App Privacy, Play Veri güvenliği, gizlilik sayfası ve `PrivacyInfo.xcprivacy` reklamlı hale göre güncellenir; geliştirici sitesine `app-ads.txt` konur.

Hata ayıklama derlemesi (`assembleAdsDebug`) hep Google'ın test reklamını gösterir. Kendi gerçek reklamına dokunma.

## "Bizi puanla, destek ol" (iPhone)
3 farklı bölüm bitince bitiş ekranında, her zaman da Ayarlar'da. Mağaza numarası girilmeden görünmez: `iosApp/project.yml` → `APP_STORE_ID` (App Store Connect → App Information → Apple ID).
