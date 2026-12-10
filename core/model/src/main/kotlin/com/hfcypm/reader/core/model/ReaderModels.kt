package com.hfcypm.reader.core.model

/**
 * Config-driven root navigation tabs. The stable [route] doubles as the Fragment tag so each
 * tab keeps its view-state and ViewModel while the shell switches with show/hide transactions.
 */
enum class MainTab(
    val index: Int,
    val pageKey: String,
    val route: String,
) {
    HOME(0, "home", "home"),
    BOOKSHELF(1, "bookshelf", "bookshelf"),
    WORDS(2, "words", "words"),
    MINE(3, "mine", "mine"),
    ;

    companion object {
        val TABS_CONFIG: List<MainTab> = entries
    }
}

/** Light/dark appearance, independent of skin and page backgrounds. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }
