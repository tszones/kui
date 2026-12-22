"""Runs a script that operates an app on the connected Android emulator, for the workflow try-on-android.yml.

Usage: python3 phone.py <script.py> <directory for the results> <apk> [minutes]

The script is Python. Everything below without a leading underscore can be used in it without an import:

    start()                         # opens the app
    page("Popover")                 # opens a page of the Showcase
    tap("Size")                     # what is on the screen, by its text or description
    shot("popover")                 # popover.png
    with record("flick"):           # flick.mp4
        flick("up", times=2)

A target is a text, a text with * at its end for what it begins with, or a pair of dp from the top left.
Every action waits for its target, and ends the run with a picture when it does not come or the app crashes.
"""

import contextlib
import html
import pathlib
import re
import shlex
import signal
import subprocess
import sys
import time
import traceback

_out = pathlib.Path()
_package = ""
_screen = ""


class Stop(Exception):
    """Ends the run with a message for the person who wrote the script."""


def _adb(*args, check=True, timeout=60):
    try:
        result = subprocess.run(["adb", *args], capture_output=True, timeout=timeout)
    except subprocess.TimeoutExpired:
        raise Stop(f"The phone did not answer within {timeout} s: adb {' '.join(args)[:200]}") from None
    if check and result.returncode != 0:
        raise Stop(f"adb {' '.join(args)[:200]} failed: {(result.stdout + result.stderr).decode(errors='replace').strip()}")
    return result.stdout


def shell(command, check=False):
    """Runs a command on the phone and returns what it prints."""
    return _adb("shell", command, check=check).decode(errors="replace").replace("\r", "").strip()


def log(*what):
    """Prints a line with the time since the start."""
    print(f"{time.monotonic() - _began:6.1f}", *what, flush=True)


_began = time.monotonic()
_sdk = 0
_density = 1.0


# What is on the screen


def _read():
    """The nodes of the screen: text or description, bounds in pixels, whether it is a text field."""
    global _screen
    for _ in range(3):
        xml = _adb("exec-out", "uiautomator", "dump", "/dev/tty", check=False).decode(errors="replace")
        if "<hierarchy" in xml:
            _screen = xml
            break
    else:
        # Something that never stops moving, such as a spinner, keeps Android from describing the screen.
        raise Stop(f"Android could not describe the screen: {xml.strip()[:200]}. Use a pair of dp instead of a text.")
    found = []
    for node in re.findall(r"<node ([^>]*)>", xml):
        of = dict(re.findall(r'([\w-]+)="([^"]*)"', node))
        bounds = tuple(int(n) for n in re.findall(r"-?\d+", of["bounds"]))
        field = of.get("class") == "android.widget.EditText"
        for key in ("text", "content-desc"):
            if of.get(key):
                found.append((html.unescape(of[key]), bounds, field))
        if field and not of.get("text") and not of.get("content-desc"):
            found.append(("", bounds, field))
    return found


def _check_app():
    """Ends the run when the app has crashed or does not respond."""
    crash = _adb("logcat", "-d", "-b", "crash", check=False).decode(errors="replace")
    if _package in crash:
        raise Stop(f"The app crashed:\n{crash.strip()[-4000:]}")
    anr = [line for line in shell("logcat -d -b events -s am_anr").splitlines() if _package in line]
    if anr:
        raise Stop(f"The app did not respond: {anr[-1]}")


def _match(name, text):
    return text.startswith(name[:-1]) if name.endswith("*") else text == name


def _find(name, nth=0, field=False):
    nodes = _read()
    found = [bounds for text, bounds, _ in nodes if _match(name, text)]
    if field:
        # Android describes the field and its name as two things at the same place, of different sizes.
        inputs = {bounds for _, bounds, is_field in nodes if is_field}
        found = [i for f in found for i in inputs if i[0] < (f[0] + f[2]) / 2 < i[2] and i[1] < (f[1] + f[3]) / 2 < i[3]]
    return found[nth] if nth < len(found) else None


def on_screen(name):
    """Whether a text or description is on the screen now."""
    return _find(name) is not None


def texts():
    """All texts and descriptions on the screen, from top to bottom."""
    return [text for text, _, _ in _read()]


def bounds(name, nth=0):
    """Left, top, right, and bottom in dp. Waits for the target."""
    return tuple(round(n / _density, 1) for n in _wait(name, nth))


def _wait(name, nth=0, seconds=20, field=False):
    end = time.monotonic() + seconds
    while True:
        found = _find(name, nth, field)
        if found:
            return found
        _check_app()
        if time.monotonic() > end:
            raise Stop(f'{"The text field " * field}"{name}" did not come within {seconds} s. On the screen: {texts()}')
        time.sleep(0.2)


def wait_for(name, seconds=20):
    """Waits until a text or description is on the screen."""
    _wait(name, seconds=seconds)


def wait_gone(name, seconds=20):
    """Waits until a text or description is no longer on the screen."""
    end = time.monotonic() + seconds
    while on_screen(name):
        _check_app()
        if time.monotonic() > end:
            raise Stop(f'"{name}" was still there after {seconds} s')
        time.sleep(0.2)


def expect(what, message):
    """Notes a check, and goes on when it fails. The run then ends as failed."""
    log("ok  " if what else "FAIL", message)
    if not what:
        _failed.append(message)
        shot(f"fail-{len(_failed)}")


_failed = []


def _point(target, nth=0):
    if isinstance(target, str):
        left, top, right, bottom = _wait(target, nth)
        return (left + right) // 2, (top + bottom) // 2
    return round(target[0] * _density), round(target[1] * _density)


def size():
    """Width and height of the screen in dp, as it is held now."""
    found = re.search(r"cur=(\d+)x(\d+)", shell("dumpsys window displays"))
    return tuple(round(int(n) / _density) for n in found.groups())


# Fingers


def _act(command, what, settle):
    log(what)
    shell(command, check=True)
    time.sleep(settle)
    _check_app()


def tap(target, nth=0, settle=0.8):
    """Taps the target, and waits [settle] seconds for what it starts."""
    x, y = _point(target, nth)
    _act(f"input tap {x} {y}", f"tap {target}", settle)


def double_tap(target, nth=0, settle=0.8):
    x, y = _point(target, nth)
    _act(f"input tap {x} {y}; input tap {x} {y}", f"double tap {target}", settle)


def long_press(target, nth=0, seconds=0.9, settle=0.8):
    x, y = _point(target, nth)
    _act(f"input swipe {x} {y} {x} {y} {round(seconds * 1000)}", f"long press {target}", settle)


@contextlib.contextmanager
def held(target, nth=0, seconds=0.9):
    """Keeps a finger on the target while the block runs, for example to take a picture of it."""
    x, y = _point(target, nth)
    _act(f"input motionevent DOWN {x} {y}", f"finger down on {target}", seconds)
    try:
        yield
    finally:
        shell(f"input motionevent UP {x} {y}")
        log("finger up")
        time.sleep(0.5)


def swipe(start, end, speed=600, settle=0.8):
    """Moves a finger from one target to another at [speed] dp per second. It is still moving when it lets go."""
    (x1, y1), (x2, y2) = _point(start), _point(end)
    distance = ((x2 - x1) ** 2 + (y2 - y1) ** 2) ** 0.5 / _density
    millis = max(20, round(distance / speed * 1000))
    _act(f"input swipe {x1} {y1} {x2} {y2} {millis}", f"swipe {start} to {end} in {millis} ms", settle)


def drag(target, points, settle=0.8, let_go=True):
    """Puts a finger on the target, moves it through pairs of dp, stands still, and lets go. A drag, not a flick."""
    x, y = _point(target)
    steps = "; ".join(f"input motionevent MOVE {round(px * _density)} {round(py * _density)}" for px, py in points)
    up = f"; sleep 0.2; input motionevent UP {round(points[-1][0] * _density)} {round(points[-1][1] * _density)}" if let_go else ""
    _act(f"input motionevent DOWN {x} {y}; {steps}{up}", f"drag {target} through {points}", settle)


def flick(direction, times=1, at=None, length=250, millis=60, settle=1.5):
    """Flicks up, down, left, or right, [times] times without a pause, around [at] or the middle of the screen."""
    width, height = size()
    x, y = (n / _density for n in _point(at)) if at else (width / 2, height / 2)
    dx, dy = {"up": (0, -1), "down": (0, 1), "left": (-1, 0), "right": (1, 0)}[direction]
    ends = [round(n * _density) for n in (x - dx * length / 2, y - dy * length / 2, x + dx * length / 2, y + dy * length / 2)]
    one = "input swipe {} {} {} {} {}".format(*ends, millis)
    _act("; ".join([one] * times), f"flick {direction}, {times} times", settle)


def scroll_to(target, tries=25):
    """Scrolls down until the target is well on the screen."""
    width, height = size()
    for _ in range(tries):
        found = _find(target)
        if found and height * 0.1 < found[3] / _density < height * 0.88:
            return
        shell("input swipe {} {} {} {} 250".format(*(round(n * _density) for n in (width / 2, height * 0.7, width / 2, height * 0.35))))
        time.sleep(0.6)
        _check_app()
    raise Stop(f'"{target}" did not come while scrolling down')


# Keyboard and keys


def keyboard_shown():
    return "mInputShown=true" in shell("dumpsys input_method")


def type_text(text, into=None, nth=0):
    """Types with the keyboard open. [into] is a text field: its text, its label, or a pair of dp. ASCII only."""
    if isinstance(into, str):
        # A label next to the field often has the same text.
        left, top, right, bottom = _wait(into, nth, field=True)
        into = (left + right) / 2 / _density, (top + bottom) / 2 / _density
    if into is not None:
        tap(into)
    end = time.monotonic() + 15
    while not keyboard_shown():
        if time.monotonic() > end:
            raise Stop("The keyboard did not open. Is this a text field, and does it have the focus?")
        time.sleep(0.2)
    time.sleep(0.8)
    if text:
        _act(f"input text {shlex.quote(text.replace(' ', '%s'))}", f"type {text!r}", 0.5)


def fields():
    """The middle of each text field in dp, from top to bottom."""
    return [((b[0] + b[2]) / 2 / _density, (b[1] + b[3]) / 2 / _density) for _, b, field in _read() if field]


def key(name, settle=0.6):
    """Presses a key, for example TAB, ENTER, or DPAD_DOWN."""
    _act(f"input keyevent KEYCODE_{name}", f"key {name}", settle)


def back(settle=1.0):
    """The back button."""
    _act("input keyevent KEYCODE_BACK", "back button", settle)


def back_gesture(side="left", hold=None, settle=1.2):
    """The back gesture from an edge of the screen. With [hold], calls it before letting go, while the preview is shown."""
    if _sdk < 29:
        raise Stop("Android has the back gesture since version 10 (API 29)")
    if shell("settings get secure navigation_mode") != "2":
        shell("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural", check=True)
        time.sleep(3)
    width, height = (n * _density for n in size())
    x1, x2 = (2, width * 0.5) if side == "left" else (width - 2, width * 0.5)
    y = round(height * 0.5)
    if hold is None:
        _act(f"input swipe {round(x1)} {y} {round(x2)} {y} 200", f"back gesture from the {side}", settle)
        return
    moves = "; ".join(f"input motionevent MOVE {round(x1 + (x2 - x1) * i / 6)} {y}" for i in range(1, 7))
    _act(f"input motionevent DOWN {round(x1)} {y}; {moves}", f"back gesture from the {side}, held", 0.5)
    hold()
    _act(f"input motionevent UP {round(x2)} {y}", "let go", settle)


# The phone


def rotate(landscape=True):
    log("landscape" if landscape else "portrait")
    shell("settings put system accelerometer_rotation 0")
    shell(f"settings put system user_rotation {int(landscape)}")
    end = time.monotonic() + 15
    while (size()[0] > size()[1]) != landscape:
        if time.monotonic() > end:
            raise Stop("The phone did not rotate")
        time.sleep(0.3)
    time.sleep(1.5)
    _check_app()


def font(percent):
    """Size of the text in the settings of the phone. 200 is the largest."""
    _act(f"settings put system font_scale {percent / 100}", f"text at {percent}%", 2.5)


def dark(on=True):
    if _sdk < 29:
        raise Stop("Android has a dark theme since version 10 (API 29). Use the button in the app.")
    _act(f"cmd uimode night {'yes' if on else 'no'}", "dark" if on else "light", 2.5)


def rtl(on=True):
    """Gives the app a language that is written from right to left. Its own texts stay in English."""
    if _sdk < 33:
        raise Stop("An app has a language of its own since Android 13 (API 33)")
    locales = "ar" if on else "en-US"
    _act(f"cmd locale set-app-locales {_package} --user 0 --locales {locales}", f"language {locales}", 2.5)


# The app


def start(**extras):
    """Opens the app anew. Texts, numbers, and True or False are passed to it as extras of the intent."""
    activity = shell(f"cmd package resolve-activity --brief {_package}").splitlines()[-1]
    options = "".join(
        f" --{'ez' if isinstance(v, bool) else 'ei' if isinstance(v, int) else 'es'} {k} {shlex.quote(str(v).lower() if isinstance(v, bool) else str(v))}"
        for k, v in extras.items()
    )
    shell(f"am force-stop {_package}")
    log(f"start{options}")
    # The same status bar in every picture.
    demo = "am broadcast -a com.android.systemui.demo -e command"
    shell(f"{demo} enter; {demo} clock -e hhmm 0930; {demo} notifications -e visible false")
    answer = shell(f"am start -W -n {activity}{options}", check=True)
    if "Error" in answer:
        raise Stop(answer)
    time.sleep(1)
    _check_app()


def page(name, example=1):
    """Opens a page of the Showcase app, such as "Popover", and shows one of its examples."""
    start()
    wait_for("Search", seconds=60)
    scroll_to(name)
    tap(name)
    wait_for("Back")
    for _ in range(example - 1):
        tap("Next example", settle=0.4)


# Pictures


def shot(name, wait=True):
    """Takes a picture: <name>.png. Waits until the app has drawn what the last action started, which can take seconds in
    an app that has just been opened. Without [wait] it shows this very moment, for example of an animation."""
    if wait:
        # Android describes the screen only when the app has nothing left to do, or after ten seconds.
        _adb("exec-out", "uiautomator", "dump", "/dev/null", check=False)
    (_out / f"{name}.png").write_bytes(_adb("exec-out", "screencap", "-p"))
    log(f"{name}.png")


@contextlib.contextmanager
def record(name, seconds=60):
    """Records the screen while the block runs: <name>.mp4. A machine without a graphics card draws few frames
    per second, so this shows places and states, and not whether something is smooth."""
    path = f"/sdcard/{name}.mp4"
    shell(f"rm -f {path}")
    recorder = subprocess.Popen(
        ["adb", "shell", f"screenrecord --bit-rate 8000000 --time-limit {seconds} {path}"],
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
    )
    end = time.monotonic() + 10
    while not shell(f"stat -c %s {path} 2>/dev/null").strip("0"):
        if recorder.poll() is not None or time.monotonic() > end:
            recorder.kill()
            raise Stop(f"The recording did not start: {recorder.stdout.read().decode(errors='replace')}")
        time.sleep(0.1)
    time.sleep(0.7)
    try:
        yield
    finally:
        time.sleep(0.5)
        shell("kill -2 $(pidof screenrecord)")
        try:
            recorder.wait(20)
        except subprocess.TimeoutExpired:
            recorder.kill()
        time.sleep(0.5)
        _adb("pull", path, str(_out / f"{name}.mp4"), check=False)
        log(f"{name}.mp4")


def _prepare(apk):
    global _package, _sdk, _density
    _sdk = int(shell("getprop ro.build.version.sdk", check=True))
    _density = int(re.findall(r"density: (\d+)", shell("wm density", check=True))[-1]) / 160
    before = set(shell("pm list packages").split())
    _adb("install", "-r", "-t", apk, timeout=180)
    (added,) = set(shell("pm list packages").split()) - before
    _package = added.removeprefix("package:")
    for command in (
        "settings put global hide_error_dialogs 1",
        "settings put secure show_ime_with_hard_keyboard 1",
        "settings put system accelerometer_rotation 0",
        "svc power stayon true",
        "settings put global sysui_demo_allowed 1",
        "logcat -b all -c",
    ):
        shell(command)
    # The status bar listens to the demo commands only some time after they are allowed.
    time.sleep(2)
    log(f"Android {shell('getprop ro.build.version.release')} (API {_sdk}), {size()} dp, {_package} installed")


def _line(error):
    """The line of the script where it stopped."""
    lines = [f.lineno for f in traceback.extract_tb(error.__traceback__) if f.filename == "script.py"]
    return f"line {lines[-1]}" if lines else "before the first line"


def _main():
    global _out
    script, _out, apk = pathlib.Path(sys.argv[1]).read_text(), pathlib.Path(sys.argv[2]), sys.argv[3]
    minutes = float(sys.argv[4]) if len(sys.argv) > 4 else 6
    _out.mkdir(parents=True, exist_ok=True)

    def late(*_):
        raise Stop(f"The script took longer than {minutes:g} minutes")

    signal.signal(signal.SIGALRM, late)
    problem = None
    try:
        _prepare(apk)
        signal.alarm(round(minutes * 60))
        exec(compile(script, "script.py", "exec"), {k: v for k, v in globals().items() if not k.startswith("_")})
        _check_app()
    except Stop as error:
        problem = f"Stopped at {_line(error)}: {error}"
    except (Exception, SystemExit) as error:
        problem = f"Mistake in the script, {_line(error)}: {type(error).__name__}: {error}"
    signal.alarm(0)
    if problem:
        log(problem)
        with contextlib.suppress(Exception):
            shot("stopped")
            _read()
            (_out / "stopped.xml").write_text(_screen)
    elif _failed:
        problem = f"{len(_failed)} checks failed: {'; '.join(_failed)}"
        log(problem)
    else:
        log("done")
    with contextlib.suppress(Exception):
        (_out / "logcat.txt").write_bytes(_adb("logcat", "-d", "-v", "time", check=False))
    sys.exit(1 if problem else 0)


if __name__ == "__main__":
    _main()
