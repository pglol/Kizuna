"""How evenly bodies move, frame to frame: for each, while its body is limp, the drawn hips' speed (blocks/s) and how it jumps about."""
import sys,collections,numpy as np
fps=float(sys.argv[2]) if len(sys.argv)>2 else 30; T=collections.defaultdict(list); k=-1
for l in open(sys.argv[1],encoding='utf8'):
    if l.startswith('frame'): k+=1; ms=int(l.split()[1]); continue
    v=l.split(); T[int(v[0]),v[1]].append((k,ms,v[6],v[7],*map(float,v[2:5]),*map(float,v[8:11])))
for (i,n),r in T.items():
    limp=[q for q in r if q[3]=='limp']; act=collections.Counter(q[2] for q in r)
    if n in('pgeesus','AdversaryVibes') or limp:
        P=np.array([q[7:10] for q in r]); K=np.array([q[0] for q in r]); d=np.linalg.norm(np.diff(P,axis=0),axis=1)*fps; still=np.sum((d[1:-1]<.02)&(d[:-2]>1)&(d[2:]>1)); a=np.abs(np.diff(d))
        print(i,n,'frames',len(r),'limp',len(limp),'acts',dict(act),'speed mean %.2f max %.2f'%(d.mean(),d.max()),'stalls',still,'jerk 95%% %.2f max %.2f'%(np.percentile(a,95),a.max()))
