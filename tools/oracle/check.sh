#!/usr/bin/env bash
# Freshness check: rebuilds the oracle, regenerates every vector file and compares with testdata/,
# then replays the extracted upstream vectors through the oracle. Needs g++, git, python3.
set -euo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
root="$(cd "$here/../.." && pwd)"
tmp="$root/build/oracle/check"
up="$root/build/oracle/upstream"

"$here/build.sh"
rm -rf "$tmp" && mkdir -p "$tmp"
cd "$here"
python3 gen_commands.py "$up/src/CalcManager/Command.h" "$tmp/commands.tsv"
python3 extract_upstream.py "$up" "$root/testdata/commands.tsv" "$tmp/upstream-manager.tsv" "$tmp/upstream-manager-exclusions.tsv"
python3 generate.py "$tmp/oracle-generated.tsv"
python3 gen_ratpack.py --out "$tmp"
python3 gen_engine.py "$tmp"
python3 gen_managerops.py "$tmp/manager-ops.tsv"
python3 gen_memhist.py "$tmp"
python3 gen_locale.py "$tmp"
python3 gen_session.py "$tmp"
python3 extract_paste.py "$up" "$tmp/paste-upstream.tsv"
python3 gen_pastecases.py "$tmp/paste-cases.tsv"
python3 gen_randomfixed.py "$root/build/oracle/fixed-helper" "$tmp/random-fixed.tsv"
python3 gen_ratconst.py "$up/src/CalcManager/Ratpack/ratconst.h" "$tmp/RatConstTable.kt"
python3 gen_commandsk.py "$up/src/CalcManager/Header Files/CCommand.h" "$root/testdata/commands.tsv" "$tmp/Commands.kt"
python3 gen_units_vectors.py "$up" "$root/build/oracle/oracle-units" "$tmp"
python3 gen_enginestrings.py "$up/src/CalcManager/Header Files/EngineStrings.h" "$up/src/Calculator/Resources/en-US/CEngineStrings.resw" "$tmp/EngineStrings.kt"

status=0
generated="commands.tsv upstream-manager.tsv upstream-manager-exclusions.tsv oracle-generated.tsv $(cd "$tmp" && ls ratpack-*.tsv engine-*.tsv) random-fixed.tsv manager-ops.tsv memory-history.tsv session-vectors.tsv session-programmer-vectors.tsv paste-upstream.tsv paste-cases.tsv units-table.tsv units-vectors.tsv"
for f in $generated; do
  if ! diff -u "$root/testdata/$f" "$tmp/$f" > "$tmp/$f.diff"; then
    echo "STALE: testdata/$f differs from a fresh run (vector ids are at the start of the changed lines):" >&2
    head -n 40 "$tmp/$f.diff" >&2
    status=1
  fi
done
ratconst="$root/calc-core/src/main/kotlin/com/even/calculator/calccore/ratpack/RatConstTable.kt"
if ! diff -u "$ratconst" "$tmp/RatConstTable.kt" > "$tmp/RatConstTable.kt.diff"; then
  echo "STALE: RatConstTable.kt differs from a fresh run of gen_ratconst.py" >&2
  head -n 40 "$tmp/RatConstTable.kt.diff" >&2
  status=1
fi
unittable="$root/calc-units/src/main/kotlin/com/even/calculator/calcunits/UnitTable.kt"
python3 "$here/gen_units.py" "$up" kotlin "$tmp/UnitTable.kt"
if ! diff -u "$unittable" "$tmp/UnitTable.kt" > "$tmp/UnitTable.kt.diff"; then
  echo "STALE: UnitTable.kt differs from a fresh run of gen_units.py" >&2
  head -n 40 "$tmp/UnitTable.kt.diff" >&2
  status=1
fi
engdir="$root/calc-core/src/main/kotlin/com/even/calculator/calccore/engine"
for f in Commands.kt EngineStrings.kt; do
  if ! diff -u "$engdir/$f" "$tmp/$f" > "$tmp/$f.diff"; then
    echo "STALE: $f differs from a fresh run of its generator" >&2
    head -n 40 "$tmp/$f.diff" >&2
    status=1
  fi
done
python3 replay.py || status=1
[ "$status" -eq 0 ] && echo "oracle check passed"
exit "$status"
