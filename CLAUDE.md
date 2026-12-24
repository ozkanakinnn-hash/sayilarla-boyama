# Sayılarla boyama

Yetişkinler için sayılarla boyama oyunu. Hedef: iPhone (App Store), sonra Android. Ad henüz seçilmedi.

## Kararlar
- Boyama görünümü: "dengeli" doz. Parça paletteki renkle boyanır, üstünde ölçülü ışık-gölge ve fırça izi kalır; altındaki resim olduğu gibi açılmaz (`arac/seg2.py`, `LOOK`).
- Bölüm ilerledikçe renk (16 → 48) ve parça (89 → 971) sayısı artar (`arac/seri.py`, `HEDEF`).
- Boyarken reklam çıkmaz. Gelir: resim bitince reklam, isteğe bağlı ödüllü reklamla ipucu, tek seferlik "Reklamsız" satışı.
- Resimler SDXL 1.0 ile üretilir (CreativeML Open RAIL++-M). Gerçek kişi, marka ve başka oyunların görselleri kullanılmaz.

## Klasörler
- `bolumler/resim/BNN.png` üretilen asıl resim, `bolumler/harita/BNN.npz` parça haritası (lab, num, pal, pos, rad, k, n), `bolumler/onizleme/` boş ve boyanmış küçük resim.
- `arac/` üretim araçları, `tasarim/` arayüz taslağı.

## Üretim
`arac/` içinde sırayla: `gen50.py` (resim, istemler `bolumler.py`), `seri.py` (boyama sayfası). Yöntemin tamamı: `.claude/skills/sayilarla-boyama/SKILL.md`.

## Durum
- İlk 50 bölüm hazır ve gözle kontrol edildi: `bolumler/50_bolum.jpg`. Arayüz taslağı: `tasarim/arayuz.jpg` (10 ekran).
- iPhone uygulamasının kodu henüz yok.
