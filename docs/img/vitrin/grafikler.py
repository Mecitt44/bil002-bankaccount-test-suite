import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch
import sys
OUT=sys.argv[1]
MODES={
 "light":dict(bg="#ffffff",tx="#191919",tx2="#666666",grid="#e6e6e6",s1="#257de0",s2="#f47230"),
 "dark": dict(bg="#0d1117",tx="#efefef",tx2="#9c9c9c",grid="#2a2f37",s1="#338ced",s2="#e76624"),
}
plt.rcParams.update({"font.family":"Inter","font.size":11})

def base(m,w=8,h=4):
    fig,ax=plt.subplots(figsize=(w,h),dpi=200)
    fig.patch.set_facecolor(m["bg"]);ax.set_facecolor(m["bg"])
    for s in ax.spines.values(): s.set_visible(False)
    ax.tick_params(colors=m["tx2"],length=0)
    return fig,ax

def title(fig,ax,m,t,sub):
    fig.text(0.02,0.95,t,color=m["tx"],fontsize=14,fontweight="semibold",va="top")
    fig.text(0.02,0.875,sub,color=m["tx2"],fontsize=10,va="top")

def save(fig,name,mode):
    fig.savefig(f"{OUT}/{name}-{mode}.png",facecolor=fig.get_facecolor())
    plt.close(fig)

def hbars(ax,ys,lefts,widths,color,h=0.6):
    for y,l,w in zip(ys,lefts,widths):
        if w<=0: continue
        ax.barh(y,w,left=l,height=h,color=color,edgecolor="none")

for mode,m in MODES.items():
    # 1) Teknik başına test sayısı: geçen vs hatayı yakalayan
    cats=["Kara kutu (EP/BVA/KT/DG)","BDD (Cucumber)","Entegrasyon (MockMvc)","Beyaz kutu","TDD"]
    total=[70,44,24,8,4]; hata=[18,14,9,2,0]
    ok=[t-h for t,h in zip(total,hata)]
    fig,ax=base(m,8,4.2); fig.subplots_adjust(left=0.29,right=0.97,top=0.74,bottom=0.12)
    ys=list(range(len(cats)))[::-1]
    gap=0.35
    hbars(ax,ys,[0]*5,[o-gap if h else o for o,h in zip(ok,hata)],m["s1"])
    hbars(ax,ys,[o+gap if o else 0 for o in ok],[h-gap if h else 0 for h in hata],m["s2"])
    for y,o,h,t in zip(ys,ok,hata,total):
        ax.text(t+1.2,y,f"{t}",va="center",color=m["tx"],fontsize=10.5,fontweight="semibold")
    ax.set_yticks(ys);ax.set_yticklabels(cats,color=m["tx"])
    ax.set_xlim(0,80);ax.xaxis.grid(True,color=m["grid"],lw=0.8);ax.set_axisbelow(True)
    ax.set_xticks([0,20,40,60,80])
    title(fig,ax,m,"150 JUnit testi, 43'ü kasıtlı hataları yakalıyor","Teknik başına test sayısı (Kısım 1). Ek olarak: 55 Postman doğrulaması, 17 Selenium senaryosu, JMeter yük testi")
    from matplotlib.patches import Patch
    lg=ax.legend(handles=[Patch(color=m["s1"],label="Geçen (doğru davranış)"),Patch(color=m["s2"],label="@hata — hatayı yakalayan (kırmızı)")],
        loc="lower right",frameon=False,fontsize=9.5,labelcolor=m["tx"],bbox_to_anchor=(1,0.0))
    save(fig,"testler",mode)

    # 2) Hata önem derecesi
    sev=["Kritik","Yüksek","Orta","Düşük"]; n=[4,4,7,1]
    fig,ax=base(m,8,3.4); fig.subplots_adjust(left=0.13,right=0.97,top=0.7,bottom=0.12)
    ys=list(range(4))[::-1]
    hbars(ax,ys,[0]*4,n,m["s1"])
    for y,v in zip(ys,n): ax.text(v+0.12,y,str(v),va="center",color=m["tx"],fontweight="semibold")
    ax.set_yticks(ys);ax.set_yticklabels(sev,color=m["tx"]);ax.set_xlim(0,8)
    ax.xaxis.grid(True,color=m["grid"],lw=0.8);ax.set_axisbelow(True);ax.set_xticks([0,2,4,6,8])
    title(fig,ax,m,"16 hata bulundu","Önem derecesine göre (H-01 … H-16). Kritik: bakiyeli hesap kapatma, faiz yuvarlama, eşzamanlılıkta para kaybı")
    save(fig,"hatalar",mode)

    # 3) Dal kapsamı
    cls=["AccountService","TransactionService","service paketi (toplam)"]; pct=[100.0,75.0,98.1]; lbl=["48/48","3/4","51/52"]
    fig,ax=base(m,8,3.0); fig.subplots_adjust(left=0.27,right=0.93,top=0.66,bottom=0.14)
    ys=[2,1,0]
    hbars(ax,ys,[0]*3,pct,m["s1"])
    for y,p,l in zip(ys,pct,lbl): ax.text(p+1.2,y,f"%{p:g}  ({l})".replace(".",","),va="center",color=m["tx"],fontsize=10)
    ax.axvline(80,color=m["tx2"],lw=1.2,ls=(0,(4,3)))
    ax.text(80,2.55,"hedef %80",color=m["tx2"],fontsize=9,ha="center")
    ax.set_yticks(ys);ax.set_yticklabels(cls,color=m["tx"]);ax.set_xlim(0,125);ax.set_xticks([0,20,40,60,80,100])
    ax.set_xticklabels(["%0","%20","%40","%60","%80","%100"]);ax.xaxis.grid(True,color=m["grid"],lw=0.8);ax.set_axisbelow(True)
    title(fig,ax,m,"Dal (branch) kapsamı: %98,1","JaCoCo, service paketi. Kaçan tek dal H-03 hatası yüzünden ulaşılamaz")
    save(fig,"kapsam",mode)

    # 4) Kayıp güncelleme
    env=["Yerel (localhost)","Canlı (lab sunucusu)"]; bek=[28700,21960]; ger=[19280,19850]
    fig,ax=base(m,8,3.6); fig.subplots_adjust(left=0.22,right=0.97,top=0.7,bottom=0.12)
    h=0.34
    for i,(b,g) in enumerate(zip(bek,ger)):
        y=1-i
        ax.barh(y+h/2+0.02,b,height=h,color=m["s1"]); ax.barh(y-h/2-0.02,g,height=h,color=m["s2"])
        ax.text(b+300,y+h/2+0.02,f"{b:,} TL beklenen".replace(",","."),va="center",color=m["tx"],fontsize=9.5)
        ax.text(g+300,y-h/2-0.02,f"{g:,} TL gerçek  →  %".replace(",",".")+f"{(b-g)/b*100:.1f}".replace(".",",")+" kayıp",va="center",color=m["tx"],fontsize=9.5,fontweight="semibold")
    ax.set_yticks([1,0]);ax.set_yticklabels(env,color=m["tx"]);ax.set_xlim(0,42000)
    ax.set_xticks([0,10000,20000,30000]);ax.set_xticklabels(["0","10.000","20.000","30.000"])
    ax.xaxis.grid(True,color=m["grid"],lw=0.8);ax.set_axisbelow(True)
    title(fig,ax,m,"Eşzamanlı yatırmada para kayboluyor (H-15)","JMeter: 50 kullanıcı aynı hesaba 10 TL yatırıyor. Her istek 200 OK dönüyor, bakiye eksik kalıyor")
    save(fig,"kayip-guncelleme",mode)
