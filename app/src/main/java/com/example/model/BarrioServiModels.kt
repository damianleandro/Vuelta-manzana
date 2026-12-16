package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CatAireColor
import com.example.ui.theme.CatAlmacenColor
import com.example.ui.theme.CatCerrajeriaColor
import com.example.ui.theme.CatElectricidadColor
import com.example.ui.theme.CatFerreteriaColor
import com.example.ui.theme.CatFleteColor
import com.example.ui.theme.CatJardineriaColor
import com.example.ui.theme.CatLimpiezaColor
import com.example.ui.theme.CatPanaderiaColor
import com.example.ui.theme.CatPinturaColor
import com.example.ui.theme.CatPlomeriaColor
import com.example.ui.theme.CatVerduleriaColor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar

enum class CityId(
    val displayName: String,
    val shortCode: String,
    val countryLabel: String,
    val currencyCode: String,
    val currencySymbol: String,
    val regionalPricingIndex: Double,
    val centerLat: Double,
    val centerLng: Double,
    val spanLat: Double,
    val spanLng: Double,
    val openDataPortalName: String,
    val greetingTagline: String
) {
    BUENOS_AIRES(
        displayName = "Buenos Aires",
        shortCode = "CABA",
        countryLabel = "Argentina",
        currencyCode = "ARS",
        currencySymbol = "$",
        regionalPricingIndex = 1.0,
        centerLat = -34.6005,
        centerLng = -58.4210,
        spanLat = 0.088,
        spanLng = 0.098,
        openDataPortalName = "BA Data · GCBA",
        greetingTagline = "Comercios locales, ofertas del día y oficios en tu manzana"
    ),
    MADRID(
        displayName = "Madrid",
        shortCode = "MAD",
        countryLabel = "España",
        currencyCode = "EUR",
        currencySymbol = "€",
        regionalPricingIndex = 0.00185,
        centerLat = 40.4255,
        centerLng = -3.6940,
        spanLat = 0.064,
        spanLng = 0.076,
        openDataPortalName = "Datos Abiertos Madrid",
        greetingTagline = "Comercios de barrio, ofertas hoy y profesionales cercanos"
    );

    companion object {
        fun fromRaw(raw: String?): CityId =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BUENOS_AIRES
    }
}

enum class ServiceCategory(
    val labelBa: String,
    val labelMadrid: String,
    val shortLabel: String,
    val accentColor: Color,
    val defaultAnchorArs: Long,
    val isLocalShop: Boolean = false
) {
    ALMACEN("Almacén y Dietética", "Ultramarinos", "Almacén", CatAlmacenColor, 6500L, isLocalShop = true),
    PANADERIA("Panadería y Café", "Panadería", "Panadería", CatPanaderiaColor, 5500L, isLocalShop = true),
    VERDULERIA("Verdulería", "Frutería", "Verdulería", CatVerduleriaColor, 7200L, isLocalShop = true),
    FERRETERIA("Ferretería", "Ferretería", "Ferretería", CatFerreteriaColor, 8500L, isLocalShop = true),
    FLETE("Fletes y Mudanzas", "Portes y Mudanzas", "Fletes", CatFleteColor, 22000L),
    PLOMERIA("Plomería y Gas", "Fontanería", "Plomería", CatPlomeriaColor, 18500L),
    ELECTRICIDAD("Electricidad", "Electricista", "Electricidad", CatElectricidadColor, 19500L),
    CERRAJERIA("Cerrajería 24h", "Cerrajería 24h", "Cerrajería", CatCerrajeriaColor, 21000L),
    LIMPIEZA("Limpieza Hogar", "Limpieza Hogar", "Limpieza", CatLimpiezaColor, 14000L),
    PINTURA("Pintura y Durlock", "Pintura y Reformas", "Pintura", CatPinturaColor, 24000L),
    AIRE_ACONDICIONADO("Aire Acond.", "Climatización", "Aire", CatAireColor, 26000L),
    JARDINERIA("Jardín y Balcón", "Jardinería", "Jardín", CatJardineriaColor, 15500L);

    fun labelFor(city: CityId): String = if (city == CityId.BUENOS_AIRES) labelBa else labelMadrid

    companion object {
        fun fromRaw(raw: String?): ServiceCategory? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class ServiceModality(
    val label: String,
    val shortLabel: String,
    val multiplier: Double
) {
    POINT_TO_POINT("Punto a punto (Flete)", "Punto a punto", 1.0),
    ON_SITE("Local / A domicilio", "Local / Domicilio", 1.0),
    EMERGENCY_24H("Urgencia hoy / 24h", "Urgencia", 1.25),
    SCHEDULED("Turno / Retiro programado", "Programado", 0.94);

    companion object {
        fun fromRaw(raw: String?): ServiceModality? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class VehicleType(
    val label: String,
    val capacityNote: String,
    val multiplier: Double,
    val helperRecommended: Int
) {
    MOTO_CARGO("Moto / Mini Cargo", "Cajas chicas y trámites hasta 35 kg", 0.72, 0),
    UTILITARIO("Utilitario (Kangoo / Partner)", "Electrodomésticos, 1 ambiente liviano", 1.0, 1),
    FURGON("Furgón Mediano (Sprinter)", "Mudanza 2 ambientes, sillones y heladera", 1.38, 2),
    CAMION_CHICO("Camión Chico con Rampa", "Mudanza completa 3+ ambientes", 1.78, 2);

    companion object {
        fun fromRaw(raw: String?): VehicleType? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class TrustBadge(val label: String) {
    VERIFIED_ID("Comercio verificado"),
    NEIGHBOR_FAVORITE("Recomendado en la cuadra"),
    OPEN_DATA_LISTING("Registro Datos Abiertos"),
    INSURED_CARGO("Seguro de carga"),
    MATRICULADO("Profesional matriculado"),
    RESPONSE_UNDER_15M("Responde < 15 min")
}

val REVIEW_QUICK_TAGS = listOf(
    "Buen precio",
    "Atención de 10",
    "Súper puntual",
    "Calidad barrial",
    "Muy prolijo",
    "Volvería a comprar"
)

enum class ContextualFactor(
    val label: String,
    val shortBadge: String,
    val priceMultiplier: Double,
    val trafficSpeedFactor: Double,
    val description: String
) {
    RAIN(
        label = "Lluvia intensa",
        shortBadge = "Lluvia +12%",
        priceMultiplier = 1.12,
        trafficSpeedFactor = 0.78,
        description = "Demanda alta y tránsito más lento por precipitaciones."
    ),
    PEAK_TRAFFIC(
        label = "Hora pico",
        shortBadge = "Hora pico +10%",
        priceMultiplier = 1.10,
        trafficSpeedFactor = 0.72,
        description = "Avenidas congestionadas; tiempo estimado ajustado."
    ),
    NIGHT_SHIFT(
        label = "Tarifa nocturna",
        shortBadge = "Nocturno +18%",
        priceMultiplier = 1.18,
        trafficSpeedFactor = 1.15,
        description = "Guardia nocturna activa (21:00 a 07:00)."
    ),
    WEEKEND(
        label = "Finde / Feriado",
        shortBadge = "Finde +8%",
        priceMultiplier = 1.08,
        trafficSpeedFactor = 1.05,
        description = "Disponibilidad reducida de fin de semana."
    )
}

data class NeighborhoodGeo(
    val id: String,
    val name: String,
    val cityId: CityId,
    val lat: Double,
    val lng: Double,
    val zoneTag: String
)

data class ServiceProvider(
    val id: String,
    val cityId: CityId,
    val name: String,
    val tradeHeadline: String,
    val category: ServiceCategory,
    val modality: ServiceModality,
    val neighborhood: String,
    val lat: Double,
    val lng: Double,
    val rating: Double,
    val reviewCount: Int,
    val completedJobs: Int,
    val responseMinutes: Int,
    val basePrice: Long,
    val perKmRate: Long,
    val vehicleType: VehicleType? = null,
    val availableNow: Boolean,
    val badges: List<TrustBadge>,
    val openDataListing: Boolean = false,
    val claimedByUser: Boolean = false,
    val customProviderDocId: String? = null,
    val ownerUid: String? = null,
    val whatsappHandle: String = "",
    val bio: String = "",
    val openHour: Int = 9,
    val closeHour: Int = 20,
    val dailyOfferTitle: String? = null,
    val dailyOfferDiscount: String? = null,
    val featuredProducts: List<String> = emptyList(),
    val firstPurchaseCoupon: String? = null
) {
    fun hoursLabel(): String =
        if (openHour == 0 && closeHour >= 24) "Abierto 24 hs"
        else "${openHour.toString().padStart(2, '0')}:00 a ${closeHour.toString().padStart(2, '0')}:00"

    fun isOpenBySchedule(): Boolean {
        if (openHour == 0 && closeHour >= 24) return true
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return currentHour in openHour until closeHour
    }
}

data class PriceLineItem(
    val label: String,
    val amount: Long,
    val note: String? = null
)

data class PriceBreakdown(
    val currencyCode: String,
    val currencySymbol: String,
    val distanceKm: Double,
    val estimatedMinutes: Int,
    val lines: List<PriceLineItem>,
    val totalPrice: Long,
    val activeFactorsSummary: String,
    val summaryOneLine: String
)

data class AiAssistantIntent(
    val rawQuery: String,
    val category: ServiceCategory?,
    val modality: ServiceModality?,
    val originNeighborhood: String?,
    val destinationNeighborhood: String?,
    val vehicleType: VehicleType?,
    val urgentMode: Boolean,
    val helpersCount: Int,
    val assistantReply: String,
    val confidenceNote: String
)

enum class BookingStatus(val label: String) {
    CONFIRMED("Confirmada"),
    IN_PROGRESS("En camino"),
    COMPLETED("Finalizada"),
    CANCELLED("Cancelada");

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CONFIRMED
    }
}

@Keep
@IgnoreExtraProperties
data class BookingRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cityId: String = CityId.BUENOS_AIRES.name,
    val providerId: String = "",
    val providerName: String = "",
    val category: String = ServiceCategory.FLETE.name,
    val modality: String = ServiceModality.POINT_TO_POINT.name,
    val originNeighborhood: String = "",
    val destinationNeighborhood: String? = null,
    val distanceKm: Double = 0.0,
    val estimatedMinutes: Long = 0L,
    val vehicleType: String? = null,
    val helpersCount: Long = 0L,
    val urgentMode: Boolean = false,
    val currencyCode: String = "ARS",
    val totalPrice: Long = 0L,
    val breakdownSummary: String = "",
    val notes: String? = null,
    val status: String = BookingStatus.CONFIRMED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityShopRecord(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val cityId: String = CityId.BUENOS_AIRES.name,
    val name: String = "",
    val tradeHeadline: String = "",
    val category: String = ServiceCategory.ALMACEN.name,
    val modality: String = ServiceModality.ON_SITE.name,
    val neighborhood: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val basePrice: Long = 0L,
    val perKmRate: Long = 0L,
    val vehicleType: String? = null,
    val availableNow: Boolean = true,
    val published: Boolean = true,
    val openHour: Long = 9L,
    val closeHour: Long = 20L,
    val dailyOfferTitle: String? = null,
    val dailyOfferDiscount: String? = null,
    val featuredProducts: List<String> = emptyList(),
    val firstPurchaseCoupon: String? = null,
    val claimedFromListingId: String? = null,
    val whatsappHandle: String? = null,
    val bio: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NeighborReviewRecord(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val cityId: String = CityId.BUENOS_AIRES.name,
    val authorId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val tags: List<String> = emptyList(),
    val comment: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)
