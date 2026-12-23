#!/usr/bin/env python3
"""Extracts the paste-validation cases of upstream's CopyPasteManagerTests.cs into testdata/paste-upstream.tsv.

Usage: extract_paste.py <upstream checkout> <output file>

Only the tests built from `string[]` lists and a `foreach (var data in <list>)` loop that asserts
`Validate<...>PasteExpression(data)` equals `data` (accepted) or "NoOp" (rejected) are extracted, plus the
`cases` tuple list of ProgrammerPrefixedValuesRespectByteAndWordRanges. The other tests of the file are
transcribed by hand in PasteUpstreamTest.kt. No C# is run: the expected value is what the test asserts.
Columns: id | mode | base | bits | input | expected ("accept" or "NoOp"); \\t \\n \\\\ escaped as in the other vector files.
"""
import os
import re
import sys

HELPERS = {  # helper name -> (mode, group, base, bits) as the C# helpers pass them
    "ValidateStandardPasteExpression": ("Standard", "-", "Unknown", "Unknown"),
    "ValidateScientificPasteExpression": ("Scientific", "-", "Unknown", "Unknown"),
    "ValidateConverterPasteExpression": ("None", "Converter", "Unknown", "Unknown"),
}
for base in ("Hex", "Dec", "Oct", "Bin"):
    for bits, name in (("QWord", "Qword"), ("DWord", "Dword"), ("Word", "Word"), ("Byte", "Byte")):
        HELPERS["ValidateProgrammer%s%sPasteExpression" % (base, name)] = ("Programmer", "-", base, bits)

STRING = re.compile(r'"((?:[^"\\]|\\.)*)"')
ESC = {"n": "\n", "r": "\r", "t": "\t", "f": "\f", "v": "\v", "0": "\0", "a": "\a", "b": "\b", '"': '"', "\\": "\\", "'": "'"}


def unescape(s):
    out, i = [], 0
    while i < len(s):
        c = s[i]
        if c != "\\":
            out.append(c)
            i += 1
            continue
        n = s[i + 1]
        if n == "x":  # C# \x takes 1 to 4 hex digits
            m = re.match(r"[0-9A-Fa-f]{1,4}", s[i + 2:])
            out.append(chr(int(m.group(0), 16)))
            i += 2 + len(m.group(0))
        elif n == "u":
            out.append(chr(int(s[i + 2:i + 6], 16)))
            i += 6
        elif n in ESC:
            out.append(ESC[n])
            i += 2
        else:
            raise SystemExit("unsupported escape \\%s in %r" % (n, s))
    return "".join(out)


def elements(body):
    """Splits the body of a C# array initializer into string values; `"a" + "b"` is one element."""
    items, cur, pos = [], None, 0
    for m in re.finditer(r'"(?:[^"\\]|\\.)*"|,|\+|//[^\n]*', body):
        t = m.group(0)
        between = body[pos:m.start()].strip()
        if between:
            raise SystemExit("unparsed text in array: %r" % between)
        pos = m.end()
        if t == ",":
            if cur is not None:
                items.append(cur)
            cur = None
        elif t == "+" or t.startswith("//"):
            continue
        else:
            cur = (cur or "") + unescape(t[1:-1])
    if body[pos:].strip():
        raise SystemExit("unparsed text at end of array: %r" % body[pos:])
    if cur is not None:
        items.append(cur)
    return items


def main(upstream, out):
    src = open(os.path.join(upstream, "src/Calculator.Tests/CopyPasteManagerTests.cs"), encoding="utf-8").read()
    arrays = {}
    # arrays are re-declared per mode block; the foreach that follows uses the most recent declaration of its name
    tokens = list(re.finditer(r"string\[\]\s+(\w+)\s*=\s*\{(.*?)\n?\s*\};|foreach\s*\(\s*var\s+data\s+in\s+(\w+)\s*\)\s*Assert\.AreEqual\(\s*(?:(\w+)\(data\)\s*,\s*(data|\"NoOp\")|(data|\"NoOp\")\s*,\s*(\w+)\(data\))\s*\)", src, re.S))
    rows, test_name_at = [], [(m.start(), m.group(1)) for m in re.finditer(r"public void (\w+)\(\)", src)]

    def test_of(pos):
        name = None
        for p, n in test_name_at:
            if p < pos:
                name = n
        return name

    loops = sum(1 for m in tokens if not m.group(1))
    expected_loops = len(re.findall(r"foreach\s*\(\s*var\s+data\s+in", src))
    if loops != expected_loops:
        raise SystemExit("extracted %d of %d foreach loops: the test file has a shape this script does not read" % (loops, expected_loops))
    counters = {}
    for m in tokens:
        if m.group(1):
            arrays[m.group(1)] = elements(m.group(2))
            continue
        arr = m.group(3)
        helper = m.group(4) or m.group(7)
        exp = m.group(5) or m.group(6)
        if helper not in HELPERS:
            raise SystemExit("unknown helper %s" % helper)
        mode, group, base, bits = HELPERS[helper]
        test = test_of(m.start())
        for data in arrays[arr]:
            key = (test, helper)
            counters[key] = counters.get(key, 0) + 1
            rows.append(("paste/%s/%s/%d" % (test, helper.replace("Validate", "").replace("PasteExpression", ""), counters[key]),
                         mode, group, base, bits, data, "accept" if exp == "data" else "NoOp"))
    # the tuple list
    m = re.search(r"var cases = new\[\]\s*\{(.*?)\n\s*\};", src, re.S)
    for i, c in enumerate(re.finditer(r'\(Value:\s*"((?:[^"\\]|\\.)*)",\s*Base:\s*NumberBase\.(\w+)Base,\s*Length:\s*BitLength\.BitLength(\w+),\s*Expected:\s*"((?:[^"\\]|\\.)*)"\)', m.group(1)), 1):
        value, base, bits, expected = unescape(c.group(1)), c.group(2), c.group(3), unescape(c.group(4))
        rows.append(("paste/ProgrammerPrefixedValuesRespectByteAndWordRanges/%d" % i, "Programmer", "-", base,
                     {"QWord": "QWord", "DWord": "DWord", "Word": "Word", "Byte": "Byte"}[bits], value, "accept" if expected == value else expected))
    ids = [r[0] for r in rows]
    assert len(ids) == len(set(ids))

    def esc(s):
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r") if False else s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Copyright (c) Microsoft Corporation. All rights reserved.\n# Licensed under the MIT License.\n")
        f.write("# Derived from microsoft/calculator: src/Calculator.Tests/CopyPasteManagerTests.cs (the list-driven tests); extracted by tools/oracle/extract_paste.py; do not edit.\n")
        f.write("# The expected value is what the C# test asserts; no C# was run. Carriage returns are written as U+000D by the escape \\r.\n")
        f.write("# columns: id | mode | group | base | bits | input | expected (TAB-separated; \\t \\n \\\\ \\r escaped)\n")
        for r in rows:
            cells = list(r)
            cells[5] = cells[5].replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r")
            f.write("\t".join(cells) + "\n")
    print("%s: %d cases" % (out, len(rows)))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
