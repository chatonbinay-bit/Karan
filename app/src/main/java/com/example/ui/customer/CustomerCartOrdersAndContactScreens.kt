package com.example.ui.customer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.OrderWithItems
import com.example.data.model.MedicineEntity
import com.example.data.model.OrderStatus
import com.example.data.model.ShopSettingsEntity
import com.example.ui.components.BimalOfficialLogo
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.EmptyInventoryCard
import com.example.ui.components.RxComplianceNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusDemoBg
import com.example.ui.theme.StatusDemoFg
import com.example.ui.theme.StatusExpiredBg
import com.example.ui.theme.StatusExpiredFg
import com.example.ui.theme.StatusInStockBg
import com.example.ui.theme.StatusInStockFg
import com.example.ui.theme.StatusLowStockBg
import com.example.ui.theme.StatusLowStockFg
import com.example.ui.theme.StatusRxBg
import com.example.ui.theme.StatusRxFg
import com.example.utils.Formatters
import java.io.File

@Composable
fun CustomerCartScreen(
    medicines: List<MedicineEntity>,
    cart: Map<Long, Int>,
    uploadedPrescriptionPath: String?,
    onUpdateQty: (Long, Int) -> Unit,
    onAttachPrescription: (Uri) -> Unit,
    onClearPrescription: () -> Unit,
    onPlaceOrder: (name: String, phone: String, address: String, paymentMode: String, notes: String) -> Unit,
    onBrowseMedicines: () -> Unit
) {
    val cartLines = remember(medicines, cart) {
        cart.entries.mapNotNull { (id, qty) ->
            medicines.firstOrNull { it.id == id }?.let { med -> med to qty }
        }
    }
    val hasRxItems = cartLines.any { it.first.requiresPrescription }
    val subtotal = cartLines.sumOf { (med, qty) -> med.sellingPrice * qty }

    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var deliveryAddress by remember { mutableStateOf("Dewapur, Barauli, Gopalganj") }
    var paymentMode by remember { mutableStateOf("Cash on Delivery") }
    var prescriptionNotes by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachPrescription(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Shopping Cart • आपका कार्ट",
                hindiSubtitle = "${cartLines.sumOf { it.second }} items selected"
            )
        }

        if (cartLines.isEmpty()) {
            item {
                EmptyInventoryCard(
                    title = "Your cart is empty • कार्ट खाली है",
                    subtitle = "Browse medicines or upload your doctor's prescription to get started.",
                    icon = Icons.Filled.ShoppingCart,
                    action = {
                        Button(onClick = onBrowseMedicines) {
                            Text("Browse Medicines")
                        }
                    }
                )
            }
        } else {
            items(cartLines, key = { it.first.id }) { (med, qty) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(med.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${Formatters.formatInr(med.sellingPrice)} × $qty = ${Formatters.formatInr(med.sellingPrice * qty)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (med.requiresPrescription) {
                                Spacer(Modifier.height(4.dp))
                                StatusPill("Rx Required • पर्चा अनिवार्य", StatusRxBg, StatusRxFg)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateQty(med.id, -1) }) {
                                Icon(
                                    imageVector = if (qty == 1) Icons.Filled.Delete else Icons.Filled.Remove,
                                    contentDescription = "Decrease quantity"
                                )
                            }
                            Text(
                                text = qty.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            IconButton(
                                onClick = { onUpdateQty(med.id, 1) },
                                enabled = qty < med.availableStock
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                            }
                        }
                    }
                }
            }

            if (hasRxItems) {
                item {
                    RxComplianceNoticeCard()
                }
            }

            // Prescription Upload Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (hasRxItems) {
                                "Upload Doctor Prescription (Mandatory) • पर्चा अपलोड करें *"
                            } else {
                                "Upload Prescription (Optional) • पर्चा अपलोड करें"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )

                        if (uploadedPrescriptionPath != null) {
                            AsyncImage(
                                model = File(uploadedPrescriptionPath),
                                contentDescription = "Uploaded prescription image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Text("Change Photo")
                                }
                                OutlinedButton(onClick = onClearPrescription) {
                                    Text("Remove")
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_rx_verification_1796662232598),
                                    contentDescription = "Prescription upload illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Select a clear photo of your doctor's prescription for our pharmacist to verify.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("upload_prescription_btn")
                                    ) {
                                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Choose Photo")
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = prescriptionNotes,
                            onValueChange = { prescriptionNotes = it },
                            label = { Text("Doctor / Patient Note (Optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                    }
                }
            }

            // Delivery & Customer Info
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Delivery & Contact Details • पता और संपर्क",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text("Full Name • पूरा नाम *") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_name_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { customerPhone = it },
                            label = { Text("Mobile Number • मोबाइल नंबर *") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_phone_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = deliveryAddress,
                            onValueChange = { deliveryAddress = it },
                            label = { Text("Delivery Address / Pickup • पूरा पता *") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Cash on Delivery", "UPI on Delivery", "Shop Pickup").forEach { mode ->
                                FilterChip(
                                    selected = paymentMode == mode,
                                    onClick = { paymentMode = mode },
                                    label = { Text(mode) }
                                )
                            }
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Order Total • कुल राशि", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = Formatters.formatInr(subtotal),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        val canSubmit = !hasRxItems || uploadedPrescriptionPath != null
                        if (!canSubmit) {
                            Text(
                                text = "Attach a prescription image above to place this order.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = {
                                onPlaceOrder(
                                    customerName,
                                    customerPhone,
                                    deliveryAddress,
                                    paymentMode,
                                    prescriptionNotes
                                )
                            },
                            enabled = canSubmit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("place_order_button")
                        ) {
                            Text(if (hasRxItems) "Submit for Pharmacist Review" else "Place Order • ऑर्डर करें")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerOrdersScreen(
    orders: List<OrderWithItems>,
    hasDemoData: Boolean
) {
    var searchPhoneOrOrder by remember { mutableStateOf("") }
    val filtered = remember(orders, searchPhoneOrOrder) {
        if (searchPhoneOrOrder.isBlank()) orders
        else orders.filter {
            it.order.orderNumber.contains(searchPhoneOrOrder, ignoreCase = true) ||
                it.order.customerPhone.contains(searchPhoneOrOrder, ignoreCase = true) ||
                it.order.customerName.contains(searchPhoneOrOrder, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Order Tracking • ऑर्डर स्थिति",
                hindiSubtitle = "Track live prescription review & delivery status"
            )
        }

        if (hasDemoData) {
            item { DemoModeBanner() }
        }

        item {
            OutlinedTextField(
                value = searchPhoneOrOrder,
                onValueChange = { searchPhoneOrOrder = it },
                label = { Text("Search by Order # or Mobile Number") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyInventoryCard(
                    title = "No orders found • कोई ऑर्डर नहीं मिला",
                    subtitle = "Orders placed from your cart will appear here with real-time pharmacist approval and delivery updates.",
                    icon = Icons.Filled.ReceiptLong
                )
            }
        } else {
            items(filtered, key = { it.order.id }) { item ->
                CustomerOrderTrackingCard(item)
            }
        }
    }
}

@Composable
private fun CustomerOrderTrackingCard(orderWithItems: OrderWithItems) {
    val order = orderWithItems.order
    val status = OrderStatus.fromString(order.status)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (order.isDemo) {
                        StatusPill("DEMO", StatusDemoBg, StatusDemoFg)
                    }
                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium)
                }
                val (bg, fg) = when (status) {
                    OrderStatus.PENDING_PHARMACIST_REVIEW -> StatusLowStockBg to StatusLowStockFg
                    OrderStatus.REJECTED -> StatusExpiredBg to StatusExpiredFg
                    OrderStatus.DELIVERED, OrderStatus.PHARMACIST_APPROVED -> StatusInStockBg to StatusInStockFg
                    else -> StatusRxBg to StatusRxFg
                }
                StatusPill("${status.labelEn} • ${status.labelHi}", bg, fg)
            }

            Text(
                text = "${order.customerName} (${order.customerPhone}) • ${Formatters.formatDateTime(order.placedAtMillis)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            orderWithItems.items.forEach { line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${line.quantity} × ${line.medicineName}" + if (line.requiresPrescription) " [Rx]" else "",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = Formatters.formatInr(line.unitPrice * line.quantity),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total (${order.paymentMode})", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = Formatters.formatInr(order.totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (order.pharmacistReviewedBy != null) {
                Surface(
                    color = if (status == OrderStatus.REJECTED) StatusExpiredBg else StatusInStockBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = if (status == OrderStatus.REJECTED) StatusExpiredFg else StatusInStockFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        val msg = if (status == OrderStatus.REJECTED) {
                            "Rejected by ${order.pharmacistReviewedBy}: ${order.rejectionReason ?: "Invalid prescription"}"
                        } else {
                            "Approved by Registered Pharmacist: ${order.pharmacistReviewedBy} (${order.pharmacistLicenseNo ?: ""})"
                        }
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (status == OrderStatus.REJECTED) StatusExpiredFg else StatusInStockFg
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerContactShopScreen(
    settings: ShopSettingsEntity,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Contact Shop • दुकान से संपर्क करें",
                hindiSubtitle = settings.shopName
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BimalOfficialLogo(size = 64.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(settings.shopName, style = MaterialTheme.typography.headlineSmall)
                            Text("Trusted Community Pharmacy", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    HorizontalDivider()

                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Address • पता", style = MaterialTheme.typography.labelLarge)
                            Text(settings.address, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Phone • फ़ोन नंबर", style = MaterialTheme.typography.labelLarge)
                            Text(settings.phone, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (settings.drugLicenseNo.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Drug License & GSTIN", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "DL: ${settings.drugLicenseNo}  |  GSTIN: ${settings.gstin}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.phone}"))
                                context.startActivity(dialIntent)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Call Shop")
                        }
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Address", "${settings.shopName}, ${settings.address}"))
                                onShowMessage("Shop address copied")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Address")
                        }
                    }
                }
            }
        }

        item {
            RxComplianceNoticeCard()
        }
    }
}
