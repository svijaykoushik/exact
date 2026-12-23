#!/usr/bin/env python3
"""Generates the engine vectors testdata/engine-<mode>.tsv and testdata/engine-long.tsv.

Usage: gen_engine.py [output directory]     (needs build/oracle/oracle; see tools/oracle/README.md)

Random keystroke sequences per mode, drawn from key alphabets by a fixed seed (SEED below), are run
through the Microsoft oracle. engine-<mode>.tsv holds one vector per key prefix of each sequence, so a
failing replay names the first key that causes the difference; engine-long.tsv holds longer
sequences with their final state only. Every vector carries the callback counts. The script then
replays a shuffled copy of all vectors in a fresh oracle process and fails if any answer differs
(the oracle keeps process-global Ratpack constants; this checks that vectors do not depend on order).
If the oracle crashes or does not answer, the script stops and names the sequence.
Running it twice gives byte-identical files.
"""
import os
import random
import subprocess
import sys
import oraclerun
import vectorfile as vf

SEED = 20261222
PREFIX_SEQUENCES = 500   # sequences per mode, each expanded to one vector per prefix
PREFIX_MAX_LEN = 12
LONG_SEQUENCES = 150     # per mode, final state only
LONG_LEN = (15, 40)
CHUNK = 1500
TIMEOUT = 300

DIGITS = ["Command%d" % i for i in range(10)]
STD_OPS = ["CommandADD", "CommandSUB", "CommandMUL", "CommandDIV"]
STD_UNARY = ["CommandSQRT", "CommandSQR", "CommandREC", "CommandPERCENT", "CommandSIGN"]
EDIT = ["CommandBACK", "CommandCENTR", "CommandCLEAR"]
MEM = ["CommandSTORE", "CommandRECALL", "CommandMPLUS", "CommandMMINUS", "CommandMCLEAR"]
SCI_UNARY = ["CommandCUB", "CommandFAC", "CommandLN", "CommandLOG", "CommandPOW10", "CommandPOWE", "CommandSIN", "CommandCOS",
             "CommandTAN", "CommandSINH", "CommandCOSH", "CommandTANH", "CommandASIN", "CommandACOS", "CommandATAN",
             "CommandASINH", "CommandACOSH", "CommandATANH", "CommandDMS", "CommandPOW2", "CommandAbs", "CommandFloor",
             "CommandCeil", "CommandCUBEROOT", "CommandSEC", "CommandCSC", "CommandCOT", "CommandSECH", "CommandCSCH",
             "CommandCOTH", "CommandASEC", "CommandACSC", "CommandACOT", "CommandASECH", "CommandACSCH", "CommandACOTH"]
SCI_BINARY = ["CommandPWR", "CommandROOT", "CommandMOD", "CommandLogBaseY"]
SCI_STATE = ["CommandINV", "CommandHYP", "CommandDEG", "CommandRAD", "CommandGRAD", "CommandFE"]
SCI_OTHER = ["CommandPI", "CommandEuler", "CommandEXP", "CommandOPENP", "CommandCLOSEP", "CommandCLOSEP", "CommandEQU"]
PROG_BIN = ["CommandAnd", "CommandOR", "CommandXor", "CommandNand", "CommandNor", "CommandLSHF", "CommandRSHF", "CommandRSHFL", "CommandMOD"]
PROG_UNARY = ["CommandNot", "CommandROL", "CommandROR", "CommandROLC", "CommandRORC"]
PROG_STATE = ["CommandHex", "CommandDec", "CommandOct", "CommandBin", "CommandQword", "CommandDword", "CommandWord", "CommandByte"]
PROG_LETTERS = ["CommandA", "CommandB", "CommandC", "CommandD", "CommandE", "CommandF"]
PROG_BITS = ["CommandBINPOS%d" % i for i in (0, 1, 7, 8, 15, 16, 31, 32, 62, 63)]


def number(rng, letters=False, point=True):
    n = rng.choice([1, 1, 2, 2, 3, 4, 6, 10, 17])
    out = [rng.choice(DIGITS) for _ in range(n)]
    if letters and rng.random() < 0.25:
        out.insert(rng.randrange(len(out) + 1), rng.choice(PROG_LETTERS))
    if point and rng.random() < 0.25:
        out.insert(rng.randrange(len(out) + 1), "CommandPNT")
    return out


def segment(rng, mode):
    r = rng.random()
    if mode == "basic":
        if r < 0.40: return number(rng)
        if r < 0.65: return [rng.choice(STD_OPS)]
        if r < 0.78: return ["CommandEQU"]
        if r < 0.90: return [rng.choice(STD_UNARY)]
        if r < 0.96: return [rng.choice(EDIT)]
        return [rng.choice(MEM)]
    if mode == "scientific":
        if r < 0.32: return number(rng)
        if r < 0.47: return [rng.choice(STD_OPS)]
        if r < 0.55: return [rng.choice(SCI_BINARY)]
        if r < 0.74: return [rng.choice(SCI_UNARY)]
        if r < 0.80: return [rng.choice(STD_UNARY)]
        if r < 0.86: return [rng.choice(SCI_STATE)]
        if r < 0.95: return [rng.choice(SCI_OTHER)]
        if r < 0.98: return [rng.choice(EDIT)]
        return [rng.choice(MEM)]
    # programmer
    if r < 0.30: return number(rng, letters=True, point=False)
    if r < 0.42: return [rng.choice(STD_OPS)]
    if r < 0.58: return [rng.choice(PROG_BIN)]
    if r < 0.66: return [rng.choice(PROG_UNARY)]
    if r < 0.78: return [rng.choice(PROG_STATE)]
    if r < 0.82: return [rng.choice(PROG_BITS)]
    if r < 0.86: return ["CommandOPENP", "CommandCLOSEP", "CommandCLOSEP"][rng.randrange(3):][:1]
    if r < 0.92: return ["CommandEQU"]
    if r < 0.96: return [rng.choice(["CommandSIGN", "CommandBACK", "CommandCENTR"])]
    return [rng.choice(MEM + ["CommandCLEAR"])]


def sequence(rng, mode, length):
    out = []
    while len(out) < length:
        out.extend(segment(rng, mode))
    return out[:length]


def run_checked(vectors, tag):
    """Runs vectors through the oracle in chunks with callbacks; stops naming the vector on a failure."""
    results = []
    for i in range(0, len(vectors), CHUNK):
        chunk = vectors[i:i + CHUNK]
        try:
            results.extend(oraclerun.run(chunk, callbacks=True, timeout=TIMEOUT))
        except (subprocess.TimeoutExpired, SystemExit) as e:
            for v in chunk:  # find the vector that fails or hangs, one at a time
                try:
                    oraclerun.run([v], callbacks=True, timeout=30)
                except (subprocess.TimeoutExpired, SystemExit) as e2:
                    raise SystemExit("%s: oracle failed or hung on %s %s: %s" % (tag, v["mode"], " ".join(v["commands"]), e2))
            raise SystemExit("%s: oracle failed on a chunk but not on single vectors: %s" % (tag, e))
    return results


def header(commit, what):
    return [
        "Copyright (c) Microsoft Corporation. All rights reserved.",
        "Licensed under the MIT License.",
        "Derived from microsoft/calculator: results produced by running the upstream CalcManager engine (src/CalcManager).",
        "Expectations generated by tools/oracle/gen_engine.py (seed %d) from the Microsoft oracle; do not edit." % SEED,
        what,
        "Callbacks: counts since the initial reset of: maxdigits (MaxDigitsReached), binop (BinaryOperatorReceived), input (InputChanged),",
        "norparen (OnNoRightParenAdded); parens = last SetParenthesisNumber.",
    ]


def make(vid, mode, cmds, commit):
    return {"id": vid, "mode": mode, "commands": cmds, "primary": "", "expression": "", "error": "",
            "provenance": "oracle " + commit, "callbacks": ""}


def fill(vectors, results):
    for v, (primary, expr, err, cb) in zip(vectors, results):
        v["primary"], v["expression"], v["error"], v["callbacks"] = primary, expr, err, cb


def main(outdir):
    commit = subprocess.check_output(["git", "-C", os.path.join(oraclerun.ROOT, "build", "oracle", "upstream"), "rev-parse", "HEAD"], text=True).strip()
    table = vf.load_commands(oraclerun.COMMANDS)
    files = {}
    for mode in ("basic", "scientific", "programmer"):
        rng = random.Random("%d/%s" % (SEED, mode))
        vectors, seen = [], set()
        for n in range(1, PREFIX_SEQUENCES + 1):
            seq = sequence(rng, mode, rng.randint(3, PREFIX_MAX_LEN))
            if tuple(seq) in seen:
                continue
            seen.add(tuple(seq))
            for k in range(1, len(seq) + 1):
                vectors.append(make("engine/%s/%d/%d" % (mode, n, k), mode, seq[:k], commit))
        files["engine-%s.tsv" % mode] = (vectors, "Mode %s: one vector per key prefix; id = engine/<mode>/<sequence>/<prefix length>." % mode)
    long_vectors = []
    for mode in ("basic", "scientific", "programmer"):
        rng = random.Random("%d/long/%s" % (SEED, mode))
        for n in range(1, LONG_SEQUENCES + 1):
            long_vectors.append(make("engine-long/%s/%d" % (mode, n), mode, sequence(rng, mode, rng.randint(*LONG_LEN)), commit))
    files["engine-long.tsv"] = (long_vectors, "Longer sequences, final state only; id = engine-long/<mode>/<sequence>.")
    unknown = {c for vs, _ in files.values() for v in vs for c in v["commands"]} - set(table)
    if unknown:
        raise SystemExit("unknown command names %s" % sorted(unknown))
    everything = [v for vs, _ in files.values() for v in vs]
    for name, (vs, _) in files.items():
        fill(vs, run_checked(vs, name))
    # order independence: shuffled copy, fresh process, must give the same answers
    shuffled = list(everything)
    random.Random("%d/shuffle" % SEED).shuffle(shuffled)
    again = run_checked([dict(v) for v in shuffled], "shuffled")
    for v, (primary, expr, err, cb) in zip(shuffled, again):
        if (primary, expr, err, cb) != (v["primary"], v["expression"], v["error"], v["callbacks"]):
            raise SystemExit("order dependence: %s %s gave %r and then %r" % (v["id"], " ".join(v["commands"]),
                             (v["primary"], v["expression"], v["error"], v["callbacks"]), (primary, expr, err, cb)))
    os.makedirs(outdir, exist_ok=True)
    for name, (vs, what) in files.items():
        vf.write(os.path.join(outdir, name), header(commit, what), vs)
        print("%s: %d vectors" % (name, len(vs)))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(oraclerun.ROOT, "testdata"))
