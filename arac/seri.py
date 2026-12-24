"""50 bölümü sırayla boyama sayfasına çevirir. Parça ve renk sayısı bölümle birlikte artar:
hedefin biraz üstünde böler, sonra en küçük parçaları katarak tam sayıya iner."""
import sys, os, time, numpy as np, cv2
from skimage import measure
from scipy import ndimage as ndi
import seg2 as S
from bolumler import B
A = [1, 12, 20, 30, 40, 50]                      # onaylanan numunelerin yeri
HEDEF = lambda i: (round(np.interp(i, A, [16, 22, 28, 34, 40, 48])), round(np.interp(i, A, [89, 217, 362, 521, 655, 971])))
ALAN = lambda i: np.interp(i, A, [1500, 800, 500, 330, 240, 170]); YAR = lambda i: np.interp(i, A, [9, 7, 6, 5, 4, 4])
PORTRE = {45, 50}
H, W = 1824, 1248
GOZ = {5: [(478, 440, 27, 41), (688, 420, 50, 40)]}     # küçük diye silinen gözler: elips (x, y, yarıçaplar)

def goz(i, q, L, c):
    """Göz içini açık ve koyu iki renkle yeniden böler; bebek küçük olsa da kalır."""
    q = q.copy(); yy, xx = np.mgrid[:H, :W]; D = int(np.argmin(c[:, 0]))
    for x, y, rx, ry in GOZ[i]:
        m = ((xx - x) / rx) ** 2 + ((yy - y) / ry) ** 2 < 1; koyu = (cv2.GaussianBlur(L[..., 0], (0, 0), 1.5) < 32) & m
        ir = m & ~koyu; j = int(np.argmin(np.abs(c - np.median(L[ir], 0)).sum(1))); q[ir] = j; q[koyu] = D
        lab = measure.label(np.where(m, q, -1), connectivity=1, background=-1)   # kırıntılar öteki renge
        for r in range(1, lab.max() + 1):
            p = lab == r
            if p.sum() < 250: q[p] = D if q[p][0] == j else j
    return q

def komsu(lab):
    p = np.vstack([np.stack([lab[:, :-1].ravel(), lab[:, 1:].ravel()], 1), np.stack([lab[:-1].ravel(), lab[1:].ravel()], 1)])
    p = np.unique(np.sort(p[p[:, 0] != p[:, 1]], 1), axis=0); nb = {}
    for a, b in p.tolist(): nb.setdefault(a, []).append(b); nb.setdefault(b, []).append(a)
    return nb

def etiket(q, L):
    lab = measure.label(q, connectivity=1, background=-1); n, area, mean = S.stats(lab, L)
    num = np.zeros(n, int); num[lab.ravel()] = q.ravel(); return lab, num, n, area, mean

def kirp(q, L, N):
    """Fazla parçaları küçükten başlayarak en yakın renkli komşusuna katar."""
    for _ in range(40):
        lab, num, n, area, mean = etiket(q, L); d = n - 1 - N
        if d <= 0: return q
        nb = komsu(lab); m = num.copy(); kilit = set(); k = 0
        for i in (np.argsort(area[1:]) + 1).tolist():
            if k >= max(1, d * 2 // 3): break
            if i in kilit: continue
            j = min(nb[i], key=lambda x: ((mean[x] - mean[i]) ** 2).sum()); m[i] = num[j]; kilit |= {i, *nb[i]}; k += 1
        q = m[lab]
    return q

def isle(i):
    t = time.time(); k, N = HEDEF(i); src = cv2.resize(cv2.imread(f"art/B{i:02d}.png"), (W, H), interpolation=cv2.INTER_LANCZOS4)
    small = cv2.pyrMeanShiftFiltering(cv2.resize(src, (W // 2, H // 2), interpolation=cv2.INTER_AREA), 7, 11)
    L0 = cv2.cvtColor(cv2.resize(small, (W, H)).astype(np.float32) / 255, cv2.COLOR_BGR2LAB); L = L0 * np.float32([1, 1.4, 1.4])
    ten = None
    if i in PORTRE:                              # ten: ara tonlar korunur
        a, b = L0[..., 1], L0[..., 2]; ten = ((a > 4) & (a < 32) & (b > 2) & (b < 34) & (L0[..., 0] > 38)).astype(np.uint8)
        ten = cv2.morphologyEx(ten, cv2.MORPH_OPEN, np.ones((9, 9), np.uint8)).astype(bool)
    cv2.setRNGSeed(1); K0 = max(44, k + 14)
    _, _, c = cv2.kmeans(L.reshape(-1, 3)[::9], K0, None, (3, 30, .4), 2, cv2.KMEANS_PP_CENTERS)
    if ten is not None:
        _, _, ct = cv2.kmeans(L[ten][::5], 26, None, (3, 30, .3), 2, cv2.KMEANS_PP_CENTERS); c = np.vstack([c, ct])
    q0 = np.zeros((H, W), np.int32)
    for y in range(0, H, 128): q0[y:y + 128] = S.nearest(L[y:y + 128].reshape(-1, 3), c).reshape(-1, W)
    q0 = S.smooth(q0, len(c), 1.6); hedef, alan, yar, kk = N * 1.6, ALAN(i), YAR(i), k; en = None
    for dene in range(5):
        lab = S.merge(q0, L, alan / 3, yar * .6); ham = lab.max()
        lab = S.merge(S.ward(lab, L, int(hedef)), L, alan, yar)
        n, area, mean = S.stats(lab, L); w = np.maximum(1, area[1:] ** .5 / 12).astype(int)
        if ten is not None:
            tp = np.bincount(lab.ravel(), ten.ravel(), n)[1:] / area[1:] > .6; w = np.where(tp, w * 4, w)
        cv2.setRNGSeed(1)
        _, _, c = cv2.kmeans(np.repeat(mean[1:], w, 0).astype(np.float32), kk, None, (3, 60, .1), 8, cv2.KMEANS_PP_CENTERS)
        c = c[np.argsort(c[:, 0])[::-1]]; num = S.nearest(mean * S.TON, c * S.TON)
        lab = S.merge(S.smooth(num[lab], kk, 2.0), L, alan, yar); n, area, mean = S.stats(lab, L)
        num = S.nearest(mean * S.TON, c * S.TON); q, leke = S.clean(lab, num, L, c)
        n1 = etiket(q, L)[2] - 1; u = len(np.unique(q))
        if n1 >= N and (en is None or (abs(u - k), n1) < en[0]): en = ((abs(u - k), n1), kirp(q, L, N), c)
        if N <= n1 <= N * 1.2 and u == k: break
        if n1 < N: 
            if hedef > ham * .9: alan *= .7; yar = max(3.2, yar * .85)
            hedef *= min(1.8, N / n1 * 1.12)
        elif n1 > N * 1.2: hedef *= max(.6, N * 1.08 / n1)
        kk += k - u
    if en is None: en = ((0, 0), q, c)
    if i in GOZ:                                 # gözler eklenince de toplam hedefte kalsın
        for m_ in range(12):
            g_ = goz(i, kirp(en[1], L, N - m_), L, en[2]); l_ = S.merge(etiket(g_, L)[0], L, 300, 0)
            say = np.zeros((l_.max() + 1, len(en[2])), int); np.add.at(say, (l_.ravel(), g_.ravel()), 1); g_ = say.argmax(1)[l_]
            if etiket(g_, L)[2] - 1 <= N: break
        en = (en[0], g_, en[2])
    q = en[1]; used = np.unique(q); q = np.searchsorted(used, q); k = len(used)
    lab, num, n, area, mean = etiket(q, L); num[0] = 0
    _, dist, rad = S.inner_radius(lab, n); pos = np.array(ndi.maximum_position(dist, lab, np.arange(1, n)))
    edge = lab != np.roll(lab, 1, 0); edge |= lab != np.roll(lab, 1, 1); edge[0] = edge[:, 0] = 0
    SL = cv2.cvtColor(src.astype(np.float32) / 255, cv2.COLOR_BGR2LAB); pn = q.ravel(); cnt = np.bincount(pn, minlength=k)
    palL = np.stack([np.bincount(pn, SL[..., j].ravel(), k) / cnt for j in range(3)], 1).astype(np.float32); palL[:, 1:] *= 1.12
    full = S.paint(src, lab, num, palL, *S.LOOK, edge)
    if ten is not None:
        yum = S.paint(src, lab, num, palL, .75, .7, .5, edge & False)
        m = cv2.GaussianBlur(ten.astype(np.float32), (0, 0), 4)[..., None]; full = (full * (1 - m) + yum * m).astype(np.uint8)
    line = np.clip(cv2.GaussianBlur(edge.astype(np.float32), (0, 0), .8) * 1.7, 0, 1)[..., None]
    page = np.repeat((255 * (1 - line) + 95 * line).astype(np.uint8), 3, 2)
    for r in range(1, n):
        s = str(num[r] + 1); fs = float(np.clip(rad[r] / 24, .3, 1.3)); (w_, h_), _ = cv2.getTextSize(s, 0, fs, 1); y, x = map(int, pos[r - 1])
        cv2.putText(page, s, (x - w_ // 2, y + h_ // 2), 0, fs, (50, 50, 50), 1 if fs < .9 else 2, cv2.LINE_AA)
    pal = np.array([cv2.cvtColor(p[None, None], cv2.COLOR_LAB2RGB)[0, 0].clip(0, 1) * 255 for p in palL])
    cv2.imwrite(f"son/B{i:02d}_bos.png", page); cv2.imwrite(f"son/B{i:02d}_tam.png", full)
    np.savez_compressed(f"son/B{i:02d}.npz", lab=lab.astype(np.int32), num=num, pal=pal, pos=pos, rad=rad, k=k, n=n - 1)
    print(f"{i:2d} {B[i-1][0]:20s} renk {k} (hedef {HEDEF(i)[0]}) parça {n-1} (hedef {N}) en küçük alan {area[1:].min()} deneme {dene+1} sn {time.time()-t:.0f}", flush=True)

if __name__ == "__main__":
    os.makedirs("son", exist_ok=True)
    for i in ([int(x) for x in sys.argv[1:]] or range(1, 51)):
        while not os.path.exists(f"art/B{i:02d}.png"): time.sleep(10)
        if os.path.exists(f"son/B{i:02d}.npz") and len(sys.argv) < 2: continue
        try: isle(i)
        except Exception as e: print(i, "HATA", repr(e), flush=True)
    print("SERI BITTI", flush=True)
