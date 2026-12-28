"""Working Create drive trains. Nothing is spawned, glued or started by a tick handler.

The small water wheel measures an adjacent vertical bubble column. A mechanical
bearing captures only its hub and the coplanar sails. The swept volume is open.
"""

from structure_nbt import ExtendedPiston
from .site import BRONZE, DARK, GREEN, IRON, OAK, RIB, SALT, SUN, TILE, WAVE, span
from .landmark import GOLD, SEA, disk

CREATE = "create:"
METER = "create_originium_industry:originium_dust_meter"


def axle(s, x, y, z, axis="z", part="shaft", wet=False):
    props = {"axis": axis}
    if part in ("shaft", "cogwheel", "large_cogwheel"):
        props["waterlogged"] = str(wet).lower()
    if part in ("clutch", "gearshift"):
        props["powered"] = "false"
    s.put(x, y, z, CREATE + part, **props)


def crank(s, x, y, z, facing):
    s.put(x, y, z, CREATE + "hand_crank", facing=facing, waterlogged=str(s.sea).lower())


def signal_drive(s, x, y, z, step):
    """Read the cranked speedometer from the opposite end of its spindle."""
    facing = "south" if step > 0 else "north"
    s.put(x, y - 1, z + step, IRON)
    s.put(x, y - 1, z + 2 * step, SALT)
    s.put(x, y, z + step, "comparator", facing=facing, powered="false", mode="compare")
    s.put(x, y, z + 2 * step, CREATE + "speedometer", facing="up", axis_along_first="false")
    crank(s, x, y, z + 3 * step, facing)


def source(s, x, y, z, sign=1):
    """A short enclosed upwelling. Accessible from the front and rear of the wheel."""
    for dx in span(2):
        for dz in span(1):
            a, b = x + dx * sign, z + dz
            s.put(a, y - 2, b, IRON if abs(dx) != 2 else GREEN)
            if dx == 1 and dz == 0:
                s.put(a, y - 2, b, "soul_sand")
                s.post(a, b, y - 1, y + 1, "bubble_column", drag="false")
            elif dx == 0 and dz == 0:
                s.put(a, y - 1, b, "water")
                s.put(a, y, b, CREATE + "water_wheel", facing="south")
                s.put(a, y + 1, b, "water")
            elif dx == 0:
                s.put(a, y - 1, b, DARK)
                s.put(a, y + 1, b, BRONZE)
            elif dx == -1 and dz == 0:
                s.post(a, b, y - 1, y + 1, "water")
            elif abs(dx) == 2:
                s.post(a, b, y - 1, y + 1, RIB if s.sea else OAK)
                if dz == 0:
                    s.put(a, y, b, WAVE if s.sea else SUN)
            else:
                s.post(a, b, y - 1, y + 1, "cyan_stained_glass" if s.sea else "glass")
            s.put(a, y + 2, b, SEA if dx == 1 and dz == 0 else GREEN)
    s.put(x, y, z + 1, CREATE + "flywheel", axis="z")
    s.put(x, y, z + 2, CREATE + "speedometer", facing="up", axis_along_first="false")


def engine(s, x, y, z, r=5, reverse=False, base=0):
    """A self-powered bearing looking north. z is the sail plane. The clutch stops the hub."""
    for i, j in disk(r + 1):
        s.clear(x + i, z, y + j, y + j)
    for i in (-2, 2):
        for k in (z + 1, z + 4):
            if not base and s.at(x + i, 0, k) in (None, s.empty()):
                s.pad(x + i, k, IRON, 1)
            s.post(x + i, k, base + 1, y - 1, RIB if s.sea else OAK)
    for i in span(2):
        s.box(x + i, x + i, y - 1, y - 1, z + 1, z + 5, IRON)
    if s.sea:
        # Recesses in the vessel's stern and observatory ring need a carved path
        # from the floor. Do not rely on surrounding terrain being open water.
        for dx in (-3, 3):
            s.clear(x + dx, z + 2, 3, y + 3)
            s.clear(x + dx, z + 3, 3, y + 3)
            s.clear(x + dx * 2 // 3, z + 2, y, y + 3)
        s.clear(x, z + 2, y + 2, y + 3)
    source(s, x, y, z + 4, -1 if reverse else 1)
    axle(s, x, y, z + 3, wet=s.sea)
    axle(s, x, y, z + 2, part="clutch")
    for dx in (-1, 1):
        s.clear(x + dx, z + 2, y, y + 3)
    s.put(x, y + 1, z + 2, "aegir_pressure_switch", waterlogged=str(s.sea).lower(), powered="false")
    s.put(x, y, z + 1, CREATE + "mechanical_bearing", facing="north")
    s.put(x, y, z, BRONZE if s.sea else GOLD)
    # Curved, broad paddles taper to a two-colour tip. Leave a block of clearance at every edge.
    for i in range(1, r + 1):
        for u, v in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
            # Frames show the passing spokes in silhouette against illuminated water.
            for j in range(1 if i == 1 or i == r else 2 if i == 2 else 3):
                k = -j if reverse else j
                a, b = x + i * u - v * k, y + i * v + u * k
                sail = "cyan_sail" if s.sea else "red_sail"
                if j == 0 and i < r:
                    sail = "sail_frame"
                elif (i + j) % 4 == 0:
                    sail = "light_blue_sail" if s.sea else "white_sail"
                s.put(a, b, z, CREATE + sail, facing="north")


def workshop(s, x, y, z, clock=False):
    """A small operating governor, with exposed meshing gears and a working dial."""
    for a in range(-3, 4):
        for b in range(-2, 4):
            if s.at(x + a, 0, z + b) in (None, "air", "water"):
                s.pad(x + a, z + b, IRON, 1)
            s.clear(x + a, z + b, y - 1, y + 3)
            s.post(x + a, z + b, 1, y - 2, TILE if s.sea else SALT)
    source(s, x, y, z + 1)
    axle(s, x, y, z, wet=s.sea)
    axle(s, x, y, z - 1, part="large_cogwheel", wet=s.sea)
    axle(s, x + 1, y + 1, z - 1, part="cogwheel", wet=s.sea)
    axle(s, x - 1, y + 1, z - 1, part="cogwheel", wet=s.sea)
    for i in (-1, 1):
        axle(s, x + i, y + 1, z, "z", "shaft", s.sea)
        s.put(x + 2 * i, y + 1, z, BRONZE)
        s.put(x + 2 * i, y, z - 1, IRON)
        s.post(x + 2 * i, z - 1, y - 2, y - 1, RIB if s.sea else OAK)
    if clock:
        s.put(x, y, z - 2, CREATE + "cuckoo_clock", facing="north")
        s.put(x - 2, y - 1, z - 2, METER, facing="north", risk="safe")
        s.lamp(x + 2, y - 1, z - 2)
    else:
        axle(s, x, y, z - 2, "z", "flywheel")
        s.put(x - 2, y - 1, z - 2, WAVE)
        s.put(x + 2, y - 1, z - 2, WAVE)


def hoist(s, x, y, z, length, deck=0):
    """Lower an actual supply barrel onto the deck. Keep its entire descent clear of the jib."""
    end = x + length
    s.put(x, deck + 2, z, CREATE + "gearbox", axis="z")
    crank(s, x - 1, deck + 2, z, "west")
    for k in range(deck + 3, y):
        axle(s, x, k, z, "y", part="brass_encased_shaft" if k % 5 == 0 else "shaft")
    s.put(x, y, z, CREATE + "gearbox", axis="z")
    for i in range(1, length):
        if i == 4:
            # Place the gearshift and its redstone cap in the same chunk, after rotation.
            s.marker(x + i, y, z, "hoist_gear")
            s.put(x + i, y + 1, z, GOLD)
        else:
            axle(s, x + i, y, z, "x")
            s.put(x + i, y + 1, z, IRON if i % 4 else GOLD)
    for a in range(2, 5):
        s.clear(x - a, z, deck + 1, deck + 4)
    s.put(x - 2, deck, z, SUN)
    s.put(x, deck + 1, z, IRON)
    s.put(end, y, z, CREATE + "rope_pulley", axis="x")
    s.put(end, y + 1, z, IRON)
    s.clear(end, z, deck + 1, y - 2)
    s.marker(end, y - 1, z, "cargo")
    # A striped stone landing leaves both the crank and the shifting load visible.
    for i in (-1, 0, 1):
        if not deck:
            s.pad(end, z + i, IRON, 0)
        s.put(end, deck, z + i, SUN if i else IRON)
        if i:
            s.post(x, z + i, y - 2, y, IRON)
            s.lamp(x, y + 1, z + i)
            s.clear(end, z + i, deck + 1, deck + 3)
    # The brass sill and upper frame remain fixed clear of the moving barrel.
    for i in (-1, 1):
        s.post(x, z + i, deck + 1, y - 3, OAK)
        s.beam((x, y - 5, z + i), (x + 5, y, z + i), OAK)
        s.beam((x, y, z + i), (x + length - 2, y, z + i), OAK)
        s.put(x + length - 2, y + 1, z + i, GOLD)


def clock_face(s, x, y, z):
    """Two independent hands on parallel sail planes. The bearing reads world time."""
    for i, j in disk(6):
        for k in (-1, -2):
            s.clear(x + i, z + k, y + j, y + j)
    # The wheel sits in the wall above the nave. The old lantern hangs from its underside.
    s.box(x - 2, x + 2, y - 3, y - 3, z, z + 5, IRON)
    for i in (-2, 2):
        s.beam((x + i, y - 7, z), (x + i, y - 3, z + 5), OAK)
        s.lamp(x + i, y - 4, z + 5)
    source(s, x, y, z + 3)
    for k in (1, 2):
        axle(s, x, y, z + k)
    s.put(x, y, z, CREATE + "clockwork_bearing", facing="north")
    # Different silhouettes and colours keep the minute hand legible as they cross.
    for depth, length, color in ((1, 4, "red"), (2, 6, "black")):
        plane = z - depth
        s.put(x, y, plane, GOLD if depth == 1 else SUN)
        for j in range(1, length + 1):
            cloth = "yellow" if j == length else color
            s.put(x, y + j, plane, CREATE + cloth + "_sail", facing="north")
        s.put(x, y - 1, plane, CREATE + "sail_frame", facing="north")
        if depth == 1:
            for i in (-1, 1):
                s.put(x + i, y + 2, plane, CREATE + "red_sail", facing="north")


def sluice(s, z):
    """The four-pole sticky piston retracts a three by four bank of chassis into a lintel pocket."""
    for x in range(-4, 12):
        for i in range(-3, 3):
            if i == 0 or (abs(i) == 1 and x not in (4, 5, 6, 7)):
                s.put(x, 0, z + i, WAVE if x == 0 else DARK)
            s.clear(x, z + i, 1, 5)
            if abs(i) < 2:
                s.put(x, 5, z + i, RIB if abs(x) % 3 == 0 else GREEN)
                s.put(x, 6, z + i, BRONZE)
    for x in (-3, 2, 10):
        for side in (-1, 1):
            s.post(x, z + side, 1, 5, RIB)
            s.put(x, 3, z + side, SEA)
    s.post(-3, z, 1, 4, IRON)
    s.post(-2, z, 1, 4, BRONZE)
    for x in (-1, 0, 1):
        for y in range(1, 5):
            s.put(x, y, z, CREATE + "linear_chassis", axis="z", sticky_top="false", sticky_bottom="true")
            face = RIB if x else WAVE
            if y in (1, 4):
                face = BRONZE if x else SEA
            s.put(x, y, z - 1, face)
    # The front veneer travels with the chassis. Recess the windows by one
    # more block so the entire decorated face clears the side pocket.
    s.clear(2, z - 1, 1, 4)
    s.post(2, z - 3, 1, 5, RIB)
    s.put(2, 3, z - 3, SEA)
    # The handle faces the open sea. Clockwise retracts in every horizontal rotation.
    s.put(
        6,
        2,
        z,
        CREATE + "sticky_mechanical_piston",
        facing="west",
        state="extended",
        axis_along_first="false",
    )
    s.components[s.key(6, 2, z)] = ExtendedPiston(4)
    s.put(6, 1, z, IRON)
    crank(s, 6, 2, z - 1, "north")
    for x in (3, 4, 5):
        s.put(x, 2, z, CREATE + "piston_extension_pole", facing="west", waterlogged="true")
    s.put(2, 2, z, CREATE + "mechanical_piston_head", facing="west", type="sticky", waterlogged="true")
    # Light strips show the clearance for the retracted gate. There are no blocks in its path.
    for i in (-1, 1):
        s.post(8, z + i, 1, 4, RIB)
        s.put(6, 4, z + i, WAVE)
        s.put(6, 5, z + i, SEA)
        s.put(0, 5, z + i, SEA)
        pane = z - 3 if i < 0 else z + 1
        s.box(3, 5, 1, 4, pane, pane, "cyan_stained_glass")
        s.box(2, 5, 5, 5, pane, z + i, BRONZE)
    s.clear(6, z - 3, 1, 4)
    s.clear(6, z - 2, 1, 4)
