#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
build_presets.py — 中文预置书构建脚本

把公版（PD）中文经典组装为 App 预置书（assets/presets/）：
  nahan.txt          呐喊 · 鲁迅（自序 + 14 篇小说）
  panghuang.txt      彷徨 · 鲁迅（11 篇小说）
  zhaohuaxishi.txt   朝花夕拾 · 鲁迅（小引 + 10 篇散文 + 后记）
  hulanhezhuan.txt   呼兰河传 · 萧红（茅盾序 + 第一章~第七章 + 尾声）
  chenlun.txt        沉沦 · 郁达夫（8 节）

数据源（均托管于 GitHub，经 codeload/api.github.com 获取）：
  1. ruguoaaa/gushi —— 鲁迅文集（docs/鲁迅文集/），大陆规范标点、段落重排；
  2. mcjkurz/qhchina-data —— corpora/中文小说100强（好读书柜校对本），
     繁体版转简体残留少量台版标点，本脚本做「」引号与常用"X着"字形归一。

  取源命令（快照）：
    curl -sL https://codeload.github.com/ruguoaaa/gushi/tar.gz/HEAD | tar -xz
    gh api repos/mcjkurz/qhchina-data/contents/corpora/中文小说100强/<文件> --jq .content | base64 -d

版权说明：
  鲁迅（逝于 1936）、萧红（逝于 1942）、郁达夫（逝于 1945）作品在中国
  及伯尔尼公约（保护期为作者逝世后 50 年）框架下均已进入公有领域，可随
  APK 预置分发。在世作家（如余华）作品仍在版权保护期内，严禁预置、下载
  或提供下载渠道；用户合法持有的书籍请走本地导入（TXT/EPUB 等）。

用法：
  python3 tools/build_presets.py            # 生成 assets/presets/（覆盖旧英文预置书）
"""
import json
import os
import re
import shutil
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GUSHI = os.path.join(ROOT, ".ref", "data", "gushi", "docs", "鲁迅文集")
CORPUS = os.path.join(ROOT, ".ref", "data", "corpus")
OUT = os.path.join(ROOT, "core", "data", "src", "main", "assets", "presets")

# 各书篇目顺序（按人民文学版《鲁迅全集》第一卷目录）
NAHAN_ORDER = [
    ("《呐喊》自序.md", "自序"),
    ("狂人日记.md", "狂人日记"),
    ("孔乙己.md", "孔乙己"),
    ("药.md", "药"),
    ("明天.md", "明天"),
    ("一件小事.md", "一件小事"),
    ("头发的故事.md", "头发的故事"),
    ("风波.md", "风波"),
    ("故乡.md", "故乡"),
    ("阿Q正传.md", "阿Q正传"),
    ("端午节.md", "端午节"),
    ("白光.md", "白光"),
    ("兔和猫.md", "兔和猫"),
    ("鸭的喜剧.md", "鸭的喜剧"),
    ("社戏.md", "社戏"),
]
PANGHUANG_ORDER = [
    ("祝福.md", "祝福"),
    ("在酒楼上.md", "在酒楼上"),
    ("幸福的家庭.md", "幸福的家庭"),
    ("肥皂.md", "肥皂"),
    ("长明灯.md", "长明灯"),
    ("示众.md", "示众"),
    ("高老夫子.md", "高老夫子"),
    ("孤独者.md", "孤独者"),
    ("伤逝.md", "伤逝"),
    ("弟兄.md", "弟兄"),
    ("离婚.md", "离婚"),
]
ZHAOHUA_ORDER = [
    ("小引.md", "小引"),
    ("狗·猫·鼠.md", "狗·猫·鼠"),
    ("阿长与山海经.md", "阿长与山海经"),
    ("二十四孝图.md", "二十四孝图"),
    ("五猖会.md", "五猖会"),
    ("无常.md", "无常"),
    ("从百草园到三味书屋.md", "从百草园到三味书屋"),
    ("父亲的病.md", "父亲的病"),
    ("琐记.md", "琐记"),
    ("藤野先生.md", "藤野先生"),
    ("范爱农.md", "范爱农"),
    ("后记.md", "后记"),
]

# 台版残留"X著"→"X着"归一（仅收安全动词搭配，"著名/著作"等不受影响）
ZHU_BIGRAMS = [
    "带著", "穿著", "接著", "跟著", "沿著", "順著", "顺着", "朝著", "向着",
    "對著", "对着", "望著", "看著", "听著", "聽著", "想著", "說著", "说著",
    "笑著", "哭著", "拿著", "放著", "站著", "坐著", "躺著", "走著", "跑著",
    "來著", "来著", "用著", "住著", "記著", "记著", "愛著", "爱著", "吃著",
    "喝著", "讀著", "读著", "寫著", "写著", "唱著", "抱著", "握著", "提著",
    "掛著", "挂着", "貼著", "贴著", "靠著", "覺著", "觉著", "為著", "为著",
    "挨著", "碰著", "遇著", "趕著", "赶著", "尋著", "寻著", "開著", "开着",
    "關著", "关著", "鎖著", "锁著", "點著", "点著", "燒著", "烧著", "圍著",
    "围着", "藏著", "躲著", "压著", "壓著", "晾著", "剩著", "留著", "存著",
]
# 台版字形/用词归一（仅高频且无歧义的）
TW_WORD_FIX = [
    ("「", "“"), ("」", "”"), ("『", "‘"), ("』", "’"),
    ("什麼", "什么"), ("為什麼", "为什么"), ("幹麼", "干嘛"), ("那麼", "那么"),
    ("這麼", "这么"), ("怎麼", "怎么"), ("嗎", "吗"), ("麼", "么"), ("裡", "里"),
]


def tw_fix(text: str) -> str:
    """台版标点/字形归一为大陆规范，返回（新文本, 变更计数）。"""
    changed = 0
    for old, new in TW_WORD_FIX:
        n = text.count(old)
        if n:
            text = text.replace(old, new)
            changed += n
    for bigram in ZHU_BIGRAMS:
        n = text.count(bigram)
        if n:
            text = text.replace(bigram, bigram[0] + "着")
            changed += n
    return text, changed


# ---------------------------------------------------------------- 鲁迅文集清理

def clean_md(path: str) -> str:
    """单篇 Markdown → 纯正文：
    去 YAML 头、去标题行、去脚注引用/定义、去网站赏析块（第二个 ## 起截断）、
    节号标题（### 一）转普通行、阿Q正传内部章题包〔〕避免误判为章节。"""
    text = open(path, encoding="utf-8").read()
    # 1. YAML 前置元数据
    if text.startswith("---"):
        end = text.find("\n---", 3)
        if end != -1:
            text = text[end + 4:]
    # 2. 截掉附录/赏析（本文件内第二个 ## 标题起）
    h2 = list(re.finditer(r"^## .*$", text, re.M))
    if len(h2) >= 2:
        text = text[: h2[1].start()]
    # 3. 去标题行（首个 ## 标题）
    text = re.sub(r"^## .*\n", "", text, count=1, flags=re.M)
    # 4. 节号标题转普通行；内部章题包〔〕防误判章节
    def h3_sub(m):
        inner = m.group(1).strip()
        if re.match(r"^第[零一二三四五六七八九十0-9]{1,4}章", inner):
            return "〔" + inner.replace("\u3000", " ") + "〕"
        return inner

    text = re.sub(r"^### (.*)$", h3_sub, text, flags=re.M)
    # 5. 脚注引用与定义、残留注号
    text = re.sub(r"\[\^[^\]]*\]", "", text)
    text = re.sub(r"^\[\^[^\]]*\]:.*\n?", "", text, flags=re.M)
    text = re.sub(r"〔注[零一二三四五六七八九十百千0-9]+〕", "", text)
    text = re.sub(r"[①②③④⑤⑥⑦⑧⑨⑩⑪⑫⑬⑭⑮⑯⑰⑱⑲⑳]", "", text)
    # 6. 切掉篇末【注释】块（网站整理的题注/注释，非原书正文）
    text = text.split("【注释】")[0]
    # 7. 压掉连续空行
    text = re.sub(r"\n{3,}", "\n\n", text).strip()
    return text


# 保留原名的非篇目标题（切章正则直接支持）
PLAIN_HEADINGS = {"自序", "小引", "后记"}
CN_NUMS = ["一", "二", "三", "四", "五", "六", "七", "八", "九", "十",
           "十一", "十二", "十三", "十四", "十五"]


def assemble_luxun(subdir: str, order) -> list:
    """按篇目顺序拼装鲁迅文集 → [(标题, 正文)]。
    篇目统一加"第X篇"前缀保证切章命中；自序/小引/后记保留原名。"""
    chapters = []
    base = os.path.join(GUSHI, subdir)
    number = 0
    for fname, title in order:
        path = os.path.join(base, fname)
        if not os.path.exists(path):
            raise SystemExit(f"缺少篇目文件: {path}")
        body = clean_md(path)
        if len(body) < 300:
            raise SystemExit(f"清理后正文过短，疑似解析失败: {path} ({len(body)} 字)")
        if title in PLAIN_HEADINGS:
            heading = title
        else:
            number += 1
            heading = f"第{CN_NUMS[number - 1]}篇 {title}"
        chapters.append((heading, body))
    return chapters


# --------------------------------------------------------------- 语料（台版）清理

def dedupe_heading_lines(lines):
    """好读书柜语料的标题行会连写两遍，去重。"""
    out = []
    for line in lines:
        if out and line.strip() == out[-1].strip() and re.match(
                r"^\s*(第[零一二三四五六七八九十百千0-9]{1,4}[章节篇]|尾声|序|小引|后记|自序)\s*$",
                line.strip()):
            continue
        out.append(line)
    return out


def clean_hulanhe() -> list:
    """呼兰河传：去目录/书讯/校书记略，保留茅盾序 + 第一章~第七章 + 尾声。"""
    text = open(os.path.join(CORPUS, "hulanhe.txt"), encoding="utf-8").read()
    text = text.lstrip("\ufeff")
    lines = text.split("\n")

    # 定位第一章（正文真正开始处）
    first = next(i for i, l in enumerate(lines) if l.strip() == "第一章")
    head = "\n".join(lines[:first])

    chapters = []
    # 茅盾序若存在则保留为序章
    mao_start = head.find("今年四月")
    if mao_start != -1:
        preface = head[mao_start:].strip()
        preface = re.sub(r"^《[^》]+》[^ \n]*\n?", "", preface, flags=re.M)
        if len(preface) > 400:
            chapters.append(("序章 茅盾序", preface))

    body_lines = dedupe_heading_lines(lines[first:])
    # 切章：第一章 … 第七章、尾声
    heads = []
    for i, l in enumerate(body_lines):
        s = l.strip()
        if re.fullmatch(r"第[一二三四五六七]章", s) or s == "尾声":
            heads.append((i, s))
    if len(heads) != 8:
        raise SystemExit(f"呼兰河传章节识别失败: 预期 8 个标题，实际 {len(heads)}")
    for idx, (i, title) in enumerate(heads):
        end = heads[idx + 1][0] if idx + 1 < len(heads) else len(body_lines)
        body = "\n".join(body_lines[i + 1:end]).strip()
        chapters.append((title, body))
    return chapters


def clean_chenlun() -> list:
    """沉沦：去目录/书讯，正文八节的裸数字标题（一~八）改写为 第X章。"""
    text = open(os.path.join(CORPUS, "chenlun.txt"), encoding="utf-8").read()
    text = text.lstrip("\ufeff")
    lines = text.split("\n")

    numerals = ["一", "二", "三", "四", "五", "六", "七", "八"]
    # 依次定位八个裸节号（整行只有该数字）
    marks = []
    expect = 0
    for i, l in enumerate(lines):
        if expect < 8 and l.strip() == numerals[expect]:
            marks.append(i)
            expect += 1
    if expect != 8:
        raise SystemExit(f"沉沦节号识别失败: 预期 8 节，实际 {expect}")

    chapters = []
    for idx, i in enumerate(marks):
        start = 0 if idx == 0 else i  # 第一节前面可能还有书讯，下面统一去
        end = marks[idx + 1] if idx + 1 < len(marks) else len(lines)
        if idx == 0:
            # 第一节：丢掉标题行之前的目录/书讯
            body = "\n".join(lines[i + 1:end]).strip()
        else:
            body = "\n".join(lines[i + 1:end]).strip()
        chapters.append((f"第{numerals[idx]}章", body))
    # 兜底：若第一节前残留书讯拼进正文头部则清理
    t, body = chapters[0]
    body = re.sub(r"^《沉沦》[^\n]*\n?", "", body)
    chapters[0] = (t, body.strip())
    return chapters


# ------------------------------------------------------------------- 统一输出

def format_book(chapters) -> str:
    """[(标题, 正文)] → 标准化书籍文本：
    标题行独立成行；正文段落首行缩进两格、空行分段。"""
    parts = []
    for title, body in chapters:
        paras = [p.strip() for p in re.split(r"\n\s*\n", body) if p.strip()]
        # 语料正文每行即一段；md 正文已是空行分段
        if len(paras) == 1 and "\n" in body:
            paras = [p.strip() for p in body.split("\n") if p.strip()]
        rendered = "\n\n".join("\u3000\u3000" + p.replace("\n", "") for p in paras)
        parts.append(title + "\n\n" + rendered)
    return "\n\n".join(parts).strip() + "\n"


def write_book(stem: str, chapters) -> None:
    text = format_book(chapters)
    total = sum(len(b) for _, b in chapters)
    print(f"  {stem}: {len(chapters)} 章, 正文 {total} 字")
    if total < 15_000:
        raise SystemExit(f"{stem} 正文过短({total}字)，疑似组装失败")
    with open(os.path.join(OUT, stem + ".txt"), "w", encoding="utf-8") as f:
        f.write(text)


def main() -> None:
    if not os.path.isdir(GUSHI):
        raise SystemExit(f"缺少源目录 {GUSHI}（请先按文件头注释拉取 ruguoaaa/gushi 快照）")
    if not os.path.isdir(CORPUS):
        raise SystemExit(f"缺少源目录 {CORPUS}（请先按文件头注释拉取 qhchina-data 语料）")

    os.makedirs(OUT, exist_ok=True)
    # 清掉旧预置（英文公版书 → 中文公版书）
    for fn in os.listdir(OUT):
        os.remove(os.path.join(OUT, fn))

    print("组装中文预置书：")
    write_book("nahan", assemble_luxun("小说集/呐喊", NAHAN_ORDER))
    write_book("panghuang", assemble_luxun("小说集/彷徨", PANGHUANG_ORDER))
    write_book("zhaohuaxishi", assemble_luxun("散文诗及散文集/朝花夕拾", ZHAOHUA_ORDER))
    write_book("hulanhezhuan", clean_hulanhe())
    write_book("chenlun", clean_chenlun())

    # 台版字形归一（呼兰河传/沉沦）
    for stem in ("hulanhezhuan", "chenlun"):
        path = os.path.join(OUT, stem + ".txt")
        text, n = tw_fix(open(path, encoding="utf-8").read())
        open(path, "w", encoding="utf-8").write(text)
        print(f"  {stem}: 台版字形归一 {n} 处")

    manifest = [
        {"file": "nahan.txt", "title": "呐喊", "author": "鲁迅"},
        {"file": "panghuang.txt", "title": "彷徨", "author": "鲁迅"},
        {"file": "zhaohuaxishi.txt", "title": "朝花夕拾", "author": "鲁迅"},
        {"file": "hulanhezhuan.txt", "title": "呼兰河传", "author": "萧红"},
        {"file": "chenlun.txt", "title": "沉沦", "author": "郁达夫"},
    ]
    with open(os.path.join(OUT, "manifest.json"), "w", encoding="utf-8") as f:
        json.dump(manifest, f, ensure_ascii=False, indent=2)
    print(f"manifest.json: {len(manifest)} 本 → {OUT}")


if __name__ == "__main__":
    main()
