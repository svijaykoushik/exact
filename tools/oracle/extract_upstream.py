#!/usr/bin/env python3
"""Extracts TestDriver::Test(...) cases from upstream CalculatorManagerTest.cpp into vectors.

Usage: extract_upstream.py <upstream checkout> <commands.tsv> <output.tsv> <exclusions.tsv>
Every call is either extracted or listed in the exclusions file with a reason; nothing is
dropped silently. Standard library only.
"""
import re
import sys
import vectorfile as vf

CALL = re.compile(r"TestDriver::Test\(\s*(?P<args>.*?)\);", re.S)
ARRAY = re.compile(r"Command\s+(\w+)\s*\[\]\s*=\s*\{(.*?)\}\s*;", re.S)
FUNC = re.compile(r"void\s+CalculatorManagerTest::(\w+)\s*\(\)")
LITERAL = re.compile(r'L"((?:[^"\\]|\\.)*)"')


def decode_cpp(lit):
    """Decode the body of a C++ wide string literal (hex escapes are greedy, as in C++)."""
    out, i = [], 0
    while i < len(lit):
        c = lit[i]
        if c != "\\":
            out.append(c); i += 1; continue
        n = lit[i + 1]
        if n == "x":
            j = i + 2
            while j < len(lit) and lit[j] in "0123456789abcdefABCDEF":
                j += 1
            out.append(chr(int(lit[i + 2:j], 16))); i = j
        elif n in '"\\\'':
            out.append(n); i += 2
        elif n == "n":
            out.append("\n"); i += 2
        elif n == "t":
            out.append("\t"); i += 2
        else:
            raise ValueError("unsupported escape \\" + n)
    return "".join(out)


def split_args(args):
    """Split call arguments: two string literals (possibly concatenated), then identifiers."""
    pos, parts = 0, []
    for _ in range(2):
        pieces = []
        args_s = args[pos:].lstrip()
        pos = len(args) - len(args_s)
        while True:
            m = LITERAL.match(args, pos)
            if not m:
                break
            pieces.append(decode_cpp(m.group(1)))
            pos = m.end()
            while pos < len(args) and args[pos] in " \t\r\n":
                pos += 1
        if not pieces:
            raise ValueError("expected string literal")
        parts.append("".join(pieces))
        if args[pos] != ",":
            raise ValueError("expected comma")
        pos += 1
    rest = [a.strip() for a in args[pos:].split(",")]
    return parts[0], parts[1], rest


def main(upstream, commands_tsv, out, excl_out):
    src = open(upstream + "/src/CalculatorUnitTests/CalculatorManagerTest.cpp", encoding="utf-8").read()
    global COMMIT
    COMMIT = commit_hash(upstream)
    table = vf.load_commands(commands_tsv)
    funcs = [(m.start(), m.group(1)) for m in FUNC.finditer(src)]
    arrays = [(m.start(), m.group(1), m.group(2)) for m in ARRAY.finditer(src)]
    # skip the helper's own signature (Test(wstring expectedPrimary ...)) by requiring L"
    vectors, exclusions, counters = [], [], {}
    calls = [m for m in CALL.finditer(src) if 'L"' in m.group("args")[:3]]
    for m in calls:
        line = src.count("\n", 0, m.start()) + 1
        fn = [name for pos, name in funcs if pos < m.start()][-1]
        counters[fn] = counters.get(fn, 0) + 1
        vid = "upstream-manager/%s/%d" % (fn, counters[fn])
        try:
            primary, expression, rest = split_args(m.group("args"))
            var = rest[0]
            cleanup = rest[1] == "true" if len(rest) > 1 else True
            scientific = rest[2] == "true" if len(rest) > 2 else False
            defs = [a for a in arrays if a[0] < m.start() and a[1] == var]
            if not defs:
                exclusions.append((vid, line, "command list '%s' is not a literal Command[] array" % var))
                continue
            names = [n.strip()[len("Command::"):] for n in defs[-1][2].replace("\n", " ").split(",") if n.strip()]
            if not all(n.strip() for n in names) or names[-1] != "CommandNULL":
                raise ValueError("array does not end in CommandNULL")
            names = names[:-1]
            unknown = [n for n in names if n not in table]
            if unknown:
                raise ValueError("unknown commands %s" % unknown)
        except (ValueError, IndexError) as e:
            exclusions.append((vid, line, "unparsed: %s" % e))
            continue
        if not cleanup:
            exclusions.append((vid, line, "cleanup=false: depends on state left by the previous case"))
            continue
        vectors.append({
            "id": vid,
            "mode": "scientific" if scientific else "basic",
            "commands": names,
            "primary": primary,
            "expression": vf.NOT_ASSERTED if expression == "N/A" else expression,
            "error": vf.NOT_ASSERTED,
            "provenance": "upstream-test CalculatorManagerTest::%s call %d (line %d) @ %s" % (fn, counters[fn], line, COMMIT),
        })
    header = [
        "Copyright (c) Microsoft Corporation. All rights reserved.",
        "Licensed under the MIT License.",
        "Derived from microsoft/calculator: src/CalculatorUnitTests/CalculatorManagerTest.cpp",
        "Expectations extracted from upstream tests by tools/oracle/extract_upstream.py; do not edit.",
        "Mode 'basic' = the engine's initial (standard) mode; error '@' = not asserted by the upstream test.",
    ]
    vf.write(out, header, vectors)
    with open(excl_out, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Upstream TestDriver::Test calls not turned into vectors, with the reason. Generated; do not edit.\n")
        for vid, line, reason in exclusions:
            f.write("%s\tline %d\t%s\n" % (vid, line, reason))
    print("calls=%d extracted=%d excluded=%d" % (len(calls), len(vectors), len(exclusions)))
    if len(vectors) + len(exclusions) != len(calls):
        raise SystemExit("internal error: calls are unaccounted for")


def commit_hash(upstream):
    import subprocess
    return subprocess.check_output(["git", "-C", upstream, "rev-parse", "HEAD"], text=True).strip()


if __name__ == "__main__":
    main(*sys.argv[1:5])
