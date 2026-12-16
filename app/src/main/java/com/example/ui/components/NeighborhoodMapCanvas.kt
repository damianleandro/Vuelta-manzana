package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CityDatasets
import com.example.domain.GeoPricingEngine
import com.example.model.CityId
import com.example.model.ContextualFactor
import com.example.model.NeighborhoodGeo
import com.example.model.ServiceProvider
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.RatingGold
import kotlin.math.hypot

@Composable
fun InteractiveNeighborhoodMap(
    cityId: CityId,
    providers: List<ServiceProvider>,
    selectedProviderId: String?,
    originNeighborhoodName: String,
    destinationNeighborhoodName: String,
    activeFactors: Set<ContextualFactor>,
    onSelectProvider: (String?) -> Unit,
    onOpenDetail: (ServiceProvider) -> Unit,
    onOpenQuote: (ServiceProvider) -> Unit,
    modifier: Modifier = Modifier
) {
    var zoom by remember(cityId) { mutableFloatStateOf(1.08f) }
    var panOffset by remember(cityId) { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }

    val neighborhoods = remember(cityId) { CityDatasets.neighborhoodsFor(cityId) }
    val originGeo = remember(cityId, originNeighborhoodName) {
        CityDatasets.findNeighborhood(cityId, originNeighborhoodName) ?: neighborhoods.firstOrNull()
    }
    val destGeo = remember(cityId, destinationNeighborhoodName) {
        CityDatasets.findNeighborhood(cityId, destinationNeighborhoodName)
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_pin_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val selectedProvider = remember(providers, selectedProviderId) {
        providers.firstOrNull { it.id == selectedProviderId }
    }

    LaunchedEffect(cityId) {
        zoom = 1.08f
        panOffset = Offset.Zero
    }

    fun project(lat: Double, lng: Double, size: Size): Offset {
        if (size.width <= 0f || size.height <= 0f) return Offset.Zero
        val normX = ((lng - cityId.centerLng) / cityId.spanLng).toFloat()
        val normY = ((cityId.centerLat - lat) / cityId.spanLat).toFloat()
        val scale = minOf(size.width, size.height) * 0.9f * zoom
        return Offset(
            x = size.width / 2f + normX * scale + panOffset.x,
            y = size.height / 2f + normY * scale + panOffset.y
        )
    }

    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val mapBgColor = if (isDark) Color(0xFF1A1E24) else Color(0xFFF3EFE8)
    val waterColor = if (isDark) Color(0xFF15293B) else Color(0xFFCDE2F0)
    val parkColor = if (isDark) Color(0xFF1C3227) else Color(0xFFD5E8CE)
    val minorRoadColor = if (isDark) Color(0xFF282E36) else Color(0xFFE6DDD2)
    val majorRoadColor = if (isDark) Color(0xFF3E4652) else Color(0xFFFFFFFF)
    val avenueAccent = if (isDark) Color(0xFF564A3B) else Color(0xFFFADBB7)
    val hoodLabelArgb = (if (isDark) Color(0xFFB5ABA0) else Color(0xFF5C5248)).toArgb()
    val priceTextArgb = Color.White.toArgb()
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(mapBgColor)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("interactive_neighborhood_map")
                .pointerInput(cityId) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(0.75f, 2.8f)
                        panOffset = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-650f, 650f),
                            y = (panOffset.y + pan.y).coerceIn(-650f, 650f)
                        )
                    }
                }
                .pointerInput(providers, zoom, panOffset, canvasSize) {
                    detectTapGestures { tapOffset ->
                        var nearest: ServiceProvider? = null
                        var bestDist = 86f
                        for (provider in providers) {
                            val pt = project(provider.lat, provider.lng, canvasSize)
                            val pillCenter = Offset(pt.x, pt.y - 30f)
                            val d = minOf(
                                hypot(tapOffset.x - pt.x, tapOffset.y - pt.y),
                                hypot(tapOffset.x - pillCenter.x, tapOffset.y - pillCenter.y)
                            )
                            if (d < bestDist) {
                                bestDist = d
                                nearest = provider
                            }
                        }
                        onSelectProvider(nearest?.id)
                    }
                }
        ) {
            canvasSize = size

            // 1. Subtle urban city-block grid
            val step = 54f * zoom
            if (step > 14f) {
                var x = (panOffset.x % step)
                while (x < size.width) {
                    drawLine(minorRoadColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.5f)
                    x += step
                }
                var y = (panOffset.y % step)
                while (y < size.height) {
                    drawLine(minorRoadColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                    y += step
                }
            }

            // 2. City-specific water bodies & flagship parks
            if (cityId == CityId.BUENOS_AIRES) {
                // Río de la Plata northeast coastline
                val riverPath = Path().apply {
                    val p1 = project(-34.535, -58.440, size)
                    val p2 = project(-34.565, -58.395, size)
                    val p3 = project(-34.605, -58.352, size)
                    val p4 = project(-34.655, -58.342, size)
                    moveTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    lineTo(p4.x, p4.y)
                    lineTo(size.width + 200f, p4.y)
                    lineTo(size.width + 200f, -200f)
                    lineTo(p1.x, -200f)
                    close()
                }
                drawPath(riverPath, waterColor)

                // Bosques de Palermo & Reserva Ecológica
                val bosques = project(-34.5715, -58.4145, size)
                drawOval(
                    color = parkColor,
                    topLeft = Offset(bosques.x - 52f * zoom, bosques.y - 32f * zoom),
                    size = Size(104f * zoom, 64f * zoom)
                )
                val centenario = project(-34.6066, -58.4357, size)
                drawCircle(parkColor, radius = 24f * zoom, center = centenario)

                // Major Avenues (Av. 9 de Julio, Av. Santa Fe, Av. Corrientes, Av. Rivadavia)
                drawLine(
                    avenueAccent,
                    project(-34.585, -58.381, size),
                    project(-34.632, -58.381, size),
                    strokeWidth = 7f * zoom,
                    cap = StrokeCap.Round
                )
                drawLine(
                    majorRoadColor,
                    project(-34.558, -58.458, size),
                    project(-34.596, -58.378, size),
                    strokeWidth = 5f * zoom,
                    cap = StrokeCap.Round
                )
                drawLine(
                    majorRoadColor,
                    project(-34.603, -58.468, size),
                    project(-34.604, -58.366, size),
                    strokeWidth = 5f * zoom,
                    cap = StrokeCap.Round
                )
                drawLine(
                    majorRoadColor,
                    project(-34.629, -58.472, size),
                    project(-34.608, -58.370, size),
                    strokeWidth = 4.5f * zoom,
                    cap = StrokeCap.Round
                )
            } else {
                // Madrid: Parque del Retiro & Casa de Campo + Río Manzanares
                val retiro = project(40.4153, -3.6844, size)
                drawRoundRect(
                    color = parkColor,
                    topLeft = Offset(retiro.x - 44f * zoom, retiro.y - 48f * zoom),
                    size = Size(88f * zoom, 96f * zoom),
                    cornerRadius = CornerRadius(14f * zoom, 14f * zoom)
                )
                val oeste = project(40.4275, -3.7240, size)
                drawOval(
                    color = parkColor,
                    topLeft = Offset(oeste.x - 36f * zoom, oeste.y - 52f * zoom),
                    size = Size(72f * zoom, 104f * zoom)
                )
                // Río Manzanares
                drawLine(
                    waterColor,
                    project(40.440, -3.736, size),
                    project(40.398, -3.714, size),
                    strokeWidth = 14f * zoom,
                    cap = StrokeCap.Round
                )
                // Paseo de la Castellana, Gran Vía, Calle de Alcalá
                drawLine(
                    avenueAccent,
                    project(40.460, -3.688, size),
                    project(40.408, -3.693, size),
                    strokeWidth = 7f * zoom,
                    cap = StrokeCap.Round
                )
                drawLine(
                    majorRoadColor,
                    project(40.423, -3.713, size),
                    project(40.419, -3.696, size),
                    strokeWidth = 5.5f * zoom,
                    cap = StrokeCap.Round
                )
                drawLine(
                    majorRoadColor,
                    project(40.417, -3.704, size),
                    project(40.426, -3.668, size),
                    strokeWidth = 5f * zoom,
                    cap = StrokeCap.Round
                )
            }

            // 3. Route polyline between Origin and Destination neighborhoods
            if (originGeo != null && destGeo != null && originGeo.id != destGeo.id) {
                val pStart = project(originGeo.lat, originGeo.lng, size)
                val pEnd = project(destGeo.lat, destGeo.lng, size)
                drawLine(
                    color = secondaryColor.copy(alpha = 0.78f),
                    start = pStart,
                    end = pEnd,
                    strokeWidth = 4.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f),
                    cap = StrokeCap.Round
                )
                drawCircle(secondaryColor, radius = 9f, center = pStart)
                drawCircle(Color.White, radius = 4f, center = pStart)
                drawCircle(primaryColor, radius = 9f, center = pEnd)
                drawCircle(Color.White, radius = 4f, center = pEnd)
            }

            // 4. Neighborhood Labels
            val labelPaint = android.graphics.Paint().apply {
                color = hoodLabelArgb
                textSize = (24f * zoom.coerceIn(0.85f, 1.35f))
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            for (hood in neighborhoods) {
                val pt = project(hood.lat, hood.lng, size)
                if (pt.x in -60f..(size.width + 60f) && pt.y in -40f..(size.height + 40f)) {
                    drawContext.canvas.nativeCanvas.drawText(
                        hood.name.uppercase(),
                        pt.x,
                        pt.y + 42f,
                        labelPaint
                    )
                }
            }

            // 5. Provider Pins (selected drawn last on top)
            val orderedProviders = providers.sortedBy { it.id == selectedProviderId }
            val pricePaint = android.graphics.Paint().apply {
                color = priceTextArgb
                textSize = 24f
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }

            for (provider in orderedProviders) {
                val pt = project(provider.lat, provider.lng, size)
                val isSelected = provider.id == selectedProviderId
                val pinColor = provider.category.accentColor

                // Live availability pulse
                if (provider.availableNow) {
                    drawCircle(
                        color = LiveEmerald.copy(alpha = pulseAlpha),
                        radius = (if (isSelected) 24f else 18f) * pulseScale,
                        center = pt
                    )
                }

                // Selected halo
                if (isSelected) {
                    drawCircle(
                        color = pinColor.copy(alpha = 0.25f),
                        radius = 34f,
                        center = pt
                    )
                }

                // Teardrop / Pill marker
                val pillWidth = if (isSelected) 128f else 108f
                val pillHeight = if (isSelected) 44f else 38f
                val topLeft = Offset(pt.x - pillWidth / 2f, pt.y - pillHeight - 10f)

                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.22f),
                    topLeft = topLeft + Offset(0f, 4f),
                    size = Size(pillWidth, pillHeight),
                    cornerRadius = CornerRadius(22f, 22f)
                )
                drawRoundRect(
                    color = if (isSelected) Color(0xFF1E1A17) else pinColor,
                    topLeft = topLeft,
                    size = Size(pillWidth, pillHeight),
                    cornerRadius = CornerRadius(22f, 22f)
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = topLeft,
                    size = Size(pillWidth, pillHeight),
                    cornerRadius = CornerRadius(22f, 22f),
                    style = Stroke(width = if (isSelected) 4f else 2.5f)
                )

                // Pin dot anchor
                drawCircle(
                    color = if (isSelected) Color(0xFF1E1A17) else pinColor,
                    radius = 7f,
                    center = pt
                )
                drawCircle(
                    color = Color.White,
                    radius = 3f,
                    center = pt
                )

                // Live green dot on top-right of pill
                if (provider.availableNow) {
                    drawCircle(
                        color = LiveEmerald,
                        radius = 6f,
                        center = Offset(topLeft.x + pillWidth - 8f, topLeft.y + 8f)
                    )
                }

                val compactPrice = GeoPricingEngine.formatPrice(provider.basePrice, provider.cityId)
                drawContext.canvas.nativeCanvas.drawText(
                    compactPrice,
                    pt.x,
                    topLeft.y + pillHeight / 2f + 8f,
                    pricePaint
                )
            }
        }

        // Top-left Route / City telemetry pill
        if (originGeo != null && destGeo != null && originGeo.id != destGeo.id) {
            val km = GeoPricingEngine.roadDistanceKm(originGeo.lat, originGeo.lng, destGeo.lat, destGeo.lng)
            val eta = GeoPricingEngine.estimateTravelMinutes(km, cityId, activeFactors)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 4.dp,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${originGeo.name} → ${destGeo.name}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${GeoPricingEngine.formatKm(km)} · ~$eta min estimados",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Top-right Zoom & Recenter controls (48dp touch targets)
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 4.dp
            ) {
                IconButton(
                    onClick = { zoom = (zoom + 0.3f).coerceAtMost(2.8f) },
                    modifier = Modifier.testTag("map_zoom_in")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Acercar mapa")
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 4.dp
            ) {
                IconButton(
                    onClick = { zoom = (zoom - 0.3f).coerceAtLeast(0.75f) },
                    modifier = Modifier.testTag("map_zoom_out")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Alejar mapa")
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 4.dp
            ) {
                IconButton(
                    onClick = {
                        zoom = 1.08f
                        panOffset = Offset.Zero
                    },
                    modifier = Modifier.testTag("map_recenter")
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "Centrar mapa")
                }
            }
        }

        // Floating selected provider preview card
        AnimatedVisibility(
            visible = selectedProvider != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
        ) {
            selectedProvider?.let { p ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${p.category.labelFor(p.cityId)} · ${p.neighborhood}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = GeoPricingEngine.formatPrice(p.basePrice, p.cityId),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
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
                                        text = "${p.rating} (${p.reviewCount})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onOpenDetail(p) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("map_preview_detail_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Ver ficha")
                            }
                            Button(
                                onClick = { onOpenQuote(p) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("map_preview_quote_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Cotizar")
                            }
                        }
                    }
                }
            }
        }
    }
}
