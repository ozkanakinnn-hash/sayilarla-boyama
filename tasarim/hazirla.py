"""Arayüz görselleri: yarı boyanmış sayfalar ve küçük resimler"""
import numpy as np, cv2, json, sys
sys.path.insert(0,'..')
def yari(i, pay, ad, tohum=5, secim=True):
    d=np.load(f'../son/B{i:02d}.npz'); lab,num,k=d['lab'],d['num'],int(d['k'])
    pg=cv2.imread(f'../son/B{i:02d}_bos.png'); fl=cv2.imread(f'../son/B{i:02d}_tam.png')
    s=np.random.default_rng(tohum).permutation(k); done=set(s[:int(k*pay)].tolist())
    kalan=[x for x in range(k) if x not in done]; sel=max(kalan,key=lambda x:min((num[1:]==x).sum(),8)*1.0-abs(x-k*.35)*.1) if kalan else -1
    ids=np.where(num==sel)[0]; ids=ids[ids>0]; yap=ids[:len(ids)//2]
    m=np.isin(num,list(done))[lab]|np.isin(lab,yap); o=pg.copy(); o[m]=fl[m]
    if secim and sel>=0:
        yy,xx=np.mgrid[:lab.shape[0],:lab.shape[1]]; c=(num[lab]==sel)&~m&(((yy//10+xx//10)%2)==0)&(o.min(2)>200); o[c]=(238,205,196)
    cv2.imwrite(f'img/{ad}.jpg',o,[1,90])
    say=[int((num[1:]==x).sum()) for x in range(k)]
    return dict(k=k,n=int(d['n']),sel=int(sel),done=[int(x) for x in done],pal=d['pal'].round().astype(int).tolist(),
        sel_yap=len(yap),sel_top=len(ids),yuzde=round(100*len([1 for r in range(1,len(num)) if num[r] in done or r in yap])/int(d['n'])))
if __name__=='__main__':
    import os; os.makedirs('img',exist_ok=True); C=int(sys.argv[1])
    from bolumler import B
    for i in range(1,13):
        for t in('tam','bos'):
            p=f'../son/B{i:02d}_{t}.png'
            if os.path.exists(p): cv2.imwrite(f'img/{i}_{t}.jpg',cv2.resize(cv2.imread(p),(416,608),interpolation=cv2.INTER_AREA),[1,88])
    out=dict(cur=C,ana=yari(C,.55,'ana',secim=False),oyun=yari(C,.62,'oyun'),ad=[b[0] for b in B])
    for t in('tam','bos'): cv2.imwrite(f'img/cur_{t}.jpg',cv2.imread(f'../son/B{C:02d}_{t}.png'),[1,88])
    json.dump(out,open('veri.json','w'),ensure_ascii=False)
