package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CityDatasets
import com.example.domain.GeoPricingEngine
import com.example.model.CityId
import com.example.model.CommunityShopRecord
import com.example.model.ServiceCategory
import com.example.model.ServiceModality
import com.example.model.ServiceProvider
import com.example.model.VehicleType
import com.example.ui.components.StorefrontQrDialog
import com.example.ui.components.shareStorefrontInvite
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LiveEmeraldContainer
import com.example.ui.theme.OpenDataPurple
import com.example.ui.theme.OpenDataPurpleContainer
import com.example.ui.theme.SurgeAmberContainer
import com.example.viewmodel.CloudListState

@Composable
fun ProviderModeScreen(
    cityId: CityId,
    cityProviders: List<ServiceProvider>,
    myShopsState: CloudListState<List<CommunityShopRecord>>,
    isSaving: Boolean,
    onToggleLiveStatus: (CommunityShopRecord) -> Unit,
    onDeleteShop: (String) -> Unit,
    onClaimListing: (ServiceProvider, String, Long, String) -> Unit,
    onRegisterNewShop: (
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
    ) -> Unit,
    onShareError: (String) -> Unit
) {
    val context = LocalContext.current
    val neighborhoods = remember(cityId) { CityDatasets.neighborhoodsFor(cityId) }
    val claimableOpenData = remember(cityProviders) {
        cityProviders.filter { it.openDataListing && !it.claimedByUser }
    }
    var listingToClaim by remember { mutableStateOf<ServiceProvider?>(null) }
    var qrShopDialog by remember { mutableStateOf<CommunityShopRecord?>(null) }

    // Rapid 3-step merchant onboarding wizard state
    var wizardStep by rememberSaveable(cityId) { mutableIntStateOf(1) }
    var businessName by rememberSaveable(cityId) { mutableStateOf("") }
    var tradeHeadline by rememberSaveable(cityId) { mutableStateOf("") }
    var selectedCategory by rememberSaveable(cityId) { mutableStateOf(ServiceCategory.ALMACEN) }
    var selectedModality by rememberSaveable(cityId) { mutableStateOf(ServiceModality.ON_SITE) }
    var selectedNeighborhood by rememberSaveable(cityId) {
        mutableStateOf(neighborhoods.firstOrNull()?.name ?: "")
    }
    var selectedVehicle by rememberSaveable(cityId) { mutableStateOf(VehicleType.UTILITARIO) }
    var basePriceInput by rememberSaveable(cityId) {
        mutableStateOf(if (cityId == CityId.BUENOS_AIRES) "6500" else "14")
    }
    var perKmInput by rememberSaveable(cityId) {
        mutableStateOf(if (cityId == CityId.BUENOS_AIRES) "1800" else "3")
    }
    var openHourInput by rememberSaveable(cityId) { mutableStateOf("9") }
    var closeHourInput by rememberSaveable(cityId) { mutableStateOf("20") }
    var dailyOfferInput by rememberSaveable(cityId) { mutableStateOf("") }
    var dailyOfferBadgeInput by rememberSaveable(cityId) { mutableStateOf("20% OFF") }
    var couponInput by rememberSaveable(cityId) { mutableStateOf("VECINO10 · 10% OFF") }
    var featuredProductsInput by rememberSaveable(cityId) { mutableStateOf("") }
    var whatsappInput by rememberSaveable(cityId) { mutableStateOf("") }
    var bioInput by rememberSaveable(cityId) { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker for storefront preview
    var selectedPhotoBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()?.let { bmp ->
                selectedPhotoBitmap = bmp
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Modo Comercio · Mi Local",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Publicá tu comercio en el directorio compartido de la manzana, lanzá ofertas del día y compartí tu Kit QR de mostrador.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Section 1: User's published / claimed shops with live status toggle + QR Kit
        item {
            Text(
                text = "Tus comercios en la comunidad",
                style = MaterialTheme.typography.titleLarge
            )
        }

        when (myShopsState) {
            is CloudListState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is CloudListState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = myShopsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            is CloudListState.Success -> {
                val myShops = myShopsState.data
                if (myShops.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Todavía no sumaste tu comercio. Completá los 3 pasos de abajo para que todos los vecinos de tu barrio te encuentren hoy mismo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(myShops, key = { it.id }) { shop ->
                        val svcCity = CityId.fromRaw(shop.cityId)
                        val hoursText = if (shop.openHour == 0L && shop.closeHour >= 24L) {
                            "24 hs"
                        } else {
                            "${shop.openHour.toString().padStart(2, '0')}:00–${shop.closeHour.toString().padStart(2, '0')}:00"
                        }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(shop.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${shop.neighborhood} · ${svcCity.displayName} · ${
                                                GeoPricingEngine.formatPrice(shop.basePrice, svcCity)
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteShop(shop.id) },
                                        modifier = Modifier.testTag("delete_provider_${shop.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Dar de baja comercio"
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(hoursText, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (!shop.dailyOfferTitle.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = SurgeAmberContainer
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocalOffer,
                                                    contentDescription = null,
                                                    tint = Color(0xFF92400E),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = shop.dailyOfferDiscount ?: "Oferta activa",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFF78350F)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (shop.availableNow) {
                                            LiveEmeraldContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Text(
                                            text = if (shop.availableNow) "● VISIBLE PARA VECINOS" else "PAUSADO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (shop.availableNow) LiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                    Switch(
                                        checked = shop.availableNow,
                                        onCheckedChange = { onToggleLiveStatus(shop) },
                                        modifier = Modifier.testTag("toggle_live_${shop.id}")
                                    )
                                }

                                FilledTonalButton(
                                    onClick = { qrShopDialog = shop },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("open_qr_kit_${shop.id}"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Abrir Kit QR de mostrador y compartir")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Rapid 3-step registration wizard
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sumá tu comercio o servicio",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Paso $wizardStep de 3",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { wizardStep / 3f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )

                    when (wizardStep) {
                        1 -> {
                            Text("1. Rubro, nombre y foto de vidriera", style = MaterialTheme.typography.titleSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ServiceCategory.entries) { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = {
                                            selectedCategory = cat
                                            selectedModality = if (cat == ServiceCategory.FLETE) {
                                                ServiceModality.POINT_TO_POINT
                                            } else {
                                                ServiceModality.ON_SITE
                                            }
                                            if (cat.isLocalShop) {
                                                basePriceInput = if (cityId == CityId.BUENOS_AIRES) "6500" else "14"
                                            }
                                        },
                                        label = { Text(cat.labelFor(cityId)) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = businessName,
                                onValueChange = { businessName = it.take(90) },
                                label = { Text("Nombre del local o servicio") },
                                placeholder = { Text("Ej: Panadería La Esquina / Almacén Don Pepe") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_name_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = tradeHeadline,
                                onValueChange = { tradeHeadline = it.take(130) },
                                label = { Text("Qué ofrecés en una línea") },
                                placeholder = { Text("Ej: Facturas recién horneadas y café al paso") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_headline_input"),
                                shape = RoundedCornerShape(14.dp)
                            )

                            // Zero-permission Photo Picker preview
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("wizard_pick_photo_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (selectedPhotoBitmap != null) {
                                        "Cambiar foto de vidriera / oferta"
                                    } else {
                                        "Elegir foto de vidriera (Photo Picker)"
                                    }
                                )
                            }
                            selectedPhotoBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Vista previa de la foto del comercio",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }

                        2 -> {
                            Text("2. Barrio, horario y oferta de hoy (${cityId.currencyCode})", style = MaterialTheme.typography.titleSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(neighborhoods) { hood ->
                                    FilterChip(
                                        selected = selectedNeighborhood == hood.name,
                                        onClick = { selectedNeighborhood = hood.name },
                                        label = { Text(hood.name) }
                                    )
                                }
                            }
                            if (selectedCategory == ServiceCategory.FLETE) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(VehicleType.entries) { veh ->
                                        FilterChip(
                                            selected = selectedVehicle == veh,
                                            onClick = { selectedVehicle = veh },
                                            label = { Text(veh.label.substringBefore(" (")) }
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = basePriceInput,
                                    onValueChange = { v -> basePriceInput = v.filter { it.isDigit() }.take(8) },
                                    label = {
                                        Text(
                                            if (selectedCategory.isLocalShop) {
                                                "Combo ref. (${cityId.currencySymbol})"
                                            } else {
                                                "Tarifa base (${cityId.currencySymbol})"
                                            }
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("wizard_base_price_input"),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                if (selectedCategory == ServiceCategory.FLETE) {
                                    OutlinedTextField(
                                        value = perKmInput,
                                        onValueChange = { v -> perKmInput = v.filter { it.isDigit() }.take(6) },
                                        label = { Text("Por km (${cityId.currencySymbol})") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = openHourInput,
                                    onValueChange = { v -> openHourInput = v.filter { it.isDigit() }.take(2) },
                                    label = { Text("Abre (0–23h)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = closeHourInput,
                                    onValueChange = { v -> closeHourInput = v.filter { it.isDigit() }.take(2) },
                                    label = { Text("Cierra (1–24h)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                            OutlinedTextField(
                                value = dailyOfferInput,
                                onValueChange = { dailyOfferInput = it.take(110) },
                                label = { Text("Oferta relámpago de hoy (opcional)") },
                                placeholder = { Text("Ej: 2x1 en medialunas después de las 17h") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_daily_offer_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = dailyOfferBadgeInput,
                                    onValueChange = { dailyOfferBadgeInput = it.take(24) },
                                    label = { Text("Etiqueta promo") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = couponInput,
                                    onValueChange = { couponInput = it.take(36) },
                                    label = { Text("Cupón primera compra") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }

                        3 -> {
                            Text("3. Productos destacados y WhatsApp", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(
                                value = featuredProductsInput,
                                onValueChange = { featuredProductsInput = it.take(260) },
                                label = { Text("Hasta 5 productos destacados (separados por coma)") },
                                placeholder = { Text("Ej: Pan de campo, Café flat white, Budín de limón") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_products_input"),
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = whatsappInput,
                                onValueChange = { whatsappInput = it.take(40) },
                                label = { Text("WhatsApp para recibir pedidos") },
                                placeholder = {
                                    Text(if (cityId == CityId.BUENOS_AIRES) "+54 9 11 ..." else "+34 6...")
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_whatsapp_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = bioInput,
                                onValueChange = { bioInput = it.take(260) },
                                label = { Text("Historia o presentación de tu comercio") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (wizardStep > 1) {
                            OutlinedButton(
                                onClick = {
                                    validationError = null
                                    wizardStep -= 1
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Atrás")
                            }
                        }
                        Button(
                            onClick = {
                                validationError = null
                                when (wizardStep) {
                                    1 -> {
                                        if (businessName.trim().length < 2 || tradeHeadline.trim().length < 2) {
                                            validationError = "Completá el nombre del local y qué ofrecés."
                                        } else {
                                            wizardStep = 2
                                        }
                                    }

                                    2 -> {
                                        val bp = basePriceInput.toLongOrNull() ?: 0L
                                        val oh = openHourInput.toIntOrNull() ?: 9
                                        val ch = closeHourInput.toIntOrNull() ?: 20
                                        if (bp <= 0L) {
                                            validationError = "Ingresá un precio de referencia válido mayor a 0."
                                        } else if (oh !in 0..23 || ch !in 1..24) {
                                            validationError = "Revisá los horarios (apertura 0–23, cierre 1–24)."
                                        } else {
                                            wizardStep = 3
                                        }
                                    }

                                    3 -> {
                                        val bp = basePriceInput.toLongOrNull() ?: 1L
                                        val km = if (selectedCategory == ServiceCategory.FLETE) {
                                            perKmInput.toLongOrNull() ?: 0L
                                        } else 0L
                                        val oh = (openHourInput.toIntOrNull() ?: 9).coerceIn(0, 23)
                                        val ch = (closeHourInput.toIntOrNull() ?: 20).coerceIn(1, 24)
                                        val products = featuredProductsInput
                                            .split(",", "\n")
                                            .map { it.trim() }
                                            .filter { it.isNotBlank() }
                                            .take(5)

                                        onRegisterNewShop(
                                            businessName.trim(),
                                            tradeHeadline.trim(),
                                            selectedCategory,
                                            selectedModality,
                                            selectedNeighborhood.ifBlank { neighborhoods.first().name },
                                            bp,
                                            km,
                                            if (selectedCategory == ServiceCategory.FLETE) selectedVehicle else null,
                                            oh,
                                            ch,
                                            dailyOfferInput.trim(),
                                            dailyOfferBadgeInput.trim(),
                                            products,
                                            couponInput.trim(),
                                            whatsappInput.trim(),
                                            bioInput.trim()
                                        )
                                        businessName = ""
                                        tradeHeadline = ""
                                        dailyOfferInput = ""
                                        featuredProductsInput = ""
                                        whatsappInput = ""
                                        bioInput = ""
                                        selectedPhotoBitmap = null
                                        wizardStep = 1
                                    }
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                                .testTag("wizard_next_submit_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isSaving && wizardStep == 3) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(if (wizardStep < 3) "Siguiente" else "Publicar en la comunidad")
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Open Data Listing Claims
        if (claimableOpenData.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = OpenDataPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Fichas reclamables · ${cityId.openDataPortalName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            items(claimableOpenData, key = { it.id }) { listing ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, OpenDataPurple.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = OpenDataPurpleContainer
                            ) {
                                Text(
                                    text = "Sin reclamar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OpenDataPurple,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(listing.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${listing.neighborhood} · ${listing.category.labelFor(cityId)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { listingToClaim = listing },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_open_data_${listing.id}"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Reclamar")
                        }
                    }
                }
            }
        }
    }

    // Storefront QR Poster Dialog
    qrShopDialog?.let { shop ->
        StorefrontQrDialog(
            shop = shop,
            onDismiss = { qrShopDialog = null },
            onShare = {
                shareStorefrontInvite(
                    context = context,
                    shop = shop,
                    onError = onShareError
                )
            }
        )
    }

    // Claim confirmation dialog
    listingToClaim?.let { listing ->
        var claimPhone by remember(listing.id) { mutableStateOf("") }
        var claimPrice by remember(listing.id) { mutableStateOf(listing.basePrice.toString()) }
        var claimOffer by remember(listing.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { listingToClaim = null },
            icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = OpenDataPurple) },
            title = { Text("Reclamar ficha pública") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Vas a tomar el control de \"${listing.name}\" en ${listing.neighborhood}. Tu ficha será visible para toda la comunidad de Vuelta Manzana.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = claimPrice,
                        onValueChange = { v -> claimPrice = v.filter { it.isDigit() }.take(8) },
                        label = { Text("Precio / tarifa base (${listing.cityId.currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = claimPhone,
                        onValueChange = { claimPhone = it.take(40) },
                        label = { Text("WhatsApp comercial") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = claimOffer,
                        onValueChange = { claimOffer = it.take(100) },
                        label = { Text("Oferta de bienvenida (opcional)") },
                        placeholder = { Text("Ej: 15% OFF presentando la app") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val price = claimPrice.toLongOrNull() ?: listing.basePrice
                        onClaimListing(listing, claimPhone.trim(), price, claimOffer.trim())
                        listingToClaim = null
                    },
                    modifier = Modifier.testTag("confirm_claim_dialog_btn")
                ) {
                    Text("Confirmar reclamo")
                }
            },
            dismissButton = {
                TextButton(onClick = { listingToClaim = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
