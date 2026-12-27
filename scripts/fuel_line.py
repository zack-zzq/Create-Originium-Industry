"""Survival schematic for the complete Originium line, from cultivation to shaft."""
from __future__ import annotations

from structure_nbt import ArmRoute, DisplayLink, Pos, RecipeFilter, coi, create, encode_structure, palette_entry


def fuel_line() -> bytes:
    line = FuelLine()
    line.farm()
    line.refinery()
    line.reactor()
    line.catalyst()
    line.pipes()
    line.drive()
    line.intakes()
    line.console()
    line.frame()
    return encode_structure("originium_fuel_line", (21, 14, 16), list(line.parts.items()), line.settings)


def at(x: int, y: int, z: int) -> Pos:
    """Local coordinates use the bearing axis as X/Z zero and the floor as Y zero."""
    return x + 4, y, z + 10


BARREL = palette_entry("minecraft:barrel", {"facing": "up", "open": "false"})
COOLER = coi("cooling_chamber", cooling="idle")
BURNER = create("blaze_burner", blaze="smouldering", facing="south")


class FuelLine:
    def __init__(self):
        self.parts = {}
        self.settings = {}

    def put(self, x, y, z, state):
        p = at(x, y, z)
        if p in self.parts:
            raise ValueError(f"occupied {(x, y, z)} {self.parts[p]} {state}")
        self.parts[p] = state

    def hopper(self, x, y, z, facing, stock=False):
        self.put(x, y, z, palette_entry("minecraft:hopper", {"facing": facing, "enabled": "true"}))
        if stock:
            self.put(x, y + 1, z, BARREL)

    def gear(self, x, y, z):
        self.put(x, y, z, create("cogwheel", axis="y"))

    # Every load takes motion from the common gear train at Y=13.
    def column(self, x, y, z):
        for h in range(y + 1, 13):
            self.put(x, h, z, create("shaft", axis="y"))
        self.gear(x, 13, z)

    def feeder(self, x, y, z, side=1):
        facing = "north" if side == 1 else "south"
        self.put(x, y, z, create("deployer", facing=facing, axis_along_first="false"))
        self.hopper(x, y, z + side, facing, True)
        self.column(x, y, z)

    def tank(self, x, y, z, lower=True, upper=True):
        self.put(x, y, z, create("fluid_tank", bottom=str(lower).lower(), top=str(upper).lower()))

    def farm(self):
        """16 beds, two 3x3 tanks and a double-sided rotor with a mobile barrel."""
        for side in (-1, 1):
            for x in range(1, 4):
                for z in range(-1, 2):
                    self.tank(side * x, 8, z)
                    if x != 1 or z:
                        self.put(side * x, 9, z, coi("crystal_bed"))
        self.put(0, 9, 0, create("mechanical_bearing", facing="up"))
        for x in range(4):
            self.put(x, 10, 0, create("linear_chassis", axis="y", sticky_top=str(x in (0, 3)).lower()))
            self.put(x, 10, -1, create("mechanical_harvester", facing="north"))
            self.put(x, 10, 1, create("mechanical_harvester", facing="south"))
        self.put(0, 11, 0, BARREL)
        self.put(3, 11, 0, create("portable_storage_interface", facing="east"))
        self.put(5, 11, 0, create("portable_storage_interface", facing="west"))
        self.hopper(5, 10, 0, "east")

    def refinery(self):
        """Each Basin pours into the next one a block lower."""
        products = ("originium_shard", "originium", "molten_originium_bucket",
                    "filtered_molten_originium_bucket", "cultured_originium_bucket", "purest_originium")
        for i, product in enumerate(products):
            x, y = 6 + i, 10 - i
            self.put(x, y, 0, create("basin", facing="east"))
            self.settings[at(x, y, 0)] = RecipeFilter("create_originium_industry:" + product)
            self.put(x, y + 2, 0, create("mechanical_mixer"))
            self.gear(x, y + 2, -1)
            self.column(x, y + 2, -1)
            if i == 3:
                # The Deployer places the first mesh and every replacement.
                self.feeder(x, y, 3)
                self.put(x, y - 1, 1, BARREL)
            elif i == 5:
                self.put(x, y - 1, 0, COOLER)
                self.hopper(x, y - 1, 1, "north", True)
            else:
                self.put(x, y - 1, 0, BURNER)
                self.feeder(x, y - 1, 2)
        self.gear(6, 13, 0)
        self.gear(6, 13, 1)
        self.gear(9, 13, 2)
        self.put(12, 4, 0, create("chute", facing="down"))
        self.hopper(12, 3, 0, "down")

    def reactor(self):
        """One 2x2x3 reactor. Nothing connects its output back into the input drive."""
        for x in (12, 13):
            for z in (-2, -1):
                for y in (1, 2, 3):
                    self.tank(x, y, z, y == 1, y == 3)
        self.put(13, 0, -1, COOLER)
        self.hopper(14, 0, -1, "west", True)
        self.put(12, 2, 0, coi("power_core", facing="south", indicator="industrial"))
        for x in (12, 13, 15):
            self.put(x, 2, 2, create("shaft", axis="x"))
        self.put(14, 2, 2, create("large_cogwheel", axis="x"))

    def catalyst(self):
        """An arm collects batches from three independent ingredient Basins."""
        for x in (-2, -1, 0):
            self.hopper(x, 9, -9, "south", True)
            self.put(x, 9, -8, create("basin", facing="down"))
        self.put(0, 9, -6, create("mechanical_arm", ceiling="false"))
        self.settings[at(0, 9, -6)] = ArmRoute(tuple(at(x, 9, -8) for x in (-2, -1, 0)), (at(2, 9, -6),))
        self.gear(1, 9, -6)
        self.put(1, 8, -6, create("shaft", axis="y"))
        self.gear(1, 7, -6)
        self.gear(1, 7, -5)
        self.put(2, 9, -6, create("basin", facing="south"))
        self.settings[at(2, 9, -6)] = RecipeFilter("create_originium_industry:originium_catalyst_bucket")
        self.put(2, 8, -6, BURNER)
        self.feeder(2, 8, -8, -1)
        self.put(2, 11, -6, create("mechanical_mixer"))
        self.gear(3, 11, -6)
        self.column(3, 11, -6)
        self.put(2, 8, -5, create("basin", facing="down"))
        self.put(2, 7, -5, create("mechanical_pump", facing="down"))
        self.gear(3, 7, -5)
        self.column(3, 7, -5)
        for y in range(1, 8):
            self.tank(4, y, -6, y == 1, y == 7)
        self.put(4, 8, -6, create("mechanical_pump", facing="up"))
        self.gear(5, 8, -6)
        self.column(5, 8, -6)
        for x, z in [(2, -7), (2, -6), (4, -6), (6, -6), (6, -5), (6, -4), (6, -3), (6, -2)]:
            self.gear(x, 13, z)

    def pipes(self):
        """Equal 11-block runs from the junction to both banks and the culture Basin."""

        def pipe(x, y, z, faces):
            self.put(x, y, z, create("fluid_pipe", **{face: "true" for face in faces.split()}))

        pipe(4, 9, -6, "down west")
        pipe(3, 9, -6, "east west")
        pipe(2, 6, -5, "up south")
        pipe(2, 6, -4, "north south")
        pipe(2, 6, -3, "north south east west")

        # A 100 mB pulse must reach all three branches before a close outlet takes the entire dose.
        for x in range(-2, 10):
            if x != 2:
                pipe(x, 6, -3, "east west")
        pipe(-3, 6, -3, "east south")
        pipe(10, 6, -3, "west south")
        for z in range(-2, 0):
            pipe(10, 6, z, "north south")
        for z in range(-2, 1):
            pipe(-3, 6, z, "north south")
        pipe(-3, 6, 1, "north up")
        pipe(-3, 7, 1, "down up")
        for z in range(-2, 3):
            pipe(2, 6, z, "north south")
        pipe(2, 6, 3, "north west")
        pipe(1, 6, 3, "east up")
        pipe(1, 7, 3, "down north")
        pipe(1, 7, 2, "north south")
        pipe(1, 7, 1, "south up")

    def drive(self):
        """The large cog halves the speed of the harvest arm."""
        for y in (6, 7, 8):
            self.put(0, y, 0, create("shaft", axis="y"))
        self.put(0, 5, 0, create("large_cogwheel", axis="y"))
        for x in (1, 2):
            self.gear(x, 5, -1)
        for z in range(-5, 0):
            self.gear(3, 5, z)
        self.put(3, 6, -5, create("shaft", axis="y"))

        # Accessible low shaft on the front. Input and output face different axes.
        for y in (3, 4):
            self.put(3, y, -1, create("shaft", axis="y"))
        self.put(3, 2, -1, create("gearbox", axis="x"))
        for z in range(4):
            self.put(3, 2, z, create("shaft", axis="z"))
        self.put(3, 2, 4, create("large_cogwheel", axis="z"))

    def intakes(self):
        """Empty filtered hatches take items off belts. Filters are ghost stacks."""

        def intake(x, y, z, face, item):
            self.put(x, y, z, create("brass_funnel", facing=face, extracting="false", powered="false"))
            self.settings[at(x, y, z)] = RecipeFilter(item, "funnel")

        for x, item in [(-2, "sugar"), (-1, "redstone"), (0, "lapis_lazuli")]:
            intake(x, 10, -10, "north", "minecraft:" + item)
        intake(2, 9, -10, "north", "minecraft:coal_block")
        for i in (0, 1, 2, 4):
            fuel = "create:blaze_cake" if i == 2 else "minecraft:coal_block"
            intake(6 + i, 10 - i, 4, "south", fuel)
        intake(9, 8, 5, "south", "create_originium_industry:originium_dust_sieve")
        intake(11, 5, 2, "south", "minecraft:blue_ice")
        intake(14, 1, -2, "north", "minecraft:blue_ice")

    def console(self):
        """Console reads remaining cold, fuel and trip status. The lever only holds the next charge."""
        for x in range(7, 11):
            self.put(x, 0, 2, create("brass_casing"))
            for y, prefix in enumerate(("red_", "", "light_blue_"), 1):
                self.put(x, y, 1, create("andesite_casing"))
                self.put(x, y, 2, create(prefix + "nixie_tube", facing="east", double_face="floor"))
        for pos, face, source, label, row in [
                ((11, 2, 0), "west", "reactor_alarm", "ALARM", 1),
                ((13, 2, 0), "east", "reactor_fuel", "FUEL", 2),
                ((13, 0, -2), "north", "cooling_seconds", "ICE", 3)]:
            self.put(*pos, create("display_link", facing=face, powered="false"))
            self.settings[at(*pos)] = DisplayLink(source, label, at(9, row, 2))
        # Stock Threshold Switch settings: on at 128 seconds, off at 64.
        # A wall torch inverts the signal and strongly powers the core's plinth from below.
        self.put(13, 0, 0, create("stockpile_switch", facing="north", target="wall", level="0"))
        self.put(12, 0, 0, palette_entry("minecraft:redstone_wall_torch", {"facing": "west", "lit": "true"}))
        self.put(12, 1, 0, create("brass_casing"))
        self.put(12, 1, 1, palette_entry("minecraft:lever", {"face": "wall", "facing": "south", "powered": "false"}))

    def frame(self):
        """Keep the tanks and ingredient bins on a freestanding girder frame."""

        def post(x, z, top):
            for y in range(top + 1):
                if at(x, y, z) in self.parts:
                    continue  # clearance for the cross shaft and the pipe below a bed
                metal = "andesite_casing" if y in (0, top) else "metal_girder"
                self.put(x, y, z, create(metal))

        for column_x in (-2, 1):
            for column_z in (-1, 1):
                post(column_x, column_z, 7)
        post(-2, -9, 8)
        post(0, -9, 8)
        post(2, -9, 7)
        post(4, -6, 0)
        post(6, 3, 8)
        post(11, 1, 3)
        post(13, 2, 1)
