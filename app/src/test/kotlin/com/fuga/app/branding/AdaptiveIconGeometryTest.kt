package com.fuga.app.branding

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Task 21.2 (D33): the transformed symbol stays inside the safe circle. The real path data is sampled (lines, cubic curves
 * and elliptical arcs), transformed with the group of each vector, and measured from the canvas center.
 */
class AdaptiveIconGeometryTest {
    private val res = File(checkNotNull(System.getProperty("app.res.dir")))

    private data class P(val x: Double, val y: Double)

    private class Vec(val canvas: Double, val scale: Double, val tx: Double, val ty: Double, val paths: List<String>)

    private fun load(name: String): Vec {
        val e = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(res, "drawable/$name")).documentElement
        val group = e.getElementsByTagName("group").item(0) as Element
        val paths = e.getElementsByTagName("path")
        return Vec(
            canvas = e.getAttribute("android:viewportWidth").toDouble(),
            scale = group.getAttribute("android:scaleX").toDouble().also { assertEquals(it, group.getAttribute("android:scaleY").toDouble(), 0.0) },
            tx = group.getAttribute("android:translateX").toDouble(),
            ty = group.getAttribute("android:translateY").toDouble(),
            paths = (0 until paths.length).map { (paths.item(it) as Element).getAttribute("android:pathData") },
        )
    }

    private fun sample(d: String): List<P> {
        val tokens = Regex("[MmCcAaZzLlHhVv]|-?(?:\\d+\\.?\\d*|\\.\\d+)").findAll(d).map { it.value }.toList()
        var i = 0
        var cur = P(0.0, 0.0)
        var start = P(0.0, 0.0)
        val out = ArrayList<P>()
        fun num() = tokens[i++].toDouble()
        fun more() = i < tokens.size && tokens[i][0].let { it == '-' || it == '.' || it.isDigit() }
        while (i < tokens.size) {
            val cmd = tokens[i++][0]
            when (cmd) {
                'M' -> { cur = P(num(), num()); start = cur; out += cur }
                'C', 'c' -> while (more()) {
                    val o = if (cmd == 'c') cur else P(0.0, 0.0)
                    val p1 = P(o.x + num(), o.y + num()); val p2 = P(o.x + num(), o.y + num()); val p3 = P(o.x + num(), o.y + num())
                    for (k in 0..40) {
                        val t = k / 40.0; val u = 1 - t
                        out += P(
                            u * u * u * cur.x + 3 * u * u * t * p1.x + 3 * u * t * t * p2.x + t * t * t * p3.x,
                            u * u * u * cur.y + 3 * u * u * t * p1.y + 3 * u * t * t * p2.y + t * t * t * p3.y,
                        )
                    }
                    cur = p3
                }
                'A', 'a' -> while (more()) {
                    val rx = num(); val ry = num(); num()
                    val large = num() != 0.0; val sweep = num() != 0.0
                    val end = if (cmd == 'a') P(cur.x + num(), cur.y + num()) else P(num(), num())
                    out += arc(cur, end, rx, ry, large, sweep)
                    cur = end
                }
                'Z', 'z' -> cur = start
                else -> error("command $cmd is not used by the symbol")
            }
        }
        return out
    }

    /** SVG endpoint-to-center conversion for a circular arc (rx == ry, no rotation), sampled along its sweep. */
    private fun arc(a: P, b: P, rx: Double, ry: Double, large: Boolean, sweep: Boolean): List<P> {
        assertEquals(rx, ry, 0.0)
        val mx = (a.x - b.x) / 2; val my = (a.y - b.y) / 2
        val sq = max(0.0, (rx * rx - mx * mx - my * my) / (mx * mx + my * my))
        val sign = if (large == sweep) -1.0 else 1.0
        val cxp = sign * sqrt(sq) * my; val cyp = sign * sqrt(sq) * -mx
        val cx = cxp + (a.x + b.x) / 2; val cy = cyp + (a.y + b.y) / 2
        val a0 = atan2(a.y - cy, a.x - cx)
        var delta = atan2(b.y - cy, b.x - cx) - a0
        if (sweep && delta < 0) delta += 2 * PI
        if (!sweep && delta > 0) delta -= 2 * PI
        return (0..60).map { P(cx + rx * cos(a0 + delta * it / 60), cy + rx * sin(a0 + delta * it / 60)) }
    }

    private fun farthestFromCenter(v: Vec): Double =
        v.paths.flatMap { sample(it) }.maxOf { hypot(v.scale * it.x + v.tx - v.canvas / 2, v.scale * it.y + v.ty - v.canvas / 2) }

    @Test
    fun theSymbolIsInscribedInACircleOfRadius38AroundItsCenter() {
        val v = load("ic_launcher_foreground.xml")
        val raw = Vec(96.0, 1.0, 0.0, 0.0, v.paths)
        val r = raw.paths.flatMap { sample(it) }.maxOf { hypot(it.x - 48, it.y - 50) }
        assertEquals(38.0, r, 0.05)
    }

    @Test
    fun theLauncherForegroundAndMonochromeStayInsideTheSafeCircleOf66DpWithMargin() {
        for (name in listOf("ic_launcher_foreground.xml", "ic_launcher_monochrome.xml")) {
            val v = load(name)
            assertEquals(108.0, v.canvas, 0.0)
            val far = farthestFromCenter(v)
            assertTrue("$name reaches $far dp from the center", far <= 33.0 - 6.0) // radius 33 dp = 66 dp circle, at least 6 dp margin
            assertEquals(25.08, far, 0.1)
        }
    }

    @Test
    fun theSplashSymbolStaysInsideTheCircleOf192DpOfItsCanvasOf288Dp() {
        val v = load("ic_splash_symbol.xml")
        assertEquals(288.0, v.canvas, 0.0)
        val far = farthestFromCenter(v)
        assertTrue("reaches $far dp from the center", far <= 96.0 - 16.0)
        assertTrue(abs(far - 76.0) < 0.3)
    }
}
