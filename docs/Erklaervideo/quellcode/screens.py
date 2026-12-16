from lib import *
SW, SH = 640, 1180          # Bildschirm im Handy
K = SW / 360.0              # px pro dp
def dp(v): return int(round(v*K))
_cache={}
def cached(key, fn):
    if key not in _cache: _cache[key]=fn()
    return _cache[key]

PLAYERS=[("Dominik",11),("Julian",23),("Birgit",5),("Beate",42),("Christian",8),("Melanie",77)]

def background(t=0):
    def mk():
        img=Image.new('RGBA',(W,H),BG+(255,)); d=ImageDraw.Draw(img)
        lay=Image.new('RGBA',(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lay)
        ld.ellipse((-260,-200,520,520),fill=(106,76,255,26)); ld.ellipse((700,1350,1400,2050),fill=(255,118,87,30))
        ld.ellipse((760,-120,1240,360),fill=(34,191,175,22))
        img.alpha_composite(lay.filter(ImageFilter.GaussianBlur(30)))
        return img
    return cached('bg',mk).copy()

def caption(img, step, title, sub, a=1.0, y0=150):
    """Überschrift oben: nummerierter Chip, Titel, Untertitel."""
    lay=Image.new('RGBA',(W,H),(0,0,0,0)); d=ImageDraw.Draw(lay)
    ft=font('disp',64); fs=font('med',38)
    tl=wrap(d,title,ft,900); y=y0
    if step:
        r=42; cx=W/2; d.ellipse((cx-r,y,cx+r,y+2*r),fill=CORAL)
        text_center(d,cx,y+r-34,str(step),font('disp',52),(255,255,255)); y+=2*r+22
    for ln in tl: text_center(d,W/2,y,ln,ft,INK); y+=78
    if sub:
        for ln in wrap(d,sub,fs,900): text_center(d,W/2,y+6,ln,fs,SOFT); y+=52
    if a<1: lay.putalpha(lay.getchannel('A').point(lambda v:int(v*a)))
    img.alpha_composite(lay)
    return y

def phone(img, screen, cx=W/2, top=600, scale=1.0, a=1.0):
    def frame():
        fw,fh=SW+36,SH+36
        f=Image.new('RGBA',(fw+160,fh+160),(0,0,0,0))
        f.alpha_composite(shadow_layer(f.size,(80,80,80+fw,80+fh),86,34,(40,20,80,90),(0,26)))
        d=ImageDraw.Draw(f); d.rounded_rectangle((80,80,80+fw,80+fh),86,fill=(30,26,43))
        d.rounded_rectangle((80+fw/2-60,96,80+fw/2+60,110),7,fill=(55,50,72))
        m=Image.new('L',(SW,SH),0); ImageDraw.Draw(m).rounded_rectangle((0,0,SW,SH),68,fill=255)
        return f,m
    f,m=cached('phoneframe',frame)
    ph=f.copy(); sc=screen.copy(); sc.putalpha(ImageChops.multiply(sc.getchannel('A'),m))
    ph.alpha_composite(sc,(98,98))
    if scale!=1.0: ph=ph.resize((int(ph.width*scale),int(ph.height*scale)),Image.BILINEAR)
    if a<1: ph.putalpha(ph.getchannel('A').point(lambda v:int(v*a)))
    img.alpha_composite(ph,(int(cx-ph.width/2),int(top-80*scale)))
    return (cx-ph.width/2+98*scale, top+18*scale, scale)   # Ursprung des Bildschirms

def scr_to_img(origin, x, y):
    ox,oy,s=origin; return ox+x*s, oy+y*s

# ------------------------------------------------------------ Bildschirm: Spieler anlegen
def screen_add_player(selected=None, name="Dominik"):
    def mk():
        img=Image.new('RGBA',(SW,SH),BG+(255,)); d=ImageDraw.Draw(img)
        p=dp(18); y=dp(34)
        card(img,(p,y,p+dp(44),y+dp(44)),dp(16),blur=8,salpha=40); d=ImageDraw.Draw(img)
        d.line([(p+dp(26),y+dp(13)),(p+dp(18),y+dp(22)),(p+dp(26),y+dp(31))],fill=INK,width=dp(2.2),joint='curve')
        d.text((p+dp(58),y+dp(6)),"Neuer Spieler",font=font('disp',dp(22)),fill=INK)
        y+=dp(60); card(img,(p,y,SW-p,y+dp(100)),dp(22)); img.alpha_composite(avatar(dp(72),7),(p+dp(14),y+dp(14)))
        d=ImageDraw.Draw(img); d.rounded_rectangle((p+dp(100),y+dp(22),SW-p-dp(14),y+dp(78)),dp(16),fill=SURF_ALT,outline=PRIM_SOFT,width=dp(2))
        d.text((p+dp(116),y+dp(36)),name,font=font('bold',dp(18)),fill=INK)
        y+=dp(116); d.text((p,y),"Farbe deines Geschenks",font=font('disp',dp(17)),fill=INK)
        d.text((p,y+dp(26)),"Bitte heimlich wählen – niemand sollte zusehen.",font=font('med',dp(11.5)),fill=SOFT)
        return img,y+dp(50)
    base,gy=cached(('add',name),mk)
    img=base.copy(); p=dp(18); cw=(SW-2*p)//4
    for i in range(12):
        gid=i+1; col=i%4; row=i//4
        t=cached(('t',gid,cw),lambda:tile(cw,gid))
        img.alpha_composite(t,(p+col*cw,gy+row*cw))
        if selected==gid:
            d=ImageDraw.Draw(img); x0=p+col*cw; y0=gy+row*cw
            d.rounded_rectangle((x0+dp(2),y0+dp(2),x0+cw-dp(2),y0+cw-dp(2)),int(cw*0.2),outline=PRIMARY,width=dp(3.5))
    by=SH-dp(90); card(img,(p,by,SW-p,by+dp(64)),dp(20),fill=PRIMARY,blur=10,salpha=60)
    text_center(ImageDraw.Draw(img),SW/2,by+dp(17),"Spieler speichern",font('disp',dp(20)),(255,255,255))
    return img, (p, gy, cw)

# ------------------------------------------------------------ Bildschirm: Spiel
def header(player, label, info, timer, c2=TEAL):
    def mk():
        hh=dp(196); img=Image.new('RGBA',(SW,hh),(0,0,0,0))
        img.alpha_composite(wave_header(SW,hh,PRIMARY,c2,dp(34)))
        d=ImageDraw.Draw(img); p=dp(18); y=dp(30)
        for x,icon in ((p,'back'),(SW-p-dp(44),'spk')):
            card(img,(x,y,x+dp(44),y+dp(44)),dp(16),blur=6,salpha=40); d=ImageDraw.Draw(img)
            if icon=='back': d.line([(x+dp(26),y+dp(13)),(x+dp(18),y+dp(22)),(x+dp(26),y+dp(31))],fill=INK,width=dp(2.2))
            else:
                d.polygon([(x+dp(11),y+dp(18)),(x+dp(16),y+dp(18)),(x+dp(22),y+dp(12)),(x+dp(22),y+dp(32)),(x+dp(16),y+dp(26)),(x+dp(11),y+dp(26))],outline=INK,width=dp(2))
                d.arc((x+dp(18),y+dp(14),x+dp(30),y+dp(30)),-60,60,fill=INK,width=dp(2))
        d.text((p+dp(56),y+dp(6)),info,font=font('med',dp(11.5)),fill=(255,255,255))
        cx=SW-p-dp(56)-dp(64)
        ov=Image.new('RGBA',img.size,(0,0,0,0)); od=ImageDraw.Draw(ov)
        od.rounded_rectangle((cx,y+dp(7),cx+dp(60),y+dp(37)),dp(15),fill=(255,255,255,60),outline=(255,255,255,110),width=2)
        img.alpha_composite(ov); d=ImageDraw.Draw(img)
        text_center(d,cx+dp(30),y+dp(13),timer,font('bold',dp(12.5)),(255,255,255))
        y+=dp(62); img.alpha_composite(avatar(dp(68),player[1]),(p,y))
        d.text((p+dp(82),y+dp(4)),label,font=font('med',dp(13)),fill=(255,255,255,220))
        d.text((p+dp(82),y+dp(22)),player[0],font=font('disp',dp(30)),fill=(255,255,255))
        return img
    return cached(('hdr',player,label,info,timer,c2),mk)

def grid_layout(n, w, h, gap):
    best=-1; cols=1
    for c in range(1,n+1):
        r=(n+c-1)//c; s=min((w-gap*(c-1))/c,(h-gap*(r-1))/r)
        if s>best+0.5: best=s; cols=c
    rows=(n+cols-1)//cols
    cw=(w-gap*(cols-1))//cols; ch=(h-gap*(rows-1))//rows
    tw=min(cw,int(ch*1.35)); th=min(ch,int(cw*1.35))
    pos=[]; usedH=rows*ch+gap*(rows-1); offY=(h-usedH)//2
    for i in range(n):
        row=i//cols; col=i%cols; inRow=min(cols,n-row*cols); rowW=inRow*cw+gap*(inRow-1); offX=(w-rowW)//2
        pos.append((offX+col*(cw+gap)+(cw-tw)//2, offY+row*(ch+gap)+(ch-th)//2))
    return pos,tw,th

def screen_game(player, label, info, timer, title, hint, items, glow=None, unwrapped=(), pool_ids=(), last=None, c2=TEAL):
    """items: Liste von Geschenk-IDs, 0 = 'Kein Geschenk'. Liefert Bild + Kachelpositionen."""
    img=Image.new('RGBA',(SW,SH),BG+(255,))
    img.alpha_composite(header(player,label,info,timer,c2),(0,0))
    p=dp(18); top=dp(162); bot=SH-dp(26)
    card(img,(p,top,SW-p,bot),dp(22),blur=16,salpha=50); d=ImageDraw.Draw(img)
    y=top+dp(16)
    if title: text_center(d,SW/2,y,title,font('disp',dp(17)),INK); y+=dp(26)
    if hint:
        for ln in wrap(d,hint,font('med',dp(11.5)),SW-2*p-dp(30)): text_center(d,SW/2,y,ln,font('med',dp(11.5)),SOFT); y+=dp(17)
    gbot=bot-dp(12)
    if last:
        lh=dp(30); d.rounded_rectangle((p+dp(12),gbot-lh,SW-p-dp(12),gbot),dp(14),fill=SURF_ALT)
        text_center(d,SW/2,gbot-lh+dp(6),last,font('med',dp(11.5)),SOFT); gbot-=lh+dp(6)
    gx=p+dp(12); gw=SW-2*p-dp(24); gy=y+dp(8); gh=gbot-gy
    pos,tw,th=grid_layout(len(items),gw,gh,dp(4))
    rects={}
    for i,gid in enumerate(items):
        key=('gt',gid,tw,th,gid==glow,gid in unwrapped,gid in pool_ids)
        t=cached(key,lambda:tile(tw,gid,unwrapped=gid in unwrapped,pool=gid in pool_ids,glow=gid==glow,nogift=gid==0,h=th))
        x,yy=gx+pos[i][0],gy+pos[i][1]; img.alpha_composite(t,(x,yy)); rects[gid]=(x,yy,x+tw,yy+th)
    return img,rects

def screen_result(player, info, timer, face, text, rot=0, scale=1.0, show_text=True, countdown=1.0, c2=TEAL, label="Hat gewürfelt"):
    img=Image.new('RGBA',(SW,SH),BG+(255,))
    img.alpha_composite(header(player,label,info,timer,c2),(0,0))
    p=dp(18); top=dp(162); bot=SH-dp(26)
    card(img,(p,top,SW-p,bot),dp(22),blur=16,salpha=50); d=ImageDraw.Draw(img)
    ds=int(dp(150)*scale); dimg=cached(('dice',face,ds),lambda:dice(ds,face))
    if rot: dimg=dimg.rotate(rot,resample=Image.BICUBIC)
    cy=top+dp(150)
    img.alpha_composite(dimg,(int(SW/2-ds/2),int(cy-ds/2)))
    if show_text:
        y=cy+dp(100)
        for ln in wrap(d,text,font('disp',dp(19)),SW-2*p-dp(40)): text_center(d,SW/2,y,ln,font('disp',dp(19)),INK); y+=dp(27)
        y+=dp(16); bw=dp(160); d.rounded_rectangle((SW/2-bw/2,y,SW/2+bw/2,y+dp(8)),dp(4),fill=PRIM_SOFT)
        d.rounded_rectangle((SW/2-bw/2,y,SW/2-bw/2+bw*countdown,y+dp(8)),dp(4),fill=CORAL)
        text_center(d,SW/2,y+dp(16),"Antippen zum Überspringen",font('med',dp(10.5)),SOFT)
    return img
