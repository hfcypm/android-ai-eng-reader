# AI Eng Reader · 产品与技术规划

纯客户端 + 开源数据的英语分级阅读学习 App：零服务器、零运营成本、全离线可用。
本文档把产品需求映射到本仓库的模块与数据模型，作为编码依据。

## 1. 需求 → 模块映射

| 需求 | 实现 | 模块 |
| --- | --- | --- |
| 名著获取：在线搜索下载 | Gutendex API（`https://gutendex.com/books?search=`），下载 EPUB/TXT 落盘 | `core:network` `GutendexClient` + `core:data` `DefaultCatalogRepository` |
| 名著获取：预置读物 | APK 内置 3 本不同难度公版书（伊索寓言 / 爱丽丝 / 欧·亨利） | `core:data/assets/presets/` |
| 名著获取：本地导入 | SAF 导入 `.txt/.epub/...`，多编码、分章 | `core:reader` `LocalBookParser` |
| 客户端动态分级 | Flesch-Kincaid 可读性 + 音节启发式，导入时本地计算难度 | `core:reader` `ReadabilityAnalyzer` |
| 全功能排版 | 字号、行距、纸张/护眼/夜间、仿真/覆盖/滑动/滚动翻页 | `feature:reader`（PageTurnView / PageCurlRenderer） |
| 点词即查 | 点击单词 → 半屏卡片：音标、考纲标签、中文释义、TTS 发音 | `feature:reader` `WordLookupSheet` + `core:database` 词典库 |
| 生词透视 / 分级高亮 | 按用户词汇等级（中考/高考/四级/六级/雅思/托福/GRE）虚线高亮超纲词 | `feature:reader` 高亮 Span + `WordTokenizer` |
| 整句长难句朗读 | 系统 TTS 朗读整句，语速 0.75x ~ 1.5x | `feature:reader`（Android TextToSpeech） |
| 生词本 + 语境例句 | 查词自动/手动入库，截取当前句子作例句 | `core:database` `UserWordEntity` |
| 简易复习（Anki SM-2） | 卡片翻转复习，SM-2 间隔重复 | `core:domain` `SpacedRepetition` + `feature:words` |
| 整句翻译（辅助） | MyMemory 免费接口 | `core:network` `TranslateClient` |

## 2. 数据源（全部开源 / 免费）

| 数据 | 来源 | 集成方式 |
| --- | --- | --- |
| 英汉词典 | [ECDICT](https://github.com/skywind3000/ECDICT)（77 万词 CSV） | `tools/build_dictionary.py` 筛选核心 4 万词生成 ~15MB SQLite，随 APK 内置（`core:database/assets/dict/`） |
| 公版书籍 | [Standard Ebooks](https://github.com/standardebooks)（校对级公版书） | 构建期抽取纯文本，预置进 `core:data/assets/presets/` |
| 找书 | Gutendex API（Project Gutenberg 索引） | 运行时 HTTPS，免 Key |
| 发音 | 系统 TTS + Free Dictionary API 真人录音（联网时） | 运行时，离线回退 TTS |
| 翻译 | MyMemory API | 运行时，免 Key |

## 3. 本地数据模型（Room + 文件 + 预置 SQLite）

```
Room（用户数据，core:database）
├── book            书架书籍：元数据、进度、难度分值/等级、来源
├── user_word       生词本：单词、原句、书名、SM-2 状态（reps/ef/interval/dueAt）
└── app_metadata    通用键值（框架骨架）

预置 SQLite（只读词典，assets → 首次启动复制到 files）
└── word_dict       word, phonetic, translation, definition, tags, collins, exchange

文件（core:reader BookContentStore）
└── book_content/<id>.json   规范化章节（正文与 Room 元数据分离）
└── books/<id>.<ext>         导入/下载的原始文件
```

## 4. 状态流（MVVM / UDF）

```
View → ViewModel(StateFlow<UiState>) → UseCase → Repository 契约
     → core:data 实现 → Room / DataStore / 文件 / 预置词典 / 网络
     → Flow 回流 → repeatOnLifecycle(STARTED) 渲染
```

## 5. 里程碑（一次交付）

1. **阅读 + 点词**：TXT/EPUB 导入与预置书、排版与翻页、点词查词（音标/考纲/释义/TTS）
2. **生词沉淀 + TTS**：生词本（自动例句）、SM-2 卡片复习、整句朗读与语速
3. **找书 + 书架 + 分级**：Gutendex 搜索下载、书架进度、Flesch-Kincaid 动态分级与超纲词高亮

## 6. 关键算法

- **Flesch Reading Ease**：`206.835 − 1.015×(words/sentences) − 84.6×(syllables/words)`，映射到
  入门 / 中级（四六级） / 中高级（雅思托福） / 高级（原著）四档；音节用元音组启发式统计。
- **超纲词判定**：ECDICT `tag` 字段（zk/gk/cet4/cet6/toefl/ielts/gre）映射到词汇等级；
  无标签词按词频（`frq`/`bnc`）回退判定。高于用户等级 → 虚线高亮。
- **SM-2**：`ef' = ef + (0.1 − (5−q)(0.08 + (5−q)×0.02))`，`interval = 1/6/round(interval×ef)`，
  `q<3` 重置进度；复习按钮映射 Again=1 / Hard=3 / Good=4 / Easy=5。
