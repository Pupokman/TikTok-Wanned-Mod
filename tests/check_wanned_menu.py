"""Check the release menu with the real Home tab, or with a fixture if onboarding hides it."""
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


def locate(nodes, labels, bottom=False):
    for n in nodes:
        values = [n.get("text", ""), n.get("content-desc", "").split(",")[0].strip()]
        if not any(label in values for label in labels):
            continue
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n.get("bounds")))
        if x1 >= x2 or y1 >= y2 or x1 < 0 or y1 < 0 or (bottom and y1 < height * 0.75):
            continue
        return (x1 + x2) // 2, (y1 + y2) // 2
    return None


def find(labels, tries=3, bottom=False):
    for _ in range(tries):
        time.sleep(1)
        point = locate(snapshot(), labels, bottom)
        if point:
            return point
    return None


def find_home():
    # A clean install can show optional interest selection or a swipe tutorial.
    # Only dismiss named optional screens. Stop on terms, consent or login.
    for _ in range(6):
        time.sleep(2)
        nodes = snapshot()
        if not nodes:
            continue
        labels = [n.get("text") or n.get("content-desc", "") for n in nodes]
        visible = " ".join(labels).lower()
        if any(word in visible for word in ("terms of", "by continuing", "by tapping", "consent",
                                            "i agree", "соглашаетесь", "принимаю условия")):
            print("First-run agreement shown, stopping UI navigation.")
            return None
        home = locate(nodes, ("Home", "Главная"), bottom=True)
        controls = ("Skip", "Skip for now", "Not now", "Maybe later", "Пропустить", "Не сейчас")
        if not home and any(t in visible for t in ("swipe up", "watching videos", "start watching", "проведите вверх")):
            controls += ("Start watching", "Начать просмотр")
        for control in controls:
            point = locate(nodes, (control,))
            if point:
                print("Dismiss optional first-run screen with", control)
                adb("shell", "input", "tap", *point)
                break
        else:
            if home:
                return home
            if "swipe up" in visible or "проведите вверх" in visible:
                adb("shell", "input", "swipe", width // 2, height * 2 // 3, width // 2, height // 3, 350)
                continue
            print("No recognized first-run controls. Visible nodes", len(nodes))
    return None


def require(*labels):
    point = find(labels)
    if not point:
        if PACKAGE == "app.wanned.menutest":
            print("Visible fixture labels", [node.get("text", "")[:50] for node in snapshot()][:35])
        raise RuntimeError(f"Wanned Menu did not show {labels}")
    return point


assert adb("shell", "getprop", "ro.kernel.qemu").strip() == "1" or adb(
    "shell", "getprop", "ro.boot.qemu").strip() == "1"
width, height = map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1])
pid = adb("shell", "pidof", "-s", PACKAGE).strip()
home = find_home()
fixture = home is None
if fixture:
    print("::warning::Onboarding hides the actual Home tab. Testing the installed menu on fixture views.")
    assert adb("shell", "pidof", "-s", PACKAGE).strip() == pid
    subprocess.run(["bash", "tests/menu/install.sh"], check=True)
    PACKAGE = "app.wanned.menutest"
    home = require("Home")
    pid = adb("shell", "pidof", "-s", PACKAGE).strip()
    adb("shell", "input", "tap", *home)
    home = require("Tap OK")
    print("Fixture retained the normal tap listener")
if home:
    adb("shell", "input", "swipe", *home, *home, 1000)
    require("Wanned Menu")
    print("Long press on Home opened Wanned Menu")
    adb("shell", "input", "tap", *require("My filters", "Мои фильтры"))
    require("Save", "Сохранить", "SAVE", "СОХРАНИТЬ")
    adb("shell", "input", "tap", *require("Cancel", "CANCEL", "Отмена", "ОТМЕНА"))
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
if fixture:
    require("Tap OK")
    adb("shell", "input", "tap", *require("Wanned Menu"))
    require("My filters", "Мои фильтры")
    print("Fixture profile entry opened Wanned Menu")
time.sleep(2)
assert adb("shell", "pidof", "-s", PACKAGE).strip() == pid
