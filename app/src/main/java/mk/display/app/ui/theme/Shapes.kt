package mk.display.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * A fully rounded shape, for anything that reads as a button or a tag: the
 * primary actions, the filter chips, the search field, the segmented controls
 * and the price badges.
 *
 * A percentage rather than a fixed radius, so the ends stay semicircular
 * whatever the height. A fixed 24.dp would look square on a tall chip and
 * clipped on a short one.
 */
val Pill = RoundedCornerShape(percent = 50)

/** Cards and sheets. Large enough to read as modern, not so large it wastes the corner. */
val CardShape = RoundedCornerShape(18.dp)

/** The tinted plate a product photograph sits on inside a card. */
val PlateShape = RoundedCornerShape(14.dp)

val DisplayMkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = CardShape,
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
