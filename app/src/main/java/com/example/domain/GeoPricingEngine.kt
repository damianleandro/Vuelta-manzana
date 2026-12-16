package com.example.domain

import com.example.data.CityDatasets
import com.example.model.CityId
import com.example.model.ContextualFactor
import com.example.model.PriceBreakdown
import com.example.model.PriceLineItem
import com.example.model.ServiceCategory
import com.example.model.ServiceModality
import com.example.model.ServiceProvider
import com.example.model.VehicleType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

object GeoPricingEngine {

    private const val EARTH_RADIUS_KM = 6371.0
    private const val URBAN_ROAD_TORTUOSITY = 1.28

    /**
     * Exact great-circle Haversine distance in kilometers.
     */
    fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Road-adjusted city distance accounting for urban grid turns.
     */
    fun roadDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val raw = haversineKm(lat1, lng1, lat2, lng2)
        if (raw < 0.05) return 0.6
        return ((raw * URBAN_ROAD_TORTUOSITY) * 10.0).roundToInt() / 10.0
    }

    /**
     * Road-adjusted travel time in minutes based on city base speed and active real-time factors.
     */
    fun estimateTravelMinutes(
        distanceKm: Double,
        cityId: CityId,
        activeFactors: Set<ContextualFactor>,
        loadingOverheadMinutes: Int = 0
    ): Int {
        val baseSpeedKmh = if (cityId == CityId.BUENOS_AIRES) 21.0 else 24.5
        val factorSpeedMultiplier = activeFactors.fold(1.0) { acc, f -> acc * f.trafficSpeedFactor }
        val effectiveSpeed = max(9.0, baseSpeedKmh * factorSpeedMultiplier)
        val driveMinutes = ((distanceKm / effectiveSpeed) * 60.0).roundToInt().coerceAtLeast(8)
        return driveMinutes + loadingOverheadMinutes
    }

    /**
     * Transparent dynamic pricing engine for fletes (point-to-point) and neighborhood trades.
     */
    fun calculateQuote(
        provider: ServiceProvider,
        originNeighborhoodName: String,
        destinationNeighborhoodName: String?,
        vehicleType: VehicleType?,
        helpersCount: Int,
        urgentMode: Boolean,
        activeFactors: Set<ContextualFactor>
    ): PriceBreakdown {
        val city = provider.cityId
        val originGeo = CityDatasets.findNeighborhood(city, originNeighborhoodName)
            ?: CityDatasets.neighborhoodsFor(city).first()
        val isFlete = provider.category == ServiceCategory.FLETE ||
            provider.modality == ServiceModality.POINT_TO_POINT

        val destGeo = if (isFlete) {
            CityDatasets.findNeighborhood(city, destinationNeighborhoodName)
                ?: CityDatasets.neighborhoodsFor(city).firstOrNull { it.name != originGeo.name }
                ?: originGeo
        } else null

        val distanceKm = if (isFlete && destGeo != null) {
            roadDistanceKm(originGeo.lat, originGeo.lng, destGeo.lat, destGeo.lng)
        } else {
            roadDistanceKm(provider.lat, provider.lng, originGeo.lat, originGeo.lng)
        }

        val effectiveVehicle = vehicleType ?: provider.vehicleType ?: VehicleType.UTILITARIO
        val loadingMinutes = if (isFlete) 12 + (helpersCount * 4) else provider.responseMinutes
        val etaMinutes = estimateTravelMinutes(
            distanceKm = distanceKm,
            cityId = city,
            activeFactors = activeFactors,
            loadingOverheadMinutes = loadingMinutes
        )

        val lines = mutableListOf<PriceLineItem>()

        // 1. Base tariff
        val baseAmount = if (isFlete) {
            roundCurrency(provider.basePrice * effectiveVehicle.multiplier, city)
        } else {
            roundCurrency(provider.basePrice.toDouble(), city)
        }
        val baseLabel = if (isFlete) {
            "Tarifa base · ${effectiveVehicle.label.substringBefore(" (")}"
        } else {
            "Visita y diagnóstico · ${provider.category.labelFor(city)}"
        }
        lines += PriceLineItem(label = baseLabel, amount = baseAmount)

        // 2. Distance component
        val distanceAmount = if (isFlete) {
            val perKm = if (provider.perKmRate > 0L) provider.perKmRate else {
                if (city == CityId.BUENOS_AIRES) 1800L else 3L
            }
            roundCurrency(distanceKm * perKm * effectiveVehicle.multiplier, city)
        } else if (distanceKm > 3.5) {
            val extraKm = distanceKm - 3.5
            val approachRate = if (city == CityId.BUENOS_AIRES) 950.0 else 1.8
            roundCurrency(extraKm * approachRate, city)
        } else {
            0L
        }

        if (distanceAmount > 0L) {
            val label = if (isFlete) {
                "Recorrido ${formatKm(distanceKm)} (${originGeo.name} → ${destGeo?.name ?: ""})"
            } else {
                "Acercamiento interbarrial (${formatKm(distanceKm)})"
            }
            lines += PriceLineItem(label = label, amount = distanceAmount)
        }

        // 3. Loading helpers (for fletes or heavy jobs)
        val helpersCost = if (helpersCount > 0) {
            val unitHelper = if (city == CityId.BUENOS_AIRES) 9500.0 else 18.0
            roundCurrency(helpersCount * unitHelper, city)
        } else 0L

        if (helpersCost > 0L) {
            val plural = if (helpersCount == 1) "ayudante" else "ayudantes"
            lines += PriceLineItem(
                label = "$helpersCount $plural de carga y descarga",
                amount = helpersCost
            )
        }

        val subtotal = lines.sumOf { it.amount }

        // 4. Urgent / 24h dispatch surcharge
        if (urgentMode) {
            val urgentExtra = roundCurrency(subtotal * 0.22, city)
            if (urgentExtra > 0L) {
                lines += PriceLineItem(
                    label = "Despacho prioritario inmediato (+22%)",
                    amount = urgentExtra
                )
            }
        }

        // 5. Real-time contextual factors (lluvia, hora pico, nocturno, finde)
        val combinedFactorMultiplier = activeFactors.fold(1.0) { acc, f -> acc * f.priceMultiplier }
        if (activeFactors.isNotEmpty() && combinedFactorMultiplier > 1.0) {
            val factorExtra = roundCurrency(
                (lines.sumOf { it.amount }) * (combinedFactorMultiplier - 1.0),
                city
            )
            if (factorExtra > 0L) {
                val factorNames = activeFactors.joinToString(" + ") { it.label }
                val pct = ((combinedFactorMultiplier - 1.0) * 100.0).roundToInt()
                lines += PriceLineItem(
                    label = "Ajuste contexto: $factorNames (+$pct%)",
                    amount = factorExtra
                )
            }
        }

        val total = lines.sumOf { it.amount }.coerceAtLeast(1L)
        val factorsSummary = if (activeFactors.isEmpty()) {
            "Tarifa estándar sin recargos de contexto"
        } else {
            activeFactors.joinToString(" · ") { it.shortBadge }
        }

        val summaryOneLine = buildString {
            append(baseLabel)
            if (distanceAmount > 0L) append(" + ${formatKm(distanceKm)}")
            if (helpersCount > 0) append(" + $helpersCount ayud.")
            if (urgentMode) append(" + Urgencia")
            if (activeFactors.isNotEmpty()) append(" + ${activeFactors.joinToString("/") { it.label }}")
        }.take(380)

        return PriceBreakdown(
            currencyCode = city.currencyCode,
            currencySymbol = city.currencySymbol,
            distanceKm = distanceKm,
            estimatedMinutes = etaMinutes,
            lines = lines,
            totalPrice = total,
            activeFactorsSummary = factorsSummary,
            summaryOneLine = summaryOneLine
        )
    }

    fun roundCurrency(rawAmount: Double, city: CityId): Long {
        if (rawAmount <= 0.0) return 0L
        return if (city == CityId.BUENOS_AIRES) {
            ((rawAmount / 500.0).roundToLong() * 500L).coerceAtLeast(500L)
        } else {
            rawAmount.roundToLong().coerceAtLeast(1L)
        }
    }

    fun formatPrice(amount: Long, cityId: CityId): String {
        val locale = if (cityId == CityId.BUENOS_AIRES) {
            Locale("es", "AR")
        } else {
            Locale("es", "ES")
        }
        val formatted = NumberFormat.getIntegerInstance(locale).format(amount)
        return if (cityId == CityId.BUENOS_AIRES) {
            "$ $formatted"
        } else {
            "$formatted €"
        }
    }

    fun formatPrice(amount: Long, currencyCode: String): String {
        val city = if (currencyCode.equals("EUR", ignoreCase = true)) {
            CityId.MADRID
        } else {
            CityId.BUENOS_AIRES
        }
        return formatPrice(amount, city)
    }

    fun formatKm(km: Double): String = String.format(Locale.US, "%.1f km", km)
}
