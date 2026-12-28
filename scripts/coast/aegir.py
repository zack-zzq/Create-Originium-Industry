"""Submerged civic works. Oxidised copper, dark ceramic ribs and luminous navigation lines."""
import math

from .site import BRONZE, DARK, GREEN, IRON, PRISM, RIB, SHINGLE, TILE, TUFF, WAVE, noise, span
from .machinery import engine, sluice, workshop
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
                    # The deck has collapsed here. Keep the swim lane behind the sluice
                    # open even where the seabed rises through the missing span.
                    s.clear(x, z, 1, 6)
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
    sluice(s, -31)
    workshop(s, 0, 4, 36)
    s.chest(4, -2, "archive")
    s.chest(-19, -8, "locker")
    s.chest(19, 8, "locker")
    s.chest(-2, 36, "locker", 12)
    s.guard(-4, -24, kind="pincer")
    s.guard(0, 5, 7, kind="medusa")
    s.guard(18, 0)
    s.guard(-35, 0)
    return s


def dock():
    """Sheared slipway with a dismantled survey vessel in an ivory rib cage."""
    s = Landmark("aegir_leviathan_dock", 24)
    s.entry = (0, 3, -39)
    # Ballast bed, two broken rails, warning stripes at both ends of the launch cradle.
    for z in range(-43, 43):
        w = 14 - max(0, (abs(z)-32)//2)
        for x in span(w):
            i = abs(x)
            color = TILE if i < w-1 else DARK
            if i in (4, 7):
                color = RIB if z%5 else WAVE
            if i in (0,1) or abs(z) >= 40 and (i+z)%5 <= 1:
                color = GREEN if i else WAVE
            s.pad(x, z, color, 10)
            if i in (5, 6):
                s.put(x, 1, z, GREEN if z%6 in (0,1) else RIM)
            if i == 8 and z%6 in (0, 1):
                s.post(x, z, 1, 2, TUFF)
                s.put(x, 3, z, RIB)
                s.put(x, 4, z, SEA)
    # A shell with an open prow, broken flanks and rows of portholes. The keel curls up into a tail.
    for z in range(-31, 35):
        radius = max(2, round(9*math.sqrt(max(0, 1-((z+6)/39)**2)) - max(0, z-13)/9))
        keel = 3 + max(0, (abs(z)-19)//4)
        for x in span(radius):
            d = abs(x)
            floor = keel+round(4*(d/radius)**2)
            crown = 13 - round(2*(d/radius)**2) + (keel-3)//2
            breach = x > 1 and -9 < z < 8 and d + noise(x,z)%3 > 5
            for y in range(floor-1, floor+1):
                mat = RIB if not x or z%8 == 0 else GREEN if not d%4 else DARK
                s.put(x, y, z, mat)
            if d<radius-1:
                s.clear(x, z, floor+1, max(floor+1, crown-1))
            if d>=radius-1 and not breach:
                for y in range(floor, crown+1):
                    col = RIB if z%6 == 0 else WAVE if y==8 else TILE
                    if y in (9,10) and z%6 in (2,3,4):
                        col = LENS if d==radius else (GLASS if z%6!=3 else SEA)
                    s.put(x, y, z, col)
            if not (x > 1 and -9 < z < 8 and d > 4) and (abs(z)>12 or d>2 or z%7 in (2, 3)):
                s.post(x, z, crown, crown+1, BRONZE if z%7 in (2,3) else DARK if d%5 else SHINGLE)
                if x==0 and z>12:
                    s.put(x, crown+2, z, SEA if z%4==0 else WAVE)
                if 3 <= d <= 5 and -22<z<-12:
                    s.put(x, crown+1, z, GLASS)
            # Catwalk through the hold, raised to clear the frames below.
            if d<=2 and -28<=z<=24:
                s.put(x, 6, z, RIB if d == 2 else GRILL if x else WAVE)
                s.clear(x, z, 7, 10)
    # Stern hydroplanes frame the intact propeller at the rear.
    for side in (-1, 1):
        for k in range(15):
            x = side*(k+1)
            z = 28 + k//2
            y = 12 + k//3
            for j in range(-3, 4-k//4):
                s.post(x, z+j, y-1, y, RIB if j in (-3, 3-k//4) else PRISM if j==0 else GREEN)
            s.put(x, y+1, z, WAVE if k<14 else SEA)
        # Forward stabilisers sweep backwards toward the torn passenger compartment.
        for k in range(10):
            for j in range(6-k//2):
                s.post(side*(k+7), k-19+j, 7+k//4, 8+k//4, RIB if j==0 else DARK)
    for i,j in disk(6):
        d = math.hypot(i,j)
        if d>=5 or d<1.7 or abs(math.sin(2*math.atan2(i,j)+d*.19)) < .55:
            s.box(i, i, 10+j, 10+j, 34, 35, BRONZE if d>=5 else SEA if d<1.7 else RIB)
    # The original white arches on raised blocks describe the cross-section of a much larger hull.
    for i,z in enumerate(range(-30, 33, 6)):
        r = 16-abs(i-5)//2
        h = 22-abs(i-5)
        for side in (-1,1):
            x = r*side
            s.plaza(x, z, 2, 2, 1, 6, RIM)
            ruin = (i,side) in ((0,1),(4,1),(5,1),(6,1),(9,-1))
            s.column(x, z, 1, 5 if ruin else 9, 1, ruin)
            if ruin:
                s.post(x, z, 3, 5, IVORY)
                s.beam((x, 5, z), (x+side*3, 5, z-3), IVORY)
                continue
            for v in span(1):
                s.post(x, z+v, 8, 11, RIB)
            s.put(x, 9, z, SEA)
            old=(x, 9, z)
            for k in range(1, 18):
                t = .5*math.pi*k/17
                if i in (0,4,5,6,9) and k>10:
                    break
                new=side*round(r*math.cos(t)), 9+round((h-9)*math.sin(t)), z
                a,b,c=new
                for v in span(1):
                    s.beam((old[0],old[1],c+v), (a,b,c+v), IVORY if v or k%5 else WAVE)
                s.beam((old[0]+side,old[1],c),(a+side,b,c), AQUA if k%5 else SEA)
                old=new
            if i not in (0,4,5,6,9):
                s.post(0,z,h,h+1,RIB)
                s.put(0,h+2,z,SEA)
    # Twin apron gantries and workshops, linked by catwalks at three heights.
    for side in (-1,1):
        s.plaza(26*side,0,5,36,4,6,RIM)
        for z in (-30,-18,0,18,30):
            s.plaza(19*side,z,4,2,0,4,RIB)
            for a in range(15,31):
                s.put(a*side,0,z,WAVE)
                s.clear(a*side,z,1,3)
        for z in (-25,0,25):
            pod(s, 36*side, z, 7, 8, side==1 and z==0)
            for u in range(27,39):
                s.pad(u*side,z,WAVE)
                s.clear(u*side,z,1,4)
        for z in (-13,13):
            obelisk(s,36*side,z,19,3)
            s.plaza(32*side,z,5,3,1,5,DARK)
        for z in (-32,-11,11,32):
            s.column(25*side,z,1,13,1)
            s.put(25*side,14,z,SEA)
            # Cantilever facing the ship, with a hanging gripper.
            if side<0 or z>0:
                s.beam((25*side,12,z),(9*side,20,z),RIB)
                s.beam((25*side,13,z),(25*side,19,z),GREEN)
                s.beam((25*side,19,z),(9*side,20,z),GREEN)
                s.post(9*side,z,15,19,"chain",axis="y")
                s.put(9*side,14,z,BRONZE)
                s.put(9*side,13,z,SEA)
        for z in range(-32,33):
            for u in span(2):
                if side>0 and -11<z<-4 and u<2:
                    continue
                s.put(side*(u+25),11,z,RIB if abs(u)==2 else GRILL)
                if abs(u)==2 and z%6==0:
                    s.put(side*(u+25),12,z,SEA)
        for z in range(3,9):
            for k in range(22,25):
                s.clear(side*k,z,12 if k>=23 else 1,16)
        s.air(side*26,0)
        s.air(side*24,-24)
    # Both breaches in the keel remain large enough for a diver in armour.
    for z in (-31, 26):
        for x in span(1):
            for j in range(-2,4):
                s.clear(x,z+j,6,10)
    s.air(0,-37)
    s.air(0,34)
    s.air(0,0,6)
    engine(s,0,10,33,4,reverse=True)
    workshop(s,35,3,-2)
    s.chest(0,21,"archive",7)
    s.chest(36,-26,"locker")
    s.chest(-35,25,"locker")
    s.chest(-24,6,"locker",12)
    s.guard(-2,-21,7)
    s.guard(1, 12, 7, kind="pincer")
    s.guard(25, -16, 5, kind="medusa")
    s.guard(-25,18,5)
    return s


def wheel(s, x, y, z, r, fins, side=False, broken=False):
    """Flooded iron bellmouth. Plated vanes occupy the plane in front of the hub."""
    def cell(i, j, k, material):
        a,b=(k,i) if side else (i,k)
        s.put(x+a,y+j,z+b,material)
    for i,j in disk(r+1):
        d=math.hypot(i,j)
        theta=math.atan2(j,i)
        vane=abs(math.sin(fins*.5*theta-.23*d))
        if d>r-2.1:
            if broken and i>2 and j>3 and i+j>9:
                continue
            for k in range(-1,4):
                mat = GREEN if d>r-.3 else TILE if d>r-1.3 else DARK
                if k in (-1,3):
                    mat = BRONZE if d>r-1.3 else RIB
                if k==0 and d<r-.75:
                    mat=WAVE
                cell(i,j,k,mat)
            if d>r-1 and abs(math.sin(6*theta))*d < 3.0:
                cell(i,j,-2,RIM)
                cell(i,j,-3,SEA if d>r else GREEN)
        elif d>=2:
            if vane<.53 and not(broken and i>0):
                cell(i,j,-1,PRISM if vane>.35 else SHINGLE)
            if abs(i*j)==0:
                cell(i,j,3,IRON)
        else:
            for k in range(-2,5):
                cell(i,j,k,RIB if k else GREEN)
            cell(i,j,-3,WAVE if d else SEA)


def duct(s, x, y, z0, z1, radius):
    """Diver-sized, two-ended duct with couplings, floor lights and a maintenance cut."""
    for z in range(z0,z1+1):
        for i,j in disk(radius+1):
            d=math.hypot(i,j)
            joint=(z-z0)%7 in (0,1) or z==z1
            if d<=radius-1.4:
                col="water"
            elif d<=radius+.45:
                col=TILE if joint else DARK if abs(i)>1 else GREEN
                if i==0 and j<0:
                    col=SEA if joint else WAVE
                if abs(j)<=1 and not joint:
                    col=GLASS
            elif joint:
                col=RIB if (z-z0)%7 else BRONZE
            else:
                continue
            s.put(x+i,y+j,z,col)


def turbines():
    """Three turbines, sunken intake tunnels and a transverse loading gallery behind the bulkhead."""
    s=Landmark("aegir_turbine_hall",25)
    s.entry=(0,3,-35)
    s.plaza(0,4,42,14,7,12,RIM)
    s.plaza(0,-32,41,6,4,8,RIB)
    s.plaza(0,34,41,7,5,8,DARK)
    for side in (-1,1):
        for z in (-33,34):
            obelisk(s,side*39,z,15 if z>0 else 12,2)
        for x in (14,41):
            s.plaza(side*x,1,3,34,2,8,GREEN)
            for z in range(-33,35):
                s.put(side*x,0,z,WAVE if z%6 else SEA)
            for z in (-25,-15,-5,5,15,25):
                h=12 if x==41 and z>0 else 17
                s.column(side*x,z,1,h,1)
                s.put(side*x,h+1,z,SEA)
                if z<25 and x==14:
                    s.arch(side*x,z+5,13,5,5,TILE,BRONZE,True,2,2)
            # Elevated service walk. The damaged side stops at a fractured edge.
            for z in range(-28,29):
                if side==1 and -24<z<-6:
                    continue
                for u in span(2):
                    s.put(side*(x+u),10,z,RIB if abs(u)==2 else GRILL)
                    if abs(u)==2 and z%4==0:
                        s.put(side*(x+u),11,z,WAVE)
        for z in (-40,39):
            duct(s,side*14,5,min(z,z-3),max(z,z+3),3)
    for index,x in enumerate((-28,0,28)):
        s.plaza(x,-15,6,21,3,8,RIM)
        s.plaza(x,24,6,15,2,9,RIB)
        for k in (-8,8):
            for z in (-4,5):
                s.column(x+k,z,1,10,1)
                s.put(x+k,11,z,WAVE)
        for d in range(-9,10):
            s.put(x+d,0,-9,SEA if d%4==0 else GREEN)
            s.put(x+d,0,-10,RIB)
        for z in range(-31,32):
            s.put(x,0,z,WAVE if z%6 else SEA)
        # The inspection gallery runs right across the faces of the intake tunnels.
        for z in (-29,-22,-15):
            s.arch(x,z,1,6,7,PRISM,RIB,depth=2)
            for a in (-6,6):
                s.post(x+a,z,1,3,RIB)
            s.put(x,7,z,SEA)
        if x!=0:
            duct(s,x,5,-28,-16,4)
        duct(s,x,5,15,31,4)
        for i in span(11):
            for z in (0,3):
                h=round_top(i,11,11)
                for y in range(1,max(2,12-h)):
                    s.put(x+i,y,z,BRONZE if i%4==0 or y==2 else TILE)
            s.clear(x+i,-1,1,21)
        # Clear the maintenance bay behind the rotor before fitting the hub.
        for a in span(8):
            for b in range(-5,12):
                s.clear(x+a,b,3,21)
        wheel(s,x,12,0,11,6,broken=x>0)
        for u in (-5,5):
            s.column(x+u,9,1,11,1)
            s.post(x+u,9,12,16,RIB)
            s.put(x+u,17,9,SEA)
        s.box(x-5,x+5,10,10,8,10,IRON)
        for u in span(4):
            s.put(x+u,11,9,BRONZE)
        for z in range(4,10):
            s.put(x,12,z,RIB if z!=7 else WAVE)
        s.air(x,-34)
        s.air(x,34)
        s.air(x,-8)
    # A submerged control room behind the centre train. Its great window looks back at the shafts.
    s.plaza(0,35,11,9,3,11,RIB)
    for i in span(10):
        for j in span(8):
            x,z=i,35+j
            if abs(i)==10 or abs(j)==8:
                if abs(i)>2 and abs(j)>2:
                    s.post(x,z,1,9,RIB if i%4==0 else TILE)
                    if abs(i)<9 and 3<abs(i)<8:
                        s.post(x,z,4,7,LENS)
            s.put(x,10,z,GRILL if abs(i)%4 else GREEN)
            if i%5==0 and j%5==0:
                s.put(x,9,z,SEA)
    s.air(0,37)
    for x in span(5):
        s.post(x,40,1,2,WAVE if x%3 else RIB)
    for x in (-28,0):
        engine(s,x,12,-2,7,reverse=x<0)
    workshop(s,-7,4,35)
    s.chest(0,40,"archive",3)
    s.chest(32,35,"locker")
    s.chest(-29,-32,"locker")
    s.chest(3,-9,"locker")
    s.guard(-18,-13,4)
    s.guard(0, 6, 6, kind="pincer")
    s.guard(21,24,6)
    s.guard(-2, 32, 5, kind="medusa")
    return s


def observatory():
    """A flooded astrolabe. Three meridian planes cross at the faceted prism over a star compass."""
    s=Landmark("aegir_prism_observatory",26)
    s.entry=(0,3,-40)
    # Eight star points extend around the raised laboratory. Separate crescents at NE and SW.
    for x,z in disk(45):
        d=math.hypot(x,z)
        a=math.atan2(x,z)
        ray=abs(math.sin(a*4))
        length=18+26*(1-ray)**2
        if d>length and not (29<=d<=34 and x*z<0):
            continue
        edge=length-d
        b=TILE if ray>.32 else PRISM if ray>.12 else RIB
        if edge<1: b=BRONZE
        if abs(math.cos(a*8))*d<1.7 or abs(d-14)<.62 or ray*d<1.1:
            b=WAVE
        if int(d) in (6,11,17) and ray<.17:
            b=SEA
        s.pad(x,z,b,8 if d>20 else 14)
    # Octagonal dais includes a buried register and open sides.
    for x,z in disk(16):
        d=math.hypot(x,z)
        a=math.atan2(x,z)
        ray=abs(math.sin(4*a))
        if d>13.6 and ray>.53:
            s.post(x,z,1,5,RIB if ray>.96 else GLASS)
            s.put(x,1,z,AQUA)
            s.put(x,5,z,SEA if ray>.95 else BRONZE)
        if d>3:
            s.put(x,6,z,PRISM if d>13 else DARK)
            s.put(x,7,z,WAVE if d>15 or ray<.13 else TILE)
            s.clear(x,z,8,19)
        if d<=3:
            s.put(x,0,z,SEA if d<2 else WAVE)
    # Low tilted tide orbit and a high polar meridian. Zodiac lamps are paired at each index.
    for radius,tilt,phi in ((29,.28,.29),(22,-.48,-.6),(15,.81,1.1)):
        def project(angle):
            i=radius*math.cos(angle)
            j=radius*math.sin(angle)
            return (round(i*math.cos(phi)-j*math.sin(phi)*math.cos(tilt)),
                    13+round(j*math.sin(tilt)),
                    round(i*math.sin(phi)+j*math.cos(phi)*math.cos(tilt)))
        last=project(0)
        for n in range(1,361):
            x,y,z=project(math.radians(n))
            if radius==29 and 22<n<62:
                last=x,y,z
                continue
            s.beam(last,(x,y,z),RIB if radius==29 else GREEN if radius==22 else BRONZE)
            s.beam((last[0],last[1]+1,last[2]),(x,y+1,z),PRISM if radius==22 else DARK)
            if n%15==0:
                s.post(x,z,y+1,y+2,WAVE if n%30 else SEA)
            if n%45==0:
                s.box(x-1,x+1,y-1,y-1,z-1,z+1,BRONZE)
                s.put(x,y-2,z,PEARL)
            last=x,y,z
    for i in range(8):
        x,z=polar(32,i*math.pi/4)
        if i%2:
            pod(s,x,z,6,9,i==1)
            for k in range(15,33):
                u,v=polar(k,i*math.pi/4)
                for j in span(1):
                    for a in span(1):
                        s.pad(u+j,v+a,WAVE if not j and not a else TILE)
                        s.clear(u+j,v+a,1,4)
        else:
            obelisk(s,x,z,18)
            for u in (-1,1):
                for k in range(18,41):
                    a,b=polar(k,i*math.pi/4)
                    for off in range(3,6):
                        h,j=(u*off,0) if i%4==0 else (0,u*off)
                        s.pad(a+h,b+j,WAVE if off==4 else DARK,7)
        # A structural cradle carries all circles back to the octagon.
        if i%2:
            a,b=polar(18,i*math.pi/4)
            s.column(a,b,1,13,1)
            s.beam((a,12,b),(x,10,z),BRONZE)
            s.beam((a,13,b),(0,14,0),RIB)
    # The north-south and east-west traverses anchor the projected orbits.
    for side in (-1,1):
        for a,b in ((side,0),(0,side)):
            s.beam((a*31,10,b*31),(a*15,8,b*15),RIB)
            for d in range(16,31):
                x,z=a*d,b*d
                levels=[k for k in range(3,25) if s.at(x,k,z) in (RIB,GREEN,BRONZE,DARK,PRISM)]
                if levels:
                    s.post(x,z,min(levels),max(levels),RIB)
    for side in (-1,1):
        s.beam((side*10,6,-26),(side*14,4,-21),RIB)
        s.pad(side*14,-21)
        s.post(side*14,-21,1,4,BRONZE)
    s.beam((-4,5,19),(-5,8,20),GREEN)
    s.beam((-5,8,20),(-3,9,20),WAVE)
    # Suspended star of cut glass. Snow-white cores and dark edges read through the water.
    for y in range(8,24):
        r=max(0,6-round(abs(15-y)*.85))
        for x,z in disk(r):
            k=math.hypot(x,z)
            mat=PEARL if k<r*.36 else GLASS if not x*z else LENS
            if k>r-1 and (not x*z or abs(x)==abs(z)):
                mat=RIB if y not in (14,15,16) else GREEN
            if y==15:
                mat=BRONZE if k>r-1 else SEA
            s.put(x,y,z,mat)
    for x,z in ((-4,-35),(4,0),(0,17),(21,22),(-23,22),(-23,-22)):
        s.air(x,z)
    for i in range(4):
        for d in range(16,41):
            a,b=polar(d,i*math.pi/2)
            for j in span(4):
                x,z=(a+j,b) if i%2==0 else (a,b+j)
                if s.at(x,0,z) in (None,"water"):
                    s.pad(x,z,DARK,4)
                if abs(j)>2 or d<28 or d>36:
                    s.clear(x,z,1,3)
    workshop(s,20,4,-22)
    engine(s,0,14,31,4)
    s.chest(-2,2,"archive")
    s.chest(22,25,"locker")
    s.chest(-24,-25,"locker")
    s.chest(4,34,"locker")
    s.guard(0,-17,4)
    s.guard(-7, 2, 3, kind="pincer")
    s.guard(20, 17, 4, kind="medusa")
    s.guard(-12,-11,10)
    return s
