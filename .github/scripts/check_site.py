#!/usr/bin/env python3
"""Find broken internal links, anchors and images in the built website."""

from __future__ import annotations

import sys
from html.parser import HTMLParser
from pathlib import Path
from urllib.parse import unquote, urlsplit


class Page(HTMLParser):
    def __init__(self, html: str) -> None:
        super().__init__()
        self.ids: set[str] = set()
        self.links: list[str] = []
        self.feed(html)

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        for name, value in attrs:
            if not value:
                continue
            if name == "id":
                self.ids.add(value)
            elif name in {"href", "src", "srcset"}:
                self.links.append(value)


def broken_links(site: Path) -> list[str]:
    """Return one message for every internal link that leads nowhere."""

    # The 404 page is served for any address, so its links are absolute.
    files = [file for file in sorted(site.rglob("*.html")) if file.name != "404.html"]
    pages = {file.resolve(): Page(file.read_text(encoding="utf-8")) for file in files}
    problems = []
    for file, page in pages.items():
        for link in page.links:
            url = urlsplit(link)
            if url.scheme or url.netloc:
                continue
            target = (file.parent / unquote(url.path)).resolve() if url.path else file
            if target.is_dir():
                target /= "index.html"
            anchor = unquote(url.fragment)
            missing = not target.is_file()
            if not missing and anchor and target in pages:
                missing = anchor not in pages[target].ids
            if missing:
                problems.append(f"{file.relative_to(site.resolve())}: {link}")
    return problems


def main() -> int:
    site = Path(sys.argv[1])
    if not (site / "index.html").is_file():
        print(f"No website found in {site}", file=sys.stderr)
        return 1
    problems = broken_links(site)
    print("\n".join(problems) or "All internal links work.")
    return 1 if problems else 0


if __name__ == "__main__":
    raise SystemExit(main())
