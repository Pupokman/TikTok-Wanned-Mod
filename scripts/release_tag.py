"""Allocate a release tag from Git history, even if GitHub release metadata is lost."""

import re
import sys


def next_tag(version, beta, tags):
    if not re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", version):
        raise ValueError("Invalid TikTok version")
    pattern = re.compile(rf"v{re.escape(version)}-fixed\.([0-9]+)(?:-beta\.([0-9]+))?")
    revisions = []
    for tag in tags:
        match = pattern.fullmatch(tag)
        if match:
            revisions.append((int(match[1]), int(match[2] or 0)))
    stable = max((r for r, b in revisions if b == 0), default=0)
    revision = max([stable + 1] + [r for r, _ in revisions])
    tag = f"v{version}-fixed.{revision}"
    if beta:
        number = 1 + max((b for r, b in revisions if r == revision), default=0)
        tag += f"-beta.{number}"
    return tag, revision


if __name__ == "__main__":
    version, channel = sys.argv[1:]
    if channel not in {"stable", "beta"}:
        raise ValueError("Invalid release channel")
    print(*next_tag(version, channel == "beta", (line.strip() for line in sys.stdin)))
