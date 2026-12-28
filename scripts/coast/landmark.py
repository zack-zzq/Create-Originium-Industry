"""Build in one coordinate space. Split at the very end so arches and routes cross tile seams."""
from __future__ import annotations

import math
from collections import Counter
from .site import (BASE, BRONZE, DARK, GREEN, IRON, OAK, PRISM, RIB, ROOF, ROSE, SALT, SHINGLE,
                   SEA_GUARDS, SHORE_GUARDS, SUN, TILE, TUFF, VENT, WAVE, Site, noise, span)
from structure_nbt import encode_structure

STONE = "smooth_sandstone"
CUT = "cut_sandstone"
RED = "red_terracotta"
GOLD = "waxed_cut_copper"
IVORY = "calcite"
GLASS = "light_blue_stained_glass"
SEA = "sea_lantern"
AQUA = "waxed_oxidized_copper"
GRILL = "waxed_oxidized_copper_grate"
RUBBLE = "cracked_stone_bricks"


def disk(radius, inner=0):
    for x in span(radius):
        for z in span(radius):
            if inner ** 2 <= x*x + z*z <= (radius + .45) ** 2:
                yield x, z


def corners(r):
    for i in (-r, r):
        for j in (-r, r):
            yield i, j


def round_top(dx, reach, height):
    return round(height * math.sqrt(max(0, 1 - (dx / reach) ** 2)))


def line(a, b):
    """A face-connected, straight pipe or strut between two integer coordinates."""
    x, y, z = a
    yield a
    n = max(abs(u-v) for u, v in zip(a, b))
    for i in range(1, n+1):
        u, v, w = (round(m + (k-m) * i / n) for m, k in zip(a, b))
        if x != u:
            x = u
            yield x, y, z
        if y != v:
            y = v
            yield x, y, z
        if z != w:
            z = w
            yield x, y, z


class Landmark(Site):
    """Y = 0 is the original deck. An individual NBT covers exactly one ninth of the plan."""
    def __init__(self, name, height, width=31):
        assert width % 2 and 21 <= width <= 37
        self.width = width
        self.paving = set()
        super().__init__(name, 3*width//2, 3*width//2, height)
        self.components = {}

    def key(self, x, y, z):
        return x+self.rx, y+2, z+self.rz

    def at(self, x, y, z):
        state = self.blocks.get(self.key(x, y, z))
        return state["Name"].split(":")[-1] if state else None

    def empty(self):
        return "water" if self.sea else "air"

    def clear(self, x, z, lo, hi):
        self.post(x, z, lo, hi, self.empty())

    def beam(self, a, b, block):
        for pos in line(a, b):
            self.put(*pos, block)

    def pad(self, x, z, block=None, headroom=5, pier=True):
        """A weathered apron with sparse deep piles. Intentionally leave water under bridge spans."""
        if block is None:
            r = noise(x, z)
            if self.sea:
                block = DARK if r < 18 else TUFF if r < 25 else TILE
            else:
                block = BASE if r < 12 else CUT if r < 34 else SALT
        if (x, z) not in self.paving:
            self.paving.add((x, z))
            self.put(x, -1, z, TUFF if self.sea else BASE)
            if pier:
                self.marker(x, -2, z, "pier")
            self.clear(x, z, 1, headroom)
        self.put(x, 0, z, block)

    def plaza(self, cx, cz, rx, rz, cut=0, headroom=5, border=None, pier=True):
        for x in span(rx):
            for z in span(rz):
                edge = min(rx-abs(x), rz-abs(z), rx+rz-abs(x)-abs(z)-cut)
                if edge >= 0:
                    self.pad(cx+x, cz+z, border if edge == 0 else None, headroom, pier)

    def column(self, x, z, y, height, r=1, broken=False):
        """Chamfered stepped base, a fluted shaft, double collar and a wider capital."""
        sea = self.sea
        bottom, stem, edge, band, accent = ((TUFF, RIB, TILE, BRONZE, WAVE) if sea else
                                             (BASE, CUT, STONE, RED, SUN))
        for k in range(height):
            foot = k in (0, 1)
            cap = not broken and k >= height-2
            wide = r + int(foot or cap)
            for i in span(wide):
                for j in span(wide):
                    if abs(i)+abs(j) > wide+r:
                        continue
                    if broken and k > height-4 and noise(x+i, z+j, 11) % 3 > height-k-1:
                        continue
                    out = abs(i)+abs(j) >= r+1
                    material = edge if out or (i == 0 and j == 0) else stem
                    if foot:
                        material = bottom if k == 0 else band
                    elif k == 2 or cap:
                        material = accent if not (i and j) else band
                    elif k == height-3 and not broken:
                        material = band
                    elif k % 8 == 5:
                        material = BRONZE if sea else SALT
                    self.put(x+i, y+k, z+j, material)

    def arch(self, x, z, base, reach, rise, material, trim, along_z=False, depth=1, thickness=2,
             broken=0, pointed=False):
        """Voussoirs step between heights without diagonal gaps. A broken end leaves a standing spring."""
        def curve(offset):
            if pointed:
                d = 1 - abs(offset)/reach
                return round(rise*(.56*d + .44*math.sqrt(max(0, 2*d-d*d))))
            return round_top(offset, reach, rise)
        for d in span(reach):
            if broken and d*(1 if broken > 0 else -1) > abs(broken):
                continue
            y = curve(d)
            length = curve(max(0, abs(d)-1))-y
            for k in span(depth-1):
                for t in range(thickness+length):
                    i, j = (k, d) if along_z else (d, k)
                    a = trim if t == 0 or d == 0 else material
                    self.put(x+i, base+y+t, z+j, a)

    def air(self, x, z, y=0):
        """Clear two open water blocks over the mouth. Bright arrows at the submerged landing."""
        for i in span(1):
            for j in span(1):
                if i or j:
                    self.put(x+i, y, z+j, RIB if i*j else WAVE)
                self.clear(x+i, z+j, y+1, y+3)
        self.put(x, y, z, VENT)
        self.put(x, y-1, z, SEA)

    def guard(self, x, z, y=None, *, kind=None):
        y = y if y is not None else 4 if self.sea else 1
        if not self.sea and self.at(x, y-1, z) in (None, "air", "water"):
            raise ValueError(f"{self.name}: no patrol floor at {x, y, z}")
        for i in span(int(self.sea)):
            for j in span(int(self.sea)):
                self.clear(x+i, z+j, y, y+(1 if self.sea else 2))
        self.marker(x, y, z, kind or ("skimmer" if self.sea else "warden"))

    def chest(self, x, z, kind, y=1):
        if self.at(x, y-1, z) in (None, "air", "water"):
            raise ValueError(f"{self.name} unsupported barrel {x,y,z}")
        self.clear(x, z, y+1, y+1)
        self.marker(x, y, z, kind)

    def pieces(self):
        self.validate()
        markers = Counter(v.kind for v in self.markers.values())
        required = SEA_GUARDS if self.sea else SHORE_GUARDS
        if markers['archive'] != 1 or required.difference(markers) or markers['skimmer' if self.sea else 'warden'] < 2:
            raise ValueError(f"{self.name} missing encounters")
        # Clip to disjoint slices, including the local positions inside block entity records.
        n = self.width
        pieces = {(i, j): ([], {}) for i in range(3) for j in range(3)}
        records = self.markers | self.banners | self.components
        for (x, y, z), state in self.blocks.items():
            i, a = divmod(x, n)
            j, b = divmod(z, n)
            if (i, j) not in pieces:
                raise ValueError(f"{self.name}: outside plan {x-self.rx,y-2,z-self.rz}")
            cells, attachments = pieces[i, j]
            cells.append(((a, y, b), state))
            if record := records.get((x, y, z)):
                attachments[a, y, b] = record
        for (i, j), (cells, attachments) in pieces.items():
            name = f"{self.name}/{i}_{j}"
            if not cells:
                raise ValueError(f"{name}: empty district")
            yield name, encode_structure(name, (n, self.height+3, n), cells, attachments)
