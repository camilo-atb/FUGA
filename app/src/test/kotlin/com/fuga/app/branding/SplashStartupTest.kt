package com.fuga.app.branding

import android.graphics.Color
import android.util.TypedValue
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.MainActivity
import com.fuga.app.R
import com.fuga.app.core.FugaApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

/** Task 21.2 (D33): the starting theme resolves through the real resource system, and MainActivity ends on the app theme. */
@RunWith(AndroidJUnit4::class)
@Config(application = FugaApplication::class)
class SplashStartupTest {
    private val app: FugaApplication = ApplicationProvider.getApplicationContext()
    private val background = androidx.core.splashscreen.R.attr.windowSplashScreenBackground
    private val icon = androidx.core.splashscreen.R.attr.windowSplashScreenAnimatedIcon
    private val post = androidx.core.splashscreen.R.attr.postSplashScreenTheme

    @Test
    fun theStartingThemeResolvesTheBackgroundTheIconAndTheHandOverToTheAppTheme() {
        val theme = app.resources.newTheme().apply { applyStyle(R.style.Theme_Fuga_Starting, true) }
        val value = TypedValue()
        assertTrue(theme.resolveAttribute(background, value, true))
        assertEquals(Color.parseColor("#0E1B20"), value.data)
        assertTrue(theme.resolveAttribute(icon, value, false))
        // A reference is not resolved here: its data is the resource id.
        assertEquals(R.drawable.ic_splash_symbol, value.data)
        assertTrue(theme.resolveAttribute(post, value, false))
        assertEquals(R.style.Theme_Fuga, value.data)
    }

    @Test
    fun mainActivityStartsUnderTheSplashThemeAndEndsOnTheAppTheme() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        // The manifest gives the entry activity the starting theme.
        val declared = app.packageManager.getActivityInfo(activity.componentName, 0).theme
        assertEquals(R.style.Theme_Fuga_Starting, declared)
        // installSplashScreen() layered the app theme on top (setTheme does not clear earlier attributes). The app theme is in place: AppCompat attributes resolve and the window has no action bar.
        assertTrue(activity.theme.resolveAttribute(androidx.appcompat.R.attr.colorPrimary, TypedValue(), true))
        assertFalse(activity.theme.obtainStyledAttributes(intArrayOf(androidx.appcompat.R.attr.windowActionBar)).getBoolean(0, true))
        assertFalse(activity.isFinishing)
        controller.pause().stop().destroy()
    }
}
