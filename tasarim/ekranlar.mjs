import fs from 'fs'; import {createRequire} from 'module'; const require=createRequire(import.meta.url)
const {chromium}=require('playwright')
const V=JSON.parse(fs.readFileSync('veri.json')),C=V.cur,G=n=>V.ad[n-1]
const ic=(n,s=24)=>fs.readFileSync(`node_modules/lucide-static/icons/${n}.svg`,'utf8').replace(/<!--.*?-->/s,'').replace('width="24"',`width="${s}"`).replace('height="24"',`height="${s}"`)
const rgb=a=>`rgb(${a})`, koyu=a=>(a[0]*.299+a[1]*.587+a[2]*.114)<150
const font=(f,w)=>['latin','latin-ext'].map(x=>`@font-face{font-family:${f};font-weight:300 900;src:url(node_modules/@fontsource-variable/${f.toLowerCase()}/files/${f.toLowerCase()}-${x}-wght-normal.woff2);unicode-range:${x=='latin'?'U+0000-00FF,U+0131,U+0152-0153,U+2000-206F,U+20AC':'U+0100-02BA,U+1E00-1E9F,U+20A0-20AB,U+20AD-20C0'}}`).join('')
const css=font('Gabarito')+font('Figtree')+`
*{box-sizing:border-box;margin:0}body{font:16px/1.4 Figtree;color:#1b1a22;background:#d9dbe3;-webkit-font-smoothing:antialiased}
.pano{display:grid;grid-template-columns:repeat(5,393px);gap:56px 48px;padding:56px}
figure figcaption{font:600 25px Gabarito;margin:0 0 16px 6px}
.tel{position:relative;width:393px;height:852px;border-radius:52px;overflow:hidden;background:#fff;box-shadow:0 0 0 9px #17161d,0 24px 50px #1b1a2240}
.bar{position:absolute;z-index:9;inset:0 0 auto;height:54px;padding:18px 30px 0 40px;display:flex;justify-content:space-between;font:600 16px Figtree}
.bar i{position:absolute;left:50%;top:11px;width:122px;height:35px;margin-left:-61px;border-radius:20px;background:#000}.bar svg{margin-left:5px}
.beyaz{color:#fff}.home{position:absolute;z-index:9;bottom:8px;left:50%;width:138px;height:5px;margin-left:-69px;border-radius:3px;background:currentColor}
h1,h2,b.n{font-family:Gabarito;font-weight:700;letter-spacing:-.01em}h1{font-size:34px;line-height:1.05}
.btn{display:flex;align-items:center;justify-content:center;gap:9px;height:54px;border-radius:27px;background:#2b3fd0;color:#fff;font:650 18px Figtree}
.btn.ikinci{background:#eceef8;color:#2b3fd0}
.tab{position:absolute;inset:auto 0 0;height:84px;padding:9px 12px 0;display:grid;grid-template-columns:repeat(4,1fr);background:#fff;border-top:1px solid #e6e7ee;z-index:5}
.tab div{display:grid;justify-items:center;align-content:start;gap:3px;font:550 12px Figtree;color:#6c6b78}.tab .on{color:#2b3fd0}
.ust{height:380px;position:relative;overflow:hidden}.ust img{width:100%;position:absolute;top:-62px}
.ust:after{content:"";position:absolute;inset:0;background:linear-gradient(#0006,#0000 24%,#0000 45%,#12101dd9)}
.ust>div{position:absolute;z-index:2;left:20px;right:20px;bottom:18px;color:#fff}
.ilerleme{height:8px;border-radius:4px;background:#e6e7ee;overflow:hidden}.ilerleme i{display:block;height:100%;border-radius:4px;background:#2b3fd0}
.grid{display:grid;grid-template-columns:repeat(3,1fr);gap:12px}
.kart{position:relative;border-radius:14px;overflow:hidden;aspect-ratio:.8;background:#f3f4f8}.kart img{width:100%;height:100%;object-fit:cover;display:block}
.kart.bos{box-shadow:inset 0 0 0 1.5px #d6d8e3}.kart.kilit img{opacity:.38}
.no{position:absolute;left:7px;top:7px;min-width:29px;height:29px;padding:0 7px;border-radius:15px;display:grid;place-items:center;font:700 16px Gabarito;background:#fff;color:#1b1a22}
.tik{position:absolute;right:7px;bottom:7px;width:27px;height:27px;border-radius:50%;background:#2b3fd0;color:#fff;display:grid;place-items:center}
.oyunust{position:absolute;inset:54px 0 auto;height:56px;padding:0 14px;display:flex;align-items:center;gap:12px;z-index:4;background:#fff}
.yuv{width:44px;height:44px;border-radius:50%;display:grid;place-items:center;background:#eff0f5;flex:none}
.tuval{position:absolute;top:110px;left:0;right:0;height:558px;overflow:hidden;background:#eff0f5}.tuval img{display:block;margin:0 auto}
.palet{position:absolute;inset:auto 0 0;height:184px;background:#fff;border-top:1px solid #e6e7ee}
.renkler{display:flex;gap:11px;padding:16px 16px 0;white-space:nowrap}
.renk{position:relative;width:58px;height:58px;border-radius:50%;flex:none;display:grid;place-items:center;font:700 23px Gabarito}
.renk svg.h{position:absolute;inset:-7px;width:72px;height:72px}
.arac{display:flex;align-items:center;justify-content:space-between;padding:16px 20px 0;font:600 15px Figtree;color:#4a4957}.arac span{display:flex;align-items:center;gap:8px}
.perde{position:absolute;inset:0;background:#12101d8c;z-index:6}
.sayfa{position:absolute;z-index:7;inset:auto 0 0;background:#fff;border-radius:28px 28px 0 0;padding:26px 20px 40px}
.sat{display:flex;align-items:center;gap:14px;min-height:54px;font-size:17px;border-bottom:1px solid #ecedf3}.sat:last-child{border:0}.sat>svg{color:#4a4957;flex:none}.sat em{margin-left:auto;font-style:normal;color:#6c6b78;font-size:16px;display:flex;align-items:center;gap:4px}
.sw{margin-left:auto;width:51px;height:31px;border-radius:16px;background:#d6d8e3;position:relative}.sw:after{content:"";position:absolute;top:2px;left:2px;width:27px;height:27px;border-radius:50%;background:#fff;box-shadow:0 1px 3px #0004}.sw.a{background:#2b3fd0}.sw.a:after{left:22px}
.kay{margin-left:auto;width:120px;height:5px;border-radius:3px;background:linear-gradient(90deg,#2b3fd0 62%,#d6d8e3 0);position:relative}.kay:after{content:"";position:absolute;left:62%;top:-10px;width:25px;height:25px;margin-left:-12px;border-radius:50%;background:#fff;box-shadow:0 1px 5px #0005}
.ay{position:absolute;inset:0;background:#f1f2f7;padding:66px 16px 0}.grup{background:#fff;border-radius:18px;padding:0 16px;margin-bottom:16px}.ay h2{font-size:17px;margin:0 4px 8px;color:#4a4957}
.fiyat{display:flex;align-items:center;gap:14px;border-radius:18px;padding:15px 16px;background:#f1f2f7;margin-bottom:10px}.fiyat.s{background:#fff;box-shadow:0 0 0 2.5px #2b3fd0}.fiyat b{font:700 19px Gabarito;display:block}.fiyat small{font-size:14px;color:#4a4957;line-height:1.3;display:block}.fiyat strong{margin-left:auto;font:700 18px Gabarito;white-space:nowrap}
.hafta{display:grid;grid-template-columns:repeat(7,1fr);gap:7px;text-align:center;font:600 13px Figtree;color:#6c6b78}.hafta div{display:grid;gap:5px;justify-items:center}.hafta u{text-decoration:none;width:43px;height:43px;border-radius:50%;background:#f1f2f7;display:grid;place-items:center;font:700 17px Gabarito;color:#1b1a22;overflow:hidden}.hafta u img{width:43px;height:43px;object-fit:cover}
`
const durum=(b='')=>`<div class="bar ${b}"><span>9:41</span><i></i><span>${ic('signal',17)}${ic('wifi',17)}${ic('battery-full',22)}</span></div>`
const tab=o=>`<div class="tab">${[['palette','Bölümler'],['calendar-days','Günün resmi'],['images','Galerim'],['settings','Ayarlar']].map((t,i)=>`<div class="${i==o?'on':''}">${ic(t[0],26)}${t[1]}</div>`).join('')}</div><div class="home"></div>`
const kart=(n)=>n<C?`<div class="kart"><img src="img/${n}_tam.jpg"><span class="no">${n}</span><span class="tik">${ic('check',17)}</span></div>`:`<div class="kart bos kilit"><img src="img/${n}_bos.jpg"><span class="no">${n}</span></div>`
const O=V.oyun
const renkler=()=>{const s=O.sel,b=Math.max(0,s-2);return O.pal.map((p,i)=>i).filter(i=>i>=b).slice(0,7).map(i=>{const p=O.pal[i],d=O.done.includes(i),r=33,c=2*Math.PI*r,f=i==s?O.sel_yap/O.sel_top:0
 return `<div class="renk" style="background:${rgb(p)};color:${koyu(p)?'#fff':'#1b1a22'}">${d?ic('check',28):i+1}${i==s?`<svg class="h" viewBox="0 0 72 72" fill="none" stroke-width="5"><circle cx="36" cy="36" r="${r}" stroke="#d6d8e3"/><circle cx="36" cy="36" r="${r}" stroke="#2b3fd0" stroke-linecap="round" stroke-dasharray="${c*f} ${c}" transform="rotate(-90 36 36)"/></svg>`:''}</div>`}).join('')}
const oyun=(img)=>`${durum()}<div class="oyunust"><div class="yuv">${ic('chevron-left')}</div><div style="flex:1"><div style="display:flex;justify-content:space-between;font:600 15px Figtree;margin-bottom:6px"><span>${C}. ${G(C)}</span><span>%${O.yuzde}</span></div><div class="ilerleme"><i style="width:${O.yuzde}%"></i></div></div><div class="yuv">${ic('menu')}</div></div><div class="tuval">${img}</div>
<div class="palet"><div class="renkler">${renkler()}</div><div class="arac"><span>${ic('lightbulb',22)}İpucu: 3</span><span>${O.sel_top-O.sel_yap} parça kaldı</span><span>${ic('maximize',21)}Sığdır</span></div></div><div class="home"></div>`
const ayar=k=>`<div class="ay"><div style="margin-top:${k}px"><h1 style="margin:0 4px 16px">Ayarlar</h1><h2>Boyama</h2><div class="grup"><div class="sat">${ic('a-large-small')}Büyük numaralar<div class="sw a"></div></div><div class="sat">${ic('scan-search')}Seçili rengi vurgula<div class="sw a"></div></div><div class="sat">${ic('vibrate')}Titreşim<div class="sw a"></div></div></div>
<h2>Ses ve görünüm</h2><div class="grup"><div class="sat">${ic('music')}Müzik<div class="kay"></div></div><div class="sat">${ic('volume-2')}Boyama sesi<div class="sw a"></div></div><div class="sat">${ic('moon')}Görünüm<em>Sistem${ic('chevron-right',20)}</em></div><div class="sat">${ic('globe')}Dil<em>Türkçe${ic('chevron-right',20)}</em></div></div>
<h2>Hesap ve destek</h2><div class="grup"><div class="sat">${ic('cloud')}iCloud yedeği<div class="sw a"></div></div><div class="sat">${ic('ban')}Reklamları kaldır<em>${ic('chevron-right',20)}</em></div><div class="sat">${ic('receipt')}Satın alımları geri yükle</div><div class="sat">${ic('shield')}Gizlilik ve reklam tercihleri<em>${ic('chevron-right',20)}</em></div></div><h2>Yardım</h2><div class="grup"><div class="sat">${ic('message-circle')}Bize yaz<em>${ic('chevron-right',20)}</em></div><div class="sat">${ic('star')}Uygulamayı puanla<em>${ic('chevron-right',20)}</em></div><div class="sat">${ic('info')}Sürüm<em>1.0</em></div></div></div></div><div style="position:absolute;inset:0 0 auto;height:56px;background:#f1f2f7"></div>${durum()}${tab(3)}`
const E=[
['Ana ekran: bölümler',`${durum('beyaz')}<div class="ust"><img src="img/ana.jpg"><div><div style="font:600 16px Figtree;margin-bottom:3px">Bölüm ${C}</div><h1>${G(C)}</h1></div></div>
<div style="padding:16px 20px 0"><div style="display:flex;align-items:center;gap:12px;margin-bottom:14px"><div class="ilerleme" style="flex:1"><i style="width:${V.ana.yuzde}%"></i></div><b class="n" style="font-size:17px">%${V.ana.yuzde}</b></div><div class="btn">${ic('paintbrush',21)}Boyamaya devam et</div>
<div style="display:flex;justify-content:space-between;align-items:baseline;margin:20px 0 12px"><h2 style="font-size:22px">50 bölüm</h2><span style="color:#4a4957">${C-1} tamamlandı</span></div><div class="grid">${[C-2,C-1,C+1,C+2,C+3,C+4].map(kart).join('')}</div></div>${tab(0)}`],
['Boyama ekranı',oyun(`<img src="img/oyun.jpg" style="width:382px;height:558px">`)],
['Yakınlaştırılmış boyama',oyun(`<img src="img/oyun.jpg" style="width:1180px;margin-left:-330px;margin-top:-500px">`)],
['Oyun içi menü',`${oyun(`<img src="img/oyun.jpg" style="width:382px;height:558px">`)}<div class="perde"></div><div class="sayfa"><h1 style="font-size:28px;margin-bottom:10px">Oyun menüsü</h1>
<div class="sat">${ic('eye')}Bitmiş halini göster<em>${ic('chevron-right',20)}</em></div><div class="sat">${ic('music')}Müzik<div class="kay"></div></div><div class="sat">${ic('a-large-small')}Büyük numaralar<div class="sw a"></div></div><div class="sat">${ic('skip-forward')}Sıradaki renge kendin geç<div class="sw a"></div></div><div class="sat" style="margin-bottom:16px">${ic('rotate-ccw')}Baştan başla<em>${ic('chevron-right',20)}</em></div><div class="btn" style="margin-bottom:10px">Boyamaya dön</div><div class="btn ikinci">Bölümlere çık</div></div>`],
['Resim bitince',`${durum()}<div style="padding:64px 24px 0"><div style="height:486px;border-radius:22px;overflow:hidden;box-shadow:0 14px 34px #1b1a2238"><img src="img/cur_tam.jpg" style="width:100%"></div><h1 style="margin:22px 0 6px">${G(C)} bitti</h1><p style="font-size:17px;color:#4a4957;margin-bottom:18px">${O.n} parçayı ${O.k} renkle boyadın.</p>
<div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-bottom:10px"><div class="btn ikinci" style="font-size:16px">${ic('play',20)}Boyama videosu</div><div class="btn ikinci" style="font-size:16px">${ic('share',20)}Paylaş</div></div><div class="btn">Bölüm ${C+1}: ${G(C+1)}</div></div><div class="home"></div>`],
['Günün resmi',`${durum()}<div style="padding:66px 20px 0"><h1 style="margin-bottom:14px">Günün resmi</h1><div class="hafta">${['Pzt','Sal','Çar','Per','Cum','Cmt','Paz'].map((g,i)=>`<div>${g}<u style="${i==4?'box-shadow:0 0 0 3px #2b3fd0;background:#fff':''}">${i<4?`<img src="img/${i+3}_tam.jpg">`:21+i}</u></div>`).join('')}</div>
<div class="kart bos" style="margin:20px 0 16px;aspect-ratio:auto;height:418px;border-radius:22px"><img src="img/${C+4}_bos.jpg" style="object-position:50% 25%"></div><h2 style="font-size:24px">25 Aralık Cuma</h2><p style="color:#4a4957;margin:2px 0 14px">4 gündür üst üste boyuyorsun</p><div class="btn">Bugünün resmini aç</div></div>${tab(1)}`],
['Ayarlar',ayar(0)],
['Ayarlar, devamı',ayar(-352)],
['Galerim',`${durum()}<div style="padding:66px 20px 0"><h1>Galerim</h1><p style="color:#4a4957;margin:4px 0 16px">${C-1} resim boyadın</p><div class="kart" style="aspect-ratio:auto;height:290px;border-radius:20px;margin-bottom:12px"><img src="img/${C-1}_tam.jpg" style="object-position:50% 30%"></div><div class="grid" style="grid-template-columns:1fr 1fr">${[C-2,C-3,C-4,C-5].map(n=>`<div class="kart"><img src="img/${n}_tam.jpg"></div>`).join('')}</div></div>${tab(2)}`],

['Reklamsız sayfası',`${durum('beyaz')}<div class="ust" style="height:330px"><img src="img/cur_tam.jpg" style="top:-150px"></div><div style="padding:22px 20px 0"><h1 style="margin-bottom:8px">Kesintisiz boya</h1><p style="font-size:17px;color:#4a4957;margin-bottom:18px">Boyarken zaten reklam çıkmaz. İstersen bölüm aralarındakileri de kaldır.</p>
<div class="fiyat s"><div><b>Reklamsız</b><small>Bir kez öde, hep senin</small></div><strong>249,99 TL</strong></div><div class="fiyat"><div><b>Reklamsız ve tüm paketler</b><small>Aylık, istediğin an iptal</small></div><strong>99,99 TL</strong></div><div class="fiyat"><div><b>20 ipucu</b><small>Süresi dolmaz</small></div><strong>49,99 TL</strong></div>
<div class="btn" style="margin:16px 0 12px">Reklamsız al</div><p style="text-align:center;font-size:14px;color:#4a4957">Satın alımları geri yükle · Koşullar · Gizlilik</p></div><div class="home"></div>`]]
const html=`<!doctype html><meta charset=utf-8><style>${css}</style><div class="pano">${E.map(e=>`<figure><figcaption>${e[0]}</figcaption><div class="tel">${e[1]}</div></figure>`).join('')}</div>`
fs.writeFileSync('arayuz.html',html)
const b=await chromium.launch(),p=await b.newPage({viewport:{width:2269,height:1950},deviceScaleFactor:2}); await p.goto('file://'+process.cwd()+'/arayuz.html'); await p.evaluate(()=>document.fonts.ready)
console.log(await p.evaluate(()=>[...document.querySelectorAll('.tel')].flatMap((t,i)=>{const r=t.getBoundingClientRect(),tb=t.querySelector('.tab')?.getBoundingClientRect().top??r.bottom-20;return [...t.querySelectorAll('.btn,.sat,.fiyat,h1,p')].filter(e=>{const q=e.getBoundingClientRect();return q.bottom>tb+1||q.right>r.right||e.scrollWidth>e.clientWidth+1}).map(e=>i+1+': '+e.textContent.slice(0,40))})))
const el=await p.$('.pano'); await el.screenshot({path:'arayuz.png'}); await b.close()
