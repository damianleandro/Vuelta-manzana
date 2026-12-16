package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CityDatasets
import com.example.domain.GeoPricingEngine
import com.example.model.ContextualFactor
import com.example.model.NeighborReviewRecord
import com.example.model.ServiceCategory
import com.example.model.ServiceModality
import com.example.model.ServiceProvider
import com.example.model.VehicleType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveEmeraldContainer
import com.example.ui.theme.RatingGold
import com.example.ui.theme.SurgeAmberContainer
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.WhatsAppGreen
import com.example.viewmodel.QuoteSheetDraft

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProviderDetailSheet(
    provider: ServiceProvider,
    reviews: List<NeighborReviewRecord>,
    onDismiss: () -> Unit,
    onOpenQuote: (ServiceProvider) -> Unit,
    onWhatsAppClick: (ServiceProvider) -> Unit,
    onLeaveReview: (ServiceProvider) -> Unit,
    onJumpToClaim: (ServiceProvider) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(provider.category.accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(provider.category),
                        contentDescription = null,
                        tint = provider.category.accentColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = provider.name,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${provider.category.labelFor(provider.cityId)} · ${provider.neighborhood}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Opening Hours + Live Status Bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (provider.availableNow) LiveEmeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (provider.availableNow) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (provider.availableNow) "Abierto / Disponible ahora" else "Atención programada",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (provider.availableNow) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = provider.hoursLabel(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (provider.availableNow) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Daily Flash Offer Banner
            if (!provider.dailyOfferTitle.isNullOrBlank()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurgeAmberContainer),
                    border = BorderStroke(1.dp, Color(0xFFD97706).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = Color(0xFF92400E),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = provider.dailyOfferDiscount ?: "OFERTA DE HOY EN LA MANZANA",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                text = provider.dailyOfferTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF78350F),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // First Purchase Coupon Pill
            if (!provider.firstPurchaseCoupon.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ConfirmationNumber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Cupón de bienvenida vecinal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = provider.firstPurchaseCoupon,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricPill(
                    title = "${provider.rating} ★",
                    subtitle = "${provider.reviewCount} reseñas",
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    title = "${provider.completedJobs}",
                    subtitle = if (provider.category.isLocalShop) "pedidos" else "trabajos",
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    title = "~${provider.responseMinutes} min",
                    subtitle = "respuesta",
                    modifier = Modifier.weight(1f)
                )
            }

            if (provider.badges.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    provider.badges.forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = VerifiedBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(badge.label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Featured Products Catalog (for local shops or specialties)
            if (provider.featuredProducts.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = provider.category.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Destacados del mostrador",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        provider.featuredProducts.forEach { product ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "•",
                                    color = provider.category.accentColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    text = product,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (provider.category.isLocalShop) "Sobre el comercio" else "Sobre el servicio",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = provider.bio.ifBlank { provider.tradeHeadline },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (provider.whatsappHandle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "WhatsApp directo: ${provider.whatsappHandle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = WhatsAppGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Neighbor Reviews Section
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.RateReview,
                                contentDescription = null,
                                tint = RatingGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reseñas de vecinos",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        TextButton(
                            onClick = { onLeaveReview(provider) },
                            modifier = Modifier.testTag("detail_leave_review_btn")
                        ) {
                            Text("Dejar reseña")
                        }
                    }

                    if (reviews.isEmpty()) {
                        Text(
                            text = "Sé el primer vecino en recomendar este comercio en la comunidad.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        reviews.take(3).forEach { review ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = review.authorName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = RatingGold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(
                                                text = "${review.rating}.0",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                    if (review.tags.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            review.tags.forEach { tag ->
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.secondaryContainer
                                                ) {
                                                    Text(
                                                        text = tag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (review.comment.isNotBlank()) {
                                        Text(
                                            text = review.comment,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (provider.category.isLocalShop) "Combo / Ticket referencia" else "Tarifa referencia",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = GeoPricingEngine.formatPrice(provider.basePrice, provider.cityId),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (provider.perKmRate > 0) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Adicional por km",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "+ ${GeoPricingEngine.formatPrice(provider.perKmRate, provider.cityId)}/km",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }

            if (provider.openDataListing) {
                OutlinedButton(
                    onClick = { onJumpToClaim(provider) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("detail_claim_listing_btn"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("¿Sos el dueño? Reclamá esta ficha gratis")
                }
            }

            // Direct WhatsApp CTA
            Button(
                onClick = { onWhatsAppClick(provider) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("detail_whatsapp_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WhatsAppGreen,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (provider.category.isLocalShop) {
                        "Pedir o consultar por WhatsApp"
                    } else {
                        "Escribir directo por WhatsApp"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = { onOpenQuote(provider) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("detail_open_quote_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (provider.category.isLocalShop) {
                        "Encargar / Reservar ahora"
                    } else {
                        "Cotizar y reservar ahora"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MetricPill(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteAndBookingSheet(
    draft: QuoteSheetDraft,
    activeFactors: Set<ContextualFactor>,
    isSaving: Boolean,
    onUpdateDraft: ((QuoteSheetDraft) -> QuoteSheetDraft) -> Unit,
    onDismiss: () -> Unit,
    onWhatsAppQuote: (QuoteSheetDraft, Long, String) -> Unit,
    onConfirmBooking: (QuoteSheetDraft, Double, Int, Long, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val city = draft.provider.cityId
    val neighborhoods = remember(city) { CityDatasets.neighborhoodsFor(city) }
    val isFlete = draft.provider.category == ServiceCategory.FLETE ||
        draft.provider.modality == ServiceModality.POINT_TO_POINT
    val isLocalShop = draft.provider.category.isLocalShop

    val breakdown = remember(draft, activeFactors) {
        GeoPricingEngine.calculateQuote(
            provider = draft.provider,
            originNeighborhoodName = draft.originNeighborhood,
            destinationNeighborhoodName = if (isFlete) draft.destinationNeighborhood else null,
            vehicleType = if (isFlete) draft.vehicleType else null,
            helpersCount = draft.helpersCount,
            urgentMode = draft.urgentMode,
            activeFactors = activeFactors
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = when {
                        isLocalShop -> "Encargo / Reserva barrial"
                        isFlete -> "Cotizador punto a punto"
                        else -> "Presupuesto instantáneo"
                    },
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "${draft.provider.name} · ${draft.provider.category.labelFor(city)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Route / Location summary pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (isFlete) Icons.Rounded.Route else Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = when {
                                    isFlete -> "${draft.originNeighborhood} → ${draft.destinationNeighborhood}"
                                    isLocalShop -> "Retiro / Envío en: ${draft.originNeighborhood}"
                                    else -> "Barrio de visita: ${draft.originNeighborhood}"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${GeoPricingEngine.formatKm(breakdown.distanceKm)} reales · ~${breakdown.estimatedMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Origin neighborhood selector
            Column {
                Text(
                    text = if (isFlete) "Barrio de origen (retiro)" else "Tu barrio",
                    style = MaterialTheme.typography.titleSmall
                )
                LazyRow(
                    contentPadding = PaddingValues(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(neighborhoods) { hood ->
                        FilterChip(
                            selected = draft.originNeighborhood == hood.name,
                            onClick = {
                                onUpdateDraft { it.copy(originNeighborhood = hood.name) }
                            },
                            label = { Text(hood.name) }
                        )
                    }
                }
            }

            // Destination neighborhood selector (only for fletes)
            if (isFlete) {
                Column {
                    Text(
                        text = "Barrio de destino (entrega)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    LazyRow(
                        contentPadding = PaddingValues(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(neighborhoods) { hood ->
                            FilterChip(
                                selected = draft.destinationNeighborhood == hood.name,
                                onClick = {
                                    onUpdateDraft { it.copy(destinationNeighborhood = hood.name) }
                                },
                                label = { Text(hood.name) }
                            )
                        }
                    }
                }

                // Vehicle selector
                Column {
                    Text(
                        text = "Tipo de vehículo",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(VehicleType.entries) { vehicle ->
                            val selected = draft.vehicleType == vehicle
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .width(168.dp)
                                    .clickable {
                                        onUpdateDraft { it.copy(vehicleType = vehicle) }
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = vehicle.label.substringBefore(" ("),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = vehicle.capacityNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Factor ${vehicle.multiplier}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Helpers stepper (48dp IconButton targets)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Ayudantes de carga",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Carga y descarga por piso o ascensor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                onUpdateDraft { it.copy(helpersCount = (it.helpersCount - 1).coerceAtLeast(0)) }
                            },
                            enabled = draft.helpersCount > 0,
                            modifier = Modifier.testTag("helpers_minus_btn")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Quitar ayudante")
                        }
                        Text(
                            text = "${draft.helpersCount}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = {
                                onUpdateDraft { it.copy(helpersCount = (it.helpersCount + 1).coerceAtMost(4)) }
                            },
                            enabled = draft.helpersCount < 4,
                            modifier = Modifier.testTag("helpers_plus_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Sumar ayudante")
                        }
                    }
                }
            }

            // Urgent dispatch toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isLocalShop) "Envío express hoy (+22%)" else "Despacho urgente hoy (+22%)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (isLocalShop) {
                            "Preparación prioritaria y entrega inmediata"
                        } else {
                            "Prioridad inmediata en la agenda del proveedor"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = draft.urgentMode,
                    onCheckedChange = { checked -> onUpdateDraft { it.copy(urgentMode = checked) } },
                    modifier = Modifier.testTag("quote_urgent_switch")
                )
            }

            // Optional notes
            OutlinedTextField(
                value = draft.notes,
                onValueChange = { text -> onUpdateDraft { it.copy(notes = text.take(280)) } },
                label = {
                    Text(
                        if (isLocalShop) {
                            "Detalle de pedido, cupón o horario de retiro"
                        } else {
                            "Aclaraciones (piso, timbre, qué trasladás)"
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quote_notes_input"),
                shape = RoundedCornerShape(14.dp),
                maxLines = 2
            )

            // Transparent Itemized Price Breakdown
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Desglose transparente",
                        style = MaterialTheme.typography.titleSmall
                    )
                    breakdown.lines.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = GeoPricingEngine.formatPrice(item.amount, city),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total estimado cerrado",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = breakdown.activeFactorsSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = GeoPricingEngine.formatPrice(breakdown.totalPrice, city),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Secondary WhatsApp share of quote
            OutlinedButton(
                onClick = { onWhatsAppQuote(draft, breakdown.totalPrice, breakdown.summaryOneLine) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("quote_whatsapp_btn"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, WhatsAppGreen),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppGreen)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Enviar resumen por WhatsApp",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    onConfirmBooking(
                        draft,
                        breakdown.distanceKm,
                        breakdown.estimatedMinutes,
                        breakdown.totalPrice,
                        breakdown.summaryOneLine
                    )
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("confirm_booking_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLocalShop) {
                            "Confirmar pedido · ${GeoPricingEngine.formatPrice(breakdown.totalPrice, city)}"
                        } else {
                            "Confirmar reserva · ${GeoPricingEngine.formatPrice(breakdown.totalPrice, city)}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
