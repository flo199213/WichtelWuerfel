import sys, math, random, os
from screens import *

# ------------------------------------------------------------------ Hilfen
def fade_alpha(t, dur, fin=0.3, fout=0.3):
    return min(clamp01(t/fin) if fin>0 else 1, clamp01((dur-t)/fout) if fout>0 else 1)

def blend_bg(frame, a):
    if a>=0.999: return frame
    bg=background(); return Image.blend(bg, frame, a)

def pill(img, cx, y, text, f, fg, bgc, padx=34, h=None, a=1.0, shadow=True):
    d=ImageDraw.Draw(img); tw=d.textlength(text,font=f); h=h or int(f.size*1.9)
    box=(cx-tw/2-padx,y,cx+tw/2+padx,y+h)
    lay=Image.new('RGBA',img.size,(0,0,0,0))
    if shadow: card(lay,box,h/2,fill=bgc,blur=14,salpha=50)
    else: ImageDraw.Draw(lay).rounded_rectangle(box,h/2,fill=bgc)
    ld=ImageDraw.Draw(lay); bb=ld.textbbox((0,0),text,font=f)
    ld.text((cx-(bb[2]+bb[0])/2,y+h/2-(bb[3]+bb[1])/2),text,font=f,fill=fg)
    if a<1: lay.putalpha(lay.getchannel('A').point(lambda v:int(v*a)))
    img.alpha_composite(lay)

def paste_scaled(img, im, cx, cy, sc, a=1.0, rot=0):
    if sc<=0.01 or a<=0.01: return
    w,h=im.size; im2=im.resize((max(1,int(w*sc)),max(1,int(h*sc))),Image.BILINEAR)
    if rot: im2=im2.rotate(rot,resample=Image.BICUBIC,expand=True)
    if a<1: im2.putalpha(im2.getchannel('A').point(lambda v:int(v*a)))
    img.alpha_composite(im2,(int(cx-im2.width/2),int(cy-im2.height/2)))

ICON=Image.open(os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..','..','app','src','main','res','mipmap-xxxhdpi','ic_launcher_round.png')).convert('RGBA')
_m=Image.new('L',ICON.size,0); ImageDraw.Draw(_m).ellipse((1,1,ICON.width-2,ICON.height-2),fill=255)
ICON.putalpha(ImageChops.multiply(ICON.getchannel('A'),_m))
_ic=Image.new('RGBA',(ICON.width+80,ICON.height+80),(0,0,0,0))
_ic.alpha_composite(shadow_layer(_ic.size,(40,40,40+ICON.width,40+ICON.height),ICON.width/2,16,(60,20,90,90),(0,12)))
_ic.alpha_composite(ICON,(40,40)); ICON=_ic

# ------------------------------------------------------------------ Tisch-Illustration
SEAT_GIFTS=[5,1,7,3,8,2]
def table(img, cx, cy, R, gifts_angle, labels=True, highlight=None, pool=None, empty=()):
    """gifts_angle: Liste (gid, winkel_in_grad) für Geschenke auf dem Tisch."""
    lay=Image.new('RGBA',img.size,(0,0,0,0)); d=ImageDraw.Draw(lay)
    tr=R*0.78
    lay.alpha_composite(shadow_layer(img.size,(cx-tr,cy-tr,cx+tr,cy+tr),tr,30,(60,30,90,70),(0,20)))
    d=ImageDraw.Draw(lay)
    d.ellipse((cx-tr,cy-tr,cx+tr,cy+tr),fill=(255,255,255))
    d.ellipse((cx-tr+16,cy-tr+16,cx+tr-16,cy+tr-16),outline=PRIM_SOFT,width=6)
    img.alpha_composite(lay)
    for i,(name,seed) in enumerate(PLAYERS):
        ang=math.radians(-90+i*60); px=cx+R*math.cos(ang); py=cy+R*math.sin(ang)
        av=cached(('av',seed,150),lambda:avatar(150,seed))
        img.alpha_composite(av,(int(px-75),int(py-75)))
        if labels:
            d=ImageDraw.Draw(img); f=font('bold',34); tw=d.textlength(name,font=f)
            ly=py+78 if math.sin(ang)>-0.3 else py-122
            pill(img,px,ly,name,f,INK,(255,255,255),padx=18,h=50,shadow=False)
        if highlight==i:
            hl=Image.new('RGBA',img.size,(0,0,0,0)); ImageDraw.Draw(hl).ellipse((px-88,py-88,px+88,py+88),outline=CORAL,width=10); img.alpha_composite(hl)
    for gid,a_deg in gifts_angle:
        ang=math.radians(a_deg); gx=cx+R*0.5*math.cos(ang); gy=cy+R*0.5*math.sin(ang)
        t=cached(('tt',gid,150),lambda:tile(150,gid,show_name=False))
        img.alpha_composite(t,(int(gx-75),int(gy-75)))
    if pool:
        for k,(gid,dx,dy,sc) in enumerate(pool):
            t=cached(('tt',gid,150),lambda:tile(150,gid,show_name=False))
            paste_scaled(img,t,cx+dx,cy+dy,sc)

# ------------------------------------------------------------------ Szenen
def s_intro(t, dur):
    img=background(); d=ImageDraw.Draw(img)
    # schwebende Kacheln
    rnd=random.Random(4)
    for k,gid in enumerate([1,2,3,5,6,7,8,12]):
        x=rnd.uniform(80,W-80); y0=rnd.uniform(200,H-200); ph=rnd.uniform(0,6.28)
        y=y0+math.sin(t*1.2+ph)*30; sc=0.55+0.25*rnd.random()
        a=0.55*ease(prog(t,0.2+k*0.08,0.9+k*0.08))
        if 380<y<1480 and abs(x-W/2)<420: continue
        paste_scaled(img,cached(('tt',gid,150),lambda:tile(150,gid,show_name=False)),x,y,sc,a,rot=math.sin(t+ph)*12)
    s=back_out(prog(t,0.1,0.9)); paste_scaled(img,ICON,W/2,760,1.85*s)
    a=ease(prog(t,0.7,1.3)); off=(1-a)*40
    lay=Image.new('RGBA',(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lay)
    text_center(ld,W/2,1010+off,"Wichtel Würfel",font('disp',112),INK)
    text_center(ld,W/2,1160+off,"Das Wichtelspiel –",font('med',52),SOFT)
    text_center(ld,W/2,1230+off,"einfach gewürfelt!",font('med',52),SOFT)
    lay.putalpha(lay.getchannel('A').point(lambda v:int(v*a))); img.alpha_composite(lay)
    a2=ease(prog(t,1.6,2.2)); pill(img,W/2,1380,"So funktioniert's",font('disp',44),(255,255,255),CORAL,a=a2)
    return img

def s_color(t, dur):
    img=background(); caption(img,1,"Heimlich deine Farbe wählen","Beim Anlegen tippt jeder die Farbe seines Geschenks an. Niemand schaut zu!")
    sel=5 if t>2.3 else None
    sc,(p,gy,cw)=screen_add_player(selected=sel)
    s=ease_out(prog(t,0,0.6)); top=640+(1-s)*500
    o=phone(img,sc,top=top,scale=0.9)
    # Finger
    tx,ty=scr_to_img(o,p+cw*0.5,gy+cw*1.5)            # Kachel 5
    bx,by=scr_to_img(o,SW/2,SH-dp(58))                 # Speichern
    if 1.0<t<5.0:
        if t<2.2: fx,fy=tx+260*(1-ease(prog(t,1.0,2.0))),ty+300*(1-ease(prog(t,1.0,2.0))); pr=0
        elif t<3.2: fx,fy=tx,ty; pr=prog(t,2.2,2.8)
        elif t<4.0: e=ease(prog(t,3.2,3.9)); fx,fy=tx+(bx-tx)*e,ty+(by-ty)*e; pr=0
        else: fx,fy=bx,by; pr=prog(t,4.0,4.6)
        finger(img,fx,fy,pr,alpha=fade_alpha(t-1.0,4.0,0.3,0.3))
    if t>4.5:
        a=ease(prog(t,4.5,5.0)); pill(img,W/2,1770+(1-a)*30,"Geheim: Niemand erfährt, wem welches Geschenk gehört",font('bold',31),(255,255,255),PRIMARY,a=a)
    return img

def s_pool(t, dur):
    img=background(); caption(img,2,"Alle Geschenke in die Mitte","Zum Start liegen alle Geschenke im Pool. Wer noch keins hat, tippt beim Würfeln auf „Kein Geschenk“.")
    cx,cy,R=W/2,1110,330
    gifts=[5,1,7,3,8,2]; pool=[]
    for k,g in enumerate(gifts):
        e=ease_out(prog(t,0.4+k*0.18,1.1+k*0.18))
        ang=math.radians(-90+k*60); sx=R*1.0*math.cos(ang); sy=R*1.0*math.sin(ang)
        ex=(k%3-1)*70; ey=(k//3-0.5)*70
        pool.append((g,sx+(ex-sx)*e,sy+(ey-sy)*e,0.8))
    table(img,cx,cy,R,[],pool=pool)
    a=ease(prog(t,2.0,2.5)); pill(img,cx,cy-30-260,"Pool",font('disp',40),PRIM_D,(255,255,255),a=a) if False else None
    if t>2.4:
        a=ease(prog(t,2.4,2.9))
        nt=cached(('nogift',230),lambda:tile(230,0,nogift=True))
        paste_scaled(img,nt,W/2,1770,0.78*back_out(prog(t,2.4,3.0)),a)
    return img

def game_screen_carla(glow=5):
    return screen_game(PLAYERS[2],"Am Zug","Zug 7 · 2 im Pool","3:41","Welches Geschenk liegt vor dir?",
                       "Tippe auf die Farbe – dann wird gewürfelt.",[0,1,5,7,8],glow=glow,
                       last="Zuletzt: Julian: 4 – alle Geschenke nach links")

def s_turn(t, dur):
    img=background()
    if t<3.3: caption(img,3,"Du bist dran!","Tippe auf das Geschenk, das vor dir liegt. Laut App leuchtet es schon.")
    else: caption(img,4,"Würfeln & zuhören","Die App würfelt und sagt laut an, was zu tun ist.")
    s=ease_out(prog(t,0,0.6)); top=640+(1-s)*500
    if t<2.6:
        sc,rects=game_screen_carla(); o=phone(img,sc,top=top,scale=0.9)
        r=rects[5]; tx,ty=scr_to_img(o,(r[0]+r[2])/2,(r[1]+r[3])/2)
        if t>0.9:
            if t<1.8: e=ease(prog(t,0.9,1.7)); fx,fy=tx+250*(1-e),ty+320*(1-e); pr=0
            else: fx,fy=tx,ty; pr=prog(t,1.8,2.4)
            finger(img,fx,fy,pr,fade_alpha(t-0.9,1.7,0.3,0.2))
    else:
        rt=t-2.6; rolling=rt<1.1
        if rolling:
            k=rt/1.1; e=1-(1-k)**1.6; step=int(e*12)
            face=4 if step>=9 else [3,6,2,5,1,6,3,2,5][step%9]
            sc=screen_result(PLAYERS[2],"Zug 7 · 2 im Pool","3:43",face,"",rot=(1-e)*720%360,scale=0.75+0.25*e+math.sin(e*math.pi)*0.15,show_text=False,label="Würfelt …")
        else:
            cd=1-clamp01((rt-1.1)/4.0)
            sc=screen_result(PLAYERS[2],"Zug 7 · 2 im Pool","3:44",4,"Birgit würfelt die 4. Alle Geschenke nach links eins weiter! Danach ist Beate am Zug…",countdown=cd)
        phone(img,sc,top=top,scale=0.9)
        if rt>1.3:
            a=ease(prog(rt,1.3,1.7))
            pill(img,W/2,1775,"wird laut vorgelesen",font('bold',34),(255,255,255),TEAL,a=a)
    return img

DICE_ROWS=[(1,"Tauschen – gegen ein beliebiges Geschenk"),(2,"Tauschen mit dem rechten Nachbarn"),(3,"Tauschen mit dem linken Nachbarn"),
           (4,"Alle Geschenke eins nach links"),(5,"Alle Geschenke eins nach rechts"),(6,"Verteilrunde: Geschenk aus dem Pool · danach: Auspacken!")]
def s_numbers(t, dur):
    img=background(); caption(img,None,"Was die Zahlen bedeuten",None,y0=170)
    y=360
    for i,(face,txt) in enumerate(DICE_ROWS):
        st=0.3+i*1.15; a=ease_out(prog(t,st,st+0.45))
        if a<=0: y+=235; continue
        lay=Image.new('RGBA',(W,H),(0,0,0,0)); x0=70+(1-a)*120
        card(lay,(x0,y,x0+940,y+200),44,fill=(255,255,255) if face!=6 else (255,241,214))
        ld=ImageDraw.Draw(lay)
        di=cached(('dic',face,170),lambda:dice(170,face,CORAL if face==6 else PRIMARY))
        lay.alpha_composite(di,(int(x0+18),int(y+15)))
        f=font('bold',42); lines=wrap(ld,txt,f,690); yy=y+100-len(lines)*27
        for ln in lines: ld.text((x0+210,yy),ln,font=f,fill=INK); yy+=54
        lay.putalpha(lay.getchannel('A').point(lambda v:int(v*a))); img.alpha_composite(lay)
        y+=235
    return img

def s_pass(t, dur):
    img=background()
    if t<3.6: caption(img,5,"Weitergeben!","Bei 4 wandern alle Geschenke einen Platz nach links, bei 5 nach rechts.")
    else: caption(img,5,"Weitergeben!","Bei 2 und 3 tauschst du nur mit deinem Nachbarn.")
    cx,cy,R=W/2,1230,380
    gifts=[]
    e=ease(prog(t,1.0,2.4))
    swap=ease(prog(t,4.4,5.6))
    for i,g in enumerate(SEAT_GIFTS):
        base=-90+i*60
        a=base+60*e
        if t>3.6:
            a=base+60   # nach der Rotation
            seat=(i+1)%6
            if seat==0: a+= -60*swap*0   # Dominik bleibt
        gifts.append([g,a])
    if t>3.6:
        # Birgit (Platz 2) tauscht mit linkem Nachbarn Beate (Platz 3)
        idx_c=[k for k,(g,a) in enumerate(gifts) if round((a+90)/60)%6==2][0]
        idx_d=[k for k,(g,a) in enumerate(gifts) if round((a+90)/60)%6==3][0]
        gifts[idx_c][1]=-90+120+60*swap; gifts[idx_d][1]=-90+180-60*swap
    table(img,cx,cy,R,[(g,a) for g,a in gifts],highlight=2 if t>3.6 else None)
    if t<3.6:
        a=ease(prog(t,0.3,0.7))*fade_alpha(t,3.6,0.3,0.3)
        pill(img,W/2,1770,"4 = alle eins nach links",font('disp',40),(255,255,255),PRIMARY,a=a)
    else:
        a=ease(prog(t,3.7,4.1)); pill(img,W/2,1770,"3 = Birgit tauscht mit Beate",font('disp',40),(255,255,255),CORAL,a=a)
    return img

def s_missed(t, dur):
    img=background(); caption(img,6,"Verpasst? Kein Problem.","Das letzte Ergebnis bleibt unten bei den Kacheln stehen.")
    sc,rects=screen_game(PLAYERS[3],"Am Zug","Zug 8 · 2 im Pool","3:49","Welches Geschenk liegt vor dir?",
                         "Tippe auf die Farbe – dann wird gewürfelt.",[0,1,5,7,8],glow=7,
                         last="Zuletzt: Birgit: 4 – alle Geschenke nach links")
    o=phone(img,sc,top=640,scale=0.9)
    if t>0.8:
        p=dp(30); y1=SH-dp(38)-dp(30); x0,y0=scr_to_img(o,p,y1-dp(6)); x1,y1b=scr_to_img(o,SW-p,y1+dp(36))
        pulse=0.5+0.5*math.sin((t-0.8)*6); a=ease(prog(t,0.8,1.2))
        lay=Image.new('RGBA',(W,H),(0,0,0,0)); ImageDraw.Draw(lay).rounded_rectangle((x0-8,y0-8,x1+8,y1b+8),40,outline=CORAL+(int(255*a),),width=int(6+4*pulse))
        img.alpha_composite(lay)
    return img

def s_six(t, dur):
    img=background(); caption(img,7,"Die 6!",None,y0=170)
    for side,(st,title,sub,col,face_pip) in enumerate([(0.3,"In der Verteilrunde","Such dir ein Geschenk aus dem Pool aus",TEAL,TEAL),
                                                        (3.4,"Wenn alles verteilt ist","Du darfst auspacken!",CORAL,CORAL)]):
        a=ease_out(prog(t,st,st+0.5))
        if a<=0: continue
        y=560+side*640
        lay=Image.new('RGBA',(W,H),(0,0,0,0))
        card(lay,(90,y,990,y+560),54)
        ld=ImageDraw.Draw(lay)
        text_center(ld,W/2,y+40,title,font('disp',50),INK)
        bounce=back_out(prog(t,st+0.2,st+0.8))
        di=cached(('dic6',face_pip,230),lambda:dice(230,6,face_pip))
        paste_scaled(lay,di,W/2,y+250,max(0.01,bounce))
        text_center(ld,W/2,y+400,sub,font('bold',40),SOFT)
        snd="*kling kling*" if side==0 else "DING DING DING!"
        if t>st+0.7:
            b=ease(prog(t,st+0.7,st+1.0))
            pill(lay,W/2,y+465,snd,font('disp',38 if side==0 else 44),(255,255,255),col,shadow=False,a=b)
        lay.putalpha(lay.getchannel('A').point(lambda v:int(v*a))); img.alpha_composite(lay)
    return img

CONF=[(random.Random(i).uniform(0,W),random.Random(i+99).uniform(-H,0),random.Random(i+7).uniform(220,420),random.Random(i+3).choice([CORAL,TEAL,PRIMARY,SUN,(255,95,162),(77,163,255)]),random.Random(i+5).uniform(0,360)) for i in range(90)]
def confetti(img, t):
    lay=Image.new('RGBA',(W,H),(0,0,0,0)); d=ImageDraw.Draw(lay)
    for x,y0,v,c,r in CONF:
        y=(y0+v*t)%(H+200)-100; ang=math.radians(r+t*200); s=14
        dx,dy=math.cos(ang)*s*1.6,math.sin(ang)*s*1.6
        d.polygon([(x-dx-dy*0.4,y-dy+dx*0.4),(x+dx-dy*0.4,y+dy+dx*0.4),(x+dx+dy*0.4,y+dy-dx*0.4),(x-dx+dy*0.4,y-dy-dx*0.4)],fill=c)
    img.alpha_composite(lay)

def s_end(t, dur):
    img=background(); confetti(img,t)
    s=back_out(prog(t,0.2,0.9)); lay=Image.new('RGBA',(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lay)
    text_center(ld,W/2,520,"Geschafft!",font('disp',130),PRIMARY)
    paste_scaled(img,lay,W/2,H/2,max(0.01,s))
    a=ease(prog(t,0.9,1.4)); lay=Image.new('RGBA',(W,H),(0,0,0,0))
    card(lay,(80,720,1000,1010),50); ld=ImageDraw.Draw(lay)
    y=760
    for ln in wrap(ld,"Das Spiel endet erst, wenn alles ausgepackt ist und jeder ein fremdes Geschenk vor sich hat.",font('bold',46),900):
        text_center(ld,W/2,y,ln,font('bold',46),INK); y+=64
    lay.putalpha(lay.getchannel('A').point(lambda v:int(v*a))); img.alpha_composite(lay)
    for k,g in enumerate([6,2,8,1,7,3]):
        b=back_out(prog(t,1.4+k*0.12,2.0+k*0.12))
        col=k%3; row=k//3
        t_im=cached(('tu',g,240),lambda:tile(240,g,unwrapped=True))
        paste_scaled(img,t_im,W/2+(col-1)*280,1250+row*290,max(0.01,b))
    return img

# ---------------------------------------------------------------- Werbeblock
def promo_bg():
    def mk():
        g=gradient((W,H),(58,28,140),(255,94,110))
        lay=Image.new('RGBA',(W,H),(0,0,0,0)); d=ImageDraw.Draw(lay)
        for (x,y,r,a) in [(900,250,380,40),(120,1500,420,34),(980,1700,260,30),(150,300,180,26)]:
            d.ellipse((x-r,y-r,x+r,y+r),fill=(255,255,255,a))
        g.alpha_composite(lay.filter(ImageFilter.GaussianBlur(8))); return g
    return cached('pbg',mk).copy()

FEATURES=[("Steigende 6-Chance","Je länger ihr spielt, desto öfter fällt die 6.",CORAL),
          ("Garantie-6","Spätestens nach 10 Würfen ohne 6 kommt sie.",TEAL),
          ("Neulings-Bonus","Wer noch nie auspacken durfte, hat etwas mehr Glück.",SUN),
          ("Turbo-Verteilrunde","Ohne Geschenk fällt die 6 öfter – schneller verteilt.",(77,163,255))]
def s_promo(t, dur):
    img=promo_bg(); d=ImageDraw.Draw(img)
    a=ease(prog(t,0.1,0.5))
    st=back_out(prog(t,0.0,0.6))
    lay=Image.new('RGBA',(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lay)
    pill(lay,W/2,150,"NUR BEI WICHTEL WÜRFEL",font('disp',36),(58,28,140),SUN,shadow=False)
    text_center(ld,W/2,250,"Würfelglück,",font('disp',96),(255,255,255))
    text_center(ld,W/2,360,"das mitdenkt",font('disp',96),(255,255,255))
    paste_scaled(img,lay,W/2,H/2,max(0.01,st),a)
    for i,(ti,sub,col) in enumerate(FEATURES):
        s0=0.8+i*0.9; e=ease_out(prog(t,s0,s0+0.45))
        if e<=0: continue
        y=560+i*285
        lay=Image.new('RGBA',(W,H),(0,0,0,0)); x0=80+(1-e)*-160
        card(lay,(x0,y,x0+920,y+240),46,salpha=70)
        ld=ImageDraw.Draw(lay)
        ld.ellipse((x0+36,y+60,x0+156,y+180),fill=col)
        di=cached(('pd',i),lambda:dice(96,6,col))
        lay.alpha_composite(di,(int(x0+48),int(y+72)))
        ld.text((x0+190,y+48),ti,font=font('disp',46),fill=INK)
        yy=y+120
        for ln in wrap(ld,sub,font('med',36),690): ld.text((x0+190,yy),ln,font=font('med',36),fill=SOFT); yy+=46
        lay.putalpha(lay.getchannel('A').point(lambda v:int(v*e))); img.alpha_composite(lay)
    if t>4.6:
        b=ease(prog(t,4.6,5.0)); pill(img,W/2,1740,"Alles einstellbar in den Optionen",font('bold',38),(58,28,140),(255,255,255),a=b)
    return img

def s_claim(t, dur):
    img=promo_bg()
    g=cached(('tbig',380),lambda:tile(380,8,show_name=False))
    s=back_out(prog(t,0.1,0.7)); paste_scaled(img,g,W/2,720,max(0.01,s))
    # Stopp-Zeichen über dem eigenen Geschenk
    if t>0.8:
        e=back_out(prog(t,0.8,1.3)); lay=Image.new('RGBA',(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lay)
        r=230*e; ld.ellipse((W/2-r,720-r,W/2+r,720+r),outline=(255,255,255),width=int(26*e+1))
        ld.line((W/2-r*0.7,720+r*0.7,W/2+r*0.7,720-r*0.7),fill=(255,255,255),width=int(26*e+1))
        img.alpha_composite(lay)
    a=ease(prog(t,1.2,1.7)); lay=Image.new('RGBA',(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lay)
    y=1040
    for ln in ["Niemand packt sein","eigenes Geschenk aus."]: text_center(ld,W/2,y,ln,font('disp',72),(255,255,255)); y+=92
    lay.putalpha(lay.getchannel('A').point(lambda v:int(v*a))); img.alpha_composite(lay)
    b=ease(prog(t,2.4,2.9)); lay=Image.new('RGBA',(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lay)
    y=1270
    for ln in ["Und keiner nimmt es","wieder mit nach Hause!"]: text_center(ld,W/2,y,ln,font('disp',60),SUN); y+=80
    lay.putalpha(lay.getchannel('A').point(lambda v:int(v*b))); img.alpha_composite(lay)
    c=ease(prog(t,3.6,4.1))
    lay=Image.new('RGBA',(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lay); y=1530
    for ln in wrap(ld,"Die App sorgt geheim dafür, dass am Ende jeder ein fremdes Geschenk hat.",font('med',40),880):
        text_center(ld,W/2,y,ln,font('med',40),(255,255,255)); y+=54
    lay.putalpha(lay.getchannel('A').point(lambda v:int(v*c))); img.alpha_composite(lay)
    return img

def s_outro(t, dur):
    img=background(); confetti(img,t*0.5) if False else None
    s=back_out(prog(t,0.1,0.8)); paste_scaled(img,ICON,W/2,720,1.6*max(0.01,s))
    a=ease(prog(t,0.5,1.0)); lay=Image.new('RGBA',(W,H),(0,0,0,0)); ld=ImageDraw.Draw(lay)
    text_center(ld,W/2,940,"Wichtel Würfel",font('disp',104),INK)
    text_center(ld,W/2,1080,"Einfach würfeln. Geheim bleibt geheim.",font('med',44),SOFT)
    lay.putalpha(lay.getchannel('A').point(lambda v:int(v*a))); img.alpha_composite(lay)
    b=ease(prog(t,1.2,1.7))
    for k,txt in enumerate(["Offline","Ohne Werbung","Für jede Runde"]):
        pill(img,W/2,1240+k*110,txt,font('bold',40),(255,255,255),[PRIMARY,TEAL,CORAL][k],a=ease(prog(t,1.2+k*0.2,1.7+k*0.2)))
    return img

SCENES=[("intro",s_intro,4.5),("color",s_color,6.3),("pool",s_pool,5.0),("turn",s_turn,7.6),("numbers",s_numbers,8.4),
        ("pass",s_pass,7.0),("missed",s_missed,3.6),("six",s_six,6.8),("end",s_end,5.2),("promo",s_promo,6.8),
        ("claim",s_claim,6.0),("outro",s_outro,4.2)]

def frame(scene_idx, i):
    name,fn,dur=SCENES[scene_idx]; t=i/FPS
    img=fn(t,dur)
    fin=0.0 if scene_idx==0 else 0.25; fout=0.0 if scene_idx==len(SCENES)-1 else 0.25
    a=fade_alpha(t,dur,fin,fout) if (fin or fout) else 1
    if name in ("promo","claim"):
        # Werbeblock blendet über Weiß/Hintergrund
        pass
    img=blend_bg(img,a) if a<1 else img
    return img.convert('RGB').tobytes()
