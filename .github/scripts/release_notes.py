#!/usr/bin/env python3
"""Check the changelog entry of a version and turn it into release notes.

The app shows the notes in its update card, so they have to be short and plain.
"""

from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

ENGLISH = "CHANGELOG.md"
GERMAN = "CHANGELOG.de.md"
REPOSITORY = "https://github.com/Mahagon/ftsm-indoorbike-googlefit-bridge"
# Entries before this version exist only in English.
FIRST_GERMAN_VERSION = (0, 13, 0)
MAX_POINTS = 5
MAX_LENGTH = 160
HEADING = re.compile(r"## (\d+\.\d+\.\d+)")
# The app shows plain text, and readers do not know pull requests or user names.
MARKUP = re.compile(r"[*`<>#@]|\]\(|https?://")

Changelog = dict[str, list[str]]


def parse(text: str) -> Changelog:
    """Return the points of each version, in the order of the file."""

    entries: Changelog = {}
    points: list[str] | None = None
    for line in text.splitlines():
        if line.startswith("## "):
            heading = HEADING.fullmatch(line.strip())
            if heading is None:
                raise ValueError(f"'{line}' is not a version heading such as '## 1.2.3'.")
            if heading[1] in entries:
                raise ValueError(f"Version {heading[1]} appears twice.")
            points = entries[heading[1]] = []
        elif points is not None and line.startswith("- "):
            points.append(line[2:].strip())
        elif points is not None and line.strip():
            raise ValueError(f"Write every point on one line that starts with '- ': {line}")
    return entries


def problems(version: str, points: list[str] | None, file: str) -> list[str]:
    if not points:
        return [f"{file} has no points for version {version}."]
    found = []
    if len(points) > MAX_POINTS:
        found.append(f"{file}: {version} has {len(points)} points, but at most {MAX_POINTS} fit.")
    for point in points:
        if len(point) > MAX_LENGTH:
            found.append(f"{file}: {len(point)} characters instead of at most {MAX_LENGTH}: {point}")
        if MARKUP.search(point):
            found.append(f"{file}: use plain text without links, markup or user names: {point}")
    return found


def check(version: str, english: Changelog, german: Changelog) -> list[str]:
    """Return one message for everything that is wrong with the entry of *version*."""

    found = problems(version, english.get(version), ENGLISH)
    if needs_german(version):
        found += problems(version, german.get(version), GERMAN)
        if not found and len(english[version]) != len(german[version]):
            found.append(f"The English and German entries for {version} have a different number of points.")
    return found


def needs_german(version: str) -> bool:
    return tuple(map(int, version.split("."))) >= FIRST_GERMAN_VERSION


def render(version: str, english: Changelog, german: Changelog) -> str:
    """Return the text of the GitHub release. The app reads the German part from it as well."""

    parts = [bullets(english[version])]
    if version in german:
        parts.append(f"<details>\n<summary>Deutsch</summary>\n\n{bullets(german[version])}\n\n</details>")
    versions = list(english)
    older = versions[versions.index(version) + 1 :]
    if older:
        parts.append(f"[All code changes]({REPOSITORY}/compare/v{older[0]}...v{version})")
    return "\n\n".join(parts) + "\n"


def bullets(points: list[str]) -> str:
    return "\n".join(f"- {point}" for point in points)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("version", help="Version in MAJOR.MINOR.PATCH form")
    parser.add_argument("--check", action="store_true", help="Only check the entry")
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    try:
        english, german = (parse((root / name).read_text(encoding="utf-8")) for name in (ENGLISH, GERMAN))
        found = check(args.version, english, german)
    except ValueError as error:
        found = [str(error)]
    if found:
        for message in found:
            print(f"error: {message}", file=sys.stderr)
        return 1
    print(f"The changelog entry for {args.version} is fine." if args.check else render(args.version, english, german), end="\n" if args.check else "")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
