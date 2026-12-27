"""A survival plant with an enclosed supply loop and one accessible shaft tap."""
from __future__ import annotations

from fuel_line import BARREL, FuelLine, at
from structure_nbt import ArmRoute, DisplayLink, RecipeFilter, StockThreshold, coi, create, encode_structure, palette_entry


def factory_layout(*, dispatch: bool = False) -> Factory:
    plant = Factory()
    plant.farm()
    plant.refinery()
    plant.reactor()
    plant.catalyst()
    plant.pipes()
    plant.drive()
    plant.console()
    plant.return_drive()
    plant.mixing_banks()
    plant.recovery()
    plant.spring()
    plant.reclaim_dust()
    plant.frame()
    if dispatch:
        plant.dispatch()
    return plant


def factory(*, dispatch: bool = False) -> bytes:
    plant = factory_layout(dispatch=dispatch)
    name = "originium_dispatch" if dispatch else "originium_factory"
    return encode_structure(name, (22, 14, 18), list(plant.parts.items()), plant.settings)


class Factory(FuelLine):
    def return_drive(self):
        """Three gearboxes turn the reactor shaft back into the front input."""
        for x, z in [(16, 2), (16, 6), (3, 6)]:
            self.put(x, 2, z, create("gearbox", axis="y"))
        for z in range(3, 6):
            self.put(16, 2, z, create("shaft", axis="z"))
        for x in range(4, 16):
            self.put(x, 2, 6, create("shaft", axis="x"))
        self.put(3, 2, 5, create("shaft", axis="z"))
        self.put(17, 2, 2, create("shaft", axis="x"))

    def mixing_banks(self):
        """Each mixer runs from the existing gear train and gravity-feeds just one load."""
        def station(x, z, product, elbow, stock):
            self.put(x, 11, z, create("basin", facing="down"))
            self.settings[at(x, 11, z)] = RecipeFilter(product)
            self.put(x, 13, z, create("mechanical_mixer"))
            for y in range(elbow + 1, 11):
                self.put(x, y, z, create("chute", facing="down"))
            y, target = stock
            if z != target:
                for i in range(z, target, -1):
                    self.hopper(x, elbow, i, "north")
            for h in range(y + 1, elbow + 1):
                self.put(x, h, target, create("chute", facing="down"))

        for x, item in [(-2, "sugar"), (-1, "redstone"), (0, "lapis_lazuli"), (2, "coal_block")]:
            if x != 2:
                # Drop straight into the ingredient hoppers. A barrel does not pull from a Basin.
                del self.parts[at(x, 10, -9)]
            station(x, -9, "minecraft:" + item, 9, (9, -9))
        self.gear(1, 13, -9)

        for x in (6, 7, 8, 10):
            station(x, 5, "create:blaze_cake" if x == 8 else "minecraft:coal_block", 16 - x, (16 - x, 3))
        station(9, 5, "create_originium_industry:originium_dust_sieve", 8, (8, 4))
        station(11, 5, "minecraft:blue_ice", 5, (5, 1))
        station(14, 5, "minecraft:blue_ice", 4, (1, -1))
        self.gear(9, 13, 4)
        for x in (12, 13):
            self.gear(x, 13, 5)

    def pipe(self, x, y, z, faces):
        # During a cannon print, adjacent branches can lose a side before
        # their neighbours land. Lock elbows and tees with copper casings.
        ports = faces.split()
        straight = set(ports) in ({"up", "down"}, {"east", "west"}, {"north", "south"})
        block = "fluid_pipe" if straight else "encased_fluid_pipe"
        self.put(x, y, z, create(block, **{side: "true" for side in ports}))

    def recovery(self):
        """Two extraction points on the same core. Keep both pump runs in range."""
        # Long north line supplies the catalyst bank.
        self.put(12, 4, -2, coi("condenser"))
        for y in (5, 6, 7):
            self.pipe(12, y, -2, "down up")
        self.pipe(12, 8, -2, "down north")
        for z in (-3, -4, -5):
            self.pipe(12, 8, z, "north south")
        self.pipe(12, 8, -6, "south west")
        for x in range(8, 12):
            self.pipe(x, 8, -6, "east west")
        self.pipe(7, 8, -6, "east up")
        self.pipe(7, 9, -6, "down up")
        self.put(7, 10, -6, create("mechanical_pump", facing="up"))
        self.gear(6, 10, -6)
        for y in (11, 12):
            self.put(6, y, -6, create("shaft", axis="y"))
        self.pipe(7, 11, -6, "down north")
        for z in (-7, -8, -9):
            self.pipe(7, 11, z, "north south")
        self.pipe(7, 11, -10, "south west")
        for x in range(-2, 7):
            faces = "east" if x == -2 else "east west"
            self.pipe(x, 11, -10, faces + (" south" if x in (-2, -1, 0, 2) else ""))

        # South line supplies the refinery, burner fuel and both cooling stations.
        self.put(13, 4, -1, coi("condenser"))
        for y in (5, 6, 7, 8, 10):
            self.pipe(13, y, -1, "down up")
        self.put(13, 9, -1, create("mechanical_pump", facing="up"))
        self.gear(14, 9, -1)
        self.column(14, 9, -1)
        for z in range(5):
            self.gear(14, 13, z)
        self.pipe(13, 11, -1, "down south")
        for z in range(4):
            self.pipe(13, 11, z, "north south")
        for x in range(6, 15):
            faces = ("west " if x > 6 else "") + ("east " if x < 14 else "")
            self.pipe(x, 11, 4, faces + ("north" if x == 13 else "" if x == 12 else "south"))

    def spring(self):
        """The player pours two buckets into the ends of a stone-lined spring."""
        for z in range(-5, -2):
            self.put(6, 0, z, palette_entry("minecraft:stone_bricks"))
            for x in (5, 7):
                self.put(x, 1, z, palette_entry("minecraft:glass"))
        for z in (-6, -2):
            self.put(6, 1, z, palette_entry("minecraft:stone_bricks"))
        self.put(6, 2, -4, create("mechanical_pump", facing="up"))
        self.gear(7, 2, -4)
        self.column(7, 2, -4)
        self.pipe(6, 3, -4, "down west south")
        self.pipe(5, 3, -4, "east west")
        self.pipe(4, 3, -4, "east north")
        self.pipe(4, 3, -5, "north south")
        for z in range(-3, 6):
            self.pipe(6, 3, z, "north south")
        self.pipe(6, 3, 6, "north east")
        self.pipe(7, 3, 6, "east west")
        self.pipe(8, 3, 6, "west up")
        self.pipe(8, 4, 6, "down up")
        self.put(8, 5, 6, create("mechanical_pump", facing="up"))
        self.gear(8, 5, 7)
        self.column(8, 5, 7)
        self.gear(8, 13, 6)
        for y in range(6, 10):
            self.pipe(8, y, 6, "down up")
        self.pipe(8, 10, 6, "down east")
        for x in range(9, 15):
            faces = "west" if x == 14 else "west east"
            self.pipe(x, 10, 6, faces + (" up" if x in (11, 14) else ""))
        for x in (11, 14):
            self.pipe(x, 11, 6, "down north")

    def reclaim_dust(self):
        """Share the first Basin's input even after the fuel store fills up."""
        # A direct harvest hopper wins every free slot before the arm can reach it.
        # Chutes drop batches of up to 16. A hopper would put only one item
        # per swing on a depot, too slow to keep the core running.
        self.parts[at(5, 10, 0)] = create("chute", facing="down")
        self.put(5, 9, 0, create("depot"))
        # Move the hopper under the sieve to catch dust while the arm is busy.
        del self.parts[at(9, 6, 1)]
        self.hopper(9, 6, 1, "down")
        self.put(9, 5, 1, create("depot"))
        self.parts[at(8, 8, 2)] = create("cogwheel", axis="y")
        self.put(8, 8, 1, create("mechanical_arm", ceiling="false"))
        self.settings[at(8, 8, 1)] = ArmRoute((at(9, 5, 1), at(5, 9, 0)), (at(6, 10, 0),), "depot")

    def dispatch(self):
        """The arm moves only finished fuel. Keep a permanent return to the original starter hopper."""
        self.parts[at(11, 5, 0)] = create("basin", facing="down")
        del self.parts[at(12, 4, 0)]
        self.put(13, 3, 2, create("large_cogwheel", axis="y"))
        self.gear(13, 4, 2)
        self.put(12, 4, 2, create("mechanical_arm", ceiling="false"))
        self.put(13, 3, 0, BARREL)
        # The torch is printed first. A funnel placed over it might not get a neighbour update until
        # the signal changes, so capture the same powered state as a cold build placed by hand.
        for x, locked in ((12, "false"), (13, "true")):
            self.put(x, 3, 1, create("andesite_funnel", facing="south", extracting="false", powered=locked))
        self.settings[at(12, 4, 2)] = ArmRoute(
            (at(11, 5, 0),), (at(12, 3, 1), at(13, 3, 1)), deposit_type="funnel")

        # Move the fuel link to the condenser to make room for the switch on the core.
        self.put(12, 4, -3, create("display_link", facing="north", powered="false"))
        self.settings[at(12, 4, -3)] = DisplayLink("reactor_reserve", "SPARE", at(9, 2, 2))
        self.parts[at(13, 2, 0)] = create("stockpile_switch", facing="west", target="wall", level="0")
        self.settings[at(13, 2, 0)] = StockThreshold(16, 24)
        # Use a torch so a fresh, unpowered switch locks export before the first ignition.
        self.put(13, 2, 1, palette_entry("minecraft:redstone_wall_torch", {"facing": "south", "lit": "true"}))
