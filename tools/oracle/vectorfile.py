"""Reading and writing the golden-vector file format (see testdata/README.md)."""
import re

FIELDS = ["id", "mode", "commands", "primary", "expression", "error", "provenance"]
CALLBACKS = "callbacks"  # optional column, declared in the "# columns:" header line
STATE = "state"  # optional column after callbacks: manager state (memory strings, history items, notifications)
OPTIONAL = [CALLBACKS, STATE]
MODES = ("basic", "scientific", "programmer")
NOT_ASSERTED = "@"


def esc(s):
    return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")


def unesc(s):
    out, i = [], 0
    while i < len(s):
        c = s[i]
        if c == "\\" and i + 1 < len(s):
            n = s[i + 1]
            if n not in "\\tn":
                raise ValueError("bad escape \\%s" % n)
            out.append({"\\": "\\", "t": "\t", "n": "\n"}[n])
            i += 2
        elif c == "\\":
            raise ValueError("dangling backslash")
        else:
            out.append(c)
            i += 1
    return "".join(out)


def write(path, header_lines, vectors):
    """vectors: list of dicts with FIELDS keys (commands: list of names)."""
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        for h in header_lines:
            f.write("# " + h + "\n")
        extra = []
        for name in OPTIONAL:
            has = any(name in v for v in vectors)
            if has and not all(name in v for v in vectors):
                raise ValueError("%s must be given for every vector or for none" % name)
            if has:
                extra.append(name)
        if STATE in extra and CALLBACKS not in extra:
            raise ValueError("the state column needs the callbacks column")
        cols = FIELDS + extra
        f.write("# columns: " + " | ".join(cols) + " (TAB-separated; \\t \\n \\\\ escaped)\n")
        for v in vectors:
            row = [v["id"], v["mode"], " ".join(v["commands"]), v["primary"], v["expression"], v["error"], v["provenance"]]
            row += [v[name] for name in extra]
            for cell in row[:3] + row[5:]:
                if "\t" in cell or "\n" in cell:
                    raise ValueError("tab/newline in non-text field of %s" % v["id"])
            f.write("\t".join(esc(c) for c in row) + "\n")


def read(path):
    vectors = []
    with open(path, encoding="utf-8") as f:
        lines = f.read().split("\n")
    columns = list(FIELDS)
    for line in lines:
        if line.startswith("# columns:"):
            declared = [c.strip() for c in line[len("# columns:"):].split("(")[0].split("|")]
            columns = columns + [c for c in declared if c in OPTIONAL]
    for n, line in enumerate(lines, 1):
        if not line or line.startswith("#"):
            continue
        cells = line.split("\t")
        if len(cells) != len(columns):
            raise ValueError("%s:%d: expected %d fields, found %d" % (path, n, len(columns), len(cells)))
        v = dict(zip(columns, (unesc(c) for c in cells)))
        v["commands"] = v["commands"].split(" ") if v["commands"] else []
        vectors.append(v)
    return vectors


def load_commands(path):
    table = {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            if line.startswith("#") or not line.strip():
                continue
            name, ident = line.rstrip("\n").split("\t")
            table[name] = int(ident)
    return table


MODE_COMMAND = {"basic": None, "scientific": "ModeScientific", "programmer": "ModeProgrammer"}


def load_ops(path):
    """testdata/manager-ops.tsv: name TAB arg (none|index|flag) TAB description."""
    ops = {}
    with open(path, encoding="utf-8") as f:
        for line in f:
            if line.startswith("#") or not line.strip():
                continue
            name, arg = line.rstrip("\n").split("\t")[:2]
            ops[name] = arg
    return ops


def check_token(token, table, ops):
    """Raises ValueError unless token is a command name or a manager operation with the argument it takes."""
    if token in table:
        return
    name, colon, arg = token.partition(":")
    if name not in ops:
        raise ValueError("unknown command or operation %r" % token)
    if ops[name] == "none":
        if colon:
            raise ValueError("operation %r takes no argument" % name)
    elif not (colon and arg.isdigit()):
        raise ValueError("operation %r needs a numeric argument: %r" % (name, token))


def command_ids(v, table):
    """Tokens for the oracle: numeric ids for keys, the operation text itself for manager operations."""
    names = ([MODE_COMMAND[v["mode"]]] if MODE_COMMAND[v["mode"]] else []) + v["commands"]
    return [table[n] if n in table else n for n in names]


SEPARATORS_RE = re.compile(r"^# separators: decimal=(\S) thousand=(\S) grouping=((?:\d+;)*0)\s*$")


def separators_line(decimal, thousand, grouping):
    """The header text (without the "# " write() adds) that declares a file's separators; validates the three values."""
    line = "separators: decimal=%s thousand=%s grouping=%s" % (decimal, thousand, grouping)
    if not SEPARATORS_RE.match("# " + line) or len(decimal) != 1 or len(thousand) != 1:
        raise ValueError("invalid separators: %r" % line)
    return line  # write() adds the "# " prefix


def read_separators(path):
    """(decimal, thousand, grouping) declared in the file's header, or None; an invalid declaration raises ValueError."""
    with open(path, encoding="utf-8") as f:
        for n, line in enumerate(f.read().split("\n"), 1):
            if line.startswith("# separators:"):
                m = SEPARATORS_RE.match(line)
                if not m:
                    raise ValueError("%s:%d: invalid separators declaration" % (path, n))
                return m.groups()
    return None
