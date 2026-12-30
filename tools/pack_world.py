"""Packs a saved world as a sample for `runPlaytest -Pworld` (samples/worlds/<name>/world.zip).

    python tools/pack_world.py <folder with world/ and saved.snbt> <samples/worlds/name>

Keeps only the land where the player left something: around their forges, their tombstones, the places on their map and
the guardians that fell, and wherever a ruin of this mod stands. The rest grows again from the seed when it is needed.
Leaves out what says nothing of the mod: backups, the icon, the statistics and the dimensions nobody has been to.
"""
import math
import re
import struct
import sys
import zipfile
import zlib
from pathlib import Path

SECTOR = 4096
AT_HOME = 3  # Chunks to each side of a forge: what is built near it is compared (WorldRecord.AROUND).
AROUND = 2  # And of any other place.
SKIP = {"session.lock", "icon.png", "level.dat_old"}


def read_nbt(data):
    """Just enough of it to look inside a chunk: compounds are dicts, everything else is a list or a number."""
    at = 0

    def take(form):
        nonlocal at
        size = struct.calcsize(form)
        value = struct.unpack_from(form, data, at)
        at += size
        return value[0]

    def text():
        nonlocal at
        size = take(">H")
        at += size
        return data[at - size:at].decode("utf-8", "replace")

    def many(form):
        size = take(">i")
        return [take(form) for _ in range(size)]

    def value(kind):
        if kind in (1, 2, 3, 4, 5, 6):
            return take(">" + "bhiqfd"[kind - 1])
        if kind == 7:
            return many(">b")
        if kind == 8:
            return text()
        if kind == 9:
            inner = take(">b")
            return [value(inner) for _ in range(take(">i"))]
        if kind == 10:
            found = {}
            while True:
                inner = take(">b")
                if inner == 0:
                    return found
                name = text()
                found[name] = value(inner)
        if kind == 11:
            return many(">i")
        if kind == 12:
            return many(">q")
        raise ValueError(f"tag {kind}")

    kind = take(">b")
    text()
    return value(kind)


def chunks(region):
    """(x, z, compressed bytes as they are, time) of each chunk of a region file."""
    data = region.read_bytes()
    if len(data) < 2 * SECTOR:
        return
    _, rx, rz, _ = region.name.split(".")
    for i in range(1024):
        where = struct.unpack_from(">I", data, 4 * i)[0]
        if where:
            start = (where >> 8) * SECTOR
            size = struct.unpack_from(">I", data, start)[0]
            yield (int(rx) * 32 + i % 32, int(rz) * 32 + i // 32, data[start:start + 4 + size],
                   struct.unpack_from(">I", data, SECTOR + 4 * i)[0])


def opened(raw):
    if raw[4] != 2:
        raise ValueError(f"a chunk packed in another way: {raw[4]}")
    return read_nbt(zlib.decompress(raw[5:]))


def rebuilt(kept):
    """A region file with these chunks and nothing between them. None without any."""
    if not kept:
        return None
    places, times, body = bytearray(SECTOR), bytearray(SECTOR), bytearray()
    for x, z, raw, time in kept:
        i = x % 32 + z % 32 * 32
        sectors = (len(raw) + SECTOR - 1) // SECTOR
        struct.pack_into(">I", places, 4 * i, (2 + len(body) // SECTOR) << 8 | sectors)
        struct.pack_into(">I", times, 4 * i, time)
        body += raw + bytes(sectors * SECTOR - len(raw))
    return bytes(places + times + body)


def wanted(record):
    """Chunks near what the record of the world (WorldRecord.java) names."""
    homes = [(int(x), int(z)) for x, z in re.findall(r'"minecraft:overworld (-?\d+) -?\d+ (-?\d+)"', record)]
    # Keys are in order: a tombstone has its yaw between y and z.
    points = [(math.floor(float(x)), math.floor(float(z))) for x, z in re.findall(
        r'\bx: (-?[\d.]+)d?,\s+y: -?[\d.]+d?,\s+(?:yaw: [^,]+,\s+)?z: (-?[\d.]+)', record)]
    for longs in re.findall(r"\[L;([^\]]*)\]", record):
        for each in re.findall(r"-?\d+", longs):
            packed = int(each)  # BlockPos.asLong: 26 bits of x, 26 of z and 12 of y.
            z = packed >> 12 & (1 << 26) - 1
            points.append((packed >> 38, z - (1 << 26) if z >= 1 << 25 else z))
    return {(x // 16 + i, z // 16 + j) for near, far in ((homes, AT_HOME), (points, AROUND)) for x, z in near
            for i in range(-far, far + 1) for j in range(-far, far + 1)}


def ours(chunk):
    structures = chunk.get("structures", {})
    return any(name.startswith("doomforge:") and there for name, there in structures.get("References", {}).items())


def pack(source, target):
    world = source / "world"
    record = (source / "saved.snbt").read_text("utf-8")
    keep = wanted(record)
    files = {}
    others = [world / "DIM-1", world / "DIM1", *world.glob("dimensions/*/*")]
    for dimension in [world] + [d for d in others if d.is_dir()]:
        land = {}
        for region in sorted(dimension.glob("region/*.mca")):
            for x, z, raw, time in chunks(region):
                chunk = opened(raw)
                here = dimension != world and any(s.get("block_states", {}).get("palette", [{}]) != [{"Name": "minecraft:air"}]
                                                  for s in chunk.get("sections", []) if "block_states" in s)
                if chunk.get("Status") == "minecraft:full" and (here or dimension == world and ((x, z) in keep or ours(chunk))):
                    land[x, z] = True
        for kind in ("region", "entities", "poi"):
            for region in sorted((dimension / kind).glob("*.mca")):
                data = rebuilt([c for c in chunks(region) if (c[0], c[1]) in land])
                if data:
                    files[region.relative_to(world).as_posix()] = data
        print(f"{dimension.name}: {len(land)} chunks")
    for file in sorted(world.rglob("*")):
        name = file.relative_to(world).as_posix()
        if (file.is_file() and file.suffix != ".mca" and file.name not in SKIP and not name.startswith("stats/")
                and not name.endswith("_old")):
            files[name] = file.read_bytes()
    target.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(target / "world.zip", "w", zipfile.ZIP_DEFLATED, compresslevel=9) as packed:
        for name in sorted(files):
            packed.writestr(zipfile.ZipInfo(name), files[name], zipfile.ZIP_DEFLATED, 9)  # No date: same world, same file.
    (target / "saved.snbt").write_text(record, "utf-8", newline="\n")
    print(f"{target / 'world.zip'}: {(target / 'world.zip').stat().st_size / 1e6:.2f} MB, {len(files)} files")


if __name__ == "__main__":
    pack(Path(sys.argv[1]), Path(sys.argv[2]))
