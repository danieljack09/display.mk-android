package mk.display.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import mk.display.app.data.remote.TvDto
import mk.display.app.ui.theme.Discount
import mk.display.app.ui.theme.Hairline
import mk.display.app.ui.theme.Indigo
import mk.display.app.ui.theme.InkMuted
import mk.display.app.util.discountPercent
import mk.display.app.util.formatPrice

/** The cheapest offer that is actually in stock, which is the price to show. */
fun TvDto.bestOffer(): Pair<String, mk.display.app.data.remote.StoreOffer>? {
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

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Hairline, RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Box(Modifier.fillMaxWidth()) {
            AsyncImage(
                model = Network.absoluteUrl(tv.image ?: offer?.second?.image),
                contentDescription = "${tv.brand} ${tv.model}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.35f),
            )

            IconButton(
                onClick = onToggleSaved,
                modifier = Modifier.align(Alignment.TopEnd).size(32.dp),
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(
                        if (isSaved) R.string.saved else R.string.save
                    ),
                    tint = if (isSaved) Indigo else InkMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Text(
            text = tv.brand.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = InkMuted,
            modifier = Modifier.padding(top = 6.dp),
        )

        Text(
            text = tv.model,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 4.dp),
        ) {
            tv.technology?.let { SpecChip(it) }
            tv.size?.let { SpecChip(stringResource(R.string.inches, it)) }
            tv.resolution?.let { SpecChip(it) }
        }

        if (offer != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.price_denar, formatPrice(offer.second.price)),
                    style = MaterialTheme.typography.titleMedium,
                    color = Indigo,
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
                    Text(
                        text = "-$discount%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Discount,
                    )
                }
            }

            Text(
                text = offer.first,
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clickable(onClick = onToggleCompare),
        ) {
            Icon(
                imageVector = if (inCompare) Icons.Outlined.Check else Icons.Outlined.Add,
                contentDescription = null,
                tint = if (inCompare) Indigo else InkMuted,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(
                    if (inCompare) R.string.in_compare else R.string.add_to_compare
                ),
                style = MaterialTheme.typography.labelMedium,
                color = if (inCompare) Indigo else InkMuted,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}
