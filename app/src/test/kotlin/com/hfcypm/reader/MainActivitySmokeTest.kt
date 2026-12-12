/**
 * MainActivitySmokeTest.kt — 主壳冒烟测试（app 单测）
 *
 * Tab 切换、语言/皮肤原地切换不丢状态、三个列表 LayoutManager 回归断言。
 */
package com.hfcypm.reader

import android.os.Looper
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.test.core.app.ActivityScenario
import com.hfcypm.reader.core.designsystem.R as DesignR
import com.hfcypm.reader.core.designsystem.theme.ReaderAppearance
import com.hfcypm.reader.core.designsystem.theme.ReaderSkin
import com.hfcypm.reader.core.designsystem.theme.ReaderTheme
import com.hfcypm.reader.core.designsystem.view.LiquidGlassBackdropHost
import com.hfcypm.reader.core.designsystem.view.SkinDecorBackgroundView
import com.hfcypm.reader.core.designsystem.view.SpringBottomNavBar
import com.hfcypm.reader.core.model.MainTab
import com.hfcypm.reader.feature.bookshelf.R as BookshelfR
import com.hfcypm.reader.feature.home.R as HomeR
import com.hfcypm.reader.feature.words.R as WordsR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = ReaderApplication::class)
class MainActivitySmokeTest {
    @Test
    fun `liquid glass shell switches every root tab without losing tab state`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertNotNull(activity.findViewById<FrameLayout>(R.id.fragmentContainer))
                assertNotNull(activity.findViewById<LiquidGlassBackdropHost>(R.id.layoutAppRoot))
                val home = activity.supportFragmentManager.findFragmentByTag(MainTab.HOME.route)
                assertNotNull(home)
                assertTrue(home!!.isVisible)

                val bottomNav = activity.findViewById<SpringBottomNavBar>(R.id.bottomNav)
                val tabsRow = bottomNav.getChildAt(0) as LinearLayout
                assertEquals(MainTab.TABS_CONFIG.size, tabsRow.childCount)
                assertEquals(MainTab.HOME, bottomNav.selectedKey)

                bottomNav.selectTab(MainTab.MINE, animate = false, dispatch = true)
                val mine = activity.supportFragmentManager.findFragmentByTag(MainTab.MINE.route)
                assertNotNull(mine)
                assertTrue(mine!!.isVisible)
                assertFalse(home.isVisible)
                assertEquals(MainTab.MINE, bottomNav.selectedKey)

                bottomNav.selectTab(MainTab.HOME, animate = false, dispatch = true)
                assertTrue(home.isVisible)
                assertFalse(mine.isVisible)
                assertEquals(MainTab.HOME, bottomNav.selectedKey)
            }
        }
    }

    @Test
    fun `changing language refreshes tabs without recreating the activity or fragments`() {
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                lateinit var original: MainActivity
                lateinit var home: androidx.fragment.app.Fragment
                lateinit var mine: androidx.fragment.app.Fragment
                scenario.onActivity { activity ->
                    original = activity
                    val nav = activity.findViewById<SpringBottomNavBar>(R.id.bottomNav)
                    home = activity.supportFragmentManager.findFragmentByTag(MainTab.HOME.route)!!
                    nav.selectTab(MainTab.MINE, animate = false, dispatch = true)
                    mine = activity.supportFragmentManager.findFragmentByTag(MainTab.MINE.route)!!
                    activity.changeLanguage("en")
                }
                shadowOf(Looper.getMainLooper()).idle()
                scenario.onActivity { activity ->
                    assertSame(original, activity)
                    assertSame(home, activity.supportFragmentManager.findFragmentByTag(MainTab.HOME.route))
                    assertSame(mine, activity.supportFragmentManager.findFragmentByTag(MainTab.MINE.route))
                    assertTrue(mine.isVisible)
                    assertEquals("Me", activity.getString(DesignR.string.tab_mine))
                    assertEquals(MainTab.MINE, activity.findViewById<SpringBottomNavBar>(R.id.bottomNav).selectedKey)
                    activity.changeLanguage("zh-CN")
                }
                shadowOf(Looper.getMainLooper()).idle()
                scenario.onActivity { activity ->
                    assertSame(original, activity)
                    assertEquals("我的", activity.getString(DesignR.string.tab_mine))
                    assertSame(mine, activity.supportFragmentManager.findFragmentByTag(MainTab.MINE.route))
                }
            }
        } finally {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
        }
    }

    @Test
    fun `every root tab list attaches a layout manager before showing items`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val bottomNav = activity.findViewById<SpringBottomNavBar>(R.id.bottomNav)
                listOf(
                    MainTab.HOME to HomeR.id.homeList,
                    MainTab.BOOKSHELF to BookshelfR.id.bookshelfList,
                    MainTab.WORDS to WordsR.id.wordsList,
                ).forEach { (tab, listId) ->
                    bottomNav.selectTab(tab, animate = false, dispatch = true)
                    val list = activity.findViewById<androidx.recyclerview.widget.RecyclerView>(listId)
                    assertNotNull("${tab.name} tab should host its list", list)
                    assertNotNull(
                        "${tab.name} list must have a LayoutManager or it silently renders nothing",
                        list!!.layoutManager,
                    )
                }
            }
        }
    }

    @Test
    fun `holiday skins change in place and preserve tabs and fragment instances`() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        context.getSharedPreferences("reader_appearance", 0).edit().clear().commit()
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                lateinit var original: MainActivity
                lateinit var mine: androidx.fragment.app.Fragment
                lateinit var home: androidx.fragment.app.Fragment
                scenario.onActivity { activity ->
                    original = activity
                    home = activity.supportFragmentManager.findFragmentByTag(MainTab.HOME.route)!!
                    activity.findViewById<SpringBottomNavBar>(R.id.bottomNav)
                        .selectTab(MainTab.MINE, animate = false, dispatch = true)
                    mine = activity.supportFragmentManager.findFragmentByTag(MainTab.MINE.route)!!
                }
                listOf(ReaderSkin.SPRING_FESTIVAL, ReaderSkin.CHRISTMAS, ReaderSkin.OCEAN, ReaderSkin.CLASSIC).forEach { skin ->
                    scenario.onActivity { it.changeSkin(skin) }
                    shadowOf(Looper.getMainLooper()).idle()
                    scenario.onActivity { activity ->
                        assertSame(original, activity)
                        assertSame(home, activity.supportFragmentManager.findFragmentByTag(MainTab.HOME.route))
                        assertSame(mine, activity.supportFragmentManager.findFragmentByTag(MainTab.MINE.route))
                        assertTrue(mine.isVisible)
                        assertEquals(skin, ReaderAppearance.skin(activity))
                        assertEquals(skin, activity.findViewById<SkinDecorBackgroundView>(R.id.skinDecorMain).skin)
                        assertEquals(MainTab.MINE, activity.findViewById<SpringBottomNavBar>(R.id.bottomNav).selectedKey)
                        val expected = android.view.ContextThemeWrapper(activity, DesignR.style.Theme_Reader)
                        ReaderAppearance.applySkin(expected, skin)
                        assertEquals(
                            ReaderTheme.resolveAttrColor(expected, DesignR.attr.readerBackgroundTop),
                            ReaderTheme.resolveAttrColor(activity, DesignR.attr.readerBackgroundTop),
                        )
                        assertEquals(
                            ReaderTheme.resolveAttrColor(expected, com.google.android.material.R.attr.colorSurface),
                            ReaderTheme.resolveAttrColor(activity, com.google.android.material.R.attr.colorSurface),
                        )
                    }
                }
            }
        } finally {
            context.getSharedPreferences("reader_appearance", 0).edit().clear().commit()
        }
    }
}
