import math
def apex(v):
    y=0;m=0;n=0
    while True:
        y+=v;n+=1
        if y>m:m=y;t=n
        v=(v-0.08)*0.98
        if v<0:return round(m,2),t
for n,v in dict(salto=.42,pared=.44,estribo=.50,tiron=.55).items(): print(n,apex(v))
J=apex(.42)[0];W=apex(.44)[0];E=apex(.5)[0]
print("borde con ventana 1.9: salto",J+1.9,"doble",2*J+1.9,"pared",J+W+1.9,"pared+doble",2*J+W+1.9,"3 paredes+doble",2*J+3*W+1.9,"+carrera .9",2*J+3*W+1.9+.9)
print("hoy, sin cornisa: ",2*J+W,2*J+3*W)
# wall run vertical curve
v=.16;y=0;ys=[]
for t in range(1,21):
    y+=v;ys.append(round(y,2));v-=.0165
print("carrera",ys,max(ys),"dist",20*.34)
# suspicion
def T(d,b):
    a=d/b
    return None if a>24 else max(6,2*a-2)
for n,d,b in [("pie dia 16",16,1),("corre dia 8",8,1.2),("agach dia 8",8,.5),("agach dia 12",12,.5),("pie noche 8",8,.4),("agach noche 4.5",4.5,.2),("hierba 3.5",3.5,.15),("lado pie dia 8",8,.5),("colgado dia 6",6,.3)]:
    r=T(d,b);print(n,r and (r,round(r/20,2)),"max",24*b)
print("muro7 a 6: ang",math.degrees(math.atan2(7+1.2-1.62,6)), "dist ap",math.hypot(6,6.6)/.25)
# fall time through ledge window
v=0;y=0
for t in range(1,20):
    v=(v-.08)*.98;y+=v
    if t in(3,6,9,12,15):print("cae",t,round(y,2),round(v,2))
print("aliento/tick callar",6000/240,"soplar",6000/4)

print("estribo+doble+cornisa",round(E+J+1.9,2),"| salto normal alcanza el hombro de 1.95:",J>=1.95-.9)
