package com.fuga.app.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.fuga.app.R

/**
 * Typography of the official visual direction (task 19.1, D27). Fonts are packaged in `res/font`
 * (SIL OFL 1.1, see docs/fonts.md); nothing is downloaded.
 *
 * Figtree is the voice of the app. Fraunces (static instance) is the voice of the person: only their
 * Intentions and the names of Spaces they named.
 */
val FigtreeFamily = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
)

val FrauncesFamily = FontFamily(Font(R.font.fraunces_soft_regular, FontWeight.Normal))

private val NoTracking: TextUnit = 0.sp

private fun figtree(size: Int, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = FigtreeFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = NoTracking,
)

private fun fraunces(size: Int, line: Int) = TextStyle(
    fontFamily = FrauncesFamily,
    fontWeight = FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = NoTracking,
)

/** The scale of `design.md` (Typography) and the visual direction, section 4. */
@Immutable
class FugaTextStyles(
    /** Fraunces 30/40: the protagonist Intention (Home, Invitation, Arrival). Person-written text only. */
    val intencionDisplay: TextStyle = fraunces(30, 40),
    /** Fraunces 22/30: Intentions in lists, and Space names the person wrote. Person-written text only. */
    val intencionMedia: TextStyle = fraunces(22, 30),
    val tituloPantalla: TextStyle = figtree(28, 34, FontWeight.SemiBold),
    val tituloSeccion: TextStyle = figtree(18, 24, FontWeight.SemiBold),
    val cuerpo: TextStyle = figtree(16, 24, FontWeight.Normal),
    val cuerpoSuave: TextStyle = figtree(15, 22, FontWeight.Normal),
    val etiqueta: TextStyle = figtree(15, 20, FontWeight.SemiBold),
    val nota: TextStyle = figtree(13, 18, FontWeight.Normal),
)

val FugaTextStylesDefault = FugaTextStyles()

val LocalFugaTextStyles = staticCompositionLocalOf { FugaTextStylesDefault }

/** Access to the Fraunces styles: `MaterialTheme.fugaText.intencionDisplay`. Use them for person-written text only. */
val MaterialTheme.fugaText: FugaTextStyles
    @Composable get() = LocalFugaTextStyles.current

/**
 * Material typography with the Figtree styles mapped in, so standard components inherit them.
 * Roles not in the scale keep the Material sizes but use Figtree.
 */
internal fun fugaMaterialTypography(styles: FugaTextStyles = FugaTextStylesDefault): Typography {
    val base = Typography()
    fun TextStyle.figtreeOnly() = copy(fontFamily = FigtreeFamily)
    return base.copy(
        displayLarge = base.displayLarge.figtreeOnly(),
        displayMedium = base.displayMedium.figtreeOnly(),
        displaySmall = base.displaySmall.figtreeOnly(),
        headlineLarge = base.headlineLarge.figtreeOnly(),
        headlineMedium = base.headlineMedium.figtreeOnly(),
        headlineSmall = base.headlineSmall.figtreeOnly(),
        titleLarge = styles.tituloPantalla,
        titleMedium = styles.tituloSeccion,
        titleSmall = base.titleSmall.figtreeOnly(),
        bodyLarge = styles.cuerpo,
        bodyMedium = styles.cuerpoSuave,
        bodySmall = styles.nota,
        labelLarge = styles.etiqueta,
        labelMedium = base.labelMedium.figtreeOnly(),
        labelSmall = base.labelSmall.figtreeOnly(),
    )
}
