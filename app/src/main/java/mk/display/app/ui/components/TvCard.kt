package mk.display.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import mk.display.app.R
import mk.display.app.data.remote.Network
import mk.display.app.data.remote.StoreOffer
import mk.display.app.data.remote.TvDto
import mk.display.app.ui.theme.CanvasDim
import mk.display.app.ui.theme.CardShape
import mk.display.app.ui.theme.Discount
import mk.display.app.ui.theme.DiscountSurface
import mk.display.app.ui.theme.Indigo
import mk.display.app.ui.theme.IndigoSurface
import mk.display.app.ui.theme.InkMuted
import mk.display.app.ui.theme.Pill
import mk.display.app.ui.theme.PlateShape
import mk.display.app.util.discountPercent
import mk.display.app.util.formatPrice

/** The cheapest offer that is actually in stock, which is the price to show. */
fun TvDto.bestOffer(): Pair<String, StoreOffer>? {
    val offers = stores.entries.filter { it.value.price != null }
    val inStock = offers.filter { it.value.inStock }
    val pool = inStock.ifEmpty { offers }
    return pool.minByOrNull { it.value.price ?: Int.MAX_VALUE }
        ?.let { it.key to it.value }
}

@Composable
fun TvCard(
    tv: TvDto,
    isSaved: Boolean,
    inCompare: Boolean,
    onClick: () -> Unit,
    onToggleSaved: () -> Unit,
    onToggleCompare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val offer = tv.bestOffer()
    val discount = discountPercent(offer?.second?.price, offer?.second?.regularPrice)

    /*
     * A soft shadow instead of a hairline border. Thirty of these in a grid,
     * each outlined, turns the screen into a wireframe; a shadow separates the
     * card from the white page without drawing a line around it.
     */
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
    ) {
        Column(Modifier.padding(10.dp)) {
            Box(Modifier.fillMaxWidth()) {
                // Product shots are cut out on white, so they need a plate to sit on.
                AsyncImage(
                    model = Network.absoluteUrl(tv.image ?: offer?.second?.image),
                    contentDescription = "${tv.brand} ${tv.model}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.3f)
                        .clip(PlateShape)
                        .background(CanvasDim)
                        .padding(6.dp),
                )

                // A round button, legible over a photograph of any brightness.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(32.dp)
                        .clip(Pill)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable(onClick = onToggleSaved),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark
                        else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(
                            if (isSaved) R.string.saved else R.string.save
                        ),
                        tint = if (isSaved) Indigo else InkMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }

                if (discount != null) {
                    DiscountPill(
                        percent = discount,
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                    )
                }
            }

            Text(
                text = tv.brand.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = InkMuted,
                modifier = Modifier.padding(top = 10.dp),
            )

            Text(
                text = tv.model,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                tv.technology?.let { SpecChip(it) }
                tv.size?.let { SpecChip(stringResource(R.string.inches, it)) }
            }

            if (offer != null) {
                Text(
                    text = stringResource(R.string.price_denar, formatPrice(offer.second.price)),
                    style = MaterialTheme.typography.titleMedium,
                    color = Indigo,
                    modifier = Modifier.padding(top = 10.dp),
                )

                if (discount != null) {
                    Text(
                        text = stringResource(
                            R.string.price_denar,
                            formatPrice(offer.second.regularPrice)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        textDecoration = TextDecoration.LineThrough,
                    )
                }

                Text(
                    text = offer.first,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .padding(top = 10.dp)
                    .clip(Pill)
                    .background(if (inCompare) IndigoSurface else CanvasDim)
                    .clickable(onClick = onToggleCompare)
                    .padding(horizontal = 11.dp, vertical = 7.dp),
            ) {
                Icon(
                    imageVector = if (inCompare) Icons.Outlined.Check else Icons.Outlined.Add,
                    contentDescription = null,
                    tint = if (inCompare) Indigo else InkMuted,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(
                        if (inCompare) R.string.in_compare else R.string.add_to_compare
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (inCompare) Indigo else InkMuted,
                )
            }
        }
    }
}

@Composable
fun DiscountPill(percent: Int, modifier: Modifier = Modifier) {
    Text(
        text = "-$percent%",
        style = MaterialTheme.typography.labelSmall,
        color = Discount,
        modifier = modifier
            .clip(Pill)
            .background(DiscountSurface)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
