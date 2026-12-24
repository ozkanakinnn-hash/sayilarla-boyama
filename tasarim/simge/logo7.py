exec(open('logo4.py').read().split("def ids")[0])
d=dict(np.load('logo/son/B77.npz')); lab=d['lab'].copy(); num=list(d['num'])
def birles(hedef,*k):
    for x in k: lab[lab==x]=hedef
birles(23,19); birles(6,17)                     # saçtaki küçük gölgeler büyük parçaya katılır: az ve kalın çizgi
from scipy import ndimage as ndi
lab[(lab==10)&(np.arange(T)[None,:]>800)]=6
d['lab']=lab; d['num']=np.array(num); np.savez('logo/son/B74.npz',**d)
V=[('A',{8,6,15,23,26}),('B',{7,8,6,15,23,26}),('C',{7,8,6,15,23,26,28,25})]
c=Image.new('RGB',(3*500+20,700),(226,230,238)); g=ImageDraw.Draw(c); ft=ImageFont.truetype(F,40)
def yuv(im,s): m=Image.new('L',(s*3,)*2,0); ImageDraw.Draw(m).rounded_rectangle((0,0,s*3-1,s*3-1),int(s*3*.225),fill=255); return im.resize((s,s),Image.LANCZOS),m.resize((s,s))
for j,(ad,b) in enumerate(V):
    im=yap(74,97,9,4,bosla=b,kalin=11,sig=6); im.save(f'logo/q{ad}.png'); x=20+j*500
    a,m=yuv(im,470); c.paste(a,(x,20),m); a,m=yuv(im,120); c.paste(a,(x+350,530),m); a,m=yuv(im,60); c.paste(a,(x+250,590),m); g.text((x+6,540),ad,font=ft,fill=(27,26,34))
c.save('out/k.png')
