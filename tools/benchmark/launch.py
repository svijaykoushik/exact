"""Launch-state benchmarks (Cold, Warm/Cached, Hot/BG->FG, First-Run) via ADB."""

from __future__ import annotations

import re
import time
from dataclasses import dataclass, asdict
from typing import Optional

from adb import get_pid, shell


@dataclass
class LaunchSample:
    scenario: str
    iteration: int
    total_time_ms: Optional[int]
    this_time_ms: Optional[int]
    wait_time_ms: Optional[int]
    launch_state: str
    pid_before: Optional[int]
    pid_after: Optional[int]
    valid: bool
    invalid_reason: Optional[str] = None

    def to_dict(self) -> dict:
        return asdict(self)


def _parse_am_start_w(out: str) -> tuple[Optional[int], Optional[int], Optional[int], str]:
    total = re.search(r"TotalTime:\s*(\d+)", out)
    this = re.search(r"ThisTime:\s*(\d+)", out)
    wait = re.search(r"WaitTime:\s*(\d+)", out)
    state = re.search(r"LaunchState:\s*(\S+)", out)
    total_ms = int(total.group(1)) if total else None
    wait_ms = int(wait.group(1)) if wait else None
    # On Android 12+, bringing an existing top-most task to front can report TotalTime: 0 (or omit it on >3s).
    # Use WaitTime as fallback when TotalTime is absent or 0 while WaitTime > 0.
    effective_total = total_ms if (total_ms is not None and total_ms > 0) else wait_ms
    return (
        effective_total,
        int(this.group(1)) if this else None,
        wait_ms,
        state.group(1) if state else "UNKNOWN",
    )


def _ensure_foreground(pkg: str, activity: str, serial: Optional[str]) -> int:
    shell(f"am start -W {activity}", serial=serial)
    time.sleep(0.5)
    pid = get_pid(pkg, serial=serial)
    if pid is None:
        raise RuntimeError(f"Package {pkg} has no running PID after launch.")
    return pid


def measure_cold_start(
    pkg: str,
    activity: str,
    iteration: int,
    serial: Optional[str] = None,
    cooldown: float = 0.8,
) -> LaunchSample:
    shell(f"am force-stop {pkg}", serial=serial)
    time.sleep(cooldown)
    out = shell(f"am start -W {activity}", serial=serial)
    total, this, wait, state = _parse_am_start_w(out)
    pid = get_pid(pkg, serial=serial)
    valid = total is not None
    return LaunchSample(
        scenario="cold",
        iteration=iteration,
        total_time_ms=total,
        this_time_ms=this,
        wait_time_ms=wait,
        launch_state=state,
        pid_before=None,
        pid_after=pid,
        valid=valid,
        invalid_reason=None if valid else "missing_total_time",
    )


def measure_first_run_cold_start(
    pkg: str,
    activity: str,
    iteration: int,
    serial: Optional[str] = None,
    cooldown: float = 0.8,
) -> LaunchSample:
    shell(f"pm clear {pkg}", serial=serial)
    time.sleep(cooldown)
    out = shell(f"am start -W {activity}", serial=serial)
    total, this, wait, state = _parse_am_start_w(out)
    pid = get_pid(pkg, serial=serial)
    valid = total is not None
    return LaunchSample(
        scenario="first_run",
        iteration=iteration,
        total_time_ms=total,
        this_time_ms=this,
        wait_time_ms=wait,
        launch_state=state,
        pid_before=None,
        pid_after=pid,
        valid=valid,
        invalid_reason=None if valid else "missing_total_time",
    )


def measure_warm_start(
    pkg: str,
    activity: str,
    iteration: int,
    serial: Optional[str] = None,
    cooldown: float = 1.0,
) -> LaunchSample:
    """Cached process with Activity destroyed via Back -> foreground."""
    pid_before = _ensure_foreground(pkg, activity, serial)
    shell("input keyevent KEYCODE_BACK", serial=serial)
    time.sleep(cooldown)
    pid_mid = get_pid(pkg, serial=serial)
    if pid_mid != pid_before:
        return LaunchSample(
            scenario="warm_cached",
            iteration=iteration,
            total_time_ms=None,
            this_time_ms=None,
            wait_time_ms=None,
            launch_state="KILLED",
            pid_before=pid_before,
            pid_after=pid_mid,
            valid=False,
            invalid_reason="process_killed_before_relaunch",
        )
    out = shell(f"am start -W {activity}", serial=serial)
    total, this, wait, state = _parse_am_start_w(out)
    pid_after = get_pid(pkg, serial=serial)
    valid = total is not None and pid_after == pid_before
    reason = None
    if total is None:
        reason = "missing_total_time"
    elif pid_after != pid_before:
        reason = "pid_changed_during_launch"
    return LaunchSample(
        scenario="warm_cached",
        iteration=iteration,
        total_time_ms=total,
        this_time_ms=this,
        wait_time_ms=wait,
        launch_state=state,
        pid_before=pid_before,
        pid_after=pid_after,
        valid=valid,
        invalid_reason=reason,
    )


def measure_hot_start(
    pkg: str,
    activity: str,
    iteration: int,
    serial: Optional[str] = None,
    cooldown: float = 1.0,
) -> LaunchSample:
    """Backgrounded via Home (Activity + process alive) -> foreground."""
    pid_before = _ensure_foreground(pkg, activity, serial)
    shell("input keyevent KEYCODE_HOME", serial=serial)
    time.sleep(cooldown)
    pid_mid = get_pid(pkg, serial=serial)
    if pid_mid != pid_before:
        return LaunchSample(
            scenario="hot_bg_to_fg",
            iteration=iteration,
            total_time_ms=None,
            this_time_ms=None,
            wait_time_ms=None,
            launch_state="KILLED",
            pid_before=pid_before,
            pid_after=pid_mid,
            valid=False,
            invalid_reason="process_killed_while_backgrounded",
        )
    out = shell(f"am start -W {activity}", serial=serial)
    total, this, wait, state = _parse_am_start_w(out)
    pid_after = get_pid(pkg, serial=serial)
    valid = total is not None and pid_after == pid_before
    reason = None
    if total is None:
        reason = "missing_total_time"
    elif pid_after != pid_before:
        reason = "pid_changed_during_launch"
    return LaunchSample(
        scenario="hot_bg_to_fg",
        iteration=iteration,
        total_time_ms=total,
        this_time_ms=this,
        wait_time_ms=wait,
        launch_state=state,
        pid_before=pid_before,
        pid_after=pid_after,
        valid=valid,
        invalid_reason=reason,
    )
