"""Bölümleri uygulamanın okuduğu dosyalara çevirir: BNN.tual (vektör parçalar), BNN.webp (boyanmış), kNN/cNN.webp (küçük resimler).
Kullanım: python3 paketle.py [bölüm …]   Çıktı: ../shared/src/commonMain/composeResources/files/bolum/
Komşu iki parça aynı kenar yayını paylaşır; bu yüzden boyanınca aralarında boşluk kalmaz."""
import sys, os, json, numpy as np, cv2
from multiprocessing import Pool
K = os.path.dirname(os.path.abspath(__file__)); KOK = os.path.dirname(K); sys.path.insert(0, K)
CIK = f"{KOK}/shared/src/commonMain/composeResources/files/bolum"; SON = os.environ.get("SON", f"{K}/son"); Q = 4   # koordinat: çeyrek piksel

def yaylar(lab):
    """Etiket haritasındaki sınırları, düğümden düğüme giden yaylara böler: (noktalar, sol etiket, sağ etiket)."""
    H, W = lab.shape; p = np.zeros((H + 2, W + 2), np.int32); p[1:-1, 1:-1] = lab; S = W + 1
    dik = p[1:-1, :-1] != p[1:-1, 1:]; yat = p[:-1, 1:-1] != p[1:, 1:-1]          # dik[y,x]: (x,y)-(x,y+1); yat[y,x]: (x,y)-(x+1,y)
    der = np.zeros((H + 1, W + 1), np.int8); der[:-1] += dik; der[1:] += dik; der[:, :-1] += yat; der[:, 1:] += yat
    dugum = der > 2; dugum[[0, 0, -1, -1], [0, -1, 0, -1]] = True
    kom = {}
    for y, x in np.argwhere(dik).tolist(): a, b = y * S + x, (y + 1) * S + x; kom.setdefault(a, []).append(b); kom.setdefault(b, []).append(a)
    for y, x in np.argwhere(yat).tolist(): a, b = y * S + x, y * S + x + 1; kom.setdefault(a, []).append(b); kom.setdefault(b, []).append(a)
    dg = set((np.flatnonzero(dugum)).tolist()); gor = set(); out = []
    def yan(a, b):                                                              # a→b giderken solda ve sağda kalan etiket
        y, x = divmod(min(a, b), S)
        if abs(a - b) == 1: u, d = p[y, x + 1], p[y + 1, x + 1]; return (u, d) if b > a else (d, u)
        l, r = p[y + 1, x], p[y + 1, x + 1]; return (r, l) if b > a else (l, r)
    def yuru(a, b):
        yol = [a, b]; gor.add((min(a, b), max(a, b)))
        while b not in dg and b != yol[0]:
            c = kom[b][0] if kom[b][0] != a else kom[b][1]; a, b = b, c; yol.append(b); gor.add((min(a, b), max(a, b)))
        out.append((np.array([(i % S, i // S) for i in yol], np.float64), *map(int, yan(yol[0], yol[1]))))
    for a in dg:
        for b in kom.get(a, ()):
            if (min(a, b), max(a, b)) not in gor: yuru(a, b)
    for a in kom:
        for b in kom[a]:
            if (min(a, b), max(a, b)) not in gor: yuru(a, b)
    return out

def yumusat(P, W, H):
    """Merdiven basamaklarını yuvarlar, uçları ve resim kenarını yerinde tutar, gereksiz noktayı atar."""
    kapali = (P[0] == P[-1]).all(); n = len(P)
    if ((P[:, 0] == 0) | (P[:, 0] == W)).all() or ((P[:, 1] == 0) | (P[:, 1] == H)).all(): return P[[0, -1]]
    if n > 4:
        s = P.copy()
        for _ in range(4):
            if kapali: s = s[:-1]; s = (np.roll(s, 1, 0) + 2 * s + np.roll(s, -1, 0)) / 4; s = np.vstack([s, s[:1]])
            else: s[1:-1] = (s[:-2] + 2 * s[1:-1] + s[2:]) / 4
        P = s
    if kapali:                                                                  # kapalı yay iki yarıda sadeleşir
        m = n // 2; a, b = sade(P[:m + 1]), sade(P[m:]); return np.vstack([a, b[1:]])
    return sade(P)

def sade(P, e=.38):
    tut = np.zeros(len(P), bool); tut[[0, -1]] = True; y = [(0, len(P) - 1)]
    while y:
        a, b = y.pop()
        if b - a < 2: continue
        d = P[b] - P[a]; u = np.hypot(*d); q = P[a + 1:b] - P[a]
        h = np.abs(q[:, 0] * d[1] - q[:, 1] * d[0]) / u if u > 1e-9 else np.hypot(q[:, 0], q[:, 1])
        i = int(h.argmax())
        if h[i] > e: tut[a + 1 + i] = True; y += [(a, a + 1 + i), (a + 1 + i, b)]
    return P[tut]

def yaz(o, v):
    while v > 127: o.append(v & 127 | 128); v >>= 7
    o.append(v)
zz = lambda v: v * 2 if v >= 0 else -v * 2 - 1

def paketle(i):
    d = np.load(f"{SON}/B{i:02d}.npz"); lab, num, pal, pos, rad = d["lab"], d["num"], d["pal"], d["pos"], d["rad"]; H, W = lab.shape; n = len(num) - 1
    Y = [(np.round(yumusat(P, W, H) * Q).astype(int), l, r) for P, l, r in yaylar(lab)]
    o = bytearray(b"TU1"); [yaz(o, int(v)) for v in (W, H, len(pal))]; o += pal.round().clip(0, 255).astype(np.uint8).tobytes(); yaz(o, len(Y))
    kul = [[] for _ in range(n + 1)]
    for j, (P, l, r) in enumerate(Y):
        yaz(o, len(P)); onc = np.zeros(2, int)
        for q in P: yaz(o, zz(int(q[0] - onc[0]))); yaz(o, zz(int(q[1] - onc[1]))); onc = q
        if l: kul[l].append((j, 0))
        if r: kul[r].append((j, 1))
    yaz(o, n); poly = []
    for r in range(1, n + 1):
        bas = {}; uc = {}
        for j, t in kul[r]:
            P = Y[j][0]; a, b = tuple(P[0]), tuple(P[-1])
            if t: a, b = b, a
            bas.setdefault(a, []).append((j, t)); uc[(j, t)] = b
        don = []; kalan = set(kul[r])
        while kalan:
            e = next(iter(kalan)); ilk = None; h = []
            while True:
                P = Y[e[0]][0]; ilk = ilk or tuple(P[-1] if e[1] else P[0]); h.append(e); kalan.discard(e); bas[tuple(P[-1] if e[1] else P[0])].remove(e)
                if uc[e] == ilk: break
                e = bas[uc[e]][0]
            don.append(h)
        y, x = pos[r - 1]
        for v in (num[r], x * Q, y * Q, round(rad[r] * Q), len(don)): yaz(o, int(v))
        for h in don:
            yaz(o, len(h)); [yaz(o, j * 2 + t) for j, t in h]
        poly.append([np.vstack([Y[j][0][::-1] if t else Y[j][0] for j, t in h]) for h in don])
    # doğrulama: vektörden geri çizilen harita asıl haritayla aynı mı
    geri = np.zeros((H, W), np.int32)
    for r, ps in enumerate(poly, 1):
        m = np.zeros((H, W), np.uint8); cv2.fillPoly(m, [np.round((q / Q - .5) * 16).astype(np.int32) for q in ps], 1, shift=4); geri[(m > 0) & (geri == 0)] = r
    fark = (geri != lab).mean(); ic = all(geri[y, x] == r for r, (y, x) in enumerate(pos, 1))
    open(f"{CIK}/B{i:02d}.tual", "wb").write(o); from PIL import Image
    a = Image.open(f"{SON}/B{i:02d}_tam.png").convert("RGB"); a.save(f"{CIK}/B{i:02d}.webp", quality=91, method=6)
    a.resize((360, 526), Image.LANCZOS).save(f"{CIK}/k{i:02d}.webp", quality=80, method=6)
    cz = np.full((H, W), 255, np.uint8)
    for P, _, _ in Y: cv2.polylines(cz, [np.round(P / Q * 16).astype(np.int32)], False, 120, 2, cv2.LINE_AA, 4)
    Image.fromarray(cz).resize((360, 526), Image.LANCZOS).convert("RGB").save(f"{CIK}/c{i:02d}.webp", quality=75, method=6)
    from bolumler import B
    return dict(no=i, renk=len(pal), parca=n), (i, B[i - 1][0], len(Y), sum(len(y[0]) for y in Y), len(o) // 1024, os.path.getsize(f"{CIK}/B{i:02d}.webp") // 1024, f"fark %{fark*100:.2f}", "numaralar içeride" if ic else "NUMARA DIŞARIDA")

if __name__ == "__main__":
    os.makedirs(CIK, exist_ok=True); L = [int(x) for x in sys.argv[1:]] or list(range(1, 51)); R = []
    with Pool(4) as p:
        for b, r in p.imap(paketle, L): R.append(b); print(*r, flush=True)
    if len(L) == 50: json.dump(R, open(f"{CIK}/liste.json", "w"), separators=(",", ":")); print("toplam MB", round(sum(os.path.getsize(f"{CIK}/{f}") for f in os.listdir(CIK)) / 1e6, 1))
