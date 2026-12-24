"""Görsel -> boyama sayfası. Kullanım: seg2.py ad renk hedef_parca min_alan min_yaricap"""
import cv2, sys, time, numpy as np
from skimage import segmentation, measure
from scipy import ndimage as ndi

cv2.setNumThreads(1)
TON = np.float32([.8, 1, 1])   # numara seçiminde parlaklığın payı
LOOK = (.55, .35, .9)   # ışık-gölge payı, renk payı, fırça izi


def stats(lab, L):
    n = lab.max() + 1
    f = lab.ravel()
    area = np.bincount(f, minlength=n)
    mean = np.stack([np.bincount(f, L[..., c].ravel(), n) / np.maximum(area, 1) for c in range(3)], 1)
    return n, area, mean


def inner_radius(lab, n):
    b = segmentation.find_boundaries(lab, mode="inner")
    b[0] = b[-1] = 1; b[:, 0] = b[:, -1] = 1
    d = ndi.distance_transform_edt(~b)
    return b, d, np.concatenate([[0], ndi.maximum(d, lab, np.arange(1, n))])


def merge(lab, L, min_area, min_r):
    """Küçük veya ince parçayı rengi en yakın komşusuna katar."""
    for _ in range(25):
        lab = measure.label(lab, connectivity=1, background=-1)
        n, area, mean = stats(lab, L)
        _, _, r = inner_radius(lab, n)
        bad = (area < min_area) | (r < min_r); bad[0] = False
        if not bad.any(): return lab
        p = np.vstack([np.stack([lab[:, :-1].ravel(), lab[:, 1:].ravel()], 1),
                       np.stack([lab[:-1].ravel(), lab[1:].ravel()], 1)])
        p = p[p[:, 0] != p[:, 1]]
        p = np.unique(np.vstack([p, p[:, ::-1]]), axis=0)
        d = np.linalg.norm(mean[p[:, 0]] - mean[p[:, 1]], axis=1)
        p = p[np.lexsort((d, p[:, 0]))]
        f = np.unique(p[:, 0], return_index=True)[1]
        best = np.arange(n); best[p[f, 0]] = p[f, 1]
        m = np.arange(n)
        for i in np.argsort(area):
            if bad[i] and m[best[i]] == best[i]: m[i] = best[i]
        lab = m[lab]
    return measure.label(lab, connectivity=1, background=-1)


def ward(lab, L, target):
    """Hedef parça sayısına inene dek en az renk kaybettiren komşu çifti birleştirir."""
    import heapq
    lab = measure.label(lab, connectivity=1, background=-1)
    n, area, mean = stats(lab, L); area = area.astype(float)
    p = np.vstack([np.stack([lab[:, :-1].ravel(), lab[:, 1:].ravel()], 1), np.stack([lab[:-1].ravel(), lab[1:].ravel()], 1)])
    p = np.sort(p[p[:, 0] != p[:, 1]], 1); p, blen = np.unique(p, axis=0, return_counts=True)
    nb = [dict() for _ in range(n)]
    for (a, b), l in zip(p.tolist(), blen.tolist()): nb[a][b] = nb[b][a] = l
    ver = [0] * n; alive = [True] * n; par = np.arange(n)
    cost = lambda a, b: area[a] * area[b] / (area[a] + area[b]) * ((mean[a] - mean[b]) ** 2).sum() / nb[a][b] ** .5
    h = [(cost(a, b), a, b, 0, 0) for a, b in p.tolist()]; heapq.heapify(h); left = n - 1
    while left > target and h:
        _, a, b, va, vb = heapq.heappop(h)
        if not (alive[a] and alive[b] and ver[a] == va and ver[b] == vb): continue
        mean[a] = (mean[a] * area[a] + mean[b] * area[b]) / (area[a] + area[b]); area[a] += area[b]
        alive[b] = False; par[b] = a; ver[a] += 1; left -= 1
        for x, l in nb[b].items():
            nb[x].pop(b, None)
            if x != a: nb[a][x] = nb[x][a] = nb[a].get(x, 0) + l
        for x in nb[a]: heapq.heappush(h, (cost(a, x), a, x, ver[a], ver[x]))
    for i in range(n):
        r = i
        while par[r] != r: r = par[r]
        par[i] = r
    return measure.label(par[lab], connectivity=1, background=-1)


def clean(lab, num, L, c):
    """Yersiz leke: tek komşunun içinde kalan küçük parça, gerçekte komşusuna yakınsa ya da
    numarasının rengi kendi rengini tutmuyorsa komşusuna katılır."""
    n, area, mean = stats(lab, L); m = np.arange(n)
    p = np.vstack([np.stack([lab[:, :-1].ravel(), lab[:, 1:].ravel()], 1), np.stack([lab[:-1].ravel(), lab[1:].ravel()], 1)])
    p = np.unique(np.sort(p[p[:, 0] != p[:, 1]], 1), axis=0)
    nb = [[] for _ in range(n)]
    for a, b in p.tolist(): nb[a].append(b); nb[b].append(a)
    for i in range(1, n):
        if len(nb[i]) != 1 or area[i] > 6000: continue
        j = nb[i][0]; real = np.linalg.norm(mean[i] - mean[j]); err = np.linalg.norm(mean[i] - c[num[i]])
        if real < 13 or err > .55 * real: m[i] = j
    return num[m][lab], int((m != np.arange(n)).sum())


def nearest(mean, c):
    return np.argmin(((mean[:, None] - c[None]) ** 2).sum(2), 1)


def smooth(num_img, k, sigma):
    """Renk haritasının kenarlarını yuvarlatır: her rengin bulanık maskesinde en güçlü olan kazanır."""
    best = np.full(num_img.shape, -1, np.float32); out = np.zeros(num_img.shape, np.int32)
    for i in range(k):
        g = cv2.GaussianBlur((num_img == i).astype(np.float32), (0, 0), sigma)
        w = g > best; best[w] = g[w]; out[w] = i
    return out


def paint(src, lab, num, palL, detail, chroma, brush, edge):
    """Boyanmış görünüm: palet rengi + ölçülü ışık-gölge + fırça izi + ince boya kenarı.
    detail/chroma: özgün resimden geçen pay (0 düz boya, 1 fotoğrafın kendisi)."""
    S = cv2.cvtColor(src.astype(np.float32) / 255, cv2.COLOR_BGR2LAB)
    soft = cv2.bilateralFilter(S, 9, 12, 7)
    n, _, mean = stats(lab, soft)
    flat = palL[num][lab]
    dif = soft - flat                              # bölge ortalamasına değil palete göre fark
    lim = np.array([26, 22, 22], np.float32)
    dif = lim * np.tanh(dif / lim)                 # aşırı farkı yumuşak sınırla
    out = flat + dif * np.array([detail, chroma, chroma], np.float32)
    if brush:                                      # yöne duyarlı fırça izi
        g = np.random.default_rng(9).normal(size=lab.shape).astype(np.float32)
        yon = (np.arange(n) * 7919 % 4)[lab]; t = np.zeros(lab.shape, np.float32)
        for i, ac in enumerate((20, 65, 110, 155)):     # her parçaya kendi fırça yönü
            K = np.zeros((31, 31), np.float32); r = np.deg2rad(ac)
            cv2.line(K, (int(15 - 13 * np.cos(r)), int(15 - 13 * np.sin(r))), (int(15 + 13 * np.cos(r)), int(15 + 13 * np.sin(r))), 1, 2, cv2.LINE_AA)
            f = cv2.filter2D(cv2.GaussianBlur(g, (0, 0), 1), -1, K / K.sum()); f /= f.std(); t[yon == i] = f[yon == i]
        out[..., 0] += brush * t
    line = cv2.GaussianBlur(edge.astype(np.float32), (0, 0), 1.0) * 1.6
    out[..., 0] -= 6 * np.clip(line, 0, 1)
    out[..., 0] = out[..., 0].clip(0, 100)
    return (cv2.cvtColor(out.astype(np.float32), cv2.COLOR_LAB2BGR).clip(0, 1) * 255).astype(np.uint8)


def build(name, k, target, min_area, min_r):
    t = time.time()
    src = cv2.resize(cv2.imread(f"art/{name}.png"), (1248, 1824), interpolation=cv2.INTER_LANCZOS4)
    H, W = src.shape[:2]
    small = cv2.pyrMeanShiftFiltering(cv2.resize(src, (W // 2, H // 2), interpolation=cv2.INTER_AREA), 7, 11)
    L = cv2.cvtColor(cv2.resize(small, (W, H)).astype(np.float32) / 255, cv2.COLOR_BGR2LAB) * np.float32([1, 1.4, 1.4])
    cv2.setRNGSeed(1)
    K0 = max(40, k + 12)                                   # önce ince böl
    _, _, c = cv2.kmeans(L.reshape(-1, 3)[::9], K0, None, (3, 30, .4), 2, cv2.KMEANS_PP_CENTERS)
    q = np.zeros((H, W), np.int32)
    for y in range(0, H, 128): q[y:y + 128] = nearest(L[y:y + 128].reshape(-1, 3), c).reshape(-1, W)
    lab = merge(smooth(q, K0, 1.6), L, min_area // 3, min_r * .6)
    lab = merge(ward(lab, L, target), L, min_area, min_r)
    # palet: son parçaların renklerinden, alan ağırlıklı
    n, area, mean = stats(lab, L)
    w = np.maximum(1, (area[1:] ** .5 / 12)).astype(int)
    _, _, c = cv2.kmeans(np.repeat(mean[1:], w, 0).astype(np.float32), k, None, (3, 60, .1), 8, cv2.KMEANS_PP_CENTERS)
    c = c[np.argsort(c[:, 0])[::-1]]
    num = nearest(mean * TON, c * TON)
    lab = merge(smooth(num[lab], k, 2.0), L, min_area, min_r)    # aynı numaralı komşular tek parça, kenarlar yuvarlak
    n, area, mean = stats(lab, L)
    num = nearest(mean * TON, c * TON)
    q, temiz = clean(lab, num, L, c)
    lab = measure.label(q, connectivity=1, background=-1); n, area, mean = stats(lab, L)
    num = np.zeros(n, int); num[lab.ravel()] = q.ravel()     # numara korunur
    used = np.unique(num[1:])
    remap = {u: i for i, u in enumerate(used)}; num = np.array([remap.get(x, 0) for x in num]); k = len(used)
    b, dist, rad = inner_radius(lab, n)
    pos = ndi.maximum_position(dist, lab, np.arange(1, n))
    edge = lab != np.roll(lab, 1, 0); edge |= lab != np.roll(lab, 1, 1); edge[0] = edge[:, 0] = 0
    line = cv2.GaussianBlur(edge.astype(np.float32), (0, 0), .8); line = np.clip(line * 1.7, 0, 1)[..., None]
    page = (255 * (1 - line) + 95 * line).astype(np.uint8)
    page = np.repeat(page, 3, 2) if page.shape[2] == 1 else page
    for i in range(1, n):
        s = str(num[i] + 1); fs = float(np.clip(rad[i] / 24, .3, 1.3))
        (w, h), _ = cv2.getTextSize(s, 0, fs, 1); y, x = map(int, pos[i - 1])
        cv2.putText(page, s, (x - w // 2, y + h // 2), 0, fs, (50, 50, 50), 1 if fs < .9 else 2, cv2.LINE_AA)
    S = cv2.cvtColor(src.astype(np.float32) / 255, cv2.COLOR_BGR2LAB)
    pn = num[lab].ravel(); cnt = np.bincount(pn, minlength=k)
    palL = np.stack([np.bincount(pn, S[..., j].ravel(), k) / cnt for j in range(3)], 1).astype(np.float32)
    palL[:, 1:] *= 1.12                                    # ortalama almak rengi soldurur, geri ver
    pal = [cv2.cvtColor(palL[i][None, None], cv2.COLOR_LAB2BGR)[0, 0].clip(0, 1) * 255 for i in range(k)]
    full = paint(src, lab, num, palL, *LOOK, edge)
    np.savez_compressed(f"out/{name}_lab.npz", lab=lab, num=num, palL=palL, edge=edge)
    done = np.random.default_rng(5).permutation(k)[:int(k * .62)]
    sel = next(i for i in range(k) if i not in done and (num[1:] == i).sum() > 2)
    m = np.isin(num, done)[lab]
    half = page.copy(); half[m] = full[m]
    s = (num[lab] == sel) & ~edge; yy, xx = np.mgrid[:H, :W]           # seçili numaranın parçaları taranır
    chk = s & (((yy // 9 + xx // 9) % 2) == 0) & (half.min(2) > 200); half[chk] = (225, 208, 190)
    cv2.imwrite(f"out/{name}_bos.png", page); cv2.imwrite(f"out/{name}_yari.png", half); cv2.imwrite(f"out/{name}_tam.png", full)
    np.savez_compressed(f"out/{name}.npz", pal=np.array(pal), done=done, sel=sel, n=n - 1, k=k,
                        area=area[1:], rad=rad[1:])
    print(name, "temizlenen leke", temiz, "renk", k, "parça", n - 1, "en küçük alan", area[1:].min(), "en küçük yarıçap", round(rad[1:].min(), 1),
          "sn", round(time.time() - t), flush=True)


if __name__ == "__main__":
    import os; os.makedirs("out", exist_ok=True)
    build(sys.argv[1], *map(int, sys.argv[2:6]))
