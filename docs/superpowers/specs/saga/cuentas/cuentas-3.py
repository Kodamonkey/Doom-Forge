"""Cuentas de 3-poder.md. Aritmetica: nada se jugo."""
def absorb(d,ar,t=0):
    return d*(1-max(ar*.2,min(20,ar-d/(2+t/4)))/25)
def mob(d,ar):
    return absorb(d,ar)
print("golpes que aguantas (sin caer), vida 20")
for n,ar,t in (("hierro",15,0),("vesperita",18,4),("netherita",20,12)):
    print(" ",n,{d:(int((20-1e-6)//absorb(d,ar,t)),round(absorb(d,ar,t),2)) for d in (8,11,14)})
# capitulo: base, temple justo, temple tope, extra por grado, grado durante el capitulo
CH=[("Guardianes y Vhal",7.5,0,5,0,0),("II",8.5,0,5,0,0),("III",8.5,1,5,0,1),("IV",8.5,2,5,.05,2),("V",8.5,4,5,.05,2),("VI",8.5,5,5,.10,3)]
CHAIN=((3,.75),(3,.75),(5,1.10)) # espada
print("arma x1 y dano por segundo de espada, sin armadura")
for n,b,j,top,g,gr in CH:
    w,m=b*(1+.08*j+g),b*(1+.08*top+g)
    beat=2.6/24 if gr==0 else (2.6+1.45)/36
    print(f"  {n:18} justa {w:5.2f} tope {m:5.2f} | a compas {w*beat*20:5.1f} · {m*beat*20:5.1f} | a destiempo {w*2.6/28*20:5.1f} · {m*2.6/28*20:5.1f}")
print("golpes de espada para tumbar a un comun: justa")
for n,b,j,top,g,gr in CH:
    w=b*(1+.08*j+g); r=[]
    for hp,ar in ((20,2),(24,2),(28,4),(40,4)):
        left,i=hp,0
        while left>0:
            left-=mob((.75,.75,1.10)[i%3]*w,ar) if not(gr and i%4==3) else mob(1.45*w,ar); i+=1
        r.append(f"{hp}/{ar}: {i}")
    print(f"  {n:18}",", ".join(r),"critico de 2.0:",[round(mob(2*w,a),1) for a in (2,4)])
print("arma acabada, +5 y grado 3")
for n,b in (("vesperita",7.5),("Juramento",7.5),("Ultima Hoja",8.5),("mandoble",10),("Rompeyunques",10),("dagas",5.5),("Aguja",5.5),("hacha",10),("lanza",8)):
    print(f"  {n:14}{b*1.5:6.2f}")
print("de 8,5 a 12,75:",12.75/8.5-1," Juramento +5 a Ultima Hoja acabada:",round(12.75/10.5-1,3))
print("cuarto golpe: dano por tick de la cadena a compas, con y sin")
for n,s,t,d,l in (("espada",2.6,24,1.45,12),("mandoble",2.99,36,1.55,16),("dagas",2.35,15,1.15,8),("hacha",2.7,40,1.25,16),("lanza",2.75,29,1.0,12)):
    print(f"  {n:10}{((s+d)/(t+l))/(s/t)-1:+.1%}")
print("piso: netherita y Proteccion IV (x0,36) ante 8, 11, 14:",[round(absorb(d,20,12)*.36,2) for d in (8,11,14)],"-> jefe 2.4, en rojo 3.6")
def rise(v):
    y=0
    while v>0: y+=v; v=(v-.08)*.98
    return y
print("alturas: salto .42",round(rise(.42),2)," repique .6",round(rise(.6),2)," retroceso .9",round(rise(.9),2))
print("marcos en duelo: 1 por critico, 1 cada 200 ticks: 3 en",2*200/20,"s; con tres familias (2 por critico):",200/20,"s")
print("lingotes de vesperita: +4 al llegar al V",1+2+3+4,", +5 al llegar al VI",15)
