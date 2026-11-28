package com.fuga.app.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Shape hierarchy of the visual direction (section 5, task 19.3), not one radius for everything:
 * chips 12 dp (`extraSmall`), text fields 16 dp (`small`), base surface 20 dp (`medium`), Intention surface, dialogs and
 * sheets 28 dp (`large` and `extraLarge`, the latter is what Material dialogs read). Buttons are pills (Material's
 * default for `Button`). There are no shadows: depth is tonal.
 */
val FugaShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
