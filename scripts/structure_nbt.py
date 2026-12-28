"""Deterministic structure writer for Ponder, survival examples and coastal ruins."""
from __future__ import annotations

import io
import struct
from typing import NamedTuple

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

    def bool_named(self, name: str, value: bool) -> None:
        self.named(TAG_BYTE, name)
        self.buf.write(struct.pack(">?", value))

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

    def int_array(self, name: str, values: Pos) -> None:
        self.named(TAG_INT_ARRAY, name)
        self.buf.write(struct.pack(">iiii", 3, *values))

    def offset(self, name: str, target: Pos, origin: Pos) -> None:
        self.int_array(name, tuple(a - b for a, b in zip(target, origin)))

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


Pos = tuple[int, int, int]


class DisplayLink(NamedTuple):
    source: str
    label: str
    target: Pos

    def write(self, w: NbtWriter, pos: Pos) -> None:
        # Only link settings travel with the example. All machine inventories start empty.
        w.compound_start("nbt")
        w.string_named("id", "create:display_link")
        w.offset("TargetOffset", self.target, pos)
        w.int_named("TargetLine", 0)
        w.compound_start("Source")
        w.string_named("Id", "create_originium_industry:" + self.source)
        w.string_named("Label", self.label)
        w.end()
        w.end()


class RecipeFilter(NamedTuple):
    item: str
    machine: str = "basin"

    def write(self, w: NbtWriter, pos: Pos) -> None:
        w.compound_start("nbt")
        w.string_named("id", "create:" + self.machine)
        w.compound_start("Filter")
        w.string_named("id", self.item)
        w.int_named("count", 1)
        w.end()
        w.end()


class StockThreshold(NamedTuple):
    low: int
    high: int
    inverted: bool = False

    def write(self, w: NbtWriter, pos: Pos) -> None:
        w.compound_start("nbt")
        w.string_named("id", "create:stockpile_switch")
        w.int_named("OffBelowAmount", self.low)
        w.int_named("OnAboveAmount", self.high)
        if self.inverted:
            w.bool_named("Inverted", True)
        w.end()


class CoreDrive(NamedTuple):
    """A core needs a block entity before Create transforms the placed schematic."""
    reversed: bool = False

    def write(self, w: NbtWriter, pos: Pos) -> None:
        w.compound_start("nbt")
        w.string_named("id", "create_originium_industry:originium_power_core")
        w.bool_named("Reversed", self.reversed)
        w.end()


class EastboundBelt(NamedTuple):
    """Horizontal belt run. The cannon needs the length even on an end printed first."""
    start: Pos
    end: Pos

    def accepts(self, pos: Pos, state: dict, settings: dict[Pos, Setting]) -> bool:
        first, last = self.start[0], self.end[0]
        props = state["Properties"]
        if (not first < last or not first <= pos[0] <= last or pos[1:] != self.start[1:]
                or pos[1:] != self.end[1:] or props.get("facing") != "east" or props.get("slope") != "horizontal"):
            return False
        if pos == self.start:
            return props.get("part") == "start" and all(
                settings.get((x, pos[1], pos[2])) == self for x in range(first + 1, last + 1))
        if settings.get(self.start) != self:
            return False
        if pos == self.end:
            return props.get("part") == "end"
        return props.get("part") in {"middle", "pulley"}

    def write(self, w: NbtWriter, pos: Pos) -> None:
        w.compound_start("nbt")
        w.string_named("id", "create:belt")
        w.int_named("Length", self.end[0] - self.start[0] + 1)
        w.int_named("Index", pos[0] - self.start[0])
        if pos == self.start:
            w.bool_named("IsController", True)
        else:
            w.int_array("Controller", self.start)
        w.end()


class ArmRoute(NamedTuple):
    pickups: tuple[Pos, ...]
    deposits: tuple[Pos, ...]
    pickup_type: str = "basin"
    deposit_type: str = "basin"

    def write(self, w: NbtWriter, pos: Pos) -> None:
        w.compound_start("nbt")
        w.string_named("id", "create:mechanical_arm")
        w.list_start("InteractionPoints", TAG_COMPOUND, len(self.pickups) + len(self.deposits))
        for mode, kind, points in (("TAKE", self.pickup_type, self.pickups),
                                   ("DEPOSIT", self.deposit_type, self.deposits)):
            for target in points:
                w.string_named("Type", "create:" + kind)
                w.string_named("Mode", mode)
                w.offset("Pos", target, pos)
                w.end()
        w.end()


def matches_deposit(state: dict, kind: str) -> bool:
    if kind == "funnel":
        return (state["Name"] in {"create:andesite_funnel", "create:brass_funnel"}
                and state.get("Properties", {}).get("extracting") == "false")
    return kind == "basin" and state["Name"] == "create:basin"


class WallBanner(NamedTuple):
    pattern: str
    dye: str

    def write(self, w: NbtWriter, pos: Pos) -> None:
        w.compound_start("nbt")
        w.string_named("id", "minecraft:banner")
        w.list_start("patterns", TAG_COMPOUND, 1)
        w.string_named("pattern", self.pattern)
        w.string_named("color", self.dye)
        w.end()
        w.end()


class ExtendedPiston(NamedTuple):
    length: int

    def write(self, w: NbtWriter, pos: Pos) -> None:
        # Create clamps velocity to this offset even before its first assembly.
        w.compound_start("nbt")
        w.string_named("id", "create:mechanical_piston")
        w.int_named("ExtensionLength", self.length)
        w.named(TAG_FLOAT, "Offset")
        w.buf.write(struct.pack(">f", self.length))
        w.end()


class DataMarker(NamedTuple):
    kind: str

    def write(self, w: NbtWriter, pos: Pos) -> None:
        w.compound_start("nbt")
        w.string_named("id", "minecraft:structure_block")
        w.string_named("mode", "DATA")
        w.string_named("metadata", self.kind)
        w.end()


Setting = DisplayLink | RecipeFilter | ArmRoute | StockThreshold | EastboundBelt | CoreDrive | DataMarker | WallBanner | ExtendedPiston


def encode_structure(name: str, size: Pos, parts: list[tuple[Pos, dict]],
                     settings: dict[Pos, Setting] | None = None) -> bytes:
    palette = []
    blocks = {}
    for pos, state in parts:
        if len(pos) != 3 or pos in blocks or not all(0 <= p < n for p, n in zip(pos, size)):
            raise ValueError(f"{name}: invalid or occupied position {pos}")
        if state not in palette:
            palette.append(state)
        blocks[pos] = palette.index(state)

    settings = settings or {}
    for pos, state in blocks.items():
        if palette[state]["Name"] == "create:belt" and not isinstance(settings.get(pos), EastboundBelt):
            raise ValueError(f"{name}: belt without a run at {pos}")
    for pos, data in settings.items():
        if pos not in blocks:
            raise ValueError(f"{name}: settings without a block at {pos}")
        block = palette[blocks[pos]]["Name"]
        if isinstance(data, WallBanner):
            valid = block.endswith("_wall_banner") and ":" in data.pattern and bool(data.dye)
        elif isinstance(data, ExtendedPiston):
            valid = (block == "create:sticky_mechanical_piston" and data.length > 0
                     and palette[blocks[pos]].get("Properties", {}).get("state") == "extended")
        elif isinstance(data, DataMarker):
            valid = block == "minecraft:structure_block" and bool(data.kind)
        elif isinstance(data, DisplayLink):
            valid = block == "create:display_link" and data.target in blocks
        elif isinstance(data, StockThreshold):
            valid = block == "create:stockpile_switch" and 0 <= data.low < data.high
        elif isinstance(data, CoreDrive):
            valid = block == "create_originium_industry:originium_power_core"
        elif isinstance(data, EastboundBelt):
            valid = block == "create:belt" and data.accepts(pos, palette[blocks[pos]], settings)
        elif isinstance(data, ArmRoute):
            points = (*data.pickups, *data.deposits)
            valid = (block == "create:mechanical_arm" and data.pickups and data.deposits
                     and len(set(points)) == len(points) and all(p in blocks for p in points)
                     and data.pickup_type in {"basin", "depot"}
                     and all(palette[blocks[p]]["Name"] == "create:" + data.pickup_type for p in data.pickups)
                     and all(matches_deposit(palette[blocks[p]], data.deposit_type) for p in data.deposits))
        else:
            valid = (block, data.machine) in {("create:basin", "basin"), ("create:brass_funnel", "funnel")}
        if not valid:
            raise ValueError(f"{name}: invalid settings at {pos} for {block}: {data}")

    w = NbtWriter()
    w.compound_start("")
    w.int_list("size", list(size))
    w.list_start("entities", TAG_COMPOUND, 0)

    w.list_start("blocks", TAG_COMPOUND, len(blocks))
    for pos, state in blocks.items():
        def write_block(pos=pos, state=state) -> None:
            w.int_list("pos", list(pos))
            w.int_named("state", state)
            if pos in settings:
                settings[pos].write(w, pos)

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


def coi(block: str, **properties: str) -> dict:
    return palette_entry("create_originium_industry:originium_" + block, properties)


def create(block: str, **properties: str) -> dict:
    return palette_entry("create:" + block, properties)
