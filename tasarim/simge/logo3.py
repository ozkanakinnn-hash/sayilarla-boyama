import numpy as np,cv2,sys
from PIL import Image,ImageDraw,ImageFont
import seg2 as S
F='font/Gabarito%5Bwght%5D.ttf'; T=1200
def zemin(ince):                                   # tilkinin çevresi: üst ve sol kenara değen gri-mavi parçalar
    d=np.load(f'logo/son/B{ince}.npz'); lab,nm,pal=d['lab'],d['num'],d['pal']; al=set(np.unique(np.r_[lab[0],lab[:300,0],lab[:260,-1]]).tolist())
    z=[r for r in range(1,len(nm)) if (np.ptp(pal[nm[r]])<62) and (r in al)]; m=np.isin(lab,z); 
    return cv2.morphologyEx(m.astype(np.uint8),cv2.MORPH_CLOSE,np.ones((9,9)))>0
def yap(kaba,ince,es,num,renk=None,ink=(36,46,122),kagit=(252,249,242),kalin=12,sig=7,yer=None):
    d=np.load(f'logo/son/B{kaba}.npz'); lab=S.smooth(d['lab'],len(d['num']),sig); nm=d['num']; n=len(nm)
    a=np.array(Image.open(f'logo/son/B{ince}_tam.png').convert('RGB')).astype(np.float32)
    if renk:
        z=cv2.GaussianBlur(zemin(ince).astype(np.float32),(0,0),1.5)[...,None]; g=cv2.cvtColor(a.astype(np.uint8),cv2.COLOR_RGB2GRAY).astype(np.float32); g=(g-cv2.GaussianBlur(g,(0,0),40))[...,None]
        yy=np.linspace(0,1,T)[:,None,None]; a=a*(1-z)+(np.array(renk[0])*(1-yy)+np.array(renk[1])*yy+g*1.2)*z
    xx=np.tile(np.arange(T),(T,1))/T; area=np.bincount(lab.ravel(),minlength=n); ort=np.bincount(lab.ravel(),xx.ravel(),n)/np.maximum(1,area); bos=ort>es; bos[0]=False; m=bos[lab]
    e=np.zeros((T,T),np.uint8); e[:-1]|=(lab[:-1]!=lab[1:])&(m[:-1]|m[1:]); e[:,:-1]|=(lab[:,:-1]!=lab[:,1:])&(m[:,:-1]|m[:,1:])
    e=cv2.dilate(e,cv2.getStructuringElement(cv2.MORPH_ELLIPSE,(kalin,kalin))); e=cv2.GaussianBlur(e.astype(np.float32),(0,0),1.8)[...,None].clip(0,1)
    mm=cv2.GaussianBlur(m.astype(np.float32),(0,0),1.2)[...,None]; o=a*(1-mm)+np.array(kagit)*mm; o=o*(1-e)+np.array(ink)*e
    im=Image.fromarray(o.clip(0,255).astype(np.uint8)); g=ImageDraw.Draw(im); _,dist,rad=S.inner_radius(lab,n)
    from scipy import ndimage as ndi; pos=ndi.maximum_position(dist,lab,np.arange(1,n))
    for r in sorted([r for r in range(1,n) if bos[r]],key=lambda r:-rad[r])[:num]:
        ft=ImageFont.truetype(F,int(min(240,rad[r]*1.35))); ft.set_variation_by_axes([700]); y,x=pos[r-1]; g.text((x,y),str(nm[r]+1),font=ft,fill=ink,anchor='mm')
    return im.resize((1024,1024),Image.LANCZOS)
K=[('1',yap(71,91,.5,3,((20,118,122),(10,74,92)))),('2',yap(71,91,.5,3,((43,63,208),(28,38,140)))),('3',yap(76,96,.52,3)),('4',yap(96,96,.52,2,kalin=9,sig=3))]
c=Image.new('RGB',(4*420+20,560),(226,230,238)); g=ImageDraw.Draw(c); ft=ImageFont.truetype(F,40)
def yuv(im,s): m=Image.new('L',(s*3,)*2,0); ImageDraw.Draw(m).rounded_rectangle((0,0,s*3-1,s*3-1),int(s*3*.225),fill=255); return im.resize((s,s),Image.LANCZOS),m.resize((s,s))
for j,(ad,im) in enumerate(K):
    im.save(f'logo/f{ad}.png'); x=20+j*420
    a,m=yuv(im,380); c.paste(a,(x,20),m); a,m=yuv(im,100); c.paste(a,(x+280,435),m); g.text((x+6,440),ad,font=ft,fill=(27,26,34))
c.save('out/logo_aday.png')
