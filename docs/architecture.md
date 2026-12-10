# 架构设计

## 1. 目标与现状

本工程是**不含业务功能的应用框架**，从 [`hfcypm/android-reader`](https://github.com/hfcypm/android-reader) 剥离业务后保留的工程骨架，采用 Kotlin、XML Views、Material 3、MVVM / 单向状态流、Hilt、Room 和 Preferences DataStore。项目按领域契约、基础设施、设计系统和业务功能分模块；并不是 Compose 或多进程架构。

运行环境、依赖版本以 [`gradle/libs.versions.toml`](../gradle/libs.versions.toml)、[`build-logic`](../build-logic/) 和各模块配置为准；当前项目要求 JDK 17、Android SDK 35，minSdk 26。

## 2. 依赖与职责

```text
                        ┌─────────────────────┐
                        │ app: Application / │
                        │ MainActivity / 装配 │
                        └──────────┬──────────┘
                                   │
                        ┌──────────┴──────────┐
                        ▼                     ▼
                 feature:home          feature:mine
                        └──────────┬──────────┘
                                   ▼
                    core:ui / core:designsystem
                                   │
                                   ▼
                    core:domain → core:model / common
                                   ▲
                                   │ 实现契约
                              core:data
                         ┌─────────┼──────────┐
                         ▼         ▼          ▼
                    database   datastore    network
```

| 模块 | 责任 | 关键入口 |
| --- | --- | --- |
| `app` | Hilt Application、手机/平板导航壳、系统栏、安全区域、Activity 装配 | [`ReaderApplication`](../app/src/main/kotlin/com/hfcypm/reader/ReaderApplication.kt)、[`MainActivity`](../app/src/main/kotlin/com/hfcypm/reader/MainActivity.kt) |
| `feature:home` | 占位首页（Feature 模块模板） | `HomeFragment`、`HomeViewModel` |
| `feature:mine` | 占位「我的」，演示设置读写路径 | `MineFragment`、`MineViewModel` |
| `core:domain` | 仓库接口契约，纯 Kotlin | [`SettingsRepository.kt`](../core/domain/src/main/kotlin/com/hfcypm/reader/core/domain/repository/SettingsRepository.kt) |
| `core:model`、`core:common` | 导航/设置模型、结果类型、调度器限定符 | `ReaderModels.kt`、`AppResult.kt` |
| `core:data` | 仓库实现、Hilt 绑定 | `DefaultSettingsRepository`、`DataModule` |
| `core:database`、`core:datastore` | Room 骨架与偏好持久化 | `ReaderDatabase`、`ReaderPreferencesDataSource` |
| `core:network` | OkHttp 客户端与 HTTPS 请求边界 | `ReaderHttpClient` |
| `core:designsystem`、`core:ui` | 语义主题、皮肤、自定义导航控件、跨功能 UI 协议 | `ReaderAppearance`、`LiquidGlassTabBar`、`LanguageChangeHost`、`SkinChangeHost` |
| `core:testing` | Fake 仓库与测试规则 | `FakeSettingsRepository`、`MainDispatcherRule` |

约束：功能模块之间不直接依赖；功能模块不直接使用 `data/database/datastore/network` 实现，而通过 domain 契约获取数据。`core:common/model/domain/testing` 为纯 Kotlin 模块。构建约定见 [`build-logic/convention`](../build-logic/convention/)。

## 3. 运行时装配与导航

1. `ReaderApplication` 标注 `@HiltAndroidApp`，负责应用级启动装配。
2. `MainActivity` 注入 `SettingsRepository`，收集外观模式并映射到 `AppCompatDelegate`；设置布局、系统栏 insets、导航和返回键。
3. `MainTab` 定义稳定 route（当前为首页、我的）。壳按需创建 Fragment，通过 `show/hide` 保留已有实例，保存当前 Tab 到实例状态。手机使用液态玻璃底栏，`sw600dp` 使用侧边导航。新增页面时在 `MainTab` 增加条目并在 `createTabFragment` 装配即可。
4. 页面跳转与全局导航由 `app` 壳统一负责，Feature 之间互不感知。

### 跨页面外观与语言

- 外观明暗模式来自 DataStore（`AppSettings.themeMode`）；皮肤由 `ReaderAppearance` 使用应用私有 `SharedPreferences` 持久化；应用语言由 AppCompat 的 per-app locale 管理。三者是不同状态源。
- 主界面实现 `LanguageChangeHost` / `SkinChangeHost`。语言和皮肤切换可在主窗口内刷新导航与 Fragment 视图，并尝试利用截图叠层淡出过渡；保留 Fragment 实例和选中 Tab，并尝试恢复部分滚动位置（主要针对根 `NestedScrollView`，不保证所有列表位置）。窗口未测量或截图失败时可以无叠层刷新。

## 4. 数据与状态流

```text
用户操作 → View / Activity / Fragment
        → ViewModel（viewModelScope、StateFlow<UiState>）
        → UseCase 或 Repository 接口
        → Hilt 注入的 core:data 实现
        → Room / DataStore / 网络
        → Flow 发射新值 → ViewModel → STARTED 状态的 UI 收集并渲染
```

- `SettingsRepository` 由 `DataModule` 绑定默认实现；Room 和 dispatcher 由 Hilt 提供。业务仓库按同样方式扩展。
- Feature 的 ViewModel 使用 `stateIn(WhileSubscribed(5_000))`；页面通过 `repeatOnLifecycle(STARTED)` 或 `launchAndRepeatOnStarted` 收集。
- 大正文/大文件单独存文件、Room 只存元数据，是推荐的业务数据划分方式。

## 5. 质量、测试与构建

- `core:testing` 提供 `MainDispatcherRule` 与 Fake 仓库支撑 JVM 单测；Robolectric 覆盖导航壳、皮肤与语言切换冒烟测试；`app/src/androidTest` 有仪器测试骨架。
- CI 在 `main`、`arena/**` 推送和指向 `main` 的 PR 执行约定插件校验、`testDebugUnitTest`、Lint、Debug APK 与 AndroidTest APK **构建**，并上传报告和 APK。
- 本地依次运行 `./gradlew testDebugUnitTest`、`./gradlew :app:lintDebug`、`./gradlew :app:assembleDebug :app:assembleDebugAndroidTest`。需要 JDK 17 与 Android SDK 35。
- Debug/当前内部发行使用仓库内固定调试证书，正式分发需更换私有上传密钥。

## 6. 修改约束与风险

- 扩展数据来源时先修改 domain 契约和 Fake，再实现 data；避免让 Feature 直接访问 Room 或另一个 Feature。
- Room 当前为 version 1 骨架（`app_metadata` 键值表）；添加业务实体时补全 DAO 与 schema 导出，之后的字段变更须同步 migration 与升级测试，不要静默破坏用户数据。
- 状态流中的 UI 状态、Room 和文件系统更新时序不同；长任务取消、界面销毁、异常清理都应测试。
