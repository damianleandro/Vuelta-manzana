package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.GeoPricingEngine
import com.example.model.BookingRecord
import com.example.model.BookingStatus
import com.example.model.CityId
import com.example.model.ServiceCategory
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LiveEmeraldContainer
import com.example.ui.theme.SurgeAmber
import com.example.ui.theme.SurgeAmberContainer
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VerifiedBlueContainer
import com.example.viewmodel.CloudListState
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun BookingsScreen(
    bookingsState: CloudListState<List<BookingRecord>>,
    onAdvanceStatus: (BookingRecord, BookingStatus) -> Unit,
    onDeleteBooking: (String) -> Unit,
    onLeaveReview: (BookingRecord) -> Unit,
    onExploreClick: () -> Unit
) {
    when (bookingsState) {
        is CloudListState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is CloudListState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = bookingsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }

        is CloudListState.Success -> {
            val bookings = bookingsState.data
            if (bookings.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = "Todavía no tenés pedidos",
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Cuando encargues en un comercio de la manzana o cotices un flete, vas a ver el seguimiento y comprobante acá.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onExploreClick,
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("bookings_empty_explore_btn"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Explorar comercios cercanos")
                        }
                    }
                }
            } else {
                val activeCount = bookings.count {
                    val s = BookingStatus.fromRaw(it.status)
                    s == BookingStatus.CONFIRMED || s == BookingStatus.IN_PROGRESS
                }
                val doneCount = bookings.count {
                    BookingStatus.fromRaw(it.status) == BookingStatus.COMPLETED
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Mis pedidos y reservas",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SummaryTile("Total", "${bookings.size}", Modifier.weight(1f))
                                SummaryTile("Activos", "$activeCount", Modifier.weight(1f))
                                SummaryTile("Finalizados", "$doneCount", Modifier.weight(1f))
                            }
                        }
                    }

                    items(bookings, key = { it.id }) { booking ->
                        BookingCard(
                            booking = booking,
                            onAdvanceStatus = { target -> onAdvanceStatus(booking, target) },
                            onLeaveReview = { onLeaveReview(booking) },
                            onDelete = { onDeleteBooking(booking.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BookingCard(
    booking: BookingRecord,
    onAdvanceStatus: (BookingStatus) -> Unit,
    onLeaveReview: () -> Unit,
    onDelete: () -> Unit
) {
    val status = BookingStatus.fromRaw(booking.status)
    val city = CityId.fromRaw(booking.cityId)
    val category = ServiceCategory.fromRaw(booking.category) ?: ServiceCategory.ALMACEN
    val isTerminal = status == BookingStatus.COMPLETED || status == BookingStatus.CANCELLED

    val (badgeBg, badgeFg) = when (status) {
        BookingStatus.CONFIRMED -> VerifiedBlueContainer to VerifiedBlue
        BookingStatus.IN_PROGRESS -> SurgeAmberContainer to SurgeAmber
        BookingStatus.COMPLETED -> LiveEmeraldContainer to LiveEmerald
        BookingStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    val displayTimestamp = booking.updatedAt ?: booking.createdAt ?: Timestamp.now()
    val dateStr = SimpleDateFormat("dd MMM · HH:mm", Locale("es")).format(displayTimestamp.toDate())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_card_${booking.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_booking_${booking.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar pedido",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.providerName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${category.labelFor(city)} · ${city.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = GeoPricingEngine.formatPrice(booking.totalPrice, booking.currencyCode),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            val routeLine = if (!booking.destinationNeighborhood.isNullOrBlank()) {
                "${booking.originNeighborhood} → ${booking.destinationNeighborhood} (${GeoPricingEngine.formatKm(booking.distanceKm)} · ~${booking.estimatedMinutes} min)"
            } else {
                "Barrio: ${booking.originNeighborhood} (~${booking.estimatedMinutes} min)"
            }
            Text(
                text = routeLine,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = booking.breakdownSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!booking.notes.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nota: ${booking.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (!isTerminal) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (status == BookingStatus.CONFIRMED) {
                        FilledTonalButton(
                            onClick = { onAdvanceStatus(BookingStatus.IN_PROGRESS) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("booking_progress_${booking.id}"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("En camino")
                        }
                    }
                    Button(
                        onClick = { onAdvanceStatus(BookingStatus.COMPLETED) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("booking_complete_${booking.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Finalizar")
                    }
                    OutlinedButton(
                        onClick = { onAdvanceStatus(BookingStatus.CANCELLED) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("booking_cancel_${booking.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancelar")
                    }
                }
            } else if (status == BookingStatus.COMPLETED) {
                FilledTonalButton(
                    onClick = onLeaveReview,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("booking_review_${booking.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Calificar y recomendar comercio")
                }
            }
        }
    }
}
