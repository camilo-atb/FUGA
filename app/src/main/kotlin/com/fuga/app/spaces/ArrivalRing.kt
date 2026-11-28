package com.fuga.app.spaces

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.fuga.app.core.theme.FugaTheme
import com.fuga.app.core.ui.FugaIcons
import com.fuga.app.core.ui.rememberReduceMotion

/** The ring expands once and settles in 900 ms (steering sections 8.3 and 10). Inside the card of about 2 s. */
const val ARRIVAL_RING_MS = 900

/** Test tag of the decorative ring. */
const val ARRIVAL_RING_TAG = "arrival_ring"

/** Duration of the ring: 900 ms, or 0 with reduced motion (the ring then appears already settled). */
fun arrivalRingDurationMs(reduceMotion: Boolean): Int = if (reduceMotion) 0 else ARRIVAL_RING_MS

/** The ring plays only if it has not played for this notice and motion is not reduced. */
fun arrivalRingShouldPlay(alreadyPlayed: Boolean, reduceMotion: Boolean): Boolean = !alreadyPlayed && !reduceMotion

private val RingBox = 56.dp
private val RingStroke = 2.dp
private val RingStartRadius = 8.dp
private val RingEndRadius = 26.dp

/**
 * Decorative ring in `primario`: grows once from the center and settles (FastOutSlowInEasing, no bounce, no repeat).
 * [played] survives a rotation (saved state), so a recomposition or a new Activity instance does not replay it; the
 * caller keys this composable to the notice. [onStart] is called each time the animation really starts (test hook).
 */
@Composable
fun ArrivalRing(reduceMotion: Boolean = rememberReduceMotion(), onStart: () -> Unit = {}) {
    val played = rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (arrivalRingShouldPlay(played.value, reduceMotion)) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (arrivalRingShouldPlay(played.value, reduceMotion)) {
            played.value = true
            onStart()
            progress.animateTo(1f, tween(arrivalRingDurationMs(reduceMotion), easing = FastOutSlowInEasing))
        } else {
            played.value = true
            progress.snapTo(1f)
        }
    }
    val color = FugaTheme.colors.primario
    Box(Modifier.size(RingBox).testTag(ARRIVAL_RING_TAG).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(RingBox)) {
            val p = progress.value
            val radius = RingStartRadius.toPx() + (RingEndRadius.toPx() - RingStartRadius.toPx()) * p
            drawCircle(color, radius, style = Stroke(width = RingStroke.toPx()))
        }
        Icon(FugaIcons.ArrivalRing, contentDescription = null, tint = color)
    }
}
