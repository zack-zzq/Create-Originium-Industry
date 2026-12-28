"""Submerged civic works. Oxidised copper, dark ceramic ribs and luminous navigation lines."""
import math

from .site import BRONZE, DARK, GREEN, IRON, PRISM, RIB, SHINGLE, TILE, TUFF, WAVE, noise, span
from .landmark import AQUA, GLASS, GRILL, IVORY, SEA, Landmark, disk, round_top

PEARL = "pearlescent_froglight"
CORAL = "cyan_terracotta"
DEEP = "blue_terracotta"
LENS = "cyan_stained_glass"
RIM = "polished_deepslate"
BRASS = "create:brass_block"


def polar(r, angle):
    return round(r * math.sin(angle)), round(-r * math.cos(angle))


def pod(s, x, z, r, h, broken=False, base=0):
    """Flooded pressure cabin with open airlocks and a plated, ribbed glass lid."""
    for i, j in disk(r+1):
        a, b = x+i, z+j
        d = math.hypot(i, j)
        if base == 0:
            s.pad(a, b, DARK if d < r else RIB, h+2)
        else:
            s.put(a, base, b, DARK if d < r else RIB)
            s.clear(a, b, base+1, base+h)
        if d > r+.5:
            continue
        fin = abs(i) == abs(j) or (abs(i) > 1 and abs(j) > 1 and abs(abs(i)-abs(j)) < 2)
        if d > r-1.1:
            for y in range(1, h+1):
                if (abs(i) <= 1 or abs(j) <= 1) and y < h-1:
                    continue
                col = RIB if fin else TILE if y <= 1 else LENS
                if y == h:
                    col = GREEN
                elif y == h-1:
                    col = WAVE if i*j and not fin else BRONZE
                elif y == 2 and fin:
                    col = SEA
                if not (broken and i+j > r and y > 1):
                    s.put(a, base+y, b, col)
        if broken and i > 0 and j > -1:
            continue
        roof = base+h+max(0, round((r-d)*.65))
        s.post(a, b, roof, roof+1, RIB if fin or not i*j else GLASS)
        if d > r-1.1:
            s.put(a, roof+1, b, SHINGLE)
        if d < 1:
            s.put(a, roof+1, b, SEA)


def obelisk(s, x, z, h, r=2):
    """A split sonar beacon. The slits stay visible from the surface."""
    for i, j in disk(r+1):
        d = math.hypot(i, j)
        a, b = x+i, z+j
        s.pad(a, b, RIM if d > r else TILE)
        if d > r+.5:
            if i*j == 0:
                s.post(a, b, 1, 3, GREEN)
                s.put(a, 4, b, PRISM)
            continue
        top = h-abs(i)-abs(j)
        for k in range(1, top+1):
            col = RIB if i*j else DARK
            if k in (1, 2, top-4):
                col = BRONZE
            if k == top or k == top-3:
                col = WAVE
            if k > top-3 and not i*j:
                col = SEA
            if 3 <= k < top-4 and not i*j:
                col = WAVE if (k % 4) else SEA
            s.put(a, k, b, col)


def circuit():
    """Three drowned districts. Dive through the broken causeway to the lower ring, then up the well."""
    s = Landmark("aegir_sunken_circuit", 24)
    s.entry = (0, 2, -37)
    # Outer cylindrical colonnade, second storey windows and an open promenade above them.
    for x, z in disk(44, 29):
        d = math.hypot(x, z)
        theta = math.atan2(x, -z)
        arc = (theta*12/math.pi) % 1
        dist = min(arc, 1-arc)*math.pi*d/12
        pier = dist < 1.32
        breach = x > 18 and -22 <= z < 0
        if breach and d > 35 and noise(x, z) < 80:
            continue
        if d < 30.1 or d > 43.1:
            if pier:
                s.pad(x, z, RIB)
                s.post(x, z, 1, 3, BRONZE)
            continue
        floor = RIB if int(d) in (31, 40, 42) else PRISM if 34 <= d <= 38 else DARK
        if abs(d-36) < .58 or (34 < d < 38 and dist < .8):
            floor = WAVE
        s.pad(x, z, floor, 7)
        if breach:
            if pier:
                s.post(x, z, 1, 2+noise(x, z)%4, TUFF)
            continue
        # A continuous arcade with pierced walls at the entrances.
        gate = min(abs(x), abs(z)) <= 3
        if (30.7 < d < 32.5 or 40.3 < d < 42) and not gate:
            arch = round(4 * math.sqrt(max(0, 1-(abs(arc-.5)*2)**2)))
            for k in range(1, 10):
                if not pier and k < 4 + arch:
                    continue
                col = RIB if k < 4+arch else GREEN if k == 4+arch else TILE
                if k in (2, 9):
                    col = BRONZE
                if k == 5 and dist < .68:
                    col = SEA
                s.put(x, k, z, col)
        if gate and z < 0 and d < 41:
            continue
        if 33 < d < 39:
            s.clear(x, z, 12, 14)
        s.put(x, 10, z, RIB if d < 32 or d > 41.5 else TILE)
        s.put(x, 11, z, WAVE if abs(d-36) < .58 else DARK if d < 40 else PRISM)
        if 41.7 < d and not gate and (x < -8 or z > 0):
            s.put(x, 12, z, BRONZE)
            if pier:
                s.post(x, z, 13, 15, RIB)
                s.put(x, 16, z, SEA if dist < .7 else WAVE)
    for x in span(1):
        for z in range(-37, 38):
            if 28 <= abs(z) <= 36:
                s.clear(x, z, 1 if abs(z) < 31 else 12, 14)
    # Exposed water above the main lanes keeps vegetation out of the sightlines.
    for x, z in disk(39, 34):
        if 18 < x and -22 <= z < 0:
            continue
        s.clear(x, z, 15, 22)
    # Short and tall acoustic spires punctuate the outer ring.
    for i in range(12):
        if i in (0, 2, 3, 6, 9):
            continue
        x, z = polar(40, i*math.pi/6)
        obelisk(s, x, z, 19 if i%2 else 23)
    # Curved row of eight inhabited bathyspheres under a ring of copper.
    for x, z in disk(27, 16):
        d = math.hypot(x, z)
        angle = math.atan2(x, z)
        bridge = min(abs(x), abs(z)) <= 2
        col = WAVE if int(d) in (17, 25) else BRONZE if d < 17 or d > 26 else TILE
        s.pad(x, z, col, 11)
        if not bridge and d > 25.55 and abs(math.cos(angle*4)) < .83:
            s.post(x, z, 1, 2, RIB)
            s.put(x, 3, z, GREEN)
        if 18 < d < 24 and x < 18 and z > -20:
            s.put(x, 13, z, RIB if d < 19 or d > 23 else SHINGLE)
            if abs(d-21) < .65:
                s.put(x, 14, z, SEA if abs(math.sin(8*angle)) < .29 else WAVE)
    for i in (1, 3, 5, 7, 9, 11, 13, 15):
        x, z = polar(21, i*math.pi/8)
        pod(s, x, z, 5, 9, i in (1, 3))
    for i in range(4):
        c, f = polar(1, i*math.pi/2)
        for r in range(9, 34):
            for u in span(3):
                x, z = r*c+u*f, r*f-u*c
                if i == 0 and 13 <= r <= 16 and u > -3:
                    continue
                s.pad(x, z, WAVE if u == 0 else RIB if abs(u) == 3 else DARK)
                if r in (11, 15, 28) and abs(u) == 3:
                    s.column(x, z, 1, 5 if r == 28 else 4, 0)
                    s.put(x, 6 if r == 28 else 5, z, SEA)
    # A central pressure well. The lower treasury can be reached from above or any of four doorways.
    for x, z in disk(11):
        d = math.hypot(x, z)
        a = math.atan2(x, z)
        spoke = min(abs(x), abs(z), abs(abs(x)-abs(z))) == 0
        s.pad(x, z, RIB if d >= 10 else PRISM if d > 5 else DARK, 20)
        if spoke or 4 <= d < 5:
            s.put(x, 0, z, SEA if d < 2 else WAVE)
        if 7.6 < d < 9.7:
            if min(abs(x), abs(z)) >= 3:
                s.post(x, z, 1, 9, RIB if spoke else AQUA if d >= 9 else GLASS)
                s.put(x, 2, z, BRONZE)
                s.put(x, 7, z, SEA if spoke else WAVE)
        if 6 <= d <= 11:
            s.put(x, 10, z, RIB)
            s.put(x, 11, z, WAVE if spoke else DARK)
            if spoke and d >= 9:
                s.post(x, z, 12, 15, GREEN)
                s.put(x, 16, z, SEA)
        if 4 <= d < 6:
            if abs(math.sin(4*a)) < .35:
                s.post(x, z, 2, 15, RIB)
                s.put(x, 1, z, GREEN)
                s.put(x, 6, z, SEA)
            for k in (12, 15):
                s.put(x, k, z, WAVE if spoke else BRONZE)
        if d < 2.4:
            s.post(x, z, 1, 17, GLASS if d > 1 else SEA)
            s.put(x, 4, z, GREEN)
            s.put(x, 13, z, WAVE)
    for i in range(8):
        x, z = polar(4, i*math.pi/4)
        s.beam((x, 15, z), (x*2, 20, z*2), RIB)
        s.put(x*2, 21, z*2, SEA)
        s.beam((x, 15, z), (0, 16, 0), AQUA)
    for x, z in disk(7, 6):
        s.put(x, 19, z, WAVE if not x*z else GREEN)
    for x, z in ((0, -36), (-19, 0), (0, 21), (36, 0), (-5, 0)):
        s.air(x, z)
    s.chest(4, -2, "archive")
    s.chest(-19, -8, "locker")
    s.chest(19, 8, "locker")
    s.chest(-2, 36, "locker", 12)
    for x, z, y in ((-4, -24, 4), (0, 5, 7), (18, 0, 4), (-35, 0, 4)):
        s.guard(x, z, y)
    return s
