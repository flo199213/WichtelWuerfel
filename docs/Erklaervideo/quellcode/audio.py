import numpy as np, wave
from video import SCENES
R=44100
starts={}; acc=0
for name,fn,dur in SCENES: starts[name]=acc; acc+=dur
TOTAL=acc
out=np.zeros(int((TOTAL+1)*R))
def add(sig, t, vol=1.0):
    s=int(t*R); e=min(len(out),s+len(sig)); out[s:e]+=sig[:e-s]*vol

def tone(midi, dur, vol=1.0, bright=1.0):
    f=440*2**((midi-69)/12); n=int((dur+0.4)*R); t=np.arange(n)/R
    att=np.minimum(1,t/0.008); dec=np.exp(-t*(2.2/max(0.15,dur))); rel=np.where(t>dur,np.exp(-(t-dur)*14),1); w=2*np.pi*f*t
    return (np.sin(w)+0.3*bright*np.sin(2*w)*np.exp(-t*6)+0.12*bright*np.sin(3*w)*np.exp(-t*10))*att*dec*rel*vol
def melody(notes):
    end=max(t+d+0.4 for t,m,d,v in notes); sig=np.zeros(int(end*R)+10)
    for t0,m,d,v in notes:
        x=tone(m,d,v); s=int(t0*R); sig[s:s+len(x)]+=x[:len(sig)-s]
    return sig/np.abs(sig).max()

START=melody([(0,72,.35,.8),(.13,76,.35,.8),(.26,79,.35,.8),(.39,81,.3,.7),(.52,79,.25,.7),(.7,84,.9,.9),(.7,76,.9,.45),(.7,79,.9,.45)])
WIN=melody([(0,67,.2,.7),(.11,67,.2,.7),(.22,67,.2,.7),(.36,72,.45,.9),(.36,64,.45,.4),(.8,71,.2,.7),(.94,72,.2,.7),(1.08,74,.2,.7),(1.22,76,.4,.85),(1.6,74,.18,.7),(1.74,76,.18,.7),(1.9,79,1.2,1),(1.9,84,1.2,.6),(1.9,72,1.2,.5),(1.9,76,1.2,.5),(1.9,60,1.2,.45)])
CHIME=melody([(0,88,.45,.8),(.08,91,.45,.8),(.16,96,.6,.9),(.30,100,.7,.6),(.30,91,.7,.35)])
def bell():
    L=int(1.9*R); o=np.zeros(L); P=[(1,1,1.4),(2.32,.6,1.9),(2.95,.35,2.4),(4.25,.45,3),(5.4,.25,3.8),(6.63,.3,4.5),(8.9,.15,6)]
    for k,s in enumerate([0,.38,.76]):
        st=int(s*R); n=L-st; t=np.arange(n)/R; x=sum(a*np.sin(2*np.pi*1050*r*t+r)*np.exp(-t*d) for r,a,d in P)
        x+=np.random.default_rng(k).standard_normal(n)*np.exp(-t*90)*0.6; o[st:]+=x*np.minimum(1,t/0.002)
    return o/np.abs(o).max()
BELL=bell()
def tap():
    t=np.arange(int(0.08*R))/R; return np.sin(2*np.pi*(1400-6000*t)*t)*np.exp(-t*60)
def pop(m=84):
    return tone(m,0.08,1.0,0.5)[:int(0.35*R)]
def rattle(dur=1.1):
    n=int(dur*R); o=np.zeros(n); rng=np.random.default_rng(3); t=0.0
    while t<dur-0.05:
        k=int(t*R); c=rng.standard_normal(int(0.025*R))*np.exp(-np.arange(int(0.025*R))/R*180)
        o[k:k+len(c)]+=c[:n-k]*(0.9-0.5*t/dur); t+=0.045+0.11*(t/dur)**1.5
    return o/np.abs(o).max()
def whoosh(dur=0.7):
    n=int(dur*R); x=np.random.default_rng(5).standard_normal(n); t=np.arange(n)/R
    k=np.ones(30)/30; x=np.convolve(x,k,'same'); env=np.sin(np.pi*t/dur)**2
    return x*env/np.abs(x*env).max()
def thud():
    t=np.arange(int(0.5*R))/R; return np.sin(2*np.pi*(90*np.exp(-t*4))*t)*np.exp(-t*7)

# ---------------- Hintergrundmusik: sanfte Arpeggios (eigene Komposition), 100 BPM
beat=60/100
chords=[[60,64,67,72],[57,60,64,69],[53,57,60,65],[55,59,62,67]]   # C, a, F, G
music=np.zeros_like(out)
def madd(sig,t,v):
    s=int(t*R); e=min(len(music),s+len(sig)); music[s:e]+=sig[:e-s]*v
t=0.0; bar=0
promo_s=starts['promo']; promo_e=starts['claim']+6.0
while t<TOTAL-1.0:
    ch=chords[bar%4]
    for i in range(8):
        tt=t+i*beat/2
        if tt>=TOTAL-0.5: break
        n=ch[[0,1,2,3,2,1,2,3][i]]+12
        madd(tone(n,beat*0.45,0.5,0.6),tt,1.0)
    madd(tone(ch[0]-12,beat*3.6,0.6,0.3),t,1.0)       # Bass
    if promo_s<=t<promo_e:                              # etwas mehr Energie im Werbeblock
        for i in range(4):
            k=np.arange(int(0.25*R))/R; madd(np.sin(2*np.pi*(120*np.exp(-k*18))*k)*np.exp(-k*14),t+i*beat,0.9)
            hn=np.random.default_rng(i).standard_normal(int(0.05*R))*np.exp(-np.arange(int(0.05*R))/R*120)
            madd(hn,t+i*beat+beat/2,0.25)
    t+=4*beat; bar+=1
music/=np.abs(music).max()
# Lautstärke-Hüllkurve: leise, unter lauten Effekten abgesenkt, Ein-/Ausblenden
tt=np.arange(len(music))/R
env=np.full(len(music),0.16)
env*=np.clip(tt/1.5,0,1)*np.clip((TOTAL-tt)/2.0,0,1)
def duck(a,b,level=0.4):
    m=(tt>a)&(tt<b); env[m]*=level
duck(starts['six']+0.9,starts['six']+6.5,0.5)
duck(starts['end'],starts['end']+3.8,0.35)

# ---------------- Effekte
S=starts
add(START,S['intro']+0.25,0.55)
add(tap(),S['color']+2.2,0.5); add(pop(91),S['color']+2.25,0.25); add(tap(),S['color']+4.0,0.5)
for k in range(6): add(pop(79+k*2),S['pool']+0.4+k*0.18+0.55,0.22)
add(pop(86),S['pool']+2.5,0.25)
add(tap(),S['turn']+1.8,0.5); add(rattle(),S['turn']+2.6,0.45); add(pop(84),S['turn']+3.7,0.3)
for i in range(6): add(pop(76+i*2),S['numbers']+0.3+i*1.15,0.3)
add(whoosh(1.3),S['pass']+1.0,0.25); add(whoosh(1.1),S['pass']+4.4,0.22)
add(pop(84),S['missed']+0.8,0.25)
add(CHIME,S['six']+1.0,0.55); add(BELL,S['six']+4.1,0.75)
add(WIN,S['end']+0.2,0.6)
for i in range(4): add(pop(81+i*3),S['promo']+0.8+i*0.9,0.3)
add(thud(),S['claim']+0.8,0.6); add(CHIME,S['claim']+2.4,0.35)
add(START,S['outro']+0.1,0.45)

mix=out+music*env
mix/=max(1.0,np.abs(mix).max()/0.95)
pcm=(np.stack([mix,mix],1)*32767).astype(np.int16)
w=wave.open('audio.wav','wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(R); w.writeframes(pcm.tobytes()); w.close()
print('Gesamtlänge',TOTAL)
