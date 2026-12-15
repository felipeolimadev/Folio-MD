import unittest
from unittest.mock import patch
from select_jvm_tests import select, PACKAGE, SRC, TEST, GROUPS

class TestSelection(unittest.TestCase):
    def test_reader(self):
        self.assertEqual(set(select([SRC + "ReaderHighlights.kt"])),
                         {PACKAGE + "." + name for name in GROUPS["reader"]})

    def test_specific_test_and_docs(self):
        with patch("select_jvm_tests.Path.is_file", return_value=True):
            self.assertEqual(select([TEST + "ui/FolioActionBarTest.kt", "CHANGELOG.md"]),
                             [PACKAGE + ".ui.FolioActionBarTest"])

    def test_union(self):
        self.assertEqual(set(select([SRC + "ReaderSpeech.kt", SRC + "FolioPerformanceLab.kt"])),
                         {PACKAGE + "." + name for name in GROUPS["reader"] + GROUPS["performance"]})

    def test_conservative_fallback(self):
        for path in (SRC + "MainActivity.kt", SRC + "data/ArticleRepository.kt",
                     "gradle/nous-design-system.lock.json", "app/src/main/AndroidManifest.xml",
                     SRC + "Unknown.kt", ".github/workflows/fast-feedback.yml"):
            self.assertEqual(select([SRC + "ReaderHighlights.kt", path]), [])

    def test_removed_test_and_empty(self):
        with patch("select_jvm_tests.Path.is_file", return_value=False):
            self.assertEqual(select([TEST + "DeletedTest.kt"]), [])
        self.assertEqual(select([]), [])
        self.assertEqual(select(["docs/CORE-RELIABILITY.md"]), [])

if __name__ == "__main__":
    unittest.main()
