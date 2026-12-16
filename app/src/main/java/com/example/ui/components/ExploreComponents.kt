package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.Hardware
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CityDatasets
import com.example.domain.GeoPricingEngine
import com.example.model.CityId
import com.example.model.ContextualFactor
import com.example.model.ServiceCategory
import com.example.model.ServiceProvider
import com.example.model.TrustBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveEmeraldContainer
import com.example.ui.theme.OpenDataPurple
import com.example.ui.theme.OpenDataPurpleContainer
import com.example.ui.theme.RatingGold
import com.example.ui.theme.SurgeAmber
import com.example.ui.theme.SurgeAmberContainer
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueContainer
import com.example.viewmodel.AiUiState
import com.example.viewmodel.FilterState

fun categoryIcon(category: ServiceCategory): ImageVector = when (category) {
    ServiceCategory.ALMACEN -> Icons.Rounded.Storefront
    ServiceCategory.PANADERIA -> Icons.Rounded.BakeryDining
    ServiceCategory.VERDULERIA -> Icons.Rounded.Eco
    ServiceCategory.FERRETERIA -> Icons.Rounded.Hardware
    ServiceCategory.FLETE -> Icons.Rounded.LocalShipping
    ServiceCategory.PLOMERIA -> Icons.Rounded.Plumbing
    ServiceCategory.ELECTRICIDAD -> Icons.Rounded.Bolt
    ServiceCategory.CERRAJERIA -> Icons.Rounded.Key
    ServiceCategory.LIMPIEZA -> Icons.Rounded.CleaningServices
    ServiceCategory.PINTURA -> Icons.Rounded.FormatPaint
    ServiceCategory.AIRE_ACONDICIONADO -> Icons.Rounded.AcUnit
    ServiceCategory.JARDINERIA -> Icons.Rounded.Park
}

@Composable
fun CityHeroHeader(
    selectedCity: CityId,
    userDisplayName: String,
    onSelectCity: (CityId) -> Unit,
    onSignOut: () -> Unit
) {
    val bannerRes = if (selectedCity == CityId.BUENOS_AIRES) {
        R.drawable.img_hero_buenos_aires_1797431267023
    } else {
        R.drawable.img_hero_madrid_1797431267611
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp)
        ) {
            Image(
                painter = painterResource(id = bannerRes),
                contentDescription = "Vista barrial de ${selectedCity.displayName}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF14110F).copy(alpha = 0.64f),
                                Color(0xFF14110F).copy(alpha = 0.36f),
                                Color(0xFF14110F).copy(alpha = 0.86f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Vuelta Manzana",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Hola, ${userDisplayName.substringBefore(" ").ifBlank { "vecino" }} · Comprá local",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Cerrar sesión",
                                tint = Color.White
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = selectedCity.greetingTagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.94f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CityId.entries.forEach { city ->
                            val isSelected = city == selectedCity
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.White.copy(alpha = 0.22f)
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { onSelectCity(city) }
                                    .testTag("city_chip_${city.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${city.displayName} · ${city.currencyCode}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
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

@Composable
fun DailyOffersCarousel(
    offersProviders: List<ServiceProvider>,
    onOpenDetail: (ServiceProvider) -> Unit
) {
    if (offersProviders.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocalOffer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Ofertas de hoy en la manzana",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${offersProviders.size} activas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(offersProviders, key = { "offer_${it.id}" }) { shop ->
                Card(
                    modifier = Modifier
                        .width(248.dp)
                        .clickable { onOpenDetail(shop) }
                        .testTag("daily_offer_card_${shop.id}"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.2.dp, shop.category.accentColor.copy(alpha = 0.45f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = shop.category.accentColor
                            ) {
                                Text(
                                    text = shop.dailyOfferDiscount ?: "OFERTA HOY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = shop.neighborhood,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = shop.dailyOfferTitle.orEmpty(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(shop.category),
                                    contentDescription = null,
                                    tint = shop.category.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = shop.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = GeoPricingEngine.formatPrice(shop.basePrice, shop.cityId),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContextualFactorsBanner(
    activeFactors: Set<ContextualFactor>,
    onToggleFactor: (ContextualFactor) -> Unit
) {
    val totalMultiplier = activeFactors.fold(1.0) { acc, f -> acc * f.priceMultiplier }
    val pctBoost = ((totalMultiplier - 1.0) * 100).toInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = SurgeAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Factores en tiempo real (fletes y envíos)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (pctBoost > 0) SurgeAmberContainer else LiveEmeraldContainer
            ) {
                Text(
                    text = if (pctBoost > 0) "Índice +$pctBoost%" else "Base 1.0x",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pctBoost > 0) Color(0xFF92400E) else Color(0xFF065F46),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ContextualFactor.entries) { factor ->
                val active = factor in activeFactors
                FilterChip(
                    selected = active,
                    onClick = { onToggleFactor(factor) },
                    label = { Text(factor.shortBadge, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("factor_chip_${factor.name.lowercase()}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SurgeAmberContainer,
                        selectedLabelColor = Color(0xFF78350F)
                    )
                )
            }
        }
    }
}

@Composable
fun AiAssistantSearchBar(
    cityId: CityId,
    aiState: AiUiState,
    onAskAi: (String) -> Unit,
    onDismissAi: () -> Unit
) {
    var query by rememberSaveable(cityId) { mutableStateOf("") }
    val samplePrompts = if (cityId == CityId.BUENOS_AIRES) {
        listOf(
            "Panadería con ofertas hoy en Palermo",
            "Verdulería orgánica en Caballito",
            "Flete de Palermo a Caballito con heladera"
        )
    } else {
        listOf(
            "Panadería artesanal en Malasaña",
            "Frutería de barrio en Chamberí",
            "Porte de Malasaña a Retiro con sofá hoy"
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Asistente Vuelta Manzana",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = if (cityId == CityId.BUENOS_AIRES) {
                                "Ej: Panadería en Palermo o flete a Belgrano..."
                            } else {
                                "Ej: Frutería en Chamberí o porte a Retiro..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank()) onAskAi(query)
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_assistant_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    IconButton(
                        onClick = { if (query.isNotBlank()) onAskAi(query) },
                        enabled = aiState !is AiUiState.Loading && query.isNotBlank(),
                        modifier = Modifier.testTag("ai_assistant_send_button")
                    ) {
                        if (aiState is AiUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Consultar asistente barrial",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            LazyRow(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(samplePrompts) { sample ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable {
                                query = sample
                                onAskAi(sample)
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = aiState is AiUiState.Success || aiState is AiUiState.Error) {
                Spacer(modifier = Modifier.height(10.dp))
                when (aiState) {
                    is AiUiState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = aiState.intent.confidenceNote,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = aiState.intent.assistantReply,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(onClick = onDismissAi) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Cerrar sugerencia",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    is AiUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = aiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onDismissAi) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Cerrar error",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
fun CategoryAndFilterRow(
    cityId: CityId,
    filters: FilterState,
    onSelectCategory: (ServiceCategory?) -> Unit,
    onToggleAvailableNow: () -> Unit,
    onToggleOffersToday: () -> Unit,
    onToggleOpenData: () -> Unit,
    onClearAll: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filters.selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("Todos") },
                    modifier = Modifier.testTag("cat_chip_all")
                )
            }
            items(ServiceCategory.entries) { cat ->
                FilterChip(
                    selected = filters.selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    leadingIcon = {
                        Icon(
                            imageVector = categoryIcon(cat),
                            contentDescription = null,
                            tint = if (filters.selectedCategory == cat) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                cat.accentColor
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(cat.labelFor(cityId)) },
                    modifier = Modifier.testTag("cat_chip_${cat.name.lowercase()}")
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = filters.onlyOffersToday,
                    onClick = onToggleOffersToday,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Ofertas hoy") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SurgeAmberContainer,
                        selectedLabelColor = Color(0xFF78350F)
                    ),
                    modifier = Modifier.testTag("filter_offers_today")
                )
            }
            item {
                FilterChip(
                    selected = filters.onlyAvailableNow,
                    onClick = onToggleAvailableNow,
                    label = { Text("Abierto ahora") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = LiveEmeraldContainer,
                        selectedLabelColor = Color(0xFF065F46)
                    ),
                    modifier = Modifier.testTag("filter_available_now")
                )
            }
            item {
                FilterChip(
                    selected = filters.onlyOpenData,
                    onClick = onToggleOpenData,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(cityId.openDataPortalName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OpenDataPurpleContainer,
                        selectedLabelColor = OpenDataPurple
                    ),
                    modifier = Modifier.testTag("filter_open_data")
                )
            }
            if (filters.selectedCategory != null ||
                filters.onlyAvailableNow ||
                filters.onlyOffersToday ||
                filters.onlyOpenData ||
                filters.selectedModality != null
            ) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = onClearAll,
                        label = { Text("Limpiar filtros") },
                        modifier = Modifier.testTag("filter_clear_all")
                    )
                }
            }
        }
    }
}

@Composable
fun ProviderCard(
    provider: ServiceProvider,
    originNeighborhoodName: String,
    onOpenDetail: () -> Unit,
    onOpenQuote: () -> Unit
) {
    val originGeo = CityDatasets.findNeighborhood(provider.cityId, originNeighborhoodName)
    val distanceKm = originGeo?.let {
        GeoPricingEngine.roadDistanceKm(it.lat, it.lng, provider.lat, provider.lng)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onOpenDetail() }
            .testTag("provider_card_${provider.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(provider.category.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(provider.category),
                        contentDescription = provider.category.labelFor(provider.cityId),
                        tint = provider.category.accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = provider.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (TrustBadge.VERIFIED_ID in provider.badges) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Verificado",
                                tint = VerifiedBlue,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = provider.tradeHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = GeoPricingEngine.formatPrice(provider.basePrice, provider.cityId),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when {
                            provider.category.isLocalShop -> "combo / ref."
                            provider.perKmRate > 0 -> "base + km"
                            else -> "visita base"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Daily Flash Offer Ribbon
            if (!provider.dailyOfferTitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurgeAmberContainer.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = Color(0xFF92400E),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = buildString {
                                if (!provider.dailyOfferDiscount.isNullOrBlank()) {
                                    append("${provider.dailyOfferDiscount} · ")
                                }
                                append(provider.dailyOfferTitle)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF78350F),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (provider.availableNow) LiveEmeraldContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (provider.availableNow) "● Abierto · ${provider.hoursLabel()}" else "Turno programado",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (provider.availableNow) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (provider.openDataListing) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OpenDataPurpleContainer
                    ) {
                        Text(
                            text = "Datos Abiertos",
                            style = MaterialTheme.typography.labelSmall,
                            color = OpenDataPurple,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else if (provider.claimedByUser) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VerifiedBlueContainer
                    ) {
                        Text(
                            text = "Tu local",
                            style = MaterialTheme.typography.labelSmall,
                            color = VerifiedBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = RatingGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${provider.rating} (${provider.reviewCount})",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = buildString {
                        append(provider.neighborhood)
                        if (distanceKm != null) append(" · a ${GeoPricingEngine.formatKm(distanceKm)}")
                        append(" · Resp. ~${provider.responseMinutes} min")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!provider.firstPurchaseCoupon.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ConfirmationNumber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Cupón vecinos: ${provider.firstPurchaseCoupon}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenDetail,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_btn_${provider.id}"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (provider.category.isLocalShop) "Ver local" else "Ver perfil")
                }
                Button(
                    onClick = onOpenQuote,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("quote_btn_${provider.id}"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        when {
                            provider.category.isLocalShop -> "Pedir / Reservar"
                            provider.category == ServiceCategory.FLETE -> "Cotizar flete"
                            else -> "Cotizar servicio"
                        }
                    )
                }
            }
        }
    }
}
