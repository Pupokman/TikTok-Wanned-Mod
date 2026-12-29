"""Keep only Android's arm64-v8a libraries and verify the signed result."""

import re
import subprocess
import sys
from zipfile import ZipFile

ARM = "lib/arm64-v8a/"
SIGNATURE = re.compile(r"META-INF/(MANIFEST\.MF|[^/]+\.(SF|RSA|DSA|EC))", re.I)


def inventory(apk):
    payload = {}
    remove = []
    with ZipFile(apk) as archive:
        for item in archive.infolist():
            name = item.filename
            if item.is_dir() or SIGNATURE.fullmatch(name):
                continue
            if name.startswith("lib/") and not name.startswith(ARM):
                remove.append(name)
                continue
            if name in payload:
                raise ValueError(f"Duplicate entry: {name}")
            payload[name] = item.file_size, item.CRC
    libs = [n for n in payload if n.startswith(ARM) and n.endswith(".so")]
    if not libs:
        raise ValueError("No ARM64 libraries")
    print(f"{apk}: {len(libs)} ARM64 libraries, {len(remove)} files for other ABIs")
    return payload, remove


if __name__ == "__main__":
    original, output = sys.argv[1:]
    expected, unwanted = inventory(original)
    if output == "--strip":
        if unwanted:
            subprocess.run(["zip", "-q", "-d", original, "-@"],
                           input="\n".join(unwanted) + "\n", text=True, check=True)
    actual, extra = inventory(original if output == "--strip" else output)
    if extra or actual != expected:
        raise SystemExit("Unexpected ABI or changed APK contents")
