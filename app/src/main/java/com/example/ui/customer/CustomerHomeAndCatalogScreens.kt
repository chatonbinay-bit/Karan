package com.example.ui.customer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ExpiryStatus
import com.example.data.model.MedicineCategory
import com.example.data.model.MedicineEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.expiryStatus
import com.example.data.model.isSellable
import com.example.ui.CustomerTab
import com.example.ui.components.BimalOfficialLogo
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyInventoryCard
import com.example.ui.components.MedicineStatusBadges
import com.example.ui.components.RxComplianceNoticeCard
import com.example.ui.components.SectionHeader
import com.example.utils.Formatters

@Composable
fun CustomerHomeScreen(
    settings: ShopSettingsEntity,
    medicines: List<MedicineEntity>,
    hasDemoData: Boolean,
    cartCounts: Map<Long, Int>,
    onNavigateTab: (CustomerTab) -> Unit,
    onSelectCategory: (MedicineCategory) -> Unit,
    onOpenMedicine: (Long) -> Unit,
    onAddToCart: (MedicineEntity) -> Unit,
    onOpenAdmin: () -> Unit,
    onLoadDemo: () -> Unit
) {
    val availableMedicines = remember(medicines) {
        medicines.filter { it.isSellable(alertDaysCheck(settings.expiryAlertDays)) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (hasDemoData) {
            item {
                DemoModeBanner()
            }
        }

        // Hero Banner featuring real uploaded Bimal Medical Hall photo
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                    ) {
                        val isTabletWidth = maxWidth >= 560.dp
                        val bannerHeight = if (isTabletWidth) 360.dp else 330.dp

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(bannerHeight)
                                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                                .background(Color(0xFF0A241B))
                        ) {
                            if (isTabletWidth) {
                                // Subtle atmospheric backdrop so portrait photo shows full face & shelves cleanly on wide tablets
                                Image(
                                    painter = painterResource(id = R.drawable.img_bimal_real_shop),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alignment = BiasAlignment(0f, -0.25f),
                                    alpha = 0.28f,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Image(
                                    painter = painterResource(id = R.drawable.img_bimal_real_shop),
                                    contentDescription = "Bimal Medical Hall real shop and shopkeeper",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("home_real_shop_banner")
                                )
                            } else {
                                // Mobile framing biased upward to keep shopkeeper's face and medicine shelves clearly visible
                                Image(
                                    painter = painterResource(id = R.drawable.img_bimal_real_shop),
                                    contentDescription = "Bimal Medical Hall real shop and shopkeeper",
                                    contentScale = ContentScale.Crop,
                                    alignment = BiasAlignment(0f, -0.26f),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("home_real_shop_banner")
                                )
                            }

                            // Subtle bottom dark gradient so shopkeeper face stays bright while heading & location remain crisp
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color.Transparent,
                                                0.52f to Color.Transparent,
                                                0.76f to Color(0x88031A12),
                                                1.0f to Color(0xE602140E)
                                            )
                                        )
                                    )
                            )

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                BimalOfficialLogo(
                                    size = 64.dp,
                                    modifier = Modifier.testTag("customer_home_header_logo")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "BIMAL MEDICAL HALL",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = Color(0xFFB7F7DF),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Dewapur, Barauli, Gopalganj, Bihar",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE7FFF5),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TrustChip(
                                icon = Icons.Filled.VerifiedUser,
                                text = "Pharmacist Verified Rx",
                                modifier = Modifier.weight(1f)
                            )
                            TrustChip(
                                icon = Icons.Filled.CheckCircle,
                                text = "Fresh Non-Expired Stock",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onNavigateTab(CustomerTab.CATALOG) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_browse_medicines_btn")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Search Medicines")
                            }
                            OutlinedButton(
                                onClick = { onNavigateTab(CustomerTab.CART) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_upload_rx_btn")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Rx / पर्चा")
                            }
                        }
                    }
                }
            }
        }

        // Categories
        item {
            SectionHeader(
                title = "Categories • श्रेणियाँ",
                hindiSubtitle = "दवा की श्रेणी चुनें"
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MedicineCategory.entries.forEach { cat ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectCategory(cat) },
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Category,
                                contentDescription = cat.displayEn,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = cat.displayEn,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = cat.displayHi,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Rx Compliance Card
        item {
            RxComplianceNoticeCard()
        }

        // Available Medicines Section
        item {
            SectionHeader(
                title = "Available Medicines • उपलब्ध दवाइयां",
                hindiSubtitle = "${availableMedicines.size} items ready to order",
                trailing = {
                    androidx.compose.material3.TextButton(onClick = { onNavigateTab(CustomerTab.CATALOG) }) {
                        Text("View All")
                    }
                }
            )
        }

        if (availableMedicines.isEmpty()) {
            item {
                EmptyInventoryCard(
                    title = "Store Catalog Empty • अभी कोई दवा दर्ज नहीं है",
                    subtitle = "No real store inventory has been added yet. Store staff can add medicines in the Admin Panel, or you can preview the layout with clearly-labeled DEMO data.",
                    icon = Icons.Filled.LocalPharmacy,
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onOpenAdmin) {
                                Text("Admin Setup")
                            }
                            OutlinedButton(onClick = onLoadDemo) {
                                Text("Load DEMO Data")
                            }
                        }
                    }
                )
            }
        } else {
            items(availableMedicines.take(8), key = { it.id }) { med ->
                CustomerMedicineCard(
                    medicine = med,
                    alertDays = settings.expiryAlertDays,
                    inCartQty = cartCounts[med.id] ?: 0,
                    onClick = { onOpenMedicine(med.id) },
                    onAddToCart = { onAddToCart(med) }
                )
            }
        }

        // Contact Strip
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Need Help? • मदद चाहिए?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Call ${settings.shopName} (${settings.phone})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Button(onClick = { onNavigateTab(CustomerTab.CONTACT) }) {
                        Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Contact")
                    }
                }
            }
        }
    }
}

private fun alertDaysCheck(days: Int): Long = System.currentTimeMillis()

@Composable
private fun TrustChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CustomerCatalogScreen(
    medicines: List<MedicineEntity>,
    settings: ShopSettingsEntity,
    hasDemoData: Boolean,
    initialCategory: MedicineCategory?,
    cartCounts: Map<Long, Int>,
    onOpenMedicine: (Long) -> Unit,
    onAddToCart: (MedicineEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var onlyAvailable by remember { mutableStateOf(true) }

    val filtered = remember(medicines, query, selectedCategory, onlyAvailable) {
        medicines.filter { med ->
            val matchesQuery = query.isBlank() ||
                med.name.contains(query, ignoreCase = true) ||
                med.genericName.contains(query, ignoreCase = true) ||
                med.companyName.contains(query, ignoreCase = true)
            val matchesCat = selectedCategory == null ||
                MedicineCategory.fromString(med.category) == selectedCategory
            val matchesAvail = !onlyAvailable || med.isSellable()
            matchesQuery && matchesCat && matchesAvail
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (hasDemoData) {
                DemoModeBanner()
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_search_input"),
                placeholder = { Text("Search medicine, salt, or company • दवा खोजें") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = onlyAvailable,
                    onClick = { onlyAvailable = !onlyAvailable },
                    label = { Text("Available Only • उपलब्ध") }
                )
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All Categories") }
                )
                MedicineCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text("${cat.displayEn} (${cat.displayHi})") }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyInventoryCard(
                        title = "No matching medicines found",
                        subtitle = "Try another keyword or clear category filters."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { med ->
                    CustomerMedicineCard(
                        medicine = med,
                        alertDays = settings.expiryAlertDays,
                        inCartQty = cartCounts[med.id] ?: 0,
                        onClick = { onOpenMedicine(med.id) },
                        onAddToCart = { onAddToCart(med) }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerMedicineCard(
    medicine: MedicineEntity,
    alertDays: Int,
    inCartQty: Int,
    onClick: () -> Unit,
    onAddToCart: () -> Unit
) {
    val sellable = medicine.isSellable()
    val isExpired = medicine.expiryStatus(alertDays = alertDays) == ExpiryStatus.EXPIRED
    val cat = MedicineCategory.fromString(medicine.category)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("customer_medicine_card_${medicine.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = medicine.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (medicine.genericName.isNotBlank()) {
                        Text(
                            text = medicine.genericName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "${medicine.companyName} • ${cat.displayEn} (${cat.displayHi})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatInr(medicine.sellingPrice),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (medicine.mrp > medicine.sellingPrice) {
                        Text(
                            text = "MRP ${Formatters.formatInr(medicine.mrp)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                }
            }

            MedicineStatusBadges(medicine = medicine, alertDays = alertDays)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Exp: ${Formatters.formatExpiry(medicine.expiryDateMillis)} • Batch ${medicine.batchNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onAddToCart,
                    enabled = sellable && inCartQty < medicine.availableStock,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (sellable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            isExpired -> "Expired"
                            medicine.availableStock <= 0 -> "Unavailable"
                            inCartQty > 0 -> "In Cart ($inCartQty)"
                            else -> "Add • जोड़ें"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerMedicineDetailScreen(
    medicine: MedicineEntity,
    alertDays: Int,
    inCartQty: Int,
    onBack: () -> Unit,
    onAddToCart: () -> Unit
) {
    BackHandler(onBack = onBack)
    val sellable = medicine.isSellable()
    val isExpired = medicine.expiryStatus(alertDays = alertDays) == ExpiryStatus.EXPIRED
    val cat = MedicineCategory.fromString(medicine.category)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Medicine Details • दवा का विवरण",
                style = MaterialTheme.typography.titleLarge
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Medication,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(12.dp)
                                .size(32.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = medicine.name,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        if (medicine.genericName.isNotBlank()) {
                            Text(
                                text = "Composition: ${medicine.genericName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                MedicineStatusBadges(medicine = medicine, alertDays = alertDays)

                HorizontalDivider()

                DetailLine("Company / Manufacturer", medicine.companyName)
                DetailLine("Category", "${cat.displayEn} (${cat.displayHi})")
                DetailLine("Batch Number", medicine.batchNumber)
                DetailLine("Expiry Date", Formatters.formatExpiry(medicine.expiryDateMillis))
                DetailLine(
                    "Availability",
                    when {
                        isExpired -> "Expired — Blocked from sale"
                        medicine.availableStock <= 0 -> "Out of Stock (0 units)"
                        else -> "${medicine.availableStock} units available"
                    }
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Price • कीमत", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = Formatters.formatInr(medicine.sellingPrice),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (medicine.mrp > medicine.sellingPrice) {
                        val pct = (((medicine.mrp - medicine.sellingPrice) / medicine.mrp) * 100).toInt()
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "MRP ${Formatters.formatInr(medicine.mrp)}",
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Text(
                                text = "Save $pct%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (medicine.requiresPrescription) {
            RxComplianceNoticeCard()
        }

        Button(
            onClick = onAddToCart,
            enabled = sellable && inCartQty < medicine.availableStock,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("detail_add_to_cart_btn")
        ) {
            Icon(Icons.Filled.AddShoppingCart, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = when {
                    isExpired -> "Expired Medicine Cannot Be Sold"
                    medicine.availableStock <= 0 -> "Currently Out of Stock"
                    inCartQty > 0 -> "Add Another ($inCartQty in Cart)"
                    else -> "Add to Cart • कार्ट में जोड़ें"
                }
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
