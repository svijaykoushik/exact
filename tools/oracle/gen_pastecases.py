#!/usr/bin/env python3
"""Writes testdata/paste-cases.tsv: paste-validation cases derived by hand from CopyPasteManager.cs.

Usage: gen_pastecases.py [output file]

Unlike the other vector files these are NOT results of running Microsoft code (there is no C# runtime to run it
with) and NOT assertions of upstream's tests (those are in paste-upstream.tsv). Each expected value was worked out
by reading CopyPasteManager.cs, and the rule that decides it is written in the last column so a reviewer can check
the case against the source. A difference found when replaying a case is settled by re-reading the C#, never by
changing the expectation to match the Kotlin.

Columns: id | mode | group | base | bits | settings | input | expected | rule   (expected: "accept" or "NoOp")
Settings: en (the default), de (decimal comma, group point), ar (Arabic-Indic digits, U+066B and U+066C).
"""
import os
import sys

S = "Standard"; SC = "Scientific"; P = "Programmer"; N = "None"
cases = []


def c(mode, base, bits, inp, expected, rule, group="-", settings="en"):
    cases.append((mode, group, base, bits, settings, inp, expected, rule))


def std(inp, exp, rule): c(S, "Unknown", "Unknown", inp, exp, rule)
def sci(inp, exp, rule): c(SC, "Unknown", "Unknown", inp, exp, rule)
def conv(inp, exp, rule): c(N, "Unknown", "Unknown", inp, exp, rule, group="Converter")
def prog(base, bits, inp, exp, rule): c(P, base, bits, inp, exp, rule)


A, X = "accept", "NoOp"
# --- standard
std("1" * 16, A, "operand length 16 is the limit (StandardScientificOperandLength)")
std("1" * 17, X, "operand length 17 > 16")
std("1." + "2" * 15, A, "a decimal point does not count: 16 digits")
std("1." + "2" * 16, X, "17 digits")
std("0." + "1" * 16, A, "a leading 0. does not count: 16 digits")
std("0." + "1" * 17, X, "17 digits after 0.")
std("1e1234", A, "exponent of 4 digits is the limit (MaxExponentLength) and is not counted in the length")
std("1e12345", X, "exponent of 5 digits: ExtractOperands returns no operands")
std("1e+1234", A, "a sign after e is a sign, not an operator; 4 exponent digits")
std("1e+12345", X, "5 exponent digits")
std("1e", X, "the e needs digits after it")
std("e5", X, "no mantissa")
std("1+2+3", A, "three operands, each a number")
std("+1" * 100, A, "100 operands (the leading + is a sign): at the limit")
std("+1" * 101, X, "the 101st operand: ExtractOperands clears the list")
std("2*3/4", A, "* and / split operands")
std("1+", X, "the empty operand after + matches no standard pattern")
std("5%", X, "% is not in the standard character set: skipped, operand '5%' fails the pattern")
std("  12  ", A, "spaces are removed first")
std(".5", A, "signed decimal float allows .5")
std("5.", A, "and 5.")
std(".", X, "needs a digit")
std("-", X, "needs a digit")
std("--5", X, "second sign is skipped as a sign too: operand '--5' fails the pattern")
std("1e5", A, "exponent notation")
std("5=", A, "one trailing = is dropped")
std("=", X, "empty after dropping the =")
std("1\u00a0234", A, "U+00A0 is in the unwanted set and is removed")
std("1\u2009234", X, "U+2009 is not removed and not allowed inside a number")
std("$5", A, "currency symbol removed; the original text is returned")
std("1" + " " * 511, A, "512 characters is the limit")
std("1" + " " * 512, X, "513 characters")
# --- scientific
sci("1" * 32, A, "operand length 32 is the limit")
sci("1" * 33, X, "33")
sci("((1))", A, "parentheses before and after")
sci("(1", A, "no balance check")
sci(")1", X, "a ) cannot start an operand")
sci("2^3", A, "^ splits operands")
sci("2^", A, "an empty operand matches the sign-only alternative")
sci("sin(2)", X, "letters other than e are skipped; 's','i','n' remain in the operand and fail")
sci("1e+5+2", A, "sign after e then an operator")
sci("(+-)", X, "no digit at all")
sci("-(-(5))", A, "signed parentheses")
# --- converter
conv("12.5", A, "decimal number")
conv("-5", A, "signed")
conv("1+2", X, "the whole text is one operand and is not a number")
conv("1" * 17, X, "converter operand length limit 16")
conv("1.5e3", X, "converter patterns have no exponent")
# --- programmer, hexadecimal
prog("Hex", "Byte", "FF", A, "2 digits, value 255 = max")
prog("Hex", "Byte", "100", X, "3 digits > 2")
prog("Hex", "Byte", "0xFF", A, "0x prefix is not counted")
prog("Hex", "Byte", "FFh", A, "h suffix is not counted")
prog("Hex", "Byte", "ffH", A, "suffix and digits are case-insensitive")
prog("Hex", "Byte", "FFu", A, "u suffix")
prog("Hex", "Byte", "G", X, "not a hex digit")
prog("Hex", "Byte", "0x", X, "prefix without digits")
prog("Hex", "Byte", "1_F", A, "_ between digit groups; value 31")
prog("Hex", "Byte", "_1", X, "separator must be between digits")
prog("Hex", "Word", "FFFF", A, "4 digits")
prog("Hex", "Word", "10000", X, "5 digits")
prog("Hex", "QWord", "F" * 16, A, "16 digits")
prog("Hex", "QWord", "1" + "F" * 16, X, "17 digits")
prog("Hex", "QWord", "0x0" + "F" * 16, X, "the length 17 after removing the 0x prefix is checked before the value")
# --- decimal
prog("Dec", "Byte", "127", A, "max 127")
prog("Dec", "Byte", "128", X, "128 > 127 and not negative")
prog("Dec", "Byte", "-128", A, "the magnitude of the most negative value is allowed")
prog("Dec", "Byte", "-129", X, "129 - 1 != 127")
prog("Dec", "Byte", "0n127", A, "0n prefix")
prog("Dec", "Byte", "+127", A, "plus sign")
prog("Dec", "Byte", "+128", X, "128 > 127")
prog("Dec", "Byte", "-128+1", A, "two operands")
prog("Dec", "Byte", "127+128", X, "second operand too large")
prog("Dec", "Word", "32767", A, "max")
prog("Dec", "Word", "32768", X, "above")
prog("Dec", "Word", "-32768", A, "most negative")
prog("Dec", "DWord", "2147483647", A, "max")
prog("Dec", "DWord", "2147483648", X, "above")
prog("Dec", "DWord", "-2147483648", A, "most negative")
prog("Dec", "QWord", "18446744073709551615", X, "20 digits > 19")
prog("Dec", "QWord", "-9223372036854775808", A, "most negative")
prog("Dec", "QWord", "-9223372036854775809", X, "one below")
prog("Dec", "Byte", "\uff11\uff12", X, "full-width digits match \\d (Unicode) but are not digits for TryOperandToULL")
# --- octal
prog("Oct", "Byte", "377", A, "max")
prog("Oct", "Byte", "400", X, "256 > 255")
prog("Oct", "Byte", "0o377", A, "0o prefix not counted")
prog("Oct", "Byte", "0t377", A, "0t prefix")
prog("Oct", "Byte", "378", X, "8 is not an octal digit")
prog("Oct", "Byte", "0377", X, "a leading 0 is not a prefix: 4 digits > 3")
# --- binary
prog("Bin", "Byte", "11111111", A, "8 digits")
prog("Bin", "Byte", "100000000", X, "9 digits")
prog("Bin", "Byte", "0b11111111", A, "0b prefix")
prog("Bin", "Byte", "11111111b", A, "b suffix")
prog("Bin", "Byte", "1111 1111", A, "the space is removed first")
prog("Bin", "Byte", "2", X, "not a binary digit")
# --- localization
c(S, "Unknown", "Unknown", "1.234,5", A, "decimal ',' becomes '.', then every '.' (the group separator) is removed: 12345", settings="de")
c(S, "Unknown", "Unknown", "1,5", A, "becomes 1.5, the group point is removed: 15", settings="de")
c(S, "Unknown", "Unknown", "12345678901234,567", X, "17 digits remain after the removals", settings="de")
c(S, "Unknown", "Unknown", "\u0661\u0662\u0663", A, "Arabic-Indic digits become 123", settings="ar")
c(S, "Unknown", "Unknown", "\u0661\u066b\u0665", A, "becomes 1.5", settings="ar")
c(S, "Unknown", "Unknown", "\u0661\u0662", X, "with en-US settings the digits are not converted and fail [0-9]", settings="en")
c(P, "Hex", "Byte", "\u0661F", A, "becomes 1F", settings="ar")


def main(out):
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Copyright (c) Microsoft Corporation. All rights reserved.\n# Licensed under the MIT License.\n")
        f.write("# Derived from microsoft/calculator: expectations worked out by hand from src/Calculator.ViewModels/Common/CopyPasteManager.cs by tools/oracle/gen_pastecases.py; not produced by running C#; do not edit.\n")
        f.write("# columns: id | mode | group | base | bits | settings | input | expected | rule (TAB-separated; \\t \\n \\\\ \\r escaped)\n")
        for i, (mode, group, base, bits, settings, inp, exp, rule) in enumerate(cases, 1):
            e = inp.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r")
            f.write("\t".join(["paste-cases/%d" % i, mode, group, base, bits, settings, e, exp, rule]) + "\n")
    print("%s: %d cases" % (out, len(cases)))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "testdata", "paste-cases.tsv"))
