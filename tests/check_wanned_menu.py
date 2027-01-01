"""Exercise the real navigation bar when the disposable emulator shows it."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.zhiliaoapp.musically"


def adb(*args):
    return subprocess.check_output(["adb", *map(str, args)], timeout=30, text=True)


def snapshot():
    path = "/sdcard/wanned-test.xml"
    adb("shell", "rm", "-f", path)
    try:
        adb("shell", "uiautomator", "dump", path)
        return [n for n in ET.fromstring(adb("exec-out", "cat", path)).iter("node")
                if n.get("package") == PACKAGE]
    except (subprocess.CalledProcessError, subprocess.TimeoutExpired, ET.ParseError):
        return []


def find(labels, tries=3, bottom=False):
    for _ in range(tries):
        time.sleep(1)
        nodes = snapshot()
        for n in nodes:
            values = [n.get("text", ""), n.get("content-desc", "").split(",")[0].strip()]
            if not any(label in values for label in labels):
                continue
            x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n.get("bounds")))
            if x1 >= x2 or y1 >= y2 or x1 < 0 or y1 < 0 or (bottom and y1 < height * 0.75):
                continue
            return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def require(*labels):
    point = find(labels)
    if not point:
        raise RuntimeError(f"Wanned Menu did not show {labels}")
    return point


assert adb("shell", "getprop", "ro.kernel.qemu").strip() == "1" or adb(
    "shell", "getprop", "ro.boot.qemu").strip() == "1"
height = int(re.findall(r"\d+x(\d+)", adb("shell", "wm", "size"))[-1])
pid = adb("shell", "pidof", "-s", PACKAGE).strip()
if "NewUserJourneyActivity" in adb("shell", "dumpsys", "activity", "top").split("ACTIVITY ")[-1][:240]:
    # Do not consent to terms, sign in or grant permissions during the test.
    print(adb("shell", "am", "start", "-W", "-n", PACKAGE + "/com.ss.android.ugc.aweme.main.MainActivity")[:400])
    time.sleep(5)
home = find(("Home", "Главная"), bottom=True)
if home:
    adb("shell", "input", "swipe", *home, *home, 1000)
    require("Wanned Menu")
    print("Long press on Home opened Wanned Menu")
    adb("shell", "input", "tap", *require("My filters", "Мои фильтры"))
    require("Save", "Сохранить", "SAVE", "СОХРАНИТЬ")
    adb("shell", "input", "keyevent", "BACK")
    for tabs, expected in [
        (("Player", "Плеер"), ("Playback speed", "Скорость воспроизведения")),
        (("Network", "Сеть"), ("Video DNS", "DNS для видео")),
        (("Files", "Файлы"), ("Download path", "Папка для загрузок")),
        (("SIM",), ("Country", "Страна")),
        (("About", "О моде"), ("Check for updates", "Проверить обновления")),
        (("Feed", "Лента"), ("My filters", "Мои фильтры")),
    ]:
        adb("shell", "input", "tap", *require(*tabs))
        require(*expected)
        print("Verified Wanned Menu tab", tabs[0])
    adb("shell", "input", "keyevent", "BACK")
else:
    print("::warning::No accessible Home tab on first run. Gesture and menu UI not tested.")
time.sleep(2)
assert adb("shell", "pidof", "-s", PACKAGE).strip() == pid
