#!/usr/bin/env python3
"""Collect Robolectric preview PNGs and create an HTML gallery."""
from __future__ import annotations

import argparse
import hashlib
import html
import shutil
from pathlib import Path


def build_gallery(search_roots: list[Path], output_dir: Path) -> int:
    output_dir.mkdir(parents=True, exist_ok=True)
    copied: dict[str, str] = {}
    for root in search_roots:
        if not root.is_dir():
            continue
        for source in sorted(root.glob("*.png")):
            if not source.is_file():
                continue
            digest = hashlib.sha256(source.read_bytes()).hexdigest()
            name = source.name
            if name in copied:
                if copied[name] == digest:
                    continue
                stem, suffix = Path(name).stem, Path(name).suffix
                index = 2
                while f"{stem}-{index}{suffix}" in copied or (output_dir / f"{stem}-{index}{suffix}").exists():
                    index += 1
                name = f"{stem}-{index}{suffix}"
            destination = output_dir / name
            if source.resolve() != destination.resolve():
                shutil.copy2(source, destination)
            copied[name] = digest

    images = sorted(output_dir.glob("*.png"), key=lambda item: item.name.casefold())
    cards = []
    for image in images:
        name = html.escape(image.name)
        caption = html.escape(image.stem.replace("-", " · "))
        cards.append(
            '<figure class="preview">'
            f'<a href="{name}" target="_blank" rel="noopener"><img src="{name}" alt="{name}" loading="lazy"></a>'
            f'<figcaption>{caption}</figcaption>'
            '</figure>'
        )
    content = "\n".join(cards) if cards else '<p class="empty">Nenhuma imagem de preview foi gerada nesta execução.</p>'
    page = f"""<!doctype html>
<html lang="pt-BR">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Material Expressive — Previews</title>
<style>
:root {{ color-scheme: light dark; font-family: Inter, system-ui, sans-serif; }}
body {{ margin: 0; padding: 32px; background: Canvas; color: CanvasText; }}
header {{ max-width: 1500px; margin: 0 auto 24px; }}
h1 {{ margin: 0 0 8px; font-size: clamp(24px, 4vw, 36px); }}
.meta {{ opacity: .7; font-size: 14px; }}
.gallery {{ max-width: 1500px; margin: auto; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 340px), 1fr)); gap: 20px; align-items: start; }}
.preview {{ margin: 0; overflow: hidden; border: 1px solid color-mix(in srgb, CanvasText 16%, transparent); border-radius: 18px; background: color-mix(in srgb, CanvasText 4%, Canvas); }}
.preview a {{ display: block; }}
.preview img {{ display: block; width: 100%; height: auto; }}
figcaption {{ padding: 12px 14px; font-size: 13px; font-weight: 600; }}
.empty {{ padding: 24px; border: 1px dashed currentColor; border-radius: 16px; opacity: .7; }}
@media (max-width: 600px) {{ body {{ padding: 16px; }} }}
</style>
</head>
<body>
<header><h1>Material Expressive</h1><div class="meta">Previews Robolectric · {len(images)} imagens · abra uma imagem para vê-la em tamanho original</div></header>
<main class="gallery">{content}</main>
</body>
</html>
"""
    (output_dir / "index.html").write_text(page, encoding="utf-8")
    return len(images)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--search-root", action="append", default=[], help="Directory to scan for preview PNGs; may be repeated")
    parser.add_argument("--output-dir", default="app/build/outputs/roborazzi/previews", help="Directory containing the gallery and copied images")
    args = parser.parse_args()
    count = build_gallery([Path(value) for value in args.search_root], Path(args.output_dir))
    print(f"Preview gallery generated: {args.output_dir}/index.html ({count} PNGs)")


if __name__ == "__main__":
    main()
