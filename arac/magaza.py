#!/usr/bin/env python3
"""StoreShotsTest çıktısından App Store görselleri: iosApp/magaza/{tr,en-US}/N.png (1320x2868).
Kullanım: SHOTS=<klasör> ./gradlew :app:testCleanDebugUnitTest --rerun --tests '*StoreShotsTest' && python3 arac/magaza.py <klasör>"""
import os, sys
from PIL import Image, ImageDraw, ImageFont
SRC = sys.argv[1]; KOK = os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."); YAZI = f"{KOK}/shared/src/commonMain/composeResources/font/gabarito_bold.ttf"
MAVI, KAGIT, MUREKKEP = "#2B3FD0", "#F1EFE8", "#1B1A22"; W, H = 1320, 2868
SIRA = [  # ekran, zemin, yazı, başlıklar
    ("1-boyama", MAVI, "#FFFFFF", "Rengi seç,\nnumarasını bul", "Pick a color,\nfind its number"),
    ("5-bitis", KAGIT, MUREKKEP, "Parça parça\nbir tablo çıksın", "Part by part,\na painting appears"),
    ("3-bolumler", MAVI, "#FFFFFF", "50 resim,\nher biri daha zor", "50 pictures,\neach one harder"),
    ("2-yakin", KAGIT, MUREKKEP, "Yakınlaş,\nminik yerleri boya", "Zoom in and\npaint tiny spots"),
    ("4-gun", MUREKKEP, "#FFFFFF", "Her gün\nbir resim", "A picture\nevery day"),
    ("6-galeri", KAGIT, MUREKKEP, "Bitirdiklerin\ngalerinde", "Your finished\npictures"),
]
def yuvarlak(im, r):
    m = Image.new("L", (im.width * 2, im.height * 2), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, m.width - 1, m.height - 1), r * 2, fill=255); return m.resize(im.size, Image.LANCZOS)
def durum(s, ustune=False):
    """Test ekranında durum çubuğu yoktur: üste aynı zeminle boşluk açılır, saat ve simgeler yazılır."""
    B = 0 if ustune else 168; z = s.getpixel((4, 4)); ink = "#1B1A22" if sum(z) > 380 and not ustune else "#FFFFFF"; o = Image.new("RGB", (s.width, s.height + B), z); o.paste(s, (0, B)); d = ImageDraw.Draw(o)
    d.text((190, 98), "9:41", font=ImageFont.truetype(YAZI, 54), fill=ink, anchor="mm"); d.rounded_rectangle((472, 34, 848, 142), 54, fill="#000000")
    for i in range(4): d.rounded_rectangle((1008 + i * 17, 112 - 11 * (i + 1), 1019 + i * 17, 116), 3, fill=ink)
    d.rounded_rectangle((1096, 76, 1166, 116), 13, outline=ink, width=4); d.rounded_rectangle((1103, 83, 1159, 109), 7, fill=ink); d.rounded_rectangle((1170, 89, 1175, 103), 2, fill=ink)
    return o
def yap(ekran, dil, zemin, renk, yazi):
    out = Image.new("RGB", (W, H), zemin); d = ImageDraw.Draw(out); f = ImageFont.truetype(YAZI, 138)
    while max(d.textlength(l, font=f) for l in yazi.split("\n")) > W - 150: f = ImageFont.truetype(YAZI, f.size - 3)
    d.multiline_text((W / 2, 150), yazi, font=f, fill=renk, anchor="ma", align="center", spacing=18)
    s = durum(Image.open(f"{SRC}/{ekran}-{dil}.png").convert("RGB"), ekran == "3-bolumler"); w = 1070; s = s.resize((w, s.height * w // s.width), Image.LANCZOS)
    ust, pay, x = 585, 20, (W - w) // 2; c = Image.new("RGB", (w + 2 * pay, s.height + 2 * pay), "#08070C")
    out.paste(c, (x - pay, ust - pay), yuvarlak(c, 122)); out.paste(s, (x, ust), yuvarlak(s, 102)); return out
for dil, yer, i in (("tr", "tr", 3), ("en", "en-US", 4)):
    os.makedirs(f"{KOK}/iosApp/magaza/{yer}", exist_ok=True)
    for n, r in enumerate(SIRA, 1): yap(r[0], dil, r[1], r[2], r[i]).save(f"{KOK}/iosApp/magaza/{yer}/{n}.png", optimize=True)
