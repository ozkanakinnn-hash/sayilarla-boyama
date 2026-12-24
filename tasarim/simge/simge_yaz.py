from PIL import Image,ImageDraw
import cv2,numpy as np,sys
R='/home/user/sayilarla-boyama/'; RS=R+'app/src/main/res/'; A=Image.open(sys.argv[1]).convert('RGB'); A.save(R+'iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/icon.png'); a=np.array(A)
k=790; b=cv2.resize(a,(k,k),interpolation=cv2.INTER_AREA); o=(1024-k)//2; f=Image.fromarray(cv2.copyMakeBorder(b,o,o,o,o,cv2.BORDER_REPLICATE))
for d,z in dict(mdpi=1,hdpi=1.5,xhdpi=2,xxhdpi=3,xxxhdpi=4).items(): A.resize((int(48*z),)*2,Image.LANCZOS).save(RS+f'mipmap-{d}/ic_launcher.png'); f.resize((int(108*z),)*2,Image.LANCZOS).save(RS+f'drawable-{d}/ic_foreground.png')
v=f.crop((171,171,853,853)).resize((420,420)); m=Image.new('L',(420,420)); ImageDraw.Draw(m).ellipse((0,0,419,419),fill=255)
def yuv(s): q=Image.new('L',(s*3,)*2,0); ImageDraw.Draw(q).rounded_rectangle((0,0,s*3-1,s*3-1),int(s*3*.225),fill=255); return A.resize((s,s),Image.LANCZOS),q.resize((s,s))
c=Image.new('RGB',(1130,460),(226,230,238)); x,q=yuv(420); c.paste(x,(20,20),q); c.paste(v,(470,20),m); x,q=yuv(180); c.paste(x,(930,20),q); x,q=yuv(90); c.paste(x,(930,230),q); x,q=yuv(60); c.paste(x,(1040,230),q); c.save('out/logo_son.png')
