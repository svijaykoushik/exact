#!/usr/bin/env bash
# Builds the Microsoft Calculator engine on Linux as a test oracle. See tools/oracle/README.md.
# Output: build/oracle/oracle. Upstream files are never modified.
set -euo pipefail

here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd "$here/../.." && pwd)"
out="$root/build/oracle"
up="$out/upstream"
repo_url="https://github.com/microsoft/calculator"

missing=()
for tool in git g++ python3; do
  command -v "$tool" >/dev/null 2>&1 || missing+=("$tool")
done
if [ "${#missing[@]}" -gt 0 ]; then
  echo "error: missing prerequisite(s): ${missing[*]}" >&2
  exit 1
fi

pinned="$(sed -n 's/^ *Commit: *\([0-9a-f]\{40\}\) *$/\1/p' "$root/NOTICE" | head -n1)"
[ -n "$pinned" ] || { echo "error: no upstream commit found in NOTICE" >&2; exit 1; }

mkdir -p "$out"
if [ ! -d "$up/.git" ]; then
  git clone --quiet "$repo_url" "$up"
fi
git -C "$up" checkout --quiet --detach "$pinned" 2>/dev/null || {
  git -C "$up" fetch --quiet origin "$pinned" && git -C "$up" checkout --quiet --detach "$pinned"
} || true
actual="$(git -C "$up" rev-parse HEAD)"
if [ "$actual" != "$pinned" ]; then
  echo "error: upstream is at $actual but NOTICE pins $pinned" >&2
  exit 1
fi

m="$up/src/CalcManager"
sources=(
  "$m"/CEngine/*.cpp "$m"/Ratpack/*.cpp
  "$m/CalculatorManager.cpp" "$m/CalculatorHistory.cpp"
  "$m/ExpressionCommand.cpp" "$m/NumberFormattingUtils.cpp"
  "$m/UnitConverter.cpp"
)
# UnitConverter.cpp needs Windows ppltasks (currency refresh only); shim/ppltasks.h stands in for it.
mkdir -p "$out/obj"
flags=(-std=c++17 -O1 -include cmath -include string -include string_view -include sstream
       -I"$here/shim" -I"$m" -I"$m/Header Files" -I"$m/Ratpack")
printf '%s\n' "${sources[@]}" | xargs -P "$(nproc)" -I{} bash -c '
  f="$1"; shift; o="$0/obj/$(basename "$(dirname "$f")")_$(basename "$f" .cpp).o"
  g++ "$@" -c "$f" -o "$o"' "$out" {} "${flags[@]}" 2>&1 | grep -E "error" && exit 1 || true
ls "$out"/obj/*.o >/dev/null
g++ "${flags[@]}" -Wno-deprecated-declarations "$here/driver.cpp" "$out"/obj/*.o -o "$out/oracle"
g++ "${flags[@]}" -Wno-deprecated-declarations "$here/ratpack_driver.cpp" "$out"/obj/*.o -o "$out/oracle-ratpack"
g++ "${flags[@]}" -Wno-deprecated-declarations "$here/unit_driver.cpp" "$out"/obj/*.o -o "$out/oracle-units"
# Independent of upstream code: prints doubles as the engine's random command does (see gen_randomfixed.py).
g++ -std=c++17 -O1 "$here/fixed_helper.cpp" -o "$out/fixed-helper"

if [ -n "$(git -C "$up" status --porcelain)" ]; then
  echo "error: upstream tree was modified:" >&2
  git -C "$up" status --porcelain >&2
  exit 1
fi
echo "oracle built: $out/oracle, $out/oracle-ratpack, $out/oracle-units, $out/fixed-helper (upstream $actual)"
