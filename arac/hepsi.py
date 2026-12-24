import numpy as np, glob
from PIL import Image, ImageDraw, ImageFont
from bolumler import B
import os
G=glob.glob("ui/node_modules/**/*gabarito*latin-ext*",recursive=True); F="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
import ekran; F=ekran.F
w,h,b,al,ks=360,526,24,74,150
W=b+10*(w+b); H=ks+5*(h+al+b)
c=Image.new("RGB",(W,H),"white"); g=ImageDraw.Draw(c); f=lambda s:ImageFont.truetype(F,s)
son=[np.load(f"son/B{i:02d}.npz") for i in range(1,51)]; k=[int(d["k"]) for d in son]; n=[int(d["n"]) for d in son]
g.text((b,30),"İlk 50 bölüm",font=f(64),fill=(27,26,34)); t=f"{k[0]} renk ve {n[0]} parçadan, {k[-1]} renk ve {n[-1]} parçaya"
g.text((W-b,52),t,font=f(38),fill=(43,63,208),anchor="ra")
m=Image.new("L",(w*2,h*2),0); ImageDraw.Draw(m).rounded_rectangle((0,0,w*2-1,h*2-1),36,fill=255); m=m.resize((w,h))
for i in range(50):
    x=b+i%10*(w+b); y=ks+i//10*(h+al+b)
    c.paste(Image.open(f"son/B{i+1:02d}_tam.png").convert("RGB").resize((w,h),Image.LANCZOS),(x,y),m)
    g.text((x+4,y+h+8),f"{i+1}. {B[i][0]}",font=f(27),fill=(27,26,34)); g.text((x+4,y+h+42),f"{k[i]} renk, {n[i]} parça",font=f(22),fill=(105,100,115))
c.save("out/50_bolum.jpg",quality=90); print(c.size, "azalan:",[i+2 for i in range(49) if n[i+1]<n[i]])
