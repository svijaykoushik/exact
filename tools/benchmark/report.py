"""Statistics and JSON/Markdown report generation for Exact vs OEM benchmarks."""

from __future__ import annotations

import json
import math
from pathlib import Path
from typing import Iterable


def compute_stats(values: Iterable[float]) -> dict[str, float | int | None]:
    """Compute min, p50 (median), p90, max, and count."""
    nums = sorted(float(v) for v in values)
    n = len(nums)
    if n == 0:
        return {"count": 0, "min": None, "p50": None, "p90": None, "max": None}

    def percentile(p: float) -> float:
        if n == 1:
            return nums[0]
        k = (n - 1) * p
        lo = math.floor(k)
        hi = math.ceil(k)
        if lo == hi:
            return nums[lo]
        return nums[lo] + (nums[hi] - nums[lo]) * (k - lo)

    return {
        "count": n,
        "min": round(nums[0], 2),
        "p50": round(percentile(0.50), 2),
        "p90": round(percentile(0.90), 2),
        "max": round(nums[-1], 2),
    }


def write_json_report(path: Path, payload: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")


def _fmt_stat(stats: dict) -> str:
    if not stats or stats.get("count", 0) == 0:
        return "—"
    return f"{stats['p50']} ms (min {stats['min']}, p90 {stats['p90']}, max {stats['max']}, n={stats['count']})"


def write_markdown_report(path: Path, payload: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    dev = payload["device"]
    lines = [
        "# Exact vs MIUI Calculator Benchmark Report",
        "",
        f"- **Timestamp:** {payload['timestamp']}",
        f"- **Device:** `{dev['model']}` (`{dev['serial']}`, Android {dev['android_release']} / SDK {dev['sdk']})",
        f"- **Iterations:** {payload['config']['iterations']} (warmup: {payload['config']['warmup']})",
        "",
        "## Package Parity",
        "",
        "| Package | Version | Compile Status | Flags |",
        "|---|---|---|---|",
    ]
    for pkg_name, info in payload["packages"].items():
        flags = ", ".join(info.get("flags", []))
        lines.append(
            f"| `{pkg_name}` | `{info['version_name']}` | `{info['compile_status']}` ({info['compile_reason']}) | `{flags}` |"
        )

    lines.extend([
        "",
        "## Launch Benchmarks (`TotalTime` in ms)",
        "",
        "| Scenario | Exact (Release) | MIUI Calculator | Invalid (Exact / MIUI) |",
        "|---|---|---|---|",
    ])
    exact_pkg = payload["config"]["exact_package"]
    oem_pkg = payload["config"]["oem_package"]
    launch_summary = payload["summary"]["launch"]
    for scenario in ["cold", "warm_cached", "hot_bg_to_fg", "first_run"]:
        ex = launch_summary.get(exact_pkg, {}).get(scenario)
        oe = launch_summary.get(oem_pkg, {}).get(scenario)
        if not ex and not oe:
            continue
        ex_str = _fmt_stat(ex["stats"]) if ex else "—"
        oe_str = _fmt_stat(oe["stats"]) if oe else "—"
        inv_str = f"{ex['invalid_count'] if ex else 0} / {oe['invalid_count'] if oe else 0}"
        lines.append(f"| `{scenario}` | {ex_str} | {oe_str} | {inv_str} |")

    lines.extend([
        "",
        "## Mode-Switch Benchmarks (Tap-to-Appeared, Excluding Drawer Open)",
        "",
        "| Transition | Exact First Frame | Exact Settled | MIUI First Frame | MIUI Settled |",
        "|---|---|---|---|---|",
    ])
    mode_summary = payload["summary"]["modes"]
    all_transitions = sorted(
        set(mode_summary.get(exact_pkg, {}).keys()) | set(mode_summary.get(oem_pkg, {}).keys())
    )
    for tr in all_transitions:
        ex = mode_summary.get(exact_pkg, {}).get(tr)
        oe = mode_summary.get(oem_pkg, {}).get(tr)
        ex_ff = _fmt_stat(ex["first_frame_stats"]) if ex else "—"
        ex_st = _fmt_stat(ex["settled_stats"]) if ex else "—"
        oe_ff = _fmt_stat(oe["first_frame_stats"]) if oe else "—"
        oe_st = _fmt_stat(oe["settled_stats"]) if oe else "—"
        lines.append(f"| `{tr}` | {ex_ff} | {ex_st} | {oe_ff} | {oe_st} |")

    path.write_text("\n".join(lines) + "\n", encoding="utf-8")
