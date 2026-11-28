package com.fuga.app.core.ui

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import app.fuga.domain.detection.DetectionStatus
import com.fuga.app.core.navigation.Destination
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Task 19.5: own icons (sprout, ridges), navigation uses the sprout, and no heart or padlock in main sources. */
class FugaIconsTest {
    private fun paths(icon: ImageVector) = icon.root.filterIsInstance<VectorPath>()

    private fun assertRoundedOutline(icon: ImageVector) {
        assertEquals(24f, icon.viewportWidth, 0f)
        assertEquals(24f, icon.viewportHeight, 0f)
        assertEquals(24f, icon.defaultWidth.value, 0f)
        assertEquals(24f, icon.defaultHeight.value, 0f)
        val ps = paths(icon)
        assertTrue(ps.isNotEmpty())
        ps.forEach {
            assertTrue(it.pathData.size > 1)
            assertEquals(StrokeCap.Round, it.strokeLineCap)
            assertEquals(StrokeJoin.Round, it.strokeLineJoin)
            assertTrue(it.strokeLineWidth in 1.75f..2f)
            assertTrue(it.stroke != null)
        }
    }

    @Test
    fun sproutAndRidgesAreTwentyFourDpRoundedOutlines() {
        assertRoundedOutline(FugaIcons.SproutOutlined)
        assertRoundedOutline(FugaIcons.SproutFilled)
        assertRoundedOutline(FugaIcons.Ridges)
        assertEquals(3, paths(FugaIcons.Ridges).size)
    }

    @Test
    fun filledSproutFillsTheLeavesAndOutlinedDoesNot() {
        assertTrue(paths(FugaIcons.SproutOutlined).all { it.fill == null })
        assertEquals(2, paths(FugaIcons.SproutFilled).count { it.fill != null })
    }

    @Test
    fun intentionsNavigationUsesTheSproutSelectedFilledAndUnselectedOutlined() {
        assertSame(FugaIcons.SproutFilled, Destination.Intentions.icon)
        assertSame(FugaIcons.SproutOutlined, Destination.Intentions.outlinedIcon)
        assertNotSame(Destination.Intentions.icon, Destination.Intentions.outlinedIcon)
    }

    // ---- Task 19.7: NFC tag (Space) and light disc (detection) ----

    @Test
    fun nfcTagIsARoundedOutlineWithADotAndTwoConcentricArcs() {
        for (icon in listOf(FugaIcons.NfcTagOutlined, FugaIcons.NfcTagFilled)) {
            assertRoundedOutline(icon)
            val ps = paths(icon)
            assertEquals(3, ps.size)
            // The first path is the dot (closed, so it ends with a close); the other two are open arcs.
            assertTrue(ps[0].pathData.last() is androidx.compose.ui.graphics.vector.PathNode.Close)
            assertTrue(ps.drop(1).all { p -> p.pathData.none { it is androidx.compose.ui.graphics.vector.PathNode.Close } })
            assertTrue(ps.drop(1).all { it.fill == null })
        }
        assertTrue(paths(FugaIcons.NfcTagOutlined)[0].fill == null)
        assertTrue(paths(FugaIcons.NfcTagFilled)[0].fill != null)
    }

    @Test
    fun lightDiscIsFullWhenActiveAndDimWithAnOutlineWhenStopped() {
        assertRoundedOutline(FugaIcons.LightDiscFull)
        assertRoundedOutline(FugaIcons.LightDiscDim)
        val full = paths(FugaIcons.LightDiscFull).single()
        val dim = paths(FugaIcons.LightDiscDim).single()
        assertTrue(full.fill != null && full.fillAlpha == 1f)
        assertTrue(dim.stroke != null && dim.fill != null)
        assertTrue(dim.fillAlpha < full.fillAlpha)
    }

    @Test
    fun spacesNavigationUsesTheNfcTagSelectedFilledAndUnselectedOutlined() {
        assertSame(FugaIcons.NfcTagFilled, Destination.Spaces.icon)
        assertSame(FugaIcons.NfcTagOutlined, Destination.Spaces.outlinedIcon)
        assertEquals(5, Destination.entries.count { it.inBottomBar })
    }

    @Test
    fun detectionGlyphIsTheFullDiscOnlyWhenActive() {
        assertSame(FugaIcons.LightDiscFull, detectionGlyph(DetectionStatus.ACTIVE))
        for (s in DetectionStatus.entries.filter { it != DetectionStatus.ACTIVE }) {
            assertSame(s.name, FugaIcons.LightDiscDim, detectionGlyph(s))
        }
    }

    @Test
    fun homeUsesTheOwnGlyphsAndNoStandardPlaceIconRemainsInHome() {
        val home = File(File(checkNotNull(System.getProperty("app.res.dir"))).parentFile, "kotlin/com/fuga/app/home")
        val text = home.walkTopDown().filter { it.isFile && it.extension == "kt" }.joinToString("\n") { it.readText(Charsets.UTF_8) }
        assertTrue("FugaIcons.NfcTagOutlined" in text)
        assertTrue("detectionGlyph(status)" in text)
        assertTrue(!Regex("""Icons\.\w+\.Place""").containsMatchIn(text))
    }

    @Test
    fun theStateChipIconIsDecorativeAndTheTextCarriesTheMeaning() {
        val chip = File(File(checkNotNull(System.getProperty("app.res.dir"))).parentFile, "kotlin/com/fuga/app/core/ui/Components.kt").readText(Charsets.UTF_8)
        assertTrue("Icon(icon, contentDescription = null" in chip)
    }

    @Test
    fun noHeartAndNoPadlockIconIsReferencedInMainSources() {
        val kotlin = File(File(checkNotNull(System.getProperty("app.res.dir"))).parentFile, "kotlin")
        val offenders = kotlin.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { Regex("""icons\.(filled|outlined|rounded|sharp|twotone)\.(Favorite|FavoriteBorder|Lock|LockOpen|Security)\b|Icons\.\w+\.(Favorite|FavoriteBorder|Lock|LockOpen|Security)\b""").containsMatchIn(it.readText(Charsets.UTF_8)) }
            .map { it.name }.toList()
        assertEquals(emptyList<String>(), offenders)
    }
}
