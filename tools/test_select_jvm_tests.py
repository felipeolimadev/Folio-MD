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

    def test_speech_sources_select_media_session_and_timeline_tests(self):
        expected = {PACKAGE + "." + name for name in GROUPS["reader"]}
        self.assertEqual(set(select([SRC + "ReaderSpeechTimeline.kt"])), expected)
        self.assertEqual(set(select([SRC + "ReaderSpeechPlaybackService.kt"])), expected)

    def test_reader_accessibility_components_select_focus_regressions(self):
        expected = {PACKAGE + "." + name for name in GROUPS["reader"]}
        self.assertEqual(set(select([SRC + "ui/components/ReaderNavigation.kt"])), expected)
        self.assertEqual(set(select([SRC + "ui/components/ReaderToolbar.kt"])), expected)

    def test_reader_markdown_sources_select_navigation_and_viewer_regressions(self):
        expected = {PACKAGE + "." + name for name in GROUPS["reader"]}
        for source in (
            "ReaderDocument.kt", "ReaderFootnotes.kt", "ReaderInternalLinks.kt",
            "ReaderNavigationContent.kt", "MarkdownArticle.kt", "FolioImageExport.kt",
            "FolioImageViewer.kt",
        ):
            with self.subTest(source=source):
                self.assertEqual(set(select([SRC + source])), expected)

    def test_accessibility_test_files_are_selected_exactly(self):
        with patch("select_jvm_tests.Path.is_file", return_value=True):
            selected = select([
                TEST + "ui/ReaderNavigationAccessibilityTest.kt",
                TEST + "ui/ReaderToolbarAccessibilityTest.kt",
            ])
        self.assertEqual(
            set(selected),
            {
                PACKAGE + ".ui.ReaderNavigationAccessibilityTest",
                PACKAGE + ".ui.ReaderToolbarAccessibilityTest",
            },
        )

    def test_speech_test_files_are_selected_exactly(self):
        with patch("select_jvm_tests.Path.is_file", return_value=True):
            selected = select([
                TEST + "ReaderSpeechTimelineTest.kt",
                TEST + "ReaderSpeechMediaSessionTest.kt",
            ])
        self.assertEqual(
            set(selected),
            {
                PACKAGE + ".ReaderSpeechTimelineTest",
                PACKAGE + ".ReaderSpeechMediaSessionTest",
            },
        )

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
