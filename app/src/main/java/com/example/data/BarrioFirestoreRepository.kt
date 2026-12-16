package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.BookingRecord
import com.example.model.BookingStatus
import com.example.model.CityId
import com.example.model.CommunityShopRecord
import com.example.model.NeighborReviewRecord
import com.example.model.ServiceCategory
import com.example.model.ServiceModality
import com.example.model.VehicleType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BarrioFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debés iniciar sesión con Google para guardar tus datos.")
    }

    fun observeBookings(userId: String): Flow<List<BookingRecord>> = flow {
        require(userId.isNotBlank()) { "User ID requerido" }
        val path = "users/$userId/bookings"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("bookings")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookingRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Shared community directory query: matches `allow list: resource.data.published == true`.
     */
    fun observeCommunityShops(): Flow<List<CommunityShopRecord>> = flow {
        val uid = requireUserId()
        val path = "shops"
        emitAll(
            db.collection("shops")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityShopRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Merchant-owned shops query: matches `allow list: resource.data.ownerId == request.auth.uid`.
     */
    fun observeMyShops(userId: String): Flow<List<CommunityShopRecord>> = flow {
        require(userId.isNotBlank()) { "User ID requerido" }
        val path = "shops"
        emitAll(
            db.collection("shops")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityShopRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Shared community neighbor reviews query: matches `allow list: resource.data.published == true`.
     */
    fun observeCommunityReviews(): Flow<List<NeighborReviewRecord>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection("reviews")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NeighborReviewRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createBooking(
        cityId: CityId,
        providerId: String,
        providerName: String,
        category: ServiceCategory,
        modality: ServiceModality,
        originNeighborhood: String,
        destinationNeighborhood: String?,
        distanceKm: Double,
        estimatedMinutes: Int,
        vehicleType: VehicleType?,
        helpersCount: Int,
        urgentMode: Boolean,
        totalPrice: Long,
        breakdownSummary: String,
        notes: String?
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/bookings"
        return try {
            val uid = requireUserId()
            val cleanOrigin = originNeighborhood.trim().take(100)
            require(cleanOrigin.isNotEmpty()) { "Seleccioná un barrio de origen." }
            require(totalPrice > 0L) { "El monto cotizado debe ser mayor a cero." }

            val docRef = db.collection("users").document(uid).collection("bookings").document()
            docPath = docRef.path

            val rawPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "cityId" to cityId.name,
                "providerId" to providerId.trim().take(100),
                "providerName" to providerName.trim().take(120),
                "category" to category.name,
                "modality" to modality.name,
                "originNeighborhood" to cleanOrigin,
                "destinationNeighborhood" to destinationNeighborhood?.trim()?.takeIf { it.isNotEmpty() }?.take(100),
                "distanceKm" to distanceKm.coerceIn(0.0, 500.0),
                "estimatedMinutes" to estimatedMinutes.toLong().coerceIn(0L, 1440L),
                "vehicleType" to vehicleType?.name,
                "helpersCount" to helpersCount.toLong().coerceIn(0L, 6L),
                "urgentMode" to urgentMode,
                "currencyCode" to cityId.currencyCode,
                "totalPrice" to totalPrice.coerceIn(1L, 100_000_000L),
                "breakdownSummary" to breakdownSummary.trim().ifEmpty { "Pedido Vuelta Manzana" }.take(400),
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "status" to BookingStatus.CONFIRMED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawPayload.filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(
        bookingId: String,
        newStatus: BookingStatus
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/bookings/$bookingId"
        return try {
            val uid = requireUserId()
            require(bookingId.isNotBlank()) { "ID de reserva inválido" }
            val docRef = db.collection("users").document(uid).collection("bookings").document(bookingId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBooking(bookingId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/bookings/$bookingId"
        return try {
            val uid = requireUserId()
            require(bookingId.isNotBlank()) { "ID de reserva inválido" }
            val docRef = db.collection("users").document(uid).collection("bookings").document(bookingId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCommunityShop(
        cityId: CityId,
        name: String,
        tradeHeadline: String,
        category: ServiceCategory,
        modality: ServiceModality,
        neighborhood: String,
        latitude: Double,
        longitude: Double,
        basePrice: Long,
        perKmRate: Long,
        vehicleType: VehicleType?,
        availableNow: Boolean,
        openHour: Int,
        closeHour: Int,
        dailyOfferTitle: String?,
        dailyOfferDiscount: String?,
        featuredProducts: List<String>,
        firstPurchaseCoupon: String?,
        claimedFromListingId: String?,
        whatsappHandle: String?,
        bio: String
    ): Result<String> {
        var docPath = "shops"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanHeadline = tradeHeadline.trim().take(140)
            val cleanNeighborhood = neighborhood.trim().take(80)
            require(cleanName.length >= 2) { "Ingresá un nombre comercial de al menos 2 caracteres." }
            require(cleanHeadline.length >= 2) { "Ingresá una descripción breve de tu comercio." }
            require(cleanNeighborhood.length >= 2) { "Seleccioná tu barrio base." }
            require(basePrice >= 1L) { "El precio base debe ser mayor a 0." }

            val cleanProducts = featuredProducts
                .map { it.trim().take(80) }
                .filter { it.isNotEmpty() }
                .take(5)

            val docRef = db.collection("shops").document()
            docPath = docRef.path

            val rawPayload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "cityId" to cityId.name,
                "name" to cleanName,
                "tradeHeadline" to cleanHeadline,
                "category" to category.name,
                "modality" to modality.name,
                "neighborhood" to cleanNeighborhood,
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "basePrice" to basePrice.coerceIn(1L, 50_000_000L),
                "perKmRate" to perKmRate.coerceIn(0L, 1_000_000L),
                "vehicleType" to vehicleType?.name,
                "availableNow" to availableNow,
                "published" to true,
                "openHour" to openHour.toLong().coerceIn(0L, 23L),
                "closeHour" to closeHour.toLong().coerceIn(0L, 24L),
                "dailyOfferTitle" to dailyOfferTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "dailyOfferDiscount" to dailyOfferDiscount?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
                "featuredProducts" to cleanProducts,
                "firstPurchaseCoupon" to firstPurchaseCoupon?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
                "claimedFromListingId" to claimedFromListingId?.trim()?.takeIf { it.isNotEmpty() }?.take(100),
                "whatsappHandle" to whatsappHandle?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
                "bio" to bio.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val payload = rawPayload.filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleShopAvailability(
        shopDocId: String,
        availableNow: Boolean
    ): Result<Unit> {
        var docPath = "shops/$shopDocId"
        return try {
            requireUserId()
            require(shopDocId.isNotBlank()) { "ID de comercio inválido" }
            val docRef = db.collection("shops").document(shopDocId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "availableNow" to availableNow,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityShop(shopDocId: String): Result<Unit> {
        var docPath = "shops/$shopDocId"
        return try {
            requireUserId()
            require(shopDocId.isNotBlank()) { "ID de comercio inválido" }
            val docRef = db.collection("shops").document(shopDocId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addNeighborReview(
        shopId: String,
        shopName: String,
        cityId: CityId,
        authorName: String,
        rating: Int,
        tags: List<String>,
        comment: String
    ): Result<String> {
        var docPath = "reviews"
        return try {
            val uid = requireUserId()
            val cleanTags = tags.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(4)
            val docRef = db.collection("reviews").document()
            docPath = docRef.path
            val payload = mapOf(
                "shopId" to shopId.trim().take(100),
                "shopName" to shopName.trim().take(120),
                "cityId" to cityId.name,
                "authorId" to uid,
                "authorName" to authorName.trim().ifEmpty { "Vecino" }.take(80),
                "rating" to rating.coerceIn(1, 5).toLong(),
                "tags" to cleanTags,
                "comment" to comment.trim().take(280),
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
