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
