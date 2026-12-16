package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BarrioAiService
import com.example.data.BarrioFirestoreRepository
import com.example.data.CityDatasets
import com.example.model.AiAssistantIntent
import com.example.model.BookingRecord
import com.example.model.BookingStatus
import com.example.model.CityId
import com.example.model.CommunityShopRecord
import com.example.model.ContextualFactor
import com.example.model.NeighborReviewRecord
import com.example.model.ServiceCategory
import com.example.model.ServiceModality
import com.example.model.ServiceProvider
import com.example.model.TrustBadge
import com.example.model.VehicleType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val VM_TAG = "VueltaManzanaVM"

sealed interface CloudListState<out T> {
    data object Loading : CloudListState<Nothing>
    data class Success<T>(val data: T) : CloudListState<T>
    data class Error(val message: String) : CloudListState<Nothing>
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Success(val intent: AiAssistantIntent) : AiUiState
    data class Error(val message: String) : AiUiState
}

enum class MainTab {
    EXPLORE,
    MAP,
    BOOKINGS,
    PROVIDER
}

data class FilterState(
    val selectedCategory: ServiceCategory? = null,
    val selectedModality: ServiceModality? = null,
    val onlyAvailableNow: Boolean = false,
    val onlyOffersToday: Boolean = false,
    val onlyOpenData: Boolean = false,
    val searchQuery: String = "",
    val originNeighborhood: String = "Palermo",
    val destinationNeighborhood: String = "Caballito"
)

data class QuoteSheetDraft(
    val provider: ServiceProvider,
    val originNeighborhood: String,
    val destinationNeighborhood: String,
    val vehicleType: VehicleType,
    val helpersCount: Int,
    val urgentMode: Boolean,
    val notes: String = ""
)

class BarrioServiViewModel(
    private val repository: BarrioFirestoreRepository,
    private val aiService: BarrioAiService,
    val currentUserId: String,
    val currentUserDisplayName: String
) : ViewModel() {

    private val _selectedCity = MutableStateFlow(CityId.BUENOS_AIRES)
    val selectedCity: StateFlow<CityId> = _selectedCity.asStateFlow()

    private val _activeTab = MutableStateFlow(MainTab.EXPLORE)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _activeFactors = MutableStateFlow<Set<ContextualFactor>>(emptySet())
    val activeFactors: StateFlow<Set<ContextualFactor>> = _activeFactors.asStateFlow()

    private val _filters = MutableStateFlow(FilterState())
    val filters: StateFlow<FilterState> = _filters.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _selectedMapProviderId = MutableStateFlow<String?>(null)
    val selectedMapProviderId: StateFlow<String?> = _selectedMapProviderId.asStateFlow()

    private val _detailProviderId = MutableStateFlow<String?>(null)

    private val _quoteDraft = MutableStateFlow<QuoteSheetDraft?>(null)
    val quoteDraft: StateFlow<QuoteSheetDraft?> = _quoteDraft.asStateFlow()

    private val _reviewTargetProvider = MutableStateFlow<ServiceProvider?>(null)
    val reviewTargetProvider: StateFlow<ServiceProvider?> = _reviewTargetProvider.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    val bookingsState: StateFlow<CloudListState<List<BookingRecord>>> =
        repository.observeBookings(currentUserId)
            .map<List<BookingRecord>, CloudListState<List<BookingRecord>>> { CloudListState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(VM_TAG, "Error observing bookings", root)
                emit(CloudListState.Error(root.message ?: "No pudimos cargar tus reservas."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudListState.Loading
            )

    val communityShopsState: StateFlow<CloudListState<List<CommunityShopRecord>>> =
        repository.observeCommunityShops()
            .map<List<CommunityShopRecord>, CloudListState<List<CommunityShopRecord>>> {
                CloudListState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(VM_TAG, "Error observing community shops", root)
                emit(CloudListState.Error(root.message ?: "No pudimos cargar los comercios de la comunidad."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudListState.Loading
            )

    val myShopsState: StateFlow<CloudListState<List<CommunityShopRecord>>> =
        repository.observeMyShops(currentUserId)
            .map<List<CommunityShopRecord>, CloudListState<List<CommunityShopRecord>>> {
                CloudListState.Success(it)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(VM_TAG, "Error observing owned shops", root)
                emit(CloudListState.Error(root.message ?: "No pudimos sincronizar tus comercios."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudListState.Loading
            )

    val communityReviews: StateFlow<List<NeighborReviewRecord>> =
        repository.observeCommunityReviews()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(VM_TAG, "Error observing community reviews", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    /**
     * All shops & services in the active city, seamlessly merging curated + open data listings
     * with the SHARED Firestore /shops community directory and live /reviews ratings!
     */
    val cityProviders: StateFlow<List<ServiceProvider>> = combine(
        _selectedCity,
        communityShopsState,
        communityReviews
    ) { city, shopsState, allReviews ->
        val communityRecords = (shopsState as? CloudListState.Success)?.data.orEmpty()
            .filter { CityId.fromRaw(it.cityId) == city }

        val claimedByListingId = communityRecords
            .mapNotNull { rec -> rec.claimedFromListingId?.let { it to rec } }
            .toMap()

        val reviewsByShopId = allReviews.groupBy { it.shopId }

        fun applyLiveReviews(provider: ServiceProvider): ServiceProvider {
            val extraReviews = reviewsByShopId[provider.id].orEmpty()
            if (extraReviews.isEmpty()) return provider
            val totalCount = provider.reviewCount + extraReviews.size
            val weightedSum = (provider.rating * provider.reviewCount) + extraReviews.sumOf { it.rating.toDouble() }
            val newRating = ((weightedSum / totalCount) * 10.0).roundToInt() / 10.0
            val badges = if (newRating >= 4.7 && TrustBadge.NEIGHBOR_FAVORITE !in provider.badges) {
                provider.badges + TrustBadge.NEIGHBOR_FAVORITE
            } else {
                provider.badges
            }
            return provider.copy(
                rating = newRating,
                reviewCount = totalCount,
                badges = badges
            )
        }

        val baseList = CityDatasets.baseProviders
            .filter { it.cityId == city }
            .map { base ->
                val claimed = claimedByListingId[base.id]
                val merged = if (claimed != null) {
                    base.copy(
                        name = claimed.name,
                        tradeHeadline = claimed.tradeHeadline,
                        basePrice = claimed.basePrice,
                        perKmRate = claimed.perKmRate,
                        availableNow = claimed.availableNow,
                        claimedByUser = claimed.ownerId == currentUserId,
                        openDataListing = false,
                        customProviderDocId = claimed.id,
                        ownerUid = claimed.ownerId,
                        whatsappHandle = claimed.whatsappHandle.orEmpty(),
                        bio = claimed.bio.ifBlank { base.bio },
                        openHour = claimed.openHour.toInt(),
                        closeHour = claimed.closeHour.toInt(),
                        dailyOfferTitle = claimed.dailyOfferTitle ?: base.dailyOfferTitle,
                        dailyOfferDiscount = claimed.dailyOfferDiscount ?: base.dailyOfferDiscount,
                        featuredProducts = claimed.featuredProducts.ifEmpty { base.featuredProducts },
                        firstPurchaseCoupon = claimed.firstPurchaseCoupon ?: base.firstPurchaseCoupon,
                        badges = (base.badges.filterNot { it == TrustBadge.OPEN_DATA_LISTING } +
                            TrustBadge.VERIFIED_ID).distinct()
                    )
                } else {
                    base
                }
                applyLiveReviews(merged)
            }

        val pureNewShops = communityRecords
            .filter { it.claimedFromListingId.isNullOrBlank() }
            .map { rec ->
                val p = ServiceProvider(
                    id = "shop_${rec.id}",
                    cityId = city,
                    name = rec.name,
                    tradeHeadline = rec.tradeHeadline,
                    category = ServiceCategory.fromRaw(rec.category) ?: ServiceCategory.ALMACEN,
                    modality = ServiceModality.fromRaw(rec.modality) ?: ServiceModality.ON_SITE,
                    neighborhood = rec.neighborhood,
                    lat = rec.latitude,
                    lng = rec.longitude,
                    rating = 5.0,
                    reviewCount = 1,
                    completedJobs = 1,
                    responseMinutes = 8,
                    basePrice = rec.basePrice,
                    perKmRate = rec.perKmRate,
                    vehicleType = VehicleType.fromRaw(rec.vehicleType),
                    availableNow = rec.availableNow,
                    badges = listOf(TrustBadge.VERIFIED_ID, TrustBadge.NEIGHBOR_FAVORITE),
                    openDataListing = false,
                    claimedByUser = rec.ownerId == currentUserId,
                    customProviderDocId = rec.id,
                    ownerUid = rec.ownerId,
                    whatsappHandle = rec.whatsappHandle.orEmpty(),
                    bio = rec.bio,
                    openHour = rec.openHour.toInt(),
                    closeHour = rec.closeHour.toInt(),
                    dailyOfferTitle = rec.dailyOfferTitle,
                    dailyOfferDiscount = rec.dailyOfferDiscount,
                    featuredProducts = rec.featuredProducts,
                    firstPurchaseCoupon = rec.firstPurchaseCoupon
                )
                applyLiveReviews(p)
            }

        pureNewShops + baseList
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = CityDatasets.baseProviders.filter { it.cityId == CityId.BUENOS_AIRES }
    )

    val detailProvider: StateFlow<ServiceProvider?> = combine(
        cityProviders,
        _detailProviderId
    ) { providers, id ->
        if (id == null) null else providers.firstOrNull { it.id == id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    val dailyOffersProviders: StateFlow<List<ServiceProvider>> = cityProviders
        .map { list -> list.filter { !it.dailyOfferTitle.isNullOrBlank() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val filteredProviders: StateFlow<List<ServiceProvider>> = combine(
        cityProviders,
        _filters
    ) { providers, filter ->
        providers.filter { p ->
            val matchesCat = filter.selectedCategory == null || p.category == filter.selectedCategory
            val matchesMod = filter.selectedModality == null || p.modality == filter.selectedModality
            val matchesAvail = !filter.onlyAvailableNow || p.availableNow
            val matchesOffers = !filter.onlyOffersToday || !p.dailyOfferTitle.isNullOrBlank()
            val matchesOpen = !filter.onlyOpenData || p.openDataListing
            val q = filter.searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.tradeHeadline.lowercase().contains(q) ||
                p.neighborhood.lowercase().contains(q) ||
                p.category.labelFor(p.cityId).lowercase().contains(q)
            matchesCat && matchesMod && matchesAvail && matchesOffers && matchesOpen && matchesSearch
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    fun selectCity(cityId: CityId) {
        if (_selectedCity.value == cityId) return
        _selectedCity.value = cityId
        val hoods = CityDatasets.neighborhoodsFor(cityId)
        _filters.update {
            it.copy(
                selectedCategory = null,
                selectedModality = null,
                onlyOffersToday = false,
                onlyOpenData = false,
                searchQuery = "",
                originNeighborhood = hoods.firstOrNull()?.name ?: "",
                destinationNeighborhood = hoods.getOrNull(1)?.name ?: ""
            )
        }
        _selectedMapProviderId.value = null
        _aiState.value = AiUiState.Idle
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun toggleContextualFactor(factor: ContextualFactor) {
        _activeFactors.update { current ->
            if (factor in current) current - factor else current + factor
        }
    }

    fun selectCategory(category: ServiceCategory?) {
        _filters.update { it.copy(selectedCategory = if (it.selectedCategory == category) null else category) }
    }

    fun toggleOnlyAvailableNow() {
        _filters.update { it.copy(onlyAvailableNow = !it.onlyAvailableNow) }
    }

    fun toggleOnlyOffersToday() {
        _filters.update { it.copy(onlyOffersToday = !it.onlyOffersToday) }
    }

    fun toggleOnlyOpenData() {
        _filters.update { it.copy(onlyOpenData = !it.onlyOpenData) }
    }

    fun clearAllFilters() {
        val hoods = CityDatasets.neighborhoodsFor(_selectedCity.value)
        _filters.value = FilterState(
            originNeighborhood = hoods.firstOrNull()?.name ?: "",
            destinationNeighborhood = hoods.getOrNull(1)?.name ?: ""
        )
        _aiState.value = AiUiState.Idle
    }

    fun selectMapProvider(providerId: String?) {
        _selectedMapProviderId.value = providerId
    }

    fun openProviderDetail(provider: ServiceProvider) {
        _detailProviderId.value = provider.id
    }

    fun dismissProviderDetail() {
        _detailProviderId.value = null
    }

    fun openReviewDialog(provider: ServiceProvider) {
        _reviewTargetProvider.value = provider
    }

    fun openReviewForBooking(booking: BookingRecord) {
        val existing = cityProviders.value.firstOrNull { it.id == booking.providerId }
        if (existing != null) {
            _reviewTargetProvider.value = existing
        } else {
            _reviewTargetProvider.value = ServiceProvider(
                id = booking.providerId,
                cityId = CityId.fromRaw(booking.cityId),
                name = booking.providerName,
                tradeHeadline = "",
                category = ServiceCategory.fromRaw(booking.category) ?: ServiceCategory.ALMACEN,
                modality = ServiceModality.fromRaw(booking.modality) ?: ServiceModality.ON_SITE,
                neighborhood = booking.originNeighborhood,
                lat = 0.0,
                lng = 0.0,
                rating = 5.0,
                reviewCount = 1,
                completedJobs = 1,
                responseMinutes = 10,
                basePrice = booking.totalPrice,
                perKmRate = 0L,
                availableNow = true,
                badges = emptyList()
            )
        }
    }

    fun dismissReviewDialog() {
        _reviewTargetProvider.value = null
    }

    fun submitNeighborReview(
        provider: ServiceProvider,
        rating: Int,
        tags: List<String>,
        comment: String
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addNeighborReview(
                shopId = provider.id,
                shopName = provider.name,
                cityId = provider.cityId,
                authorName = currentUserDisplayName.substringBefore(" ").ifBlank { "Vecino" },
                rating = rating,
                tags = tags,
                comment = comment
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _reviewTargetProvider.value = null
                    _feedbackMessage.value = "¡Gracias! Tu recomendación ya ayuda a otros vecinos de la manzana."
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No pudimos publicar tu reseña."
                }
            )
        }
    }

    fun openQuoteSheet(provider: ServiceProvider) {
        val cityHoods = CityDatasets.neighborhoodsFor(provider.cityId)
        val f = _filters.value
        val aiIntent = (_aiState.value as? AiUiState.Success)?.intent
        val origin = aiIntent?.originNeighborhood
            ?: f.originNeighborhood.takeIf { it.isNotBlank() }
            ?: provider.neighborhood
        val dest = aiIntent?.destinationNeighborhood
            ?: f.destinationNeighborhood.takeIf { it.isNotBlank() && it != origin }
            ?: cityHoods.firstOrNull { it.name != origin }?.name
            ?: origin
        val vehicle = aiIntent?.vehicleType ?: provider.vehicleType ?: VehicleType.UTILITARIO
        val helpers = aiIntent?.helpersCount
            ?: if (provider.category == ServiceCategory.FLETE) vehicle.helperRecommended else 0
        val urgent = aiIntent?.urgentMode ?: (provider.modality == ServiceModality.EMERGENCY_24H)

        _detailProviderId.value = null
        _quoteDraft.value = QuoteSheetDraft(
            provider = provider,
            originNeighborhood = origin,
            destinationNeighborhood = dest,
            vehicleType = vehicle,
            helpersCount = helpers,
            urgentMode = urgent
        )
    }

    fun updateQuoteDraft(transform: (QuoteSheetDraft) -> QuoteSheetDraft) {
        _quoteDraft.update { current -> current?.let(transform) }
    }

    fun dismissQuoteSheet() {
        _quoteDraft.value = null
    }

    fun showFeedback(message: String) {
        _feedbackMessage.value = message
    }

    fun consumeFeedbackMessage() {
        _feedbackMessage.value = null
    }

    fun askAiAssistant(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val intent = aiService.parseServiceIntent(trimmed, _selectedCity.value)
                _aiState.value = AiUiState.Success(intent)
                _filters.update { current ->
                    current.copy(
                        selectedCategory = intent.category ?: current.selectedCategory,
                        selectedModality = intent.modality,
                        onlyAvailableNow = if (intent.urgentMode) true else current.onlyAvailableNow,
                        originNeighborhood = intent.originNeighborhood ?: current.originNeighborhood,
                        destinationNeighborhood = intent.destinationNeighborhood ?: current.destinationNeighborhood
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI assistant request timed out", e)
                _aiState.value = AiUiState.Error(
                    "El asistente tardó demasiado en responder. Probá de nuevo en unos segundos."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI assistant request failed", e)
                _aiState.value = AiUiState.Error(
                    e.localizedMessage ?: "No pudimos consultar al asistente IA en este momento."
                )
            }
        }
    }

    fun dismissAiBanner() {
        _aiState.value = AiUiState.Idle
    }

    fun confirmBooking(
        draft: QuoteSheetDraft,
        distanceKm: Double,
        estimatedMinutes: Int,
        totalPrice: Long,
        breakdownSummary: String
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val isFlete = draft.provider.category == ServiceCategory.FLETE ||
                draft.provider.modality == ServiceModality.POINT_TO_POINT
            val result = repository.createBooking(
                cityId = draft.provider.cityId,
                providerId = draft.provider.id,
                providerName = draft.provider.name,
                category = draft.provider.category,
                modality = if (draft.urgentMode) ServiceModality.EMERGENCY_24H else draft.provider.modality,
                originNeighborhood = draft.originNeighborhood,
                destinationNeighborhood = if (isFlete) draft.destinationNeighborhood else null,
                distanceKm = distanceKm,
                estimatedMinutes = estimatedMinutes,
                vehicleType = if (isFlete) draft.vehicleType else null,
                helpersCount = draft.helpersCount,
                urgentMode = draft.urgentMode,
                totalPrice = totalPrice,
                breakdownSummary = breakdownSummary,
                notes = draft.notes
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _quoteDraft.value = null
                    _feedbackMessage.value = "¡Pedido confirmado con ${draft.provider.name}!"
                    _activeTab.value = MainTab.BOOKINGS
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No pudimos confirmar tu pedido."
                }
            )
        }
    }

    fun advanceBookingStatus(booking: BookingRecord, targetStatus: BookingStatus) {
        viewModelScope.launch {
            val result = repository.updateBookingStatus(booking.id, targetStatus)
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "Estado actualizado a ${targetStatus.label}."
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo actualizar el estado."
                }
            )
        }
    }

    fun deleteBooking(bookingId: String) {
        viewModelScope.launch {
            val result = repository.deleteBooking(bookingId)
            result.fold(
                onSuccess = { _feedbackMessage.value = "Pedido eliminado del historial." },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Error al eliminar pedido."
                }
            )
        }
    }

    fun claimOpenDataListing(
        listing: ServiceProvider,
        whatsapp: String,
        customBasePrice: Long,
        dailyOffer: String
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveCommunityShop(
                cityId = listing.cityId,
                name = listing.name
                    .replace(" (Registro GCBA)", "")
                    .replace(" (Datos Abiertos Madrid)", "")
                    .replace(" (Datos Abiertos)", ""),
                tradeHeadline = listing.tradeHeadline,
                category = listing.category,
                modality = listing.modality,
                neighborhood = listing.neighborhood,
                latitude = listing.lat,
                longitude = listing.lng,
                basePrice = customBasePrice.coerceAtLeast(1L),
                perKmRate = listing.perKmRate,
                vehicleType = listing.vehicleType,
                availableNow = true,
                openHour = listing.openHour,
                closeHour = listing.closeHour,
                dailyOfferTitle = dailyOffer.ifBlank { null },
                dailyOfferDiscount = if (dailyOffer.isNotBlank()) "OFERTA HOY" else null,
                featuredProducts = listing.featuredProducts,
                firstPurchaseCoupon = "VECINO10 · 10% OFF",
                claimedFromListingId = listing.id,
                whatsappHandle = whatsapp.ifBlank { null },
                bio = "Comercio verificado por su titular en la comunidad Vuelta Manzana."
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "¡Reclamaste ${listing.name}! Ya es visible para todos los vecinos."
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No pudimos reclamar la ficha."
                }
            )
        }
    }

    fun registerNewShop(
        name: String,
        tradeHeadline: String,
        category: ServiceCategory,
        modality: ServiceModality,
        neighborhoodName: String,
        basePrice: Long,
        perKmRate: Long,
        vehicleType: VehicleType?,
        openHour: Int,
        closeHour: Int,
        dailyOfferTitle: String,
        dailyOfferDiscount: String,
        featuredProducts: List<String>,
        firstPurchaseCoupon: String,
        whatsapp: String,
        bio: String
    ) {
        if (_isSaving.value) return
        val city = _selectedCity.value
        val hood = CityDatasets.findNeighborhood(city, neighborhoodName)
            ?: CityDatasets.neighborhoodsFor(city).first()
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveCommunityShop(
                cityId = city,
                name = name,
                tradeHeadline = tradeHeadline,
                category = category,
                modality = modality,
                neighborhood = hood.name,
                latitude = hood.lat + 0.0022,
                longitude = hood.lng - 0.0018,
                basePrice = basePrice,
                perKmRate = perKmRate,
                vehicleType = if (category == ServiceCategory.FLETE) vehicleType else null,
                availableNow = true,
                openHour = openHour,
                closeHour = closeHour,
                dailyOfferTitle = dailyOfferTitle.ifBlank { null },
                dailyOfferDiscount = dailyOfferDiscount.ifBlank {
                    if (dailyOfferTitle.isNotBlank()) "OFERTA HOY" else null
                },
                featuredProducts = featuredProducts,
                firstPurchaseCoupon = firstPurchaseCoupon.ifBlank { null },
                claimedFromListingId = null,
                whatsappHandle = whatsapp.ifBlank { null },
                bio = bio.ifBlank { "Comercio local publicado en Vuelta Manzana." }
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "¡Publicado en la manzana! Todos los vecinos de ${hood.name} ya pueden verte."
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No pudimos publicar tu comercio."
                }
            )
        }
    }

    fun toggleShopLiveStatus(shop: CommunityShopRecord) {
        viewModelScope.launch {
            val next = !shop.availableNow
            val result = repository.toggleShopAvailability(shop.id, next)
            result.fold(
                onSuccess = {
                    val label = if (next) "Abierto / Disponible AHORA" else "Pausado"
                    _feedbackMessage.value = "${shop.name}: $label"
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "No se pudo cambiar el estado."
                }
            )
        }
    }

    fun deleteShop(shopDocId: String) {
        viewModelScope.launch {
            val result = repository.deleteCommunityShop(shopDocId)
            result.fold(
                onSuccess = { _feedbackMessage.value = "Comercio dado de baja del directorio." },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Error al eliminar comercio."
                }
            )
        }
    }
}
