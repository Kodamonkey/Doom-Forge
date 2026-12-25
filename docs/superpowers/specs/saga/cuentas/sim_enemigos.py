"""Checks 4-enemigos.md: rules of every blow table and rough lengths of the boss fights. Arithmetic, no game:
no distances, no walls, no player death. A shut boss only softens the chain struck off the beat (nucleo.md, 12)."""
import random, statistics as S
# blow: (warning, active, rest, damage, kind)  P parry/guard, R red, M magic, F feint
def n(w,r,d,k='P',a=1): return (w,a,r,d,k)
COMMON = {
 'Cirio: dos cortes':[n(14,0,6),n(11,16,6)], 'Cirio: codazo':[n(10,12,3)], 'Cirio: cabo de vela':[n(16,18,4)],
 'Cirio alto: flecha':[n(22,38,5)], 'Cirio alto: cuchillo':[n(12,16,4)],
 'Cabo: vara':[n(14,2,8),n(13,20,8)], 'Cabo: estocada':[n(20,28,11,'R')],
 'Ganchero: gancho':[n(18,22,3)], 'Ganchero: rueda':[n(15,18,6)], 'Ganchero: patada':[n(10,12,3)],
 'Quieto: mazazo':[n(15,18,7)], 'Quieto: abrazo':[n(18,24,5,'R')],
 'Remendon: aguja':[n(14,18,5)], 'Remendon: puntada':[n(16,18,4)],
 'Apagador: apagavelas':[n(12,14,5)], 'Apagador: huida':[n(12,16,3)],
 'Cirio lancero: estocada':[n(60,40,12)], 'Cirio lento':[n(20,20,6)],
 'Clavo: tajo alto':[n(20,30,4)], 'Clavo: tajo verde':[n(24,40,4)],
 'Mellado: agarre':[n(18,24,6,'R')],
 'Heraldo [Despues]: empujon':[n(12,14,4)], 'Heraldo [Despues]: toque':[n(24,24,6,'R')],
 'Mellado: paso':[n(14,20,9,a=5)], 'Mellado: barrido':[n(16,24,10,'R')], 'Mellado: picada':[n(18,30,10,a=14)],
}
FIRM = {
 'Mellado parejo':[n(12,0,7),n(12,0,7),n(12,24,9)], 'Mellado cojo':[n(12,0,7),n(12,0,7),n(18,24,9)],
 'Caballero de ronda [Despues]':[n(12,0,8),n(12,0,8),n(12,24,9)],
 'Keshna parejo':[n(12,0,7),n(12,0,7),n(12,24,9)], 'Keshna cojo':[n(12,0,7)]*2+[n(12,0,7),n(18,26,10)],
 'Keshna doble':[n(12,0,7),n(18,0,7),n(12,0,7),n(18,0,7),n(12,28,10)],
 'Tovrel tres':[n(16,0,8),n(18,0,8),n(24,28,11)],
 'Oren parejo':[n(12,0,8)]*3+[n(12,22,10)], 'Oren cojo':[n(12,0,8)]*3+[n(18,24,11)], 'Oren final':[n(12,0,8)]*4+[n(18,30,11)],
 'Eco tres':[n(14,0,6),n(12,0,6),n(12,40,6)], 'Eco cinco':[n(12,0,6),n(18,0,6),n(12,0,6),n(18,0,6),n(12,44,6)],
 'Ondrasa parejo':[n(12,0,8)]*3+[n(12,24,11)], 'Ondrasa cojo':[n(12,0,8)]*3+[n(18,24,11)],
 'Ondrasa doble':[n(12,0,8),n(18,0,8),n(12,0,8),n(18,0,8),n(12,28,12)],
}
bad=[]
for t in (COMMON,FIRM):
    for k,bs in t.items():
        for b in bs:
            if b[0]<9: bad.append((k,'aviso',b[0]))
for k,bs in FIRM.items():
    for a,b in zip(bs,bs[1:]):
        if a[1]-1+a[2]+b[0]<12: bad.append((k,'separacion'))
    if bs[-1][2]<22: bad.append((k,'descanso final'))
print('fallos de tabla:',bad)

def posture(k,just,resp):
    bs=FIRM[k]; p=(len(bs)-1)*((18 if just else 15)+(11 if resp else 0))+(42 if just else 35)+15
    return p
for k in ('Mellado parejo','Keshna cojo','Oren parejo','Ondrasa doble'):
    print(f'{k:18} postura con todos los parrys y su critico: normal {posture(k,0,0)}, con respuestas {posture(k,0,1)}, justos {posture(k,1,1)}')

def armor(a,d): return 1-min(20,max(a/5,a-d/2))/25
# beat: share of its loose blows struck on the beat or out of a movement, which enter whole. dodge: gets out of steel without a parry
L=dict(pr=.70,ju=.20,re=.45,dps=1.86,up=.62,red=.85,press=.22,crit=.75,beat=.35,dodge=.5)
M=dict(pr=.95,ju=.60,re=.95,dps=2.17,up=.92,red=.97,press=.42,crit=1.0,beat=.90,dodge=.5)
B_=dict(pr=0,ju=0,re=0,dps=2.17,up=.85,red=.93,press=.42,crit=1.0,beat=.90,dodge=.88)  # Bailarin: beat and movement, no parry
def cap(b): return b['cap'] if 'cap' in b else min(60,.08*b.get('life',b['hp']))

def fight(b,s,rng,friends=0):
    """seconds, breaks, hits taken"""
    D=b['D']; hp=b['hp']; full=hp; post=b['post']; last=0; t=0; breaks=taken=0
    def hit(x,share=None):
        nonlocal hp
        hp-=min(cap(b),x*D*armor(b['ar'],D))*(1 if share is None else share)
    def lose(x):
        nonlocal post,last,breaks,t,hp
        if not b['post']: return False
        if t-last>40: post=min(b['post'],post+(t-last-40)*b.get('regen',15)/20)
        post-=x; last=t
        if post<=0:
            hp-=full*b['q']; t+=36; breaks+=1; post=b['post']; last=t; return True
        return False
    while hp>full*b.get('ends',0) and t<20*1200:
        ph=[p for p in b['phases'] if hp/full>p['until']] or [b['phases'][-1]]; ph=ph[0]
        gap=rng.randint(*ph['pause']); t+=gap
        for _ in range(int(gap*s['press']/8)):
            timed=not b.get('old') and rng.random()<s['beat']
            hit(.87,1 if timed else b['share'])
            if timed and lose(4): break
        t+=b.get('walk',14)
        name,blows,firm=rng.choices([a[:3] for a in ph['a']],[a[3] for a in ph['a']])[0]
        done=False
        for i,(w,ac,r,d,k) in enumerate(blows):
            t+=w+ac-1; end=i==len(blows)-1
            if k=='R' or k=='M':
                if rng.random()>s['red']: taken+=1
                elif end:
                    hit(s['dps']/20*max(0,r-4)*s['up'],b.get('open',b['share']))
                t+=r; continue
            if rng.random()<s['pr']:
                j=rng.random()<s['ju']; post_=0
                if firm and not end:
                    if lose((18 if j else 15)*b.get('steady',1)): done=True; break
                    if rng.random()<s['re']:
                        hit(1.1)
                        if lose(11): done=True; break
                    t+=r
                else:
                    if lose((42 if j else 35)*b.get('steady',1)): done=True; break
                    if rng.random()<s['crit']:
                        for x in (2.0,.75,.75): hit(x*s['up']/.92,b.get('open',b['share']))  # the critical and what follows
                    else: hit(1.8,b.get('open',b['share']))
                    if lose(15): done=True; break
                    t+=30; done=True; break
            else:
                if rng.random()>s['dodge']: taken+=1
                if end: hit(s['dps']/20*max(0,r-6)*s['up'],b.get('open',b['share']))
                t+=r
    return t/20,breaks,taken
def one(k): return (k,FIRM[k],True)
def atk(k,bs,w): return (k,bs,False,w)
def firm(k,w): return (k,FIRM[k],True,w)
B={
 'OREN DE HOY (calibre: 68 s)':dict(old=1,cap=1e9,D=6,hp=160,ar=10,post=100,regen=8,steady=13/35,q=.0,share=.25,open=1,walk=20,phases=[
   dict(until=0,pause=(10,24),a=[atk('cuatro',[n(11,0,7.5),n(10,0,7.5),n(11,0,7.5),n(15,22,10)],3),atk('tres',[n(11,0,7.5),n(10,0,7.5),n(10,16,7.5)],4),atk('verde',[n(20,22,12)],2),atk('estocada',[n(20,28,14,'R')],1)])]),
 'Keshna':dict(D=8.5,hp=360,ar=6,post=140,q=.12,share=.45,open=1,phases=[
   dict(until=.60,pause=(10,20),a=[firm('Keshna parejo',4),atk('estocada',[n(20,28,12,'R')],2),atk('barrido bajo',[n(16,24,10,'R')],2)]),
   dict(until=.25,pause=(24,46),a=[firm('Keshna cojo',3),atk('desde el tejado',[n(20,34,12)],4),atk('barrido bajo',[n(16,24,10,'R')],1)]),
   dict(until=0,pause=(6,14),a=[firm('Keshna doble',4),firm('Keshna cojo',2),atk('estocada',[n(18,26,12,'R')],2)])]),
 'Tovrel':dict(D=9.2,hp=370,ar=8,post=150,q=.12,share=.45,open=1,phases=[
   dict(until=.65,pause=(16,28),a=[firm('Tovrel tres',3),atk('farol alto',[n(17,2,9),n(15,24,9)],3),atk('campana',[n(26,26,8,'R')],2)]),
   dict(until=.30,pause=(20,34),a=[firm('Tovrel tres',3),atk('cortes colgados',[n(24,30,9,'M')],3),atk('agarre',[n(18,24,6,'R')],1)]),
   dict(until=0,pause=(24,40),a=[firm('Tovrel tres',4),atk('cabezada',[n(34,40,14)],3)])]),
 'Oren sin voluntad':dict(D=10.3,hp=550,ar=10,post=170,regen=8,q=.12,share=.3,open=1,ends=.20,phases=[
   dict(until=.50,pause=(6,12),a=[firm('Oren parejo',5),atk('estocada',[n(20,28,14,'R')],2),atk('agarre',[n(18,24,6,'R')],1)]),
   dict(until=0,pause=(6,12),a=[firm('Oren cojo',4),firm('Oren parejo',2),atk('onda',[n(30,26,8,'R')],2)])]),
 'Ysra cazando':dict(D=10.3,hp=310,ar=4,post=0,q=0,share=.5,open=1,ends=.35,walk=30,phases=[
   dict(until=0,pause=(28,56),a=[atk('aguja desde lo oscuro',[n(20,34,11)],5),atk('abanico',[n(18,16,7,'M')],3),atk('tres agujas',[n(12,0,6),n(10,0,6),n(10,24,6)],3),atk('corte de hechizo',[n(12,18,4,'M')],1)])]),
 'Ulmarro (sala)':dict(D=11.6,hp=420,ar=6,post=0,q=0,share=.35,open=1,walk=20,phases=[
   dict(until=.5,pause=(12,24),a=[atk('manotazo',[n(20,3,10),n(16,30,10)],4),atk('palmada',[n(24,28,9,'R')],3),atk('mordisco',[n(26,56,15,'R')],3)]),
   dict(until=0,pause=(10,20),a=[atk('manotazo',[n(20,3,10),n(16,30,10)],3),atk('palmada',[n(24,28,9,'R')],3),atk('mordisco',[n(24,50,15,'R')],3),atk('aspirar',[n(24,30,8,'R')],2)])]),
 'Ondrasa 1':dict(D=12.7,hp=280,life=1000,ar=8,post=200,q=.08,share=.45,open=1,walk=20,phases=[
   dict(until=0,pause=(16,30),a=[atk('mediodia',[n(26,24,9,'R')],3),atk('tormenta',[n(24,20,8,'M')],3),atk('peso',[n(22,30,14)],4),atk('revuelo',[n(18,3,10),n(15,26,10)],3)])]),
 'Ondrasa 3':dict(D=12.7,hp=720,life=1000,ar=4,post=220,q=.116,share=.45,open=1,walk=8,phases=[
   dict(until=.5,pause=(8,16),a=[firm('Ondrasa parejo',3),firm('Ondrasa cojo',3),atk('latigo bajo',[n(16,22,11,'R')],2),atk('cinta',[n(18,24,13,'R')],2)]),
   dict(until=0,pause=(6,12),a=[firm('Ondrasa doble',4),firm('Ondrasa cojo',2),atk('latigo bajo',[n(16,22,11,'R')],2),atk('cinta',[n(18,24,13,'R')],2)])]),
}
def table(who,scale=1,top=None):
    out={}
    for k,b in B.items():
        b=dict(b); 
        if top and not b.get('old'): b['D']=top.get(k,b['D'])
        r=[fight(b,who,random.Random(i)) for i in range(2000)]
        t=sorted(x[0] for x in r); out[k]=(S.median(t),t[200],t[1800],S.mean(x[1] for x in r),S.mean(x[2] for x in r))
    return out
TOP={'Keshna':11.9,'Tovrel':11.9,'Oren sin voluntad':12.3,'Ysra cazando':12.3,'Ulmarro (sala)':12.3,'Ondrasa 1':12.7,'Ondrasa 3':12.7}
if __name__=='__main__':
    l,m,b_,lt,mt=table(L),table(M),table(B_),table(L,top=TOP),table(M,top=TOP)
    print(f"{'jefe':28}{'tope/golpe':>11}{'Lector s':>10}{'p10-p90':>12}{'rupt.':>7}{'golpes':>8} |{'Maestro s':>10}{'M/L':>6}{'golpes':>8} |{'Bailarin s':>11}{'golpes':>8} | arma al tope: Lector, Maestro")
    for k in B:
        c='-' if B[k].get('old') else f'{cap(B[k]):.0f}'
        print(f"{k:28}{c:>11}{l[k][0]:10.0f}{l[k][1]:6.0f}-{l[k][2]:<5.0f}{l[k][3]:7.1f}{l[k][4]:8.1f} |{m[k][0]:10.0f}{m[k][0]/l[k][0]:6.2f}{m[k][4]:8.1f} |{b_[k][0]:11.0f}{b_[k][4]:8.1f} | {lt[k][0]:.0f}, {mt[k][0]:.0f}")

    # how many clicks of the combo each common foe takes, by the weapon of its chapter
    FOES={'Cirio':(24,2,7.5),'Cirio alto':(20,0,7.5),'Cabo':(70,8,7.5),'Ganchero':(30,2,8.5),'Mellado':(80,4,8.5),
          'Caballero de ronda':(110,10,8.5),'Quieto':(28,4,9.2),'Remendon':(56,2,9.2),'Apagador':(22,0,10.3),
          'Heraldo':(75,6,10.3),'Ayer':(95,4,11.6)}
    C={'espada':([.75,.75,1.10],0),'mandoble':([.8625,.8625,1.265],3),'dagas':([.675,.675,.99],-1.8)}
    for k,(hp,ar,D) in FOES.items():
        r=[]
        for w,(c,extra) in C.items():
            left,i=hp,0
            while left>0:
                x=c[i%3]*(D+extra); left-=x*armor(ar,x); i+=1
            r.append(f'{w} {i}')
        print(f'{k:20} vida {hp:3} armadura {ar:2} · golpes seguidos: '+', '.join(r))
