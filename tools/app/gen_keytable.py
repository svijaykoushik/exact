#!/usr/bin/env python3
"""Generates app/src/main/res/values/keys.xml and app/src/main/java/com/even/calculator/design/KeyTable.kt.

One row per `Key` of calc-core's session package: (name, label, spoken description, role). Labels are the symbols on the
key (the decimal point is the locale's); descriptions are string resources so that they can be translated.
Usage: python3 tools/app/gen_keytable.py   (from the repository root)
"""
import os
import re

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
D, O, F, E, C = "Digit", "Operator", "Function", "Equals", "Clear"
ROWS = [
    ("Zero", "0", "zero", D), ("One", "1", "one", D), ("Two", "2", "two", D), ("Three", "3", "three", D),
    ("Four", "4", "four", D), ("Five", "5", "five", D), ("Six", "6", "six", D), ("Seven", "7", "seven", D),
    ("Eight", "8", "eight", D), ("Nine", "9", "nine", D), ("Decimal", "\u0000decimal", "decimal point", D),
    ("Add", "+", "plus", O), ("Subtract", "\u2212", "minus", O), ("Multiply", "\u00d7", "times", O), ("Divide", "\u00f7", "divided by", O),
    ("Equals", "=", "equals", E), ("Negate", "\u00b1", "plus minus", D), ("Percent", "%", "percent", F),
    ("Reciprocal", "\u00b9\u2044\u2093", "reciprocal", F), ("Square", "x\u00b2", "square", F), ("SquareRoot", "\u00b2\u221ax", "square root", F),
    ("Clear", "C", "clear", C), ("ClearEntry", "CE", "clear entry", C), ("Backspace", "\u0000backspace", "backspace", C),
    ("OpenParenthesis", "(", "open parenthesis", F), ("CloseParenthesis", ")", "close parenthesis", F),
    ("Pi", "\u03c0", "pi", F), ("Euler", "e", "Euler's number", F), ("Random", "rand", "random number", F),
    ("Exp", "exp", "exponent", F), ("Factorial", "n!", "factorial", F), ("Mod", "mod", "modulo", F),
    ("Cube", "x\u00b3", "cube", F), ("CubeRoot", "\u00b3\u221ax", "cube root", F), ("Power", "x\u02b8", "x to the power y", F),
    ("YRoot", "\u02b8\u221ax", "y th root of x", F), ("TenPowerX", "10\u02e3", "ten to the power x", F),
    ("TwoPowerX", "2\u02e3", "two to the power x", F), ("EPowerX", "e\u02e3", "e to the power x", F),
    ("Log", "log", "logarithm base ten", F), ("Ln", "ln", "natural logarithm", F), ("LogBaseY", "log\u1d67x", "logarithm base y", F),
    ("Abs", "|x|", "absolute value", F), ("Floor", "\u230ax\u230b", "floor", F), ("Ceil", "\u2308x\u2309", "ceiling", F), ("Dms", "dms", "degrees minutes seconds", F),
    ("Sin", "sin", "sine", F), ("Cos", "cos", "cosine", F), ("Tan", "tan", "tangent", F),
    ("Sec", "sec", "secant", F), ("Csc", "csc", "cosecant", F), ("Cot", "cot", "cotangent", F),
    ("ArcSin", "sin\u207b\u00b9", "inverse sine", F), ("ArcCos", "cos\u207b\u00b9", "inverse cosine", F), ("ArcTan", "tan\u207b\u00b9", "inverse tangent", F),
    ("ArcSec", "sec\u207b\u00b9", "inverse secant", F), ("ArcCsc", "csc\u207b\u00b9", "inverse cosecant", F), ("ArcCot", "cot\u207b\u00b9", "inverse cotangent", F),
    ("Sinh", "sinh", "hyperbolic sine", F), ("Cosh", "cosh", "hyperbolic cosine", F), ("Tanh", "tanh", "hyperbolic tangent", F),
    ("Sech", "sech", "hyperbolic secant", F), ("Csch", "csch", "hyperbolic cosecant", F), ("Coth", "coth", "hyperbolic cotangent", F),
    ("ArcSinh", "sinh\u207b\u00b9", "inverse hyperbolic sine", F), ("ArcCosh", "cosh\u207b\u00b9", "inverse hyperbolic cosine", F),
    ("ArcTanh", "tanh\u207b\u00b9", "inverse hyperbolic tangent", F), ("ArcSech", "sech\u207b\u00b9", "inverse hyperbolic secant", F),
    ("ArcCsch", "csch\u207b\u00b9", "inverse hyperbolic cosecant", F), ("ArcCoth", "coth\u207b\u00b9", "inverse hyperbolic cotangent", F),
    ("Degrees", "DEG", "angle unit degrees", F), ("Radians", "RAD", "angle unit radians", F), ("Grads", "GRAD", "angle unit gradians", F),
    ("FToE", "F-E", "fixed or exponential notation", F),
    ("HexA", "A", "hexadecimal digit A", D), ("HexB", "B", "hexadecimal digit B", D), ("HexC", "C", "hexadecimal digit C", D),
    ("HexD", "D", "hexadecimal digit D", D), ("HexE", "E", "hexadecimal digit E", D), ("HexF", "F", "hexadecimal digit F", D),
    ("And", "AND", "bitwise and", F), ("Or", "OR", "bitwise or", F), ("Xor", "XOR", "bitwise exclusive or", F),
    ("Nand", "NAND", "bitwise not and", F), ("Nor", "NOR", "bitwise not or", F), ("Not", "NOT", "bitwise not", F),
    ("LeftShift", "<<", "shift left", F), ("RightShift", ">>", "arithmetic shift right", F),
    ("LogicalRightShift", ">>>", "logical shift right", F),
    ("RotateLeft", "RoL", "rotate left", F), ("RotateRight", "RoR", "rotate right", F),
    ("RotateLeftCarry", "RoL C", "rotate left through carry", F), ("RotateRightCarry", "RoR C", "rotate right through carry", F),
]


def snake(name):
    return re.sub(r"(?<!^)(?=[A-Z])", "_", name).lower()


def check_against_key_kt():
    with open(os.path.join(ROOT, "calc-core", "src", "main", "kotlin", "com", "even", "calculator", "calccore", "session", "Key.kt"), encoding="utf-8") as f:
        text = f.read()
    names = re.findall(r"\b([A-Z][A-Za-z0-9]*)\(Command\.", text)
    have = [r[0] for r in ROWS]
    if sorted(names) != sorted(have):
        raise SystemExit("Key.kt and gen_keytable.py differ: only in Key.kt %s, only here %s" % (sorted(set(names) - set(have)), sorted(set(have) - set(names))))


def main():
    check_against_key_kt()
    res = ['<?xml version="1.0" encoding="utf-8"?>', "<!-- Generated by tools/app/gen_keytable.py; do not edit. -->", "<resources>"]
    for name, label, desc, role in ROWS:
        res.append('    <string name="key_%s">%s</string>' % (snake(name), desc.replace("'", "\\'")))
    res.append("</resources>")
    with open(os.path.join(ROOT, "app", "src", "main", "res", "values", "keys.xml"), "w", encoding="utf-8") as f:
        f.write("\n".join(res) + "\n")
    kt = ["// Generated by tools/app/gen_keytable.py; do not edit.", "", "package io.github.svijaykoushik.exact.design", "",
          "import io.github.svijaykoushik.exact.R", "import io.github.svijaykoushik.exact.calccore.session.Key", "",
          "/** What the screen shows for a [Key]: its symbol (null: an icon or the locale's decimal point), its spoken description and its role. */",
          "internal class KeyInfo(val label: String?, val description: Int, val role: KeyRole)", "",
          "internal fun Key.info(): KeyInfo = when (this) {"]
    for name, label, desc, role in ROWS:
        lab = "null" if label.startswith("\u0000") else '"%s"' % label.replace("\\", "\\\\").replace('"', '\\"')
        kt.append("    Key.%s -> KeyInfo(%s, R.string.key_%s, KeyRole.%s)" % (name, lab, snake(name), role))
    kt.append("}")
    with open(os.path.join(ROOT, "app", "src", "main", "java", "com", "even", "calculator", "design", "KeyTable.kt"), "w", encoding="utf-8") as f:
        f.write("\n".join(kt) + "\n")
    print("%d keys" % len(ROWS))


main()
