package com.fuga.app.settings

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.R
import com.fuga.app.core.theme.FugaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The Demo_Mode switch, its explanation and the banner (11.2, 11.5, 14.x) on Robolectric. */
@RunWith(AndroidJUnit4::class)
class DemoModeScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val enabled = mutableStateOf(false)
    private val failed = mutableStateOf(false)
    private val changes = ArrayList<Boolean>()

    private fun show(fontScale: Float = 1f) {
        rule.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, fontScale),
            ) {
                FugaTheme(darkTheme = false) {
                    Column {
                        if (enabled.value) DemoBanner()
                        DemoModeSetting(enabled.value, 15, failed.value) { changes += it; enabled.value = it }
                    }
                }
            }
        }
    }

    @Test
    fun theSwitchIsOffByDefaultHasA48dpTargetAndExplainsTheModeWithTheInjectedSeconds() {
        show()
        rule.onNode(isToggleable()).assertIsOff().assertHeightIsAtLeast(48.dp)
        rule.onNodeWithText(context.getString(R.string.settings_demo_explanation, 15)).assertExists()
        rule.onNodeWithText(context.getString(R.string.demo_banner)).assertDoesNotExist()
    }

    @Test
    fun turningItOnShowsTheBannerAndReportsTheChange() {
        show()
        rule.onNode(isToggleable()).performClick()
        rule.onNode(isToggleable()).assertIsOn()
        rule.onNodeWithText(context.getString(R.string.demo_banner)).assertExists()
        assertEquals(listOf(true), changes)
    }

    @Test
    fun aFailedChangeShowsTheError() {
        failed.value = true
        show()
        rule.onNodeWithText(context.getString(R.string.settings_demo_failed)).assertExists()
    }

    @Test
    fun itSurvives200PercentFontScale() {
        enabled.value = true
        show(fontScale = 2f)
        rule.onNode(isToggleable()).assertHeightIsAtLeast(48.dp)
        rule.onNode(hasText(context.getString(R.string.demo_banner))).assertExists()
    }
}
