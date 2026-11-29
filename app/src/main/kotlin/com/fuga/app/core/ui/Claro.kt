package com.fuga.app.core.ui

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.fuga.app.core.theme.FugaColors
import com.fuga.app.core.theme.FugaTheme
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

// ---- Pure math of the Claro (design.md, "The Claro (Home) and motion"; steering 8.1) ----

// Light levels of the disc per theme. Dark (owner-approved 28 Nov 2026, device review F3/F4): `primario` at 45 % / 18 %.
// Light (correction F4, 29 Nov 2026, pending a look on the phone): the white-ish disc (`superficieElevada` at 85 % / 40 %)
// was not visible on the pale sky (about 1.1:1), so light uses `primario` too, with lower alphas (40 % / 18 %). The disc is
// decorative: no WCAG threshold, only a visible difference from the sky (about 1.8:1 active and 1.3:1 stopped).
const val CLARO_LIGHT_ACTIVE_DARK = 0.45f
const val CLARO_LIGHT_STOPPED_DARK = 0.18f
const val CLARO_LIGHT_ACTIVE_LIGHT = 0.40f
const val CLARO_LIGHT_STOPPED_LIGHT = 0.18f

/** Fade of the light on a state change (steering section 10). The only animation of Home. */
const val CLARO_FADE_MS = 400

/** The disc is recomputed when the screen is shown and at most once every 15 minutes while it stays visible. */
const val CLARO_RECOMPUTE_MS = 15L * 60L * 1_000L

/** Height of the Claro on Home. */
val ClaroHeightHome: Dp = 220.dp

/** Bounds of the Claro in a short window (F8): about 30 % of the window height, never under 96 dp or over 140 dp. */
val ClaroHeightCompactMin: Dp = 96.dp
val ClaroHeightCompactMax: Dp = 140.dp

/** Height of the Claro on Home: 220 dp, or in a short window (landscape) about 30 % of the height within 96 to 140 dp. Pure. */
fun claroHeight(windowHeight: Dp, compactHeight: Boolean): Dp =
    if (!compactHeight) ClaroHeightHome else (windowHeight * 0.30f).coerceIn(ClaroHeightCompactMin, ClaroHeightCompactMax)

private const val SUNRISE_HOUR = 6f
private const val SUNSET_HOUR = 18f

/**
 * Position of the light disc as a fraction of the Claro (x, y in 0..1; y grows downward). Left and low at 06:00, highest at
 * 12:00, right and low at 18:00. Before 06:00 and after 18:00 it rests on the horizon at the matching edge (left before
 * sunrise, right after sunset). Pure: the local time is a parameter (the caller reads the injected Clock).
 */
fun lightDiscPosition(localTime: LocalTime): Offset {
    val hour = localTime.hour + localTime.minute / 60f + localTime.second / 3600f
    val t = ((hour - SUNRISE_HOUR) / (SUNSET_HOUR - SUNRISE_HOUR)).coerceIn(0f, 1f)
    val x = 0.15f + 0.70f * t
    val y = 0.55f - 0.30f * sin(PI.toFloat() * t)
    return Offset(x, y)
}

/** Light level for the detection state and theme. Dark: 45 % active, 18 % stopped. Light: 40 % active, 18 % stopped. */
fun lightAlpha(active: Boolean, dark: Boolean): Float = when {
    dark -> if (active) CLARO_LIGHT_ACTIVE_DARK else CLARO_LIGHT_STOPPED_DARK
    else -> if (active) CLARO_LIGHT_ACTIVE_LIGHT else CLARO_LIGHT_STOPPED_LIGHT
}

/** Color of the light disc: `primario` of the landscape in both themes (an existing role; only the alpha changes). */
fun discColor(colors: FugaColors): Color = colors.primario

/** The palette is dark when the page color is dark. The roles carry no mode flag. */
fun isDarkPalette(colors: FugaColors): Boolean = colors.fondo.luminance() < 0.5f

/**
 * Sky color at [fraction] of the Claro height (0 top, 1 bottom): from `fondo` to `primarioSuave` at 50 % over `fondo`.
 * Used by the drawing and by the luminance check.
 */
fun skyColorAt(colors: FugaColors, fraction: Float): Color {
    val bottom = colors.primarioSuave.copy(alpha = 0.5f).compositeOver(colors.fondo)
    return lerp(colors.fondo, bottom, fraction.coerceIn(0f, 1f))
}

/** Color at the center of the disc once drawn over the sky: the disc color at [lightAlpha] over the sky at [yFraction]. */
fun discCenterColor(colors: FugaColors, dark: Boolean, active: Boolean, yFraction: Float): Color =
    discColor(colors).copy(alpha = lightAlpha(active, dark)).compositeOver(skyColorAt(colors, yFraction))

/** Duration of the light fade: 400 ms, or 0 when the system animation scale is 0 (reduced motion). */
fun fadeDurationMs(reduceMotion: Boolean): Int = if (reduceMotion) 0 else CLARO_FADE_MS

/** Reduced motion is on when the system animator duration scale is exactly 0 (steering section 10). */
fun isReducedMotion(animatorDurationScale: Float): Boolean = animatorDurationScale == 0f

/**
 * Reads `Settings.Global.ANIMATOR_DURATION_SCALE` once per composition. Callers that need to force the value (tests) pass
 * `reduceMotion` to [Claro] instead.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        isReducedMotion(Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f))
    }
}

/**
 * Height of a ridge at [x] (0..1) as a value in -1..1: two fixed sine waves, so the shape is smooth and the same on every
 * draw (no randomness). [seed] 1 to 3 gives the three ridges different shapes.
 */
internal fun ridgeWave(x: Float, seed: Int): Float {
    val twoPi = (2 * PI).toFloat()
    val phase = seed * 1.7f
    return 0.6f * sin(twoPi * (1.1f + 0.35f * seed) * x + phase) + 0.4f * sin(twoPi * (2.3f + 0.5f * seed) * x + phase * 2.1f)
}

// ---- Composable ----

/**
 * The Claro: sky, three ridges and a light disc, all drawn with the theme roles on a [Canvas] (no images). It is
 * decorative (no semantics): the detection state is said by the state chip.
 *
 * The disc position comes from [localTime], read when the screen is shown (every time the lifecycle reaches STARTED) and
 * then at most once every [CLARO_RECOMPUTE_MS] while it stays visible. There is no continuous animation: the light only
 * fades over [fadeDurationMs] when [active] changes.
 */
@Composable
fun Claro(
    active: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = ClaroHeightHome,
    topExtra: Dp = 0.dp,
    localTime: () -> LocalTime = { LocalTime.NOON },
    reduceMotion: Boolean = rememberReduceMotion(),
) {
    val colors = FugaTheme.colors
    val dark = isDarkPalette(colors)
    var time by remember { mutableStateOf(localTime()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            time = localTime()
            while (true) {
                delay(CLARO_RECOMPUTE_MS)
                time = localTime()
            }
        }
    }
    val light by animateFloatAsState(
        targetValue = lightAlpha(active, dark),
        animationSpec = tween(durationMillis = fadeDurationMs(reduceMotion), easing = FastOutSlowInEasing),
        label = "claroLight",
    )
    val disc = lightDiscPosition(time)
    Canvas(modifier.fillMaxWidth().height(height + topExtra).clearAndSetSemantics { }) {
        val w = size.width
        // [topExtra] is the sky that continues behind the status bar and the top bar; the disc and the ridges keep their
        // place in the [height] below it.
        val extra = topExtra.toPx()
        val h = size.height - extra
        // Sky: from the page color to primarioSuave at 50 %, the only gradient allowed by the steering besides the disc.
        drawRect(Brush.verticalGradient(listOf(skyColorAt(colors, 0f), skyColorAt(colors, 1f))))
        val center = Offset(w * disc.x, extra + h * disc.y)
        val radius = 90.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(listOf(discColor(colors).copy(alpha = light), Color.Transparent), center, radius),
            radius = radius,
            center = center,
        )
        drawRidge(base = extra + h * 0.62f, amplitude = h * 0.10f, seed = 1, color = colors.primario.copy(alpha = 0.14f))
        drawRidge(base = extra + h * 0.74f, amplitude = h * 0.12f, seed = 2, color = colors.primario.copy(alpha = 0.26f))
        drawRidge(base = extra + h * 0.88f, amplitude = h * 0.10f, seed = 3, color = colors.superficie)
    }
}

private const val RIDGE_STEPS = 48

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRidge(base: Float, amplitude: Float, seed: Int, color: Color) {
    val path = Path().apply {
        moveTo(0f, size.height)
        for (i in 0..RIDGE_STEPS) {
            val fraction = i / RIDGE_STEPS.toFloat()
            lineTo(size.width * fraction, base - amplitude * ridgeWave(fraction, seed))
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(path, color)
}
