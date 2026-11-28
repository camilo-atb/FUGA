package com.fuga.app.core.ui

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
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

    @Test
    fun noHeartAndNoPadlockIconIsReferencedInMainSources() {
        val kotlin = File(File(checkNotNull(System.getProperty("app.res.dir"))).parentFile, "kotlin")
        val offenders = kotlin.walkTopDown().filter { it.isFile && it.extension == "kt" }
            .filter { Regex("""icons\.(filled|outlined|rounded|sharp|twotone)\.(Favorite|FavoriteBorder|Lock|LockOpen|Security)\b|Icons\.\w+\.(Favorite|FavoriteBorder|Lock|LockOpen|Security)\b""").containsMatchIn(it.readText(Charsets.UTF_8)) }
            .map { it.name }.toList()
        assertEquals(emptyList<String>(), offenders)
    }
}
