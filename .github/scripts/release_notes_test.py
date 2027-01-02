#!/usr/bin/env python3
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from release_notes import ENGLISH, GERMAN, check, parse, render  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]


class ReleaseNotesTest(unittest.TestCase):
    def test_reads_points_per_version(self) -> None:
        text = "# Changelog\n\nIntro\n\n## 1.1.0\n\n- One\n- Two\n\n## 1.0.0\n\n- First\n"
        self.assertEqual({"1.1.0": ["One", "Two"], "1.0.0": ["First"]}, parse(text))

    def test_rejects_unclear_structure(self) -> None:
        for text in ("## v1.0.0\n", "## 1.0.0\n- A\n## 1.0.0\n", "## 1.0.0\n- A\n  wrapped\n"):
            with self.subTest(text=text), self.assertRaises(ValueError):
                parse(text)

    def test_requires_both_languages(self) -> None:
        self.assertEqual([], check("1.0.0", {"1.0.0": ["A"]}, {"1.0.0": ["B"]}))
        self.assertIn(GERMAN, check("1.0.0", {"1.0.0": ["A"]}, {})[0])
        self.assertIn(ENGLISH, check("1.0.0", {}, {"1.0.0": ["B"]})[0])
        self.assertIn("different number", check("1.0.0", {"1.0.0": ["A", "B"]}, {"1.0.0": ["C"]})[0])

    def test_old_versions_need_only_english(self) -> None:
        self.assertEqual([], check("0.12.0", {"0.12.0": ["A"]}, {}))

    def test_rejects_what_the_app_cannot_show_well(self) -> None:
        for point in ("x" * 161, "Fix by @someone", "See https://example.com", "**Bold**", "[Link](page.md)", "Fixes #12"):
            with self.subTest(point=point):
                self.assertEqual(1, len(check("0.1.0", {"0.1.0": [point]}, {})))
        self.assertEqual(1, len(check("0.1.0", {"0.1.0": ["A"] * 6}, {})))

    def test_renders_both_languages_and_a_link(self) -> None:
        notes = render("1.1.0", {"1.1.0": ["New"], "1.0.0": ["Old"]}, {"1.1.0": ["Neu"]})
        self.assertTrue(notes.startswith("- New\n\n<details>\n<summary>Deutsch</summary>\n\n- Neu\n\n</details>\n\n"))
        self.assertIn("/compare/v1.0.0...v1.1.0)", notes)

    def test_first_version_has_no_link(self) -> None:
        self.assertEqual("- First\n", render("1.0.0", {"1.0.0": ["First"]}, {}))

    def test_the_whole_changelog_is_valid(self) -> None:
        english, german = (parse((ROOT / name).read_text(encoding="utf-8")) for name in (ENGLISH, GERMAN))
        for version in english:
            self.assertEqual([], check(version, english, german))
        self.assertLessEqual(german.keys(), english.keys())


if __name__ == "__main__":
    unittest.main()
