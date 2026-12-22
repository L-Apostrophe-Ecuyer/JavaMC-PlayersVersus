#!/usr/bin/env python3
"""How big and how complex the project is: run from the repository root.

    python3 tools/size-report.py

Prints, by kind of file, the files, lines, bytes and information (the size xz -9 gives the text, which repetition and
formatting don't inflate), then the mixins (and how many are accessors or overwrite vanilla methods) and the Java's
cyclomatic complexity if `lizard` is installed. Only the files git tracks count.
"""
import collections
import lzma
import os
import re
import subprocess

BINARY = (".png", ".ogg", ".nbt", ".jar", ".bbmodel")


def kind(path):
    if path.endswith(".ogg"):
        return "sounds"
    if path.endswith(".png"):
        return "textures"
    if path.endswith(".nbt"):
        return "structures"
    if path.startswith(("src/main/java", "src/client/java")):
        return "Java"
    if path.startswith("src/datagen/java"):
        return "data generation"
    if path.startswith(("src/test", "src/gametest")):
        return "tests"
    if "/lang/" in path:
        return "language"
    if path.startswith("src/main/resources/data"):
        return "data JSON"
    if path.startswith(("src/main/resources/assets", "src/client/resources")):
        return "asset JSON"
    if path.startswith("tools/"):
        return "tools"
    if path.endswith(".md") or path.startswith(".claude/"):
        return "docs"
    return "build, CI, other"


def main():
    files = [f for f in subprocess.run(["git", "ls-files"], capture_output=True, text=True).stdout.splitlines() if os.path.isfile(f)]
    rows = collections.defaultdict(lambda: [0, 0, 0, b""])
    for path in files:
        data = open(path, "rb").read()
        row = rows[kind(path)]
        row[0] += 1
        row[2] += len(data)
        if not path.endswith(BINARY):
            row[1] += data.count(b"\n")
            row[3] += data
    print(f"{'kind':18} {'files':>6} {'lines':>8} {'KB':>8} {'info KB':>8}")
    total = [0, 0, 0, b""]
    for name, (count, lines, size, text) in sorted(rows.items(), key=lambda item: -item[1][2]):
        info = len(lzma.compress(text, preset=9)) if text else 0
        print(f"{name:18} {count:6} {lines:8} {size / 1024:8.0f} {info / 1024:8.0f}")
        total = [total[0] + count, total[1] + lines, total[2] + size, total[3] + text]
    print(f"{'total':18} {total[0]:6} {total[1]:8} {total[2] / 1024:8.0f} {len(lzma.compress(total[3], preset=9)) / 1024:8.0f}")

    mixins = [f for f in files if "/mixin/" in f and f.endswith(".java")]
    text = {f: open(f, encoding="utf-8").read() for f in mixins}
    accessors = [f for f, s in text.items() if ("@Accessor" in s or "@Invoker" in s) and not re.search(r"@(Inject|Redirect|Overwrite|Modify\w+|Wrap\w+)", s)]
    overwrites = sum(s.count("@Overwrite") for s in text.values())
    print(f"\nmixins {len(mixins)} ({sum(s.count(chr(10)) for s in text.values())} lines): accessors {len(accessors)}, @Overwrite {overwrites}")

    try:
        out = subprocess.run(["lizard", "-l", "java", "src/main/java", "src/client/java", "--csv"], capture_output=True, text=True).stdout
        ccn = [int(line.split(",")[1]) for line in out.splitlines() if line.count(",") > 6]
        print(f"functions {len(ccn)}, complexity total {sum(ccn)}, mean {sum(ccn) / len(ccn):.2f}, "
              f"over 15: {sum(1 for c in ccn if c > 15)} (excess {sum(c - 15 for c in ccn if c > 15)}), over 25: {sum(1 for c in ccn if c > 25)}")
    except (FileNotFoundError, ZeroDivisionError):
        print("complexity: install lizard (pip install lizard) to measure it")


if __name__ == "__main__":
    main()
