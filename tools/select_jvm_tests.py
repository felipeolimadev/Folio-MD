"""Conservative JVM test selection. Empty filters mean the entire suite."""
import argparse
import subprocess
from pathlib import Path

PACKAGE = "com.felipeserver.nous_readitlater"
SRC = "app/src/main/java/" + PACKAGE.replace(".", "/") + "/"
TEST = "app/src/test/java/" + PACKAGE.replace(".", "/") + "/"
GROUPS = {
    "reader": ("ReaderToolsTest", "ReaderPositionTest", "ReaderSpeechTimelineTest",
               "ReaderSpeechMediaSessionTest", "ReaderDocumentIndexTest", "ReaderFootnotesTest",
               "ReaderInternalLinksTest", "ReaderNavigationContentTest", "FolioImageExportTest",
               "FolioImageViewerTest", "ui.ReaderNavigationAccessibilityTest",
               "ui.ReaderToolbarAccessibilityTest", "ui.FolioActionBarTest",
               "ui.FolioMarkdownSelectionTest", "ui.FolioReaderDestinationPreviewTest"),
    "performance": ("ui.FolioPerformanceLabTest", "ui.FolioPerformancePickerTest"),
    "cache": ("ReaderAstDiskCacheTest", "ReaderMarkdownCacheTest", "ReaderToolsTest"),
    "sync": ("data.SyncConflictPolicyTest", "sync.DriveUploadTest", "sync.DriveV2CodecTest",
             "sync.GoogleAuthDiagnosticsTest", "ReaderToolsTest"),
}
# Only explicitly understood, low-coupling sources qualify for automatic filtering.
# Shared themes, MainActivity, persistence, Gradle, manifests and unknown paths
# deliberately fall back to full validation.
SOURCE_GROUP = {
    "FolioTextContextMenu.kt": "reader",
    "FolioReaderActions.kt": "reader",
    "ReaderHighlights.kt": "reader",
    "ReaderSpeech.kt": "reader",
    "ReaderSpeechTimeline.kt": "reader",
    "ReaderSpeechPlaybackService.kt": "reader",
    "ReaderPosition.kt": "reader",
    "ReaderDocument.kt": "reader",
    "ReaderFootnotes.kt": "reader",
    "ReaderInternalLinks.kt": "reader",
    "ReaderNavigationContent.kt": "reader",
    "MarkdownArticle.kt": "reader",
    "FolioImageExport.kt": "reader",
    "FolioImageViewer.kt": "reader",
    "ui/components/ReaderNavigation.kt": "reader",
    "ui/components/ReaderToolbar.kt": "reader",
    "FolioPerformanceLab.kt": "performance",
    "FolioPerformancePicker.kt": "performance",
    "ReaderAstDiskCache.kt": "cache",
    "ReaderMarkdownCache.kt": "cache",
}

def select(paths):
    selected = set()
    for path in paths:
        if path.startswith(TEST) and path.endswith(".kt"):
            # A removed or renamed test must not silently become a zero-test run.
            if not Path(path).is_file():
                return []
            selected.add(path[len(TEST):-3].replace("/", "."))
        elif path.startswith(SRC) and path[len(SRC):] in SOURCE_GROUP:
            selected.update(GROUPS[SOURCE_GROUP[path[len(SRC):]]])
        elif path in ("AGENTS.md", "CHANGELOG.md") or path.startswith("docs/"):
            continue
        else:
            return []
    return sorted(PACKAGE + "." + name for name in selected)

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--scope", choices=("auto", "full", *GROUPS), default="full")
    parser.add_argument("--base", default="")
    args = parser.parse_args()
    if args.scope in GROUPS:
        filters = [PACKAGE + "." + name for name in GROUPS[args.scope]]
    elif args.scope == "auto" and args.base:
        # Missing/non-ancestor history, deletions, force pushes -> full suite.
        ancestor = subprocess.run(["git", "merge-base", "--is-ancestor", args.base, "HEAD"],
                                  capture_output=True)
        if ancestor.returncode != 0:
            filters = []
        else:
            result = subprocess.run(["git", "diff", "--name-only", "--no-renames", "-z", args.base, "HEAD"],
                                    capture_output=True, check=True)
            filters = select(result.stdout.decode().strip("\0").split("\0"))
    else:
        filters = []
    for name in filters:
        print(name)

if __name__ == "__main__":
    main()
