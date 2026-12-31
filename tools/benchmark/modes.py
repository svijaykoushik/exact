"""Mode-switching latency benchmarks (tap-to-appeared, excluding drawer open)."""

from __future__ import annotations

import re
import time
from dataclasses import dataclass, asdict
from typing import Optional

from adb import AdbError, dump_ui_hierarchy, find_node_center, shell


@dataclass
class ModeSwitchSample:
    package: str
    transition: str
    iteration: int
    first_frame_ms: Optional[float]
    settled_ms: Optional[float]
    total_frames: Optional[int]
    janky_frames: Optional[int]
    valid: bool
    invalid_reason: Optional[str] = None

    def to_dict(self) -> dict:
        return asdict(self)


_ATRACE_TS_RE = re.compile(r"^\s*\S+-\d+\s+\(\s*(\d+|-+)\)\s+.*?\s+(\d+\.\d+):\s+(.*)$")


def _parse_gfxinfo_summary(gfx_out: str) -> tuple[Optional[int], Optional[int]]:
    total_m = re.search(r"Total frames rendered:\s*(\d+)", gfx_out)
    janky_m = re.search(r"Janky frames:\s*(\d+)", gfx_out)
    return (
        int(total_m.group(1)) if total_m else None,
        int(janky_m.group(1)) if janky_m else None,
    )


def _parse_atrace_latencies(trace_text: str, pkg_pid: Optional[int]) -> tuple[Optional[float], Optional[float]]:
    """Extract (first_frame_ms, settled_ms) from atrace text lines filtered to pkg_pid when known."""
    events: list[tuple[Optional[int], float, str]] = []
    for line in trace_text.splitlines():
        m = _ATRACE_TS_RE.match(line)
        if m:
            tgid_str = m.group(1)
            tgid = int(tgid_str) if tgid_str.isdigit() else None
            events.append((tgid, float(m.group(2)), m.group(3)))

    if not events:
        return None, None

    # Locate the input tap event (touch up / input delivery)
    input_candidates = [
        ts for _, ts, msg in events
        if "deliverInputEvent" in msg or "notifyMotion" in msg
    ]
    if not input_candidates:
        return None, None
    tap_ts = input_candidates[-1]

    # Collect app frame timestamps (Choreographer#doFrame / DrawFrame) after tap_ts within 800ms
    frame_ts: list[float] = []
    for tgid, ts, msg in events:
        if ts <= tap_ts or (ts - tap_ts) > 0.80:
            continue
        if pkg_pid is not None and tgid is not None and tgid != pkg_pid:
            continue
        if "Choreographer#doFrame" in msg or "DrawFrame" in msg or "eglSwapBuffers" in msg:
            frame_ts.append(ts)

    if not frame_ts:
        return None, None

    first_ms = round((frame_ts[0] - tap_ts) * 1000.0, 2)

    # Identify end of the active transition burst (stop if idle gap > 65ms)
    settled_ts = frame_ts[0]
    for ts in frame_ts[1:]:
        if (ts - settled_ts) > 0.065:
            break
        settled_ts = ts
    settled_ms = round((settled_ts - tap_ts) * 1000.0, 2)
    return first_ms, settled_ms


def _timed_tap_and_trace(pkg: str, x: int, y: int, serial: Optional[str]) -> tuple[Optional[float], Optional[float], Optional[int], Optional[int]]:
    from adb import get_pid

    pkg_pid = get_pid(pkg, serial=serial)
    remote_trace = "/sdcard/__bench_atrace.txt"
    shell(f"dumpsys gfxinfo {pkg} reset", serial=serial, check=False)
    shell("atrace --async_start -b 8192 gfx input view wm am", serial=serial)
    shell(f"input tap {x} {y}", serial=serial)
    time.sleep(0.85)
    shell(f"atrace --async_stop -o {remote_trace}", serial=serial, timeout=30)
    gfx_out = shell(f"dumpsys gfxinfo {pkg}", serial=serial, check=False)
    trace_text = shell(f"cat {remote_trace}", serial=serial, timeout=30)
    shell(f"rm -f {remote_trace}", serial=serial, check=False)

    first_ms, settled_ms = _parse_atrace_latencies(trace_text, pkg_pid)
    total_frames, janky_frames = _parse_gfxinfo_summary(gfx_out)
    return first_ms, settled_ms, total_frames, janky_frames


def _open_exact_drawer(serial: Optional[str]) -> None:
    root = dump_ui_hierarchy(serial=serial)
    menu_pt = find_node_center(root, content_desc="Open navigation")
    if menu_pt is None:
        raise AdbError("Could not find Exact navigation menu button ('Open navigation').")
    shell(f"input tap {menu_pt[0]} {menu_pt[1]}", serial=serial)
    time.sleep(0.45)


def _set_exact_mode(target_label: str, serial: Optional[str]) -> None:
    _open_exact_drawer(serial)
    root = dump_ui_hierarchy(serial=serial)
    pt = find_node_center(root, text=target_label)
    if pt is None:
        raise AdbError(f"Could not find Exact drawer item '{target_label}'.")
    shell(f"input tap {pt[0]} {pt[1]}", serial=serial)
    time.sleep(0.5)


def measure_exact_mode_switch(
    from_label: str,
    to_label: str,
    transition_name: str,
    iteration: int,
    serial: Optional[str] = None,
) -> ModeSwitchSample:
    """Measure Exact mode switch from tap on drawer item until target mode appears (drawer open excluded)."""
    pkg = "io.github.svijaykoushik.exact"
    _set_exact_mode(from_label, serial)
    # Untimed setup: open drawer
    _open_exact_drawer(serial)
    root = dump_ui_hierarchy(serial=serial)
    pt = find_node_center(root, text=to_label)
    if pt is None:
        return ModeSwitchSample(
            package=pkg,
            transition=transition_name,
            iteration=iteration,
            first_frame_ms=None,
            settled_ms=None,
            total_frames=None,
            janky_frames=None,
            valid=False,
            invalid_reason=f"target_not_found:{to_label}",
        )
    first_ms, settled_ms, total_frames, janky_frames = _timed_tap_and_trace(pkg, pt[0], pt[1], serial)
    valid = first_ms is not None and settled_ms is not None
    return ModeSwitchSample(
        package=pkg,
        transition=transition_name,
        iteration=iteration,
        first_frame_ms=first_ms,
        settled_ms=settled_ms,
        total_frames=total_frames,
        janky_frames=janky_frames,
        valid=valid,
        invalid_reason=None if valid else "atrace_parse_empty",
    )


def measure_miui_mode_switch(
    from_state: str,
    to_state: str,
    transition_name: str,
    iteration: int,
    serial: Optional[str] = None,
) -> ModeSwitchSample:
    """Measure MIUI Calculator mode switch (btn_switch or iv_tab_life/iv_tab_cal)."""
    pkg = "com.miui.calculator"
    # Ensure starting tab/keypad
    root = dump_ui_hierarchy(serial=serial)
    if from_state in ("Standard", "Scientific"):
        cal_tab = find_node_center(root, resource_id="com.miui.calculator:id/iv_tab_cal")
        if cal_tab:
            shell(f"input tap {cal_tab[0]} {cal_tab[1]}", serial=serial)
            time.sleep(0.4)
        root = dump_ui_hierarchy(serial=serial)
        is_sci = find_node_center(root, text="sin") is not None
        need_sci = from_state == "Scientific"
        if is_sci != need_sci:
            sw = find_node_center(root, resource_id="com.miui.calculator:id/btn_switch")
            if sw:
                shell(f"input tap {sw[0]} {sw[1]}", serial=serial)
                time.sleep(0.5)
    elif from_state == "Converter":
        life_tab = find_node_center(root, resource_id="com.miui.calculator:id/iv_tab_life")
        if life_tab:
            shell(f"input tap {life_tab[0]} {life_tab[1]}", serial=serial)
            time.sleep(0.5)

    # Locate target tap coordinate
    root = dump_ui_hierarchy(serial=serial)
    if (from_state, to_state) in (("Standard", "Scientific"), ("Scientific", "Standard")):
        pt = find_node_center(root, resource_id="com.miui.calculator:id/btn_switch")
    elif to_state == "Converter":
        pt = find_node_center(root, resource_id="com.miui.calculator:id/iv_tab_life")
    else:
        pt = find_node_center(root, resource_id="com.miui.calculator:id/iv_tab_cal")

    if pt is None:
        return ModeSwitchSample(
            package=pkg,
            transition=transition_name,
            iteration=iteration,
            first_frame_ms=None,
            settled_ms=None,
            total_frames=None,
            janky_frames=None,
            valid=False,
            invalid_reason=f"target_not_found:{to_state}",
        )

    first_ms, settled_ms, total_frames, janky_frames = _timed_tap_and_trace(pkg, pt[0], pt[1], serial)
    valid = first_ms is not None and settled_ms is not None
    return ModeSwitchSample(
        package=pkg,
        transition=transition_name,
        iteration=iteration,
        first_frame_ms=first_ms,
        settled_ms=settled_ms,
        total_frames=total_frames,
        janky_frames=janky_frames,
        valid=valid,
        invalid_reason=None if valid else "atrace_parse_empty",
    )
