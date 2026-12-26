"""Remansos: distancias desde el inicio del mundo. Celdas de 640, 4 candidatos por celda, 54 % buenos."""
import random, math, statistics as s
C, N, GOOD, START, FORGE = 640, 4, .54, 400, 160
first, fifth, tenth, tour, near = [], [], [], [], []
for w in range(2000):
    r = random.Random(w); pools = []
    forges = [(r.uniform(-300, 300), r.uniform(-300, 300)) for _ in range(2)]
    for i in range(-5, 5):
        for j in range(-5, 5):
            for _ in range(N):
                x, z = (i + r.uniform(.06, .94)) * C, (j + r.uniform(.06, .94)) * C
                if r.random() < GOOD and math.hypot(x, z) > START and all(math.hypot(x-a, z-b) > FORGE for a, b in forges):
                    pools.append((x, z)); break
    pools.sort(key=lambda p: math.hypot(*p))
    d = [math.hypot(*p) for p in pools]
    first.append(d[0]); fifth.append(d[4]); tenth.append(d[9])
    # visitar cinco seguidos, siempre el mas cercano, desde el inicio
    at, left, total = (0, 0), pools[:], 0
    for _ in range(5):
        p = min(left, key=lambda q: math.dist(at, q)); total += math.dist(at, p); left.remove(p); at = p
    tour.append(total)
for n, v in (("primero", first), ("quinto", fifth), ("decimo", tenth), ("recorrido de cinco", tour)):
    v.sort(); print(f"{n}: media {s.mean(v):.0f}, percentil 95 {v[int(.95*len(v))]:.0f}, peor {v[-1]:.0f}")
