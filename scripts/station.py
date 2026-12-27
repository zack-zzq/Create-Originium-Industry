"""A workshop engine that can start again after a long gap between fuel deliveries."""

from structure_nbt import Pos, RecipeFilter, StockThreshold, coi, create, encode_structure, palette_entry


def station_layout() -> tuple[list[tuple[Pos, dict]], dict[Pos, StockThreshold | RecipeFilter]]:
    wall = palette_entry("minecraft:stone_bricks")
    glass = palette_entry("minecraft:glass")
    small = create("cogwheel", axis="y")
    large = create("large_cogwheel", axis="y")
    gearbox = create("gearbox", axis="z")
    casing = create("andesite_casing")
    legs = [(3, 0), (5, 0), (5, 4)]
    parts = [
        *[((x, 0, z), casing) for x, z in [*legs, (2, 3), (4, 3), (4, 4)]],
        *[((x, 1, z), create("metal_girder")) for x, z in legs],
        ((4, 1, 4), casing),

        # Pour the diagonal at (3, 1, 4) and (2, 1, 5). Placing the first source also
        # updates the adjacent ice hopper after the cannon has placed its torch.
        *[((x, 0, z), wall) for x in (2, 3) for z in (4, 5)],
        *[((x, 1, z), glass) for x, z in [(1, 4), (1, 5), (2, 6), (3, 6), (4, 5)]],
        ((2, 2, 4), create("mechanical_pump", facing="up")),
        ((2, 3, 4), create("encased_fluid_pipe", down="true", north="true")),

        # A cold vessel needs 128 s before ignition. Pause the next burn at 64 s.
        ((4, 1, 3), coi("cooling_chamber", cooling="idle")),
        ((4, 1, 2), create("stockpile_switch", facing="south", target="wall", level="0")),
        *[((x, 2, z), create("fluid_tank", top="true", bottom="true"))
          for x in (4, 5) for z in (3, 4)],
        ((4, 2, 2), coi("power_core", facing="north", indicator="industrial")),
        ((4, 3, 2), palette_entry("minecraft:hopper", {"facing": "down"})),
        ((5, 3, 2), palette_entry("minecraft:hopper", {"facing": "west"})),
        ((5, 2, 2), create("brass_casing")),
        ((5, 2, 1), palette_entry("minecraft:lever", {"face": "wall", "facing": "north"})),

        # Lock the last ice hopper while the last charge burns. The next delivery
        # opens it even with a stopped shaft, so the engine can start from cold.
        ((3, 2, 2), create("stockpile_switch", facing="east", target="wall", level="0")),
        ((3, 2, 3), palette_entry("minecraft:redstone_wall_torch", {"facing": "south", "lit": "true"})),
        ((2, 1, 3), palette_entry("minecraft:hopper", {"facing": "east"})),
        ((3, 1, 3), palette_entry("minecraft:hopper", {"facing": "east"})),
        ((2, 2, 3), create("chute", facing="down")),
        ((2, 3, 3), create("basin", facing="down")),
        ((2, 5, 3), create("mechanical_mixer")),

        # Keep the right shaft at 32 RPM. The rooftop pump draws from the condenser.
        ((4, 2, 0), create("shaft", axis="x")),
        ((6, 2, 0), create("shaft", axis="x")),
        ((5, 2, 0), gearbox),
        ((5, 3, 0), create("shaft", axis="y")),
        *[((5, 4, z), small) for z in (0, 1, 2)],
        ((5, 3, 3), coi("condenser")),
        ((5, 4, 3), create("mechanical_pump", facing="up")),
        ((5, 5, 3), create("encased_fluid_pipe", down="true", west="true")),
        ((4, 5, 3), create("encased_fluid_pipe", east="true", down="true")),
        ((4, 4, 3), create("fluid_pipe", up="true", down="true")),
        ((4, 3, 3), create("encased_fluid_pipe", up="true", west="true")),
        ((3, 3, 3), create("fluid_pipe", east="true", west="true")),

        # Three diagonal gear pairs give the mixer time to finish ice on one charge.
        ((3, 2, 0), gearbox),
        ((3, 3, 0), large),
        ((2, 3, 1), small),
        ((2, 4, 1), large),
        ((1, 4, 2), small),
        ((1, 5, 2), large),
        # Reach the pump from outside the spring, leaving both bucket positions open.
        ((1, 4, 3), small),
        ((1, 3, 3), create("shaft", axis="y")),
        ((1, 2, 3), small),
        ((1, 2, 4), small),
    ]
    return parts, {
        (4, 1, 2): StockThreshold(64, 128, inverted=True),
        (3, 2, 2): StockThreshold(0, 1),
        (2, 3, 3): RecipeFilter("minecraft:blue_ice"),
    }


def station() -> bytes:
    return encode_structure("originium_station", (7, 6, 7), *station_layout())
