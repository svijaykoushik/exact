#!/usr/bin/env python3
"""Generates the ratpack-ops vector files in testdata/ from the oracle.

Usage: gen_ratpack.py [family ...] [--out DIR]     (default: all families, DIR = testdata)
Deterministic: a seeded random.Random per family plus the fixed boundary lists below.
"""
import os
import random
import subprocess
import sys
import rpvectors as rp

SEED = 20261221
BASEX = 2 ** 31
HISTORIES = ["10/32", "10/128", "16/64", "2/64,10/128", "10/128,8/32"]
PRECISIONS = [16, 32, 64, 128]


def commit():
    return subprocess.check_output(["git", "-C", os.path.join(rp.ROOT, "build", "oracle", "upstream"), "rev-parse", "HEAD"], text=True).strip()


# ---- raw operand generation ------------------------------------------------------------------
def fmt(sign, exp, limbs):
    return "%s:%d:%s" % (sign, exp, ",".join("%x" % l for l in limbs))


def boundary_numbers(radix):
    top = radix - 1
    return [
        fmt("+", 0, [0]), fmt("+", 0, [1]), fmt("-", 0, [1]), fmt("+", 0, [2]), fmt("+", 0, [top]), fmt("-", 0, [top]),
        fmt("+", 0, [0, 1]), fmt("+", 0, [top, top]), fmt("+", 1, [1]), fmt("+", -1, [1]), fmt("+", 0, [1, 0, 1]),
        fmt("+", 2, [top, 1]), fmt("-", -2, [1, top]),
    ]


def random_number(rnd, radix, max_limbs=8):
    n = rnd.choice([1, 1, 2, 2, 3, 4, 5, max_limbs])
    limbs = []
    for _ in range(n):
        kind = rnd.random()
        if kind < 0.1:
            limbs.append(0)
        elif kind < 0.2:
            limbs.append(radix - 1)
        elif kind < 0.3:
            limbs.append(1)
        else:
            limbs.append(rnd.randrange(radix))
    if limbs[-1] == 0 and n > 1:
        limbs[-1] = rnd.randrange(1, radix)
    return fmt(rnd.choice("+-"), rnd.randint(-3, 3), limbs)


def is_zero(raw):
    limbs = raw.split(":")[2].split(",")
    return all(int(l, 16) == 0 for l in limbs)


# ---- families --------------------------------------------------------------------------------
class Family:
    def __init__(self, name):
        self.name, self.rnd, self.items = name, random.Random("%s/%d" % (name, SEED)), []

    def add(self, op, radix, precision, operands, history=None):
        self.items.append({"op": op, "radix": radix, "precision": precision, "operands": operands,
                           "history": history if history is not None else self.rnd.choice(HISTORIES)})


def family_numprim(f, per_op=250):
    rnd = f.rnd
    RADIXES = [2, 8, 10, 16, BASEX]
    binary_radix = ["addnum", "mulnum", "remnum", "divnum"]
    for op in binary_radix:
        for radix in RADIXES:
            if op == "divnum" and radix == BASEX:
                continue  # upstream does not terminate on some inputs; the engine never uses it (design.md)
            bs = boundary_numbers(radix)
            pairs = [(a, b) for a in bs for b in bs]
            rnd.shuffle(pairs)
            pairs = pairs[:40] + [(random_number(rnd, radix), random_number(rnd, radix)) for _ in range(per_op // 5)]
            for a, b in pairs:
                if op in ("remnum", "divnum") and is_zero(b):
                    continue  # zero divisor: upstream loops forever / returns garbage (design.md)
                f.add(op, radix, rnd.choice(PRECISIONS), [a, b])
    for op in ("mulnumx", "divnumx"):
        bs = boundary_numbers(BASEX)
        pairs = [(a, b) for a in bs for b in bs]
        pairs += [(random_number(rnd, BASEX), random_number(rnd, BASEX)) for _ in range(per_op)]
        for a, b in pairs:
            if op == "divnumx" and is_zero(b):
                continue
            f.add(op, BASEX, rnd.choice(PRECISIONS), [a, b])
    for radix in RADIXES:
        for _ in range(per_op // 4):
            f.add("numpowi32", radix, rnd.choice(PRECISIONS), [random_number(rnd, radix, 3), str(rnd.randint(0, 12))])
    for _ in range(per_op // 2):
        f.add("numpowi32x", BASEX, rnd.choice(PRECISIONS), [random_number(rnd, BASEX, 3), str(rnd.randint(0, 12))])
    for _ in range(per_op):
        a, b = random_number(rnd, BASEX), random_number(rnd, BASEX)
        if rnd.random() < 0.5:
            b = "+" + a[1:]
        f.add("gcd", BASEX, 128, [a, b])
    for op in ("equnum", "lessnum"):
        for radix in (10, BASEX):
            bs = boundary_numbers(radix)
            for a in bs:
                for b in bs:
                    f.add(op, radix, 128, [a, b])
            for _ in range(per_op):
                a = random_number(rnd, radix)
                b = a if rnd.random() < 0.3 else random_number(rnd, radix)
                f.add(op, radix, 128, [a, b])
    for a in boundary_numbers(10) + [random_number(rnd, 10) for _ in range(20)]:
        f.add("zernum", 10, 128, [a])


INT_BOUNDARY = [0, 1, -1, 2, 7, 10, 15, 16, 255, 256, 65535, 65536, 2 ** 31 - 1, -2 ** 31, -2 ** 31 + 1, 2 ** 32 - 1, 2 ** 31, 123456789, -123456789]


def family_conv(f, per_op=120):
    rnd = f.rnd
    for radix in (2, 8, 10, 16, BASEX):
        for v in INT_BOUNDARY + [rnd.randint(-2 ** 31, 2 ** 31 - 1) for _ in range(per_op // 4)]:
            f.add("i32tonum", radix, 128, [str(max(-2 ** 31, min(v, 2 ** 31 - 1)))])
        for v in [x for x in INT_BOUNDARY if x >= 0] + [rnd.randint(0, 2 ** 32 - 1) for _ in range(per_op // 4)]:
            f.add("Ui32tonum", radix, 128, [str(v)])
    for v in INT_BOUNDARY:
        f.add("i32torat", 10, 128, [str(max(-2 ** 31, min(v, 2 ** 31 - 1)))])
    for v in [x for x in INT_BOUNDARY if x >= 0] + [rnd.randint(0, 2 ** 32 - 1) for _ in range(per_op // 4)]:
        f.add("Ui32torat", 10, 128, [str(v)])
    for radix in (2, 8, 10, 16):
        bs = boundary_numbers(radix)
        for a in bs + [random_number(rnd, radix, 6) for _ in range(per_op)]:
            f.add("numtorat", radix, rnd.choice(PRECISIONS), [a])
            f.add("numtoi32", radix, 128, [a])
            f.add("nRadixxtonum", radix, rnd.choice(PRECISIONS), [a])
        for a in boundary_numbers(BASEX) + [random_number(rnd, BASEX, 6) for _ in range(per_op)]:
            f.add("numtonRadixx", radix, 128, [a])
        for n in range(0, 26):
            f.add("i32factnum", radix, 128, [str(n)])
        for start, stop in [(1, 5), (-3, 3), (0, 0), (5, 1), (-5, -1), (1, 20), (0, 12)] + [(rnd.randint(-6, 8), rnd.randint(-6, 20)) for _ in range(10)]:
            f.add("i32prodnum", radix, 128, [str(start), str(stop)])


CONST_NAMES = [
    "num_one", "num_two", "num_five", "num_six", "num_ten",
    "ln_ten", "ln_two", "rat_zero", "rat_neg_one", "rat_one", "rat_two", "rat_six", "rat_half", "rat_ten", "pt_eight_five",
    "pi", "pi_over_two", "two_pi", "one_pt_five_pi", "e_to_one_half", "rat_exp", "rad_to_deg", "rad_to_grad",
    "rat_qword", "rat_dword", "rat_word", "rat_byte", "rat_360", "rat_400", "rat_180", "rat_200", "rat_nRadix",
    "rat_smallest", "rat_negsmallest", "rat_max_exp", "rat_min_exp", "rat_max_fact", "rat_min_fact", "rat_max_i32", "rat_min_i32",
    "g_ratio",
]
CONST_HISTORIES = ["", "10/32", "8/32", "2/32", "16/16", "10/128", "10/128,10/32", "10/128,10/32,10/128", "16/64", "2/64,10/128", "10/128,10/32,10/128,16/64", "16/64,10/128,2/64", "10/32,16/64,10/32"]


# (history, radix, precision) combinations the engine itself would use: the history ends in the radix and precision of the call.
RAT_SETUPS = [("10/32", 10, 32), ("10/128", 10, 128), ("16/64", 16, 64), ("8/32", 8, 32), ("2/64", 2, 64),
              ("2/64,10/128", 10, 128), ("10/128,8/32", 8, 32), ("10/32,10/128", 10, 128)]


def int_number(sign, value, exp=0):
    """A number in the internal radix 2^31 for a non-negative Python integer."""
    limbs = []
    while True:
        limbs.append(value % BASEX)
        value //= BASEX
        if value == 0:
            break
    return fmt(sign, exp, limbs)


def int_rat(num, den=1, exp_p=0, exp_q=0):
    return int_number("-" if num < 0 else "+", abs(num), exp_p) + "|" + int_number("+", den, exp_q)


def random_rat(rnd, max_limbs=3):
    kind = rnd.random()
    if kind < 0.25:
        return int_rat(rnd.randint(-1000, 1000), rnd.randint(1, 1000))
    if kind < 0.35:
        return int_rat(rnd.choice([0, 1, -1, 2, 10]), rnd.choice([1, 2, 3, 10]))
    if kind < 0.45:
        return int_rat(rnd.randint(-2 ** 40, 2 ** 40), rnd.randint(1, 2 ** 20))
    p = random_number(rnd, BASEX, max_limbs)
    q = random_number(rnd, BASEX, max_limbs)
    q = "+" + q[1:]
    if is_zero(q):
        q = int_number("+", 1)
    return p + "|" + q


INT_LIMIT_RATS = [int_rat(v) for v in (0, 1, -1, 2 ** 31 - 1, 2 ** 31, -2 ** 31, -2 ** 31 - 1, 2 ** 32 - 1, 2 ** 32, 2 ** 32 + 1, -2 ** 32)] + [
    int_rat(2 ** 32 - 1, 2), int_rat(2 ** 31 * 2 + 1, 2), int_rat(-(2 ** 31) * 2 - 1, 2), int_rat(2 ** 31 - 1, 3), int_rat(7, 2), int_rat(-7, 2),
    int_rat(-1, 3), int_rat(1, 3), int_rat(2 ** 33, 3), int_rat(-2 ** 33, 3)]


def family_rat(f, per_op=130):
    rnd = f.rnd

    def setup():
        return rnd.choice(RAT_SETUPS)

    for op in ["addrat", "subrat", "_addrat", "_subrat", "mulrat", "divrat", "rat_equ", "rat_neq", "rat_lt", "rat_le", "rat_gt", "rat_ge"]:
        specials = [int_rat(v, d) for v in (0, 1, -1, 5) for d in (1, 2, 3)]
        for i in range(per_op):
            h, radix, prec = setup()
            a = rnd.choice(specials) if i % 4 == 0 else random_rat(rnd)
            b = rnd.choice(specials) if i % 5 == 0 else random_rat(rnd)
            if i % 7 == 0:
                b = a  # equal operands, and near-equal below
            if i % 11 == 0:
                b = a.split("|")[0] + "|" + a.split("|")[1]  # same value, same denominators
            f.add(op, radix, prec, [a, b], history=h)
    for op in ["trimit", "gcdrat", "flatrat", "intrat", "fracrat"]:
        for i in range(per_op):
            h, radix, prec = setup()
            a = rnd.choice(INT_LIMIT_RATS) if i % 3 == 0 else random_rat(rnd)
            if op == "gcdrat" and any(is_zero(part) for part in a.split("|")):
                # upstream frees the shared gcd result twice when either part is zero (use after free): not generated, see design.md
                continue
            f.add(op, radix, prec, [a], history=h)
    for i in range(per_op):
        h, radix, prec = setup()
        f.add("ratpowi32", radix, prec, [random_rat(rnd, 2), str(rnd.choice([0, 1, 2, 3, 5, 8, 13, -1, -2, -3, 31, 32, rnd.randint(0, 40), rnd.randint(-40, 0)]))], history=h)
    for op in ["rattoi32", "rattoUi32"]:
        for i in range(per_op):
            h, radix, prec = setup()
            a = rnd.choice(INT_LIMIT_RATS) if i % 2 == 0 else random_rat(rnd)
            f.add(op, radix, prec, [a], history=h)
    # Precision sweeps: trimit only acts when the numbers are long relative to the precision, and its
    # `trim > g_ratio` test has an edge that a handful of random precisions would not reach.
    for history, radix in (("10/32", 10), ("16/64", 16)):
        for limbs in (4, 6, 8, 12):
            a = int_rat(rnd.randrange(1, BASEX ** limbs), rnd.randrange(1, BASEX ** limbs))
            b = int_rat(rnd.randrange(1, BASEX ** limbs), rnd.randrange(1, BASEX ** limbs))
            for prec in range(1, 90):
                f.add("trimit", radix, prec, [a], history=history)
                if prec % 3 == 0:
                    f.add("mulrat", radix, prec, [a, b], history=history)
                if prec % 5 == 0:
                    f.add("addrat", radix, prec, [a, b], history=history)
    # Results that _snaprat must turn into zero: a sum that cancels to far below the larger operand.
    for k in range(2, 9):
        n = BASEX ** k
        for history, radix, prec in RAT_SETUPS[:4]:
            for sign in (1, -1):
                f.add("addrat", radix, prec, [int_rat(sign * (n - 1), n), int_rat(-sign, 1)], history=history)
                f.add("subrat", radix, prec, [int_rat(sign * 1, 1), int_rat(sign * (n - 1), n)], history=history)
                f.add("addrat", radix, prec, [int_rat(sign, 1), int_rat(sign, n)], history=history)


ALPHABET = {2: "01", 8: "01234567", 10: "0123456789", 16: "0123456789ABCDEF"}
TEXT_FIXED = ["", "0", "-0", "+5", "-5", ".5", "5.", ".", "-", "+", "0.000", "00012", "-0.0", "0.", "1e5", "1e+5", "1e-5", "1^5", "1^-5", "1e5e5",
              "1..2", "--1", "1.2.3", "12x", "e5", "^5", "0e0", "1.5e-3", "9", "8", "2", "a", "A", "f", "ff", "FF", "fF.e", "0.1e", "1e", "1^", "-.5e2",
              "000", "0.0e5", "00.5", "1_0", "1@", "12345678901234567890123456789012345678901234567890", "0.00000000000000000000000000000000000000000001",
              "123456789012345678901234567890.123456789012345678901234567890", "1e99", "1e-99", "٣", "é", "1,5"]


def random_text(rnd, radix):
    digits = ALPHABET[radix]
    parts = []
    if rnd.random() < 0.3:
        parts.append(rnd.choice("+-"))
    n = rnd.choice([1, 2, 3, 5, 8, 12, 20, 35, 45])
    mant = "".join(rnd.choice(digits) for _ in range(n))
    if rnd.random() < 0.5 and n > 1:
        k = rnd.randrange(0, n + 1)
        mant = mant[:k] + "." + mant[k:]
    if rnd.random() < 0.15:
        mant = "0" * rnd.randint(1, 4) + mant
    parts.append(mant)
    if rnd.random() < 0.35:
        parts.append(rnd.choice(["e", "^"]) if radix == 10 else "^")
        if rnd.random() < 0.4:
            parts.append(rnd.choice("+-"))
        parts.append("".join(rnd.choice(digits) for _ in range(rnd.randint(1, 3))))
    text = "".join(parts)
    if rnd.random() < 0.08:
        pos = rnd.randrange(len(text) + 1)
        text = text[:pos] + rnd.choice("x-+.e^ ") .strip() + text[pos:]
    return text


def random_long_number(rnd, radix):
    n = rnd.choice([1, 3, 8, 15, 16, 17, 18, 30, 33, 34, 35, 36, 40, 70])
    limbs = [rnd.randrange(radix) for _ in range(n)]
    if rnd.random() < 0.3:
        limbs = [0] * rnd.randint(1, n) + limbs[:max(1, n // 2)]
    if rnd.random() < 0.15:
        limbs = [radix - 1] * n
    if limbs[-1] == 0:
        limbs[-1] = rnd.randrange(1, radix)
    exp = rnd.choice([-40, -35, -34, -33, -20, -10, -5, -3, -2, -1, 0, 0, 1, 2, 3, 5, 10, 20, 33, 40])
    return fmt(rnd.choice("+-"), exp, limbs)


def family_text(f, per_radix=140):
    rnd = f.rnd
    for radix in (2, 8, 10, 16):
        setups = [x for x in RAT_SETUPS if x[1] == radix] or [x for x in RAT_SETUPS if x[1] == 10]
        for text in TEXT_FIXED + [random_text(rnd, radix) for _ in range(per_radix)]:
            if " " in text:
                continue
            h, r, prec = rnd.choice(setups)
            f.add("StringToNumber", radix, rnd.choice([prec, 4, 8, 16, 32, 128]), [text.replace("\\", "\\\\")], history=h)
        for _ in range(per_radix):
            h, r, prec = rnd.choice(setups)
            mant = rnd.choice(["", random_text(rnd, radix).lstrip("+-").split("e")[0].split("^")[0], rnd.choice(TEXT_FIXED[1:12])])
            exp = rnd.choice(["", "", "".join(rnd.choice(ALPHABET[radix]) for _ in range(rnd.randint(1, 3)))])
            f.add("StringToRat", radix, prec, [rnd.choice(["true", "false"]), mant, rnd.choice(["true", "false"]), exp], history=h)
    # NumberToString and RatToString: three formats, precisions around the digits the calculator shows.
    for radix in (2, 8, 10, 16):
        setups = [x for x in RAT_SETUPS if x[1] == radix] or [x for x in RAT_SETUPS if x[1] == 10]
        for _ in range(per_radix * 2):
            h, r, prec = rnd.choice(setups)
            f.add("NumberToString", radix, rnd.choice([prec, prec, 5, 16, 32]), [random_long_number(rnd, radix), str(rnd.randrange(3))], history=h)
        for _ in range(per_radix):
            h, r, prec = rnd.choice(setups)
            f.add("RatToString", radix, prec, [random_rat(rnd), str(rnd.randrange(3))], history=h)
    # Sweeps around the rounding and format thresholds: digits-to-the-left (`exponent`) against the length of the
    # number, near the precision, for all three formats; and every exponent of engineering notation.
    for h, radix, prec in [x for x in RAT_SETUPS if x[1] in (10, 16)][:4]:
        for cdigit in range(max(1, prec - 2), prec + 5):
            for exponent in range(-5, 4):
                for kind in ("random", "nines"):
                    limbs = [rnd.randrange(radix) for _ in range(cdigit)] if kind == "random" else [radix - 1] * cdigit
                    limbs[-1] = limbs[-1] or 1
                    for fmt_ in range(3):
                        f.add("NumberToString", radix, prec, [fmt("+", exponent - cdigit, limbs), str(fmt_)], history=h)
        for cdigit in (1, 2, 3, 5):
            for exponent in range(-12, 13):
                limbs = [rnd.randrange(1, radix) for _ in range(cdigit)]
                f.add("NumberToString", radix, prec, [fmt(rnd.choice("+-"), exponent - cdigit, limbs), "2"], history=h)
    # Results the calculator shows: 1/3, 2/3, 10^k, small and large magnitudes, in each format.
    for h, radix, prec in RAT_SETUPS[:2]:
        for num, den in [(1, 3), (2, 3), (1, 7), (1, 1), (10, 1), (1, 10), (7, 1), (-1, 3), (0, 1), (123456789, 1000), (10 ** 20, 1), (1, 10 ** 20), (1, 10 ** 40), (10 ** 40, 3)]:
            for fmt_ in range(3):
                f.add("RatToString", radix, prec, [int_rat(num, den), str(fmt_)], history=h)


# ---- function layer (ratpack-functions) -----------------------------------------------------------------
FN_VALUES = [int_rat(v, d) for v, d in [(0, 1), (1, 1), (-1, 1), (2, 1), (-2, 1), (1, 2), (-1, 2), (3, 2), (10, 1), (100, 1), (-10, 1), (1, 3), (-1, 3),
                                        (7, 3), (1, 1000), (1, 1000000), (90, 1), (180, 1), (270, 1), (360, 1), (45, 1), (30, 1), (60, 1), (-90, 1),
                                        (400, 1), (200, 1), (100, 3), (1000, 1), (-5, 1), (5, 2), (22, 7), (355, 113), (314159, 100000), (2, 3), (-2, 3),
                                        (9, 10), (99, 100), (-99, 100), (101, 100), (10 ** 6, 1), (-10 ** 6, 1), (10 ** 20, 3)]]
FN_SMALL = [v for v in FN_VALUES if abs(int(v.split("|")[0].split(":")[2].split(",")[0], 16)) < 2 ** 31]


def small_rat(rnd, bound=1000):
    return int_rat(rnd.randint(-bound, bound), rnd.randint(1, bound))


def fn_value(rnd, i, small=False):
    pool = FN_SMALL if small else FN_VALUES
    return rnd.choice(pool) if i % 3 == 0 else small_rat(rnd, 200 if small else 1000)


def family_exp(f, per_op=110):
    rnd = f.rnd
    for op in ["exprat", "lograt", "_lograt", "log10rat"]:
        for i in range(per_op):
            h, radix, prec = rnd.choice(RAT_SETUPS)
            f.add(op, radix, prec, [fn_value(rnd, i)], history=h)
    for i in range(per_op):  # _exprat hangs upstream for arguments around 10^6 (design.md): small arguments only
        h, radix, prec = rnd.choice(RAT_SETUPS)
        f.add("_exprat", radix, prec, [fn_value(rnd, i, small=True) if i % 2 else small_rat(rnd, 40)], history=h)
    for op in ["powrat", "rootrat"]:
        for i in range(per_op * 2):
            h, radix, prec = rnd.choice(RAT_SETUPS)
            a = fn_value(rnd, i)
            b = rnd.choice([int_rat(v, d) for v, d in [(0, 1), (1, 1), (2, 1), (3, 1), (-1, 1), (-2, 1), (1, 2), (-1, 2), (1, 3), (2, 3), (3, 2), (5, 1), (10, 1), (0, 1)]]) if i % 2 else small_rat(rnd, 12)
            f.add(op, radix, prec, [a, b], history=h)
    # precision sweeps: the series stops when the next term no longer changes the sum at the working precision
    for h, radix in (("10/32", 10), ("10/128", 10), ("16/64", 16)):
        for op in ["exprat", "lograt", "log10rat"]:
            for arg in [int_rat(1, 1), int_rat(5, 2), int_rat(1, 7)]:
                for prec in range(4, 60, 2):
                    f.add(op, radix, prec, [arg], history=h)


def family_trig(f, per_op=70):
    rnd = f.rnd
    base = ["sinrat", "cosrat", "tanrat", "asinrat", "acosrat", "atanrat"]
    angled = ["sinanglerat", "cosanglerat", "tananglerat", "asinanglerat", "acosanglerat", "atananglerat"]
    unit_args = [int_rat(v, d) for v, d in [(0, 1), (1, 2), (-1, 2), (1, 1), (-1, 1), (3, 5), (-4, 5), (1, 3), (99, 100), (101, 100), (2, 1), (-2, 1), (1, 1000), (7, 10)]]
    for op in base + angled:
        inverse = op.startswith(("asin", "acos", "atan"))
        for i in range(per_op):
            h, radix, prec = rnd.choice(RAT_SETUPS)
            arg = rnd.choice(unit_args) if inverse and i % 2 else fn_value(rnd, i)
            if op in angled:
                f.add(op, radix, prec, [arg, str(i % 3)], history=h)
            else:
                f.add(op, radix, prec, [arg], history=h)
    # multiples of the quarter period in each unit (poles of tan, exact zeros of sin/cos)
    for unit, quarter in ((0, 90), (1, None), (2, 100)):
        for k in range(-8, 9):
            if quarter is None:
                continue
            for op in ("sinanglerat", "cosanglerat", "tananglerat"):
                f.add(op, 10, 32, [int_rat(k * quarter, 1), str(unit)], history="10/32")
                f.add(op, 10, 128, [int_rat(k * quarter, 1), str(unit)], history="10/128")
    for h, radix in (("10/32", 10), ("10/128", 10), ("16/64", 16)):
        for op in ["sinrat", "cosrat", "tanrat", "atanrat", "asinrat"]:
            for arg in [int_rat(1, 3), int_rat(1, 2), int_rat(3, 4)]:
                for prec in range(4, 60, 2):
                    f.add(op, radix, prec, [arg], history=h)


def family_hyp(f, per_op=80):
    rnd = f.rnd
    unit_args = [int_rat(v, d) for v, d in [(0, 1), (1, 2), (-1, 2), (1, 1), (-1, 1), (3, 2), (2, 1), (5, 1), (1, 3), (99, 100), (101, 100), (10, 1), (-3, 1), (50, 1), (200, 1)]]
    for op in ["sinhrat", "coshrat", "tanhrat", "asinhrat", "acoshrat", "atanhrat"]:
        for i in range(per_op):
            h, radix, prec = rnd.choice(RAT_SETUPS)
            arg = rnd.choice(unit_args) if i % 2 else fn_value(rnd, i, small=True)
            f.add(op, radix, prec, [arg], history=h)
    for h, radix in (("10/32", 10), ("10/128", 10), ("16/64", 16)):
        for op in ["sinhrat", "coshrat", "tanhrat", "asinhrat", "acoshrat"]:
            for arg in [int_rat(3, 2), int_rat(1, 2), int_rat(5, 1)]:
                for prec in range(4, 60, 3):
                    f.add(op, radix, prec, [arg], history=h)


def family_fact(f, per_op=200):
    rnd = f.rnd
    args = [int_rat(n, 1) for n in list(range(-3, 40)) + [100, 170, 171, 500, 1000, 3000, 3248, 3249, 3250, 10000]] + \
           [int_rat(n, d) for n, d in [(1, 2), (3, 2), (5, 2), (-1, 2), (-3, 2), (1, 3), (22, 7), (100, 3), (1, 10), (99, 10), (-1, 3)]]
    for arg in args:
        for h, radix, prec in RAT_SETUPS[:4]:
            f.add("factrat", radix, prec, [arg], history=h)
    for i in range(per_op):
        h, radix, prec = rnd.choice(RAT_SETUPS)
        f.add("factrat", radix, prec, [rnd.choice([small_rat(rnd, 60), int_rat(rnd.randint(0, 200), 1)])], history=h)


def renormalized(rat):
    """Exponents of at least zero in both parts, the shape RENORMALIZE leaves (upstream `remnum` does not terminate on
    some operands with negative exponents, which rational results of the engine never have; design.md)."""
    out = []
    for part in rat.split("|"):
        sign, exp, limbs = part.split(":")
        out.append("%s:%d:%s" % (sign, max(int(exp), 0), limbs))
    return "|".join(out)


def family_logic(f, per_op=130):
    rnd = f.rnd
    ints = INT_LIMIT_RATS + [int_rat(v) for v in (2 ** 63, 2 ** 63 - 1, 2 ** 64 - 1, 2 ** 64, 2 ** 64 + 1, -2 ** 63, -2 ** 63 - 1, 255, 256, 65535, 12345678901234567890 % 2 ** 64)]
    shifts = [int_rat(v) for v in (0, 1, 2, 3, 31, 32, 33, 63, 64, 65, 100, -1, -2, -31, -32, 1000, 100000, 100001, -100000, -100001, 2 ** 31)]
    for op in ["andrat", "orrat", "xorrat"]:
        for i in range(per_op):
            h, radix, prec = rnd.choice(RAT_SETUPS)
            a = rnd.choice(ints) if i % 3 else random_rat(rnd)
            b = rnd.choice(ints) if i % 2 else random_rat(rnd)
            f.add(op, radix, prec, [a, b], history=h)
    for op in ["lshrat", "rshrat"]:
        for i in range(per_op):
            h, radix, prec = rnd.choice(RAT_SETUPS)
            a = rnd.choice(ints) if i % 3 else random_rat(rnd)
            f.add(op, radix, prec, [a, rnd.choice(shifts) if i % 4 else small_rat(rnd, 80)], history=h)
    for op in ["remrat", "modrat"]:
        for i in range(per_op):
            h, radix, prec = rnd.choice(RAT_SETUPS)
            a = rnd.choice(ints + [int_rat(-7, 2), int_rat(7, 2)]) if i % 3 else renormalized(random_rat(rnd))
            b = rnd.choice(ints + [int_rat(2), int_rat(-2), int_rat(3, 2), int_rat(-3, 2), int_rat(0)]) if i % 2 else renormalized(random_rat(rnd))
            f.add(op, radix, prec, [a, b], history=h)
    for op in ["remrat", "modrat"]:  # zero divisor: remrat raises, modrat leaves the dividend
        for a in (int_rat(7), int_rat(-7, 2), int_rat(0), int_rat(2 ** 40)):
            f.add(op, 10, 32, [a, int_rat(0)], history="10/32")
            f.add(op, 10, 128, [a, int_rat(0, 3)], history="10/128")
    for i in range(per_op):
        h, radix, prec = rnd.choice(RAT_SETUPS)
        f.add("rattoUi64", radix, prec, [rnd.choice(ints) if i % 2 else random_rat(rnd)], history=h)


def family_const(f):
    """Constants held by the engine after each history (task 2.1 and 5.2)."""
    for history in CONST_HISTORIES:
        for name in CONST_NAMES:
            f.add("const", 0, 0, [name], history=history)


FAMILIES = {"numprim": family_numprim, "const": family_const, "conv": family_conv, "rat": family_rat, "text": family_text, "exp": family_exp, "trig": family_trig, "hyp": family_hyp, "fact": family_fact, "logic": family_logic}


def generate(name, outdir):
    f = Family(name)
    FAMILIES[name](f)
    c = commit()
    vectors = []
    for i, it in enumerate(f.items, 1):
        vectors.append(dict(it, id="ratpack/%s/%d" % (name, i), expected="", provenance="oracle %s seed %d" % (c, SEED)))
    rp.run(vectors)
    header = [
        "Copyright (c) Microsoft Corporation. All rights reserved.",
        "Licensed under the MIT License.",
        "Derived from microsoft/calculator: results produced by running src/CalcManager/Ratpack (oracle-ratpack).",
        "Generated by tools/oracle/gen_ratpack.py (family %s, seed %d); do not edit." % (name, SEED),
    ]
    path = os.path.join(outdir, "ratpack-%s.tsv" % name)
    rp.write(path, header, vectors)
    print("%s: %d vectors" % (path, len(vectors)))


if __name__ == "__main__":
    args = sys.argv[1:]
    out = os.path.join(rp.ROOT, "testdata")
    if "--out" in args:
        i = args.index("--out")
        out = args[i + 1]
        del args[i:i + 2]
    for name in (args or sorted(FAMILIES)):
        generate(name, out)
