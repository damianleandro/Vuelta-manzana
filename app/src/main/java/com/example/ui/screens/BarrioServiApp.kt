package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.BarrioAiService
import com.example.data.BarrioFirestoreRepository
import com.example.domain.GeoPricingEngine
import com.example.firebase.authStateFlow
import com.example.firebase.signOutUser
import com.example.model.BookingStatus
import com.example.ui.components.AiAssistantSearchBar
import com.example.ui.components.CategoryAndFilterRow
import com.example.ui.components.CityHeroHeader
import com.example.ui.components.ContextualFactorsBanner
import com.example.ui.components.DailyOffersCarousel
import com.example.ui.components.InteractiveNeighborhoodMap
import com.example.ui.components.NeighborReviewDialog
import com.example.ui.components.ProviderCard
import com.example.ui.components.ProviderDetailSheet
import com.example.ui.components.QuoteAndBookingSheet
import com.example.ui.components.openWhatsAppOrder
import com.example.viewmodel.BarrioServiViewModel
import com.example.viewmodel.CloudListState
import com.example.viewmodel.MainTab
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun BarrioServiRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val displayName = user.displayName ?: user.email ?: "Vecino"
        key(user.uid) {
            val viewModel: BarrioServiViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        BarrioServiViewModel(
                            repository = BarrioFirestoreRepository(db),
                            aiService = BarrioAiService(),
                            currentUserId = user.uid,
                            currentUserDisplayName = displayName
                        )
                    }
                }
            )
            BarrioServiHome(
                viewModel = viewModel,
                userDisplayName = displayName
            )
        }
    }
}

private data class NavDest(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainDestinations = listOf(
    NavDest(MainTab.EXPLORE, "Explorar", Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavDest(MainTab.MAP, "Mapa", Icons.Rounded.Map, Icons.Outlined.Map),
    NavDest(MainTab.BOOKINGS, "Pedidos", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    NavDest(MainTab.PROVIDER, "Mi Local", Icons.Rounded.Storefront, Icons.Outlined.Storefront)
)

@Composable
private fun BarrioServiHome(
    viewModel: BarrioServiViewModel,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeFactors by viewModel.activeFactors.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val cityProviders by viewModel.cityProviders.collectAsStateWithLifecycle()
    val dailyOffersProviders by viewModel.dailyOffersProviders.collectAsStateWithLifecycle()
    val filteredProviders by viewModel.filteredProviders.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val myShopsState by viewModel.myShopsState.collectAsStateWithLifecycle()
    val communityReviews by viewModel.communityReviews.collectAsStateWithLifecycle()
    val selectedMapProviderId by viewModel.selectedMapProviderId.collectAsStateWithLifecycle()
    val detailProvider by viewModel.detailProvider.collectAsStateWithLifecycle()
    val quoteDraft by viewModel.quoteDraft.collectAsStateWithLifecycle()
    val reviewTargetProvider by viewModel.reviewTargetProvider.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val activeBookingsCount = (bookingsState as? CloudListState.Success)?.data?.count {
        val status = BookingStatus.fromRaw(it.status)
        status == BookingStatus.CONFIRMED || status == BookingStatus.IN_PROGRESS
    } ?: 0

    LaunchedEffect(feedbackMessage) {
        feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeFeedbackMessage()
        }
    }

    // Handle system back on secondary tabs
    BackHandler(enabled = activeTab != MainTab.EXPLORE) {
        viewModel.selectTab(MainTab.EXPLORE)
    }

    val handleSignOut: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        mainDestinations.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    if (dest.tab == MainTab.BOOKINGS && activeBookingsCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text("$activeBookingsCount") }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_tab_${dest.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        mainDestinations.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    if (dest.tab == MainTab.BOOKINGS && activeBookingsCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$activeBookingsCount") } }) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    }
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_tab_${dest.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (activeTab) {
                        MainTab.EXPLORE -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    CityHeroHeader(
                                        selectedCity = selectedCity,
                                        userDisplayName = userDisplayName,
                                        onSelectCity = viewModel::selectCity,
                                        onSignOut = handleSignOut
                                    )
                                }
                                item {
                                    DailyOffersCarousel(
                                        offersProviders = dailyOffersProviders,
                                        onOpenDetail = viewModel::openProviderDetail
                                    )
                                }
                                item {
                                    AiAssistantSearchBar(
                                        cityId = selectedCity,
                                        aiState = aiState,
                                        onAskAi = viewModel::askAiAssistant,
                                        onDismissAi = viewModel::dismissAiBanner
                                    )
                                }
                                item {
                                    CategoryAndFilterRow(
                                        cityId = selectedCity,
                                        filters = filters,
                                        onSelectCategory = viewModel::selectCategory,
                                        onToggleAvailableNow = viewModel::toggleOnlyAvailableNow,
                                        onToggleOffersToday = viewModel::toggleOnlyOffersToday,
                                        onToggleOpenData = viewModel::toggleOnlyOpenData,
                                        onClearAll = viewModel::clearAllFilters
                                    )
                                }
                                item {
                                    ContextualFactorsBanner(
                                        activeFactors = activeFactors,
                                        onToggleFactor = viewModel::toggleContextualFactor
                                    )
                                }
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${filteredProviders.size} comercios y servicios en ${selectedCity.displayName}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        TextButton(
                                            onClick = { viewModel.selectTab(MainTab.MAP) },
                                            modifier = Modifier.testTag("explore_jump_map")
                                        ) {
                                            Text(
                                                text = "Ver mapa →",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }

                                if (filteredProviders.isEmpty()) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(32.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.SearchOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Text(
                                                text = "No encontramos comercios con esos filtros",
                                                style = MaterialTheme.typography.titleMedium,
                                                textAlign = TextAlign.Center
                                            )
                                            Button(
                                                onClick = viewModel::clearAllFilters,
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text("Mostrar todos en ${selectedCity.displayName}")
                                            }
                                        }
                                    }
                                } else {
                                    items(filteredProviders, key = { it.id }) { provider ->
                                        ProviderCard(
                                            provider = provider,
                                            originNeighborhoodName = filters.originNeighborhood,
                                            onOpenDetail = { viewModel.openProviderDetail(provider) },
                                            onOpenQuote = { viewModel.openQuoteSheet(provider) }
                                        )
                                    }
                                }
                            }
                        }

                        MainTab.MAP -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Mapa de ${selectedCity.displayName}",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        Text(
                                            text = "Tocá cualquier comercio o tarifa · Pellizcá para zoom",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${filteredProviders.size} pines",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                CategoryAndFilterRow(
                                    cityId = selectedCity,
                                    filters = filters,
                                    onSelectCategory = viewModel::selectCategory,
                                    onToggleAvailableNow = viewModel::toggleOnlyAvailableNow,
                                    onToggleOffersToday = viewModel::toggleOnlyOffersToday,
                                    onToggleOpenData = viewModel::toggleOnlyOpenData,
                                    onClearAll = viewModel::clearAllFilters
                                )

                                InteractiveNeighborhoodMap(
                                    cityId = selectedCity,
                                    providers = filteredProviders,
                                    selectedProviderId = selectedMapProviderId,
                                    originNeighborhoodName = filters.originNeighborhood,
                                    destinationNeighborhoodName = filters.destinationNeighborhood,
                                    activeFactors = activeFactors,
                                    onSelectProvider = viewModel::selectMapProvider,
                                    onOpenDetail = viewModel::openProviderDetail,
                                    onOpenQuote = viewModel::openQuoteSheet,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                            }
                        }

                        MainTab.BOOKINGS -> {
                            BookingsScreen(
                                bookingsState = bookingsState,
                                onAdvanceStatus = viewModel::advanceBookingStatus,
                                onDeleteBooking = viewModel::deleteBooking,
                                onLeaveReview = viewModel::openReviewForBooking,
                                onExploreClick = { viewModel.selectTab(MainTab.EXPLORE) }
                            )
                        }

                        MainTab.PROVIDER -> {
                            ProviderModeScreen(
                                cityId = selectedCity,
                                cityProviders = cityProviders,
                                myShopsState = myShopsState,
                                isSaving = isSaving,
                                onToggleLiveStatus = viewModel::toggleShopLiveStatus,
                                onDeleteShop = viewModel::deleteShop,
                                onClaimListing = viewModel::claimOpenDataListing,
                                onRegisterNewShop = viewModel::registerNewShop,
                                onShareError = viewModel::showFeedback
                            )
                        }
                    }
                }
            }
        }
    }

    // Modals
    detailProvider?.let { provider ->
        val shopReviews = remember(communityReviews, provider.id) {
            communityReviews.filter { it.shopId == provider.id }
        }
        ProviderDetailSheet(
            provider = provider,
            reviews = shopReviews,
            onDismiss = viewModel::dismissProviderDetail,
            onOpenQuote = viewModel::openQuoteSheet,
            onWhatsAppClick = { target ->
                val msg = buildString {
                    append("¡Hola ${target.name}! Te escribo desde Vuelta Manzana ")
                    append("(${target.neighborhood}). ")
                    if (!target.dailyOfferTitle.isNullOrBlank()) {
                        append("Vi la oferta de hoy: \"${target.dailyOfferTitle}\". ")
                    }
                    append("¿Me pasás disponibilidad para hacer un pedido?")
                }
                openWhatsAppOrder(
                    context = context,
                    phoneRaw = target.whatsappHandle,
                    message = msg,
                    onError = viewModel::showFeedback
                )
            },
            onLeaveReview = { target ->
                viewModel.openReviewDialog(target)
            },
            onJumpToClaim = {
                viewModel.dismissProviderDetail()
                viewModel.selectTab(MainTab.PROVIDER)
            }
        )
    }

    quoteDraft?.let { draft ->
        QuoteAndBookingSheet(
            draft = draft,
            activeFactors = activeFactors,
            isSaving = isSaving,
            onUpdateDraft = viewModel::updateQuoteDraft,
            onDismiss = viewModel::dismissQuoteSheet,
            onWhatsAppQuote = { currentDraft, totalPrice, summary ->
                val priceFormatted = GeoPricingEngine.formatPrice(totalPrice, currentDraft.provider.cityId)
                val msg = buildString {
                    append("¡Hola ${currentDraft.provider.name}! Armé este pedido en Vuelta Manzana:\n")
                    append("• Zona: ${currentDraft.originNeighborhood}")
                    if (currentDraft.provider.category.name == "FLETE") {
                        append(" → ${currentDraft.destinationNeighborhood}")
                    }
                    append("\n• Detalle: $summary\n")
                    append("• Estimado: $priceFormatted")
                    if (currentDraft.notes.isNotBlank()) {
                        append("\n• Nota: ${currentDraft.notes}")
                    }
                }
                openWhatsAppOrder(
                    context = context,
                    phoneRaw = currentDraft.provider.whatsappHandle,
                    message = msg,
                    onError = viewModel::showFeedback
                )
            },
            onConfirmBooking = viewModel::confirmBooking
        )
    }

    reviewTargetProvider?.let { target ->
        NeighborReviewDialog(
            provider = target,
            isSaving = isSaving,
            onDismiss = viewModel::dismissReviewDialog,
            onSubmit = { rating, tags, comment ->
                viewModel.submitNeighborReview(target, rating, tags, comment)
            }
        )
    }
}
