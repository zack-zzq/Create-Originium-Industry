"""A structure uses local X across the entrance, positive Z inland, Y above deck."""
from structure_nbt import DataMarker, WallBanner, encode_structure, palette_entry

MOD = "create_originium_industry"
TILE, RIB, WAVE, VENT = ("aegir_" + key for key in ("pressure_tiles", "rib", "current_inlay", "air_grate"))
SALT, SUN, ROSE, LIGHT = ("iberian_" + key for key in ("salt_bricks", "sunstone", "rose_window", "signal_lamp"))
DARK, TUFF, PRISM = "dark_prismarine", "tuff_bricks", "prismarine_bricks"
BASE, ROOF, OAK = "stone_bricks", "deepslate_tiles", "dark_oak_planks"
BRONZE, GREEN = "waxed_weathered_cut_copper", "waxed_oxidized_cut_copper"
IRON, SHINGLE = "create:industrial_iron_block", "create:waxed_oxidized_copper_shingles"
SEA_GUARDS = frozenset(("skimmer", "pincer", "medusa"))
SHORE_GUARDS = frozenset(("warden", "lantern", "hound"))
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
                           ":ladder", ":lantern", ":lightning_rod", "copper_grate")):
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
                 {"minecraft:water", "minecraft:air", "minecraft:bubble_column", "minecraft:structure_block"}}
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

    def validate(self):
        self.check_support()
        allowed = {"foot", *SEA_GUARDS, "locker"} if self.sea else {
            "foot", "chart", *SHORE_GUARDS, *(f"step_{d}" for d in range(2, 7))
        }
        allowed.update(("archive", "cache", "survey", "pier", "cargo", "hoist_gear"))
        if sum(marker.kind == "archive" for marker in self.markers.values()) != 1:
            raise ValueError(f"{self.name}: expected one pattern archive")
        for (x, y, z), (kind,) in self.markers.items():
            if kind not in allowed:
                raise ValueError(f"Invalid marker {kind} in {self.name}")
            if kind == "foot":
                assert y == 0 and (x, 1, z) in self.blocks
            elif kind in SEA_GUARDS or kind in SHORE_GUARDS:
                r = int(self.sea)
                for dx in span(r):
                    for dz in span(r):
                        for dy in range(2 if self.sea else 3):
                            if not (dx or dz or dy):
                                continue
                            cell = self.blocks.get((x + dx, y + dy, z + dz), {})
                            if cell.get("Name") != ("minecraft:water" if self.sea else "minecraft:air"):
                                raise ValueError(f"{self.name}: obstructed {kind} at {x, y, z}: {cell}")

    def raw(self):
        self.validate()
        size = self.rx * 2 + 1, self.height + 3, self.rz * 2 + 1
        return encode_structure(self.name, size, list(self.blocks.items()), self.markers | self.banners)
