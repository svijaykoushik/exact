"""ADB and UIAutomator helpers for Exact vs OEM calculator benchmarking."""

from __future__ import annotations

import re
import subprocess
import time
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from typing import Optional


class AdbError(RuntimeError):
    """Raised when an ADB command fails unexpectedly."""


@dataclass
class PackageInfo:
    package: str
    version_name: str
    flags: list[str]
    compile_status: str
    compile_reason: str
    activity: str


def run_adb(args: list[str], serial: Optional[str] = None, check: bool = True, timeout: int = 30) -> str:
    """Run an adb command and return stdout."""
    cmd = ["adb"]
    if serial:
        cmd.extend(["-s", serial])
    cmd.extend(args)
    proc = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
    if check and proc.returncode != 0:
        raise AdbError(f"Command failed ({proc.returncode}): {' '.join(cmd)}\n{proc.stderr.strip()}")
    return proc.stdout


def shell(cmd_str: str, serial: Optional[str] = None, check: bool = True, timeout: int = 30) -> str:
    """Run an adb shell command string."""
    return run_adb(["shell", cmd_str], serial=serial, check=check, timeout=timeout)


def check_device(serial: Optional[str] = None) -> dict[str, str]:
    """Verify an authorized device is connected, awake, and unlocked."""
    out = run_adb(["devices", "-l"]).strip().splitlines()[1:]
    devices = [line.split() for line in out if line.strip()]
    if not devices:
        raise AdbError("No ADB devices connected.")
    if serial:
        matches = [d for d in devices if d[0] == serial]
        if not matches:
            raise AdbError(f"Device {serial} not found.")
        dev = matches[0]
    else:
        dev = devices[0]
        serial = dev[0]
    if len(dev) < 2 or dev[1] != "device":
        raise AdbError(f"Device {serial} is not authorized/ready (state={dev[1] if len(dev) > 1 else 'unknown'}).")

    # Wake screen if needed
    power = shell("dumpsys power | grep -E 'mWakefulness=|Display Power'", serial=serial, check=False)
    if "Asleep" in power or "state=OFF" in power:
        shell("input keyevent KEYCODE_WAKEUP", serial=serial)
        time.sleep(0.5)

    model = shell("getprop ro.product.model", serial=serial).strip()
    android_ver = shell("getprop ro.build.version.release", serial=serial).strip()
    sdk_ver = shell("getprop ro.build.version.sdk", serial=serial).strip()
    return {
        "serial": serial,
        "model": model,
        "android_release": android_ver,
        "sdk": sdk_ver,
    }


def resolve_launcher_activity(pkg: str, serial: Optional[str] = None) -> str:
    """Resolve the main launcher component for a package."""
    out = shell(
        f"cmd package resolve-activity --brief -c android.intent.category.LAUNCHER {pkg}",
        serial=serial,
    ).strip().splitlines()
    for line in reversed(out):
        if "/" in line:
            return line.strip()
    raise AdbError(f"Could not resolve launcher activity for {pkg}: {out}")


def get_package_info(pkg: str, serial: Optional[str] = None) -> PackageInfo:
    """Read version, flags, and ART dexopt status for a package."""
    dump = shell(f"dumpsys package {pkg}", serial=serial)
    ver_match = re.search(r"versionName=(\S+)", dump)
    flags_match = re.search(r"flags=\[\s*([^\]]+)\s*\]", dump)
    comp_match = re.search(r"\[status=([^\]]+)\]\s*\[reason=([^\]]+)\]", dump)
    activity = resolve_launcher_activity(pkg, serial=serial)
    return PackageInfo(
        package=pkg,
        version_name=ver_match.group(1) if ver_match else "unknown",
        flags=flags_match.group(1).split() if flags_match else [],
        compile_status=comp_match.group(1) if comp_match else "unknown",
        compile_reason=comp_match.group(2) if comp_match else "unknown",
        activity=activity,
    )


def compile_package(pkg: str, mode: str, serial: Optional[str] = None) -> None:
    """Normalize ART compilation mode (e.g. 'verify' or 'speed') for a package."""
    shell(f"cmd package compile -m {mode} -f {pkg}", serial=serial, timeout=120)


def get_pid(pkg: str, serial: Optional[str] = None) -> Optional[int]:
    """Return the running process PID for a package, or None if not running."""
    out = shell(f"pidof {pkg}", serial=serial, check=False).strip()
    if not out:
        return None
    return int(out.split()[0])


def dump_ui_hierarchy(serial: Optional[str] = None) -> ET.Element:
    """Dump and parse the current UIAutomator XML hierarchy."""
    remote = "/sdcard/__bench_ui.xml"
    shell(f"uiautomator dump {remote}", serial=serial)
    xml_text = shell(f"cat {remote}", serial=serial)
    shell(f"rm -f {remote}", serial=serial, check=False)
    # Strip any MIUI theme_compatibility stacktrace printed before <?xml
    idx = xml_text.find("<?xml")
    if idx == -1:
        idx = xml_text.find("<hierarchy")
    if idx == -1:
        raise AdbError(f"Unexpected uiautomator output: {xml_text[:300]}")
    return ET.fromstring(xml_text[idx:])


def parse_bounds_center(bounds: str) -> tuple[int, int]:
    """Convert '[x1,y1][x2,y2]' into center (x, y)."""
    nums = [int(n) for n in re.findall(r"\d+", bounds)]
    if len(nums) != 4:
        raise AdbError(f"Invalid bounds string: {bounds}")
    return (nums[0] + nums[2]) // 2, (nums[1] + nums[3]) // 2


def find_node_center(
    root: ET.Element,
    *,
    resource_id: Optional[str] = None,
    content_desc: Optional[str] = None,
    text: Optional[str] = None,
) -> Optional[tuple[int, int]]:
    """Find the first matching UI node and return its center coordinates."""
    for node in root.iter("node"):
        if resource_id and node.attrib.get("resource-id") != resource_id:
            continue
        if content_desc and node.attrib.get("content-desc") != content_desc:
            continue
        if text and node.attrib.get("text") != text:
            continue
        bounds = node.attrib.get("bounds", "")
        if bounds:
            return parse_bounds_center(bounds)
    return None
