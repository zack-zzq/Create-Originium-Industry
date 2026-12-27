"""Pair a dispatch factory with a half-turned workshop on a separate kinetic network."""

from factory import factory_layout
from fuel_line import at
from station import station_layout
from structure_nbt import (CoreDrive, EastboundBelt, Pos, RecipeFilter, StockThreshold,
                           create, encode_structure, palette_entry)


def station_pos(pos: Pos) -> Pos:
    """Map the station's inlet to the far end of the eastbound delivery belt."""
    x, y, z = pos
    return at(28 - x, y, 2 - z)


def turn_station(state: dict) -> dict:
    # A half turn preserves axes and flips both pipe connections and facings.
    opposite = {"north": "south", "south": "north", "east": "west", "west": "east"}
    props = {opposite.get(k, k): opposite.get(v, v) for k, v in state["Properties"].items()}
    return palette_entry(state["Name"], props)


def twin() -> bytes:
    plant = factory_layout(dispatch=True)
    parts, settings = station_layout()
    for pos, data in settings.items():
        if not isinstance(data, (RecipeFilter, StockThreshold)):
            raise ValueError(f"rotate station targets before moving {data}")
        plant.settings[station_pos(pos)] = data

    # Only drive settings travel with the two empty cores. Create's transform pass
    # runs before the cannon visits blocks without block entity data.
    plant.settings[at(12, 2, 0)] = CoreDrive()
    plant.settings[station_pos((4, 2, 2))] = CoreDrive()

    # Turn the main shaft north and mesh a second cog to send the top run east.
    plant.put(18, 2, 2, create("gearbox", axis="y"))
    for x in (18, 19):
        plant.put(x, 2, 1, create("cogwheel", axis="z"))
    route = EastboundBelt(at(14, 2, 0), at(22, 2, 0))
    for x in range(14, 23):
        part = {14: "start", 19: "pulley", 22: "end"}.get(x, "middle")
        plant.put(x, 2, 0, create("belt", facing="east", part=part, slope="horizontal"))
        plant.settings[at(x, 2, 0)] = route
    for x, facing in [(14, "east"), (22, "west")]:
        plant.put(x, 3, 0, create("andesite_belt_funnel", facing=facing, shape="retracted"))

    # The press is powered by the station. Only the delivery belt uses the main shaft.
    plant.put(21, 2, 2, create("mechanical_press", facing="west"))
    plant.put(21, 0, 2, create("depot"))
    combined = list(plant.parts.items()) + [(station_pos(pos), turn_station(state)) for pos, state in parts]
    return encode_structure("originium_twin", (33, 14, 18), combined, plant.settings)
