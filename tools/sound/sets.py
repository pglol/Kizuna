"""Kizuna's fight sounds, bred from real recordings (made for the game by a friend of its owner): python sets.py CUTS.pkl OUT
Cuts with a voice in them (VOICE) are never used. Sets: tight (the game's own), raw, big, and three offspring: bone, deep, soft."""
import pickle,math,functools,numpy as np
from scipy.signal import butter,sosfilt
R=48000; B=[]; VOICE={12,13,28}
def load(f): B[:]=pickle.load(open(f,'rb'))
def f_(x,t,c,o=2): return sosfilt(butter(o,c,t,fs=R,output='sos'),x)
def kw(x): return f_(x,'high',60)+.58*f_(x,'high',1700,1)
def short(x): x=np.pad(x,(0,R//5)); c=np.cumsum(kw(x)**2); w=R//10; return 10*math.log10((c[w:]-c[:-w]).max()/w+1e-12)
def whole(i): assert i not in VOICE,i; return B[i]['x'].copy()
def strike(i):
    """A cut from the instant it strikes: whatever swing leads up to it left off."""
    x=whole(i); h=f_(x,'high',120); n=96; e=np.sqrt(np.convolve(h*h,np.ones(n)/n)[:len(h)][::n])+1e-5; best=max((k for k in range(1,len(e)-3) if k*n<.3*R),key=lambda k:e[k:k+4].max()-e[max(0,k-4):k].max()); return x[max(0,(best-1)*n-48):].copy()
def tail(x,hold,fall):
    t=np.arange(len(x))/R*1000; x=x*np.where(t<hold,1,np.exp(-np.maximum(0,t-hold)/fall*4.6)); k=min(len(x),int((hold+fall*1.3)/1000*R)); x=x[:k].copy(); q=min(k,R//200); x[-q:]*=np.linspace(1,0,q); return x
def mix(*p):
    o=np.zeros(max(len(x)+int(at/1000*R) for x,db,at in p))
    for x,db,at in p: i=int(at/1000*R); o[i:i+len(x)]+=x/(np.abs(x).max()+1e-9)*10**(db/20)
    return o
def low(x,hz,db): h=f_(x,'high',hz); return h+(x-h)*10**(db/20)
def high(x,hz,db): l=f_(x,'low',hz,1); return l+(x-l)*10**(db/20)
def pitch(x,st): return np.interp(np.arange(0,len(x)-1,2**(st/12)),np.arange(len(x)),x)
def drive(x,g): x=x/np.abs(x).max(); return np.tanh(g*x)/np.tanh(g)
CRACK=[32,33,34,36,35,37]; SNAP=[3,42,48,51,47,40]
# every move has recordings of its own: none is used for two of them, so no two moves are ever the same sound
SETS=dict(hit_light=[32,33,34,36,35,37],hit=[3,19,42,48,51,47],hit_heavy=[5,4,1,2,20],kick_light=[21,57,58,22],kick=[14,17,23,40,16],kick_heavy=[31,10,18,67,25],hit_last=[0,6,15],finisher=[66,43,8],
 guard=[39,50,60],guard_heavy=[41,53],perfect=[65,26],guard_break=[46,59],body_fall=[56,55,49,29],body_slam=[24,63],wall_slam=[9,44,52],swing_light=[70,71,45],swing=[68,69,7,30],swing_heavy=[72,73,54],dodge=[11,61],vanish=[64,54],land=[41,62],step=[41,61,62],grab=[60,53],cloth=[62,50,61])
# what the owner picked by ear (1 January 2027): big, but for these five
PICK=dict.fromkeys(SETS,'big')|dict.fromkeys(('kick_heavy','hit_last','body_fall','wall_slam','guard_break'),'tight')
# how far each move's layers are moved from the others' (semitones), and where in the lists it starts
OWN=dict(hit_light=(2,0),kick_light=(-2,2),hit=(0,1),kick=(-4,3),hit_heavy=(-1,4),kick_heavy=(-6,5),hit_last=(3,2),finisher=(-3,0),body_slam=(-5,1),body_fall=(-7,3),wall_slam=(4,4),guard=(1,5),guard_heavy=(-3,3))
LIGHT,MID,HEAVY=('hit_light','kick_light'),('hit','kick'),('hit_heavy','kick_heavy','hit_last','finisher')
AIR=('swing_light','swing','swing_heavy','dodge','vanish','cloth')
LEVEL=dict(hit_light=-3,kick_light=-3,hit=0,kick=.5,hit_heavy=3.5,kick_heavy=4,hit_last=4.5,finisher=6.5,guard=-4,guard_heavy=-1,perfect=2,guard_break=4,body_fall=-1,body_slam=4,wall_slam=4,swing_light=-14,swing=-12,swing_heavy=-9,dodge=-13,vanish=-6,land=-11,step=-22,grab=-6,cloth=-16)
STYLES=('mine','tight','raw','big','bone','deep','soft')
def bred(a,b,k,j):
    """A new one out of two: the strike of one on the body of another, its weight or its edge moved a little."""
    h=f_(a,'high',500 if k%2 else 900); l=f_(pitch(b,j(-2.5,2.5)),'low',500 if k%2 else 900); return mix((h,j(-3,1),0),(l,0,j(0,4)))
@functools.lru_cache(None)
def take(n,st,i):
    if st=='mine': st=PICK[n]
    q=SETS[n]; c=q[i%len(q)]; rng=np.random.default_rng(sum(map(ord,n+st))*31+i); j=lambda a,b:rng.uniform(a,b); again=i//len(q); off,at0=OWN.get(n,(0,0)); pk=lambda l:l[(i*(1+again)+again*2+at0)%len(l)]; bend=(j(-.9,.9) if again else 0)
    if n in AIR:
        L={'swing_light':.12,'dodge':.15,'swing':.17,'cloth':.1}.get(n,.27); x=f_(pitch(whole(c),bend+{'swing_heavy':-4,'vanish':2}.get(n,0)+{'deep':-3,'bone':2}.get(st,0)),'high',180); k=min(len(x),int(L*R)); x=x[:k]*np.sin(np.linspace(.12,np.pi,k))**.8
        if st=='soft': x=high(x,1800,-8)
        if n=='vanish': x=mix((x,0,0),(tail(strike(pk(CRACK)),18,35),-7,k/R*1000*.62))
    elif n in('step','land'): x=tail(f_(pitch(strike(c),bend),'low',1400),14,45 if n=='step' else 90)
    elif n in('guard','guard_heavy'):
        x=pitch(strike(c),bend*2.6+{'deep':-3,'bone':2}.get(st,0)); x=mix((tail(low(x,170,-8 if n=='guard' else -3),35,70),0,0),(tail(strike(pk([34,33,36])),8,22),-15 if st=='soft' else -5 if st=='bone' else -9,0))
    else:
        x=pitch(strike(c),bend);
        if again and len(q)>1: x=bred(x,strike(q[(i+again)%len(q)]),again,j)
        lt,md,hv=n in LIGHT,n in MID,n in HEAVY; cr=pitch(strike(pk(CRACK)),off+j(-1,1)); sn=pitch(strike(pk(SNAP)),off+j(-1,1)); sub=pitch(f_(strike(pk([5,20,1,4])),'low',110),off/3+j(-1,1)); wide=tail(pitch(strike(pk([24,63,9,56])),off+j(-1,1)),60,180)
        if st=='raw': pass
        elif st=='tight': x=mix((tail(low(x,90,-7),30,60),0,0),(tail(low(sn,70,-6),25,60),-7,0)) if lt else mix((tail(low(x,65,-4),55,110),0,0),(tail(cr,10,25),-7,0)) if md else mix((tail(x,120,260),0,0),(tail(cr,12,30),-5,0)) if hv and n!='finisher' else mix((tail(x,260,600),0,0),(wide,-5,0),(tail(cr,12,30),-4,0)) if hv else tail(x,120,280)
        elif st=='big': x=drive(mix((x,0,0),(tail(sn,40,90),-2,0)) if lt else mix((tail(x,90,180),0,0),(tail(sn,50,90),-5,0),(tail(cr,12,25),-6,0)) if md else mix((x,0,0),(tail(sub,200,350),1,0),(wide,-4,0),(tail(cr,12,30),-4,0)),1.8)
        elif st=='bone': # hard knuckle on bone: the crack leads, twice in a heavy, little weight under it
            y=tail(low(x,110,-9 if lt else -6 if md else -2),25 if lt else 40 if md else 90,55 if lt else 85 if md else 200); x=mix((high(cr,1500,3),0,0),(y,-3 if lt else -2 if md else 0,0),*([(tail(pitch(strike(pk(CRACK[1:])),-2),12,30),-6,24)] if hv else [])); x=tail(x,60 if lt else 90 if md else 240,70)
        elif st=='deep': # far down in the chest: everything lower and slower, the edge taken off
            x=mix((tail(pitch(x,-4),40 if lt else 70 if md else 170,80 if lt else 140 if md else 380),0,0),(tail(pitch(sub,-2),40 if lt else 70 if md else 200,70 if lt else 130 if md else 320),-9 if lt else -5 if md else -1,0),(tail(high(sn,2500,-6),15,40),-7,0)); x=drive(x,1.4)
        else: # soft: a gloved, muffled blow with cloth over it, easy on the ear for hours
            x=mix((tail(high(low(x,80,-3),1600,-9),30 if lt else 55 if md else 120,60 if lt else 110 if md else 240),0,0),(tail(high(f_(whole(pk([62,61,50])),'high',250),2600,-4),30,50),-11,0))
    x=f_(x,'high',28); x=x*10**((-14-short(x))/20); p=np.abs(x).max(); return x
def count(n): return 8 if n in LIGHT+MID+('hit_heavy','kick_heavy','guard') else 6 if n in('swing','swing_light','swing_heavy','step') else 4

FAR=dict(finisher=40,hit_heavy=32,kick_heavy=32,hit_last=32,body_slam=32,wall_slam=32,guard_break=32,swing=14,swing_light=12,swing_heavy=16,dodge=12,cloth=10,step=12,land=14)
def build(out,sets=(('deep','deep'),('picks','mine'),('bone','bone'),('soft','soft'))):
    """Every take as a file, its loudness in it, and sounds.json beside them (see Sfx.java: the same distances)."""
    import soundfile as sf,json,os,shutil
    d=os.path.join(out,'sounds','fight'); shutil.rmtree(d,ignore_errors=True); js={}
    for name,st in sets: # (deep: the owner's choice, and the game's own)
        os.makedirs(os.path.join(d,name),exist_ok=True)
        for n in SETS:
            l=[]
            for i in range(count(n)):
                x=take(n,st,i)*10**((LEVEL[n]-5)/20); a=np.abs(x); x=np.where(a>.7,np.sign(x)*(.7+.27*np.tanh((a-.7)/.27)),x); sf.write(os.path.join(d,name,f'{n}_{i}.ogg'),x,R,format='OGG',subtype='VORBIS')
                l+=[dict(name=f'kata_core:fight/{name}/{n}_{i}',pitch=p,preload=True,attenuation_distance=FAR.get(n,24)) for p in (.97,1,1.03)]
            js[('' if name=='deep' else name+'.')+n]=dict(sounds=l)
    json.dump(js,open(os.path.join(out,'sounds.json'),'w'),indent=0); print(len(js),'events',sum(len(f) for _,_,f in os.walk(d)),'files')
if __name__=='__main__':
    import sys; load(sys.argv[1]); build(sys.argv[2])
