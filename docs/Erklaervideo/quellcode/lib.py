import math, random, os
# Schriften direkt aus der App verwenden
FONT_DIR=os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..','..','app','src','main','assets','fonts')
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageChops
W, H = 1080, 1920
FPS = 30
BG=(255,246,238); INK=(43,37,64); SOFT=(110,103,135); PRIMARY=(106,76,255); PRIM_D=(75,48,217)
PRIM_SOFT=(230,224,255); CORAL=(255,118,87); TEAL=(34,191,175); SUN=(255,197,61); SURF_ALT=(243,238,255)
_fc={}
def font(name,size):
    k=(name,size)
    if k not in _fc:
        f={'disp':'archivo_black.ttf','bold':'poppins_bold.ttf','med':'poppins_medium.ttf','comic':'comic_relief_bold.ttf'}[name]
        _fc[k]=ImageFont.truetype(os.path.join(FONT_DIR,f),size)
    return _fc[k]
GIFTS=[(1,"Rot",0xE53935),(2,"Königsblau",0x1E4FD8),(3,"Gelb",0xFDD835),(4,"Dunkelgrün",0x2E7D32),(5,"Orange",0xFB8C00),(6,"Lila",0x8E24AA),(7,"Türkis",0x00B8C8),(8,"Pink",0xFF4FA3),(9,"Braun",0x7B5137),(10,"Schwarz",0x212121),(11,"Weiß",0xFAFAFA),(12,"Hellgrün",0x9BD65B),(13,"Himmelblau",0x8FCBFF),(14,"Grau",0x9E9E9E),(15,"Bordeaux",0x8A1538),(16,"Rosa",0xF9C6DA)]
def rgb(h): return ((h>>16)&255,(h>>8)&255,h&255)
def lum(c): r,g,b=[x/255 for x in c]; return .2126*r+.7152*g+.0722*b
def ease(t): t=max(0,min(1,t)); return t*t*(3-2*t)
def ease_out(t): t=max(0,min(1,t)); return 1-(1-t)**3
def back_out(t):
    t=max(0,min(1,t)); c1=1.70158; c3=c1+1; return 1+c3*(t-1)**3+c1*(t-1)**2
def clamp01(x): return max(0,min(1,x))
def prog(t,a,b): return clamp01((t-a)/(b-a))

def shadow_layer(size, box, radius, blur, color=(0,0,0,60), off=(0,8)):
    """RGBA-Ebene mit weichem Schatten für ein abgerundetes Rechteck."""
    m=Image.new('RGBA',size,(0,0,0,0)); d=ImageDraw.Draw(m)
    x0,y0,x1,y1=box; d.rounded_rectangle((x0+off[0],y0+off[1],x1+off[0],y1+off[1]),radius,fill=color)
    return m.filter(ImageFilter.GaussianBlur(blur))

def card(img, box, radius=44, fill=(255,255,255), shadow=True, blur=22, salpha=45):
    if shadow:
        pad=blur*3; x0,y0,x1,y1=box
        sz=(int(x1-x0+2*pad),int(y1-y0+2*pad))
        s=shadow_layer(sz,(pad,pad,pad+x1-x0,pad+y1-y0),radius,blur,(40,20,80,salpha),(0,int(blur*0.6)))
        img.alpha_composite(s,(int(x0-pad),int(y0-pad)))
    ImageDraw.Draw(img).rounded_rectangle(box,radius,fill=fill)

def text_center(d, cx, y, s, f, fill):
    w=d.textlength(s,font=f); d.text((cx-w/2,y),s,font=f,fill=fill)

def wrap(d, s, f, maxw):
    words=s.split(' '); lines=[]; cur=''
    for w in words:
        t=(cur+' '+w).strip()
        if d.textlength(t,font=f)<=maxw: cur=t
        else: lines.append(cur); cur=w
    if cur: lines.append(cur)
    return lines

def gradient(size, c1, c2, diag=True):
    w,h=size
    x=np.linspace(0,1,w)[None,:]; y=np.linspace(0,1,h)[:,None]
    t=(x+y)/2 if diag else y
    arr=np.zeros((h,w,4),np.uint8)
    for i in range(3): arr[...,i]=(c1[i]+(c2[i]-c1[i])*t).astype(np.uint8)
    arr[...,3]=255
    return Image.fromarray(arr,'RGBA')
import numpy as np

def wave_header(w,h,c1,c2,wave=70):
    g=gradient((w,h),c1,c2)
    mask=Image.new('L',(w,h),0); d=ImageDraw.Draw(mask)
    pts=[(0,0),(w,0),(w,h-wave)]
    # Bezier-Kurve unten
    def bez(p0,p1,p2,p3,n=40):
        return [((1-t)**3*p0[0]+3*(1-t)**2*t*p1[0]+3*(1-t)*t*t*p2[0]+t**3*p3[0],(1-t)**3*p0[1]+3*(1-t)**2*t*p1[1]+3*(1-t)*t*t*p2[1]+t**3*p3[1]) for t in np.linspace(0,1,n)]
    pts+=bez((w,h-wave),(w*0.72,h+wave*0.15),(w*0.45,h-wave*1.6),(w*0.2,h-wave*0.45))
    pts+=bez((w*0.2,h-wave*0.45),(w*0.1,h-wave*0.1),(w*0.05,h),(0,h-wave*0.2))
    d.polygon(pts,fill=255)
    out=Image.new('RGBA',(w,h),(0,0,0,0)); out.paste(g,(0,0),mask)
    bub=Image.new('RGBA',(w,h),(0,0,0,0)); bd=ImageDraw.Draw(bub)
    bd.ellipse((w*0.9-h*0.45,-h*0.35,w*0.9+h*0.45,h*0.55),fill=(255,255,255,30))
    bd.ellipse((w*0.06-h*0.22,h*0.53,w*0.06+h*0.22,h*0.97),fill=(255,255,255,30))
    bub.putalpha(ImageChops.multiply(bub.getchannel('A'),mask))
    out.alpha_composite(bub)
    return out

# ------------------------------------------------------------ Geschenk-Kachel
def tile(size, gid, unwrapped=False, pool=False, glow=False, nogift=False, show_name=True, h=None):
    w=size; hh=h or size; m=min(w,hh)
    pad=int(m*0.085); r=int(m*0.18)
    img=Image.new('RGBA',(w,hh),(0,0,0,0))
    box=(pad,pad,w-pad,hh-pad)
    if nogift:
        if glow:
            img.alpha_composite(shadow_layer((w,hh),(box[0]-4,box[1]-4,box[2]+4,box[3]+4),r,m*0.04,(255,179,0,190),(0,0)))
        d=ImageDraw.Draw(img); d.rounded_rectangle(box,r,fill=SURF_ALT)
        # gestrichelter Rahmen
        dash=Image.new('RGBA',(w,hh),(0,0,0,0)); dd=ImageDraw.Draw(dash)
        dd.rounded_rectangle(box,r,outline=PRIMARY,width=max(3,int(m*0.025)))
        cut=Image.new('L',(w,hh),255); cd=ImageDraw.Draw(cut)
        step=int(m*0.1)
        for k in range(-hh,w,step): cd.line((k,0,k+hh,hh),fill=0,width=int(step*0.4))
        dash.putalpha(ImageChops.multiply(dash.getchannel('A'),cut)); img.alpha_composite(dash)
        d=ImageDraw.Draw(img)
        text_center(d,w/2,hh/2-m*0.32,'?',font('disp',int(m*0.34)),PRIMARY)
        text_center(d,w/2,box[3]-m*0.2,'Kein Geschenk',font('bold',int(m*0.09)),PRIM_D)
        return img
    _,name,hexc=GIFTS[gid-1]; c=rgb(hexc); L=lum(c)
    tc=(30,26,43) if L>0.6 else (255,255,255)
    if glow:
        gcol=(123,92,255) if gid in (3,5,9) else (255,179,0)
        img.alpha_composite(shadow_layer((w,hh),(box[0]-5,box[1]-5,box[2]+5,box[3]+5),r+5,m*0.045,gcol+(200,),(0,0)))
        ImageDraw.Draw(img).rounded_rectangle((box[0]-5,box[1]-5,box[2]+5,box[3]+5),r+5,fill=gcol)
    else:
        img.alpha_composite(shadow_layer((w,hh),box,r,m*0.035,(0,0,0,60),(0,int(m*0.02))))
    d=ImageDraw.Draw(img); d.rounded_rectangle(box,r,fill=c)
    # Glanz
    gl=Image.new('RGBA',(w,hh),(0,0,0,0)); gd=ImageDraw.Draw(gl)
    cx0=box[0]+(box[2]-box[0])*0.25; R=max(box[2]-box[0],box[3]-box[1])*0.45
    gd.ellipse((cx0-R,box[1]-R,cx0+R,box[1]+R),fill=(255,255,255,34))
    msk=Image.new('L',(w,hh),0); ImageDraw.Draw(msk).rounded_rectangle(box,r,fill=255)
    gl.putalpha(ImageChops.multiply(gl.getchannel('A'),msk)); img.alpha_composite(gl)
    d=ImageDraw.Draw(img)
    if L>0.8: d.rounded_rectangle(box,r,outline=tuple(int(x*0.82) for x in c),width=max(2,int(m*0.018)))
    name_fits=show_name and hh>m*0.75
    cy=hh/2-m*0.06 if name_fits else hh/2
    dr=m*0.24
    disc=Image.new('RGBA',(w,hh),(0,0,0,0)); ImageDraw.Draw(disc).ellipse((w/2-dr,cy-dr,w/2+dr,cy+dr),fill=(255,255,255,51 if tc==(255,255,255) else 85))
    img.alpha_composite(disc); d=ImageDraw.Draw(img)
    f=font('disp',int(m*0.28)); s=str(gid); bb=d.textbbox((0,0),s,font=f)
    d.text((w/2-(bb[2]+bb[0])/2,cy-(bb[3]+bb[1])/2),s,font=f,fill=tc)
    if name_fits:
        f2=font('bold',int(m*0.105)); text_center(d,w/2,box[3]-m*0.19,name,f2,tc)
    if pool:
        f3=font('bold',int(m*0.085)); tw=d.textlength('Pool',font=f3); bh=m*0.13; bw=tw+m*0.12
        top=box[1]+m*0.07; d.rounded_rectangle((w/2-bw/2,top,w/2+bw/2,top+bh),bh/2,fill=(255,255,255,242))
        bb=d.textbbox((0,0),'Pool',font=f3); d.text((w/2-(bb[2]+bb[0])/2,top+bh/2-(bb[3]+bb[1])/2),'Pool',font=f3,fill=PRIM_D)
    if unwrapped:
        br=m*0.12; bx=box[2]-br-m*0.05; by=box[1]+br+m*0.05
        img.alpha_composite(shadow_layer((w,hh),(bx-br,by-br,bx+br,by+br),br,m*0.02,(0,0,0,70),(0,2)))
        d=ImageDraw.Draw(img); d.ellipse((bx-br,by-br,bx+br,by+br),fill=(255,255,255))
        d.line([(bx-br*0.45,by),(bx-br*0.1,by+br*0.38),(bx+br*0.5,by-br*0.35)],fill=TEAL,width=max(3,int(m*0.035)),joint='curve')
    return img

# ------------------------------------------------------------ Avatar (wie AvatarView)
BGC=[0xFFE3D6,0xE3F7F3,0xEDE7FF,0xFFF2C7,0xE0F0FF,0xFFE0EE]
BODY=[0xFF7657,0x22BFAF,0x6A4CFF,0xFFC53D,0x4DA3FF,0xFF5FA2,0x8BD450,0xB57CFF,0xFF9F43,0x2EC4D6]
def avatar(s, seed):
    S=s*2; img=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(img)
    rnd=random.Random(seed)
    bg=rgb(rnd.choice(BGC)); body=rgb(rnd.choice(BODY)); shape=rnd.randrange(3); eyes=1+rnd.randrange(3); mouth=rnd.randrange(4); extra=rnd.randrange(4); cheeks=rnd.random()<.5
    d.ellipse((0,0,S,S),fill=bg)
    cx,cy,bw,bh=S/2,S*0.56,S*0.34,S*0.33
    dk=tuple(int(x*0.85) for x in body)
    if extra==0:
        d.polygon([(cx-bw*0.8,cy-bh*0.5),(cx-bw*0.95,cy-bh*1.35),(cx-bw*0.35,cy-bh*0.8)],fill=dk)
        d.polygon([(cx+bw*0.8,cy-bh*0.5),(cx+bw*0.95,cy-bh*1.35),(cx+bw*0.35,cy-bh*0.8)],fill=dk)
    elif extra==1:
        d.line((cx,cy-bh*0.8,cx+bw*0.2,cy-bh*1.45),fill=dk,width=int(S*0.035)); r=S*0.05
        d.ellipse((cx+bw*0.2-r,cy-bh*1.45-r,cx+bw*0.2+r,cy-bh*1.45+r),fill=SUN)
    elif extra==2:
        r=S*0.11
        for sx in (-1,1): d.ellipse((cx+sx*bw*0.85-r,cy-bh*0.75-r,cx+sx*bw*0.85+r,cy-bh*0.75+r),fill=dk)
    else:
        for i in range(-2,3):
            x=cx+i*bw*0.25; d.polygon([(x-bw*0.14,cy-bh*0.8),(x+i*bw*0.06,cy-bh*(1.25+(0.15 if i==0 else 0))),(x+bw*0.14,cy-bh*0.8)],fill=dk)
    if shape==0: d.ellipse((cx-bw*1.02,cy-bw*1.02,cx+bw*1.02,cy+bw*1.02),fill=body)
    elif shape==1: d.rounded_rectangle((cx-bw,cy-bh,cx+bw,cy+bh*1.05),bw*0.55,fill=body)
    else: d.rounded_rectangle((cx-bw,cy-bh*1.05,cx+bw,cy+bh),bw*0.7,fill=body)
    hl=Image.new('RGBA',(S,S),(0,0,0,0)); r=bw*0.28; ImageDraw.Draw(hl).ellipse((cx-bw*0.35-r,cy-bh*0.45-r,cx-bw*0.35+r,cy-bh*0.45+r),fill=(255,255,255,51)); img.alpha_composite(hl); d=ImageDraw.Draw(img)
    ey=cy-bh*0.18; er=S*(0.12 if eyes==1 else 0.085)
    xs=[cx] if eyes==1 else ([cx-bw*0.42,cx+bw*0.42] if eyes==2 else [cx-bw*0.55,cx,cx+bw*0.55])
    look=(rnd.random()-0.5)*er*0.6
    for i,x in enumerate(xs):
        yy=ey-(bh*0.2 if eyes==3 and i==1 else 0)
        d.ellipse((x-er,yy-er,x+er,yy+er),fill=(255,255,255)); r=er*0.5
        d.ellipse((x+look-r,yy+er*0.1-r,x+look+r,yy+er*0.1+r),fill=INK); r=er*0.16
        d.ellipse((x+look+er*0.18-r,yy-er*0.12-r,x+look+er*0.18+r,yy-er*0.12+r),fill=(255,255,255))
    my=cy+bh*0.45
    if mouth==0: d.arc((cx-bw*0.4,my-bh*0.35,cx+bw*0.4,my+bh*0.2),20,160,fill=INK,width=int(S*0.03))
    elif mouth==1:
        d.pieslice((cx-bw*0.3,my-bh*0.15,cx+bw*0.3,my+bh*0.35),0,180,fill=INK); d.ellipse((cx-bw*0.15,my+bh*0.08,cx+bw*0.15,my+bh*0.34),fill=(255,143,163))
    elif mouth==2:
        d.rounded_rectangle((cx-bw*0.38,my-bh*0.12,cx+bw*0.38,my+bh*0.25),bh*0.15,fill=INK)
        d.rectangle((cx-bw*0.25,my-bh*0.12,cx-bw*0.05,my+bh*0.02),fill=(255,255,255)); d.rectangle((cx+bw*0.05,my-bh*0.12,cx+bw*0.25,my+bh*0.02),fill=(255,255,255))
    else:
        r=bw*0.13; d.ellipse((cx-r,my+bh*0.05-r,cx+r,my+bh*0.05+r),fill=INK)
    if cheeks:
        ch=Image.new('RGBA',(S,S),(0,0,0,0)); cd=ImageDraw.Draw(ch); r=S*0.045
        for sx in (-1,1): cd.ellipse((cx+sx*bw*0.68-r,my-bh*0.1-r,cx+sx*bw*0.68+r,my-bh*0.1+r),fill=(255,95,126,85))
        img.alpha_composite(ch)
    return img.resize((s,s),Image.LANCZOS)

# ------------------------------------------------------------ Würfel
def dice(s, face, pip=PRIMARY):
    S=s*2; img=Image.new('RGBA',(S,S),(0,0,0,0)); pad=S*0.1
    img.alpha_composite(shadow_layer((S,S),(pad,pad,S-pad,S-pad),S*0.18,S*0.05,(0,0,0,70),(0,int(S*0.03))))
    d=ImageDraw.Draw(img); d.rounded_rectangle((pad,pad,S-pad,S-pad),S*0.18,fill=(255,255,255))
    w=S-2*pad; pr=w*0.09; l=pad+w*0.25; m=S/2; r=pad+w*0.75; t=l; b=r
    pos={1:[(m,m)],2:[(l,t),(r,b)],3:[(l,t),(m,m),(r,b)],4:[(l,t),(r,t),(l,b),(r,b)],5:[(l,t),(r,t),(m,m),(l,b),(r,b)],6:[(l,t),(r,t),(l,m),(r,m),(l,b),(r,b)]}[face]
    for x,y in pos:
        rr=pr*(1.2 if face==1 else 1); d.ellipse((x-rr,y-rr,x+rr,y+rr),fill=pip)
    return img.resize((s,s),Image.LANCZOS)

def finger(img, x, y, press=0.0, alpha=1.0):
    """Tipp-Indikator: weißer Kreis mit Ring + Ripple."""
    lay=Image.new('RGBA',img.size,(0,0,0,0)); d=ImageDraw.Draw(lay)
    if press>0:
        R=40+press*90; a=int(160*(1-press)*alpha)
        d.ellipse((x-R,y-R,x+R,y+R),outline=(255,255,255,a),width=8)
    r=38*(1-0.15*min(1,press*3)) if press>0 else 38
    d.ellipse((x-r-6,y-r-6,x+r+6,y+r+6),fill=(43,37,64,int(70*alpha)))
    d.ellipse((x-r,y-r,x+r,y+r),fill=(255,255,255,int(230*alpha)))
    img.alpha_composite(lay)
