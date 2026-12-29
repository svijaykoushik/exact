#!/usr/bin/env python3
# Derived from microsoft/calculator (MIT), Copyright (c) Microsoft Corporation:
#   src/Calculator.ViewModels/DataLoaders/UnitConverterDataLoader.cs
#   src/Calculator.ViewModels/Common/NavCategory.cs
#   src/Calculator/Resources/en-US/Resources.resw
"""Reads the upstream unit tables and writes them in the forms this project needs.

usage:
  gen_units.py <upstream-dir> oracle <region> <out.tsv>   table for the oracle driver, one region
  gen_units.py <upstream-dir> kotlin <out.kt>             the Kotlin table of calc-units (added with the engine)

The oracle form has the region-dependent source/target flags already evaluated here (in Python), so the
Kotlin evaluation of the same expressions is checked against the converter run on this table.

Oracle table lines (TAB separated, '#' lines are comments):
  C  id  supportsNegative(0|1)  name
  U  categoryId  unitId  isSource(0|1)  isTarget(0|1)  isWhimsical(0|1)  name  abbreviation
  R  fromUnitId  toUnitId  ratio  offset  offsetFirst(0|1)
Units of a category appear in upstream display order. Numbers are Python repr of the IEEE double, which
reads back exactly.
"""
import re
import sys
import xml.etree.ElementTree as ET

LOADER = "src/Calculator.ViewModels/DataLoaders/UnitConverterDataLoader.cs"
NAVCAT = "src/Calculator.ViewModels/Common/NavCategory.cs"
RESW = "src/Calculator/Resources/en-US/Resources.resw"

# Upstream order of the converter categories (Currency first, as `converterModes`).
HEADER = ("# Derived from microsoft/calculator (MIT), Copyright (c) Microsoft Corporation.\n"
          "# Source: UnitConverterDataLoader.cs, NavCategory.cs, en-US Resources.resw at the commit pinned in NOTICE.\n")


def read(up, rel):
    with open(f"{up}/{rel}", encoding="utf-8") as f:
        return f.read()


def csharp_to_py(expr):
    e = expr.strip()
    e = e.replace("_regionCode", "region").replace("&&", " and ").replace("||", " or ")
    e = re.sub(r"!(?!=)", " not ", e)
    e = re.sub(r"\btrue\b", "True", e)
    e = re.sub(r"\bfalse\b", "False", e)
    return e


def split_top(s):
    out, depth, cur, quote = [], 0, "", False
    for ch in s:
        if ch == '"':
            quote = not quote
        if not quote:
            if ch in "([":
                depth += 1
            elif ch in ")]":
                depth -= 1
            elif ch == "," and depth == 0:
                out.append(cur.strip())
                cur = ""
                continue
        cur += ch
    if cur.strip():
        out.append(cur.strip())
    return out


class Tables:
    def __init__(self, up):
        src = read(up, LOADER)
        self.consts = {m.group(1): int(m.group(2))
                       for m in re.finditer(r"private const int (\w+) = (\d+);", src)}
        # region flags, in source order
        seg = src[src.index("// Determine region-dependent flags"):src.index("// Build categories")]
        self.flags = [(m.group(1), m.group(2).strip())
                      for m in re.finditer(r"bool (\w+) =\s*(.+?);", seg, re.S)]
        # categories
        nav = read(up, NAVCAT)
        ids = {m.group(1): int(m.group(2)) for m in re.finditer(r"private const int (\w+)Id = (\d+);", nav)}
        modes = re.search(r"var converterModes = new\[\]\s*\{(.*?)\};", src, re.S).group(1)
        self.modes = re.findall(r"ViewMode\.(\w+)", modes)
        neg = {}
        for m in re.finditer(r"ViewMode = ViewMode\.(\w+), SerializationId = \w+, .*?SupportsNegative = (\w+) \}", nav):
            neg[m.group(1)] = m.group(2) == "SupportsNegative"
        resw = {}
        for d in ET.parse(f"{up}/{RESW}").getroot().iter("data"):
            v = d.find("value")
            resw[d.get("name")] = v.text if v is not None and v.text is not None else ""
        self.resw = resw
        self.cats = []
        for mode in self.modes:
            key = f"CategoryName_{mode}"
            name = resw.get(key + "Text", resw.get(key, mode))
            self.cats.append((ids[mode], mode, neg[mode], name))
        self.cat_id = {mode: i for i, mode, _, _ in self.cats}
        # units
        self.units = []  # (mode, unitConstName, nameKey, abbrKey, order, srcExpr, tgtExpr, whimsical, condExpr)
        lines = src.splitlines()
        for i, line in enumerate(lines):
            m = re.match(r"\s*AddUnit\((.*)\);\s*$", line)
            if not m:
                continue
            args = split_top(m.group(1))
            mode = args[0].split(".")[1]
            cond = None
            j = i - 1
            while j >= 0 and lines[j].strip() == "{":
                j -= 1
            c = re.match(r"\s*if \((\w+)\)\s*$", lines[j]) if j >= 0 else None
            if c and j < i:
                cond = c.group(1)
            src_e = args[5] if len(args) > 5 else "false"
            tgt_e = args[6] if len(args) > 6 else "false"
            whim = (args[7] if len(args) > 7 else "false") == "true"
            self.units.append((mode, args[1], args[2].strip('"'), args[3].strip('"'), int(args[4]),
                               src_e, tgt_e, whim, cond))
        # factors
        self.factors = {}
        for m in re.finditer(r"\[ViewMode\.(\w+)\] = new Dictionary<int, double>\s*\{(.*?)\n\s*\},", src, re.S):
            d = {}
            for e in re.finditer(r"\{\s*(\w+),\s*([^}]+?)\s*\}", m.group(2)):
                d[e.group(1)] = float(eval(e.group(2).strip()))
            self.factors[m.group(1)] = d
        # temperature
        self.explicit = {}
        blk = src[src.index("var explicitConversions"):src.index("// Build unit lookup by ID")]
        for m in re.finditer(r"\[(\w+)\] = new Dictionary<int, \(double, double, bool\)>\s*\{(.*?)\n\s*\},", blk, re.S):
            d = []
            for e in re.finditer(r"\{\s*(\w+),\s*\(([^)]*)\)\s*\}", m.group(2)):
                r, o, f = [x.strip() for x in e.group(2).split(",")]
                d.append((e.group(1), float(r), float(o), f == "true"))
            self.explicit[m.group(1)] = d

    def flag_values(self, region):
        env = {"region": region}
        for name, expr in self.flags:
            env[name] = bool(eval(csharp_to_py(expr), {}, env))
        return env

    def res(self, key):
        # Upstream looks one name up with a trailing space in its key (a typo); the key without it is used.
        k = key.strip()
        return self.resw.get(k, self.resw.get(k + "Text", ""))


def region_units(t, region):
    """Units of one region: [(categoryId, mode, unitId, const, isSource, isTarget, isWhimsical, name, abbr)],
    categories in upstream order, units in display order, region flags evaluated here."""
    env = t.flag_values(region)
    by_cat = {}
    for u in t.units:
        if u[8] is not None and not env[u[8]]:
            continue
        by_cat.setdefault(u[0], []).append(u)
    rows = []
    for cid, mode, _, _ in t.cats:
        for u in sorted(by_cat.get(mode, []), key=lambda x: x[4]):
            _, const, nk, ak, order, se, te, whim, cond = u
            s = bool(eval(csharp_to_py(se), {}, dict(env)))
            g = bool(eval(csharp_to_py(te), {}, dict(env)))
            rows.append((cid, mode, t.consts[const], const, s, g, whim, t.res(nk), t.res(ak)))
    return rows


def write_oracle(t, region, out):
    lines = [HEADER.rstrip("\n"), f"# region {region}"]
    for cid, mode, neg, name in t.cats:
        lines.append(f"C\t{cid}\t{int(neg)}\t{name}")
    rows = region_units(t, region)
    cat_units = {}
    unit_rows = []
    for cid, mode, uid, const, s, g, w, n, a in rows:
        unit_rows.append((cid, uid, s, g, w, n, a))
        cat_units.setdefault(mode, []).append((uid, const))
    for cid, uid, s, g, w, n, a in unit_rows:
        lines.append(f"U\t{cid}\t{uid}\t{int(s)}\t{int(g)}\t{int(w)}\t{n}\t{a}")
    # ratios
    temp_units = {t.consts[k] for k in t.explicit}
    for mode, units in cat_units.items():
        facts = t.factors.get(mode, {})
        for uid, const in units:
            if const in t.explicit:
                for tgt, r, o, f in t.explicit[const]:
                    lines.append(f"R\t{uid}\t{t.consts[tgt]}\t{r!r}\t{o!r}\t{int(f)}")
                continue
            if const not in facts:
                continue
            sf = facts[const]
            for tid, tconst in units:
                tf = facts.get(tconst)
                if tf is not None and tf > 0:
                    lines.append(f"R\t{uid}\t{tid}\t{sf / tf!r}\t{0.0!r}\t0")
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    n_units = len(unit_rows)
    sys.stderr.write(f"gen_units oracle {region}: {len(t.cats)} categories, {n_units} units, "
                     f"{sum(1 for l in lines if l.startswith('R'))} ratios\n")


def kstr(x):
    return '"' + x.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


def kexpr(t, expr, prefix):
    """C# boolean expression -> Kotlin, with the region flags read from `prefix` (for example `f.`)."""
    e = " ".join(expr.split()).replace("_regionCode", prefix + "region")
    names = sorted((n for n, _ in t.flags), key=len, reverse=True)
    return re.sub(r"\b(" + "|".join(names) + r")\b", prefix + r"\1", e)


def write_kotlin(t, out):
    L = []
    a = L.append
    a("// Copyright (c) Microsoft Corporation. All rights reserved.")
    a("// Licensed under the MIT License.")
    a("//")
    a("// Derived from microsoft/calculator: src/Calculator.ViewModels/DataLoaders/UnitConverterDataLoader.cs, "
      "src/Calculator.ViewModels/Common/NavCategory.cs, src/Calculator/Resources/en-US/Resources.resw")
    a("//")
    a("// Generated by tools/oracle/gen_units.py from the upstream commit pinned in NOTICE; do not edit.")
    a("// Left out on purpose: Currency, and the whimsical units (see openspec change units-converter).")
    a("package io.github.svijaykoushik.exact.calcunits")
    a("")
    a("/** The region-dependent switches of upstream's data loader, evaluated for one two-letter region code. */")
    a("internal class RegionFlags(val region: String) {")
    for name, expr in t.flags:
        a("    val %s: Boolean = %s" % (name, kexpr(t, expr, "")))
    a("}")
    a("")
    a("internal class CategoryDef(val id: Int, val name: String, val supportsNegative: Boolean)")
    a("")
    a("/** One unit of a category; [source] and [target] are upstream's default-selection flags, [availableIn] the region condition. */")
    a("internal class UnitDef(")
    a("    val categoryId: Int,")
    a("    val id: Int,")
    a("    val name: String,")
    a("    val abbreviation: String,")
    a("    val source: (RegionFlags) -> Boolean,")
    a("    val target: (RegionFlags) -> Boolean,")
    a("    val availableIn: ((RegionFlags) -> Boolean)?,")
    a(")")
    a("")
    a("internal class ConversionDef(val ratio: Double, val offset: Double, val offsetFirst: Boolean)")
    a("")
    a("internal object UnitTable {")
    a("    /** Converter categories in upstream order (Currency is not offered). */")
    a("    val categories: List<CategoryDef> = listOf(")
    for cid, mode, neg, name in t.cats:
        if mode != "Currency":
            a("        CategoryDef(%d, %s, %s)," % (cid, kstr(name), "true" if neg else "false"))
    a("    )")
    a("")
    a("    /** Non-whimsical units, categories in upstream order, each category in upstream display order. */")
    a("    val units: List<UnitDef> = listOf(")
    n_units = 0
    for cid, mode, neg, name in t.cats:
        for u in sorted((x for x in t.units if x[0] == mode and not x[7]), key=lambda x: x[4]):
            _, const, nk, ak, order, se, te, whim, cond = u
            n_units += 1
            a("        UnitDef(%d, %d, %s, %s, { f -> %s }, { f -> %s }, %s)," % (
                cid, t.consts[const], kstr(t.res(nk)), kstr(t.res(ak)), kexpr(t, se, "f."), kexpr(t, te, "f."),
                "{ f -> %s }" % kexpr(t, cond, "f.") if cond else "null"))
    a("    )")
    a("")
    a("    /** Size of one unit in the category's base unit (upstream's `conversionFactors`); the ratio of a pair is source / target. */")
    a("    val factors: Map<Int, Double> = mapOf(")
    whim = {t.consts[x[1]] for x in t.units if x[7]}
    for mode, d in t.factors.items():
        for const, v in d.items():
            if t.consts[const] not in whim:
                a("        %d to %r," % (t.consts[const], v))
    a("    )")
    a("")
    a("    /** Temperature pairs: upstream's explicit ratio, offset and offset-first flag, by source unit then target unit. */")
    a("    val temperature: Map<Int, Map<Int, ConversionDef>> = mapOf(")
    for src, items in t.explicit.items():
        a("        %d to mapOf(" % t.consts[src])
        for tgt, r, o, f in items:
            a("            %d to ConversionDef(%r, %r, %s)," % (t.consts[tgt], r, o, "true" if f else "false"))
        a("        ),")
    a("    )")
    a("}")
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(L) + "\n")
    sys.stderr.write("gen_units kotlin: %d categories, %d units, %d factors\n" % (
        len(t.cats) - 1, n_units, sum(len(d) for d in t.factors.values())))


def main():
    if len(sys.argv) < 4:
        sys.exit(__doc__)
    up, kind = sys.argv[1], sys.argv[2]
    t = Tables(up)
    if kind == "oracle" and len(sys.argv) == 5:
        write_oracle(t, sys.argv[3], sys.argv[4])
    elif kind == "kotlin" and len(sys.argv) == 4:
        write_kotlin(t, sys.argv[3])
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main()
