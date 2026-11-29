#!/usr/bin/env bash
set -euo pipefail

JAR="app/src/main/assets/monsterhunter/mhi_9.jar"
SP="app/src/main/assets/monsterhunter/mhi_9.sp"
OUT="build/monsterhunter-analysis"
mkdir -p "$OUT"

test -s "$JAR"
test -s "$SP"

{
  echo "Monster Hunter DoJa archive inventory"
  echo "JAR bytes: $(wc -c < "$JAR")"
  echo "SP bytes: $(wc -c < "$SP")"
  echo
  echo "=== ZIP entries ==="
  jar tf "$JAR"
} > "$OUT/archive-inventory.txt"

for cls in main a b c d; do
  echo "Disassembling $cls.class"
  javap -classpath "$JAR" -p -c -constants "$cls" > "$OUT/$cls.javap.txt" 2>&1 || true
done

{
  echo "=== Resource file identification ==="
  file "$JAR" "$SP"
  echo
  echo "=== SP header ==="
  xxd -g 1 -l 256 "$SP"
  echo
  echo "=== SP printable strings ==="
  strings -n 4 "$SP" | head -n 200 || true
  echo
  for entry in enemy.dat exceldata.dat hitdata.dat idata.dat map.dat mons.dat pal.dat sozai.dat sset.dat syokibugu tdata.dat; do
    echo "=== $entry ==="
    unzip -p "$JAR" "$entry" | head -c 128 | xxd -g 1
    echo "Uncompressed bytes: $(unzip -p "$JAR" "$entry" | wc -c)"
  done
} > "$OUT/resource-probes.txt"

python3 tools/inspect-monsterhunter-resources.py "$JAR" "$SP" "$OUT"

echo "Analysis written to $OUT"
