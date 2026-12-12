/**
 * MainNavigationTest.kt — 主导航仪器测试（androidTest）
 *
 * 真机/模拟器上的 4 Tab 导航交互验证。
 */
package com.hfcypm.reader

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hfcypm.reader.core.designsystem.view.SpringBottomNavBar
import com.hfcypm.reader.core.model.MainTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainNavigationTest {
    @Test
    fun liquidGlassTabsSwitchAcrossRootTabs() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val bottomNav = activity.findViewById<SpringBottomNavBar>(R.id.bottomNav)
                bottomNav.selectTab(MainTab.MINE, animate = false, dispatch = true)
                assertNotNull(activity.supportFragmentManager.findFragmentByTag(MainTab.MINE.route))
                assertEquals(MainTab.MINE, bottomNav.selectedKey)

                bottomNav.selectTab(MainTab.HOME, animate = false, dispatch = true)
                assertNotNull(activity.supportFragmentManager.findFragmentByTag(MainTab.HOME.route))
                assertEquals(MainTab.HOME, bottomNav.selectedKey)
            }
        }
    }
}
