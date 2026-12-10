package com.hfcypm.reader.core.model

/**
 * Config-driven root navigation tabs. The stable [route] doubles as the Fragment tag so each
 * tab keeps its view-state and ViewModel while the shell switches with show/hide transactions.
 *
 * Add business pages by adding entries here and wiring them in the app shell.
 */
enum class MainTab(
    val index: Int,
    val pageKey: String,
    val route: String,
) {
    HOME(0, "home", "home"),
    MINE(1, "mine", "mine"),
    ;

    companion object {
        val TABS_CONFIG: List<MainTab> = entries
    }
}

/** Light/dark appearance, independent of skin and page backgrounds. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Framework-level settings. Business settings extend this model or add their own. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)
