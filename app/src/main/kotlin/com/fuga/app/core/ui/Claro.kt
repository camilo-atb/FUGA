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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.fuga.app.core.theme.FugaTheme
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

// ---- Pure math of the Claro (design.md, "The Claro (Home) and motion"; steering 8.1) ----

/** Light level of the disc while detection is active (steering 8.1). */
const val CLARO_LIGHT_ACTIVE = 0.35f

/** Light level of the disc while detection is stopped (steering 8.1). */
const val CLARO_LIGHT_STOPPED = 0.10f

/** Fade of the light on a state change (steering section 10). The only animation of Home. */
const val CLARO_FADE_MS = 400

/** The disc is recomputed when the screen is shown and at most once every 15 minutes while it stays visible. */
const val CLARO_RECOMPUTE_MS = 15L * 60L * 1_000L

/** Height of the Claro on Home. */
val ClaroHeightHome: Dp = 220.dp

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

/** Light level for the detection state: 35 % when active, 10 % when stopped. */
fun lightAlpha(active: Boolean): Float = if (active) CLARO_LIGHT_ACTIVE else CLARO_LIGHT_STOPPED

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
    localTime: () -> LocalTime = { LocalTime.NOON },
    reduceMotion: Boolean = rememberReduceMotion(),
) {
    val colors = FugaTheme.colors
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
        targetValue = lightAlpha(active),
        animationSpec = tween(durationMillis = fadeDurationMs(reduceMotion), easing = FastOutSlowInEasing),
        label = "claroLight",
    )
    val disc = lightDiscPosition(time)
    Canvas(modifier.fillMaxWidth().height(height).clearAndSetSemantics { }) {
        val w = size.width
        val h = size.height
        // Sky: from the page color to primarioSuave at 50 %, the only gradient allowed by the steering besides the disc.
        drawRect(Brush.verticalGradient(listOf(colors.fondo, colors.primarioSuave.copy(alpha = 0.5f))))
        val center = Offset(w * disc.x, h * disc.y)
        val radius = 90.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(listOf(colors.primario.copy(alpha = light), Color.Transparent), center, radius),
            radius = radius,
            center = center,
        )
        drawRidge(base = h * 0.62f, amplitude = h * 0.10f, seed = 1, color = colors.primario.copy(alpha = 0.14f))
        drawRidge(base = h * 0.74f, amplitude = h * 0.12f, seed = 2, color = colors.primario.copy(alpha = 0.26f))
        drawRidge(base = h * 0.88f, amplitude = h * 0.10f, seed = 3, color = colors.superficie)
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
