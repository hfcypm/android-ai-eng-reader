# android-ai-eng-reader

一个**不包含业务功能**的应用框架工程，从 [`hfcypm/android-reader`](https://github.com/hfcypm/android-reader) 克隆并剥离全部业务功能（书架、导入、阅读器等）后保留其工程与架构框架。架构规范参照 [`hfcypm/android-play`](https://github.com/hfcypm/android-play)。在此框架上按约定新增业务模块即可开始产品开发。

## 技术栈

- Kotlin 2.1 · JDK 17 · Gradle 8.13 · AGP 8.9 · SDK 35（minSdk 26）
- XML Views + Material 3（不使用 Compose）
- Hilt + Kotlin Symbol Processing（KSP）
- 页面通过 XML 资源 ID 获取 View，保持与 AGP 生成代码解耦
- MVVM / 单向数据流：`StateFlow<UiState>` + `repeatOnLifecycle`
- Room（业务持久化骨架）+ Preferences DataStore（偏好）
- OkHttp（网络边界）

## 模块架构

```text
app                        # Application、MainActivity、导航壳、签名与全局装配
build-logic/convention     # 7 个约定插件，统一 SDK / JDK / ViewBinding / Hilt / Room
core/
  common                   # 纯 Kotlin：结果类型、调度器限定符
  model                    # 纯 Kotlin：MainTab、ThemeMode、AppSettings
  domain                   # 纯 Kotlin：Repository 契约（零 Android 依赖）
  testing                  # JVM 测试规则与 Fake 仓库
  datastore                # DataStore 偏好持久化
  database                 # Room 骨架（AppMetadata 键值表 + Hilt 装配，业务实体待添加）
  network                  # OkHttp 客户端与 HTTPS 请求边界
  data                     # Domain 仓库实现、Hilt 绑定
  designsystem             # 主题、明暗色、皮肤、语义色与导航控件
  ui                       # 跨 Feature 复用的 UI 基础能力
feature/
  home                     # 占位首页（示例 Feature 模块模板）
  mine                     # 占位「我的」（含外观模式读写演示）
```

### 依赖规则

1. **Feature 之间互不依赖**；页面跳转与全局导航由 `app` 壳统一负责。
2. **Feature 只能依赖 `core:domain` 抽象**，不直接依赖 data / database / network / datastore。
3. `core:common`、`core:model`、`core:domain`、`core:testing` 是纯 Kotlin JVM 模块。
4. 版本统一维护在 `gradle/libs.versions.toml`；各模块不能私自配置 Maven 仓库。

## 如何新增业务

1. **`core:model`**：定义业务领域模型。
2. **`core:domain`**：声明 Repository 契约与 UseCase（纯 Kotlin）。
3. **`core:testing`**：为每个契约提供 Fake 实现。
4. **`core:data`**：实现契约并用 `DataModule` 完成 Hilt 绑定；按需使用 database / datastore / network。
5. **`feature:*`**：新建 Feature 模块（套用 `reader.android.feature` 约定插件，参照 `feature/home` 模板），只消费 domain 契约。
6. **`app`**：在 `MainTab` 中登记新 Tab（或在现有 Tab 内跳转 Activity），在 `MainActivity.createTabFragment` 装配。

框架自带的 `feature/home`、`feature/mine` 是占位页，仅演示模块装配、`StateFlow<UiState>` 状态流和设置读写路径，可整体替换。

## 构建与验证

环境要求：JDK 17、Android SDK 35。SDK 路径通过 `ANDROID_HOME` 或本地 `local.properties` 提供。

```bash
# 校验 build-logic 自定义插件
./gradlew :build-logic:convention:validatePlugins

# JVM 单测 + Robolectric 页面冒烟测试
./gradlew testDebugUnitTest

# Android Lint
./gradlew :app:lintDebug

# Debug APK + 插桩测试 APK
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest

# 安装
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`。

## CI

`.github/workflows/ci.yml` 在 `main`、`arena/**` 推送及针对 `main` 的 PR 上运行：

- 自定义 Gradle 插件校验
- 全量 JVM 单测和 Robolectric 导航冒烟测试
- Android Lint
- Debug APK 与 AndroidTest APK 构建
- 上传 APK、测试报告和 Lint 报告

签名使用仓库内的 **内测专用固定 Debug 证书**，保证不同 Runner 构建的 APK 可互相覆盖安装。它不用于应用商店发布；正式上架前请替换为私有上传密钥，不要复用该证书。

## 框架能力一览

- **导航壳**：配置化 `MainTab`、懒加载 Fragment、`show/hide` 事务保留各页状态；手机使用 Liquid Glass 弹簧液滴底栏（实时背景折射、触摸拖动），`sw600dp` 使用侧边导航。
- **外观与语言**：明暗模式（DataStore）、皮肤（10 套主题色，`ReaderAppearance`）、per-app 语言切换（`LanguageChangeHost` / `SkinChangeHost`）三种状态源相互独立，切换时保留 Fragment 实例与选中 Tab。
- **状态流**：`ViewModel` 暴露 `StateFlow<UiState>`，页面用 `launchAndRepeatOnStarted` 收集。
- **测试**：`MainDispatcherRule` + Fake 仓库支撑 JVM 单测；Robolectric 覆盖导航壳、皮肤与语言切换。

更多设计细节见 [docs/architecture.md](docs/architecture.md)。

## 设计规范

界面遵循仓库根目录 [DESIGN.md](DESIGN.md) 的「Native」设计体系：暖白画布 + 顶部冷雾与光晕、磨砂玻璃面板（24/26/28dp）、单一琥珀色调、大数字排版、悬浮玻璃导航。统一 Token 定义在 `core/designsystem/.../tokens/DesignTokens.kt`（权威来源），`res/values/colors.xml`、`dimens.xml` 中的 `native_*` 为同名镜像；历史 `reader_*` 色名为别名，保持既有引用编译通过。

## 内置数据 · 版权与来源

预置书（`core/data/src/main/assets/presets/`，由 `tools/build_presets.py` 组装生成）：

| 文件 | 书名 | 作者 | 来源 |
| --- | --- | --- | --- |
| nahan.txt | 呐喊 | 鲁迅 | [ruguoaaa/gushi](https://github.com/ruguoaaa/gushi) |
| panghuang.txt | 彷徨 | 鲁迅 | 同上 |
| zhaohuaxishi.txt | 朝花夕拾 | 鲁迅 | 同上 |
| hulanhezhuan.txt | 呼兰河传 | 萧红 | [mcjkurz/qhchina-data](https://github.com/mcjkurz/qhchina-data) 中文小说100强语料 |
| chenlun.txt | 沉沦 | 郁达夫 | 同上 |

- 词典 `word_dict.db` 由 [skywind3000/ECDICT](https://github.com/skywind3000/ECDICT) 精简构建（37,008 词），构建脚本 `tools/build_dictionary.py`。
- 发现页搜索走 [Gutendex](https://gutendex.com)（Gutenberg 公开 API）；翻译/释义增强走 MyMemory 与 Free Dictionary API，均为可选外联。
- **版权红线**：预置与分发仅限公有领域作品（作者逝世超 50 年）。鲁迅（逝于 1936）、萧红（逝于 1942）、郁达夫（逝于 1945）均满足条件。在世作家（如余华）作品仍在版权保护期内，**不得预置、下载或提供下载渠道**；用户合法持有的书籍请通过本地导入（TXT/EPUB/PDF 等）阅读。
