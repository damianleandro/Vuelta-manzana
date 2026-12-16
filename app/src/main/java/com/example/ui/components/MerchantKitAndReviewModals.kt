package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.CityId
import com.example.model.CommunityShopRecord
import com.example.model.REVIEW_QUICK_TAGS
import com.example.model.ServiceCategory
import com.example.model.ServiceProvider
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveEmeraldContainer
import com.example.ui.theme.RatingGold
import com.example.ui.theme.SurgeAmberContainer

const val VUELTA_MANZANA_SHARE_URL =
    "https://ais-pre-7u4gywiyzvantpvgwjlpha-802805044864.us-west2.run.app"

fun openWhatsAppOrder(
    context: Context,
    phoneRaw: String,
    message: String,
    onError: (String) -> Unit
) {
    val digits = phoneRaw.filter { it.isDigit() }
    val encoded = Uri.encode(message)
    val url = if (digits.length >= 8) {
        "https://wa.me/$digits?text=$encoded"
    } else {
        "https://wa.me/?text=$encoded"
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onError("No encontramos WhatsApp o navegador para abrir el chat.")
    }
}

fun shareStorefrontInvite(
    context: Context,
    shop: CommunityShopRecord,
    onError: (String) -> Unit
) {
    val city = CityId.fromRaw(shop.cityId)
    val category = ServiceCategory.fromRaw(shop.category) ?: ServiceCategory.ALMACEN
    val hoursText = if (shop.openHour == 0L && shop.closeHour >= 24L) {
        "Abierto 24 hs"
    } else {
        "${shop.openHour.toString().padStart(2, '0')}:00 a ${shop.closeHour.toString().padStart(2, '0')}:00"
    }
    val text = buildString {
        appendLine("🏘️ ¡Sumate a ${shop.name} en Vuelta Manzana!")
        appendLine("${category.labelFor(city)} en ${shop.neighborhood} (${city.displayName})")
        appendLine("🕒 Horario: $hoursText")
        if (!shop.dailyOfferTitle.isNullOrBlank()) {
            appendLine("🔥 Oferta de hoy: ${shop.dailyOfferTitle}")
        }
        if (!shop.firstPurchaseCoupon.isNullOrBlank()) {
            appendLine("🎟️ Cupón primera compra: ${shop.firstPurchaseCoupon}")
        }
        appendLine()
        append("Encontranos en Vuelta Manzana: $VUELTA_MANZANA_SHARE_URL")
    }
    try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${shop.name} · Vuelta Manzana")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, "Compartir cartel de mostrador").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (_: Exception) {
        onError("No pudimos abrir el menú para compartir.")
    }
}

@Composable
fun StorefrontQrDialog(
    shop: CommunityShopRecord,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val city = CityId.fromRaw(shop.cityId)
    val hoursText = if (shop.openHour == 0L && shop.closeHour >= 24L) {
        "24 hs"
    } else {
        "${shop.openHour.toString().padStart(2, '0')}:00 – ${shop.closeHour.toString().padStart(2, '0')}:00"
    }
    val qrSeed = remember(shop.id, shop.name) {
        "$VUELTA_MANZANA_SHARE_URL?shop=${shop.id}&name=${shop.name}"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.QrCode2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Kit QR de mostrador",
                textAlign = TextAlign.Center
            )
        },
        text = {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "VUELTA MANZANA · COMERCIO LOCAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${shop.neighborhood} · ${city.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(164.dp)
                            .padding(2.dp)
                    ) {
                        DeterministicQrCanvas(
                            payload = qrSeed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .padding(12.dp)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LiveEmeraldContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = Color(0xFF065F46),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = hoursText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF065F46)
                                )
                            }
                        }
                    }

                    if (!shop.dailyOfferTitle.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurgeAmberContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalOffer,
                                    contentDescription = null,
                                    tint = Color(0xFF92400E),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = shop.dailyOfferTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF78350F),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (!shop.firstPurchaseCoupon.isNullOrBlank()) {
                        Text(
                            text = "Cupón vecinos: ${shop.firstPurchaseCoupon}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = "Pegá o compartí este QR en tu vidriera y WhatsApp para que tus vecinos encuentren tus ofertas del día.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onShare,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("share_qr_poster_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Compartir cartel")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
private fun DeterministicQrCanvas(
    payload: String,
    modifier: Modifier = Modifier
) {
    val gridSize = 21
    val matrix = remember(payload) {
        val grid = Array(gridSize) { BooleanArray(gridSize) }

        fun drawFinder(startR: Int, startC: Int) {
            for (r in 0 until 7) {
                for (c in 0 until 7) {
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isCenter = r in 2..4 && c in 2..4
                    grid[startR + r][startC + c] = isBorder || isCenter
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, gridSize - 7)
        drawFinder(gridSize - 7, 0)

        // Timing patterns
        for (i in 8 until gridSize - 8) {
            grid[6][i] = i % 2 == 0
            grid[i][6] = i % 2 == 0
        }

        // Deterministic hash fill for data area
        var hash = payload.hashCode().toLong() and 0xFFFFFFFFL
        if (hash == 0L) hash = 0x5A3C91E7L
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= gridSize - 8
                val inBottomLeft = r >= gridSize - 8 && c < 8
                val onTiming = r == 6 || c == 6
                if (!inTopLeft && !inTopRight && !inBottomLeft && !onTiming) {
                    hash = (hash * 1664525L + 1013904223L) and 0xFFFFFFFFL
                    grid[r][c] = ((hash shr 16) and 1L) == 1L
                }
            }
        }
        grid
    }

    Canvas(modifier = modifier) {
        val cell = size.minDimension / gridSize
        val darkColor = Color(0xFF1A1614)
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (matrix[r][c]) {
                    drawRoundRect(
                        color = darkColor,
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell * 0.94f, cell * 0.94f),
                        cornerRadius = CornerRadius(cell * 0.16f, cell * 0.16f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeighborReviewDialog(
    provider: ServiceProvider,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, tags: List<String>, comment: String) -> Unit
) {
    var selectedRating by remember(provider.id) { mutableIntStateOf(5) }
    var selectedTags by remember(provider.id) { mutableStateOf<Set<String>>(setOf("Atención de 10")) }
    var comment by remember(provider.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Recomendar comercio",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "${provider.name} · ${provider.neighborhood}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 1-5 star selector (guaranteed >= 48.dp touch target via IconButton)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { selectedRating = star },
                            modifier = Modifier.testTag("review_star_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= selectedRating) {
                                    Icons.Rounded.Star
                                } else {
                                    Icons.Outlined.StarOutline
                                },
                                contentDescription = "$star estrellas",
                                tint = if (star <= selectedRating) RatingGold else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "¿Qué destacarías? (hasta 4)",
                    style = MaterialTheme.typography.labelLarge
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    REVIEW_QUICK_TAGS.forEach { tag ->
                        val isSelected = tag in selectedTags
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTags = if (isSelected) {
                                    selectedTags - tag
                                } else if (selectedTags.size < 4) {
                                    selectedTags + tag
                                } else {
                                    selectedTags
                                }
                            },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(260) },
                    label = { Text("Contale a tus vecinos (opcional)") },
                    placeholder = { Text("Ej: Pan recién horneado y excelente atención") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_comment_input"),
                    shape = RoundedCornerShape(14.dp),
                    minLines = 2,
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedRating, selectedTags.toList(), comment.trim()) },
                enabled = !isSaving,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("submit_review_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Publicar reseña")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
