#!/usr/bin/env python3

import importlib.util
import tempfile
import unittest
from pathlib import Path


MODULE_PATH = Path(__file__).with_name("check_site.py")
SPEC = importlib.util.spec_from_file_location("check_site", MODULE_PATH)
assert SPEC is not None and SPEC.loader is not None
CHECK_SITE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CHECK_SITE)


class CheckSiteTest(unittest.TestCase):
    def check(self, body: str) -> list[str]:
        with tempfile.TemporaryDirectory() as directory:
            site = Path(directory)
            (site / "guide").mkdir()
            (site / "guide/index.html").write_text('<h2 id="setup">Setup</h2>')
            (site / "icon.png").touch()
            (site / "index.html").write_text(body)
            return CHECK_SITE.broken_links(site)

    def test_working_links(self) -> None:
        self.assertEqual(
            self.check(
                '<a id="top" href="#top"></a><a href="guide/#setup"></a>'
                '<img src="icon.png"><a href="https://example.com/x"></a>'
            ),
            [],
        )

    def test_missing_page_image_and_anchor(self) -> None:
        for link in ("gone/", "gone.png", "guide/#gone", "#gone"):
            with self.subTest(link=link):
                self.assertEqual(
                    self.check(f'<a href="{link}"></a>'), [f"index.html: {link}"]
                )


if __name__ == "__main__":
    unittest.main()
