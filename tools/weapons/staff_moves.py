# python tools/weapons/staff_moves.py: writes the staff's moves (M) into staff.json, each blow aimed dead ahead
import json,re
import os; R=os.path.dirname(os.path.abspath(__file__)).replace('\\','/')+'/../..'
p=R+'/kata-core/src/main/resources/kata_core/weapon_moves/staff.json'; s=open(p,encoding='utf8').read()
new={
"wheelR":"y30 c4,12,0 r20,0,10,28 k-26,0,-10,34 g-10.5,4,-3 o-99 l-62,-16,-6,80",
"wheelL":"y-26 c4,-14,0 r24,0,10,24 k-30,0,-10,40 g10.5,4,-3 p1 o-99 a-62,16,6,80",
"over":"y26 c-4,8,0 r14,0,10,26 k-24,0,-10,32 g-6,-7.5,-3 o-99 l-50,-18,-10,76",
"front":"y16 c4,4,0 r18,0,10,28 k-26,0,-10,34 g0,4,-9.5 o3",
}
s=re.sub(r'\n    "(wheelR|wheelL|over|front)": "[^"]*",','',s)
s=s.replace('\n    "wheelA"',''.join(f'\n    "{k}": "{v}",' for k,v in new.items())+'\n    "wheelA"',1)
C='d.04,-.08,-1 x1,0,0'; B='d-.12,.1,.98 x0,-1,0'; T='d0,-.03,-1'; R='d0,-.03,-1 x1,0,0'; SD='d-.05,0,-1 x0,-1,0'; LO='d-.04,.42,-.9 x0,-1,0'; SC='d-.05,.5,.86 x-1,0,0'; HI='x0,-.85,-.53'
Z='d0,-1,0 x0,0,1'
M={
'crown':(.30,.68,f"0 wheelR {C} s-340 | 0.10 wheelR {C} s-235 | 0.20 high {C} g-8,-3,-4 o5 s-95 | 0.30 strike {C} | 0.38 strikeEnd {C} s36 | 0.45 front {C} g1,1,-9.5 s115 | 0.54 wheelL {C} s215 | 0.68 wheelL {C} s345"),
'other_end':(.28,.62,f"0 wheelL {B} s-200 | 0.08 buttLoad {B} g5,2,-8 o4 s-150 | 0.17 buttLoad {B} g3,4,-9 s-80 | 0.28 butt {B} | 0.36 buttEnd {B} s52 | 0.48 over {B} {HI} s190 | 0.62 over {B} {HI} s340"),
'long_thrust':(.32,.78,f"0 front {Z} s-400 | 0.09 front {Z} s-240 | 0.17 front {Z} d-.2,-.6,-.6 g-3,5,-7 s-80 | 0.22 thrustLoad {T} x0,0,1 s-10 | 0.32 thrust {T} x0,0,1 s0 | 0.42 thrust {R} | 0.58 wheelR {R} s170 | 0.78 stand {R} s360"),
'great_wheel':(.62,1.24,f"0 over {SD} {HI} s-420 | 0.16 over {SD} {HI} y40 s-260 | 0.32 over {SD} {HI} y54 s-95 | 0.42 wheelA {SD} g-6,0,-6 s-45 | 0.52 wheelB {SD} s-15 | 0.62 wheelHit {SD} | 0.72 wheelEnd {SD} s60 | 0.92 over {SD} {HI} y-370 s230 | 1.24 stand {SD} {HI} y-326 s360"),
'reed_cutter':(.32,.64,f"0 over {LO} {HI} s-360 | 0.10 over {LO} {HI} s-235 | 0.21 lowLoad {LO} g-6,7,-6 s-95 | 0.32 low {LO} | 0.41 lowEnd {LO} s78 | 0.64 lowEnd {LO} g2,9,-8 s100"),
'scoop':(.29,.64,f"0 wheelR {SC} s-350 | 0.10 wheelR {SC} s-225 | 0.19 wheelR {SC} g-9,6,-5 o5 s-90 | 0.29 scoop {SC} | 0.38 scoopEnd {SC} s45 | 0.50 wheelR {SC} g-10,2,-3 s185 | 0.64 wheelR {SC} s340"),
'side_sweep':(.33,.82,f"0 over {SD} {HI} s-380 | 0.11 over {SD} {HI} s-240 | 0.22 sideLoad {SD} g-9,3,-4 s-95 | 0.33 side {SD} | 0.42 sideEnd {SD} s75 | 0.58 over {SD} {HI} s220 | 0.82 stand {SD} {HI} s360"),
'battering':(.54,1.14,f"0 front {Z} s-760 | 0.16 front {Z} s-480 | 0.30 front {Z} y34 s-170 | 0.38 thrustLoad {T} x0,0,1 f-.15 y54 c12,26,0 s-20 | 0.44 thrustLoad {T} x0,0,1 f-.1 y54 c12,26,0 | 0.54 thrust {T} x0,0,1 f.55 | 0.72 thrust {R} f.55 | 0.90 wheelR {R} f.3 s170 | 1.14 stand {R} s360"),
'air_crown':(.23,.48,f"0 airUp {C} g-10,1,-3 o-99 l-62,-16,-6,80 s-360 | 0.12 airUp {C} g-9,-3,-4 o5 s-150 | 0.23 airHit {C} | 0.31 airEnd {C} s45 | 0.48 airEnd {C} s62"),
'air_wheel':(.24,.50,f"0 airUp {SD} {HI} g-6,-7.5,-3 o-99 l-62,-16,-6,80 s-360 | 0.13 airUp c0,28,0 {SD} {HI} g-7,-4,-5 o4 s-150 | 0.24 airHit c14,-22,0 {SD} | 0.33 airHit c12,-42,0 g3,5,-9 {SD} s75 | 0.50 airHit c12,-40,0 g3,5,-9 {SD} s95"),
'air_pestle':(.34,.84,f"0 airUp {C} g-10,1,-3 o-99 l-62,-16,-6,80 s-560 | 0.12 airUp {C} g-10,1,-3 o-99 l-62,-16,-6,80 s-330 | 0.23 airUp c-26,0,0 {C} g-8,-5,-3 o5 s-120 | 0.34 airHit {C} | 0.42 airEnd {C} s45 | 0.84 airEnd {C} s55"),
'run_lance':(.34,.95,f"0 wheelR {R} s-360 | 0.10 wheelR {R} f.1 s-190 | 0.22 thrustLoad {R} f.25 s-15 | 0.34 thrust {R} f.5 | 0.50 thrust {R} f.5 | 0.68 wheelR {R} f.3 s175 | 0.95 stand {R} s360"),
}
import sys; sys.path.insert(0,R+'/tools/weapons'); import numpy as np, spin
from look import rot
POSES=dict(re.findall(r'\n    "(\w+)": "([^"]*)"',s))
HITS='strike strikeEnd butt buttEnd thrust side sideEnd wheelHit wheelEnd low lowEnd scoop scoopEnd airHit airEnd'.split()
AIM=dict(crown=-2,other_end=-2,long_thrust=4,great_wheel=4,reed_cutter=17,scoop=-1,side_sweep=6,battering=5,air_crown=2,air_wheel=2,air_pestle=2,run_lance=4)
def aimed(k,c,keys):
    ks=[q.strip() for q in keys.split('|')]; at=[q for q in ks if abs(float(q.split()[0])-c)<1e-6][0].split(); v=spin.words(POSES[at[1]]+' '+' '.join(at[2:])); v[36]=0
    back=v[32]>.3; x0=v[37:40].copy(); W=rot(0,v[5],0)@rot(*v[6:9])
    for _ in range(6):
        u=v.copy(); j,hand,d,miss=spin.solve(u); t=np.array([0,AIM[k],-(27+v[0]*16)])-hand; t/=np.linalg.norm(t); v[30:33]=W.T@(-t if back else t)
    d=v[30:33]; x=W.T@x0
    if abs(x0[2])<.5: x=x-d*(x@d)
    x/=np.linalg.norm(x); put=f"d{d[0]:.2f},{d[1]:.2f},{d[2]:.2f} x{x[0]:.2f},{x[1]:.2f},{x[2]:.2f}"; out=[]
    for q in ks:
        w=q.split()
        if w[1] in HITS: w=[a for a in w if a[0] not in 'dx' or a==w[1] or a==w[0]]+put.split()
        out.append(' '.join(w))
    return ' | '.join(out)
for k,(c,l,keys) in M.items():
    keys=aimed(k,c,keys)
    s,n=re.subn(r'("id": "%s",.*?"contact": )[\d.]+(, "length": )[\d.]+(.*?"keys": ")[^"]*'%k,lambda m:f'{m[1]}{c}{m[2]}{l}{m[3]}{keys}',s); assert n==1,k
def one(q,y,x0):
    w=q.split(); v=spin.words(POSES[w[1]]+' '+' '.join(w[2:])); v[36]=0; W=rot(0,v[5],0)@rot(*v[6:9])
    for _ in range(6): j,hand,d,miss=spin.solve(v.copy()); t=np.array([0,y,-(27+v[0]*16)])-hand; v[30:33]=W.T@(t/np.linalg.norm(t))
    d=v[30:33]; x=W.T@np.array(x0,float); x=x-d*(x@d); x/=np.linalg.norm(x); return f"{q} d{d[0]:.2f},{d[1]:.2f},{d[2]:.2f} x{x[0]:.2f},{x[1]:.2f},{x[2]:.2f}"
Yv=(0,-1,0); Xv=(1,0,0)
bell=' | '.join(["0 stand",".15 thrustLoad",one(".25 thrust",4,Xv),".32 thrustLoad f.15",one(".40 thrust g-3,7,-8",9,Xv),".47 thrustLoad f.15",one(".55 thrust g-3,2,-8",-2,Xv),".62 thrustLoad f.15",one(".70 thrust",4,Xv)+" s0",
  f".86 over {SD} {HI} f.05 s150",f"1.06 over {SD} {HI} f.0 y54 s480",f"1.24 wheelA {SD} g-6,0,-6 s645",f"1.34 wheelB {SD} s690",one("1.45 wheelHit",2,Yv)+" s720",one("1.55 wheelEnd",2,Yv)+" s785",f"1.80 over {SD} {HI} y-370 f.1 s990","2.2 rest y-340 f.1 x0,-.85,-.53 s1080"])
tide=' | '.join([f"0 over {LO} {HI} s-360",f".10 over {LO} {HI} s-215",f".20 lowLoad {LO} g-6,7,-6 s-95",one(".30 low",18,Yv),one(".40 lowEnd",18,Yv)+" s78",
  f".52 wheelR {C} f.15 s290",f".64 high {C} f.15 c-20,8,0 g-8,-4,-4 s560",one(".75 strikeEnd c44,-12,0",19,Xv)+" s720",one(".98 strikeEnd c44,-12,0",19,Xv)+" s720","1.25 rest x1,0,0 s720","1.6 rest x1,0,0 s720"])
for k,keys in (('temple_bell',bell),('low_tide',tide)):
    s,n=re.subn(r'("id": "%s".*?"by": ")[^"]*'%k,lambda m:m[1]+keys,s,flags=re.S); assert n==1
json.loads(s); open(p,'w',encoding='utf8',newline='\n').write(s)
