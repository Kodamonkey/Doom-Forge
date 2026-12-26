"""Checks nucleo.md: best damage loops over 200 ticks, and the nine sequences. Pure arithmetic, no game."""
import sys, itertools
W = {
 # contact, duration, link, damage. Greatsword and daggers use the exact profile (x1.15, x0.9).
 'espada': dict(base=6.5, c=[(3,8,7,.75),(3,8,7,.75),(5,12,10,1.10)], dash=(3,11,9,.95), roll=(3,10,8,.85),
   slide=(2,10,8,.75), lift=(4,13,11,.80), air=[(3,7,6,.65),(3,8,7,.65)], slam=(4,12,12,1.20), hold=(.20,.18),
   resp=(2,9,7,1.10), charged=(10,20,20,1.30), wall=(3,9,9,.80), neck=(4,13,11,1.25), crit=(6,16,14,2.0), jump=.60),
 'mandoble': dict(base=9, c=[(5,12,10,.8625),(5,12,10,.8625),(8,18,16,1.265)], dash=(6,17,14,1.20), roll=(5,17,14,1.10),
   slide=(4,15,12,1.0), lift=(7,19,16,1.10), air=[(5,12,11,.90)], slam=(6,17,17,1.35), hold=(.24,),
   resp=(4,14,11,1.45), charged=(14,28,28,1.90), wall=(5,14,14,1.10), neck=(6,19,16,1.60), crit=(9,24,21,2.3), jump=.66),
 'dagas': dict(base=4.5, c=[(2,5,4,.675),(2,5,4,.675),(3,8,7,.99)], dash=(2,9,7,1.10), roll=(2,8,7,1.0),
   slide=(2,8,7,.90), lift=(3,10,8,.75), air=[(2,5,4,.5)]*3, slam=(3,10,10,1.0), hold=(.20,.16,.14),
   resp=(2,8,7,1.30), charged=(7,15,15,1.20), wall=(2,6,6,.80), neck=(3,10,8,1.30), crit=(4,10,8,1.8), jump=.55),
 'hacha': dict(base=9, c=[(5,13,11,.70),(5,13,11,.70),(8,20,18,1.30)], dash=(4,15,12,.90), roll=(4,14,11,.70),
   slide=(3,13,11,.90), lift=(6,17,14,.90), air=[(4,11,10,.70)], slam=(5,16,16,1.05), hold=(.22,),
   resp=(3,12,10,1.10), charged=(16,30,30,1.90), wall=(4,12,12,.95), neck=(5,17,14,1.50), crit=(8,20,17,2.2), jump=.62),
 'lanza': dict(base=6, c=[(4,10,9,.85),(3,9,8,.75),(5,14,12,1.15)], dash=(3,14,11,1.0), roll=(3,11,9,.90),
   slide=(3,12,10,.85), lift=(5,14,11,.80), air=[(4,10,9,.80)], slam=(4,13,13,1.15), hold=(.20,),
   resp=(2,10,8,1.15), charged=(10,21,21,1.35), wall=(3,10,10,.80), neck=(4,15,12,1.30), crit=(6,17,14,2.0), jump=.50),
}
LAND = {'mandoble':8, 'hacha':8}
PLUNGE = {k:(1.5,2.5) for k in W}; PLUNGE['hacha']=(1.0,1.7)
R = dict(debt=True, rollCost=2.5, rollWait=10, rollResets=True, liftResets=False, short=60, airPlunge=False, liftCd=60, late=0)   # the rules under test

def flight(v0, events, dj=None, upto=60):
    """Height per tick after a jump at 0. events: tick -> upward speed set by a hit that connects."""
    y, v, out = 0.0, v0, [(0.0, v0)]
    for t in range(1, upto):
        if t-1 in events: v = events[t-1]
        if dj == t-1: v = .42
        y += v; v = (v-.08)*.98
        out.append((y, v))
        if y <= 0: break
    return out

def plunges(w, n):
    """Quickest double jump + plunge after a jump at 0 with n air hits before: (start, landing, share)."""
    ev, s = {}, 1
    for i in range(n):
        ev[s+w['air'][i][0]] = w['hold'][i]; s += w['air'][i][2]
    best = {}
    for dj in range(3, 14):
        f = flight(.42, ev, dj)
        for t in range(s if n else 1, len(f)):
            y, v = f[t]
            if v < 0 and y >= 2 and t > dj:
                land = t + int(-(-y//1.6)); top = max(a for a,_ in f[:t+1])
                if t not in best or best[t][1] > land: best[t] = (t, land, top)
    return [best[k] for k in sorted(best)][:12]

def landing(w, n, v0=.42):
    ev, s = {}, 1
    for i in range(n):
        ev[s+w['air'][i][0]] = w['hold'][i]; s += w['air'][i][2]
    return len(flight(v0, ev))-1

class St:
    __slots__=('t','c','j','pl','st','de','clk','sk','da','ro','li','sh','dmg','path')
    def __init__(s,**k):
        for a,b in k.items(): setattr(s,a,b)
    def copy(s,**k):
        n=St(**{a:getattr(s,a) for a in s.__slots__})
        for a,b in k.items(): setattr(n,a,b)
        return n

def pay(s, at, cost, resets):
    """Stamina at tick `at` minus cost, or None."""
    st, de, dt = s.st, s.de, max(0, at-s.clk)
    k=min(de,dt); de-=k; dt-=k; st=min(15, st+.15*dt)
    if st+1e-3 < cost: return None
    return st-cost, (20 if resets and cost else de), max(at, s.clk)

def search(w, name, allow, crit, T=200, beam=400):
    lo, hi = PLUNGE[name]
    pl = {n: plunges(w,n) for n in range(len(w['air'])+1)}; ld={n:landing(w,n) for n in range(1,len(w['air'])+1)}
    B={0:[St(t=0,c=0,j=0,pl=0,st=15.,de=0,clk=0,sk=0,da=0,ro=0,li=0,sh=0,dmg=0.,path=())]}
    best=(0,())
    def put(n):
        nonlocal best
        if n.dmg>best[0]+1e-9: best=(n.dmg,n.path)
        if n.t<T: B.setdefault(n.t,[]).append(n)
    def hit(s, start, mv, dmg): return dmg if start+mv[0]<=T else 0
    for t in range(T):
        L=B.pop(t,[]); seen={}
        for s in sorted(L,key=lambda s:-s.dmg):
            key=(s.pl,s.sk,round(s.st*2),s.de>0 and s.de//4,max(0,s.da-t)//3,max(0,s.ro-t)//3,max(0,s.li-t)//8,max(0,s.sh-t)//8,t-s.c,t-s.j)
            if key not in seen: seen[key]=s
        for s in list(seen.values())[:beam]:
            up=min(3,s.sk+1)
            def ground(mv, start, k, bonus, feet=None, **kw):
                d=mv[3]+(.30 if bonus and s.pl==2 else 0)
                put(s.copy(t=start+mv[2],c=start+mv[0],j=start+mv[0],pl=(s.pl+1)%3,sk=up,dmg=s.dmg+hit(s,start,mv,d),path=s.path+((k,start+mv[0]),),**kw))
            if 'cadena' in allow: ground(w['c'][s.pl],t,'C%d'%(s.pl+1),False)
            free = s.c
            early = free if R['debt'] else free
            if 'dash' in allow:
                d=max(early,s.da)+R['late']; p=pay(s,d,3,True)
                if p and d-t<=12:
                    st=max(t,d+4) if R['debt'] else d+4
                    ground(w['dash'],st,'dash',True,st=p[0],de=p[1],clk=p[2],da=d+15)
            if 'rodar' in allow:
                d=max(early,s.ro)+R['late']; p=pay(s,d,R['rollCost'],R['rollResets'])
                if p and d-t<=12:
                    st=max(t,d+3) if R['debt'] else d+3
                    ground(w['roll'],st,'rodar',True,st=p[0],de=p[1],clk=p[2],ro=d+R['rollWait'])
            def air(first, base, kw, tag, usePl):
                """Air hits from tick `first` on; then slam, fall or plunge."""
                a=first; dm=s.dmg+base; sk=min(3,s.sk+(1 if tag else 0)); path=s.path+tag
                for i,m in enumerate(w['air']):
                    if a+m[0]<=T: dm+=m[3]
                    path=path+(('aire',a+m[0]),); sk=min(3,sk+1); c=a+m[0]; a+=m[2]
                    z=w['slam']
                    put(s.copy(t=a+z[2],c=a+z[0]+1,j=a+z[0]+1,sk=min(3,sk+1),dmg=dm+(z[3] if a+z[0]<=T else 0),path=path+(('azote',a+z[0]),),**kw))
                    if usePl:
                        g=first-1+ld[i+1]
                        put(s.copy(t=max(a,g),c=max(c,g),j=max(c,g),sk=sk,dmg=dm,path=path,**kw))
                        if R['airPlunge']:
                            for (ps,la,top) in pl[i+1][:1]:
                                p=pay(s,first+2,2,True)
                                if p: plunge(first-1+la,top,dm,path,sk,dict(kw,st=p[0],de=p[1],clk=p[2]))
            def plunge(land, top, dm, path, sk, kw):
                share=min(hi,lo+.08*top); short=land>=s.sh
                put(s.copy(t=land+(LAND.get(name,5) if short else 12),c=land+3,j=land+(LAND.get(name,5) if short else 12),sk=min(3,sk+1),dmg=dm+(share if land<=T else 0),
                    path=path+(('picada',land),),**dict(kw,sh=land+R['short'] if short else s.sh)))
            if 'aire' in allow: air(max(t,s.j+1+R['late']),0,{},(),True)
            if 'picada' in allow:
                J=s.j+R['late']; p=pay(s,J+3,2,True)
                if p:
                    for ps,la,top in pl[0][R['late']:]:
                        if J+ps>=t:
                            plunge(J+la,top,s.dmg,s.path,s.sk,dict(st=p[0],de=p[1],clk=p[2])); break
            if 'levantar' in allow and s.li<=t:
                p=pay(s,t,1,R['liftResets']); m=w['lift']
                if p:
                    kw=dict(st=p[0],de=p[1],clk=p[2],li=t+R['liftCd'])
                    ground(m,t,'levantar',True,**kw)
                    base=(m[3]+(.3 if s.pl==2 else 0)) if t+m[0]<=T else 0
                    air(t+m[0]+3,base,dict(kw,pl=(s.pl+1)%3),(('levantar',t+m[0]),),False)
            if 'cargado' in allow and s.path:
                p=pay(s,t,1.5,True); m=w['charged']
                if p: put(s.copy(t=t+m[2],c=t+m[0],j=t+m[0],sk=up,dmg=s.dmg+hit(s,t,m,m[3]),st=p[0],de=p[1],clk=p[2],path=s.path+(('cargado',t+m[0]),)))
            if crit and s.sk==3:
                p=pay(s,t,4,True); m=w['crit']
                if p: put(s.copy(t=t+m[2],c=t+m[0],j=t+m[0],pl=0,sk=0,dmg=s.dmg+hit(s,t,m,m[3]),st=p[0],de=p[1],clk=p[2],path=s.path+(('CRIT',t+m[0]),)))
    return best

ALL=['cadena','dash','rodar','aire','picada','levantar','cargado']
def table(T=200, show=False):
    print(f'{"arma":9}{"compas":>8} | sin critico: '+''.join(f'{a:>10}' for a in ['solo rodar','rodar+C','dash+C','aire+C','picada+C','levantar+C','TODO'])+' | con critico: compas, TODO')
    for n,w in W.items():
        b=search(w,n,['cadena'],False,T)[0]; row=[]
        for al in (['rodar'],['cadena','rodar'],['cadena','dash'],['cadena','aire'],['cadena','picada'],['cadena','levantar','aire'],ALL):
            r=search(w,n,al,False,T); row.append(100*(r[0]/b-1))
        bc=search(w,n,['cadena'],True,T)[0]; rc=search(w,n,ALL,True,T)
        print(f'{n:9}{b*w["base"]:8.1f} |              '+''.join(f'{x:+9.0f}%' for x in row)+f' | {bc*w["base"]:6.1f} {100*(rc[0]/bc-1):+5.0f}%')
        if show: print('   ',r[1]); print('   c',rc[1])

# --- The nine sequences, played by the rules of sections 3, 4 and 6 -------------------------------
POST={'espada':dict(c=(8,8,12),dash=12,resp=22,charged=24),'hacha':dict(c=(12,12,18),dash=30,resp=45,charged=60)}
def play(weapon, keys, end=90, blows=(), firm=0, guard=False, common=True, wall=False, sprint=False, back=(), pool=100, early=8):
    """keys: [(tick, key)]. blows: ticks at which the rival's blow arrives. Returns contacts, end, damage, posture, stamina."""
    w=W[weapon]; P=POST.get(weapon,POST['espada']); log=[]; dmg=post=0.; st=15.; de=0; low=15.
    h=None; block=0; feet=None; y=v=0.; ground=not wall; pl=sk=0; click=None; gp=-99; parry=-99; opened=(-1,0); broken=False
    wj=-99; airN=0; swung=False; onwall=wall; bolt=None; clicks=[]; last=0; lift=-99; rolled=-99; hold_jump=None; double=False
    def cost(c,reset=True):
        nonlocal st,de,low
        assert st+1e-3>=c, f'sin estamina: {st:.1f} < {c}'
        st-=c; low=min(low,st)
        if reset: de=20
    def start(name,t,mv,p=0,**k):
        nonlocal h,click,last
        h=dict(n=name,s=t,c=t+mv[0],d=t+mv[1],l=t+mv[2],x=mv[3],p=p,first=None,**k); click=None; last=max(last,h['d'])
    for t in range(end):
        if t:
            if de: de-=1
            else: st=min(15,st+.15)
            if not ground and not onwall and not(h and h['n']=='picada' and t<=h['c']):
                y+=v; v=(v-.08)*.98
                if y<=0: y=v=0.; ground=True; airN=0; swung=False; double=False
        if (t,'D') in keys: gp=t; click=None
        if t in blows:
            assert 0<=t-gp<=5,'no hay parry'
            just=t-gp<=2; lastb=t==max(blows); st=min(15,st+(3 if just else 1)); parry=t; h=None; block=0; sk=3
            q=(42 if just else 35) if lastb or not firm else (18 if just else 15); post+=q
            if lastb or not firm: opened=(t+30,1)
            log.append(f'parry{" justo" if just else ""} {t} (+{q})')
        for k in sorted((k for a,k in keys if a==t),key=lambda k:k[0] in 'CDVYN'):
            if k=='Ctrl': cost(3); feet=dict(k='dash',s=t,n=6,used=False); block=max(block,h['l'] if h else 0); h=None
            elif k=='M':
                if sprint: cost(1.5,False); feet=dict(k='slide',s=t,n=14,used=False)
                else:
                    assert t-rolled>=R['rollWait'],'aun no puede rodar'
                    cost(R['rollCost'],R['rollResets']); rolled=t; feet=dict(k='roll',s=t,n=6,used=False); block=max(block,h['l'] if h else 0); h=None
            elif k in('E','E+'):
                if h and h['n'] in('C1','C2','C3') and t-h['s']<3 and common:
                    cost(1,False); m=w['lift']; i=int(h['n'][1])-1; s0=h['s']; start('levantar',s0,m); lift=s0
                    if k=='E+': hold_jump=s0+m[0]+2
                elif onwall: cost(1); onwall=False; ground=False; y=1.; v=.44; wj=t; feet=None; block=0; h=None
                elif ground: ground=False; v=.42; y=0.
                elif not double: cost(2); double=True; v=.42
            elif k=='D': pass
            elif k in('C','C+','Cv'):
                if h and h['first'] is None: h['first']=t
                click=(t,k,h is not None)
            elif k=='V-': bolt=t
            elif k=='Y-': bolt=('Y',t+3)
            elif k=='N': log.append(f'Repulsion {t}'); last=t+2; dmg+=2/w['base']; h=None
        if bolt and bolt!=t and isinstance(bolt,tuple) and bolt[1]==t: dmg+=30/w['base']; post+=65; log.append(f'esfera {t}'); bolt=None; broken=broken or post>=pool
        if hold_jump==t: ground=False; v=w['jump']; y=0.; airN=0
        if h and h['c']==t:
            n=h['n']; x=h['x']*(1.25 if t in back else 1)
            if h.get('hold') is not None: v=h['hold']
            if h.get('lands') or n=='picada': y=v=0.; ground=True
            if h.get('slide'): feet=None
            q=h['p'] if guard or n.startswith('crit') else (4 if h.get('timed') else 0) if h.get('chain') else h['p']/2
            if not guard or n=='Quiebre': dmg+=x
            post+=q; sk=min(3,sk+1) if not n.startswith('crit') else 0
            if post>=pool and not broken: broken=True; log.append(f'postura rota {t}')
            log.append(f'{n} [{t}]'); block=0
            if isinstance(bolt,int): dmg+=12/w['base']; log.append(f'rayo [{t}]'); bolt=None
        # Launch what is waiting.
        if click:
            a,k,own=click; ready=max(block,0)
            if h:
                rel=(h['first']-h['s']) if h['first'] is not None else 99; ln=h['l']-h['s']; co=h['c']-h['s']
                lo=max(ln-3,co if weapon=='dagas' else co+1); timed=lo<=rel<=ln
                ready=max(ready,h['l'] if timed or h['n']=='picada' else h['d'])
                if broken and t>=h['c'] or h['n']=='levantar' and airN==0 and not ground and hold_jump is not None and t>hold_jump: ready=t
            else: timed=False
            if not own and t-a>6: click=None; log.append(f'clic {a} perdido')
            elif t>=ready:
                fk=feet and not feet['used'] and feet; ft=t-feet['s'] if feet else 99; held=k=='C+'
                if broken and held: start('Quiebre',t,(12,28,28,25/w['base']))
                elif broken or t<=opened[0]: cost(4); start('critico directo',t,w['crit'],0 if broken else 15); opened=(-1,0); sk=0
                elif t-parry<=12: start('respuesta',t,w['resp'],P['resp']); 
                elif onwall: start('pared',t,w['wall']); pl=(pl+1)%3
                elif t-wj<=8: start('cuello',t,w['neck'],lands=True); pl=(pl+1)%3
                elif fk and fk['k']=='dash' and ft<=10:
                    if ft>=4: feet['used']=True; m=w['dash']; start('dash',t,(m[0],m[1],m[2],m[3]+(.3 if pl==2 else 0)),P['dash']); pl=(pl+1)%3
                elif not ground and k=='Cv':
                    ok=v<0 and y>=2
                    if ok: n=int(-(-y//1.6)); start('picada',t,(n,n+12,n+early,1.5+.08*y)); y=0
                elif not ground:
                    if airN and (held or airN>=len(w['air'])): start('azote',t,w['slam']); v=min(v,-.6)
                    else: start('aire',t,w['air'][airN],hold=w['hold'][airN]); airN+=1
                elif fk and fk['k']=='slide' and ft<=14:
                    if ft>=3: feet['used']=True; start('deslizar',t,w['slide'],slide=True); pl=(pl+1)%3
                elif fk and fk['k']=='roll' and ft<=10:
                    if ft>=3: feet['used']=True; start('rodar',t,w['roll']); pl=(pl+1)%3
                elif held and sk>=3 and st>=4: cost(4); start('critico',t,w['crit'],60 if guard else 30); sk=0; pl=0
                elif held and h: cost(1.5); start('cargado',t,w['charged'],P['charged'])
                else: start('C%d'%(pl+1),t,w['c'][pl],P['c'][pl]*(1.5 if timed else 1),chain=True,timed=timed); pl=(pl+1)%3
        if h and t>=h['d']: h=None
    k=W[weapon]; slow=sum(c[3] for c in k['c'])/sum(c[1] for c in k['c'])
    return dict(golpes=' · '.join(log),fin=last,dano=round(dmg*k['base'],1),aporrear=round(slow*last*k['base'],1),postura=round(post,1),estamina_minima=round(low,1))
KEY={'Clic':'C','Clic+':'C+','Clic abajo':'Cv','Der':'D','Esp':'E','Esp+':'E+','May':'M','Ctrl':'Ctrl'}
def T(txt, slots):
    """'Clic 2 · X- 22' -> [(2,'C'),(22,'V-')]: X and C are the quick slots; V bolt, Y convergence, N repulsion inside."""
    out=[]
    for p in txt.split(' · '):
        k,t=p.rsplit(' ',1); out.append((int(t),KEY.get(k) or slots[k[0]]+k[1:]))
    return out
SEQ=[
 ('Entrada en racha','espada','Ctrl 0 · Clic 2 · Clic 12 · Clic 19 · Clic+ 27',{},[7,16,25,36],46),
 ('Columpio','espada','May 0 · Clic 2 · Clic 10 · Esp+ 12 · Clic 17 · Clic 23 · Clic+ 30',dict(sprint=True),[5,15,21,27,35],43),
 ('Dos martillos, justos','espada','Der 0 · Clic 1 · Der 12 · Clic 13 · Der 24 · Clic 25',dict(blows=(1,13,25),firm=1,common=False),[3,15,31],41),
 ('Dos martillos, normales','espada','Der 0 · Clic 4 · Der 12 · Clic 16 · Der 24 · Clic 28',dict(blows=(4,16,28),firm=1,common=False),[6,18,34],44),
 ('Por la espalda','dagas','Der 0 · May 1 · Clic 3 · Clic 10 · Clic 14 · Clic+ 19',dict(back=(13,18),common=False),[6,13,18,26],32),
 ('Trueno en la hoja','espada','X 0 · Ctrl 17 · Clic 20 · X- 22 · Clic 28 · Clic 36',dict(slots={'X':'V'}),[24,33,42],49),
 ('Quiebre blanco','espada','Der 0 · C 1 · C- 21 · Clic+ 24',dict(blows=(0,),common=False,slots={'C':'Y'}),[36],52),
 ('Quiebre blanco, parry normal en 5','espada','Der 0 · C 6 · C- 26 · Clic+ 29',dict(blows=(5,),common=False,slots={'C':'Y'}),[41],57),
 ('Rompecerco','mandoble','Esp 0 · Esp 6 · Clic abajo 13 · Clic 22 · Esp 24 · C 31',dict(slots={'C':'N'}),[15,30],33),
 ('Abrelatas','hacha','Ctrl 0 · Clic 2 · Clic 15 · Clic+ 26 · Clic+ 43',dict(guard=True,common=False),[8,21,43,55],71),
 ('Del muro al cuello','espada','Clic 0 · Esp 10 · Clic 11 · Clic 21',dict(wall=True),[3,15,27],34)]
def sequences():
    import re; bad=0
    for n,w,k,o,want,fin in SEQ:
        o=dict(o); slots=o.pop('slots',{})
        try: r=play(w,T(k,slots),**o)
        except AssertionError as e: print('MAL ',n,e); bad+=1; continue
        got=[int(x) for x in re.findall(r'(?<!rayo )\[(\d+)\]',r['golpes'])]; ok=got==want and r['fin']==fin; bad+=not ok
        print('ok  ' if ok else 'MAL ',n,'|',k,'|',r)
    return bad

def frase8():
    """Measure 8: hit, hit, dash, hit, guard, repeated for 200 ticks."""
    s,de,t,n=15.,0,0,0
    w=W['espada']
    while True:
        d=t+w['c'][1][2]+3; h=max(d+4,t+14)        # dash on the second contact, blow at its link
        g=h+w['dash'][0]; nxt=g+(w['dash'][1]-w['dash'][0])   # guard on contact; the rest is owed
        ev=[t,t+7,d,h,g]
        need=3; k=d-(0 if n==0 else prev)
        if n: q=min(de,k); s=min(15,s+.15*(k-q))
        while s<3: s+=.15; d+=1; nxt+=1; g+=1; h+=1
        s-=3; de=20; prev=d; ev=[t,t+7,d,h,g]
        n+=sum(e<200 for e in ev); t=nxt
        if t>=200: return n/10

if __name__=='__main__' and 'viejo' in sys.argv:
    R.update(debt=False,rollCost=1.5,rollResets=True,liftResets=True,short=0,airPlunge=True,liftCd=0)
    W['hacha']['dash']=(4,15,12,1.15); W['hacha'].update(roll=(4,14,11,1.0),lift=(6,17,14,1.05),air=[(4,11,10,.85)],slam=(5,16,16,1.45)); PLUNGE['hacha']=(1.5,2.5); LAND.clear()
    W['mandoble'].update(dash=(6,17,14,1.25),roll=(5,17,14,1.15),air=[(5,12,11,.95)],slam=(6,17,17,1.50))
    table(100); table(200)
elif __name__=='__main__' and 'sec' in sys.argv: print('fallos:',sequences(),'| medida 8:',frase8(),'acciones por segundo')
elif __name__=='__main__':
    print('fallos:',sequences(),'| medida 8:',frase8())
    table(200,'ver' in sys.argv)
    print('El Todo sin levantar (rivales y jefes):',{n:round(100*(search(w,n,ALL[:5]+ALL[6:],False)[0]/search(w,n,['cadena'],False)[0]-1)) for n,w in W.items()})
    print('Todo pulsado 2 ticks tarde, salvo la cadena:'); R['late']=2; table(200)
    print('El Todo sin levantar:',{n:round(100*(search(w,n,ALL[:5]+ALL[6:],False)[0]/search(w,n,['cadena'],False)[0]-1)) for n,w in W.items()})
