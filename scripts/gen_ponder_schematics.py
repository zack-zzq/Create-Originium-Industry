#!/usr/bin/env python3
"""Write gzip-compressed structure NBTs for Ponder scenes and playable Create examples (MC 1.21.1)."""
from __future__ import annotations

import argparse
import gzip
from pathlib import Path

from factory import factory
from fuel_line import fuel_line
from station import station, station_layout
from structure_nbt import (ArmRoute, DisplayLink, Pos, RecipeFilter, Setting, StockThreshold,
                           coi, create, encode_structure, palette_entry)
from twin import twin

SIZE = 7
RESOURCES = Path(__file__).resolve().parents[1] / "src/main/resources"
ROOT = RESOURCES / "assets/create_originium_industry/ponder"
REACTOR = RESOURCES / "data/create_originium_industry/structure/example/originium_reactor.nbt"


def stage(name: str, parts: list[tuple[Pos, dict]],
          settings: dict[Pos, Setting] | None = None) -> tuple[str, bytes]:
    plate = []
    for x in range(SIZE):
        for z in range(SIZE):
            edges = int(x in (0, SIZE - 1)) + int(z in (0, SIZE - 1))
            tile = ("smooth_stone", "polished_andesite", "cut_copper")[edges]
            plate.append(((x, 0, z), palette_entry("minecraft:" + tile)))

    height = max(pos[1] for pos, _ in parts) + 1
    return name, encode_structure(name, (SIZE, height, SIZE), plate + parts, settings)


def reactor_example() -> bytes:
    """Playable 2x2x3 tank bank with an independent shaft and three labelled Nixie rows."""
    parts = []
    for x in range(4):
        parts.extend(((x, y, 0), create("andesite_casing")) for y in range(4))
        parts.append(((x, 0, 1), create("brass_casing")))
        for y, prefix in enumerate(("red_", "", "light_blue_"), 1):
            tube = create(prefix + "nixie_tube", facing="east", double_face="floor", waterlogged="false")
            parts.append(((x, y, 1), tube))
    for x in (5, 6):
        for z in (0, 1):
            parts.append(((x, 0, z), coi("cooling_chamber", cooling="idle")))
            for y in (1, 2, 3):
                tank = create("fluid_tank", top=str(y == 3).lower(), bottom=str(y == 1).lower())
                parts.append(((x, y, z), tank))

    # Print ordinary shafts. The core claims one after the tanks connect.
    parts.extend([
        ((7, 2, 1), coi("power_core", facing="east", indicator="industrial")),
        ((9, 2, 0), create("large_cogwheel", axis="z", waterlogged="false")),
        ((9, 2, 1), create("shaft", axis="z", waterlogged="false")),
        ((9, 2, 2), create("shaft", axis="z", waterlogged="false")),
    ])
    links = {}
    for pos, face, link in [
        ((7, 2, 0), "north", DisplayLink("reactor_rpm", "RPM", (2, 3, 1))),
        ((7, 3, 1), "up", DisplayLink("reactor_burn_seconds", "BURN", (2, 2, 1))),
        ((7, 1, 1), "down", DisplayLink("reactor_alarm", "ALARM", (2, 1, 1))),
    ]:
        parts.append((pos, create("display_link", facing=face, powered="false")))
        links[pos] = link
    return encode_structure("originium_reactor", (10, 4, 3), parts, links)


def mixing_station(outlet=None, heat=True):
    base = [((3, 1, 3), create("blaze_burner", blaze="kindled"))] if heat else []
    return base + [
        ((3, 2, 3), create("basin", facing=outlet) if outlet else create("basin")),
        ((3, 4, 3), create("mechanical_mixer")),
        ((4, 4, 3), create("cogwheel", axis="y")),
        ((4, 3, 3), create("shaft", axis="y")),
        ((4, 2, 3), create("shaft", axis="y")),
        ((4, 1, 3), create("shaft", axis="y")),
    ]


def geode_slice():
    """An open cutaway, with a mother block on the floor and another in the back wall."""
    rock = {
        "B": palette_entry("minecraft:smooth_basalt"),
        "C": palette_entry("minecraft:calcite"),
        "M": coi("matrix"),
        "*": palette_entry("create_originium_industry:budding_originium"),
    }
    # North is the open side. Read the cross-sections from bottom to top.
    for y, rows in enumerate([
        ("..BBB..", ".BCCCB.", "BCM*MCB", "BCMMMCB", ".BCMCB.", "..BCB.."),
        (".......", ".......", "B.....B", "BC...CB", "BCMMMCB", ".BCCCB.", "..BBB.."),
        (".......", ".......", ".......", "B.....B", "BC*MMCB", ".BCCCB.", "..BBB.."),
        (".......", ".......", ".......", ".......", ".BCMCB.", "..BCB.."),
    ], 1):
        for z, row in enumerate(rows):
            for x, tile in enumerate(row):
                if tile in rock:
                    yield (x, y, z), rock[tile]
    yield (2, 3, 3), coi("crystal_cluster", facing="north", waterlogged="false")
    yield (3, 2, 2), palette_entry("create_originium_industry:small_originium_bud",
                                    {"facing": "up", "waterlogged": "false"})


def workshop_restart() -> tuple[str, bytes]:
    # The station fits on the Ponder plate with room for a working press.
    parts, settings = station_layout()

    def on_plate(pos: Pos) -> Pos:
        x, y, z = pos
        return x - 1, y + 1, z

    blocks = [(on_plate(pos), state) for pos, state in parts]
    blocks.append((on_plate((7, 2, 0)), create("mechanical_press", facing="east")))
    blocks.append((on_plate((7, 0, 0)), create("depot")))
    return stage("workshop_restart", blocks, {on_plate(pos): data for pos, data in settings.items()})


def relic_forge(name: str, support: str, trim: str) -> tuple[str, bytes]:
    # Unlike the industrial blocks, ruin blocks have no "originium_" prefix.
    stone = palette_entry("create_originium_industry:" + support)
    accent = palette_entry("create_originium_industry:" + trim)
    # Facing north, the left column of the recipe is the east edge of the wall.
    parts = [((x, y, 4), create("mechanical_crafter", facing="north",
                                pointing="right" if x > 3 else "left" if x < 3 else "down"))
             for x in range(1, 6) for y in range(2, 7)]
    parts.extend([
        ((3, 1, 4), create("depot")),
        ((0, 2, 4), create("cogwheel", axis="z")),
        ((0, 2, 5), create("creative_motor", facing="north")),
        *[((x, 1, 4), stone) for x in (1, 2, 4, 5)],
        *[((x, 1, z), accent if z == 2 and x in (2, 4) else stone)
          for x in range(1, 6) for z in range(1, 3)],
        *[((x, y, 2), accent if y == 3 else stone)
          for x in (0, 6) for y in range(1, 4)],
    ])
    return stage(name, parts)


def scenes():
    # The camera sees the north and west faces. Leave both the dials and the shafts visible.
    yield stage("dust_generation", [
        ((2, 1, 3), create("millstone")),
        ((3, 1, 3), create("cogwheel", axis="y")),
        ((4, 1, 3), create("cogwheel", axis="y")),
        ((4, 1, 1), coi("dust_meter", facing="north", risk="safe")),
    ])
    yield stage("dust_filter", [
        ((2, 1, 2), palette_entry("minecraft:barrel", {"facing": "north"})),
        ((2, 2, 2), coi("dust_filter", facing="north")),
        ((2, 3, 2), palette_entry("minecraft:hopper", {"facing": "down"})),
        ((1, 1, 2), palette_entry("minecraft:polished_andesite")),
        ((1, 2, 2), palette_entry("minecraft:comparator", {"facing": "east", "powered": "true"})),
        ((2, 2, 3), create("shaft", axis="z")),
        ((2, 2, 4), create("shaft", axis="z")),
        ((2, 2, 5), create("cogwheel", axis="z")),
        ((4, 1, 2), create("basin")),
        ((4, 1, 1), coi("dust_sieve", facing="north")),
        ((4, 1, 4), create("encased_fan", facing="north")),
        ((4, 1, 3), coi("dust_nozzle", facing="north")),
        ((4, 1, 5), create("shaft", axis="z")),
    ])
    yield stage("purest_supercooling", [
        *mixing_station(),
        ((3, 2, 2), coi("dust_sieve", facing="north")),
    ])
    yield stage("power_core", [
        ((3, 1, 4), coi("cooling_chamber", cooling="idle")),
        ((3, 2, 4), create("fluid_tank", top="false", bottom="true")),
        ((3, 3, 4), create("fluid_tank", top="true", bottom="false")),
        ((3, 3, 3), coi("power_core", facing="north", indicator="industrial")),
        # Two blocks out, the crank turns a transverse shaft through a clear gap.
        ((3, 3, 1), create("shaft", axis="x")),
        ((4, 3, 1), create("shaft", axis="x")),
        ((5, 3, 1), create("cogwheel", axis="x")),
        # Keep the gap clear for the crank and the west face clear for the indicator.
        ((4, 3, 3), palette_entry("minecraft:hopper", {"facing": "west"})),
        ((3, 2, 3), palette_entry("minecraft:redstone_block")),
        # The leak only appears in the last scene.
        ((3, 4, 3), palette_entry("create_originium_industry:purest_molten_originium", {"level": "0"})),
    ])

    yield stage("originium_geode", list(geode_slice()))

    # Two crystal beds in front of the station. The mixer is revealed after harvesting.
    yield stage("crystal_clusters", [
        *mixing_station(),
        ((4, 1, 1), coi("dust_meter", facing="north", risk="high")),
        ((4, 1, 2), palette_entry("minecraft:andesite")),
        ((3, 1, 2), coi("crystal_bed")),
        ((3, 2, 2), coi("crystal_cluster", facing="up", waterlogged="false")),
        ((2, 1, 2), coi("crystal_bed")),
        ((2, 2, 2), palette_entry("create_originium_industry:small_originium_bud",
                                   {"facing": "up", "waterlogged": "false"})),
        ((1, 1, 2), palette_entry("minecraft:grass_block", {"snowy": "false"})),
    ])
    # The carriage slides east. Its barrel trails the blade at crystal height.
    yield stage("crystal_farming", [
        *[((x, 1, 3), coi("alloy_casing")) for x in range(2, 5)],
        ((2, 2, 3), coi("crystal_cluster", facing="up", waterlogged="false")),
        ((3, 2, 3), palette_entry("create_originium_industry:small_originium_bud",
                                   {"facing": "up", "waterlogged": "false"})),
        ((4, 2, 3), palette_entry("create_originium_industry:medium_originium_bud",
                                   {"facing": "up", "waterlogged": "false"})),
        ((3, 1, 2), palette_entry("minecraft:comparator", {"facing": "south", "powered": "true"})),
        ((5, 1, 2), coi("dust_meter", facing="north", risk="high")),
        *[((x, 2, 5), create("gantry_shaft", facing="east", part=part)) for x, part in enumerate(
            ("start", "middle", "middle", "middle", "middle", "end"))],
        ((0, 2, 4), create("gantry_carriage", facing="north", axis_along_first="false")),
        ((0, 2, 3), palette_entry("minecraft:barrel", {"facing": "north"})),
        ((1, 2, 3), create("mechanical_harvester", facing="east")),
    ])
    # A single branch of the catalyst manifold, viewed from the north-west.
    yield stage("catalyst_supply", [
        *mixing_station(outlet="north"),
        ((3, 1, 2), create("basin", facing="down")),
        ((2, 1, 2), create("mechanical_pump", facing="west")),
        ((2, 1, 1), create("cogwheel", axis="z")),
        ((1, 1, 2), create("fluid_tank", top="true", bottom="true")),
        ((1, 2, 2), coi("crystal_bed")),
        ((1, 3, 2), palette_entry("create_originium_industry:small_originium_bud",
                                   {"facing": "up", "waterlogged": "false"})),
    ])

    yield stage("sieve_feeding", [
        *mixing_station(heat=False),
        ((3, 1, 2), palette_entry("minecraft:barrel", {"facing": "north"})),
        ((3, 2, 2), coi("dust_sieve", facing="north")),
        ((3, 2, 0), create("deployer", facing="south", axis_along_first="true")),
        ((4, 2, 0), create("shaft", axis="x")),
        ((3, 3, 0), palette_entry("minecraft:hopper", {"facing": "down"})),
        ((3, 4, 0), palette_entry("minecraft:barrel", {"facing": "north"})),
    ])

    # Present the side of the switch with the wall torch to Ponder's default camera.
    yield stage("fuel_supply", [
        *[((x, y, z), create("fluid_tank", top=str(y == 3).lower(), bottom=str(y == 2).lower()))
          for x in (3, 4) for z in (4, 5) for y in (2, 3)],
        ((4, 1, 4), coi("cooling_chamber", cooling="idle")),
        ((5, 1, 4), palette_entry("minecraft:hopper", {"facing": "west"})),
        ((5, 2, 4), palette_entry("minecraft:barrel", {"facing": "up"})),
        ((4, 1, 3), create("stockpile_switch", facing="south", target="wall", level="0")),
        ((3, 1, 3), palette_entry("minecraft:redstone_wall_torch", {"facing": "west", "lit": "true"})),
        ((3, 2, 3), create("brass_casing")),
        ((3, 2, 2), palette_entry("minecraft:lever", {"face": "wall", "facing": "north"})),
        ((3, 3, 3), coi("power_core", facing="north", indicator="industrial")),
        ((3, 4, 3), palette_entry("minecraft:hopper", {"facing": "down"})),
        ((3, 5, 3), create("chute", facing="down")),
        ((3, 3, 1), create("shaft", axis="x")),
        ((4, 3, 1), create("shaft", axis="x")),
        ((5, 3, 1), create("cogwheel", axis="x")),
    ])

    # A short gravity return from the ice Basin to the vessel's only cooler.
    yield stage("factory_recovery", [
        ((3, 1, 4), coi("cooling_chamber", cooling="idle")),
        *[((x, 2, z), create("fluid_tank", top="true", bottom="true"))
          for x in (3, 4) for z in (4, 5)],
        ((3, 2, 3), coi("power_core", facing="north", indicator="industrial")),
        ((3, 2, 1), create("shaft", axis="x")),
        ((4, 2, 1), create("gearbox", axis="z")),
        ((4, 3, 1), create("shaft", axis="y")),
        *[((4, 4, z), create("cogwheel", axis="y")) for z in (1, 2, 3)],
        *[((x, 5, 2), create("cogwheel", axis="y")) for x in (2, 3, 4)],
        ((2, 5, 3), create("cogwheel", axis="y")),
        ((4, 3, 4), coi("condenser")),
        ((4, 4, 4), create("mechanical_pump", facing="up")),
        ((4, 5, 4), create("encased_fluid_pipe", down="true", west="true")),
        ((3, 5, 4), create("encased_fluid_pipe", east="true", down="true")),
        ((3, 4, 4), create("fluid_pipe", up="true", down="true")),
        ((3, 3, 4), create("encased_fluid_pipe", up="true", west="true")),
        ((2, 5, 4), create("mechanical_mixer")),
        ((2, 3, 4), create("basin", facing="down")),
        ((2, 2, 4), create("chute", facing="down")),
        ((2, 1, 4), palette_entry("minecraft:hopper", {"facing": "east"})),
    ])

    # Face both funnels north. Route the cog train on the opposite side so the torch stays in view.
    yield workshop_restart()
    yield stage("surplus_fuel", [
        ((3, 1, 4), coi("cooling_chamber", cooling="idle")),
        *[((x, 2, z), create("fluid_tank", top="true", bottom="true"))
          for x in (3, 4) for z in (4, 5)],
        ((3, 2, 3), coi("power_core", facing="north", indicator="industrial")),
        ((3, 3, 4), coi("condenser")),
        ((2, 3, 4), create("display_link", facing="west", powered="false")),
        ((1, 1, 2), create("nixie_tube", facing="west", double_face="floor")),
        ((2, 2, 3), create("stockpile_switch", facing="east", target="wall", level="0")),
        ((2, 2, 2), palette_entry("minecraft:redstone_wall_torch", {"facing": "north", "lit": "true"})),
        ((2, 3, 3), palette_entry("minecraft:barrel", {"facing": "up"})),
        ((3, 3, 3), palette_entry("minecraft:hopper", {"facing": "down"})),
        *[((x, 3, 2), create("andesite_funnel", facing="north", extracting="false", powered=powered))
          for x, powered in ((2, "true"), (3, "false"))],
        *[((x, 2, 1), create("shaft", axis="x")) for x in (3, 4)],
        ((5, 2, 1), create("large_cogwheel", axis="x")),
        ((4, 3, 1), create("large_cogwheel", axis="y")),
        ((4, 4, 1), create("cogwheel", axis="y")),
        ((3, 4, 1), create("mechanical_arm", ceiling="false")),
        ((4, 4, 3), coi("cooling_chamber", cooling="idle")),
        ((4, 5, 3), create("basin", facing="down")),
    ], {
        (2, 3, 4): DisplayLink("reactor_reserve", "", (1, 1, 2)),
        (2, 2, 3): StockThreshold(16, 24),
        (3, 4, 1): ArmRoute(((4, 5, 3),), ((3, 3, 2), (2, 3, 2)), deposit_type="funnel"),
        (4, 5, 3): RecipeFilter("create_originium_industry:purest_originium"),
    })

    yield relic_forge("whalefall_forge", "aegir_pressure_tiles", "aegir_current_inlay")
    yield relic_forge("daybreak_forge", "iberian_salt_bricks", "iberian_sunstone")

    yield stage("powered_tools", [
        ((4, 1, 2), create("depot")),
        ((2, 1, 2), create("depot")),
        ((4, 1, 4), palette_entry("minecraft:deepslate_iron_ore")),
        ((3, 1, 4), palette_entry("minecraft:deepslate")),
        ((2, 1, 4), palette_entry("minecraft:deepslate")),
        ((3, 1, 2), palette_entry("minecraft:anvil", {"facing": "north"})),
    ])


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify the packaged NBT without rewriting it")
    args = parser.parse_args()
    outputs = [(ROOT / f"{name}.nbt", raw) for name, raw in scenes()]
    outputs.append((REACTOR, reactor_example()))
    outputs.append((REACTOR.with_name("originium_fuel_line.nbt"), fuel_line()))
    outputs.append((REACTOR.with_name("originium_factory.nbt"), factory()))
    outputs.append((REACTOR.with_name("originium_dispatch.nbt"), factory(dispatch=True)))
    outputs.append((REACTOR.with_name("originium_station.nbt"), station()))
    outputs.append((REACTOR.with_name("originium_twin.nbt"), twin()))
    expected = set()
    for path, raw in outputs:
        if path in expected:
            raise ValueError(f"duplicate schematic {path}")
        expected.add(path)
        if args.check:
            # Different zlib versions may compress the same NBT differently.
            if not path.is_file() or gzip.decompress(path.read_bytes()) != raw:
                raise SystemExit(f"Missing or stale {path}. Run python3 scripts/gen_ponder_schematics.py")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            with path.open("wb") as stream, gzip.GzipFile(filename="", fileobj=stream, mode="wb", mtime=0) as f:
                f.write(raw)
            print(f"wrote {path} ({path.stat().st_size} bytes)")
    extra = set(ROOT.glob("*.nbt")) - expected
    if args.check and extra:
        raise SystemExit(f"Untracked schematics in the Ponder directory: {sorted(extra)}")


if __name__ == "__main__":
    main()
