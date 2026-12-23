#!/usr/bin/env python3
"""Generates testdata/engine-locale-<name>.tsv: the engine run with other separator strings.

Usage: gen_locale.py [output directory]     (needs build/oracle/oracle; see tools/oracle/README.md)

One file per separator triple (see TRIPLES); the triple is declared in the file's "# separators:" header and is
passed to the oracle with --decimal, --thousand and --grouping. Each file holds curated sequences (digit entry past
the grouping thresholds, fractions, exponents, programmer radixes, memory strings, unary results) and seeded random
sequences from gen_engine.py's alphabets, one vector per key prefix, with callbacks and manager state.
The script replays a shuffled copy of every file in a fresh oracle process and fails on any difference.
Running it twice gives byte-identical files.
"""
import os
import random
import subprocess
import sys
import gen_engine as ge
import oraclerun
import vectorfile as vf

SEED = 20261222
RANDOM_SEQUENCES = 25    # per mode and file, each expanded to one vector per prefix
MAX_LEN = 9
TRIPLES = [
    ("comma", ",", ".", "3;0"),      # German style: comma decimal, dot grouping
    ("dot", ".", ",", "3;0"),        # the en-US values, to pin that a file with the declaration equals the default
    ("indian", ".", ",", "3;2;0"),   # secondary group size
    ("nogroup", ".", ",", "0;0"),    # no grouping
]


def digits(s):
    return ["Command%s" % c for c in s]


def curated():
    D = digits
    c = []
    A = lambda mode, toks: c.append((mode, toks))
    # digit entry past each grouping threshold, with and without a fraction
    for n in range(1, 11):
        A("basic", D("1234567890"[:n]))
        A("basic", D("123456789012"[:n]) + ["CommandPNT"] + D("45"))
    A("basic", ["CommandPNT"] + D("5"))
    A("basic", D("0") + ["CommandPNT"] + D("0001"))
    A("basic", D("1") + ["CommandPNT"])
    A("basic", D("12345") + ["CommandPNT", "CommandPNT"])
    A("basic", D("1234567") + ["CommandSIGN"])
    A("basic", D("1234567") + ["CommandBACK"] * 3)
    # results with fractions, large and small numbers
    for a, b in (("1", "3"), ("2", "3"), ("1000000", "7"), ("10000000", "3"), ("1", "8")):
        A("basic", D(a) + ["CommandDIV"] + D(b) + ["CommandEQU"])
    A("basic", D("999999") + ["CommandADD"] + D("1") + ["CommandEQU"])
    A("basic", D("9999999999999999") + ["CommandADD"] + D("1") + ["CommandEQU"])
    A("scientific", D("1") + ["CommandEXP"] + D("20"))
    A("scientific", D("1") + ["CommandPNT"] + D("5") + ["CommandEXP"] + D("5") + ["CommandEQU"])
    A("scientific", D("2") + ["CommandPWR"] + D("40") + ["CommandEQU"])
    A("scientific", D("1") + ["CommandDIV"] + D("7") + ["CommandEQU"])
    A("scientific", D("12345678") + ["CommandSQRT"])
    A("scientific", D("1234567") + ["CommandSQR"])
    A("scientific", ["CommandPI", "CommandMUL"] + D("1000000") + ["CommandEQU"])
    A("scientific", D("1") + ["CommandEXP"] + D("5") + ["CommandSIGN"] + ["CommandEQU"])
    A("scientific", D("123456789") + ["CommandFE"])
    # memory strings follow the separators too
    A("basic", D("1234567") + ["MemorizeNumber", "CommandCLEAR"] + D("89") + ["CommandPNT"] + D("5") + ["MemorizeNumber"])
    A("basic", D("1") + ["CommandDIV"] + D("3") + ["CommandEQU", "MemorizeNumber"])
    A("scientific", D("1234567") + ["MemorizeNumber", "MemorizedNumberLoad:0", "CommandADD"] + D("1") + ["CommandEQU"])
    # programmer: decimal uses the separators, the other radixes group with spaces
    A("programmer", D("1234567"))
    A("programmer", D("1234567") + ["MemorizeNumber"])
    A("programmer", D("1234567") + ["CommandHex"])
    A("programmer", D("1234567") + ["CommandBin"])
    A("programmer", D("1234567") + ["CommandOct"])
    A("programmer", D("1234567") + ["MemorizeNumber", "SetRadixHex", "SetRadixBinary", "SetRadixOctal", "SetRadixDecimal"])
    A("programmer", D("1234567") + ["CommandSIGN"])
    A("programmer", D("255") + ["CommandHex", "CommandA", "CommandB"])
    A("programmer", D("100") + ["CommandMUL"] + D("100000") + ["CommandEQU"])
    A("programmer", D("1") + ["CommandLSHF"] + D("40") + ["CommandEQU"])
    return c


def build(name, dec, thou, grp, commit):
    rng = random.Random("%d/locale/%s" % (SEED, name))
    plain = curated()
    prefix = []   # (id, mode, tokens)
    for i, (mode, toks) in enumerate(plain, 1):
        prefix.append(("locale/%s/curated/%d" % (name, i), mode, toks))
    seqs = []
    for mode in ("basic", "scientific", "programmer"):
        for i in range(1, RANDOM_SEQUENCES + 1):
            toks = ge.sequence(rng, mode, rng.randint(3, MAX_LEN))
            seqs.append((mode, i, toks))
    vectors = [{"id": vid, "mode": mode, "commands": toks} for vid, mode, toks in prefix]
    for mode, i, toks in seqs:
        for k in range(1, len(toks) + 1):
            vectors.append({"id": "locale/%s/%s/%d/%d" % (name, mode, i, k), "mode": mode, "commands": toks[:k]})
    seen, unique = set(), []
    for v in vectors:
        key = (v["mode"], tuple(v["commands"]))
        if key not in seen:
            seen.add(key)
            unique.append(v)
    results = run(unique, (dec, thou, grp), name)
    for v, (primary, expr, err, cb, state) in zip(unique, results):
        v.update(primary=primary, expression=expr, error=err, provenance="oracle " + commit, callbacks=cb, state=state)
    shuffled = list(unique)
    random.Random("%d/shuffle/%s" % (SEED, name)).shuffle(shuffled)
    again = run([{"mode": v["mode"], "commands": v["commands"]} for v in shuffled], (dec, thou, grp), name)
    for v, r in zip(shuffled, again):
        if tuple(r) != (v["primary"], v["expression"], v["error"], v["callbacks"], v["state"]):
            raise SystemExit("order dependence: %s %s: %r then %r" % (v["id"], " ".join(v["commands"]), (v["primary"], v["expression"], v["error"], v["callbacks"], v["state"]), tuple(r)))
    return unique


def run(vectors, seps, tag):
    out = []
    for i in range(0, len(vectors), 1500):
        chunk = vectors[i:i + 1500]
        try:
            out.extend(oraclerun.run(chunk, callbacks=True, state=True, timeout=300, separators=seps))
        except (subprocess.TimeoutExpired, SystemExit) as e:
            raise SystemExit("%s: oracle failed near %s: %s" % (tag, chunk[0].get("id", chunk[0]["commands"][:6]), e))
    return out


def main(outdir):
    commit = subprocess.check_output(["git", "-C", os.path.join(oraclerun.ROOT, "build", "oracle", "upstream"), "rev-parse", "HEAD"], text=True).strip()
    table = vf.load_commands(oraclerun.COMMANDS)
    ops = vf.load_ops(os.path.join(oraclerun.ROOT, "testdata", "manager-ops.tsv"))
    os.makedirs(outdir, exist_ok=True)
    for name, dec, thou, grp in TRIPLES:
        vectors = build(name, dec, thou, grp, commit)
        for v in vectors:
            for t in v["commands"]:
                vf.check_token(t, table, ops)
        header = [
            "Copyright (c) Microsoft Corporation. All rights reserved.",
            "Licensed under the MIT License.",
            "Derived from microsoft/calculator: results produced by running the upstream CalcManager engine and manager (src/CalcManager).",
            "Expectations generated by tools/oracle/gen_locale.py (seed %d) from the Microsoft oracle; do not edit." % SEED,
            vf.separators_line(dec, thou, grp),
            "Callbacks: counts since the initial reset of: maxdigits, binop, input, norparen; parens = last SetParenthesisNumber.",
            "State: memory=<last list reported> history=... (see testdata/README.md).",
        ]
        vf.write(os.path.join(outdir, "engine-locale-%s.tsv" % name), header, vectors)
        print("engine-locale-%s.tsv: %d vectors" % (name, len(vectors)))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(oraclerun.ROOT, "testdata"))
