package com.fuga.app.branding

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** Task 21.2 (D33): launcher icon, monochrome layer and splash resources, read from the source files. */
class BrandingResourcesTest {
    private val res = File(checkNotNull(System.getProperty("app.res.dir")))
    private val main = res.parentFile
    private val root = main.parentFile.parentFile.parentFile // app/src/main -> repository root

    private fun xml(file: File): Element =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement

    private fun children(e: Element, tag: String) =
        (0 until e.childNodes.length).map { e.childNodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tag }

    private fun pathsOf(e: Element): List<Pair<String, String>> {
        val list = e.getElementsByTagName("path")
        return (0 until list.length).map {
            val p = list.item(it) as Element
            (p.getAttribute("android:fillColor").ifEmpty { p.getAttribute("fill") }).uppercase() to
                (p.getAttribute("android:pathData").ifEmpty { p.getAttribute("d") })
        }
    }

    @Test
    fun theManifestDeclaresTheIconTheRoundIconAndTheStartingThemeOnTheEntryActivityOnly() {
        val manifest = xml(File(main, "AndroidManifest.xml"))
        val app = manifest.getElementsByTagName("application").item(0) as Element
        assertEquals("@mipmap/ic_launcher", app.getAttribute("android:icon"))
        assertEquals("@mipmap/ic_launcher_round", app.getAttribute("android:roundIcon"))
        assertEquals("@style/Theme.Fuga", app.getAttribute("android:theme"))
        val activities = manifest.getElementsByTagName("activity")
        assertEquals(1, activities.length)
        assertEquals("@style/Theme.Fuga.Starting", (activities.item(0) as Element).getAttribute("android:theme"))
    }

    @Test
    fun bothAdaptiveIconsHaveBackgroundForegroundAndMonochrome() {
        for (name in listOf("ic_launcher.xml", "ic_launcher_round.xml")) {
            val icon = xml(File(res, "mipmap-anydpi/$name"))
            assertEquals("adaptive-icon", icon.tagName)
            assertEquals("@color/ic_launcher_background", children(icon, "background").single().getAttribute("android:drawable"))
            assertEquals("@drawable/ic_launcher_foreground", children(icon, "foreground").single().getAttribute("android:drawable"))
            assertEquals("@drawable/ic_launcher_monochrome", children(icon, "monochrome").single().getAttribute("android:drawable"))
        }
        // minSdk 29: the anydpi resources (adaptive icons need API 26, below minSdk 29) cover every supported device, so no density bitmap exists.
        val densityDirs = res.listFiles().orEmpty().filter { it.name.startsWith("mipmap-") && it.name != "mipmap-anydpi" }
        assertTrue(densityDirs.isEmpty())
    }

    @Test
    fun theBrandColorsAreTheApprovedOnes() {
        val colors = xml(File(res, "values/colors.xml")).getElementsByTagName("color")
        val byName = (0 until colors.length).associate { (colors.item(it) as Element).getAttribute("name") to colors.item(it).textContent.trim() }
        assertEquals("#0E1B20", byName["ic_launcher_background"])
        assertEquals("#0E1B20", byName["splash_background"])
    }

    @Test
    fun theForegroundAndTheSplashUseTheApprovedSymbolInTwoColorsAndTheMonochromeInOne() {
        val symbol = pathsOf(xml(File(root, "branding/fuga-symbol.svg")))
        val mono = pathsOf(xml(File(root, "branding/fuga-symbol-mono.svg")))
        assertEquals(3, symbol.size)
        assertEquals(listOf("#BBA9F0", "#8ED1AA", "#8ED1AA"), symbol.map { it.first })

        for (name in listOf("ic_launcher_foreground.xml", "ic_splash_symbol.xml")) {
            val drawn = pathsOf(xml(File(res, "drawable/$name")))
            assertEquals(name, symbol.map { it.second }, drawn.map { it.second })
            assertEquals(name, listOf("#BBA9F0", "#8ED1AA", "#8ED1AA"), drawn.map { it.first })
        }
        val drawnMono = pathsOf(xml(File(res, "drawable/ic_launcher_monochrome.xml")))
        assertEquals(mono.map { it.second }, drawnMono.map { it.second })
        assertEquals(1, drawnMono.map { it.first }.toSet().size)
    }

    @Test
    fun theStartingThemeIsASplashThemeThatHandsOverToTheAppTheme() {
        val themes = xml(File(res, "values/themes.xml"))
        val styles = children(themes, "style").associateBy { it.getAttribute("name") }
        assertEquals("Theme.AppCompat.DayNight.NoActionBar", styles.getValue("Theme.Fuga").getAttribute("parent"))
        val starting = styles.getValue("Theme.Fuga.Starting")
        assertEquals("Theme.SplashScreen", starting.getAttribute("parent"))
        val items = children(starting, "item").associate { it.getAttribute("name") to it.textContent.trim() }
        assertEquals("@color/splash_background", items["windowSplashScreenBackground"])
        assertEquals("@drawable/ic_splash_symbol", items["windowSplashScreenAnimatedIcon"])
        assertEquals("@style/Theme.Fuga", items["postSplashScreenTheme"])
        // The same background in light and dark: no night override of the splash colors or theme.
        assertFalse(File(res, "values-night").exists())
    }

    @Test
    fun mainActivityInstallsTheSplashBeforeSuperAndKeepsNoConditionOrSplashActivity() {
        val source = File(main, "kotlin/com/fuga/app/MainActivity.kt").readText(Charsets.UTF_8)
        val install = source.indexOf("installSplashScreen()\n")
        val superCall = source.indexOf("super.onCreate(savedInstanceState)")
        assertTrue(install in 0 until superCall)
        assertFalse("setKeepOnScreenCondition" in source)
        assertFalse("setOnExitAnimationListener" in source)
        val kotlinDir = File(main, "kotlin")
        assertTrue(kotlinDir.walkTopDown().none { it.isFile && it.name.contains("SplashActivity") })
    }

    @Test
    fun noNewResourceReferencesTheAssetsFolderOrTheConceptImage() {
        val names = listOf(
            "drawable/ic_launcher_foreground.xml", "drawable/ic_launcher_monochrome.xml", "drawable/ic_splash_symbol.xml",
            "mipmap-anydpi/ic_launcher.xml", "mipmap-anydpi/ic_launcher_round.xml", "values/colors.xml", "values/themes.xml",
        )
        for (n in names) {
            val text = File(res, n).readText(Charsets.UTF_8)
            assertNotNull(n, text)
            assertFalse(n, "assets/" in text || "fuga-mark-concept" in text)
        }
    }
}
