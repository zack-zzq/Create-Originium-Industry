"""Check landmarks before encoding. Never assume air beyond a carved passage."""
from collections import deque
from .site import SEA_GUARDS, SHORE_GUARDS

GUARDS = SEA_GUARDS | SHORE_GUARDS


def audit(site):
    def positions():
        for (x, y, z), record in site.markers.items():
            yield (x-site.rx, y-2, z-site.rz), record.kind
    special = dict(positions())
    targets = {pos for pos, kind in special.items() if kind in ("survey", "archive", "cache", "locker")}
    for (x, y, z), block in site.blocks.items():
        name = block["Name"].split(":")[1]
        pos = x-site.rx, y-2, z-site.rz
        if name in ("bell", "aegir_air_grate", "aegir_pressure_switch", "hand_crank"):
            targets.add(pos)
        if name in ("red_wall_banner", "stone_button") and site.at(*pos[:2], pos[2]+1) in (None, "water", "air"):
            raise ValueError(f"{site.name}: missing backing at {pos}")
        if name == "bell" and site.at(pos[0], pos[1]-1, pos[2]) in (None, "water", "air"):
            raise ValueError(f"{site.name}: missing bell support at {pos}")

    # A cargo marker starts overhead. Its destination is one block above the landing.
    for (x, y, z), kind in special.items():
        if kind != "cargo":
            continue
        if site.at(x, y+1, z) != "rope_pulley":
            raise ValueError(f"{site.name}: no pulley above cargo")
        deck = y-1
        while deck > 0 and site.at(x, deck, z) == "air":
            deck -= 1
        if site.at(x, deck, z) != "industrial_iron_block" or y-deck < 6:
            raise ValueError(f"{site.name}: obstructed cargo route")
        targets.add((x, deck+1, z))

    def open_at(x, y, z):
        if special.get((x, y, z)) in GUARDS:
            return True
        return site.at(x, y, z) == site.empty()

    def passable(x, y, z):
        if not open_at(x, y, z) or not open_at(x, y+1, z):
            return False
        if site.sea:
            return True
        return site.at(x, y-1, z) not in (None, "air", "water", "chain", "red_wall_banner",
                                          "stone_button", "lightning_rod", "lantern", "bell", "structure_block")

    if site.sea:
        # A swimmer must have an open descent from above the entire roof line.
        start = site.entry
        x, y, z = start
        if any(site.at(x, k, z) not in ("water", None) for k in range(y, site.height+1)):
            raise ValueError(f"{site.name}: sealed entry")
    else:
        stairs = sorted(p for p, k in special.items() if k == "step_2")
        x, _, z = stairs[len(stairs)//2]
        start = x, 1, z+2
    if not passable(*start):
        raise ValueError(f"{site.name}: blocked approach at {start}")
    reached, queue = {start}, deque([start])
    while queue:
        x, y, z = queue.popleft()
        neighbors = ((x+1, z), (x-1, z), (x, z+1), (x, z-1))
        if site.sea:
            options = [(x, y-1, z), (x, y+1, z)] + [(a, y, b) for a, b in neighbors]
        else:
            options = [(a, y, b) for a, b in neighbors]
            if open_at(x, y+2, z):
                options.extend((a, y+1, b) for a, b in neighbors)
            options.extend((a, y-1, b) for a, b in neighbors if open_at(a, y+1, b))
        for q in options:
            if q not in reached and passable(*q):
                reached.add(q)
                queue.append(q)
    for pos, kind in special.items():
        if kind in GUARDS and pos not in reached:
            raise ValueError(f"{site.name}: {kind} patrol isolated at {pos}")
    # Require a reachable position alongside the target, even if the client could interact from farther.
    for x, y, z in sorted(targets):
        if not any((x+i, y+j, z+k) in reached for i, k in ((1, 0), (-1, 0), (0, 1), (0, -1), (0, 0))
                   for j in (-1, 0, 1)):
            raise ValueError(f"{site.name}: no route from {start} to {(x, y, z)}. "
                             f"Reached Y {max(p[1] for p in reached)}")
    return reached
