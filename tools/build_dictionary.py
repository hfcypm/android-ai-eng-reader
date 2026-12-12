# build_dictionary.py — 词典构建脚本（tools）
# 从 ECDICT 全量 CSV 过滤考纲词生成 word_dict.db（3-4 万词精简库）。
#!/usr/bin/env python3
"""Build the bundled offline dictionary from ECDICT.

Reads .ref/data/ECDICT/ecdict.csv (fetch with: git clone --depth 1 --filter=blob:none
--sparse https://github.com/skywind3000/ECDICT && git sparse-checkout set ecdict.csv)
and writes core/database/src/main/assets/dict/word_dict.db — a slim SQLite with the
most useful ~40k entries (exam-tagged or frequent words).

The generated DB is committed so every APK build is reproducible offline.
"""
import csv
import os
import sqlite3
import sys

SRC = os.path.join(os.path.dirname(__file__), "..", ".ref", "data", "ECDICT", "ecdict.csv")
OUT = os.path.join(os.path.dirname(__file__), "..", "core", "database", "src", "main", "assets", "dict", "word_dict.db")

EXAM_TAGS = {"zk", "gk", "ky", "cet4", "cet6", "toefl", "ielts", "gre"}
KEEP_FRQ_RANK = 30000  # frequency rank threshold (smaller = more frequent)


def keep(row) -> bool:
    tag = (row.get("tag") or "").lower()
    if any(t in EXAM_TAGS for t in tag.replace("/", " ").split()):
        return True
    collins = int(row.get("collins") or 0)
    if collins >= 2:
        return True
    frq = int(row.get("frq") or 0)
    bnc = int(row.get("bnc") or 0)
    if 1 <= frq <= KEEP_FRQ_RANK or 1 <= bnc <= KEEP_FRQ_RANK:
        return True
    return False


def clean(text: str, limit: int) -> str:
    if not text:
        return ""
    return text.replace("\\n", "\n").strip()[:limit]


def main() -> None:
    if not os.path.exists(SRC):
        print(f"ECDICT source not found: {SRC}", file=sys.stderr)
        sys.exit(1)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    tmp = OUT + ".tmp"
    if os.path.exists(tmp):
        os.remove(tmp)
    db = sqlite3.connect(tmp)
    db.execute(
        """CREATE TABLE word_dict(
            word TEXT PRIMARY KEY, phonetic TEXT, translation TEXT,
            definition TEXT, tags TEXT, collins INTEGER, frq INTEGER, exchange TEXT)"""
    )
    count = 0
    with open(SRC, newline="", encoding="utf-8") as fh:
        reader = csv.DictReader(fh)
        for row in reader:
            word = (row.get("word") or "").strip()
            if not word or " " in word:
                continue
            if not keep(row):
                continue
            frq = int(row.get("frq") or 0)
            bnc = int(row.get("bnc") or 0)
            best_frq = frq if frq else bnc
            db.execute(
                "INSERT OR REPLACE INTO word_dict VALUES (?,?,?,?,?,?,?,?)",
                (
                    word.lower(),
                    clean(row.get("phonetic"), 64),
                    clean(row.get("translation"), 400),
                    clean(row.get("definition"), 400),
                    clean(row.get("tag"), 64),
                    int(row.get("collins") or 0),
                    best_frq,
                    clean(row.get("exchange"), 160),
                ),
            )
            count += 1
    db.commit()
    db.execute("VACUUM")
    db.close()
    os.replace(tmp, OUT)
    size = os.path.getsize(OUT) / 1e6
    print(f"wrote {OUT}: {count} entries, {size:.1f} MB")


if __name__ == "__main__":
    main()
