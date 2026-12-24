import re
s=open('logo3.py').read(); s=s[:s.index("K=[")]
s=s.replace("def yap(kaba,ince,es,num,","def yap(kaba,ince,es,num,boya=(),bosla=(),").replace("bos[0]=False;","bos[0]=False\n    for r in boya: bos[r]=False\n    for r in bosla: bos[r]=True\n   ")
exec(s)
def ids(kaba):
    d=np.load(f'logo/son/B{kaba}.npz'); lab=d['lab']; im=Image.open('logo/son/B96_tam.png').convert('RGB'); a=np.array(im); e=np.zeros(lab.shape,bool); e[:-1]|=lab[:-1]!=lab[1:]; e[:,:-1]|=lab[:,:-1]!=lab[:,1:]; a[cv2.dilate(e.astype(np.uint8),np.ones((4,4)))>0]=(0,255,255); im=Image.fromarray(a); g=ImageDraw.Draw(im); ft=ImageFont.truetype(F,44)
    for r in range(1,len(d['num'])): y,x=d['pos'][r-1]; g.text((x,y),str(r),font=ft,fill='white',anchor='mm',stroke_width=5,stroke_fill='black')
    return im
if __name__=='__main__':
    c=Image.new('RGB',(1620,820)); c.paste(ids(76).resize((810,810)),(0,0)); c.paste(ids(96).resize((810,810)),(810,0)); c.save('out/k.png')
