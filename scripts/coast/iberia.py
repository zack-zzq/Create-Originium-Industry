"""Iberian ruins. Cut limestone, dark shingles, sun and storm-glass."""
import math

from .site import BASE, BRONZE, GREEN, IRON, OAK, ROOF, ROSE, SALT, SHINGLE, SUN, noise, span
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
    s.chest(-18, -19, "archive", 38)
    s.chest(0, 25, "survey", 2)
    s.chest(30, 7, "cache")
    s.guard(1, -24)
    s.guard(-3, 12)
    s.guard(23, 5)
    return s
