#!/usr/bin/env python3
"""Reports the size metrics the refactoring report tracks.

Counts, for every Java file under a source root: the longest method, how many methods run
longer than a threshold, the widest parameter list, and the total lines of code. These are
the numbers quoted before and after the refactoring pass in docs/refactoring-report.md, so
they are measured by a script rather than by eye.

Usage:  python3 scripts/metrics.py src/main/java [--threshold 30] [--top 10]
"""
from __future__ import annotations

import argparse
import pathlib
import re
import sys

SIGNATURE = re.compile(
    r"^\s*(?:public|protected|private)\s+"
    r"(?:static\s+|final\s+|abstract\s+|synchronized\s+)*"
    r"[\w<>\[\],.?\s]+\s+(\w+)\s*\("
)


def methods_in(path: pathlib.Path):
    """Yields (name, line count, parameter count) for every method in one file."""
    lines = path.read_text(encoding="utf-8").splitlines()
    index = 0
    while index < len(lines):
        match = SIGNATURE.match(lines[index])
        if not match or lines[index].rstrip().endswith(";"):
            index += 1
            continue
        name = match.group(1)
        # Collect the signature, which may wrap over several lines.
        signature = lines[index]
        cursor = index
        while "{" not in signature and cursor + 1 < len(lines):
            cursor += 1
            signature += " " + lines[cursor].strip()
        inside = signature[signature.find("(") + 1:signature.rfind(")")] \
            if ")" in signature else ""
        parameters = 0 if not inside.strip() else inside.count(",") + 1
        # Walk the body by counting braces.
        depth = 0
        start = cursor
        started = False
        while cursor < len(lines):
            depth += lines[cursor].count("{") - lines[cursor].count("}")
            if "{" in lines[cursor]:
                started = True
            if started and depth <= 0:
                break
            cursor += 1
        yield name, cursor - start + 1, parameters
        index = cursor + 1


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", help="source root, for example src/main/java")
    parser.add_argument("--threshold", type=int, default=30,
                        help="a method longer than this is reported (default 30)")
    parser.add_argument("--top", type=int, default=10,
                        help="how many of the longest methods to list (default 10)")
    args = parser.parse_args()

    root = pathlib.Path(args.root)
    if not root.is_dir():
        print(f"{args.root} is not a directory.", file=sys.stderr)
        return 2

    found = []
    files = sorted(root.rglob("*.java"))
    total_lines = 0
    for path in files:
        total_lines += len(path.read_text(encoding="utf-8").splitlines())
        for name, length, parameters in methods_in(path):
            found.append((length, parameters, name, path.relative_to(root)))

    if not found:
        print("No methods found.")
        return 0

    long_methods = [row for row in found if row[0] > args.threshold]
    widest = max(found, key=lambda row: row[1])

    print(f"files                      {len(files)}")
    print(f"lines of java              {total_lines}")
    print(f"methods                    {len(found)}")
    print(f"longest method             {max(found)[0]} lines ({max(found)[2]})")
    print(f"methods over {args.threshold:<3} lines     {len(long_methods)}")
    print(f"widest parameter list      {widest[1]} ({widest[2]})")
    print()
    print(f"the {args.top} longest:")
    for length, parameters, name, path in sorted(found, reverse=True)[:args.top]:
        print(f"  {length:4}  {name:<28} {path}")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except BrokenPipeError:
        # Piping the output into head closes the pipe early, which is not an error.
        sys.stderr.close()
        sys.exit(0)
