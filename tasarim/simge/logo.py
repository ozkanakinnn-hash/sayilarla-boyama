import os,sys,numpy as np,cv2
from multiprocessing import Pool
sys.path.insert(0,'/tmp/claude-0/s/558925115080/scratchpad'); import seri,seg2 as S
# no: (bölüm, x, y, kenar) 832x1216 uzayında; renk, parça
A={91:(12,205,120,440,16,62),92:(30,215,230,430,16,60),93:(44,175,60,470,16,70),94:(3,330,20,480,14,60),95:(1,60,150,700,14,60),96:(5,190,60,470,16,70),97:(50,170,40,500,20,90),98:(28,130,250,360,16,70)}
T=1200
for a,(b,n,r) in {71:(91,26,11),72:(92,24,11),76:(96,26,11),77:(97,30,11),73:(93,30,11)}.items(): A[a]=A[b][:4]+(r,n)
def f(i):
    os.chdir('/tmp/claude-0/s/558925115080/scratchpad'); b,x,y,k,r,n=A[i]
    a=cv2.imread(f'art/B{b:02d}.png'); a=a[y:y+k,x:x+k]; os.chdir('logo'); cv2.imwrite(f'art/B{i}.png',a)
    seri.H=seri.W=T; seri.HEDEF=lambda _:(r,n); seri.ALAN=lambda _:2600 if i>90 else 9000; seri.YAR=lambda _:13 if i>90 else 22; seri.PORTRE={97,77}; seri.B=[('x','')]*100; seri.GOZ={}; cv2.setNumThreads(1); seri.isle(i)
if __name__=='__main__':
    with Pool(4) as p: p.map(f,[int(x) for x in sys.argv[1:]] or list(A))
