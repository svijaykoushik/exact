#!/usr/bin/env python3
"""Mutation check of the engine's state flags and main conditionals (change engine-core, decision 12).

Usage: mutate_engine.py <work directory> [limit]
       MUTATE_ONLY=CalcEngineCommands.kt:67,CalcEngine.kt:211 mutate_engine.py <work directory>
       MUTATE_TARGET=manager mutate_engine.py <work directory>
(the second form runs only the mutants on the named lines, to re-check survivors; the third mutates the manager's
memory and history code and the history list instead of the engine flags: negated conditions, flipped comparisons,
changed limits and deleted calls to the notification and history functions); MUTATE_TARGET=locale mutates the
localization and paste-validation files and runs their tests; MUTATE_TARGET=session mutates the session and runs
SessionTest and the session vector replay)

Copies the project to <work directory> (never touches the real sources), then for each mutant of the engine sources
applies it, runs the vector replays with `--fail-fast` and records whether the replay failed (the mutant is killed)
or passed (it survived). Mutants:
  * flips of `flag = true/false`, and deletion of assignments to the flags;
  * negation of a single-line `if (...)` condition that mentions a flag, and `&&` <-> `||` swaps in it.
The flags are the ones of the decision: bRecord, bChangeOp, bNoPrevEqu, bSetCalcState, nLastCom, nPrevOpCode,
nTempCom, bInv. Prints one line per mutant and a summary; survivors need an explanation (equivalent or unreachable).
"""
import os
import re
import shutil
import subprocess
import sys

FLAGS = ["bRecord", "bChangeOp", "bNoPrevEqu", "bSetCalcState", "nLastCom", "nPrevOpCode", "nTempCom", "bInv"]
FILES = ["CalcEngineCommands.kt", "CalcEngineFunctions.kt", "CalcEngineDisplay.kt", "CalcEngine.kt"]
REPLAYS = ["EngineBasicReplayTest", "EngineScientificReplayTest", "EngineProgrammerReplayTest",
           "UpstreamManagerReplayTest", "OracleGeneratedReplayTest", "EngineLongReplayTest",
           "RandomNumberTest", "CalculatorManagerTest", "SpecScenariosTest", "CalcEngineTest",
           "MemoryHistoryReplayTest", "HistoryMemoryManagerTest", "CalculatorHistoryTest", "UpstreamMemoryTest"]
ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
ENGINE = "calc-core/src/main/kotlin/com/even/calculator/calccore/engine"

flag_re = re.compile(r"\b(" + "|".join(FLAGS) + r")\b")
assign_bool = re.compile(r"^(\s*)((?:this\.)?(?:%s)) = (true|false)\s*$" % "|".join(FLAGS))
assign_any = re.compile(r"^(\s*)((?:this\.)?(?:%s)) = (.+?)\s*$" % "|".join(FLAGS))
if_re = re.compile(r"^(\s*(?:\} else )?if \()(.*)(\) \{)\s*$")


MANAGER_FILES = ["CalculatorManager.kt", "CalculatorHistory.kt"]
cmp_re = re.compile(r"(>=|<=|>|<)")
limit_re = re.compile(r"\b(100|20|0)\b")
call_re = re.compile(r"^\s*(?:displayCallback\.|this\.)?(setMemorizedNumbersString|memoryItemChanged|onHistoryItemAdded|inputChanged|memorizedNumberSelect|memorizedNumberChanged|"
                     r"memorizeNumber)\(.*\)\s*$")
assign_hist_re = re.compile(r"^(\s*)(history = \w+|inHistoryItemLoadMode = \w+)\s*$")


def manager_mutants(path, lines):
    for i, line in enumerate(lines):
        code = line.split("//")[0]
        stripped = code.strip()
        if stripped.startswith(("*", "/*", "import", "private companion")) or not stripped:
            continue
        m = re.match(r"^(\s*(?:\} else )?if \()(.*)(\)( \{| return.*| .*))\s*$", code)
        if m and "Companion" not in code:
            yield i, "%s!(%s)%s" % (m.group(1), m.group(2), m.group(3)), "negate condition (%s)" % m.group(2).strip()
        if cmp_re.search(code) and ("if" in code or "while" in code or "return" in code):
            op = cmp_re.search(code).group(1)
            new = {">=": ">", ">": ">=", "<=": "<", "<": "<="}[op]
            yield i, code[:cmp_re.search(code).start()] + new + code[cmp_re.search(code).end():], "change %s to %s" % (op, new)
        if "const val" in code or "val maxHistorySize" in code or "MAX" in code and "=" in code:
            for mm in re.finditer(r"= (\d+)\s*$", code):
                n = int(mm.group(1))
                yield i, code[:mm.start()] + "= %d" % (n + 1), "limit %d to %d" % (n, n + 1)
        if call_re.match(code) and "fun " not in code:
            yield i, re.match(r"^\s*", code).group(0) + "/* mutated: call removed */", "remove call: %s" % stripped
        m = assign_hist_re.match(code)
        if m:
            yield i, m.group(1) + "/* mutated: assignment removed */", "remove %s" % m.group(2)
        if "removeAt(0)" in code or "removeAt(memorizedNumbers.size - 1)" in code:
            yield i, re.match(r"^\s*", code).group(0) + "/* mutated: removal removed */", "remove %s" % stripped
        if "add(0, " in code:
            yield i, code.replace("add(0, ", "add("), "append instead of insert at the front"


LOCALE_FILES = ["../localization/LocalizationSettings.kt", "../localization/JvmLocaleProvider.kt", "../paste/CopyPasteValidator.kt"]
SESSION_FILES = ["../session/CalculatorSession.kt"]
SESSION_TESTS = ["SessionTest", "SessionVectorsReplayTest"]
LOCALE_TESTS = ["LocalizationSettingsTest", "JvmLocaleProviderTest", "PasteUpstreamTest", "PasteCasesTest", "LocaleEngineTest"]


def locale_mutants(path, lines):
    """The manager mutants (negated and flipped conditions, changed limits) plus swapped && / || and == / !=."""
    yield from manager_mutants(path, lines)
    for i, line in enumerate(lines):
        code = line.split("//")[0]
        s = code.strip()
        if not s or s.startswith(("*", "/*", "import", "private const val", "const val")) or "Pattern.compile" in code:
            continue
        if "&&" in code:
            yield i, code.replace("&&", "||", 1), "&& to ||"
        if "||" in code:
            yield i, code.replace("||", "&&", 1), "|| to &&"
        if " == " in code:
            yield i, code.replace(" == ", " != ", 1), "== to !="
        if " != " in code:
            yield i, code.replace(" != ", " == ", 1), "!= to =="


def mutants(path, lines):
    for i, line in enumerate(lines):
        code = line.split("//")[0]
        m = assign_bool.match(code)
        if m:
            flipped = "false" if m.group(3) == "true" else "true"
            yield i, "%s%s = %s" % (m.group(1), m.group(2), flipped), "flip %s to %s" % (m.group(2), flipped)
        m = assign_any.match(code)
        if m and not assign_bool.match(code):
            yield i, m.group(1) + "/* mutated: assignment removed */", "remove assignment to %s" % m.group(2)
        elif m:
            yield i, m.group(1) + "/* mutated: assignment removed */", "remove assignment to %s" % m.group(2)
        m = if_re.match(code)
        if m and flag_re.search(m.group(2)):
            cond = m.group(2)
            yield i, "%s!(%s)%s" % (m.group(1), cond, m.group(3)), "negate condition (%s)" % cond.strip()
            if "&&" in cond:
                yield i, "%s%s%s" % (m.group(1), cond.replace("&&", "||", 1), m.group(3)), "first && to || in (%s)" % cond.strip()
            elif "||" in cond:
                yield i, "%s%s%s" % (m.group(1), cond.replace("||", "&&", 1), m.group(3)), "first || to && in (%s)" % cond.strip()


def main(work, limit=None):
    work = os.path.abspath(work)
    if os.path.exists(work):
        shutil.rmtree(work)
    ignore = shutil.ignore_patterns("build", ".gradle", ".kotlin", ".git", "openspec", "tools", "docs", ".claude", ".agents")
    shutil.copytree(ROOT, work, ignore=ignore, symlinks=True)
    session = os.environ.get("MUTATE_TARGET") == "session"
    locale = os.environ.get("MUTATE_TARGET") == "locale" or session
    cmd = ["./gradlew", ":calc-core:test", "--fail-fast", "-q"]
    for t in (SESSION_TESTS if session else LOCALE_TESTS if locale else REPLAYS):
        cmd += ["--tests", "*." + t]
    def run():
        return subprocess.run(cmd, cwd=work, capture_output=True, text=True, timeout=900).returncode
    if run() != 0:
        raise SystemExit("the unmutated sandbox does not pass; fix that first")
    all_m = []
    manager = os.environ.get("MUTATE_TARGET") == "manager"
    for name in (SESSION_FILES if session else LOCALE_FILES if locale else MANAGER_FILES if manager else FILES):
        path = os.path.join(work, ENGINE, name)
        lines = open(path, encoding="utf-8").read().split("\n")
        for i, new, what in (locale_mutants if locale else manager_mutants if manager else mutants)(path, lines):
            all_m.append((name, i, new, what))
    only = os.environ.get("MUTATE_ONLY")
    if only:
        wanted = {tuple(x.rsplit(":", 1)) for x in only.split(",")}
        all_m = [m for m in all_m if (m[0], str(m[1] + 1)) in wanted]
    if limit:
        all_m = all_m[: int(limit)]
    killed, survived = 0, []
    for name, i, new, what in all_m:
        path = os.path.join(work, ENGINE, name)
        original = open(path, encoding="utf-8").read()
        lines = original.split("\n")
        old = lines[i]
        lines[i] = new
        open(path, "w", encoding="utf-8", newline="\n").write("\n".join(lines))
        try:
            rc = run()
        finally:
            open(path, "w", encoding="utf-8", newline="\n").write(original)
        label = "%s:%d  %s" % (name, i + 1, what)
        if rc != 0:
            killed += 1
            print("KILLED   " + label, flush=True)
        else:
            survived.append(label + "   [was: %s]" % old.strip())
            print("SURVIVED " + label, flush=True)
    print("\n%d mutants: %d killed, %d survived" % (len(all_m), killed, len(survived)))
    for s in survived:
        print("  " + s)


if __name__ == "__main__":
    if len(sys.argv) < 2:
        raise SystemExit(__doc__)
    main(*sys.argv[1:3])
