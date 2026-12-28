#!/usr/bin/env python3
"""Four original, reproducible 1.21.1 templates. x = right, z = inland, y = above deck."""
from __future__ import annotations

import argparse
import gzip
import math
from pathlib import Path

from structure_nbt import DataMarker, WallBanner, encode_structure, palette_entry

MOD = "create_originium_industry"
ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/data" / MOD / "structure/coast"
TILE, RIB, WAVE, VENT = ("aegir_" + key for key in ("pressure_tiles", "rib", "current_inlay", "air_grate"))
SALT, SUN, ROSE, LIGHT = ("iberian_" + key for key in ("salt_bricks", "sunstone", "rose_window", "signal_lamp"))
DARK, TUFF, PRISM = "dark_prismarine", "tuff_bricks", "prismarine_bricks"
BASE, ROOF, OAK = "stone_bricks", "deepslate_tiles", "dark_oak_planks"
BRONZE, GREEN = "waxed_weathered_cut_copper", "waxed_oxidized_cut_copper"
IRON, SHINGLE = "create:industrial_iron_block", "create:waxed_oxidized_copper_shingles"
FACES = ("north", "east", "south", "west")


def noise(x, z, y=0):
    """Stable variation, independent of build order."""
    n = (x * 3241619 ^ z * 92837111 ^ y * 69069 ^ 12721) & 0xffffffff
    return ((n ^ n >> 15) * 0x45d9f3b >> 10) % 100


def span(radius):
    return range(-radius, radius + 1)


def ring(x, z, radius):
    return (radius - .55) ** 2 < x * x + z * z <= (radius + .55) ** 2


class Site:
    # All deck tops are at y=0. Data markers sit above the supports they need.
    def __init__(self, name, rx, rz, height):
        self.name, self.rx, self.rz, self.height = name, rx, rz, height
        self.sea = name.startswith("aegir_")
        self.blocks = {}
        self.markers = {}
        self.banners = {}

    def put(self, x, y, z, block, **props):
        pos = x + self.rx, y + 2, z + self.rz
        if pos in self.markers or pos in self.banners:
            raise ValueError(f"{self.name}: overwriting block entity at {pos}")
        if block.startswith(("aegir_", "iberian_")):
            block = MOD + ":" + block
        if ":" not in block:
            block = "minecraft:" + block
        if block.endswith(("_stairs", "_slab", "_wall", "_fence", "_trapdoor", ":chain", ":iron_bars",
                           ":ladder", ":lantern", ":lightning_rod", ":copper_grate")):
            props.setdefault("waterlogged", str(self.sea).lower())
        if block.endswith("_stairs"):
            props.setdefault("shape", "straight")
            props.setdefault("half", "bottom")
        if block.endswith("_slab"):
            props.setdefault("type", "bottom")
        self.blocks[pos] = palette_entry(block, props)

    def box(self, x0, x1, y0, y1, z0, z1, block, **props):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                for y in range(y0, y1 + 1):
                    self.put(x, y, z, block, **props)

    def post(self, x, z, y0, y1, block, **props):
        self.box(x, x, y0, y1, z, z, block, **props)

    def base(self, x, z, block, clear, bottom=None):
        # The lowest course is a foundation marker. Extend it down to natural ground at placement.
        self.put(x, -1, z, bottom or (TUFF if self.sea else BASE))
        self.put(x, 0, z, block)
        self.marker(x, -2, z, "foot")
        self.post(x, z, 1, clear, "water" if self.sea else "air")

    def marker(self, x, y, z, kind):
        self.put(x, y, z, "structure_block", mode="data")
        self.markers[x + self.rx, y + 2, z + self.rz] = DataMarker(kind)

    def stair(self, x, y, z, facing, style="sandstone", half="bottom"):
        self.put(x, y, z, style + "_stairs", facing=facing, half=half)

    def lamp(self, x, y, z, on=True):
        self.put(x, y, z, LIGHT, powered="false", lit=str(on).lower())

    def beacon(self, x, y, z):
        self.lamp(x, y, z)
        self.put(x, y, z - 1, "stone_button", facing="north", face="wall", powered="false")

    def bell(self, x, y, z):
        self.put(x, y, z, "bell", attachment="floor", facing="north", powered="false")

    def pennant(self, x, y, z, pattern, dye):
        self.put(x, y, z, "red_wall_banner", facing="north")
        self.banners[x + self.rx, y + 2, z + self.rz] = WallBanner(MOD + ":" + pattern, dye)

    def check_support(self):
        # A surviving section of vault must connect to a pier by faces. Diagonal contact alone
        # reads as suspended rubble. Count the support course below the visible deck as ground.
        solid = {p for p, block in self.blocks.items() if block["Name"] not in
                 {"minecraft:water", "minecraft:air", "minecraft:structure_block"}}
        todo = [p for p in solid if p[1] == 1]
        solid.difference_update(todo)
        while todo:
            x, y, z = todo.pop()
            for q in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z),
                      (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)):
                if q in solid:
                    todo.append(q)
                    solid.remove(q)
        if solid:
            x, y, z = min(solid)
            raise ValueError(f"{self.name}: unsupported masonry at {x-self.rx, y-2, z-self.rz}")

    def raw(self):
        self.check_support()
        size = self.rx * 2 + 1, self.height + 3, self.rz * 2 + 1
        allowed = {"foot", "skimmer", "locker"} if self.sea else {
            "foot", "chart", "warden", *(f"step_{d}" for d in range(2, 7))
        }
        allowed.add("archive")
        if sum(marker.kind == "archive" for marker in self.markers.values()) != 1:
            raise ValueError(f"{self.name}: expected one pattern archive")
        for (x, y, z), (kind,) in self.markers.items():
            if kind not in allowed:
                raise ValueError(f"Invalid marker {kind} in {self.name}")
            if kind == "foot":
                assert y == 0 and (x, 1, z) in self.blocks
            elif kind in ("warden", "skimmer"):
                r = int(self.sea)
                for dx in span(r):
                    for dz in span(r):
                        for dy in range(2 if self.sea else 3):
                            if not (dx or dz or dy):
                                continue
                            cell = self.blocks.get((x + dx, y + dy, z + dz), {})
                            if cell.get("Name") != ("minecraft:water" if self.sea else "minecraft:air"):
                                raise ValueError(f"{self.name}: obstructed {kind} at {x, y, z}: {cell}")
        return encode_structure(self.name, size, list(self.blocks.items()), self.markers | self.banners)


def tide_court():
    """A drowned tide computer. Its four broken meridian arches surround a clear diving well."""
    s = Site("aegir_tide_court", 12, 12, 13)
    for x in span(12):
        for z in span(12):
            d = math.hypot(x, z)
            cut = x > 3 and z < -3 and d > 7.3
            outer = 10 - .95 * (noise(x, z) < 23)
            if d > outer or cut:
                if d < 12.1 and noise(x, z) < (17 if cut else 9):
                    s.base(x, z, TUFF, 2)
                    if noise(x, z, 1) < 42:
                        s.put(x, 1, z, "tuff_brick_slab")
                continue
            b = TILE if noise(x, z) >= 19 else DARK
            if ring(x, z, 8) or ring(x, z, 4):
                b = PRISM if noise(x, z) < 75 else GREEN
            if (abs(x) == 1 or abs(z) == 1) and 3 < d <= 8:
                b = RIB if int(d) % 3 == 1 else DARK
            if ring(x, z, 6) and (abs(x) == 2 or abs(z) == 2):
                b = WAVE
            if d < 2.6:
                b = GREEN if abs(x) + abs(z) in (1, 3) else BRONZE
            s.base(x, z, b, 11 if d < 6 else 6)
            if d >= 8.6 and noise(x, z, 2) < 50:
                s.put(x, 1, z, "tuff_brick_slab" if noise(x, z, 3) < 55 else DARK)
    # A ridged tide dial wraps a luminous central drain. Never fill the vertical exit.
    for i in range(4):
        def turn(a, b):
            for _ in range(i):
                a, b = -b, a
            return a, b
        for u in range(4):
            x, z = turn(u - 1, -3)
            s.put(x, 1, z, "dark_prismarine_slab" if u in (0, 3) else "prismarine_brick_slab")
        x, z = turn(-2, -2)
        s.put(x, 1, z, WAVE)
        s.put(x, 2, z, "waxed_weathered_cut_copper_slab")
        # Legs cantilever into the solstice ring. Two are sheared off above the guide rail.
        for side in (-1, 1):
            x, z = turn(3 * side, -7)
            broken = (i, side) in ((0, 1), (1, -1), (3, 1))
            if (i, side) in ((0, 1), (1, -1)):
                continue
            for a in (-1, 0, 1):
                u, v = turn(3 * side + a, -7)
                s.put(u, 1, v, TUFF if a else BRONZE)
                s.put(u, 2, v, "tuff_brick_slab" if a else RIB)
            s.post(x, z, 2, 3 if broken else 6, RIB)
            s.put(x, 4, z, WAVE)
            bx, bz = turn(side * 3, -8)
            s.post(bx, bz, 1, 2 if broken else 4, DARK)
            s.put(bx, 3 if broken else 5, bz, "dark_prismarine_slab")
            if broken:
                continue
            for u, v, h, block in [(3, -7, 7, GREEN), (2, -7, 7, RIB), (2, -7, 8, BRONZE),
                                   (3, -6, 7, DARK), (3, -6, 8, DARK), (3, -5, 8, TILE),
                                   (3, -5, 9, GREEN), (3, -4, 9, RIB), (3, -4, 10, RIB)]:
                a, b = turn(side * u, v)
                s.put(a, h, b, block)
            a, b = turn(side * 2, -7)
            s.stair(a, 6, b, FACES[(i + side) % 4], "dark_prismarine", "top")
        if i == 2:
            for u in span(1):
                a, b = turn(u, -7)
                s.put(a, 8, b, WAVE)
                s.put(a, 9, b, "waxed_weathered_cut_copper_slab")
                s.put(a, 7, b, DARK if u else "sea_lantern")
            a, b = turn(0, -7)
            s.post(a, b, 5, 6, "chain", axis="y")
            s.put(a, 4, b, "sea_lantern")
        # A surviving segment of the outer gallery between two adjoining ribs.
        if i in (1, 2):
            for a, b in ((4, -7), (5, -7), (5, -6), (6, -6), (6, -5), (7, -5), (7, -4)):
                u, v = turn(a, b)
                s.post(u, v, 1, 2, DARK)
                s.put(u, 3, v, WAVE)
                s.put(u, 4, v, "waxed_oxidized_cut_copper_slab")
                if a + b == 0:
                    s.post(u, v, 4, 7, RIB)
                    s.put(u, 8, v, "prismarine_brick_slab")
    for x in span(5):
        for z in span(5):
            if not ring(x, z, 4) or (x > 0 and z < 1):
                continue
            s.put(x, 10, z, WAVE if max(abs(x), abs(z)) == 4 else RIB)
            s.put(x, 11, z, "waxed_oxidized_cut_copper_slab")
            if not (x and z):
                s.put(x, 11, z, BRONZE)
                s.put(x, 12, z, "sea_lantern")
                s.put(x, 13, z, "dark_prismarine_slab")
    # Outlying pieces of broken lintel and a tucked-away service locker.
    for x, z, b in [(5, -5, RIB), (6, -4, RIB), (5, -4, WAVE), (5, -3, GREEN),
                    (-6, 3, RIB), (-6, 4, RIB), (-5, 4, GREEN), (-4, 5, PRISM)]:
        s.put(x, 1, z, b)
    for x, z in [(-3, -7), (-7, -3), (3, 7), (-3, 7), (7, 3)]:
        s.put(x, 5, z, "create:copper_casing")
        s.put(x, 1, z, IRON)
    for x, z in [(0, 0), (-5, -2), (4, 4)]:
        s.put(x, 0, z, VENT)
        s.post(x, z, 1, 3, "water")
    s.marker(-5, 1, 5, "archive")
    s.marker(4, 2, -4, "locker")
    s.put(4, 1, -4, DARK)
    s.marker(0, 3, -4, "skimmer")
    s.marker(-2, 4, 4, "skimmer")
    return s


def aqueduct():
    """A breached, partially buried pressure conduit and its off-centre impeller."""
    s = Site("aegir_broken_aqueduct", 9, 14, 12)
    for z in span(14):
        for x in span(9):
            erosion = z in (-2, -1, 0) and x > -2
            if abs(z) > 12 or abs(x) > (6 if 7 >= z >= -8 else 5) or erosion:
                if noise(x, z) < 14 and abs(x) <= 8:
                    s.base(x, z, TUFF, 2)
                    s.put(x, 1, z, "tuff_brick_slab" if noise(x, z, 1) < 25 else "water")
                continue
            b = (BRONZE if z % 3 else GREEN) if abs(x) == 3 else TILE
            if abs(x) > 3:
                b = TUFF if noise(x, z) < 27 else DARK
            if not x:
                b = WAVE if z % 4 == 1 else PRISM
            s.base(x, z, b, 9 if abs(x) < 5 else 4)
    # Three surviving sleeves, one cut end. The access slot along the flanks is swimmable.
    for z in (*range(-11, -4), *range(2, 12)):
        for side in (-1, 1):
            x = 4 * side
            s.post(x, z, 1, 2, TILE if z % 3 else RIB)
            s.put(x, 3, z, "dark_prismarine_slab")
            s.put(3 * side, 1, z, DARK)
            s.put(2 * side, 1, z, "dark_prismarine_slab")
            if z >= 6 or (z < -7 and side == -1):
                s.put(3 * side, 7, z, TILE)
                s.put(2 * side, 8, z, DARK)
                s.put(side, 8, z, PRISM)
        if z >= 6:
            s.put(0, 8, z, BRONZE if z % 3 else GREEN)
    for z in (-11, -6, 2, 6, 11):
        for x in span(5):
            for dy in span(4):
                if not ring(x, dy, 4) or (z == 2 and dy > 0 and x >= -1):
                    continue
                b = WAVE if abs(x) == 4 and abs(dy) == 1 else RIB
                if abs(x) == abs(dy):
                    b = BRONZE
                s.put(x, dy + 4, z, b)
                if z != 2:
                    s.put(x, dy + 4, z + (1 if z < 6 else -1), DARK)
        for side in (-1, 1):
            x = side * 5
            s.post(x, z, 1, 4, TUFF)
            s.put(x, 5, z, GREEN)
            s.stair(x, 6, z, "west" if side > 0 else "east", "dark_prismarine")
            s.put(x, 3, z, WAVE)
        if z != 2:
            s.put(0, 8, z, "sea_lantern")
            s.put(0, 9, z, "waxed_oxidized_cut_copper_slab")
    # A second inspection platform with a four-blade radial wheel and missing upper crank.
    for x in range(-8, -4):
        for z in range(-3, 4):
            if (x + 9, 2, z + 14) not in s.blocks:
                s.base(x, z, TILE, 8)
            s.put(x, 1, z, "prismarine_brick_slab" if x == -8 else GREEN)
    for z in range(-4, 5):
        for dy in range(-4, 5):
            if ring(z, dy, 4) and not (z < -1 and dy >= 2):
                s.put(-6, 5 + dy, z, RIB if z % 3 else DARK)
    for i in range(4):
        for a, b in [(0, 1), (1, 2), (1, 1), (2, 2)]:
            u, v = a, b
            for _ in range(i):
                u, v = -v, u
            s.put(-6, 5 + v, u, GREEN if b == 1 else BRONZE)
    for x in range(-8, -4):
        s.put(x, 5, 0, WAVE if x in (-8, -5) else RIB)
    for z in (-3, 3):
        s.post(-7, z, 2, 4, DARK)
        s.put(-7, 5, z, BRONZE)
    for z in range(-10, -6):
        s.put(-6, 1, z, "prismarine_brick_slab")
    for x, z, height in [(4, -3, 2), (5, -4, 3), (4, 0, 1), (6, 1, 1)]:
        if (x + 9, 2, z + 14) not in s.blocks:
            s.base(x, z, TUFF, 2)
        s.post(x, z, 1, height, RIB)
        s.put(x, height + 1, z, "waxed_weathered_cut_copper_slab")
    for z in (-8, 8):
        s.put(0, 0, z, VENT)
        for x in (-4, 4):
            s.put(x, 2, z, "create:copper_casing")
    for z in (-11, -6, 2, 6, 11):
        for x in (-5, 5):
            s.put(x, 2, z, IRON)
    for z in (-11, -6, 6, 11):
        for x in (-1, 1):
            s.put(x, 9, z, SHINGLE)
    s.marker(-7, 2, 1, "archive")
    s.marker(2, 2, 10, "locker")
    s.put(2, 1, 10, TILE)
    s.marker(0, 3, 4, "skimmer")
    s.marker(0, 3, -8, "skimmer")
    return s


def yard(s, rx, rz, inside, keep):
    """A paving apron, salt-stained at its edges, with a low stair down to the foreshore."""
    for x in span(s.rx):
        for z in span(s.rz):
            apron = abs(x) <= rx and abs(z) <= rz and abs(x) + abs(z) <= rx + rz - 3
            if abs(x) <= 2 and z < -rz:
                continue
            if inside(x, z):
                s.base(x, z, OAK if s.name.endswith("beacon") else SALT, keep)
            elif apron and (noise(x, z) >= 15 or abs(x) < 3 or abs(z) < 3):
                s.base(x, z, "smooth_sandstone" if noise(x, z) < 45 else SALT, 5)
            elif abs(z) < rz + 2 and abs(x) < s.rx and noise(x, z) < 27:
                s.base(x, z, "mossy_stone_bricks" if noise(x, z, 9) < 65 else BASE, 2)
                if noise(x, z, 1) < 33:
                    s.put(x, 1, z, "sandstone_slab")
    for x in span(2):
        z = -rz - 1
        s.base(x, z, SALT, 4)
        s.stair(x, 0, z, "south")
        s.base(x, z - 1, "air", 3)
        s.stair(x, -1, z - 1, "south", "stone_brick")
        # The last five steps are conditional. Each is clipped to its own chunk and stops
        # at ground or the first submerged stair. Never write across a chunk boundary.
        for depth in range(2, 7):
            s.marker(x, -2, z - depth, "step_" + str(depth))


def doorway(s, z):
    for side in (-1, 1):
        x = side * 2
        s.post(x, z, 1, 4, "cut_sandstone")
        s.put(x, 1, z, BASE)
        s.put(x, 4, z, SUN)
        s.stair(side, 4, z, "east" if side > 0 else "west", "smooth_sandstone", "top")
        s.put(side, 5, z, SALT)
        s.post(side, z, 1, 3, "air")
        s.post(x, z - 1, 1, 3, "chiseled_sandstone")
        s.put(x, 4, z - 1, "sandstone_slab")
        s.stair(side, 5, z - 1, "west" if side > 0 else "east", "red_sandstone")
    s.post(0, z, 1, 4, "air")
    s.put(0, 5, z, SUN)
    s.put(0, 5, z - 1, "chiseled_red_sandstone")
    s.put(0, 6, z - 1, "red_sandstone_slab")


def beacon():
    """The last watch. A counterclockwise walk around a mast leads to the storm lantern."""
    s = Site("iberian_ruined_beacon", 10, 15, 23)
    yard(s, 8, 8, lambda x, z: max(abs(x), abs(z)) <= 5, 19)
    for x in span(4):
        for z in span(4):
            a, b = sorted((abs(x), abs(z)))
            if a + b > 6 or (b != 4 and a != 3):
                continue
            # Shattered west side, with the inner steps still intact.
            for y in range(1, 13):
                if x <= -3 and z > -2 and 5 + (z % 3) <= y <= 10 - int(z < 1):
                    continue
                block = SALT if noise(x, z, y) > 21 else "smooth_sandstone"
                if y <= 2:
                    block = BASE if noise(x, z, y) > 26 else "cracked_stone_bricks"
                if y in (6, 10):
                    block = "red_terracotta"
                if a == 3:
                    block = "cut_sandstone" if y % 4 else SUN
                if a == 0 and y in (3, 4, 8, 9, 11) and (z >= 0 or y >= 8):
                    block = ROSE if (x + z + y) % 5 else "air"
                s.put(x, y, z, block)
            if a == 0 and x != -4:
                s.put(x, 7, z, SUN)
    # Blind corner piers and the corbelled edge of the upper landing.
    for x in span(5):
        for z in span(5):
            a, b = sorted((abs(x), abs(z)))
            if a + b > 7:
                continue
            if b == 5 or a + b == 7:
                if x < -2 and z >= 0:
                    continue
                s.put(x, 13, z, "deepslate_tile_slab", type="top")
                if (x + z) % 3 == 0:
                    s.put(x, 12, z, BRONZE)
                    if b == 5:
                        facing = ("east" if x < 0 else "west") if abs(x) == 5 else ("south" if z < 0 else "north")
                        s.stair(x, 11, z, facing, "stone_brick", "top")
            else:
                s.put(x, 13, z, OAK if b <= 2 else "polished_deepslate")
                if b == 4 or a == 3:
                    if x < -1 and z > 0:
                        continue
                    s.put(x, 14, z, "dark_oak_fence")
                    if not a:
                        s.put(x, 14, z, "deepslate_tile_wall")
    s.post(0, 0, 1, 15, "stripped_dark_oak_log", axis="y")
    for y in (2, 6, 10):
        s.lamp(0, y, 0)
    # Three steps per side, with a full flat block for each 90-degree turn.
    path = [(-2, -1, "north"), (-2, -2, None)]
    for i in range(4):
        for t in (-1, 0, 1, 2):
            x, z = t, -2
            for _ in range(i):
                x, z = -z, x
            path.append((x, z, None if t == 2 else FACES[(i + 1) % 4]))
    y = 0
    for x, z, facing in path:
        y += int(facing is not None)
        for j in range(y + 1, y + 4):
            s.put(x, j, z, "air")
        if facing:
            s.stair(x, y, z, facing, "dark_oak")
            if y > 1:
                s.put(x, y - 1, z, "dark_oak_slab", type="top")
        else:
            s.put(x, y, z, OAK)
    assert y == 13
    doorway(s, -4)
    # Copper canopy and an open lantern gallery. Weather took out the south-east eave.
    for x in span(3):
        for z in span(3):
            a, b = sorted((abs(x), abs(z)))
            if a + b > 5 or x > 0 and z > 1 and a + b >= 4:
                continue
            if b == 3:
                s.put(x, 18, z, "deepslate_tile_slab", type="top")
            if b <= 2:
                s.put(x, 18, z, "polished_deepslate")
            if b == 2:
                facing = ("west" if x > 0 else "east") if abs(x) == 2 else ("north" if z > 0 else "south")
                s.stair(x, 19, z, facing, "waxed_oxidized_cut_copper")
            if b <= 1:
                s.put(x, 19, z, SHINGLE)
                s.put(x, 20, z, "waxed_weathered_cut_copper_slab")
    # The paired lenses face all four quadrants. Slim corner posts keep the light visible.
    for x in (-2, 2):
        for z in (-2, 2):
            if (x, z) == (-2, -2):
                continue
            s.put(x, 14, z, IRON)
            s.post(x, z, 15, 16, "dark_oak_fence")
            s.put(x, 17, z, SUN)
    for x, z in [(0, 0), (1, 0), (0, 1), (-1, 0), (0, -1)]:
        s.put(x, 14, z, "chiseled_red_sandstone" if x or z else SUN)
        s.put(x, 17, z, IRON)
        if not (x or z):
            s.post(x, z, 15, 16, "sea_lantern")
        else:
            s.lamp(x, 15, z)
            s.lamp(x, 16, z)
    s.put(0, 15, -2, "stone_button", facing="north", face="wall", powered="false")
    # The mast is visible through a jagged breach. Thin floor lips expose the stairs in section.
    for y, z in ((4, -1), (4, 0), (5, 2), (9, 2), (10, 2), (10, -1), (11, 0)):
        s.put(-4, y, z, "air")
    for z, y in ((-1, 3), (0, 3), (1, 5), (2, 4)):
        s.put(-4, y, z, "stone_brick_slab")
    s.post(-4, 2, 6, 7, "air")
    s.put(-4, 12, 0, "dark_oak_log", axis="z")
    s.post(-4, 0, 10, 11, "chain", axis="y")
    s.put(-4, 9, 0, "lantern", hanging="true")
    s.put(0, 20, 0, BRONZE)
    s.post(0, 0, 21, 22, "dark_oak_fence")
    s.put(0, 23, 0, "lightning_rod", facing="up", powered="false")
    s.put(1, 22, 0, "red_wool")
    s.put(2, 22, 0, "red_wool")
    s.put(2, 21, 0, "red_wool")
    s.put(3, 21, 0, "red_wool")
    # The keeper's lean-to, partly stripped down to its rafters.
    for z in range(-2, 4):
        for x in range(5, 9):
            if (x + s.rx, 2, z + s.rz) not in s.blocks:
                s.base(x, z, SALT, 6)
            s.put(x, 0, z, "spruce_planks")
            if x == 8 and z in (-2, 3):
                s.post(x, z, 1, 4, "stripped_spruce_log", axis="y")
            if z == 3:
                s.post(x, z, 1, 3, SALT if x % 2 else "smooth_sandstone")
            if z in (-2, 3):
                s.put(x, 4, z, "dark_oak_log", axis="x")
            if not (z < 1 and x >= 7):
                s.stair(x, 5 + (7 - x) // 2, z, "west", "deepslate_tile")
    s.put(6, 1, 2, "cartography_table")
    s.put(8, 1, -3, SUN)
    s.bell(8, 2, -3)
    s.put(-4, 1, -5, SALT)
    s.beacon(-4, 2, -5)
    for side in (-2, 2):
        s.pennant(side, 8, -5, "iberian_last_light", "yellow")
    s.marker(7, 1, 2, "archive")
    s.marker(2, 14, -1, "chart")
    s.marker(0, 1, -6, "warden")
    return s


def chapel():
    """A ruined nave with a rose, a bell court and a single surviving half-vault."""
    s = Site("iberian_ebb_chapel", 11, 17, 15)
    yard(s, 9, 10, lambda x, z: abs(x) <= 7 and -9 <= z <= 10, 15)
    for z in range(-8, 10):
        for x in span(5):
            if abs(x) == 1:
                s.put(x, 0, z, "cut_red_sandstone")
            elif x == 0:
                s.put(x, 0, z, SUN if z % 4 == 1 else "smooth_sandstone")
            elif (x + z) % 3 == 0:
                s.put(x, 0, z, "calcite")
    # East aisle open to the weather. Pier stumps and a broken brace trace the lost wall.
    for side in (-1, 1):
        for z in range(-7, 8):
            pier = z % 4 == 0
            ruined = side == 1 and -6 <= z <= 4
            height = 7 if not ruined else 1 + int(pier) + int(z >= 2)
            x = side * 6
            for y in range(1, height + 1):
                b = SALT if noise(x, z, y) > 20 else "smooth_sandstone"
                if y == 1:
                    b = "mossy_stone_bricks" if noise(x, z) < 35 else BASE
                if z % 4 == 2 and 3 <= y <= 6:
                    b = ROSE if (z + y) % 5 else "air"
                if y == 6 and pier:
                    b = SUN
                s.put(x, y, z, b)
            if pier:
                s.post(side * 7, z, 1, height - 1, "cut_sandstone")
                s.post(side * 8, z, 1, min(3, height), BASE)
                s.stair(side * 7, height, z, "west" if side > 0 else "east", "sandstone")
                s.stair(side * 8, min(3, height) + 1, z, "west" if side > 0 else "east", "stone_brick")
                if not ruined:
                    s.post(side * 5, z, 1, 6, "quartz_pillar", axis="y")
                    s.put(side * 5, 7, z, SUN)
                    for dx in (4, 3, 2, 1):
                        s.stair(side * dx, 11 - dx, z, "east" if side > 0 else "west", "smooth_sandstone", "top")
                        s.put(side * dx, 12 - dx, z, SALT)
                    if side < 0:
                        s.put(0, 12, z, SUN)
                        s.post(0, z, 9, 11, "chain", axis="y")
                        s.lamp(0, 8, z, z != 0)
            if ruined:
                continue
            # The roof covers only parts of the aisle. Stair treads point up to the ridge.
            for dx in range(8):
                if side < 0 and -5 <= z <= 2 and dx < 4 and not pier:
                    continue
                if side > 0 and z < 6 and dx <= (5 if z == -7 else 3):
                    continue
                y = 14 - dx
                if dx:
                    s.stair(side * dx, y, z, "west" if side > 0 else "east",
                            "deepslate_tile" if dx in (1, 7) or pier else "red_sandstone")
                    if pier and dx <= 5:
                        s.put(side * dx, y - 1, z, "dark_oak_log", axis="x")
                else:
                    s.put(0, y, z, "deepslate_tile_slab")
                    s.put(0, y - 1, z, ROOF)
    # The seaward gable is split on one side. The sanctuary wall still holds a large rose.
    for z in (-8, 8):
        for x in span(6):
            h = 13 - abs(x)
            for y in range(1, h + 1):
                if z < 0 and x >= 2 and y > 5 + noise(x, z, y) // 38:
                    continue
                block = SALT if noise(x, y, z) > 22 else "smooth_sandstone"
                if y == 1:
                    block = BASE
                if abs(x) in (3, 5) and y < 8:
                    block = "cut_sandstone"
                if abs(x) == 4 and 3 <= y <= 6:
                    block = ROSE
                if y == h:
                    block = "chiseled_red_sandstone"
                s.put(x, y, z, block)
            if z > 0 or x <= 1:
                if x:
                    s.stair(x, h + 1, z, "west" if x > 0 else "east", "deepslate_tile")
                else:
                    s.put(0, 14, z, ROOF)
            if abs(x) in (3, 6):
                out = 9 if z > 0 else -9
                s.post(x, out, 1, 6, "cut_sandstone")
                s.post(x, out, 1, 2, BASE)
                s.put(x, 6, out, SUN)
                s.put(x, 7, out, "deepslate_tile_slab")
    doorway(s, -8)
    for x in span(4):
        for y in span(4):
            r = math.hypot(x, y)
            if r > 4.11:
                continue
            b = "red_stained_glass"
            if r > 3.3:
                b = "chiseled_sandstone" if abs(x) != abs(y) else SUN
            elif x * y == 0:
                b = "yellow_stained_glass"
            elif abs(x) == abs(y):
                b = ROSE
            elif r < 3:
                b = "orange_stained_glass"
            s.put(x, y + 7, 8, b)
    s.lamp(0, 7, 8)
    s.lamp(0, 8, -8)
    for x, y in ((1, 8), (0, 7), (-1, 8), (0, 9)):
        s.put(x, y, -8, ROSE)
    # The choir, its collapsed lectern, and the few remaining seats.
    for x in span(3):
        for z in (5, 6, 7):
            if z == 5:
                s.stair(x, 1, z, "south", "smooth_sandstone")
            else:
                s.put(x, 1, z, SUN if x == 0 else "smooth_sandstone")
    for x in (-3, 3):
        s.put(x, 2, 6, "chiseled_sandstone")
        s.beacon(x, 3, 6)
    s.put(0, 2, 6, "lectern", facing="north", powered="false", has_book="false")
    for z in (-5, -2, 1, 4):
        for x in (-4, -3, -2, 2, 3, 4):
            if (x > 2 and z in (-2, 1)) or (x == -2 and z == -5):
                continue
            s.stair(x, 1, z, "north", "dark_oak")
    # Finish the seaward path across the paving gap. The bell swings along the approach axis.
    s.base(-7, -10, "cracked_stone_bricks", 3)
    # Low detached belfry built around a floor-mounted, reachable vanilla bell.
    for x in (-9, -7):
        s.post(x, -8, 1, 4, SALT)
        s.put(x, 1, -8, BASE)
        s.put(x, 4, -8, SUN)
        s.stair(x, 5, -8, "east" if x < -8 else "west", "deepslate_tile")
    s.put(-8, 1, -8, SALT)
    s.bell(-8, 2, -8)
    s.put(-8, 4, -8, "dark_oak_log", axis="x")
    s.put(-8, 5, -8, ROOF)
    s.put(-8, 6, -8, "lightning_rod", facing="up", powered="false")
    # Fallen roof, a reading alcove and a second exit through the front of the aisle.
    for x, z in [(5, -2), (4, -2), (5, -1), (4, 0), (6, -3), (6, -4), (7, 1)]:
        s.put(x, 1, z, "red_sandstone_slab" if noise(x, z) > 55 else "deepslate_tile_slab")
    s.post(6, -2, 1, 3, "air")
    s.post(6, -1, 1, 3, "air")
    s.put(-5, 1, 7, "bookshelf")
    s.put(-5, 2, 7, "bookshelf")
    s.marker(-4, 1, 7, "chart")
    for side in (-3, 3):
        s.pennant(side, 5, -10, "iberian_salt_rose", "white")
    s.marker(4, 1, -7, "archive")
    s.marker(0, 1, 2, "warden")
    return s


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="compare the decoded NBT without rewriting")
    args = parser.parse_args()
    for build in (tide_court, aqueduct, beacon, chapel):
        site = build()
        raw = site.raw()
        path = ROOT / (site.name + ".nbt")
        if args.check:
            if not path.is_file() or gzip.decompress(path.read_bytes()) != raw:
                raise SystemExit(f"Out of date: {path}. Run python3 scripts/gen_coastal_ruins.py")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            with path.open("wb") as stream, gzip.GzipFile(filename="", fileobj=stream, mode="wb", mtime=0) as f:
                f.write(raw)
        print(f"{site.name}: {len(site.blocks)} cells, {len(site.markers)} markers")


if __name__ == "__main__":
    main()
