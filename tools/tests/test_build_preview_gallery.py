import tempfile
import unittest
from pathlib import Path

from tools.build_preview_gallery import build_gallery


class BuildPreviewGalleryTest(unittest.TestCase):
    def test_copies_previews_and_creates_relative_html_gallery(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            source = root / "source"
            output = root / "output"
            source.mkdir()
            (source / "notes-light.png").write_bytes(b"png-one")
            (source / "reader-dark.png").write_bytes(b"png-two")

            count = build_gallery([source], output)

            self.assertEqual(2, count)
            self.assertTrue((output / "notes-light.png").is_file())
            page = (output / "index.html").read_text(encoding="utf-8")
            self.assertIn('src="notes-light.png"', page)
            self.assertIn('href="reader-dark.png"', page)
            self.assertIn("2 imagens", page)

    def test_empty_run_still_creates_a_readable_gallery(self):
        with tempfile.TemporaryDirectory() as temp:
            output = Path(temp) / "output"
            count = build_gallery([Path(temp) / "missing"], output)
            self.assertEqual(0, count)
            self.assertIn("Nenhuma imagem", (output / "index.html").read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
