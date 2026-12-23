#!/usr/bin/env python3
"""Generates testdata/oracle-generated.tsv: curated keystroke sequences with the oracle's results.

Usage: generate.py [output.tsv]     (needs build/oracle/oracle; see tools/oracle/README.md)
The case list below is the only input; running the script twice gives byte-identical output.
"""
import os
import subprocess
import sys
import oraclerun
import vectorfile as vf

# --- keystroke notation: whitespace-separated tokens ---------------------------------------
KEYS = {
    "+": "CommandADD", "-": "CommandSUB", "*": "CommandMUL", "/": "CommandDIV", "=": "CommandEQU",
    ".": "CommandPNT", "neg": "CommandSIGN", "C": "CommandCLEAR", "CE": "CommandCENTR", "bk": "CommandBACK",
    "%": "CommandPERCENT", "sqrt": "CommandSQRT", "sqr": "CommandSQR", "cube": "CommandCUB", "inv": "CommandREC",
    "(": "CommandOPENP", ")": "CommandCLOSEP", "^": "CommandPWR", "yroot": "CommandROOT", "fact": "CommandFAC",
    "ln": "CommandLN", "log": "CommandLOG", "10^": "CommandPOW10", "e^": "CommandPOWE", "pi": "CommandPI", "euler": "CommandEuler",
    "sin": "CommandSIN", "cos": "CommandCOS", "tan": "CommandTAN", "asin": "CommandASIN", "acos": "CommandACOS",
    "atan": "CommandATAN", "sinh": "CommandSINH", "cosh": "CommandCOSH", "tanh": "CommandTANH",
    "deg": "CommandDEG", "rad": "CommandRAD", "grad": "CommandGRAD", "inv-toggle": "CommandINV", "hyp": "CommandHYP",
    "exp": "CommandEXP", "fe": "CommandFE", "mod": "CommandMOD", "abs": "CommandAbs", "floor": "CommandFloor",
    "ceil": "CommandCeil", "dms": "CommandDMS", "2^": "CommandPOW2", "logy": "CommandLogBaseY", "cuberoot": "CommandCUBEROOT",
    "MS": "CommandSTORE", "MR": "CommandRECALL", "M+": "CommandMPLUS", "M-": "CommandMMINUS", "MC": "CommandMCLEAR",
    "and": "CommandAnd", "or": "CommandOR", "xor": "CommandXor", "not": "CommandNot", "nand": "CommandNand",
    "nor": "CommandNor", "lsh": "CommandLSHF", "rsh": "CommandRSHF", "rshl": "CommandRSHFL", "rol": "CommandROL",
    "ror": "CommandROR", "rolc": "CommandROLC", "rorc": "CommandRORC",
    "hex": "CommandHex", "dec": "CommandDec", "oct": "CommandOct", "bin": "CommandBin",
    "qword": "CommandQword", "dword": "CommandDword", "word": "CommandWord", "byte": "CommandByte",
    "A": "CommandA", "B": "CommandB", "C#": "CommandC", "D": "CommandD", "E": "CommandE", "F": "CommandF",
    "chop": "CommandCHOP", "com": "CommandCOM", "degrees": "CommandDegrees", "set-result": "CommandSET_RESULT",
    "mode-basic": "ModeBasic", "mode-sci": "ModeScientific", "mode-prog": "ModeProgrammer",
}


def keys(text):
    out = []
    for tok in text.split():
        if tok in KEYS:
            out.append(KEYS[tok])
        elif tok.isdigit():
            out.extend("Command" + d for d in tok)
        else:
            raise SystemExit("unknown key token %r" % tok)
    return out


# --- curated cases: (group, mode, keystrokes) -----------------------------------------------
CASES = []


def add(group, mode, *seqs):
    for s in seqs:
        CASES.append((group, mode, s))


add("standard-arith", "basic",
    "1 + 2 =", "5 - 8 =", "6 * 7 =", "1 / 3 =", "2 / 3 =", "1 / 7 =", "10 / 4 =", "0 . 1 + 0 . 2 =",
    "0 . 3 - 0 . 1 =", "9 9 9 9 9 9 9 9 9 9 9 9 9 9 9 9 + 1 =", "1 / 3 * 3 =", "1 0 0 0 0 0 0 0 * 1 0 0 0 0 0 0 0 =",
    "1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9 =", "5 + * 3 =", "5 * - 3 =", "5 + 3 = =", "5 + 3 = = =", "2 * 3 = = =",
    "7 - 2 = = =", "4 / 2 = = =", "1 + 2 + 3 + 4 =", "2 + 3 * 4 =", "2 * 3 + 4 =", "2 + 3 * 4 - 5 =")
add("standard-keys", "basic",
    "1 2 3 neg", "1 2 3 neg neg", "0 neg", "1 2 3 bk", "1 2 3 bk bk bk", "1 2 3 bk bk bk bk", "1 2 3 CE", "1 + 2 CE 5 =", "1 + 2 C", "1 2 . 5 neg",
    "1 . 5 . 5", ". 5", ". 0 0 0", "0 0 0 1", "1 + 2 = neg", "9 sqrt", "2 sqrt", "1 6 sqrt sqrt", "4 sqr", "0 . 5 sqr", "8 inv", "0 inv",
    "5 0 +  %", "2 0 0 + 1 0 %", "2 0 0 * 5 %", "5 %", "9 neg sqrt", "1 + 2 = sqr", "3 + sqrt", "5 * 2 neg =")
add("standard-errors", "basic",
    "1 / 0 =", "0 / 0 =", "5 / 0 = 1", "5 / 0 = C 1 + 1 =", "1 / 0 = CE", "1 / 0 = bk")
add("standard-max-digits", "basic",
    "1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6", "1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7", "0 . 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7",
    "1 2 3 4 5 6 7 8 9 0 1 2 3 . 4 5 6 7 8", "1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 neg",
    "9 9 9 9 9 9 9 9 9 9 9 9 9 9 9 9 * 9 9 9 9 9 9 9 9 9 9 9 9 9 9 9 9 =", "1 / 9 9 9 9 9 9 9 9 9 9 9 9 9 9 9 9 =")
add("memory", "basic",
    "5 MS", "5 MS C MR", "5 MS 3 M+ MR", "5 MS 3 M- MR", "5 MS MC MR", "5 MS 2 + MR =", "MR", "5 M+ 5 M+ MR", "1 2 MS 3 * MR =")
add("scientific-arith", "scientific",
    "2 + 3 * 4 =", "( 2 + 3 ) * 4 =", "2 * ( 3 + 4 ) =", "( 1 + 2 ) * ( 3 + 4 ) =", "( ( 1 + 2 ) * 3 ) =", "( 1 + 2", "( 1 + 2 )", ")", "( ) =",
    "2 ^ 3 =", "2 ^ 0 . 5 =", "2 ^ 1 0 =", "2 ^ 1 0 0 =", "0 ^ 0 =", "2 ^ 3 neg =", "2 ^ 3 ^ 2 =", "2 yroot 8 =", "8 yroot 3 =", "2 7 cuberoot",
    "2 + 3 * 4 ^ 2 =", "3 mod 2 =", "1 0 mod 3 =", "1 0 neg mod 3 =", "5 mod 0 =", "1 + 2 * 3 - 4 / 5 =", "2 * 3 = * 4 =")
add("scientific-functions", "scientific",
    "9 0 sin", "3 0 sin", "6 0 cos", "4 5 tan", "9 0 tan", "0 sin", "1 asin", "2 asin", "0 acos", "1 atan",
    "1 ln", "0 ln", "1 neg ln", "e^ 1", "1 e^", "1 0 log", "1 0 0 log", "0 log", "3 10^", "1 0 neg 10^", "2 2^", "3 0 neg 2^",
    "5 fact", "0 fact", "1 neg fact", "0 . 5 fact", "1 0 0 fact", "1 7 0 fact", "1 7 1 fact", "3 sqr", "2 cube", "3 cube neg", "5 inv", "pi", "pi * 2 =", "pi sin",
    "1 sinh", "1 cosh", "1 tanh", "1 hyp sin", "1 inv-toggle sin", "2 abs", "5 neg abs", "2 . 7 floor", "2 . 2 ceil", "2 . 7 neg floor", "2 . 2 neg ceil",
    "9 0 deg sin", "1 rad sin", "1 0 0 grad sin", "3 0 dms", "1 . 5 dms")
add("scientific-exp", "scientific",
    "1 2 3 exp 4", "1 exp 1 0 =", "1 . 5 exp 3 + 1 =", "1 exp 2 0", "1 exp 3 0 0 =", "5 fe", "0 . 0 0 1 fe", "1 2 3 4 5 fe")
add("scientific-big", "scientific",
    "9 9 9 9 9 9 9 9 9 9 ^ 9 9 =", "1 0 ^ 1 0 0 0 =", "1 0 ^ 1 0 0 0 0 =", "1 0 ^ 1 0 0 0 0 0 =", "2 ^ 0 . 5 ^ 2 =", "1 / 3 + 1 / 3 + 1 / 3 =",
    "1 / 3 * 3 =", "2 sqrt sqr", "2 sqrt sqr - 2 =", "pi - 3 =", "1 0 ^ 2 0 =", "1 0 ^ 2 0 neg =", "0 . 0 0 0 0 0 0 1 * 0 . 0 0 0 0 0 0 1 =")
add("mode-changes", "basic",
    "1 2 3 mode-sci", "1 2 3 mode-sci mode-basic", "1 + 2 mode-sci 3 =", "1 + 2 mode-prog", "1 2 3 mode-prog mode-basic",
    "5 MS mode-sci MR", "5 MS mode-prog MR", "mode-sci 1 + 2 = mode-basic")
add("programmer-basic", "programmer",
    "1 0 0", "1 0 0 hex", "2 5 5 hex", "2 5 5 bin", "2 5 5 oct", "hex F F", "hex F F dec", "hex F F bin", "hex F F oct", "bin 1 0 1 0 dec", "oct 7 7 7 dec",
    "1 2 3 neg", "1 2 3 neg hex", "1 2 3 neg bin", "hex A B C D E F", "5 + 3 =", "5 - 8 =", "5 - 8 = hex", "7 / 2 =", "7 / 2 = * 2 =", "0 / 0 =", "1 / 0 =",
    "1 0 mod 3 =", "1 0 neg mod 3 =")
add("programmer-bitwise", "programmer",
    "5 3 and", "5 3 and =", "5 and 3 =", "5 or 3 =", "5 xor 3 =", "5 not", "0 not", "5 nand 3 =", "5 nor 3 =", "5 lsh 1 =", "5 lsh 6 3 =", "5 lsh 6 4 =", "1 6 rsh 2 =",
    "1 neg rsh 1 =", "1 neg rshl 1 =", "5 rol", "5 ror", "5 rolc", "5 rorc", "1 rol", "1 ror", "1 2 8 rol", "1 2 8 ror", "1 not")
add("programmer-word-size", "programmer",
    "byte 1 2 7 + 1 =", "byte 1 2 7 + 1 = hex", "byte 2 5 5", "byte 2 5 6", "byte 1 neg", "byte 1 neg hex", "byte 1 2 8 neg hex", "word 3 2 7 6 7 + 1 =", "word 6 5 5 3 5 hex",
    "dword 2 1 4 7 4 8 3 6 4 7 + 1 =", "qword 9 2 2 3 3 7 2 0 3 6 8 5 4 7 7 5 8 0 7 + 1 =", "qword 1 neg hex", "dword 1 neg hex", "word 1 neg hex",
    "byte 2 0 0 * 2 =", "word 2 0 0 0 0 * 2 =", "qword 9 9 9 9 9 9 9 9 9 9 * 9 9 9 9 9 9 9 9 9 9 =", "byte 5 lsh 4 =", "byte 1 6 rsh 2 =", "byte 1 rol", "byte 1 2 8 rol", "byte 1 ror", "byte 1 rolc", "byte 1 rorc",
    "hex byte F F", "hex byte F F F", "hex F F F F byte", "hex F F F F F F F F word", "word byte", "dec 3 0 0 byte")
add("programmer-bitedit", "programmer",
    "CommandBINPOS0", "CommandBINPOS1", "CommandBINPOS7", "CommandBINPOS7 hex", "byte CommandBINPOS7", "byte CommandBINPOS7 CommandBINPOS7", "qword CommandBINPOS63", "qword CommandBINPOS63 hex")


# Keys that the random engine sequences (gen_engine.py) do not use: Int/Frac, complement, degrees, set-result and the
# bit-edit positions. Added after the groups above so their ids and results do not change.
add("keys-chop", "basic", "1 . 5 chop", "5 chop", "chop", "2 . 7 neg chop", "1 . 5 inv-toggle chop", "1 + 2 . 5 chop =")
add("keys-chop", "scientific", "1 . 5 chop", "2 . 7 neg chop", "1 . 5 inv-toggle chop", "2 . 7 neg inv-toggle chop", "5 chop", "chop",
    "1 + 2 . 5 chop =", "1 + 2 . 5 inv-toggle chop =", "0 . 0 0 1 chop", "1 2 3 4 . 5 6 inv-toggle chop")
add("keys-chop", "programmer", "5 chop", "chop")
add("keys-com", "basic", "5 com", "0 com", "1 2 . 5 com")
add("keys-com", "scientific", "5 com", "0 com", "1 2 . 5 com", "5 neg com", "1 + 2 com =", "5 com com")
add("keys-com", "programmer", "5 com", "0 com", "5 com hex", "hex F F com", "1 2 3 neg com", "byte 5 com", "byte 5 com hex", "word 5 com hex",
    "dword 5 com hex", "5 com com", "5 + 3 com =", "bin 1 0 1 com", "oct 7 com")
add("keys-degrees", "scientific", "1 2 . 5 degrees", "9 0 degrees", "2 . 5 dms", "2 . 5 dms degrees", "3 0 neg degrees", "degrees", "1 . 3 0 degrees dms",
    "1 + 2 . 5 degrees =", "1 . 5 degrees degrees", "1 . 5 inv-toggle degrees")
add("keys-degrees", "basic", "1 2 . 5 degrees", "3 0 neg degrees")
add("keys-degrees", "programmer", "1 2 degrees", "degrees")
add("keys-set-result", "basic", "5 MS 7 set-result", "5 MS 7 + set-result =", "1 + 2 = set-result", "3 MS 4 + 5 set-result", "set-result", "5 MS 7 set-result MR",
    "5 MS 1 + 2 = set-result * 2 =", "5 MS 7 set-result set-result", "5 MS 7 set-result MR MR", "1 + set-result", "1 + 2 = set-result = =", "5 MS 1 2 set-result 3")
add("keys-set-result", "scientific", "5 MS 7 set-result", "5 MS ( 1 + set-result", "( 1 + 2 ) set-result", "5 MS 2 + 3 * set-result =", "set-result", "5 MS 1 0 set-result 2")
add("keys-set-result", "programmer", "5 MS 7 set-result", "5 MS hex F set-result", "set-result", "5 MS byte 1 2 7 set-result")
_have = {(m, q) for _, m, q in CASES}
for n in range(64):
    if ("programmer", "CommandBINPOS%d" % n) not in _have:  # 0, 1, 7 and 63 are curated above
        add("keys-bitedit", "programmer", "CommandBINPOS%d" % n)
for w in ("dword", "word", "byte"):
    for n in (0, 7, 8, 15, 16, 31, 32, 63):
        if ("programmer", "%s CommandBINPOS%d" % (w, n)) not in _have:
            add("keys-bitedit", "programmer", "%s CommandBINPOS%d" % (w, n))
add("keys-bitedit", "programmer", "1 0 CommandBINPOS2", "1 0 CommandBINPOS2 CommandBINPOS2", "CommandBINPOS3 CommandBINPOS5", "5 + CommandBINPOS1", "5 + CommandBINPOS1 =",
    "hex F F CommandBINPOS4", "CommandBINPOS63 CommandBINPOS62", "CommandBINPOS63 dec", "byte CommandBINPOS7 dec", "1 2 8 byte CommandBINPOS7", "1 2 3 neg CommandBINPOS0")

# Added after the mutation check (change engine-core, decision 12): sequences that the random alphabets did not reach.
# The inverse flag is cleared by pi and e; the previous operator is remembered across a closing parenthesis.
add("keys-inverse-reset", "scientific", "inv-toggle pi", "inv-toggle pi sin", "inv-toggle pi inv-toggle sin", "inv-toggle euler", "inv-toggle euler sin",
    "inv-toggle euler ln", "inv-toggle pi ln", "inv-toggle pi tan", "inv-toggle pi cos", "inv-toggle pi 10^", "inv-toggle euler 10^")
add("keys-paren-prevop", "scientific",
    "( 2 * 3 ) + ^ 2 =", "( 2 * 3 ) + * 2 =", "( 1 + 2 ) * ^ 2 =", "2 + ( 3 * 4 ) ^ 2 =", "( 2 ^ 3 ) + * 4 =", "( 2 ^ 3 ) * + 4 =",
    "( 2 * 3 ) ^ + 2 =", "( 2 + 3 ) * 4 ^ 2 =", "( 2 * 3 ) + 4 ^ 2 * 5 =", "( 2 ^ 3 ) + 4 * 5 =", "( 2 * 3 ) - 4 ^ 2 =", "( 2 ^ 3 ) * 4 + 5 =",
    "1 + ( 2 * 3 ) + * 4 =", "( 2 * 3 ) + + * 4 =",
    "( 1 + 2 * 3 ) + * 2 =", "( 1 + 2 * 3 ) + ^ 2 =", "( 1 + 2 * 3 ) * + 2 =", "( 1 + 2 * 3 ^ 2 ) + * 2 =", "( 1 + 2 * 3 ^ 2 ) * ^ 2 =",
    "( 2 * 3 + 4 ) * + 2 =", "( 2 ^ 3 * 4 + 5 ) + * 2 =", "( 1 + 2 * 3 ) + * =", "( 1 + 2 * 3 ) - ^ =",
    "( 1 + =", "( 2 * 3 + =", "( 1 + 2 * =", "( 1 + 2 sqr + =", "( 1 + 2 * 3 sqr * =", "( 5 + 3 ) * ( 1 + =", "5 MS ( 1 + MR =", "( 1 + ( 2 * =", "( 2 * 3 ) + ^ * 4 =", "( 1 + ( 2 * 3 ) ) + ^ 2 =", "( 1 + ( 2 ^ 3 ) ) * + 2 =",
    "( 2 * 3 ) + ^ =", "( 2 ^ 3 ) + * =", "( 2 * 3 ) + ^", "( 2 ^ 3 ) * +", "( 2 * 3 ) =", "( 2 * 3 ) = =", "( 2 * 3 ) + = =",
    "( 2 ^ 3 ) * 2 = =", "( 2 * 3 ) ^ 2 = =", "( 1 + 2 ) ^ ( 1 + 2 ) =", "( 1 + 2 ) ( 3 + 4 ) =")


def tokens_to_names(seq):
    names = []
    for tok in seq.split():
        if tok.startswith("Command"):
            names.append(tok)
        else:
            names.extend(keys(tok))
    return names


def main(out):
    commit = subprocess.check_output(["git", "-C", os.path.join(oraclerun.ROOT, "build", "oracle", "upstream"), "rev-parse", "HEAD"], text=True).strip()
    table = vf.load_commands(oraclerun.COMMANDS)
    vectors, counters, seen = [], {}, set()
    for group, mode, seq in CASES:
        names = tokens_to_names(seq)
        unknown = [n for n in names if n not in table]
        if unknown:
            raise SystemExit("unknown command names %s in %r" % (unknown, seq))
        key = (mode, tuple(names))
        if key in seen:
            raise SystemExit("duplicate case: %s %r" % (mode, seq))
        seen.add(key)
        counters[group] = counters.get(group, 0) + 1
        vectors.append({"id": "oracle/%s/%d" % (group, counters[group]), "mode": mode, "commands": names,
                        "primary": "", "expression": "", "error": "", "provenance": "oracle " + commit})
    for v, (primary, expr, err) in zip(vectors, oraclerun.run(vectors)):
        v["primary"], v["expression"], v["error"] = primary, expr, err
    header = [
        "Copyright (c) Microsoft Corporation. All rights reserved.",
        "Licensed under the MIT License.",
        "Derived from microsoft/calculator: results produced by running the upstream CalcManager engine (src/CalcManager).",
        "Expectations generated by tools/oracle/generate.py from the case list in that script; do not edit.",
        "Engine locale: US separators (. , 3;0). Modes: basic = standard; scientific and programmer send ModeScientific / ModeProgrammer first.",
    ]
    vf.write(out, header, vectors)
    print("generated %d vectors" % len(vectors))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(oraclerun.ROOT, "testdata", "oracle-generated.tsv"))
