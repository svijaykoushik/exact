"""Runs vectors through the built oracle (build/oracle/oracle)."""
import os
import subprocess
import vectorfile as vf

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
ORACLE = os.path.join(ROOT, "build", "oracle", "oracle")
RESW = os.path.join(ROOT, "build", "oracle", "upstream", "src", "Calculator", "Resources", "en-US", "CEngineStrings.resw")
COMMANDS = os.path.join(ROOT, "testdata", "commands.tsv")


def run(vectors, callbacks=False, timeout=None, state=False, separators=None, radix=False):
    """Returns a list of (primary, expression, error) for each vector, using one oracle process.

    separators=(decimal, thousand, grouping) overrides the engine's separator strings (en-US when None).
    With callbacks=True each result has a fourth element, the callback counts string; with state=True a further
    element, the manager state string (needs the oracle's --state option). radix=True (with state) appends the
    programmer radix renderings to the state string (the oracle's --radix option)."""
    if not os.path.exists(ORACLE):
        raise SystemExit("oracle not built: run tools/oracle/build.sh")
    table = vf.load_commands(COMMANDS)
    stdin = "".join(" ".join(str(i) for i in vf.command_ids(v, table)) + "\n" for v in vectors)
    p = subprocess.run([ORACLE, RESW] + (['--callbacks'] if callbacks else []) + (['--state'] if state else []) + (['--radix'] if radix else []) + (['--decimal', separators[0], '--thousand', separators[1], '--grouping', separators[2]] if separators else []), input=stdin, capture_output=True, text=True, encoding="utf-8", timeout=timeout)
    lines = p.stdout.split("\n")
    if lines and lines[-1] == "":
        lines.pop()
    if p.returncode != 0 or len(lines) != len(vectors):
        raise SystemExit("oracle exited with %d after %d of %d cases: %s" % (p.returncode, len(lines), len(vectors), p.stderr.strip()))
    out = []
    for line in lines:
        cells = line.split("\t")
        if len(cells) != 3 + (1 if callbacks else 0) + (1 if state else 0):
            raise SystemExit("bad oracle output line: %r" % line)
        out.append((vf.unesc(cells[0]), vf.unesc(cells[1]), cells[2]) + tuple(cells[3:-1] + [vf.unesc(cells[-1])] if state else cells[3:]))
    return out
