---
name: sayilarla-boyama
description: Yapay zekâ ile resim üretip sayılarla boyama sayfasına çevirme. Bulut ortamında ücretsiz SDXL çalıştırma, resmi numaralı parçalara bölme, zorluk ayarı, boya görünümü ve kalite kontrolü. Boyama oyunu, resim üretimi, oyun görseli veya bölüm ekleme isteklerinde kullan.
---

# Sayılarla boyama: yöntem

## Resim üretimi (GPU ve anahtar gerekmez)
- huggingface kapalıysa SDXL 1.0 Docker'ın resmî deposundan iner: `registry-1.docker.io/v2/ai/stable-diffusion` (`latest`, tek katman, yaklaşık 7 GB, `.dduf`). DDUF bir zip dosyasıdır: `python3 -m zipfile -e` ile aç, `from_pretrained(klasör)` ile yükle. Yeni diffusers DDUF'u doğrudan okumaz.
- AMX destekli 4 çekirdekte `bfloat16` + `channels_last`, VAE float32 + tiling: 832×1216 resim, 22-26 adım, 3-6 dakika. İlk yükleme birkaç dakika sürebilir.
- Son adımlarda negatif istemi kapatmak (`callback_on_step_end`) süreyi yaklaşık üçte bir kısaltır.
- Lisans CreativeML Open RAIL++-M: çıktı üzerinde hak talep etmez, Ek A'daki yasaklara uyulur.
- İstemde "crisp clean edges, clearly separated shapes" boyamaya uygun resim verir.

## Boyama sayfası
1. Mean-shift ile yumuşat, Lab renk uzayında ince böl (k-means), renk maskelerini bulanıklaştırıp en güçlüyü seç: kenarlar tırtıksız olur.
2. Küçük ve ince parçaları rengi en yakın komşuya kat; Ward birleştirmesiyle hedef sayıya in.
3. Paleti piksellerden değil **son parçaların renklerinden** hesapla. Yoksa yanlış numaralı lekeler çıkar.
4. Numara seçiminde renk tonu parlaklıktan ağır basmalı (`TON`), yoksa sarı yer yeşile atanır.
5. Tek komşunun içinde kalan, rengi tutmayan parçayı temizle (`clean`).
6. Hedefin biraz üstünde bölüp en küçükleri katarak tam sayıya in: bölüm zorluğu düzenli artar.
7. Portrede ten için ayrı renkler ayır ve geçişi yumuşat, yoksa yüz yamalı durur.

## Görünüm
Altındaki resmi açmak yapay duruyor. Palet rengi + %55 ışık-gölge + %35 renk farkı + parça başına yönlü fırça izi doğal görünüyor. Gerçekçilik fotoğraftan değil parça sayısından gelmeli.

## Kontrol
Her resme gözle bak: fazla bacak veya parmak, yazı, bozuk yüz, yersiz leke. Beğenmediğini tohumu değiştirip yeniden üret.

Sık çıkan kusurlar ve çözümü:
- **Göz bebeği kaybolur:** küçük parça diye silinir. Hayvan ve insan yüzlerine yakından bak, `seri.py` içindeki `GOZ` listesine göz elipsini ekle.
- **Köşede uydurma yazı:** bütün resimlerin alt şeridini tek görselde yan yana dizip bak; yazıyı yandaki dokuyla kapat.
- **Beyaz çerçeve veya beyaz köşe:** istemi "full bleed scene" ve dolu arka planla yeniden yaz, tohumu değiştir.
- **Hedef parçaya ulaşmayan sade resim:** daha ince bölmek işe yaramıyor; resmi daha kolay bir sıraya al, zor sıraya ayrıntılı resim koy (dükkân, maske, çarşı).

Uzun üretimde arka plan işleri 2 saatte durur: betik biten dosyaları atlamalı ki kaldığı yerden sürsün. Resim başına süre 3-5 dakika.

## Uygulamaya çevirme (Compose Multiplatform, iPhone + Android)
- Parça haritasını piksel olarak taşıma: sınırları ortak yaylara ayırıp vektör yaz (`arac/paketle.py`). Komşu parçalar aynı yayı paylaşır, aralarında boşluk kalmaz, 12 kat yakınlaştırmada bile kenar keskindir. 50 bölüm 18 MB tutar.
- Boyanan sayfa tek bir bitmap'tir; yalnız yeni parça üstüne işlenir. Compose Android'de aynı bitmap'in değiştiğini anlamaz: yanında artan bir `version` durumu okut. iOS'ta çizilen bitmap değişmez olmalıdır (`makeClone` + `setImmutable`).
- Boyama dokunuşu: önce parmağın altındaki parça, seçili renk değilse 18 dp çevrede seçili renkte boş parça ara. Küçük parçalar böyle boyanabilir kalır.
- Animasyon döngüsünü yalnız dolan parça varken çalıştır (`snapshotFlow`), yoksa boşta pil harcar.
- İpucu: seçili rengin bir parçasına yakınlaş, kenarını kalın çiz.
- Kayıt: parça numaralarının boyama sırası. Hem kaldığı yerden devam, hem "baştan izle" bundan çıkar.
- iPhone'da boyama ekranında kenardan geri kaydırmayı kapat; yanlışlıkla çıkış yapar.
- Lucide simge yollarını birleştirirken her alt yolu mutlak `M x y` ile başlat ve sonrasına `l` yaz: `m2 8 2 2` → `M2 8l2 2`.
- Testler: 50 bölümün hepsi okunur, parçaların toplam alanı sayfaya eşittir, her parçaya kendi numarasından dokunulabilir.
- Robolectric indirmesi 429 verirse `android-all-instrumented` dosyalarını Google aynasından `~/.m2` içine koy.

## Uygulama simgesi
Soyut çiçek/kart simgesi beğenilmedi. Beğenilen: oyunun kendi resminden yakın plan yüz, yüzün tamamı boyalı, yan tarafı numaralı ve boş. Az ve kalın çizgi, en çok 4 numara; 60 pikselde kontrol et.

## Oyun kuralları (kullanıcı testinden)
- Sürekli yardım (vurgu, kendiliğinden renk değişimi) sıkıcı bulundu. İlk 3 bölüm öğretir, sonrası serbest ama kademeli: 4–20 arasında her rengin altında kaç yerde daha kullanılacağı yazar, 21'den sonra yazmaz (yardımın birden kesilmesi "çok zor" bulundu). Yanlış boyanabilir, bitişte başarı yüzdesi ve "Yanlışları düzelt" çıkar.
- Yanlış renk çizimi: resmin ışık-gölgesi korunur, renk farkı (`seçilen - gerçek`) renk matrisiyle eklenir; ayrı resim gerekmez.
- Yardımsız bölümde dolaylı ipuçlarını da kapat: renk başına kalan sayısı, biten renk işareti, renk bitti sesi.
- Boyama sesi yüksek geldi: telefon sesinin en çok beşte biri.

## Reklam kalıbı (bütün Compose uygulamalarında kullanılır)
- `AdProvider` arayüzü ortak kodda, `NoAds` varsayılan; Android'de `clean`/`ads` türleri, iPhone'da `project.ads.yml` + Swift köprüsü. Reklamsız derlemeye SDK girmez.
- Zamanlama saf işlevde (`AdPlan`) ve testli. Önce sıradaki ekrana geç, reklamı onun üstüne aç: reklam geri çağrısı gelmezse oyun takılmaz.
- Dönüş reklamı: Android'de görünen ekran sayısıyla ölç (reklam ekranı da sayılır), iPhone'da `scenePhase` `.background` → `.active`. Paylaşma ve mağaza dönüşünde gösterme.

## Oyuncu neden siler (10 rakip, 2023 sonrası 4.160 App Store yorumu, Aralık 2026)
- 1-2 yıldızlı yorumların %63'ü reklam, %10'u abonelik fiyatı, %4'ü çökme, %3'ü kaybolan ilerleme. Resimler arası reklam çoğunlukla kabul görüyor, boyarken çıkan görmüyor.
- Kalanlar rahatlama ve sürekli yeni resim için kalıyor. Alışılan çizim tarzını ya da düğme yerini aniden değiştirme.
- Dönüş reklamına en az ayrılık süresi koy (5 dk), ipucu için ödüllü reklam sun, son birkaç parçayı işaretle.
- Yorum toplama: `itunes.apple.com/<ülke>/rss/customerreviews/page=N/id=<no>/sortby=mostrecent/json` (sayfa başı 50 yorum).

## Test hızı
- Robolectric ekran testlerini iki sınıfa böl (akış, ekran turu) ve `maxParallelForks = 2` ver; saat gerektiren kuralları `AppState(clock = ...)` ile dene.
- Kotlin'den Swift'e geri çağrı gerekiyorsa blok geçirme; Swift üst düzey bir Kotlin işlevini (`onRewarded()`) çağırsın.

## iPhone'a yükleme (Mac yok, Aralık 2026)
- Apple anahtarları yalnız Butcee deposunun sırlarında. Yeni uygulama için kullanıcıdan sır isteme: Butcee'ye `<uygulama>-ios.yml` + `<uygulama>/ISLEM` ekle, iş akışı kaynağı `actions/checkout` ile herkese açık depodan alsın (özel depoda Ayaz kalıbı: şifreli paket).
- `workflow_dispatch` varsayılan olmayan dalda çalışmaz; ISLEM dosyasına `push` tetikleyicisi çalışır.
- Boş `akin.aiN` numarasını kod aramasıyla değil `durum` ile bul: hesaptaki bütün kimlikleri yazar.
- Uygulama kaydı (New App) ve App Privacy API ile yapılamaz; ikisini kullanıcı yapar. Önce `kimlik` çalışmalı ki listede çıksın.

## Bozuk resim onarımı (yapay zekâ hataları)
- 50 resmi tek tek büyütüp el, ayak, göz, alet ve yarım nesne ara. Bozuk olanı baştan üretme, yalnız bozuk yeri düzelt (`arac/onar.py`, `arac/el_at.py`).
- SDXL ile yerel yeniden çizim yalnız sade zeminde iyi (atlıkarınca). Bacak, yüz ve küçük nesnede ikinci bir yüz, yarım bacak, bulanık kare çıkarır: bir denemede olmazsa uzatma, elle düzelt.
- Elle yol: aynı resimdeki sağlam parçayı kopyala, döndür, küçült, ait olduğu yere asıl uzvun **arkasında** kalacak maskeyle yapıştır; dört açıyı yan yana dene, en doğalını seç. Boyama sayfası küçük kusuru zaten örter.
- Onarımdan sonra `seri.py N` + `paketle.py N`; parça ve renk sayısı `liste.json` ile aynı kalmalı.

## Mağaza görselleri
- `StoreShotsTest` ham ekranı, `arac/magaza.py` çerçeve ve başlığı yapar. Yarı boyalı yüz ürkütücü durur: portreyi yüzden dışa doğru boya. Resim ortası boşsa yakın ekranda kullanma.
- Büyük ekranda 971 parça test makinesinde yavaş çizilir: bekleme süresi 60 sn.
- Skia hatasını iPhone beklemeden Linux'ta aramak için: `commonMain` kaynaklarını `jvm()` hedefli geçici bir Compose Desktop projesine bağla, `runDesktopComposeUiTest` ile dene (ilk derleme 2 dk, sonra 15 sn).

## İlk iPhone gönderimi (1.0.0, 25 Aralık 2026: ÇALIŞTI)
- Sıra: simülatör denemesi → ekranlara gözle bak → `yukle` → `magaza` → (kullanıcı onayı) → `gonder <yapı no>`. Apple işlemesi yalnız 2-3 dk sürdü.
- `magaza` yapıyı en çok 45 dk bekler: `yukle` arşivi bitirmeden başlatma, yoksa süresi dolar (yeniden başlatmak zararsız).
- Mac sırası: `macos-15` 5-30 dk bekletti, `macos-15-intel` 3-13 dk. Intel'de hazırlık 8 dk + arşiv 18 dk. Sıra uzarsa ikisine birden koy, ilk geleni tut, ötekini iptal et.
- Ana düğme, en büyük iPhone'da bile kaydırmadan görünmeli: Robolectric ekranında durum çubuğu ve alt boşluk olmadığından taşma orada görünmez, simülatör görüntüsünde bak.
- App Privacy anketini yalnız kullanıcı yapar; reklamlı güncellemeden önce yanıtlar değişmeli.

