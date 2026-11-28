package com.fuga.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.core.FugaApplication
import com.fuga.app.home.HOME_SCREEN_TAG
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Needs a device or emulator. Texts come from the resources, so the test runs in the device language. */
@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    // A first launch shows the onboarding (R2). These tests are about the main navigation, so mark it finished.
    @Before
    fun finishOnboarding() {
        (rule.activity.application as FugaApplication).container.onboarding.finish()
        rule.waitForIdle()
    }

    private fun string(id: Int) = rule.activity.getString(id)

    // Titles and bar labels can share a text ("Home"), so the bar item is the clickable one.
    private fun navItem(id: Int): SemanticsMatcher = hasText(string(id)) and hasClickAction()

    @Test
    fun startsAtHomeAndOpensEveryBottomBarDestination() {
        rule.onNode(hasTestTag(HOME_SCREEN_TAG)).assertExists()
        listOf(
            R.string.nav_intentions to R.string.body_intentions,
            R.string.nav_observed_apps to R.string.body_observed_apps,
            R.string.nav_spaces to R.string.body_spaces,
            R.string.nav_history to R.string.body_history,
            R.string.nav_home to null,
        ).forEach { (nav, body) ->
            rule.onNode(navItem(nav)).performClick()
            rule.onNode(navItem(nav)).assertIsSelected()
            // Home has no placeholder sentence since task 19.4: it is recognized by its own tag.
            if (body == null) rule.onNode(hasTestTag(HOME_SCREEN_TAG)).assertExists() else rule.onNodeWithText(string(body)).assertExists()
        }
    }

    @Test
    fun settingsOpensFromTheTopBar() {
        rule.onNodeWithContentDescription(string(R.string.cd_open_settings)).performClick()
        rule.onNodeWithText(string(R.string.body_settings)).assertExists()
    }
}
