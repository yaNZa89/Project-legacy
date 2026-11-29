#!/usr/bin/env python3
"""Inspect nested ZIP-style resource bundles embedded in Monster Hunter DoJa files."""
import io
import os
import re
import sys
import zipfile
from pathlib import Path

jar_path, sp_path, out_path = map(Path, sys.argv[1:4])
out = out_path / "extracted"
out.mkdir(parents=True, exist_ok=True)
manifest = []

def safe_name(name):
    return re.sub(r"[^A-Za-z0-9._/-]+", "_", name).replace("../", "")


def find_gif_end(data, start):
    p = start + 6
    if p + 7 > len(data):
        return None
    flags = data[p + 4]
    p += 7
    if flags & 0x80:
        p += 3 * (1 << ((flags & 7) + 1))
    while p < len(data):
        marker = data[p]
        p += 1
        if marker == 0x3B:
            return p
        if marker == 0x21:
            if p >= len(data):
                return None
            p += 1
            while p < len(data):
                size = data[p]
                p += 1
                if size == 0:
                    break
                p += size
        elif marker == 0x2C:
            if p + 9 > len(data):
                return None
            flags = data[p + 8]
            p += 9
            if flags & 0x80:
                p += 3 * (1 << ((flags & 7) + 1))
            if p >= len(data):
                return None
            p += 1
            while p < len(data):
                size = data[p]
                p += 1
                if size == 0:
                    break
                p += size
        else:
            return None
    return None


def extract_gif_stream(label, payload):
    starts = [m.start() for m in re.finditer(b"GIF8[79]a", payload)]
    if not starts:
        return 0
    folder = out / "images"
    folder.mkdir(parents=True, exist_ok=True)
    count = 0
    for start in starts:
        end = find_gif_end(payload, start)
        if end is None:
            manifest.append(f"  GIF parse failed at byte {start}")
            continue
        target = folder / ("%02d.gif" % count)
        target.write_bytes(payload[start:end])
        try:
            from PIL import Image
            with Image.open(io.BytesIO(payload[start:end])) as image:
                dimensions = "%dx%d" % (image.width, image.height)
        except Exception:
            dimensions = "unknown dimensions"
        manifest.append("  image[%02d] %s, %d bytes" % (count, dimensions, end-start))
        count += 1
    manifest.append("[%s] extracted %d GIF images" % (label, count))
    return count

def extract_indexed_bank(label, payload):
    if len(payload) < 1:
        return 0
    count = payload[0]
    table_end = 1 + count * 2
    if table_end > len(payload):
        return 0
    lengths = [int.from_bytes(payload[1 + i * 2:3 + i * 2], "little")
               for i in range(count)]
    if table_end + sum(lengths) != len(payload):
        manifest.append("[%s] indexed bank layout did not validate" % label)
        return 0
    folder = out / safe_name(label + "_records")
    folder.mkdir(parents=True, exist_ok=True)
    cursor = table_end
    for index, size in enumerate(lengths):
        record = payload[cursor:cursor + size]
        (folder / ("%03d.bin" % index)).write_bytes(record)
        manifest.append("[%s] record[%03d] offset=%d size=%d magic=%s" %
                        (label, index, cursor, size, record[:8].hex()))
        cursor += size
    manifest.append("[%s] validated %d indexed records" % (label, count))
    return count


def inspect_bundle(label, payload):
    try:
        zf = zipfile.ZipFile(io.BytesIO(payload))
        infos = zf.infolist()
        if not infos:
            return 0
        manifest.append(f"[{label}] {len(infos)} embedded files")
        folder = out / safe_name(label)
        folder.mkdir(parents=True, exist_ok=True)
        count = 0
        for info in infos:
            name = safe_name(info.filename)
            manifest.append(f"  {name}\t{info.file_size} bytes")
            if info.is_dir():
                continue
            target = folder / Path(name).name
            target.write_bytes(zf.read(info))
            count += 1
        return count
    except (zipfile.BadZipFile, OSError, RuntimeError, ValueError):
        return 0

with zipfile.ZipFile(jar_path) as jar:
    for name in jar.namelist():
        data = jar.read(name)
        if name == "idata.dat":
            extract_gif_stream(name, data)
        if name in ("enemy.dat", "pal.dat"):
            extract_indexed_bank(name, data)
        if name.lower().endswith((".dat",)) or name == "syokibugu":
            inspect_bundle(name, data)

sp_data = sp_path.read_bytes()
sp_count = inspect_bundle("mhi_9.sp", sp_data)
if not sp_count:
    # Some DoJa SP wrappers place a small binary header before the ZIP stream.
    for offset in (i for i in range(len(sp_data)) if sp_data.startswith(b"PK\\x03\\x04", i)):
        if inspect_bundle(f"mhi_9.sp_at_{offset}", sp_data[offset:]):
            break

(out_path / "embedded-assets.txt").write_text(
    "Embedded Monster Hunter asset inventory\n"
    f"SP bytes: {len(sp_data)}\n"
    + "\n".join(manifest) + "\n",
    encoding="utf-8"
)
print(f"Embedded asset extraction complete: {sum(1 for p in out.rglob('*') if p.is_file())} files")
