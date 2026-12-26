#!/usr/bin/env python3
"""Write gzip-compressed structure NBTs for Ponder scenes (MC 1.21.1)."""
from __future__ import annotations

import argparse
import gzip
import io
import struct
from pathlib import Path

TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12

DATA_VERSION = 3955  # Minecraft 1.21.1


def parse_named_nbt(data: bytes) -> dict:
    """Read a root named compound. Raises if the payload is truncated."""
    return _NbtReader(data).named()[2]


class _NbtReader:
    def __init__(self, data: bytes) -> None:
        self.data = data
        self.i = 0

    def _need(self, n: int) -> None:
        if self.i + n > len(self.data):
            raise EOFError(f"truncated NBT: need {n} byte(s) at {self.i}/{len(self.data)}")

    def u8(self) -> int:
        self._need(1)
        b = self.data[self.i]
        self.i += 1
        return b

    def u16(self) -> int:
        self._need(2)
        v = struct.unpack_from(">H", self.data, self.i)[0]
        self.i += 2
        return v

    def i32(self) -> int:
        self._need(4)
        v = struct.unpack_from(">i", self.data, self.i)[0]
        self.i += 4
        return v

    def i64(self) -> int:
        self._need(8)
        v = struct.unpack_from(">q", self.data, self.i)[0]
        self.i += 8
        return v

    def f32(self) -> float:
        self._need(4)
        v = struct.unpack_from(">f", self.data, self.i)[0]
        self.i += 4
        return v

    def f64(self) -> float:
        self._need(8)
        v = struct.unpack_from(">d", self.data, self.i)[0]
        self.i += 8
        return v

    def string(self) -> str:
        n = self.u16()
        self._need(n)
        s = self.data[self.i : self.i + n].decode("utf-8")
        self.i += n
        return s

    def payload(self, tag: int):
        if tag == TAG_END:
            return None
        if tag == TAG_BYTE:
            return self.u8()
        if tag == TAG_SHORT:
            self._need(2)
            v = struct.unpack_from(">h", self.data, self.i)[0]
            self.i += 2
            return v
        if tag == TAG_INT:
            return self.i32()
        if tag == TAG_LONG:
            return self.i64()
        if tag == TAG_FLOAT:
            return self.f32()
        if tag == TAG_DOUBLE:
            return self.f64()
        if tag == TAG_BYTE_ARRAY:
            n = self.i32()
            self._need(n)
            self.i += n
            return n
        if tag == TAG_STRING:
            return self.string()
        if tag == TAG_LIST:
            child = self.u8()
            n = self.i32()
            return [self.payload(child) for _ in range(n)]
        if tag == TAG_COMPOUND:
            out: dict = {}
            while True:
                child = self.u8()
                if child == TAG_END:
                    return out
                name = self.string()
                out[name] = self.payload(child)
        if tag == TAG_INT_ARRAY:
            n = self.i32()
            self._need(4 * n)
            self.i += 4 * n
            return n
        if tag == TAG_LONG_ARRAY:
            n = self.i32()
            self._need(8 * n)
            self.i += 8 * n
            return n
        raise ValueError(f"unsupported NBT tag {tag}")

    def named(self) -> tuple[int, str, object]:
        tag = self.u8()
        if tag == TAG_END:
            return tag, "", None
        name = self.string()
        return tag, name, self.payload(tag)


class NbtWriter:
    def __init__(self) -> None:
        self.buf = io.BytesIO()

    def raw(self) -> bytes:
        return self.buf.getvalue()

    def write_string(self, s: str) -> None:
        encoded = s.encode("utf-8")
        self.buf.write(struct.pack(">H", len(encoded)))
        self.buf.write(encoded)

    def named(self, tag: int, name: str) -> None:
        self.buf.write(bytes([tag]))
        self.write_string(name)

    def end(self) -> None:
        self.buf.write(bytes([TAG_END]))

    def int_named(self, name: str, value: int) -> None:
        self.named(TAG_INT, name)
        self.buf.write(struct.pack(">i", value))

    def string_named(self, name: str, value: str) -> None:
        self.named(TAG_STRING, name)
        self.write_string(value)

    def list_start(self, name: str, child: int, count: int) -> None:
        self.named(TAG_LIST, name)
        self.buf.write(bytes([child]))
        self.buf.write(struct.pack(">i", count))

    def compound_start(self, name: str) -> None:
        self.named(TAG_COMPOUND, name)

    def int_list(self, name: str, values: list[int]) -> None:
        self.list_start(name, TAG_INT, len(values))
        for v in values:
            self.buf.write(struct.pack(">i", v))

    def unnamed_compound(self, write_body) -> None:
        """Write one TAG_Compound list element.

        List payloads are anonymous: type+name are *not* repeated per element.
        Prefixing ``0x0A 0x00 0x00`` makes the first element swallow the rest of
        the file; Ponder's ``NbtIo.read`` then hits ``EOFException``.
        """
        write_body()
        self.end()


def palette_entry(name: str, props: dict[str, str] | None = None) -> dict:
    return {"Name": name, "Properties": props or {}}


def encode_structure(name: str, size: tuple[int, int, int], palette: list[dict],
                     blocks: list[tuple[tuple[int, int, int], int]]) -> bytes:
    w = NbtWriter()
    w.compound_start("")
    w.int_list("size", list(size))
    w.list_start("entities", TAG_COMPOUND, 0)

    w.list_start("blocks", TAG_COMPOUND, len(blocks))
    for pos, state in blocks:
        def write_block(pos=pos, state=state) -> None:
            w.int_list("pos", list(pos))
            w.int_named("state", state)

        w.unnamed_compound(write_block)

    w.list_start("palette", TAG_COMPOUND, len(palette))
    for entry in palette:
        def write_palette(entry=entry) -> None:
            w.string_named("Name", entry["Name"])
            props = entry.get("Properties") or {}
            if props:
                w.compound_start("Properties")
                for k, v in props.items():
                    w.string_named(k, v)
                w.end()

        w.unnamed_compound(write_palette)

    w.int_named("DataVersion", DATA_VERSION)
    w.end()

    raw = w.raw()
    parsed = parse_named_nbt(raw)
    if not isinstance(parsed, dict) or "size" not in parsed or "palette" not in parsed or "blocks" not in parsed:
        raise RuntimeError(f"generated NBT missing structure keys: {name}")
    if not parsed["blocks"] or "pos" not in parsed["blocks"][0] or "state" not in parsed["blocks"][0]:
        raise RuntimeError(f"block list elements must expose pos/state at the top level: {name}")
    if not parsed["palette"] or "Name" not in parsed["palette"][0]:
        raise RuntimeError(f"palette list elements must expose Name at the top level: {name}")

    return raw


SIZE = 7
ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/create_originium_industry/ponder"


def stage(name: str, parts: list[tuple[tuple[int, int, int], dict]]) -> tuple[str, bytes]:
    palette = []
    blocks = []
    positions = set()

    def add(pos: tuple[int, int, int], state: dict) -> None:
        x, y, z = pos
        if pos in positions or not (0 <= x < SIZE and 0 <= z < SIZE and y >= 0):
            raise ValueError(f"{name}: invalid or occupied position {pos}")
        positions.add(pos)
        if state not in palette:
            palette.append(state)
        blocks.append((pos, palette.index(state)))

    for x in range(SIZE):
        for z in range(SIZE):
            edges = int(x in (0, SIZE - 1)) + int(z in (0, SIZE - 1))
            tile = ("smooth_stone", "polished_andesite", "cut_copper")[edges]
            add((x, 0, z), palette_entry("minecraft:" + tile))

    for pos, state in parts:
        add(pos, state)
    height = max(y for x, y, z in positions) + 1
    return name, encode_structure(name, (SIZE, height, SIZE), palette, blocks)


def coi(block: str, **properties: str) -> dict:
    return palette_entry("create_originium_industry:originium_" + block, properties)


def create(block: str, **properties: str) -> dict:
    return palette_entry("create:" + block, properties)


def mixing_station():
    return [
        ((3, 1, 3), create("blaze_burner", blaze="kindled")),
        ((3, 2, 3), create("basin")),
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

    # Natural rock in front of the station. The mixer is revealed after harvesting.
    yield stage("crystal_clusters", [
        *mixing_station(),
        ((4, 1, 1), coi("dust_meter", facing="north", risk="high")),
        ((4, 1, 2), palette_entry("minecraft:andesite")),
        ((3, 1, 2), palette_entry("minecraft:stone")),
        ((3, 2, 2), coi("crystal_cluster", facing="up", waterlogged="false")),
        ((2, 1, 2), palette_entry("minecraft:grass_block", {"snowy": "false"})),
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
    yield stage("powered_tools", [
        ((4, 1, 2), create("depot")),
        ((2, 1, 2), create("depot")),
        ((4, 1, 4), palette_entry("create_originium_industry:deepslate_raw_originium_ore")),
        ((3, 1, 4), palette_entry("minecraft:deepslate")),
        ((2, 1, 4), palette_entry("minecraft:deepslate")),
        ((3, 1, 2), palette_entry("minecraft:anvil", {"facing": "north"})),
    ])


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="verify the packaged NBT without rewriting it")
    args = parser.parse_args()
    if not args.check:
        ROOT.mkdir(parents=True, exist_ok=True)
    expected = set()
    for name, raw in scenes():
        path = ROOT / f"{name}.nbt"
        if path in expected:
            raise ValueError(f"duplicate scene {name}")
        expected.add(path)
        if args.check:
            # Different zlib versions may compress the same NBT differently.
            if not path.is_file() or gzip.decompress(path.read_bytes()) != raw:
                raise SystemExit(f"Missing or stale {path}. Run python3 scripts/gen_ponder_schematics.py")
        else:
            with path.open("wb") as stream, gzip.GzipFile(filename="", fileobj=stream, mode="wb", mtime=0) as f:
                f.write(raw)
            print(f"wrote {path} ({path.stat().st_size} bytes)")
    extra = set(ROOT.glob("*.nbt")) - expected
    if args.check and extra:
        raise SystemExit(f"Untracked schematics in the Ponder directory: {sorted(extra)}")


if __name__ == "__main__":
    main()
