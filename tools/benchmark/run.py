#!/usr/bin/env python3
"""CLI runner for Exact vs MIUI Calculator launch and mode-switching benchmarks."""

from __future__ import annotations

import argparse
from datetime import datetime, timezone
from pathlib import Path

from adb import check_device, compile_package, get_package_info, shell
from launch import (
    measure_cold_start,
    measure_first_run_cold_start,
    measure_hot_start,
    measure_warm_start,
)
from modes import measure_exact_mode_switch, measure_miui_mode_switch
from report import compute_stats, write_json_report, write_markdown_report

EXACT_PKG = "io.github.svijaykoushik.exact"
OEM_PKG = "com.miui.calculator"

EXACT_TRANSITIONS = [
    ("Standard", "Scientific", "standard_to_scientific"),
    ("Scientific", "Standard", "scientific_to_standard"),
    ("Standard", "Unit converter", "calculator_to_converter"),
    ("Unit converter", "Standard", "converter_to_calculator"),
    ("Standard", "Programmer", "standard_to_programmer"),
    ("Programmer", "Standard", "programmer_to_standard"),
]

MIUI_TRANSITIONS = [
    ("Standard", "Scientific", "standard_to_scientific"),
    ("Scientific", "Standard", "scientific_to_standard"),
    ("Standard", "Converter", "calculator_to_converter"),
    ("Converter", "Standard", "converter_to_calculator"),
]


def main() -> int:
    parser = argparse.ArgumentParser(description="Benchmark Exact (release) vs MIUI Calculator over ADB.")
    parser.add_argument("--serial", default=None, help="ADB device serial (default: first connected device).")
    parser.add_argument("--iterations", type=int, default=5, help="Measured iterations per scenario (default: 5).")
    parser.add_argument("--warmup", type=int, default=1, help="Warmup iterations discarded from stats (default: 1).")
    parser.add_argument(
        "--compile-mode",
        choices=["as-is", "verify", "speed"],
        default="as-is",
        help="Optional ART compilation normalization before running.",
    )
    parser.add_argument("--include-first-run", action="store_true", help="Also run pm clear + first-run cold start.")
    parser.add_argument("--skip-launch", action="store_true", help="Skip launch benchmarks.")
    parser.add_argument("--skip-modes", action="store_true", help="Skip mode-switching benchmarks.")
    parser.add_argument(
        "--out-dir",
        type=Path,
        default=Path("research/reports"),
        help="Output directory for JSON and Markdown reports (default: research/reports).",
    )
    args = parser.parse_args()

    device = check_device(args.serial)
    serial = device["serial"]
    print(f"Connected: {device['model']} ({serial}, Android {device['android_release']})")

    if args.compile_mode != "as-is":
        for pkg in (EXACT_PKG, OEM_PKG):
            print(f"Compiling {pkg} with -m {args.compile_mode}...")
            compile_package(pkg, args.compile_mode, serial=serial)

    packages = {
        EXACT_PKG: vars(get_package_info(EXACT_PKG, serial=serial)),
        OEM_PKG: vars(get_package_info(OEM_PKG, serial=serial)),
    }

    raw_launch: dict[str, dict[str, list[dict]]] = {EXACT_PKG: {}, OEM_PKG: {}}
    launch_summary: dict[str, dict[str, dict]] = {EXACT_PKG: {}, OEM_PKG: {}}

    if not args.skip_launch:
        scenarios = [
            ("cold", measure_cold_start),
            ("warm_cached", measure_warm_start),
            ("hot_bg_to_fg", measure_hot_start),
        ]
        if args.include_first_run:
            scenarios.append(("first_run", measure_first_run_cold_start))

        total_runs = args.warmup + args.iterations
        for pkg in (EXACT_PKG, OEM_PKG):
            activity = packages[pkg]["activity"]
            for sc_name, fn in scenarios:
                print(f"[Launch] {pkg} :: {sc_name} ({args.warmup} warmup + {args.iterations} measured)")
                samples = []
                for idx in range(total_runs):
                    sample = fn(pkg, activity, idx, serial=serial)
                    samples.append(sample)
                measured = samples[args.warmup :]
                raw_launch[pkg][sc_name] = [s.to_dict() for s in samples]
                valid_vals = [s.total_time_ms for s in measured if s.valid and s.total_time_ms is not None]
                invalid_count = sum(1 for s in measured if not s.valid)
                launch_summary[pkg][sc_name] = {
                    "stats": compute_stats(valid_vals),
                    "invalid_count": invalid_count,
                }

    raw_modes: dict[str, dict[str, list[dict]]] = {EXACT_PKG: {}, OEM_PKG: {}}
    mode_summary: dict[str, dict[str, dict]] = {EXACT_PKG: {}, OEM_PKG: {}}

    if not args.skip_modes:
        total_runs = args.warmup + args.iterations
        # Exact mode transitions
        shell(f"am start -W {packages[EXACT_PKG]['activity']}", serial=serial)
        for frm, to, tr_name in EXACT_TRANSITIONS:
            print(f"[Mode] {EXACT_PKG} :: {tr_name}")
            samples = []
            for idx in range(total_runs):
                samples.append(measure_exact_mode_switch(frm, to, tr_name, idx, serial=serial))
            measured = samples[args.warmup :]
            raw_modes[EXACT_PKG][tr_name] = [s.to_dict() for s in samples]
            ff_vals = [s.first_frame_ms for s in measured if s.valid and s.first_frame_ms is not None]
            st_vals = [s.settled_ms for s in measured if s.valid and s.settled_ms is not None]
            mode_summary[EXACT_PKG][tr_name] = {
                "first_frame_stats": compute_stats(ff_vals),
                "settled_stats": compute_stats(st_vals),
                "invalid_count": sum(1 for s in measured if not s.valid),
            }

        # MIUI mode transitions
        shell(f"am start -W {packages[OEM_PKG]['activity']}", serial=serial)
        for frm, to, tr_name in MIUI_TRANSITIONS:
            print(f"[Mode] {OEM_PKG} :: {tr_name}")
            samples = []
            for idx in range(total_runs):
                samples.append(measure_miui_mode_switch(frm, to, tr_name, idx, serial=serial))
            measured = samples[args.warmup :]
            raw_modes[OEM_PKG][tr_name] = [s.to_dict() for s in samples]
            ff_vals = [s.first_frame_ms for s in measured if s.valid and s.first_frame_ms is not None]
            st_vals = [s.settled_ms for s in measured if s.valid and s.settled_ms is not None]
            mode_summary[OEM_PKG][tr_name] = {
                "first_frame_stats": compute_stats(ff_vals),
                "settled_stats": compute_stats(st_vals),
                "invalid_count": sum(1 for s in measured if not s.valid),
            }

    ts = datetime.now(timezone.utc).astimezone().strftime("%Y%m%d-%H%M%S")
    payload = {
        "timestamp": datetime.now(timezone.utc).astimezone().isoformat(),
        "device": device,
        "config": {
            "exact_package": EXACT_PKG,
            "oem_package": OEM_PKG,
            "iterations": args.iterations,
            "warmup": args.warmup,
            "compile_mode": args.compile_mode,
        },
        "packages": packages,
        "summary": {
            "launch": launch_summary,
            "modes": mode_summary,
        },
        "raw": {
            "launch": raw_launch,
            "modes": raw_modes,
        },
    }

    json_path = args.out_dir / f"benchmark-{ts}.json"
    md_path = args.out_dir / f"benchmark-{ts}.md"
    write_json_report(json_path, payload)
    write_markdown_report(md_path, payload)
    print(f"Reports written:\n  JSON: {json_path}\n  MD:   {md_path}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
