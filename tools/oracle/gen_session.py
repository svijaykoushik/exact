#!/usr/bin/env python3
"""Generates testdata/session-vectors.tsv (standard and scientific) and testdata/session-programmer-vectors.tsv
(programmer): the vectors of the calculators as the app runs them.

Usage: gen_session.py [output directory]     (needs build/oracle/oracle; see tools/oracle/README.md)

The Microsoft view model (StandardCalculatorViewModel.SetCalculatorType) selects the radix through the manager right
after it selects the mode, which the bare manager vectors of engine-basic.tsv, engine-scientific.tsv and
memory-history.tsv do not do. This script takes their standard and scientific vectors that use only keys and manager
operations of calc-core's `session` package (read from session/Key.kt), puts `SetRadixDecimal` after the mode
command, and runs them through the oracle, so the expected results are the ones of the view model's sequence.
Of the engine files one sequence in SAMPLE is taken (all its prefixes); all of memory-history.tsv qualifies.
The programmer file takes one sequence in SAMPLE_PROGRAMMER of engine-programmer.tsv that uses only the standard and
programmer keys of Key.kt, the radix and word selections and the bit-edit commands (the session's setRadix,
setWordSize and toggleBit), and records the radix renderings (oracle option --radix) in the state column.
The script replays a shuffled copy in a fresh oracle process and fails on any difference. Running it twice gives
byte-identical files.
"""
import os
import random
import re
import subprocess
import sys
import oraclerun
import vectorfile as vf

SEED = 20261222
SAMPLE = 3
SAMPLE_PROGRAMMER = 1
SESSION_PROGRAMMER_COMMANDS = {"CommandHex", "CommandDec", "CommandOct", "CommandBin", "CommandQword", "CommandDword",
                               "CommandWord", "CommandByte"}
CHUNK = 400
TIMEOUT = 600
SOURCES = ["engine-basic.tsv", "engine-scientific.tsv", "memory-history.tsv"]
OPERATIONS = {"MemorizeNumber", "MemorizedNumberLoad", "MemorizedNumberAdd", "MemorizedNumberSubtract",
              "MemorizedNumberClear", "MemorizedNumberClearAll", "RemoveHistoryItem", "ClearHistory"}


def key_commands():
    """(commands of the standard and scientific keys, commands of the programmer keys), split at the marker in Key.kt."""
    path = os.path.join(oraclerun.ROOT, "calc-core", "src", "main", "kotlin", "com", "even", "calculator", "calccore", "session", "Key.kt")
    with open(path, encoding="utf-8") as f:
        text = f.read()
    marker = text.index("// programmer:")
    return set(re.findall(r"Command\.(\w+)", text[:marker])), set(re.findall(r"Command\.(\w+)", text[marker:]))


def sequence_number(vid):
    parts = vid.split("/")
    return int(parts[-2]) if len(parts) >= 4 and parts[0] == "engine" else None


def select(keys):
    out = []
    for name in SOURCES:
        for v in vf.read(os.path.join(oraclerun.ROOT, "testdata", name)):
            if v["mode"] not in ("basic", "scientific"):
                continue
            seq = sequence_number(v["id"])
            if seq is not None and seq % SAMPLE != 0:
                continue
            if all(t in keys or t.partition(":")[0] in OPERATIONS for t in v["commands"]):
                out.append(v)
    return out


def select_programmer(keys, prog_keys):
    allowed = keys | prog_keys | SESSION_PROGRAMMER_COMMANDS
    out = []
    for v in vf.read(os.path.join(oraclerun.ROOT, "testdata", "engine-programmer.tsv")):
        seq = sequence_number(v["id"])
        if v["mode"] != "programmer" or (seq is not None and seq % SAMPLE_PROGRAMMER != 0):
            continue
        if all(t in allowed or re.fullmatch(r"CommandBINPOS\d+", t) for t in v["commands"]):
            out.append(v)
    return out


def run_checked(vectors, tag, radix=False):
    results = []
    for i in range(0, len(vectors), CHUNK):
        chunk = vectors[i:i + CHUNK]
        try:
            results.extend(oraclerun.run(chunk, callbacks=True, state=True, timeout=TIMEOUT, radix=radix))
        except (subprocess.TimeoutExpired, SystemExit) as e:
            raise SystemExit("%s: oracle failed: %s" % (tag, e))
    return results


def main(outdir):
    commit = subprocess.check_output(["git", "-C", os.path.join(oraclerun.ROOT, "build", "oracle", "upstream"), "rev-parse", "HEAD"], text=True).strip()
    keys, prog_keys = key_commands()
    chosen = select(keys)
    vectors = []
    for v in chosen:
        lead = ["ModeBasic", "SetRadixDecimal"] if v["mode"] == "basic" else ["SetRadixDecimal"]
        vectors.append({"id": "session/" + v["id"], "mode": v["mode"], "commands": lead + v["commands"]})
    results = run_checked(vectors, "session")
    out = []
    for v, (primary, expr, err, cb, state) in zip(vectors, results):
        out.append({"id": v["id"], "mode": v["mode"], "commands": v["commands"], "primary": primary, "expression": expr,
                    "error": err, "provenance": "oracle " + commit, "callbacks": cb, "state": state})
    shuffled = list(out)
    random.Random("%d/shuffle/session" % SEED).shuffle(shuffled)
    again = run_checked([dict(v) for v in shuffled], "shuffled")
    for v, res in zip(shuffled, again):
        if tuple(res) != (v["primary"], v["expression"], v["error"], v["callbacks"], v["state"]):
            raise SystemExit("order dependence: %s" % v["id"])
    header = [
        "Copyright (c) Microsoft Corporation. All rights reserved.",
        "Licensed under the MIT License.",
        "Derived from microsoft/calculator: results produced by running the upstream CalcManager engine and manager (src/CalcManager), with the radix selection of src/Calculator.ViewModels/StandardCalculatorViewModel.cs (SetCalculatorType).",
        "Expectations generated by tools/oracle/gen_session.py (seed %d) from the Microsoft oracle; do not edit." % SEED,
        "Vectors of the standard and scientific calculators that use only session keys and operations, with SetRadixDecimal after the mode command. Ids: session/<source vector id>.",
        "Callbacks: counts since the initial reset of: maxdigits, binop, input, norparen; parens = last SetParenthesisNumber.",
        "State: memory=<last list reported> history=<expression, result, commands of each item of the current list> added= memchanged= memlist= (see testdata/README.md).",
    ]
    os.makedirs(outdir, exist_ok=True)
    vf.write(os.path.join(outdir, "session-vectors.tsv"), header, out)
    print("session-vectors.tsv: %d vectors" % len(out))
    main_programmer(outdir, commit, keys, prog_keys)


def main_programmer(outdir, commit, keys, prog_keys):
    chosen = select_programmer(keys, prog_keys)
    vectors = [{"id": "session/" + v["id"], "mode": v["mode"], "commands": ["SetRadixDecimal"] + v["commands"]} for v in chosen]
    results = run_checked(vectors, "session-programmer", radix=True)
    out = []
    for v, (primary, expr, err, cb, state) in zip(vectors, results):
        out.append({"id": v["id"], "mode": v["mode"], "commands": v["commands"], "primary": primary, "expression": expr,
                    "error": err, "provenance": "oracle " + commit, "callbacks": cb, "state": state})
    shuffled = list(out)
    random.Random("%d/shuffle/session-programmer" % SEED).shuffle(shuffled)
    again = run_checked([dict(v) for v in shuffled], "shuffled-programmer", radix=True)
    for v, res in zip(shuffled, again):
        if tuple(res) != (v["primary"], v["expression"], v["error"], v["callbacks"], v["state"]):
            raise SystemExit("order dependence: %s" % v["id"])
    header = [
        "Copyright (c) Microsoft Corporation. All rights reserved.",
        "Licensed under the MIT License.",
        "Derived from microsoft/calculator: results produced by running the upstream CalcManager engine and manager (src/CalcManager), with the radix panel of src/Calculator.ViewModels/StandardCalculatorViewModel.cs (UpdateProgrammerPanelDisplay).",
        "Expectations generated by tools/oracle/gen_session.py (seed %d) from the Microsoft oracle; do not edit." % SEED,
        "Vectors of the programmer calculator that use only session keys, radix and word selections and bit-edit commands, with SetRadixDecimal after the mode. Ids: session/<source vector id>.",
        "Callbacks: counts since the initial reset of: maxdigits, binop, input, norparen; parens = last SetParenthesisNumber.",
        "State: as session-vectors.tsv, then radix=<hex><dec><oct><bin><bin ungrouped> (GetResultForRadix at precision 64; see testdata/README.md).",
    ]
    vf.write(os.path.join(outdir, "session-programmer-vectors.tsv"), header, out)
    print("session-programmer-vectors.tsv: %d vectors" % len(out))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(oraclerun.ROOT, "testdata"))
