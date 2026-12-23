#!/usr/bin/env python3
"""Generates testdata/memory-history.tsv: manager memory and history operations mixed with keys.

Usage: gen_memhist.py [output directory]     (needs build/oracle/oracle; see tools/oracle/README.md)

Two kinds of vectors, all with callbacks and the manager state (see testdata/README.md):
  * curated: sequences written below, one vector each (ids memhist/curated/<group>/<n>);
  * random: sequences drawn by a fixed seed from key and operation alphabets, one vector per prefix of each
    sequence (ids memhist/<mode>/<sequence>/<prefix length>), built one operation at a time with the oracle's
    answer for the prefix so far, so that the sequences stay inside what the Microsoft manager defines.

Excluded because the Microsoft manager does not define them (see design.md of change history-memory):
  * loading, adding to or subtracting from an item of a non-empty list that is not there (std::vector::at throws);
  * the recall, memory-add and memory-subtract KEYS on an engine whose memory value the manager moved out
    (PersistedMemObject() moves the unique_ptr out, so the key reads a null pointer).
The generator keeps the first by choosing indexes from the oracle's last reported list, and the second by tracking
per engine whether its memory value was moved out. A vector the oracle cannot answer stops the run and is named.
The script replays a shuffled copy in a fresh oracle process and fails if any answer differs.
Running it twice gives byte-identical files.
"""
import os
import random
import subprocess
import sys
import oraclerun
import vectorfile as vf

SEED = 20261222
SEQUENCES = 140          # per mode, each expanded to one vector per prefix
MAX_LEN = 14
CHUNK = 1500
TIMEOUT = 300
SECTION, ITEM, PART = "\u241d", "\u241e", "\u241f"

DIGITS = ["Command%d" % i for i in range(10)]
STD_OPS = ["CommandADD", "CommandSUB", "CommandMUL", "CommandDIV"]
UNARY = ["CommandSQRT", "CommandSQR", "CommandREC", "CommandSIGN", "CommandPERCENT"]
EDIT = ["CommandBACK", "CommandCENTR", "CommandCLEAR", "CommandCLEAR"]
KEY_MEMORY = ["CommandSTORE", "CommandMCLEAR"]
KEY_MEMORY_READS = ["CommandRECALL", "CommandMPLUS", "CommandMMINUS"]  # dereference the engine's memory value
SCI = ["CommandOPENP", "CommandCLOSEP", "CommandPWR", "CommandSIN", "CommandPI"]
PROG = ["CommandAnd", "CommandOR", "CommandNot", "CommandLSHF"]
MODES = {"ModeBasic": "basic", "ModeScientific": "scientific", "ModeProgrammer": "programmer"}


def facts(state):
    """(memory list length, history length) from a state string."""
    parts = state.split(SECTION)
    memory = parts[0][len("memory="):]
    history = parts[1][len("history="):]
    return (len(memory.split(ITEM)) if memory else 0), (len(history.split(ITEM)) if history else 0)


class Walk:
    """One random sequence under construction, with what the generator needs to know about the manager."""

    def __init__(self, mode):
        self.mode = mode           # current mode of the manager
        self.tokens = []
        self.moved = {"basic": False, "scientific": False, "programmer": False}  # engine memory moved out
        self.memlen = 0
        self.histlen = 0
        self.err = False

    def pick(self, rng):
        r = rng.random()
        if r < 0.30:
            n = rng.choice([1, 1, 2, 2, 3, 5])
            return [rng.choice(DIGITS) for _ in range(n)]
        if r < 0.38: return [rng.choice(STD_OPS)]
        if r < 0.46: return ["CommandEQU"]
        if r < 0.51: return [rng.choice(UNARY)]
        if r < 0.55: return [rng.choice(EDIT)]
        if r < 0.58: return [rng.choice(KEY_MEMORY)]
        if r < 0.62:
            keys = [k for k in KEY_MEMORY_READS if not self.moved[self.mode]]
            return [rng.choice(keys)] if keys else ["CommandSTORE"]
        if r < 0.74: return ["MemorizeNumber"]
        if r < 0.80:
            if self.memlen == 0:
                return [rng.choice(["MemorizedNumberAdd:0", "MemorizedNumberSubtract:0"])]
            return ["%s:%d" % (rng.choice(["MemorizedNumberLoad", "MemorizedNumberAdd", "MemorizedNumberSubtract"]), rng.randrange(self.memlen))]
        if r < 0.82: return ["MemorizedNumberClear:%d" % rng.randrange(self.memlen + 2), "SetRadixDecimal"]  # the clear reports nothing
        if r < 0.84: return ["MemorizedNumberClearAll"]
        if r < 0.87: return ["RemoveHistoryItem:%d" % rng.randrange(self.histlen + 2)]
        if r < 0.88: return ["ClearHistory"]
        if r < 0.90: return ["HistoryLoadMode:%d" % rng.randrange(2)]
        if r < 0.93: return [rng.choice(list(MODES))]
        if r < 0.94: return [rng.choice(["Reset", "ResetKeepMemory"])]
        if r < 0.96: return [rng.choice(["SetRadixHex", "SetRadixOctal", "SetRadixBinary"]) if self.mode == "programmer" else "SetRadixDecimal"]
        if self.mode == "scientific": return [rng.choice(SCI)]
        if self.mode == "programmer": return [rng.choice(PROG)]
        return [rng.choice(UNARY)]

    def apply(self, token):
        """Updates the model for token, from the facts before it (self.err is the error flag before the token)."""
        name = token.partition(":")[0]
        cur = self.mode
        if token in MODES:
            self.mode = MODES[token]
        elif name == "MemorizeNumber":
            if not self.err: self.moved[cur] = True
        elif name in ("MemorizedNumberAdd", "MemorizedNumberSubtract"):
            if not self.err: self.moved[cur] = True
        elif name == "MemorizedNumberLoad":
            if not self.err: self.moved[cur] = False
        elif name == "MemorizedNumberClearAll":
            self.moved[cur] = False
        elif name in ("Reset", "ResetKeepMemory"):
            self.mode = "basic"
            if name == "Reset": self.moved["basic"] = False
        elif token in ("CommandSTORE", "CommandMCLEAR"):
            self.moved[cur] = False


def build_random(mode, commit):
    rng = random.Random("%d/%s/memhist" % (SEED, mode))
    walks = [Walk(mode) for _ in range(SEQUENCES)]
    lengths = [rng.randint(4, MAX_LEN) for _ in walks]
    prefix_results = [[] for _ in walks]      # per walk: oracle result of each prefix (by token count)
    prefix_lens = [[] for _ in walks]
    facts_now = [(0, 0, False)] * len(walks)  # memlen, histlen, err before the next token
    active = list(range(len(walks)))
    while active:
        batch = []
        for i in active:
            w = walks[i]
            w.memlen, w.histlen, w.err = facts_now[i]
            for token in w.pick(rng):
                w.apply(token)
                w.tokens.append(token)
            batch.append(i)
        vectors = [{"mode": mode, "commands": list(walks[i].tokens)} for i in batch]
        results = run_checked(vectors, "random %s" % mode)
        nxt = []
        for i, res in zip(batch, results):
            prefix_results[i].append(res)
            prefix_lens[i].append(len(walks[i].tokens))
            m, h = facts(res[4])
            facts_now[i] = (m, h, res[2] == "err")
            if len(prefix_results[i]) < lengths[i]:
                nxt.append(i)
        active = nxt
    out, seen = [], set()
    for i, w in enumerate(walks):
        key = tuple(w.tokens)
        if key in seen:
            continue
        seen.add(key)
        # one vector per step: the prefix after each pick; ids count picks so that ids stay stable
        for k, (res, n) in enumerate(zip(prefix_results[i], prefix_lens[i]), 1):
            out.append(make("memhist/%s/%d/%d" % (mode, i + 1, k), mode, w.tokens[:n], commit, res))
    return out


def make(vid, mode, cmds, commit, res):
    primary, expr, err, cb, state = res
    return {"id": vid, "mode": mode, "commands": cmds, "primary": primary, "expression": expr, "error": err,
            "provenance": "oracle " + commit, "callbacks": cb, "state": state}


def run_checked(vectors, tag):
    results = []
    for i in range(0, len(vectors), CHUNK):
        chunk = vectors[i:i + CHUNK]
        try:
            results.extend(oraclerun.run(chunk, callbacks=True, state=True, timeout=TIMEOUT))
        except (subprocess.TimeoutExpired, SystemExit) as e:
            for v in chunk:
                try:
                    oraclerun.run([v], callbacks=True, state=True, timeout=30)
                except (subprocess.TimeoutExpired, SystemExit) as e2:
                    raise SystemExit("%s: oracle failed or hung on %s %s: %s" % (tag, v["mode"], " ".join(v["commands"]), e2))
            raise SystemExit("%s: oracle failed on a chunk but not on single vectors: %s" % (tag, e))
    return results


def digits(n):
    return ["Command%s" % d for d in str(n)]


def curated():
    """(group, mode, tokens): see the comments for what each group covers."""
    c = []
    A = c.append
    # memory: upstream's CalculatorManagerTestMemory cases through the manager operations
    A(("upstream-memory", "scientific", "Command1 CommandSTORE".split()))
    A(("upstream-memory", "scientific", "Command1 MemorizeNumber CommandCLEAR MemorizedNumberLoad:0".split()))
    A(("upstream-memory", "basic", "Command1 MemorizeNumber CommandCLEAR Command2 MemorizeNumber CommandCLEAR MemorizedNumberLoad:1".split()))
    A(("upstream-memory", "basic", "Command1 MemorizeNumber CommandCLEAR Command2 MemorizeNumber CommandCLEAR MemorizedNumberLoad:1 MemorizedNumberLoad:0".split()))
    A(("upstream-memory", "basic", "Command1 CommandSIGN MemorizeNumber CommandADD Command2 CommandEQU MemorizeNumber CommandMUL Command2 MemorizeNumber".split()))
    A(("upstream-memory", "basic", ("Command1 CommandSIGN MemorizeNumber CommandADD Command2 CommandEQU MemorizeNumber CommandMUL Command2 MemorizeNumber "
                                   "CommandCLEAR Command2 MemorizedNumberAdd:0 MemorizedNumberAdd:1 MemorizedNumberAdd:2").split()))
    A(("upstream-memory", "basic", ("Command1 CommandSIGN MemorizeNumber CommandADD Command2 CommandEQU MemorizeNumber CommandMUL Command2 MemorizeNumber "
                                   "CommandCLEAR Command2 MemorizedNumberAdd:0 MemorizedNumberAdd:1 MemorizedNumberAdd:2 "
                                   "CommandCLEAR Command1 CommandPNT Command5 MemorizedNumberSubtract:0 MemorizedNumberSubtract:1 MemorizedNumberSubtract:2").split()))
    # memory operations
    A(("memory", "basic", "Command1 MemorizeNumber CommandCLEAR Command2 MemorizeNumber".split()))
    A(("memory", "basic", "Command5 MemorizeNumber CommandCLEAR Command3 MemorizedNumberAdd:0".split()))
    A(("memory", "basic", "Command5 MemorizeNumber CommandCLEAR Command3 MemorizedNumberSubtract:0".split()))
    A(("memory", "basic", "Command4 MemorizedNumberAdd:0".split()))
    A(("memory", "basic", "Command4 MemorizedNumberSubtract:0".split()))
    A(("memory", "basic", "Command4 MemorizedNumberSubtract:0 MemorizedNumberSubtract:0 MemorizedNumberAdd:0".split()))
    A(("memory", "basic", "Command3 MemorizeNumber CommandCLEAR Command2 MemorizeNumber CommandCLEAR Command1 MemorizeNumber MemorizedNumberClear:1 SetRadixDecimal".split()))
    A(("memory", "basic", "Command3 MemorizeNumber MemorizedNumberClear:7 SetRadixDecimal".split()))
    A(("memory", "basic", "Command3 MemorizeNumber CommandCLEAR Command2 MemorizeNumber MemorizedNumberClearAll".split()))
    A(("memory", "basic", "Command3 MemorizeNumber MemorizedNumberClearAll CommandCLEAR CommandRECALL".split()))
    A(("memory", "basic", "Command5 MemorizeNumber CommandCLEAR Command5 CommandADD MemorizedNumberLoad:0 CommandEQU".split()))
    A(("memory", "basic", "Command3 MemorizeNumber CommandCLEAR Command5 CommandADD MemorizedNumberLoad:0 CommandEQU".split()))
    A(("memory", "basic", "Command2 MemorizeNumber CommandCLEAR Command3 CommandMUL MemorizedNumberLoad:0 CommandEQU CommandEQU".split()))
    A(("memory", "basic", "Command1 CommandDIV Command0 CommandEQU MemorizeNumber".split()))
    A(("memory", "basic", "Command1 MemorizeNumber Command1 CommandDIV Command0 CommandEQU MemorizedNumberLoad:0 MemorizedNumberAdd:0 MemorizedNumberSubtract:0".split()))
    A(("memory", "basic", "Command1 MemorizeNumber Command1 CommandDIV Command0 CommandEQU CommandCLEAR MemorizedNumberLoad:0".split()))
    A(("memory", "basic", "Command1 Command2 Command3 Command4 Command5 Command6 Command7 MemorizeNumber".split()))
    A(("memory", "basic", "Command1 CommandDIV Command3 CommandEQU MemorizeNumber CommandCLEAR MemorizedNumberLoad:0 CommandMUL Command3 CommandEQU".split()))
    A(("memory", "basic", "Command7 MemorizeNumber ResetKeepMemory MemorizedNumberLoad:0".split()))
    A(("memory", "basic", "Command7 MemorizeNumber Reset".split()))
    A(("memory", "scientific", "Command7 MemorizeNumber ModeBasic Command2 MemorizeNumber ModeScientific MemorizedNumberLoad:1".split()))
    A(("memory", "scientific", "Command7 CommandSTORE ModeBasic ModeScientific CommandRECALL".split()))
    A(("memory", "scientific", "Command7 MemorizeNumber CommandCLEAR MemorizedNumberLoad:0 MemorizedNumberAdd:0 CommandMUL Command2 CommandEQU".split()))
    A(("memory", "scientific", "Command1 CommandDIV Command3 CommandEQU MemorizeNumber".split()))
    A(("memory", "scientific", "Command1 CommandDIV Command3 CommandEQU MemorizeNumber CommandCLEAR MemorizedNumberAdd:0 MemorizedNumberAdd:0".split()))
    # memory limit: 99, 100 and 101 stored numbers
    for n in (99, 100, 101):
        seq = []
        for i in range(1, n + 1):
            seq += ["CommandCLEAR"] + digits(i) + ["MemorizeNumber"]
        A(("memory-limit", "basic", seq))
    # strings for radix and grouping
    A(("memory-strings", "programmer", "Command2 Command5 Command5 MemorizeNumber SetRadixHex".split()))
    A(("memory-strings", "programmer", "Command2 Command5 Command5 MemorizeNumber SetRadixHex SetRadixBinary SetRadixOctal SetRadixDecimal".split()))
    A(("memory-strings", "programmer", "Command2 Command5 Command5 MemorizeNumber CommandCLEAR Command1 MemorizeNumber CommandBin SetRadixHex".split()))
    A(("memory-strings", "programmer", "Command1 CommandSIGN MemorizeNumber SetRadixHex SetRadixBinary".split()))
    A(("memory-strings", "programmer", "Command3 Command0 Command0 MemorizeNumber CommandByte SetRadixDecimal".split()))
    A(("memory-strings", "basic", digits(1234567) + ["MemorizeNumber"]))
    A(("memory-strings", "basic", digits(1234567) + ["CommandPNT", "Command8", "MemorizeNumber"]))
    A(("memory-strings", "basic", "Command0 CommandPNT Command0 Command0 Command1 MemorizeNumber".split()))
    A(("memory-strings", "scientific", "Command1 CommandDIV Command3 CommandEQU MemorizeNumber".split()))
    A(("memory-strings", "scientific", "Command1 CommandEXP Command2 Command0 MemorizeNumber".split()))
    # history
    A(("history", "basic", "Command2 CommandADD Command3 CommandEQU".split()))
    A(("history", "basic", "Command9 CommandSQRT".split()))
    A(("history", "basic", "Command9 CommandSQRT CommandEQU".split()))
    A(("history", "basic", "Command9 CommandSQRT CommandADD Command1 CommandEQU".split()))
    A(("history", "basic", "Command2 CommandADD Command3 CommandEQU CommandEQU CommandEQU".split()))
    A(("history", "basic", "Command2 CommandADD Command3 CommandEQU Command4 CommandMUL Command5 CommandEQU".split()))
    A(("history", "basic", "Command2 CommandADD Command3 CommandEQU CommandCLEAR Command4 CommandEQU".split()))
    A(("history", "basic", "Command5 CommandEQU".split()))
    A(("history", "basic", "Command1 CommandDIV Command0 CommandEQU".split()))
    A(("history", "basic", "Command5 CommandADD Command3 CommandADD Command2 CommandEQU".split()))
    A(("history", "basic", "Command5 CommandADD Command3 CommandMUL Command2 CommandEQU".split()))
    A(("history", "basic", "Command5 CommandADD Command1 Command0 CommandPERCENT CommandEQU".split()))
    A(("history", "basic", "Command8 CommandSQR CommandSQR CommandEQU".split()))
    A(("history", "basic", "Command4 CommandREC CommandADD Command1 CommandEQU".split()))
    A(("history", "basic", "Command5 CommandSIGN CommandADD Command2 CommandEQU".split()))
    A(("history", "basic", "Command1 CommandPNT Command5 CommandADD Command2 CommandPNT Command2 Command5 CommandEQU".split()))
    A(("history", "scientific", "CommandOPENP Command2 CommandADD Command3 CommandCLOSEP CommandMUL Command4 CommandEQU".split()))
    A(("history", "scientific", "CommandOPENP Command1 CommandADD Command2 CommandEQU".split()))
    A(("history", "scientific", "Command2 CommandADD Command3 CommandMUL Command4 CommandEQU".split()))
    A(("history", "scientific", "Command3 Command0 CommandSIN CommandEQU".split()))
    A(("history", "scientific", "Command3 Command0 CommandSIN CommandADD Command1 CommandEQU".split()))
    A(("history", "scientific", "Command2 CommandPWR Command1 Command0 CommandEQU".split()))
    A(("history", "scientific", "Command2 CommandPWR Command1 Command0 CommandEQU CommandEQU".split()))
    A(("history", "scientific", "Command5 CommandFAC CommandEQU".split()))
    A(("history", "scientific", "CommandPI CommandMUL Command2 CommandEQU".split()))
    A(("history", "scientific", "Command9 CommandINV CommandSIN CommandEQU".split()))
    A(("history", "scientific", "Command1 CommandADD Command2 CommandEQU ModeBasic Command3 CommandADD Command4 CommandEQU ModeScientific".split()))
    A(("history", "programmer", "Command2 CommandADD Command3 CommandEQU".split()))
    A(("history", "programmer", "Command2 CommandADD Command3 CommandEQU ModeBasic Command1 CommandADD Command1 CommandEQU".split()))
    A(("history", "basic", "Command1 CommandADD Command1 CommandEQU ModeProgrammer Command2 CommandADD Command2 CommandEQU ModeBasic".split()))
    A(("history", "scientific", "Command1 CommandADD Command1 CommandEQU ModeProgrammer Command2 CommandADD Command2 CommandEQU".split()))
    # history list: limit 20, remove, clear, load mode, reset
    for n in (19, 20, 21, 25):
        seq = []
        for i in range(1, n + 1):
            seq += ["CommandCLEAR", "Command1", "CommandADD"] + digits(i) + ["CommandEQU"]
        A(("history-limit", "basic", seq))
        A(("history-limit", "scientific", seq))
    three = "Command1 CommandADD Command1 CommandEQU Command2 CommandADD Command2 CommandEQU Command3 CommandADD Command3 CommandEQU".split()
    for extra in (["RemoveHistoryItem:1"], ["RemoveHistoryItem:0"], ["RemoveHistoryItem:2"], ["RemoveHistoryItem:3"], ["RemoveHistoryItem:9"],
                  ["ClearHistory"], ["ClearHistory", "Command4", "CommandADD", "Command4", "CommandEQU"],
                  ["RemoveHistoryItem:1", "Command4", "CommandADD", "Command4", "CommandEQU"], ["Reset"], ["ResetKeepMemory"],
                  ["ModeScientific", "ClearHistory", "ModeBasic"], ["RemoveHistoryItem:0", "RemoveHistoryItem:0", "RemoveHistoryItem:0", "RemoveHistoryItem:0"]):
        A(("history-edit", "basic", three + extra))
    A(("history-load", "basic", ["Command1", "HistoryLoadMode:1", "Command2", "HistoryLoadMode:0", "Command3"]))
    A(("history-load", "basic", ["HistoryLoadMode:1", "Command1", "CommandADD", "Command2", "CommandEQU", "HistoryLoadMode:0"]))
    A(("history-load", "basic", ["HistoryLoadMode:1", "Command1", "CommandADD", "Command2", "CommandEQU"]))
    A(("history-load", "scientific", ["HistoryLoadMode:1", "Command1", "CommandDIV", "Command0", "CommandEQU", "HistoryLoadMode:0", "CommandCLEAR"]))
    A(("history-load", "basic", ["HistoryLoadMode:1", "Command5", "MemorizeNumber", "HistoryLoadMode:0"]))
    return c


def header(commit, what):
    return [
        "Copyright (c) Microsoft Corporation. All rights reserved.",
        "Licensed under the MIT License.",
        "Derived from microsoft/calculator: results produced by running the upstream CalcManager engine and manager (src/CalcManager).",
        "Expectations generated by tools/oracle/gen_memhist.py (seed %d) from the Microsoft oracle; do not edit." % SEED,
        what,
        "Callbacks: counts since the initial reset of: maxdigits, binop, input, norparen; parens = last SetParenthesisNumber.",
        "State: memory=<last list reported> history=<expression, result, commands of each item of the current list> added= memchanged= memlist= (see testdata/README.md).",
    ]


def main(outdir):
    commit = subprocess.check_output(["git", "-C", os.path.join(oraclerun.ROOT, "build", "oracle", "upstream"), "rev-parse", "HEAD"], text=True).strip()
    table = vf.load_commands(oraclerun.COMMANDS)
    ops = vf.load_ops(os.path.join(oraclerun.ROOT, "testdata", "manager-ops.tsv"))
    vectors, counters = [], {}
    for group, mode, tokens in curated():
        counters[group] = counters.get(group, 0) + 1
        vectors.append({"id": "memhist/curated/%s/%d" % (group, counters[group]), "mode": mode, "commands": tokens})
    results = run_checked(vectors, "curated")
    vectors = [make(v["id"], v["mode"], v["commands"], commit, r) for v, r in zip(vectors, results)]
    for mode in ("basic", "scientific", "programmer"):
        vectors += build_random(mode, commit)
    for v in vectors:
        for token in v["commands"]:
            try:
                vf.check_token(token, table, ops)
            except ValueError as e:
                raise SystemExit("%s: %s" % (v["id"], e))
        for field in (v["state"],):
            if "\t" in field or "\n" in field:
                raise SystemExit("%s: tab or newline in state" % v["id"])
    ids = [v["id"] for v in vectors]
    if len(ids) != len(set(ids)):
        raise SystemExit("duplicate ids")
    shuffled = list(vectors)
    random.Random("%d/shuffle/memhist" % SEED).shuffle(shuffled)
    again = run_checked([dict(v) for v in shuffled], "shuffled")
    for v, res in zip(shuffled, again):
        want = (v["primary"], v["expression"], v["error"], v["callbacks"], v["state"])
        if tuple(res) != want:
            raise SystemExit("order dependence: %s %s gave %r and then %r" % (v["id"], " ".join(v["commands"]), want, tuple(res)))
    os.makedirs(outdir, exist_ok=True)
    vf.write(os.path.join(outdir, "memory-history.tsv"), header(commit, "Ids: memhist/curated/<group>/<n> and memhist/<mode>/<sequence>/<prefix length>."), vectors)
    print("memory-history.tsv: %d vectors" % len(vectors))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(oraclerun.ROOT, "testdata"))
