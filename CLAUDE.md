# Tual: Sayılar ile Boyama

Yetişkinler için sayılarla boyama oyunu. Hedef: iPhone (App Store), sonra Android. Mağaza adı **Tual: Sayılar ile Boyama**, telefonda **Tual**, App Store alt başlığı "Dinlendiren sayılarla boyama".

## Kararlar
- Boyama görünümü: "dengeli" doz. Parça paletteki renkle boyanır, üstünde ölçülü ışık-gölge ve fırça izi kalır; altındaki resim olduğu gibi açılmaz (`arac/seg2.py`, `LOOK`).
- Bölüm ilerledikçe renk (16 → 48) ve parça (89 → 971) sayısı artar (`arac/seri.py`, `HEDEF`).
- İlk 3 bölüm yardımlı (`ASSISTED_LEVELS`): seçili renk vurgulanır, renk bitince sıradakine geçilir, yanlış renk boyanmaz. 4–20. bölümlerde her rengin altında kaç yerde daha kullanılacağı yazar (`COUNTED_LEVELS`), 21'den sonra kapalıdır, oyuncu menüden ya da Ayarlar'dan açabilir (`showCounts`). Son 5 parça işaretlenir, ipucu ücretsiz olur (`LAST_PARTS`). 4. bölümden sonra vurgu ve yanlış uyarısı yok: oyuncu rengi ve parçayı kendi bulur, yanlış renk boyanır, sonuç yalnız bitişte başarı yüzdesiyle görülür. Renk şeridi, sayaç (yalnız yapılan boyamayı düşer), kalan sayısı, ses ve titreşim de yanlışı ele vermemeli.
- Sesler kısık: `SOUND_VOLUME` telefon sesinin beşte biri.
- Mağaza görselleri: `SHOTS=<klasör> ./gradlew :app:testCleanDebugUnitTest --rerun --tests '*StoreShotsTest'`, sonra `python3 arac/magaza.py <klasör>`.
- iPhone yükleme Butcee deposundan yapılır (Apple anahtarları orada, bu depoya sır eklenmez): dal `claude/ecstatic-cerf-10o0qu`, `.github/workflows/tual-ios.yml`; `tual/ISLEM` dosyasına durum | kimlik | magaza | yukle yazıp gönder. Bu deponun `main` dalını ve `iosApp/scripts/asc_*.py` betiklerini kullanır. İncelemeye yalnız `gonder <yapı no>` gönderir: kullanıcı açıkça istemeden yazma. `akin.ai9` 24 Aralık 2026'da kaydedildi.
- İlk mağaza sürümü reklamsız (`clean`) çıkar, reklam ilk güncellemede açılır.
- Reklam: 5 bölüm geçişinden sonra her iki geçişte tam ekran + 5 dakikadan uzun ayrılıktan dönüşte + ipucu bitince isteğe bağlı ödüllü (3 ipucu). Kod hazır, kapalı: `docs/REKLAM.md`. İleride: tek seferlik "Reklamsız" satışı. Boyarken reklam, alt şerit, can/bekleme ve haftalık abonelik yapılmaz: rakip yorumlarında silme sebebi bunlar.
- Günün resmini o gün bitiren 1 ipucu alır.
- "Bizi puanla, destek ol": yalnız iPhone, 3 bölümden sonra; `APP_STORE_ID` girilince görünür. Açılır pencereyle puan isteme (Apple 5.6.1).
- Resimler SDXL 1.0 ile üretilir (CreativeML Open RAIL++-M). Gerçek kişi, marka ve başka oyunların görselleri kullanılmaz.

## Klasörler
- `bolumler/resim/BNN.png` üretilen asıl resim, `bolumler/harita/BNN.npz` parça haritası (lab, num, pal, pos, rad, k, n), `bolumler/onizleme/` boş ve boyanmış küçük resim.
- `arac/` üretim araçları, `tasarim/` arayüz taslağı.

## Üretim
`arac/` içinde sırayla: `gen50.py` (resim, istemler `bolumler.py`), `seri.py` (boyama sayfası). Yöntemin tamamı: `.claude/skills/sayilarla-boyama/SKILL.md`.

## Uygulama
- Compose Multiplatform: ekranlar ve mantık `shared/src/commonMain/kotlin/akin/tual`; `app/` Android kabuğu, `iosApp/` Swift kabuğu (XcodeGen; `.xcodeproj` ve `Info.plist` depoya girmez).
- Paket ve bundle kimliği `akin.ai9` (kullanıcı onayladı, yayından sonra değişmez; dolu olanlar: 2 Ezan, 3 İşimBu, 4 Waffle, 5 Makara, 6 Teşrif, 7 Nazarella, 8 Ayaz). Sürüm `gradle.properties`.
- Bölüm dosyaları `arac/paketle.py` ile üretilir: `composeResources/files/bolum/BNN.tual` (parça sınırları, vektör), `BNN.webp` (boyanmış resim), `kNN`/`cNN` küçük resimler, `liste.json`. Elle değiştirme.
- Kayıt: `user.json` (`UserState`; alan eklerken varsayılan ver, ad değiştirme) + bölüm başına `bolum-NN.txt` (boyama sırası; doğru "12", yanlış "12:5"). Parça sırası değişirse eski kayıtlar bozulur: yayından sonra `BNN.tual` yeniden üretilmez.
- Metinler `Strings.kt` içinde Türkçe + İngilizce. `testTag` adları testlerin ve XCUITest'in ortak adıdır.
- Bilerek yok: müzik, iCloud düğmesi, satın alma. Ayarlar'daki gizlilik ve destek bağlantıları `WEB` adresine gider (sayfalar `store/web`, yayın yeri Butcee `gh-pages` dalı `tual/`). Kimlik ve adresler gelmeden ölü düğme koyma (Apple 2.1).
- Simge `tasarim/simge/` (buz kraliçesi, yüzü boyalı; `logo.py 77 97` → `logo7.py` → `simge_yaz.py`).

```bash
export LC_ALL=C.UTF-8
./gradlew :app:testCleanDebugUnitTest                      # testler
SHOTS=/tmp/shots ./gradlew :app:testCleanDebugUnitTest     # testler + ekran görüntüleri
./gradlew :app:assembleAdsDebug :shared:compileKotlinIosArm64   # ads = Google test reklamlı, clean = reklamsız
```
iPhone derlemesi: Actions → "iOS derleme ve deneme" (elle) ya da `iosApp/DENEME` değiştirip göndermek. Depo gizli olduğundan Mac dakikası kotadan 10 kat düşer; gereksiz çalıştırma.

## Durum
- İlk 50 bölüm hazır ve gözle kontrol edildi: `bolumler/50_bolum.jpg`. Arayüz taslağı: `tasarim/arayuz.jpg` (10 ekran).
- 1.0.0 (yapı 8, reklamsız) 25 Aralık 2026'da App Store incelemesine gönderildi. Yayın elle: onaydan sonra kullanıcı App Store Connect'te **Release This Version** düğmesine basar.
- Bundan sonra `BNN.tual` yeniden üretilmez: parça sırası değişirse oyuncuların kaydı bozulur.
