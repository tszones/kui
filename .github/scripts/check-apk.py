"""Installs the Showcase APK on the running emulator, walks through it, and takes screenshots.

Fails when the app does not install or update, a page does not open, or the app crashes.
Usage: python3 -I check-apk.py <apk> <screenshot-dir> <older-apk>
"""

import html
import pathlib
import re
import struct
import subprocess
import sys
import time

PACKAGE = "com.tszones.kui"
apk, out, older = sys.argv[1], pathlib.Path(sys.argv[2]), sys.argv[3]
out.mkdir(parents=True, exist_ok=True)


def adb(*args, check=True):
    result = subprocess.run(["adb", *args], capture_output=True, timeout=120)
    if check and result.returncode != 0:
        sys.exit(f"adb {args[0]} failed: {(result.stdout + result.stderr).decode(errors='replace')}")
    return result.stdout


def shell(command, check=False):
    return adb("shell", command, check=check).decode(errors="replace")


def screen():
    """Size and a function that returns the brightness (0-255) of a pixel."""
    raw = adb("exec-out", "screencap")
    width, height = struct.unpack("<II", raw[:8])
    pixels = raw[len(raw) - width * height * 4 :]
    return width, height, lambda x, y: sum(pixels[(y * width + x) * 4 :][:3]) / 3


def nodes():
    """Name and bounds of everything on the screen that has a text or a description."""
    shell("uiautomator dump /data/local/tmp/window.xml")
    xml = adb("exec-out", "cat", "/data/local/tmp/window.xml", check=False).decode(errors="replace")
    for node in re.findall(r"<node ([^>]*)>", xml):
        attributes = dict(re.findall(r'([\w-]+)="([^"]*)"', node))
        bounds = [int(n) for n in re.findall(r"-?\d+", attributes["bounds"])]
        for key in ("text", "content-desc"):
            if attributes.get(key):
                yield html.unescape(attributes[key]), bounds


def crash_log():
    return shell("logcat -d -b crash")


def fail(message):
    (out / "failure.png").write_bytes(adb("exec-out", "screencap", "-p", check=False))
    sys.exit(f"{message}\n{crash_log()}")


def wait_for(name, seconds=150, scroll=False):
    # Reading the screen can take ten seconds on a busy runner.
    end = time.time() + seconds
    while time.time() < end:
        if PACKAGE in crash_log():
            fail("The app crashed")
        found = dict(reversed(list(nodes())))
        if name in found:
            left, top, right, bottom = found[name]
            # A row at the edge may be under the navigation bar.
            if not scroll or bottom < height * 0.9:
                return (left + right) // 2, (top + bottom) // 2
        if "Wait" in found:  # "System UI isn't responding" on a slow emulator
            tap(found["Wait"][0] + 5, found["Wait"][1] + 5)
        elif scroll:
            shell(f"input swipe {width // 2} {height * 7 // 10} {width // 2} {height * 2 // 10} 300")
        time.sleep(1)
    fail(f"Not on the screen: {name}")


def tap(x, y):
    shell(f"input tap {x} {y}")
    time.sleep(1.5)


def shot(name):
    (out / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p"))
    print("ok", name, flush=True)


def cold_start():
    shell(f"am force-stop {PACKAGE}")
    print(shell(f"am start -W -n {PACKAGE}/.MainActivity", check=True).strip())
    wait_for("Theme")
    time.sleep(1)


def open_page(name):
    cold_start()
    tap(*wait_for(name, scroll=True))
    wait_for("Back")
    wait_for(name)



def install(path):
    """Installs over what is there. Fails when the key differs or the version is lower."""
    print(adb("install", "-r", path).decode().strip())
    version = int(re.search(r"versionCode=(\d+)", shell(f"dumpsys package {PACKAGE}"))[1])
    print("versionCode", version)
    return version


width, height, _ = screen()
shell("logcat -b all -c")
before = install(older)
cold_start()
if install(apk) <= before:
    fail("The version code did not go up")
print("ok update", flush=True)

# The same status bar in every screenshot.
shell("settings put global sysui_demo_allowed 1")
for command in (
    "enter",
    "clock -e hhmm 0930",
    "battery -e level 100 -e plugged false",
    "network -e wifi show -e level 4 -e fully true",
    "network -e mobile hide",
    "notifications -e visible false",
):
    shell(f"am broadcast -a com.android.systemui.demo -e command {command}")

cold_start()
if "mInputShown=true" in shell("dumpsys input_method"):
    fail("The keyboard is open after the start")
for theme in ("Light", "Dark"):
    tap(*wait_for("Theme"))
    tap(*wait_for(theme))
    # The theme has to last until the next start.
    cold_start()
    shot(f"home-{theme.lower()}")
    for page in ("Button", "Sign in", "Settings"):
        open_page(page)
        shot(f"{page.lower().replace(' ', '-')}-{theme.lower()}")
    if (screen()[2](4, height // 2) < 60) != (theme == "Dark"):
        fail(f"The {theme.lower()} theme does not look {theme.lower()}")
    cold_start()

if PACKAGE in crash_log() or not shell(f"pidof {PACKAGE}").strip():
    fail("The app is not running at the end")
print("The app installs, starts, and opens every page.")
