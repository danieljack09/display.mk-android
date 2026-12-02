package mk.display.app.ui.detail

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import mk.display.app.R
import mk.display.app.data.remote.Network
import mk.display.app.data.remote.StoreOffer
import mk.display.app.ui.LocalCompareStore
import mk.display.app.ui.components.DiscountPill
import mk.display.app.ui.components.ErrorState
import mk.display.app.ui.components.LoadingState
import mk.display.app.ui.components.OfflineNotice
import mk.display.app.ui.components.OutlinedPill
import mk.display.app.ui.components.PillButton
import mk.display.app.ui.components.SpecChip
import mk.display.app.ui.repositoryViewModel
import mk.display.app.ui.theme.CanvasDim
import mk.display.app.ui.theme.CardShape
import mk.display.app.ui.theme.Hairline
import mk.display.app.ui.theme.Indigo
import mk.display.app.ui.theme.InStock
import mk.display.app.ui.theme.InkMuted
import mk.display.app.ui.theme.Pill
import mk.display.app.ui.theme.PlateShape
import mk.display.app.util.discountPercent
import mk.display.app.util.formatPrice

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    brand: String,
    model: String,
    onBack: () -> Unit,
) {
    val viewModel = repositoryViewModel("detail:$brand/$model") {
        DetailViewModel(it, brand, model)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val compareStore = LocalCompareStore.current
    val context = LocalContext.current

    /*
     * Надворешниот Scaffold во DisplayMkApp веќе го одмести системскиот раб и
     * долната лента. Modifier.padding не ги троши тие рабови, па овој Scaffold
     * инаку ги брои по втор пат — од тука празнината под последната картичка.
     */
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "${state.tv?.brand ?: brand} ${state.tv?.model ?: model}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    if (state.tv != null) {
                        IconButton(onClick = viewModel::toggleSaved) {
                            Icon(
                                imageVector = if (state.isSaved) Icons.Filled.Bookmark
                                else Icons.Outlined.BookmarkBorder,
                                contentDescription = stringResource(
                                    if (state.isSaved) R.string.saved else R.string.save
                                ),
                                tint = if (state.isSaved) Indigo else InkMuted,
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        val tv = state.tv

        when {
            state.loading && tv == null -> LoadingState(Modifier.padding(padding))

            state.error != null && tv == null -> ErrorState(
                message = stringResource(
                    when (state.error) {
                        DetailError.NOT_FOUND -> R.string.error_not_found
                        DetailError.NETWORK -> R.string.error_network
                        else -> R.string.error_generic
                    }
                ),
                onRetry = if (state.error != DetailError.NOT_FOUND) viewModel::load else null,
                modifier = Modifier.padding(padding),
            )

            tv != null -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            ) {
                if (state.fromCache) item { OfflineNotice() }

                item {
                    AsyncImage(
                        model = Network.absoluteUrl(tv.image),
                        contentDescription = "${tv.brand} ${tv.model}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .aspectRatio(1.35f)
                            .clip(PlateShape)
                            .background(CanvasDim)
                            .padding(16.dp),
                    )
                }

                item {
                    Column(Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = tv.brand.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = InkMuted,
                        )
                        Text(text = tv.model, style = MaterialTheme.typography.headlineSmall)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            tv.technology?.let { SpecChip(it) }
                            tv.size?.let { SpecChip("$it\"") }
                            tv.resolution?.let { SpecChip(it) }
                            tv.refreshRate?.let { SpecChip("$it Hz") }
                        }

                        val inCompare = compareStore.contains(tv.id)
                        OutlinedPill(
                            text = stringResource(
                                if (inCompare) R.string.in_compare else R.string.add_to_compare
                            ),
                            selected = inCompare,
                            onClick = { compareStore.toggle(tv.id) },
                            leading = {
                                Icon(
                                    if (inCompare) Icons.Outlined.Check
                                    else Icons.AutoMirrored.Outlined.CompareArrows,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            modifier = Modifier.padding(top = 14.dp),
                        )
                    }
                }

                // Where to buy, cheapest first: the reason someone opens this page.
                item {
                    Text(
                        text = stringResource(R.string.where_to_buy),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 8.dp),
                    )
                }

                val offers = tv.stores.entries
                    .filter { it.value.price != null }
                    .sortedBy { it.value.price }

                items(offers.size) { index ->
                    val (store, offer) = offers[index].toPair()
                    OfferRow(
                        store = store,
                        offer = offer,
                        onOpen = {
                            Network.storeUrl(store, offer)?.let { url ->
                                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                            }
                        },
                    )
                }

                /*
                 * One rounded panel per spec group, instead of a long run of
                 * divider lines. Five groups of hairlines read as a table; five
                 * panels read as five things.
                 */
                tv.specGroups().forEach { group ->
                    item {
                        Text(
                            text = stringResource(group.titleRes),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 8.dp),
                        )
                        Surface(
                            shape = CardShape,
                            color = CanvasDim,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        ) {
                            Column(Modifier.padding(vertical = 4.dp)) {
                                group.rows.forEach { row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stringResource(row.labelRes),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkMuted,
                                        )
                                        Text(
                                            text = row.value
                                                ?: row.valueRes?.let { stringResource(it) }
                                                ?: stringResource(R.string.value_unknown),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferRow(store: String, offer: StoreOffer, onOpen: () -> Unit) {
    val discount = discountPercent(offer.price, offer.regularPrice)
    val hasLink = Network.storeUrl(store, offer) != null

    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(text = store, style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(
                    if (offer.inStock) R.string.in_stock else R.string.out_of_stock
                ),
                style = MaterialTheme.typography.labelMedium,
                color = if (offer.inStock) InStock else InkMuted,
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = stringResource(R.string.price_denar, formatPrice(offer.price)),
                style = MaterialTheme.typography.titleMedium,
                color = Indigo,
            )
            if (discount != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(
                            R.string.price_denar,
                            formatPrice(offer.regularPrice)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        textDecoration = TextDecoration.LineThrough,
                    )
                    DiscountPill(percent = discount, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }

        if (hasLink) {
            PillButton(
                text = stringResource(R.string.open_store),
                onClick = onOpen,
                leading = {
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
        }
    }
    }
}
