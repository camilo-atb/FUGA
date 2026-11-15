package com.fuga.app.platform.locale

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fuga.app.MainActivity
import com.fuga.app.R
import com.fuga.app.core.FugaApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * A language change must not relaunch MainActivity. A relaunch destroys the window and leaves one blank frame
 * (seen on the Motorola 14 Nov 2026, `wm_relaunch_resume_activity`). The Activity declares `locale|layoutDirection`
 * in `configChanges`, so the system calls `onConfigurationChanged` on the same instance and Compose recomposes
 * with the new resources. Robolectric applies the same rule as the platform: it relaunches only when the changed
 * bits are not declared in the manifest.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = FugaApplication::class)
class LanguageChangeTest {
    private fun configWith(base: Configuration, locale: Locale) = Configuration(base).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }

    @Test
    fun changingTheLanguageKeepsTheSameActivityInstance() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val before = controller.get()
        val base = before.resources.configuration

        controller.configurationChange(configWith(base, Locale.forLanguageTag("es")))
        assertSame("the Activity was relaunched by a locale change", before, controller.get())
        assertFalse(controller.get().isDestroyed)
        assertEquals("es", controller.get().resources.configuration.locales[0].language)

        controller.configurationChange(configWith(base, Locale.forLanguageTag("en")))
        assertSame(before, controller.get())
        assertEquals("en", controller.get().resources.configuration.locales[0].language)
    }

    @Test
    fun resourcesFollowTheNewLocaleWithoutARelaunch() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val base = activity.resources.configuration

        controller.configurationChange(configWith(base, Locale.forLanguageTag("es")))
        val spanish = controller.get().getString(R.string.nav_intentions)
        controller.configurationChange(configWith(base, Locale.forLanguageTag("en")))
        val english = controller.get().getString(R.string.nav_intentions)

        assertFalse("the two languages must give different texts", spanish == english)
    }

    /** es -> English, English -> Español, Español -> system language (the original configuration), in a row. */
    @Test
    fun threeChangesInARowKeepTheSameActivityAndEndWithDistinctTexts() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val system = Configuration(activity.resources.configuration)

        controller.configurationChange(configWith(system, Locale.forLanguageTag("es")))
        val es = controller.get().getString(R.string.nav_intentions)
        controller.configurationChange(configWith(system, Locale.forLanguageTag("en")))
        val en = controller.get().getString(R.string.nav_intentions)
        controller.configurationChange(configWith(system, Locale.forLanguageTag("es")))
        val esAgain = controller.get().getString(R.string.nav_intentions)
        controller.configurationChange(system)
        val back = controller.get().getString(R.string.nav_intentions)

        assertSame(activity, controller.get())
        assertFalse(activity.isDestroyed)
        assertFalse(es == en)
        assertEquals(es, esAgain)
        assertEquals(system.locales[0].language, controller.get().resources.configuration.locales[0].language)
        assertEquals(back, controller.get().getString(R.string.nav_intentions))
    }
}
