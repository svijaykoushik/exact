#!/usr/bin/env python3
"""Replays extracted upstream vectors through the oracle with exact comparison.

Usage: replay.py [vectors.tsv [exclusions.tsv]]   (defaults: testdata/upstream-manager*.tsv)
Exit status is non-zero on any mismatch not listed in testdata/oracle-known-differences.tsv.
"""
import os
import sys
import oraclerun
import vectorfile as vf

T = os.path.join(oraclerun.ROOT, "testdata")


def main(vec, excl, known):
    vectors = vf.read(vec)
    ids = {v["id"] for v in vectors}
    allowed = {}
    if os.path.exists(known):
        for line in open(known, encoding="utf-8"):
            if line.strip() and not line.startswith("#"):
                cells = line.rstrip("\n").split("\t")
                if len(cells) != 2 or not cells[1].strip():
                    raise SystemExit("known-differences line needs id TAB reason: %r" % line)
                if cells[0] not in ids:
                    raise SystemExit("known difference for unknown vector %s" % cells[0])
                allowed[cells[0]] = cells[1]
    results = oraclerun.run(vectors)
    bad, tolerated = [], []
    for v, (primary, expr, err) in zip(vectors, results):
        problems = []
        if primary != v["primary"]:
            problems.append("primary expected %r, oracle %r" % (v["primary"], primary))
        if v["expression"] != vf.NOT_ASSERTED and expr != v["expression"]:
            problems.append("expression expected %r, oracle %r" % (v["expression"], expr))
        if v["error"] != vf.NOT_ASSERTED and err != v["error"]:
            problems.append("error expected %s, oracle %s" % (v["error"], err))
        if problems:
            (tolerated if v["id"] in allowed else bad).append((v["id"], problems))
    print("vectors=%d match=%d known-differences=%d mismatches=%d"
          % (len(vectors), len(vectors) - len(bad) - len(tolerated), len(tolerated), len(bad)))
    if os.path.exists(excl):
        ex = [l for l in open(excl, encoding="utf-8") if l.strip() and not l.startswith("#")]
        print("excluded upstream calls (%d):" % len(ex))
        for l in ex:
            print("  " + l.rstrip("\n"))
    for vid, ps in tolerated:
        print("KNOWN %s (%s): %s" % (vid, allowed[vid], "; ".join(ps)))
    for vid, ps in bad:
        print("MISMATCH %s: %s" % (vid, "; ".join(ps)))
    return 1 if bad else 0


if __name__ == "__main__":
    a = sys.argv[1:]
    sys.exit(main(a[0] if a else os.path.join(T, "upstream-manager.tsv"),
                  a[1] if len(a) > 1 else os.path.join(T, "upstream-manager-exclusions.tsv"),
                  os.path.join(T, "oracle-known-differences.tsv")))
