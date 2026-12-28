"""Iberian ruins. Cut limestone, dark shingles, sun and storm-glass."""
import math

from .site import BASE, BRONZE, GREEN, IRON, OAK, ROOF, ROSE, SALT, SHINGLE, SUN, noise, span
from .machinery import clock_face, engine, hoist, workshop
from .landmark import CUT, GOLD, IVORY, RED, RUBBLE, STONE, Landmark, corners, disk, round_top

WINE = "red_nether_bricks"
BONE = "chiseled_sandstone"
RIDGE = "polished_blackstone_bricks"
RED_TILE = "bricks"
CAP = "deepslate_tile_slab"


def cross(s, x, y, z, r=2):
    s.post(x, z, y, y+2*r+1, GOLD)
    s.box(x-r, x+r, y+r+1, y+r+1, z, z, GOLD)
    s.lamp(x, y+r+1, z)
    s.put(x, y+2*r+2, z, "lightning_rod", facing="up", powered="false")


def rose(s, x, y, z, r, side=False):
    """Eight stained-glass lancets, inset rosette and a double stone reveal."""
    for i, j in disk(r):
        angle = math.atan2(j, i)
        d = math.hypot(i, j)
        a, b = (x, z+i) if side else (x+i, z)
        glass = ROSE if (i+j) % 3 else "orange_stained_glass"
        if d > r-1:
            col = STONE if max(abs(i), abs(j)) % 3 else BONE
        elif d > r-1.85:
            col = WINE
        elif d < 1:
            col = "ochre_froglight"
        elif d < 2.2:
            col = ROSE if i*j else SUN
        elif abs(math.sin(4*angle))*d < 1.15 or abs(d - .56*r) < .4:
            col = GOLD if i*j else SUN
        elif abs(math.cos(4*angle))*d < 1.55:
            col = "yellow_stained_glass"
        else:
            col = glass
        s.put(a, y+j, b, col)
        if d > r-1:
            for k in (-1, 1):
                s.put(a+(k if side else 0), y+j, b+(0 if side else k), SUN if not i*j else CUT)
        elif abs(d-.66*r) < .6 and abs(math.cos(4*angle)) < .46:
            s.lamp(a, y+j, b)


def shore_stairs(s, x, z, half):
    """Front edge of a quay. Treads below the template base are resolved against the local sea level."""
    for i in span(half):
        s.pad(x+i, z)
        s.stair(x+i, 0, z, "south")
        s.pad(x+i, z-1, "air")
        s.stair(x+i, -1, z-1, "south", "stone_brick")
        for t in range(2, 7):
            s.marker(x+i, -2, z-t, "step_"+str(t))


def belfry(s, x, z, y=0):
    for side in (-2, 2):
        s.column(x+side, z, y+1, 5, 0)
        s.stair(x+side, y+6, z, "east" if side < 0 else "west", "deepslate_tile")
    s.box(x-1, x+1, y+1, y+1, z, z, SUN)
    s.bell(x, y+2, z)
    s.box(x-1, x+1, y+5, y+5, z, z, "dark_oak_log", axis="x")
    s.box(x-1, x+1, y+6, y+6, z, z, ROOF)
    s.put(x, y+7, z, "lightning_rod", facing="up", powered="false")


def spiral(s, x, z, rise, r=3, y=0):
    """One-block landings at corners. Start on the front edge heading east."""
    s.post(x, z, y+1, y+rise, "stripped_dark_oak_log", axis="y")
    px, pz = x-r, z-r
    k = 0
    for face, a, b in [("east", 1, 0), ("south", 0, 1), ("west", -1, 0), ("north", 0, -1)] * 8:
        for i in range(1, 2*r+1):
            px += a
            pz += b
            if i == 2*r or k == rise:
                s.put(px, k+y, pz, OAK)
                s.clear(px, pz, k+y+1, k+y+3)
                if k == rise:
                    return
            else:
                k += 1
                s.clear(px, pz, k+y+1, k+y+3)
                s.stair(px, k+y, pz, face, "dark_oak")
            if k > 1:
                s.put(px, y+k-1, pz, "dark_oak_slab", type="top")
            ix, iz = px-b, pz+a
            if i == r:
                s.beam((ix, y+k-1, iz), (x, y+k-1, z), "dark_oak_log")
                if k+3 < rise:
                    s.lamp(ix, y+k, iz)


def spire(s, x, z, height, radius, color=SHINGLE, broken=False, y=0):
    """An octagonal open belfry over a banded shaft. One section may have lost its roof."""
    h = y+height
    r = radius
    for i in span(r+1):
        for j in span(r+1):
            d = max(abs(i), abs(j), abs(i)+abs(j)-(r+1)//2)
            if d > r+1:
                continue
            a, b = x+i, z+j
            if d <= r:
                s.put(a, y, b, SALT)
                s.clear(a, b, y+1, h-1)
                s.put(a, h-10, b, OAK)
            if d == r:
                edge = abs(i)+abs(j) > r
                for k in range(y+1, h+1):
                    if broken and k > h-4+noise(a, b)%5:
                        break
                    if not edge and abs(i+j) == r and (k-y <= 5 or k in range(h-9, h-2)):
                        continue
                    if k > h-10 and k < h-2 and abs(i)+abs(j) <= r+1:
                        continue
                    mat = STONE if edge else SALT
                    if k in (y+1, y+2, h-11, h-2):
                        mat = BASE
                    elif k in (h-10, h, y+6) or (k-y)%11 == 0:
                        mat = RED
                    elif not edge and k > y+7 and (k-y)%11 in range(2, 8):
                        mat = ROSE
                    s.put(a, k, b, mat)
            if d == r+1:
                for k in (y+2, y+6, h-11, h-10, h-1, h):
                    if not broken or k <= h-10:
                        s.put(a, k, b, SUN if k in (y+6, h-10, h) else RIDGE)
                if (i*j == 0 or abs(i) == abs(j)) and not broken:
                    s.post(a, b, h+1, h+3, STONE)
                    s.lamp(a, h+4, b)
                    s.put(a, h+5, b, CAP)
    for i, j in corners((r+1)*3//4):
        s.post(x+i, z+j, y+1, h-10, CUT)
        s.post(x+i, z+j, h-9, h, BONE)
        s.post(x+i, z+j, h+1, h+3, STONE)
        s.lamp(x+i, h+4, z+j)
    # Window ledges and arched openings on all four sides.
    for i in (-1, 1):
        for a, b in ((i, 0), (0, i)):
            u, v = x+a*r, z+b*r
            for d in span(1):
                s.clear(u+a+b*d, v+b+a*d, y+1, y+4)
                s.clear(u+b*d, v+a*d, y+1, y+4)
            for d in (-2, 2):
                s.post(u+b*d, v+a*d, y+1, y+6, CUT)
                s.post(u+b*d, v+a*d, h-10, h-2, CUT)
            s.arch(u, v, y+4, 2, 2, SALT, SUN, bool(a), 1, 1)
            s.arch(u, v, h-5, 2, 2, SALT, SUN, bool(a), 1, 1)
            if not broken:
                for y0 in range(y+11, h-12, 11):
                    s.lamp(u, y0, v)
    # Recessed lancets. At a distance the pairs of dark reveals break up the flat tower face.
    for a, b in ((0, -1), (0, 1), (-1, 0), (1, 0)):
        u, v = x+a*r, z+b*r
        for d in (-3, 3):
            for k in range(y+1, h-10):
                mat = CUT if (k-y)%9 else BONE
                if k == y+2 or k == h-11:
                    mat = RIDGE
                s.put(u+a+b*d, k, v+b+a*d, mat)
        for k in range(y+8, h-15, 10):
            for d in span(2):
                s.put(u+a+b*d, k, v+b+a*d, RIDGE)
            for d in (-1, 1):
                s.post(u+b*d, v+a*d, k+1, k+5, ROSE)
                s.put(u+b*d, k+3, v+a*d, "ochre_froglight")
                s.post(u+a+2*b*d, v+b+2*a*d, k+1, k+5, STONE)
            s.post(u+a, v+b, k+1, k+5, SUN)
            s.arch(u+a, v+b, k+5, 2, 2, WINE, CUT, bool(a), thickness=1, pointed=True)
    if broken:
        for i in range(3):
            s.post(x-r+i, z-1, h-10, h+3+i, CUT)
            s.put(x-r+i, h+4+i, z-1, RUBBLE)
        return
    for k in range(r*2+2):
        v = int((r+.9)*(1-k/(r*2+2))**1.12+.38)
        for i, j in disk(v):
            if math.hypot(i, j) < max(0, v-1.6):
                continue
            mat = GOLD if not i*j or k in (2, r*2) else color
            s.put(x+i, h+1+k, z+j, mat)
    cross(s, x, h+r*2+3, z, 1)


def dome(s, x, z, y, r, height, breach=False):
    """A double ring of copper with radial gilded ribs and a raised lantern."""
    for i, j in disk(r+1):
        d = math.hypot(i, j)
        if d < r-2.1 or d > r+.5:
            continue
        a, b = x+i, z+j
        rib = abs(math.sin(6*math.atan2(j, i)))*d < 2.45
        for k in range(7):
            if k in (0, 1, 6):
                col = RED if k == 0 else SUN if k == 6 else RIDGE
            else:
                col = CUT if rib else ROSE
            s.put(a, y+k, b, col)
    prev = r
    for k in range(height+1):
        rad = max(2, round(r*math.sqrt(1-(k/(height+.22))**2)))
        for i, j in disk(prev+1, max(0, rad-1.3)):
            d = math.hypot(i, j)
            if d > prev+.46:
                continue
            a, b = x+i, z+j
            if breach and i > 1 and j < -1 and k > height*.25 and i-j > 5+noise(a, b)%4:
                continue
            rib = abs(math.sin(6*math.atan2(j, i)))*d < 2.7
            col = GOLD if rib else (GREEN if noise(a, b, k) < 24 else SHINGLE)
            s.put(a, y+7+k, b, col)
        prev = rad
    roof = y+height+8
    for i, j in disk(3):
        s.put(x+i, roof, z+j, SUN)
        s.put(x+i, roof+5, z+j, GOLD)
        if i*i+j*j >= 5:
            s.post(x+i, z+j, roof+1, roof+4, STONE if not i*j else ROSE)
    s.post(x, z, roof+1, roof+4, "shroomlight")
    for i, j in disk(2):
        s.put(x+i, roof+6, z+j, SHINGLE)
    cross(s, x, roof+7, z)


def cathedral():
    """A broken basilica on a great stair. The intact west tower leads to the gallery."""
    s = Landmark("iberian_afterglow_cathedral", 69)
    s.plaza(0, 2, 26, 29, 3, 10, BASE)
    # Transept, flanking cloisters, the long approach and its two outworks.
    for side in (-1, 1):
        s.plaza(32*side, 7, 6, 11, 3, 9, CUT)
        for z in (-29, 31):
            s.plaza(28*side, z, 5, 5, 3, 5, BASE)
            s.column(28*side, z, 1, 10 if z == -29 else 15, 2, (side, z) in [(1, -29), (-1, 31)])
            if (side, z) not in [(1, -29), (-1, 31)]:
                s.lamp(28*side, 11 if z == -29 else 16, z)
        for x in (9, 17):
            for i in range(-24, 28):
                s.put(side*x, 0, i, SUN if i%5 == 0 else "polished_deepslate")
        for z in (-16, -8, 0, 8, 16, 24):
            s.column(24*side, z, 1, 12 if side < 0 or z < 8 else 6, 1, side > 0 and z >= 8)
            if side < 0 or z < 8:
                s.arch(20*side, z, 11, 4, 7, CUT, BONE, thickness=2, pointed=True)
    s.plaza(0, -33, 11, 6, 2, 6, SUN, False)
    for x in (-10, -5, 0, 5, 10):
        for z in (-27, -32, -37):
            for i in span(1):
                for j in span(1):
                    if (x+i, z+j) in s.paving and s.at(x+i, -2, z+j) is None:
                        s.marker(x+i, -2, z+j, "pier")
    shore_stairs(s, 0, -40, 7)
    for side in (-1, 1):
        for z in (-37, -30):
            s.column(side*9, z, 1, 8 if z == -37 else 11, 1)
            s.lamp(side*9, 9 if z == -37 else 12, z)
    # Inlaid processional axis with broken tiles and empty pews.
    for z in range(-39, 27):
        for x in span(4):
            s.put(x, 0, z, SUN if abs(x) == 4 else WINE if abs(x) == 3 else
                  RED if noise(x, z) > 16 else "terracotta")
    for z in (-12, -9, -6, 14, 17, 20):
        for x in span(9):
            if abs(x) > 4 and not (x > 0 and z in (-6, 17)):
                s.stair(x, 1, z, "south", "dark_oak")
    # A roofless side aisle leaves clear sightlines through to the choir. Broken eastern transept.
    for side in (-1, 1):
        for z in range(-19, 28):
            if -3 <= z <= 15:
                continue
            h = 20 if side < 0 or z < 8 else 6+noise(16, z)%5
            for y in range(1, h+1):
                a = (z+3)%8
                col = BONE if y in (3, 10, 19) else SALT
                if 4 < y < 18 and a in (3, 4, 5):
                    col = ROSE if a != 4 else "red_stained_glass"
                s.put(16*side, y, z, col)
        for z in (-17, -10, -3, 15, 22, 27):
            s.column(side*11, z, 1, 23, 1)
            if z in (-3, 15):
                s.column(side*12, z, 1, 27, 2)
        for z in (-13, -6, 19, 25):
            s.arch(11*side, z, 17, 4, 6, STONE, RED, True, 2, 2, pointed=True)
        for z in (-4, 16):
            for x in range(13, 35):
                for y in range(1, 17):
                    col = SUN if y in (3, 15) else SALT
                    if 5 <= y <= 12 and x%6 in (1, 2, 3):
                        col = ROSE
                    s.put(side*x, y, z, col)
            for x in (17, 25, 33):
                s.column(x*side, z, 1, 18, 1)
        for z in range(-4, 17):
            h = 18 + 9 - abs(z-6)
            if side > 0 and z > 6:
                h = 2+noise(side, z)%5
            s.post(side*34, z, 1, h, SALT)
        if side < 0:
            rose(s, -34, 14, 6, 8, True)
        for i in span(10):
            for x in range(14, 35):
                if side > 0 and (i > 1 or x > 22+i//2):
                    continue
                y = 27-abs(i)
                s.put(side*x, y, 6+i, SHINGLE if x%8 else GOLD)
                s.put(side*x, y-1, 6+i, ROOF)
    # Tall axial arches under the mortared drum.
    for z in (-17, -10, -3, 15, 22, 27):
        s.arch(0, z, 17, 11, 11, STONE, SUN, False, 2, 2, pointed=True)
        if z not in (-3, 15):
            s.post(0, z, 15, 27, "chain", axis="y")
            s.lamp(0, 14, z)
    for side in (-1, 1):
        s.arch(12*side, 6, 18, 9, 9, STONE, SUN, True, 2, 3)
    for x in span(16):
        for z in range(-20, 28):
            if -5 <= z <= 17 or (x > 0 and (z > 16 or abs(z+10)+x > 14)):
                continue
            y = 30-round(abs(x)*.66)
            s.put(x, y, z, ROOF)
            s.put(x, y+1, z, WINE if z%7 else RED_TILE)
            if abs(x)%7 == 0:
                s.put(x, y+2, z, CAP)
    for i, j in disk(14, 10):
        s.put(i, 27, j+6, SALT)
    dome(s, 0, 6, 28, 13, 13, True)
    # Westwork with a deep splayed opening. Rose glass framed by two bell towers.
    for z in (-20, 27):
        for x in span(16):
            h = 31-max(0, abs(x)-3)//2
            s.post(x, z, 1, h, SALT)
            if z < 0:
                height = 11-max(0, abs(x)-1) if abs(x) < 6 else 0
                s.clear(x, z, 1, height)
                if abs(x) < 6:
                    s.clear(x, z-1, 1, height)
            for y in (3, 13, 28):
                if (z > 0 or abs(x) > 5 or y > 11) and y <= h:
                    s.put(x, y, z, RED if y == 13 else SUN)
            s.put(x, h+1, z, RIDGE)
        rose(s, 0, 21 if z < 0 else 16, z, 8 if z < 0 else 10)
        for side in (-1, 1):
            s.column(side*10, z, 1, 29, 1)
            s.lamp(side*10, 30, z)
    for z, r in ((-21, 6), (-22, 7), (-23, 8)):
        s.arch(0, z, 6, r, 6, RED, GOLD if r == 7 else CUT, depth=1, pointed=True)
        for side in (-1, 1):
            s.post(r*side, z, 1, 6, SUN if r == 7 else STONE)
    for side in (-1, 1):
        spire(s, 18*side, -19, 47 if side < 0 else 40, 6, broken=side > 0)
        spire(s, 18*side, 24, 29 if side < 0 else 24, 5, ROOF, broken=side > 0)
        s.clear(18*side, -25, 1, 4)
        s.clear(18*side, -13, 1, 4)
        s.post(side*7, -23, 1, 6, WINE)
        s.pennant(side*7, 6, -24, "iberian_vespers", "yellow")
        s.lamp(side*7, 7, -23)
    # Connect the detached shore piers with a partly surviving arcade. Tall lancets on the
    # inner arch frame both doorways, but do not close off the walk around the transept.
    for side in (-1, 1):
        s.plaza(side*17, -29, 9, 4, 1, 6, CUT)
        s.arch(side*23, -29, 9, 5, 6, SALT, SUN, depth=2, broken=2*side if side<0 else 0, pointed=True)
        if side > 0:
            s.post(side*28, -29, 7, 10, BONE)
        s.column(side*18, -29, 1, 11, 1)
        s.arch(side*18, -27, 9, 2, 4, CUT, RIDGE, along_z=True, depth=2)
        s.put(side*18, 12, -29, SUN)
        s.lamp(side*18, 13, -29)
        for z in (-12, -4, 4, 12, 20):
            if z <= 0 or side<0:
                s.arch(24*side, z, 10, 4, 5, CUT, SUN, True, thickness=2, pointed=True)
    # Spiral, open gallery and spiral ravaged by the collapse.
    spiral(s, -18, -19, 37, 4)
    for y in (7, 15, 23, 31):
        s.post(18, -19, y-6, y, "stripped_dark_oak_log", axis="y")
        s.box(14, 22, y, y, -19, -19, OAK)
        s.box(17, 19, y, y, -24, -14, OAK)
    # Walk across the west front above the rose window and descend into the ruined tower.
    s.arch(0, -19, 30, 12, 5, CUT, SUN, depth=2)
    for x in range(-12, 14):
        h = 37 - min(7, max(0, x-2))
        for z in range(-21, -16):
            s.post(x, z, h-1, h, STONE)
            if z in (-21, -17):
                s.put(x, h+1, z, SUN if x%3 == 0 else CUT)
            else:
                s.clear(x, z, h+1, 38)
                if 3 <= x <= 9:
                    s.stair(x, h+1, z, "west")
                    s.clear(x, z, h+2, h+4)
    for x in (12, 13, 14, 15, 16, 17, 18):
        s.box(x, x, 30, 30, -20, -18, OAK)
        s.box(x, x, 31, 34, -20, -18, "air")
    # Choir dais, divided upper archive and chapel supplies.
    for x in span(6):
        s.stair(x, 1, 20, "south")
        for z in range(21, 27):
            s.put(x, 1, z, BONE if abs(x) in (3, 6) else STONE)
    s.box(-3, 3, 2, 2, 24, 24, RED)
    s.put(0, 3, 24, "lectern", facing="north", powered="false", has_book="false")
    for x in (-4, 4):
        s.post(x, 23, 2, 3, SUN)
        s.beacon(x, 4, 23)
    belfry(s, -6, -30)
    belfry(s, 5, 18)
    clock_face(s, 0, 21, -20)
    workshop(s, -28, 3, 8, clock=True)
    s.chest(-18, -19, "archive", 38)
    s.chest(0, 25, "survey", 2)
    s.chest(30, 7, "cache")
    s.guard(1, -24)
    s.guard(-3, 12, kind="lantern")
    s.guard(-20, -22, 38)
    s.guard(23, 5, kind="hound")
    return s


def quay(s, x, z, rx, rz):
    """Timber decking on thin rows of stone piles, edged with dark oak."""
    for i in span(rx):
        for j in span(rz):
            edge = abs(i) == rx or abs(j) == rz
            footing = (abs(i) == rx or i%7 == 0) and (abs(j) == rz or j%7 == 0)
            if (x+i, z+j) in s.paving:
                continue
            s.pad(x+i, z+j, OAK if edge else "spruce_planks", pier=footing)
            if not footing:
                s.put(x+i, -1, z+j, "stripped_spruce_log", axis="z" if rx > rz else "x")
            elif edge and i*j:
                s.put(x+i, 1, z+j, "dark_oak_log", axis="y")


def hanging_chain(s, a, b, sag):
    """A slack cable with suspension rods represented by axis-aligned chain links."""
    x, y, z = a
    u, v, w = b
    previous = a
    n = max(abs(x-u), abs(z-w))
    for i in range(1, n+1):
        t = i/n
        point = round(x+(u-x)*t), round(y+(v-y)*t-4*t*(1-t)*sag), round(z+(w-z)*t)
        s.beam(previous, point, RIDGE)
        previous = point
        yield point


def viaduct():
    """A road spanning a shipping channel. Walk the opposing stairways through the customs houses."""
    s = Landmark("iberian_tidal_viaduct", 62)
    # The road starts on the sea stair. It turns left behind the jetty and ends on the far bank.
    s.plaza(0, -34, 10, 6, 2, 6, CUT)
    shore_stairs(s, 0, -40, 6)
    quay(s, -16, -34, 13, 3)
    quay(s, 15, 34, 16, 3)
    s.plaza(1, 36, 10, 7, 2, 6, BASE)
    for side in (-1, 1):
        x = side*25
        s.plaza(x, side*31, 9, 8, 3, 8, BASE)
        s.plaza(x, 0, 8, 10, 3, 7, BASE)
        s.plaza(side*40, 0, 5, 7, 2, 7, CUT)
        # Mooring points on either side of the channel. Some are now isolated stumps.
        for z in (-32, 32):
            u = side*40
            s.plaza(u, z, 4, 5, 3, 6, BASE)
            h = 15 if z*side > 0 else 8
            s.column(u, z, 1, h, 2, z*side<0)
            if z*side>0:
                s.lamp(u, h+1, z)
                s.post(u, z, h+2, h+6, "dark_oak_log", axis="y")
                s.put(u, h+7, z, "lightning_rod", facing="up", powered="false")
        # Stepped arcade under each flight. The side apertures are open to the sea.
        for i in range(25):
            z = side*(30-i)
            h = min(i, 20)
            for u in span(5):
                a = x+u
                if i == 0:
                    s.pad(a, z, CUT)
                if i % 6 == 0 or i > 20:
                    s.pad(a, z, BASE, headroom=5)
                    if abs(u) >= 3 or i > 20:
                        s.post(a, z, 1, h, BASE if abs(u) != 4 else SALT)
                if i>0:
                    s.post(a, z, max(0,h-2), h, SALT)
                s.clear(a, z, h+1, h+4)
                if abs(u) == 5:
                    s.put(a, h, z, WINE)
                    s.put(a, h+1, z, STONE)
                    if i%4 == 0:
                        s.put(a, h+2, z, SUN)
                        s.lamp(a, h+3, z)
                elif 0 < i <= 20:
                    s.stair(a, h, z, "south" if side < 0 else "north", "sandstone" if abs(u)<4 else "stone_brick")
            if i%6 == 3 and 6 <= i <= 18:
                for a in (-4, 4):
                    s.arch(x+a, z, i-6, 3, 4, CUT, RED, True, depth=2)
        # A tall gate just nicked by the ships' rigging. The central passage is open in two directions.
        for dx, dz in corners(6):
            h = 45 if dx*dz*side > 0 else 39
            s.column(x+dx, dz, 1, h, 2)
            for k in range(3):
                r=2-k
                s.box(x+dx-r, x+dx+r, h+1+k*2, h+2+k*2, dz-r, dz+r, ROOF if k else GOLD)
            cross(s, x+dx, h+7, dz, 1)
        for u in span(6):
            for v in span(6):
                a, b=x+u, v
                s.put(a, 19, b, BASE)
                s.put(a, 20, b, CUT if abs(u)+abs(v)>4 else RED)
                if abs(u)<4 or abs(v)<4:
                    s.clear(a, b, 21, 32)
        for offset in (-6, 6):
            for k in (8, 28):
                s.arch(x, offset, k, 6, 7, SALT, SUN, depth=2, pointed=True)
                s.arch(x+offset, 0, k, 6, 7, SALT, SUN, True, 2, pointed=True)
            for k in (17, 37, 38):
                s.box(x-6, x+6, k, k, offset-1, offset+1, RIDGE if k != 37 else RED)
                s.box(x+offset-1, x+offset+1, k, k, -6, 6, RIDGE if k != 37 else RED)
        for a, b in disk(6):
            if a*a+b*b<16:
                continue
            s.put(x+a, 38, b, WINE)
            s.put(x+a, 39, b, GREEN)
        for d in (-1, 1):
            u = x+d*6
            s.pennant(u, 26, -10, "iberian_high_span", "white")
            s.post(u, -9, 24, 27, CUT)
            s.lamp(u, 28, -9)
        # One ruined side bay over navigable water, with a tall cutwater.
        s.column(41*side, 0, 1, 18, 2)
        for d in (-4, 4):
            s.arch(side*36, d, 8, 5, 9, SALT, RED, depth=2,
                   broken=3*side if side>0 and d>0 else 0)
            s.column(side*41, d, 1, 16, 1)
        for u in range(30, 44):
            for v in span(5):
                if side > 0 and (u>37 and v>0 or u>40):
                    continue
                s.post(side*u, v, 19, 20, STONE)
                s.clear(side*u, v, 21, 24)
        for a, h, b in hanging_chain(s, (x, 38, side*6), (side*40, 19, side*32), 6):
            if abs(b)%6 == 0:
                s.put(a, h-1, b, IRON)
                s.lamp(a, h-2, b)
    # Centre span. Two arch ribs enclose an open spandrel, allowing a boat to pass underneath.
    for z in (-4, 4):
        s.arch(0, z, 2, 20, 14, SALT, SUN, depth=2, thickness=3)
        for x in span(20):
            h=round_top(x, 20, 14)+2
            s.put(x, h+2, z, RED)
            if x%4==0:
                s.post(x, z, h+3, 18, STONE)
                s.lamp(x, 18, z)
        for x,y,b in hanging_chain(s, (-19, 43, z), (19, 43, z), 13):
            if x%4==0:
                s.post(x, b, 22, y-1, "chain", axis="y")
                s.put(x, y-1, b, IRON)
        for side in (-1,1):
            s.beam((side*19, 43, z), (side*19, 38, z), RIDGE)
    for x in span(19):
        for z in span(5):
            s.put(x, 19, z, BASE if abs(z)<5 else WINE)
            s.put(x, 20, z, STONE if abs(z)>1 else RED)
            s.clear(x, z, 21, 21)
            if abs(z)<4:
                s.clear(x, z, 22, 26)
            if abs(z)==5:
                s.put(x, 21, z, SUN if x%4 == 0 else CUT)
                if abs(x)%6 == 2:
                    s.put(x, 22, z, RIDGE)
                    s.lamp(x, 23, z)
    # The salvaged arch keystone. A small gallery on the lee side houses the city register.
    for z in (-6,6):
        rose(s, 0, 16, z, 4)
    belfry(s, 0, -34)
    belfry(s, -24, -3, 20)
    belfry(s, 1, 35)
    hoist(s, -25, 32, 2, 10, deck=20)
    workshop(s, 4, 3, 40, clock=True)
    s.chest(-39, -2, "archive", 21)
    s.chest(0, 38, "survey")
    s.chest(-29, -33, "cache")
    s.chest(29, 32, "cache")
    s.guard(-20, -34, kind="hound")
    s.guard(0, 0, 21, kind="lantern")
    s.guard(-36, 1, 21)
    s.guard(26, 35)
    return s


def warehouse(s, x, z, r, length, ruined=False):
    """Open fish market with a storm-damaged roof. The wide doors face the slipway."""
    s.plaza(x,z,r+1,length+1,1,10,CUT)
    for i in span(r):
        for j in span(length):
            a,b=x+i,z+j
            if abs(i)==r and abs(j)>2 or abs(j)==length:
                if ruined and j>3 and i>0:
                    s.post(a,b,1,2+noise(a,b)%3,RUBBLE)
                    continue
                corner=abs(i)==r and abs(j)==length
                s.post(a,b,1,8,"stripped_dark_oak_log" if corner else SALT)
                if not corner:
                    s.put(a,2,b,RED)
                    s.put(a,7,b,WINE)
                    if (abs(j)==5 or abs(i)==3) and abs(i)+abs(j)<r+length:
                        s.post(a,b,4,6,ROSE)
            s.put(a,0,b,"spruce_planks" if j%4 else OAK)
    for j in range(-length-1,length+2):
        for i in span(r+1):
            a,b=x+i,z+j
            h=9+r-abs(i)
            if ruined and i+j>6 and j>1:
                continue
            s.put(a,h,b,RED_TILE if i else RIDGE)
            s.put(a,h-1,b,WINE)
            if abs(j)==length:
                s.post(a,b,8,h-2,CUT if i%3 else OAK)
            if not j%4:
                s.put(a,8,b,"stripped_dark_oak_log",axis="x")
                if i==0:
                    s.post(a,b,7,h-1,"chain",axis="y")
                    s.lamp(a,6,b)
    for side in (-1,1):
        s.arch(x+side*r,z,5,3,3,STONE,SUN,along_z=True)
        s.pennant(x+side*(r-2),5,z-length-1,"iberian_last_sail","yellow")
    for i,j in ((-3,4),(2,-4),(3,-4),(3,-3),(2,-3),(-4,-6)):
        s.post(x+i,z+j,1,1+noise(i,j)%3,"stripped_spruce_log",axis="y")
        s.put(x+i,1,z+j,"waxed_cut_copper" if i!=-3 else "bookshelf")


def crane(s,x,z,sign,h):
    """A fixed dockside jib, diagonal braces, counterweight and iron cargo hook."""
    s.plaza(x,z,4,4,1,5,BASE)
    s.column(x,z,1,6,2)
    for side in (-1,1):
        for i in (-1,1):
            s.beam((x+i*2,5,z+side*2),(x+i, h-1,z+side),OAK)
        for y in range(7,h,4):
            s.beam((x-1,y,z+side),(x+1,min(h,y+3),z+side),GOLD)
            s.beam((x+1,y,z+side),(x-1,min(h,y+3),z+side),BRONZE)
        s.beam((x-sign*6,h-1,z+side),(x+sign*16,h+3,z+side),OAK)
        s.beam((x,h-8,z+side),(x+sign*12,h+2,z+side),RIDGE)
    s.post(x,z,6,h+5,IRON)
    s.lamp(x,h+6,z)
    for i in range(-7,17):
        y=h+round(i*.18)
        a=x+sign*i
        s.put(a,y,z,IRON if i%3==0 else GOLD)
        if i%4 == 0:
            s.box(a,a,y,y,z-1,z+1,RIDGE)
    s.box(x-sign*6-1,x-sign*6+1,h-5,h-2,z-2,z+2,IRON)
    s.box(x-sign*6-1,x-sign*6+1,h-4,h-4,z-2,z+2,GOLD)
    s.beam((x-sign*6,h,z),(x,h+4,z),RIDGE)
    s.beam((x,h+4,z),(x+sign*16,h+3,z),RIDGE)
    end=x+sign*16
    s.post(end,z,9,h+3,"chain",axis="y")
    s.post(end,z,7,9,IRON)
    s.put(end+sign,7,z,IRON)
    s.put(end+sign*2,7,z,IRON)
    s.put(end+sign*2,8,z,GOLD)
    s.put(end,10,z,"lantern",hanging="true")


def frigate(s):
    """Wreck in a dry dock, bowsprit north. A broken mizzen and torn square sails keep their rigging."""
    # Ribs, oak hull and the white gun stripe. Cut a continuous hold clear of the ballast bed.
    for z in range(-32,30):
        r = max(1, min(10,11-max(0,-z-10)//2, 10-max(0,z-15)//4))
        for x in span(r):
            a = abs(x)
            deck = 7+max(0,-z-22)//3+max(0,z-20)//3
            low = round(3*(a/r)**3)
            s.pad(x,z,OAK if a>0 else RIDGE,deck+4,False)
            if a<=1 or (a==r and z%6==0):
                s.marker(x,-2,z,"pier")
            for k in range(1,deck):
                if k>=low and (a>=r-1 or abs(z)>=29 or k<=low+1):
                    mat = OAK if k in (1,2,6) or z%6==0 else "spruce_planks"
                    if k==4:
                        mat = BONE if z%4 else RIDGE
                    if k==5 and z%4==0:
                        mat = IRON
                    s.put(x,k,z,mat)
            if -4<=z<=3 and a<=2:
                continue
            s.put(x,deck,z,"spruce_planks" if a<r else OAK)
            if a==r and not (4 <= abs(z) <= 9 or x>0 and z < -7):
                s.put(x,deck+1,z,"dark_oak_fence")
                if z%4==0:
                    s.put(x,deck+1,z,OAK)
                    s.lamp(x,deck+2,z)
            if a>=r-1 and abs(z)>=15 and z%3==0:
                s.post(x,z,low,deck,GOLD if z>=22 else "stripped_dark_oak_log")
    s.beam((0,9,-28),(0,16,-44),"dark_oak_log")
    for side in (-1,1):
        s.beam((side*4,8,-24),(0,11,-32),GOLD)
    # Stern gallery, captain's berth and projecting glazed bay.
    for z in range(17,29):
        for x in span(6):
            if abs(x)==6 or z in (17,28):
                if z!=17 or abs(x)>1:
                    s.post(x,z,8,13,OAK)
                    if z>20 or abs(x)>2:
                        s.post(x,z,10,12,ROSE if x%3 else BONE)
                else:
                    s.clear(x,z,8,12)
            s.put(x,14,z,RIDGE if abs(x)==6 else OAK)
            if abs(x)==6 or z in (17,28):
                s.put(x,15,z,"dark_oak_fence")
            if abs(x)<6 and 17<z<28:
                s.put(x,7,z,"spruce_planks")
                s.clear(x,z,8,13)
    for x in span(5):
        s.put(x,13,29,GOLD)
        s.put(x,9,29,RIDGE)
        if not x%2:
            s.post(x,29,10,12,SUN)
    # A broad ramp into the broken cargo hatch. Chest lies beyond the mainmast.
    for k in range(6):
        for x in (-1,0,1):
            s.stair(x,7-k,3-k,"south","dark_oak")
            s.put(x,6-k,3-k,OAK)
            s.clear(x,3-k,8-k,11-k)
    for k in range(-9,-2):
        for x in (-1,0,1):
            s.put(x,1,k,"spruce_planks")
            s.clear(x,k,2,6)
    # Sail cloth is bowed by three blocks at its belly. The strips along the leeches have torn away.
    for z,h,w in ((-16,35,13),(10,47,16),(24,22,8)):
        base=8 if z<20 else 15
        s.post(0,z,base,h,"stripped_dark_oak_log")
        s.post(-1,z,base,h-8,"dark_oak_log")
        s.post(1,z,base,h-8,"dark_oak_log")
        for k in range(base+5,h,7):
            s.box(-1,1,k,k,z,z,GOLD)
        s.lamp(0,h+1,z)
        if z==24:
            s.beam((0,h,z),(6,h+3,z+4),OAK)
            continue
        for side in (-1,1):
            s.beam((side*8,8,z+6),(side,h-8,z),RIDGE)
            s.beam((side, h-8,z),(side*8,8,z-4),RIDGE)
        for i in span(2):
            for j in span(2):
                if i*j and abs(i)+abs(j)>3:
                    continue
                s.put(i,h-5,z+j,OAK)
                if max(abs(i),abs(j))==2:
                    s.put(i,h-4,z+j,"dark_oak_fence")
        # Signal pennant, two courses of canvas and the mark of the setting sun.
        for i in range(1,9):
            for k in range(4):
                if k>0 and i>8-k:
                    continue
                s.put(i,h-k,z,WINE if k in (0,3) else "red_wool")
        for y0,width,drop in ((h-7,w-3,9),(h-18,w,11)):
            if y0-6<=9:
                continue
            s.box(-width,width,y0,y0,z-1,z,"dark_oak_log",axis="x")
            for x in span(width-1):
                end=drop-(abs(x)*3//width)
                if x>width//2 and z<0 or z>0 and x<-width//2:
                    end-=noise(x,z,y0)%6
                if z<0 and x in (5,6) and y0==h-7:
                    end-=4
                for k in range(1,max(2,end)+1):
                    if y0-k<10:
                        continue
                    depth=1+round(2.4*math.sin(k*math.pi/drop)*(1-.5*(x/width)**2))
                    col="white_wool" if noise(x,k,y0)>17 else "white_terracotta"
                    if k==1 or abs(x)==width-1:
                        col=WINE
                    elif abs(x)==1 and k in range(3,9) or k in (4,5) and abs(x)<=4:
                        col="red_wool"
                    if k>1:
                        s.put(x,y0-k+1,z-depth,col)
                    s.put(x,y0-k,z-depth,col)
    s.beam((0,16,-44),(0,34,-16),RIDGE)
    s.beam((0,34,-16),(0,46,10),RIDGE)
    s.beam((0,46,10),(0,22,24),RIDGE)


def harbor():
    """A vessel under repair dominates a terraced port enclosed by cranes, the market and harbour chains."""
    s = Landmark("iberian_grand_harbor", 50)
    s.plaza(-25,-31,12,9,3,8,BASE)
    shore_stairs(s,-25,-40,6)
    for side in (-1,1):
        s.plaza(side*29,0,15,32,4,6,BASE)
        quay(s,side*19,33,4,7)
        for z in range(-28,30,6):
            for i in span(2):
                s.put(side*18+i,0,z,SUN if i==0 else "cracked_stone_bricks")
        for z in (-19,22):
            s.plaza(15*side,z,3,3,1,6,OAK)
            s.column(14*side,z,1,4,1)
            s.lamp(14*side,5,z)
    s.plaza(0,36,35,6,4,7,RUBBLE)
    warehouse(s,-34,4,7,11)
    warehouse(s,34,-17,7,9,True)
    warehouse(s,34,17,7,9)
    crane(s,-25,-20,1,23)
    crane(s,24,20,-1,26)
    crane(s,23,-6,-1,19)
    belfry(s,-28,23)
    belfry(s,21,-24)
    frigate(s)
    for side in (-1,1):
        for z in range(side*7-2,side*7+3):
            for i in range(11):
                x=side*(20-i)
                h=min(i,7)
                s.pad(x,z,OAK)
                s.post(x,z,1,h,OAK if i%3==0 else "spruce_planks")
                if 0<i<=7:
                    s.stair(x,h,z,"west" if side>0 else "east","dark_oak")
                s.clear(x,z,h+1,h+4)
    # Twin stays tie the operating winch to the harbour crane.
    for x,h in ((-26,22),(-21,24),(-15,25)):
        s.beam((x,h,-19),(x,21,-16),OAK)
        s.put(x,21,-17,GOLD)
    hoist(s,-26,20,-16,13)
    workshop(s,32,3,22,clock=True)
    s.chest(0,-8,"archive",2)
    s.chest(3,26,"survey",8)
    s.chest(-31,7,"cache")
    s.chest(30,16,"cache")
    s.guard(-21, -28, kind="hound")
    s.guard(24, 9)
    s.guard(-5, 13, 8, kind="lantern")
    s.guard(-33, 10)
    return s


def sunwheel(s, y, z, radius):
    """A giant dial in the north face of the keep. Open rays and a damaged copper ring."""
    for i,j in disk(radius+5):
        d=math.hypot(i,j)
        t=math.atan2(j,i)
        spoke=abs(math.sin(6*t))*d
        if d<6:
            s.box(i,i,y+j,y+j,z-2,z+2,SUN if d>=4.5 else GOLD)
            if d<4.5:
                s.put(i,y+j,z-3,ROSE if i*j else "ochre_froglight")
        if d>5 and d<radius-1:
            if spoke<3:
                s.box(i,i,y+j,y+j,z-1,z,BRONZE if spoke>=1.3 else GOLD)
                if spoke<1.25:
                    s.put(i,y+j,z-2,SUN)
            if abs(d-radius*.65)<.78:
                s.put(i,y+j,z,RIDGE)
        if d>=radius-2.1 and d<=radius+.5:
            if i>4 and j>1 and i+j>radius+3 and j<i:
                continue
            s.box(i,i,y+j,y+j,z-1,z+1,RED)
            s.put(i,y+j,z-2,SUN if d>=radius-1.1 else WINE)
            if abs(math.sin(12*t))<.39:
                s.put(i,y+j,z-3,"ochre_froglight" if spoke<2 else GOLD)
        if d>radius and spoke<3.25-(d-radius)*.54:
            s.box(i,i,y+j,y+j,z-1,z,GOLD)
            if spoke<1:
                s.put(i,y+j,z-2,SUN)
    for n in range(12):
        theta=n*math.pi/6
        s.beam((round((radius-3)*math.cos(theta)), y+round((radius-3)*math.sin(theta)), z),
               (round((radius+4)*math.cos(theta)), y+round((radius+4)*math.sin(theta)), z), GOLD)
    for side in (-1,1):
        for b in (-1,1):
            s.beam((0,y,z+1),(side*21,y+b*13,z+2),RIDGE)
            s.beam((0,y+1,z+1),(side*21,y+b*13+1,z+2),GOLD)


def clock_gallery(s):
    """Two flights behind the solar dial reach the governor without entering the sweep."""
    for x in range(2, 9):
        for z in (25, 26, 27):
            s.put(x, 28, z, OAK)
            s.clear(x, z, 29, 32)
        s.put(x, 29, 27, RIDGE)
    for x in (2, 8):
        s.post(x, 26, 19, 27, OAK)
        s.post(x, 26, 29, 30, GOLD)
        s.lamp(x, 31, 26)
    for x0, direction in ((7, 1), (3, -1)):
        for k in range(10):
            z = 15 + k if direction > 0 else 24 - k
            h = 19 + k if direction > 0 else 29 + k
            for x in (x0 - 1, x0):
                s.clear(x, z, h + 1, h + 4)
                s.put(x, h - 1, z, OAK)
                s.stair(x, h, z, "south" if direction > 0 else "north", "dark_oak")
            for x in (x0 - 2, x0 + 1):
                s.post(x, z, h - 1, h, RIDGE)
                s.put(x, h + 1, z, GOLD if k % 4 == 0 else OAK)
                if k % 4 == 0:
                    s.lamp(x, h + 2, z)
    # Walk past the gauge and step down to the clutch. The front glass stays intact.
    for x in (2, 3, 4):
        for z in range(9, 16):
            height = 38 if z >= 10 else 37
            if x < 3 and z in (10, 11, 12):
                continue
            s.clear(x, z, height + 1, height + 3)
            s.put(x, height, z, IRON if x == 4 else OAK)
            if x == 4:
                s.put(x, height + 1, z, GOLD if z % 3 == 0 else RIDGE)
    s.put(2, 37, 9, SUN)
    s.clear(1, 9, 38, 41)
    s.clear(2, 9, 38, 41)
    s.put(2, 37, 8, GOLD)
    for x, z, y in ((4, 9, 39), (4, 14, 40), (1, 14, 39)):
        s.put(x, y - 1, z, IRON)
        s.lamp(x, y, z)


def citadel():
    """Concentric sea defences with a breached east bastion and a noon dial above the open keep."""
    s=Landmark("iberian_solar_citadel",66)
    # Zigzag curtain walls of the old artillery fort.
    for x in span(44):
        for z in span(39):
            d=max(abs(x),abs(z)+4,(abs(x)+abs(z))*.71)
            t=math.atan2(x,z)
            wall=36+round(6*abs(math.cos(t*4))**4)
            if d>wall+.6:
                continue
            edge=wall-d
            s.pad(x,z,RIDGE if edge<3 else CUT if edge<7 else SALT,6)
            if 5<edge<6.5:
                s.put(x,0,z,GOLD)
            if edge>5 or abs(x)<=6 and z<0:
                continue
            low=2+(abs(x+z)//2)%3
            height=low if x>24 and -19<z<-5 else 10
            for h in range(1,height+1):
                col = BASE if edge>2 else SALT
                if h in (2,8):
                    col=RED
                if h==height:
                    col=CUT
                if 4<=h<=6 and (x if abs(z)>abs(x) else z)%7 in (0,1):
                    col="air"
                s.put(x,h,z,col)
            if edge<1.8 and height>=10 and round(t*24/math.pi)%2==0:
                s.post(x,z,11,12,STONE)
                s.put(x,13,z,CAP)
    for side in (-1,1):
        # Outward-pointing coastal bastions and collapsed earthworks.
        for d in (-1,1):
            x,z=32*side,28*d
            s.plaza(x,z,10,10,5,7,BASE)
            harm=side==1 and d==-1
            for a in span(9):
                for b in span(9):
                    if abs(a)+abs(b)>13:
                        continue
                    dist=max(abs(a),abs(b),abs(a)+abs(b)-4)
                    h=14 if not harm else max(3,9-(a-b)//3)
                    u,v=x+a,z+b
                    s.post(u,v,1,h,BASE)
                    if dist>=8:
                        s.post(u,v,4,h-2,SALT)
                        s.put(u,h-1,v,RED)
                        if not harm and (a+b)%4!=0:
                            s.post(u,v,h+1,h+2,CUT)
                    s.put(u,h,v,CUT if dist<8 else WINE)
            if not harm:
                spire(s,x,z,22,4,ROOF,False,14)
        # Outer gate with a cutwater and lamp, and the second gate with its narrow bridge.
        s.plaza(12*side,-30,6,8,2,5,BASE)
        spire(s,12*side,-30,24,5,ROOF,side<0)
        s.pennant(side*8,10,-36,"iberian_corona","yellow")
        s.post(side*8,-35,8,13,STONE)
        s.lamp(side*8,14,-35)
        s.column(side*7,-32,1,16,1)
        s.column(side*7,-28,1,16,1)
    for z in (-32,-28):
        s.arch(0,z,7,7,8,CUT,SUN,depth=2,pointed=True)
    for x in span(7):
        for z in range(-33,-26):
            s.put(x,17,z,CUT)
            if z==-33 and x%3:
                s.put(x,18,z,WINE)
    cross(s,0,18,-33)
    s.plaza(0,-38,8,2,1,6,SUN)
    shore_stairs(s,0,-40,6)
    # The parade amphitheatre. Four aisles cut through the steep banks.
    for x,z in disk(28,12):
        if z>6 or abs(x)<6 or z<-23 or abs(x)>25:
            continue
        d=math.hypot(x,z)
        h=1+(int(d)-12)//2
        if z in (-5,-4,-3) or abs(abs(x)+z)<2:
            continue
        s.post(x,z,1,h,CUT if int(d)%2 else STONE)
        s.clear(x,z,h+1,h+3)
        if int(d) in (16,22):
            s.put(x,h,z,RED)
    # The tall tribunal above the battery; two exposed flights go all the way to the clock deck.
    s.plaza(0,19,23,12,3,7,BASE)
    for z in range(7,32):
        for x in span(22):
            s.post(x,z,1,18,BASE)
            if z in (7,31) or abs(x)==22:
                for h in range(2,19):
                    col=SALT if h%8 else RED
                    if h in (4,17):col=SUN
                    if 6<=h<=14 and x%6 in (2,3) and z==7:col=ROSE
                    s.put(x,h,z,col)
            s.put(x,18,z,CUT)
            s.clear(x,z,19,25)
            if abs(x)<7 and z<27:
                s.clear(x,z,1,11)
                if z in (9,17,25) and abs(x)>4:
                    s.post(x,z,1,10,STONE)
    for z in (7,15,23):
        s.arch(0,z,6,6,5,STONE,WINE,depth=2,pointed=True)
        s.post(0,z,8,10,"chain",axis="y")
        s.lamp(0,7,z)
    for side in (-1,1):
        for k in range(19):
            z=-10+k
            for i in span(2):
                x=side*10+i
                s.post(x,z,1,k,BASE)
                if k:
                    s.stair(x,k,z,"south")
                s.clear(x,z,k+1,k+4)
            for i in (-3,3):
                s.post(side*10+i,z,1,k+1,RED if k%4 else STONE)
                s.put(side*10+i,k+2,z,SUN)
                if not k%4:s.lamp(side*10+i,k+3,z)
        spire(s,20*side,20,31 if side<0 else 28,5,SHINGLE,side>0,18)
        s.column(side*20,13,19,34,2)
        s.lamp(side*20,53,13)
        s.beacon(side*7,20,26)
        s.put(side*7,19,26,SUN)
    for h in (22,51):
        s.arch(0,13,h,20,5,CUT,GOLD,depth=2,thickness=3)
    sunwheel(s,38,11,15)
    # The treasury under the clock is accessible even when the machinery is at rest.
    for z in range(23,27):
        s.box(-3,3,1,1,z,z,WINE)
        s.box(-3,3,19,19,z,z,WINE)
    belfry(s,0,-21)
    belfry(s,-10,25,18)
    engine(s,0,38,7,7,base=18)
    clock_gallery(s)
    workshop(s,-5,3,-12,clock=True)
    s.chest(0,25,"survey",2)
    s.chest(0,25,"archive",20)
    s.chest(13,-12,"cache")
    s.guard(-2, -29)
    s.guard(4, -12, kind="hound")
    s.guard(3, 15, kind="lantern")
    s.guard(8, 19, 19)
    return s
