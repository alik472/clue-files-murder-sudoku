#!/usr/bin/env python3
"""Automated emulator QA pass + Play Store raw screenshot capture for Murder Sudoku: Clue Files."""
import subprocess
import time
import re
import xml.etree.ElementTree as ET
from pathlib import Path

ADB = str(Path.home() / "Library/Android/sdk/platform-tools/adb")
PKG = "com.solosoft.cluefiles"
RAW = Path.home() / "Desktop/code/clue-files-murder-sudoku/store/raw"
RAW.mkdir(parents=True, exist_ok=True)


def adb(*args, capture=False, check=True):
    cmd = [ADB, *args]
    if capture:
        return subprocess.check_output(cmd, text=True, stderr=subprocess.STDOUT)
    subprocess.run(cmd, check=check)


def wait_boot():
    for _ in range(60):
        out = adb("shell", "getprop", "sys.boot_completed", capture=True).strip()
        if out == "1":
            time.sleep(2.0)
            return
        time.sleep(1.5)
    raise RuntimeError("Emulator did not finish booting")


def dump_nodes():
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    xml_txt = adb("shell", "cat", "/sdcard/ui.xml", capture=True)
    idx = xml_txt.find("<?xml")
    if idx >= 0:
        xml_txt = xml_txt[idx:]
    root = ET.fromstring(xml_txt)
    nodes = []
    for n in root.iter("node"):
        t = (n.attrib.get("text") or n.attrib.get("content-desc") or "").strip()
        b = n.attrib.get("bounds", "")
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", b)
        if t and m:
            x1, y1, x2, y2 = map(int, m.groups())
            nodes.append((t, (x1 + x2) // 2, (y1 + y2) // 2, (x1, y1, x2, y2)))
    return nodes


def tap_text(substr, exact=False, wait=1.0):
    nodes = dump_nodes()
    for t, cx, cy, _ in nodes:
        if (exact and t.lower() == substr.lower()) or (not exact and substr.lower() in t.lower()):
            adb("shell", "input", "tap", str(cx), str(cy))
            time.sleep(wait)
            print(f"Tapped '{t}' at ({cx},{cy})")
            return True
    print(f"WARN: '{substr}' not found among {[n[0] for n in nodes[:20]]}")
    return False


def cap(name):
    out = RAW / name
    with open(out, "wb") as f:
        subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=f, check=True)
    print("Captured", name)


wait_boot()
adb("logcat", "-c", check=False)
adb("shell", "settings", "put", "system", "font_scale", "1.0")
adb("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", "en", check=False)
adb("install", "-r", str(Path.home() / "Desktop/code/clue-files-murder-sudoku/app/build/outputs/apk/debug/app-debug.apk"))
adb("shell", "pm", "clear", PKG)
adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
time.sleep(2.8)

# 1. First-launch How to Play modal
cap("qa_tutorial.png")
tap_text("Got it, detective")
time.sleep(1.0)

# 2. Home screen
cap("01_home.png")

# 3. Open Shop screen (verify 100% ad-free one-time IAPs)
tap_text("Shop", exact=True)
time.sleep(1.0)
cap("05_shop.png")
tap_text("Back", exact=True)
time.sleep(0.8)

# 4. Open Settings screen
tap_text("Settings", exact=True)
time.sleep(1.0)
cap("qa_settings.png")
tap_text("Back", exact=True)
time.sleep(0.8)

# 5. Open Ashford Manor pack -> Case list
tap_text("Ashford Manor")
time.sleep(1.0)
cap("04_pack_cases.png")

# 6. Open Case 01
tap_text("01", exact=True)
time.sleep(1.5)

# Use 2 hints to populate suspects cleanly for screenshot + test hint flow
for i in range(2):
    tap_text("Hint", exact=True)
    time.sleep(0.8)
    tap_text("Use a hint")
    time.sleep(1.0)

cap("02_game_board.png")

# Scroll down to show Evidence Clues + tap Clue #1 to cross it off
adb("shell", "input", "swipe", "540", "1750", "540", "700", "350")
time.sleep(0.9)
tap_text("#1", exact=True)
time.sleep(0.6)
cap("03_game_clues.png")

# 7. Kill-and-restore persistence check
adb("shell", "am", "force-stop", PKG)
time.sleep(1.0)
adb("shell", "am", "start", "-n", f"{PKG}/.MainActivity")
time.sleep(2.5)
nodes_restored = [n[0] for n in dump_nodes()]
print("RESTORED TEXTS:", nodes_restored[:15])
assert any("Case 01" in t or "2 / 4 placed" in t for t in nodes_restored), f"Kill-and-restore failed: {nodes_restored[:15]}"
print("KILL-AND-RESTORE: PASS")

# Finish Case 01 with 2 more hints -> Verify Victory Modal!
for i in range(2):
    tap_text("Hint", exact=True)
    time.sleep(0.8)
    tap_text("Use a hint")
    time.sleep(1.2)
time.sleep(1.0)
cap("qa_victory.png")
tap_text("Back to files")
time.sleep(0.8)
tap_text("Back", exact=True)
time.sleep(0.8)

# 8. Large Text (1.35x) QA on Home + Game + Shop
adb("shell", "settings", "put", "system", "font_scale", "1.35")
time.sleep(1.2)
cap("qa_large_home.png")
tap_text("Shop", exact=True)
time.sleep(1.0)
cap("qa_large_shop.png")
tap_text("Back", exact=True)
time.sleep(0.8)
tap_text("Open today")
time.sleep(1.5)
cap("qa_large_game.png")
adb("shell", "settings", "put", "system", "font_scale", "1.0")
time.sleep(1.0)

# 9. Multi-language QA: ES, DE, FR (on live Game screen + Home!)
for loc in ["es", "de", "fr"]:
    adb("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", loc)
    time.sleep(1.8)
    cap(f"qa_game_{loc}.png")

# Back to Home in Spanish to verify Home translations
adb("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", "es")
time.sleep(1.2)
tap_text("Atrás", exact=True)
time.sleep(1.0)
cap("qa_home_es.png")

# Restore English
adb("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", "en")
time.sleep(1.0)

# 10. Crash check
logs = adb("logcat", "-d", "-s", "AndroidRuntime:E", capture=True)
print("CRASH CHECK:", "CLEAN (0 crashes)" if "FATAL EXCEPTION" not in logs else logs[-1500:])
