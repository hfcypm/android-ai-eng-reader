# build_presets.py — 预置书构建脚本（tools）
# 下载公版书、清理文本、生成 presets/manifest.json。
#!/usr/bin/env python3
"""Extract bundled preset readers from Standard Ebooks sources.

Reads cloned Standard Ebooks repos under .ref/data/ and writes plain-text books
to core/data/src/main/assets/presets/ plus manifest.json. The texts are public
domain (Standard Ebooks releases are CC0-equivalent for the underlying works).
"""
import json
import os
import re
import sys
from html.parser import HTMLParser

ROOT = os.path.join(os.path.dirname(__file__), "..")
DATA = os.path.join(ROOT, ".ref", "data")
OUT = os.path.join(ROOT, "core", "data", "src", "main", "assets", "presets")

BOOKS = [
    {
        "repo": "aesop_fables_v-s-vernon-jones",
        "file": "aesops-fables.txt",
        "title": "Aesop's Fables",
        "author": "Aesop",
        "max_chapters": 20,
    },
    {
        "repo": "lewis-carroll_alices-adventures-in-wonderland",
        "file": "alices-adventures.txt",
        "title": "Alice's Adventures in Wonderland",
        "author": "Lewis Carroll",
        "max_chapters": 12,
    },
    {
        "repo": "o-henry_short-fiction",
        "file": "o-henry-stories.txt",
        "title": "Selected Stories",
        "author": "O. Henry",
        "max_chapters": 8,
    },
]


class TextExtractor(HTMLParser):
    BLOCKS = {"p", "h1", "h2", "h3", "h4", "blockquote", "li", "br", "section", "article"}

    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.parts = []
        self.skip = 0

    def handle_starttag(self, tag, attrs):
        if tag in ("script", "style", "head", "nav", "header", "footer", "figure", "img", "image"):
            self.skip += 1
        elif tag in self.BLOCKS:
            self.parts.append("\n")

    def handle_endtag(self, tag):
        if tag in ("script", "style", "head", "nav", "header", "footer", "figure", "img", "image"):
            self.skip = max(0, self.skip - 1)
        elif tag in self.BLOCKS:
            self.parts.append("\n")

    def handle_data(self, data):
        if not self.skip:
            self.parts.append(data)

    def text(self):
        raw = "".join(self.parts)
        raw = re.sub(r"[ \t]+", " ", raw)
        raw = re.sub(r"\n{3,}", "\n\n", raw)
        return raw.strip()


def extract_file(path):
    parser = TextExtractor()
    with open(path, encoding="utf-8") as fh:
        parser.feed(fh.read())
    return parser.text()


def main():
    os.makedirs(OUT, exist_ok=True)
    manifest = []
    for book in BOOKS:
        repo_dir = os.path.join(DATA, book["repo"])
        text_dir = os.path.join(repo_dir, "src", "epub", "text")
        if not os.path.isdir(text_dir):
            print(f"missing {text_dir}", file=sys.stderr)
            continue
        chapters = []
        for name in sorted(os.listdir(text_dir)):
            if not name.endswith(".xhtml") or name in ("titlepage.xhtml", "colophon.xhtml", "imprint.xhtml", "uncopyright.xhtml", "halftitlepage.xhtml", "endnotes.xhtml", "footnotes.xhtml"):
                continue
            text = extract_file(os.path.join(text_dir, name))
            if len(text) < 200:
                continue
            chapters.append(text)
            if len(chapters) >= book["max_chapters"]:
                break
        if not chapters:
            print(f"no chapters for {book['repo']}", file=sys.stderr)
            continue
        body = "\n\n".join(f"Chapter {i + 1}\n\n{ch}" for i, ch in enumerate(chapters))
        header = f"{book['title']}\n{book['author']}\n\n"
        out_path = os.path.join(OUT, book["file"])
        with open(out_path, "w", encoding="utf-8") as fh:
            fh.write(header + body)
        size = os.path.getsize(out_path) / 1024
        manifest.append({"file": book["file"], "title": book["title"], "author": book["author"]})
        print(f"wrote {out_path}: {len(chapters)} chapters, {size:.0f} KB")
    with open(os.path.join(OUT, "manifest.json"), "w", encoding="utf-8") as fh:
        json.dump(manifest, fh, ensure_ascii=False, indent=2)
    print(f"manifest: {len(manifest)} books")


if __name__ == "__main__":
    main()
