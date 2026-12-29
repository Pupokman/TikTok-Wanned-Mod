"""Choose a complete stock TikTok package, preferring matching ARM64 splits."""

import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
from tempfile import TemporaryDirectory
from zipfile import BadZipFile, ZipFile

PACKAGE = "com.zhiliaoapp.musically"
STOCK_SIGNER = "d79f7cb8509a5e7e71c4f2afcfb75ea8c87177ca"


def unpack(archive, dest):
    with ZipFile(archive) as bundle:
        parts = [i for i in bundle.infolist() if i.filename.endswith(".apk")]
        if not parts or sum(i.file_size for i in parts) > 2 * 1024**3:
            raise ValueError("Invalid APK bundle")
        for item in parts:
            name = Path(item.filename).name
            if not re.fullmatch(r"[\w@.+-]+\.apk", name):
                raise ValueError("Invalid split name")
            with bundle.open(item) as source, (dest / name).open("xb") as target:
                shutil.copyfileobj(source, target)


def inspect(folder):
    base = None
    arm = False
    codes = set()
    splits = set()
    for path in sorted(folder.glob("*.apk")):
        result = subprocess.check_output(
            ["apksigner", "verify", "--print-certs", path], text=True)
        signers = {line.split()[-1].lower() for line in result.splitlines()
                   if "certificate SHA-1 digest:" in line and "stamp" not in line.lower()}
        if signers != {STOCK_SIGNER}:
            raise ValueError(f"Unexpected stock signer on {path.name}")
        info = subprocess.check_output(["aapt", "dump", "badging", path], text=True)
        fields = dict(re.findall(r"(\w+)='([^']*)'", info.splitlines()[0]))
        if fields.get("name") != PACKAGE or not fields.get("versionCode", "").isdigit():
            raise ValueError(f"Unexpected package on {path.name}")
        codes.add(fields["versionCode"])
        split = fields.get("split", "")
        if split in splits:
            raise ValueError(f"Duplicate split {split!r}")
        splits.add(split)
        if not split:
            base = path
            version = fields.get("versionName", "")
        with ZipFile(path) as apk:
            arm |= any(n.startswith("lib/arm64-v8a/") and n.endswith(".so")
                       for n in apk.namelist())
    if not base or not arm or len(codes) != 1 or not re.fullmatch(r"\d+\.\d+\.\d+", version):
        raise ValueError("Missing base, ARM64 libraries or consistent version")
    return base, version, codes.pop(), len(splits)


def prefer_splits(stock, temp):
    base, version, code, count = stock
    if count > 1:
        return stock
    print(f"Looking for an ARM64 XAPK for TikTok {version} ({code})", flush=True)
    bundle = temp / "arm64.xapk"
    url = f"https://d.apkpure.com/b/XAPK/{PACKAGE}?versionCode={code}&arch=arm64-v8a"
    try:
        subprocess.run(["curl", "-fsSL", "--max-time", "120", "--max-filesize",
                        "1073741824", "-o", bundle, url], check=True)
        unpack(bundle, temp)
        candidate = inspect(temp)
        if candidate[1:3] == (version, code) and candidate[3] > 1:
            return candidate
        print("No split set matching the base version")
    except (OSError, BadZipFile, ValueError, subprocess.CalledProcessError) as exc:
        print(f"Could not use the optional XAPK: {exc}")
    return stock


def main(folder, requested):
    for archive in [*folder.glob("*.apks"), *folder.glob("*.xapk")]:
        unpack(archive, folder)
    stock = inspect(folder)
    if requested and stock[1] != requested:
        raise ValueError(f"Expected TikTok {requested}, got {stock[1]}")
    with TemporaryDirectory() as temp:
        base, version, code, count = prefer_splits(stock, Path(temp))
        print(f"==> TikTok version: {version}")
        print(f"==> Selected base: {base.name} ({code}), {count} APK(s)")
        dest = Path("tiktok_original_dl")
        dest.mkdir()
        for apk in base.parent.glob("*.apk"):
            shutil.copyfile(apk, dest / apk.name)
        shutil.copyfile(base, "raw-base-original.apk")
        with open(os.environ["GITHUB_ENV"], "a") as env:
            print(f"BASE_APK_NAME={base.name}", f"TIKTOK_VERSION={version}",
                  f"STOCK_PARTS={count}", f"STOCK_CODE={code}", sep="\n", file=env)


if __name__ == "__main__":
    main(Path(sys.argv[1]), sys.argv[2])
