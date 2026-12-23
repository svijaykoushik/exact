"""The ratpack-ops vector family: single Ratpack operations on raw representations.

Columns (TAB-separated, \\t \\n \\\\ escaped): id | history | op | radix | precision | operands | expected | provenance
  history   comma-separated radix/precision ChangeConstants calls applied before the request ("" = none)
  operands  space-separated operands (text operands may not contain spaces)
  expected  result in the oracle's encoding, or throw:0x<code>
Raw number: S:E:L0,L1,...   (S = + or -, E decimal exponent, limbs hex, least significant first)
Raw rational: <number>|<number>
"""
import os
import re
import subprocess
import vectorfile as vf

FIELDS = ["id", "history", "op", "radix", "precision", "operands", "expected", "provenance"]
NUM_RE = re.compile(r"^[+-]:-?\d+:(?:[0-9a-f]{1,8}(?:,[0-9a-f]{1,8})*)?$")
ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
ORACLE = os.path.join(ROOT, "build", "oracle", "oracle-ratpack")


def valid_raw(s):
    """True if s is a well-formed raw number or rational (structure and 32-bit limbs only)."""
    return all(NUM_RE.match(part) for part in s.split("|")) and s.count("|") <= 1


def write(path, header, vectors):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        for h in header:
            f.write("# " + h + "\n")
        f.write("# columns: " + " | ".join(FIELDS) + " (TAB-separated; \\t \\n \\\\ escaped)\n")
        for v in vectors:
            row = [v["id"], v["history"], v["op"], str(v["radix"]), str(v["precision"]), " ".join(v["operands"]), v["expected"], v["provenance"]]
            f.write("\t".join(vf.esc(c) for c in row) + "\n")


def read(path):
    out = []
    with open(path, encoding="utf-8") as f:
        for n, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line or line.startswith("#"):
                continue
            cells = line.split("\t")
            if len(cells) != len(FIELDS):
                raise ValueError("%s:%d: expected %d fields, found %d" % (path, n, len(FIELDS), len(cells)))
            v = dict(zip(FIELDS, (vf.unesc(c) for c in cells)))
            v["radix"], v["precision"] = int(v["radix"]), int(v["precision"])
            v["operands"] = v["operands"].split(" ") if v["operands"] else []
            out.append(v)
    return out


class OracleFailure(Exception):
    pass


def request_line(v):
    return "\t".join([v["op"], str(v["radix"]), str(v["precision"])] + [vf.esc(o) if " " not in o else o for o in v["operands"]])


def run(vectors, chunk=200, timeout=30):
    """Fills in each vector's 'expected' by running the oracle; one process per history.

    Raises OracleFailure naming the request if the oracle hangs or dies, so nothing is skipped silently.
    """
    by_history = {}
    for v in vectors:
        by_history.setdefault(v["history"], []).append(v)
    for history, group in by_history.items():
        for i in range(0, len(group), chunk):
            part = group[i:i + chunk]
            if not _try(history, part, timeout):
                for v in part:  # find the culprit
                    if not _try(history, [v], 10):
                        raise OracleFailure("oracle hung or crashed on %s (history %r): %s" % (v["id"], history, request_line(v)))
                raise OracleFailure("oracle failed on a chunk but not on single requests (history %r)" % history)


def _try(history, part, timeout):
    inp = "".join(request_line(v) + "\n" for v in part)
    try:
        p = subprocess.run([ORACLE, history], input=inp, capture_output=True, text=True, timeout=timeout)
    except subprocess.TimeoutExpired:
        return False
    lines = p.stdout.split("\n")[:-1]
    if p.returncode != 0 or len(lines) != len(part):
        return False
    for v, line in zip(part, lines):
        if line.startswith("error:"):
            raise OracleFailure("oracle driver rejected %s: %s (%s)" % (v["id"], request_line(v), line))
        v["expected"] = line
    return True
