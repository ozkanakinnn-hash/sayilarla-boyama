"""Örnek elle onarım (22 Beyaz at): sağlam toynağı kopyalar, döndürür, öteki bacağın ucuna arkada kalacak maskeyle ekler.
Kullanım: python3 el_at.py [açı ölçek x y]   (noktalar 2x büyütülmüş kırpıntıda; kullanılan: -50 .88 340 487)"""
import cv2, numpy as np, sys
src=cv2.imread('eski/onar_once/B22.png'); K=4; ox,oy,w,h=130,640,430,400
big=cv2.resize(src[oy:oy+h,ox:ox+w],(w*K,h*K),interpolation=cv2.INTER_CUBIC).astype(np.float32); f=K/2   # noktalar 2x kırpıntıda
def mask(p,yum=2.0):
    m=np.zeros(big.shape[:2],np.uint8); q=np.array(p,np.float32)*f
    # köşeleri yuvarla
    s=[]; n=len(q)
    for i in range(n):
        a,b,c,d=q[i-1],q[i],q[(i+1)%n],q[(i+2)%n]
        for t in np.linspace(0,1,12,endpoint=False): s.append(.5*((2*b)+(-a+c)*t+(2*a-5*b+4*c-d)*t*t+(-a+3*b-3*c+d)*t**3))
    cv2.fillPoly(m,[np.round(s).astype(np.int32)],255,cv2.LINE_AA); return cv2.GaussianBlur(m.astype(np.float32)/255,(0,0),yum)[...,None]
TOY=[(425,500),(450,470),(470,464),(497,456),(535,458),(554,482),(549,520),(528,560),(495,592),(455,597),(436,585),(428,562),(418,540)]
SOL=[(290,380),(345,390),(358,425),(369,460),(371,492),(350,496),(333,492),(314,487),(299,477),(287,453),(286,420)]
ON=[(366,295),(385,268),(410,240),(500,240),(480,290),(445,330),(428,400),(432,440),(450,462),(497,456),(535,458),(554,482),(549,520),(528,560),(495,592),(455,597),(436,585),(428,562),(395,566),(368,550),(358,520),(366,480),(370,420),(372,350)]
aci,olcek,hx,hy=map(float,(sys.argv[1:]+[-62,.88,338,478][len(sys.argv)-1:])[:4])
M=cv2.getRotationMatrix2D((445*f,512*f),aci,olcek); M[0,2]+=(hx-445)*f; M[1,2]+=(hy-512)*f
S=(big.shape[1],big.shape[0]); parca=cv2.warpAffine(big,M,S,flags=cv2.INTER_CUBIC); pm=cv2.warpAffine(mask(TOY),M,S)[...,None]
parca=np.clip((parca-60)*.9+52,0,255)                      # arkadaki toynak biraz koyu
on=np.maximum(mask(ON,2.0),mask(SOL,5.0)); a=pm*(1-on); out=big*(1-a)+parca*a
kucuk=cv2.resize(out,(w,h),interpolation=cv2.INTER_AREA); al=cv2.resize(a,(w,h),interpolation=cv2.INTER_AREA)
res=src.copy(); m=(cv2.dilate(al,np.ones((3,3)))>0.004)[...,None]; res[oy:oy+h,ox:ox+w]=np.where(m,kucuk.round().clip(0,255),src[oy:oy+h,ox:ox+w]).astype(np.uint8)
cv2.imwrite('onar/22_el.png',res)
c=[cv2.resize(x[oy+80:oy+340,ox+60:ox+330],None,fx=3,fy=3,interpolation=cv2.INTER_CUBIC) for x in (src,res)]; cv2.imwrite('out/at.jpg',np.hstack(c))
