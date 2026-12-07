package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.BillWithItems
import com.example.data.local.OrderWithItems
import com.example.data.model.CustomerOrderEntity
import com.example.data.model.ExpiryStatus
import com.example.data.model.MedicineEntity
import com.example.data.model.OrderStatus
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.StaffAccountEntity
import com.example.data.model.StaffRole
import com.example.data.model.expiryStatus
import com.example.data.model.isSellable
import com.example.ui.components.EmptyInventoryCard
import com.example.ui.components.MedicineStatusBadges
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
import com.example.utils.InvoicePrinter
import java.io.File

@Composable
fun AdminBillingScreen(
    staff: StaffAccountEntity,
    medicines: List<MedicineEntity>,
    billCart: Map<Long, Int>,
    bills: List<BillWithItems>,
    settings: ShopSettingsEntity,
    onAddToBill: (MedicineEntity) -> Unit,
    onUpdateBillQty: (Long, Int) -> Unit,
    onClearBill: () -> Unit,
    onCompleteBill: (name: String, phone: String, discountPct: Double, paymentMode: String, onCreated: (Long) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val role = StaffRole.fromString(staff.role)
    val maxDiscount = if (role == StaffRole.ADMIN) 50.0 else minOf(role.maxDiscountPercent, settings.maxStaffDiscountPercent)

    var subTab by remember { mutableStateOf(0) } // 0 = New Bill, 1 = Sales History
    var medQuery by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var discountInput by remember { mutableStateOf("0") }
    var paymentMode by remember { mutableStateOf("Cash") }
    var pendingPdfBill by remember { mutableStateOf<BillWithItems?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val bill = pendingPdfBill
        if (uri != null && bill != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    InvoicePrinter.writeInvoicePdfToStream(out, bill, settings)
                }
                onShowMessage("Invoice PDF saved.")
            } catch (e: Exception) {
                onShowMessage("PDF export failed: ${e.message}")
            }
        }
        pendingPdfBill = null
    }

    val cartLines = remember(medicines, billCart) {
        billCart.entries.mapNotNull { (id, qty) ->
            medicines.firstOrNull { it.id == id }?.let { it to qty }
        }
    }
    val subtotal = cartLines.sumOf { (m, q) -> m.sellingPrice * q }
    val discountPct = (discountInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val discountAmt = subtotal * (discountPct / 100.0)
    val netTotal = (subtotal - discountAmt).coerceAtLeast(0.0)

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Create Bill / POS") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Sales History (${bills.size})") })
        }

        if (subTab == 0) {
            val matchingMeds = remember(medicines, medQuery) {
                if (medQuery.isBlank()) medicines.take(8)
                else medicines.filter {
                    it.name.contains(medQuery, ignoreCase = true) ||
                        it.barcode.contains(medQuery, ignoreCase = true) ||
                        it.batchNumber.contains(medQuery, ignoreCase = true)
                }.take(12)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = medQuery,
                        onValueChange = { medQuery = it },
                        label = { Text("Add medicine by name, batch, or barcode") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                items(matchingMeds, key = { "pick_${it.id}" }) { med ->
                    val sellable = med.isSellable()
                    val isExpired = med.expiryStatus(alertDays = settings.expiryAlertDays) == ExpiryStatus.EXPIRED
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(med.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${Formatters.formatInr(med.sellingPrice)} • Batch ${med.batchNumber} • Exp ${Formatters.formatExpiry(med.expiryDateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                MedicineStatusBadges(medicine = med, alertDays = settings.expiryAlertDays)
                            }
                            Button(
                                onClick = { onAddToBill(med) },
                                enabled = sellable,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(if (isExpired) "Blocked" else if (med.availableStock <= 0) "Empty" else "+ Add")
                            }
                        }
                    }
                }

                if (cartLines.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Current Bill Items", style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = onClearBill) { Text("Clear") }
                                }

                                cartLines.forEach { (med, qty) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(med.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${Formatters.formatInr(med.sellingPrice)} × $qty = ${Formatters.formatInr(med.sellingPrice * qty)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onUpdateBillQty(med.id, -1) }) {
                                                Icon(if (qty == 1) Icons.Filled.Delete else Icons.Filled.Remove, contentDescription = "Decrease")
                                            }
                                            Text(qty.toString(), style = MaterialTheme.typography.titleSmall)
                                            IconButton(onClick = { onUpdateBillQty(med.id, 1) }, enabled = qty < med.availableStock) {
                                                Icon(Icons.Filled.Add, contentDescription = "Increase")
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider()

                                OutlinedTextField(
                                    value = customerName,
                                    onValueChange = { customerName = it },
                                    label = { Text("Customer Name (Optional)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = customerPhone,
                                        onValueChange = { customerPhone = it },
                                        label = { Text("Phone") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = discountInput,
                                        onValueChange = { discountInput = it },
                                        label = { Text("Discount % (Max ${maxDiscount.toInt()}%)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Cash", "UPI", "Card").forEach { mode ->
                                        FilterChip(
                                            selected = paymentMode == mode,
                                            onClick = { paymentMode = mode },
                                            label = { Text(mode) }
                                        )
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
                                    Text(Formatters.formatInr(subtotal), style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Discount ($discountPct%)", style = MaterialTheme.typography.bodyMedium)
                                    Text("-${Formatters.formatInr(discountAmt)}", style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Net Payable", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        Formatters.formatInr(netTotal),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Button(
                                    onClick = {
                                        onCompleteBill(customerName, customerPhone, discountPct, paymentMode) {
                                            customerName = ""
                                            customerPhone = ""
                                            discountInput = "0"
                                            subTab = 1
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("generate_bill_btn")
                                ) {
                                    Text("Generate Bill & Deduct Stock")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (bills.isEmpty()) {
                    item {
                        EmptyInventoryCard(
                            title = "No bills generated yet",
                            subtitle = "Create a customer bill in the POS tab to print or export PDF invoices.",
                            icon = Icons.Filled.Receipt
                        )
                    }
                } else {
                    items(bills, key = { it.bill.id }) { billWithItems ->
                        val b = billWithItems.bill
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (b.isDemo) StatusPill("DEMO", StatusDemoBg, StatusDemoFg)
                                        Text(b.billNumber, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        Formatters.formatInr(b.netTotal),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    "${b.customerName} • ${b.paymentMode} • ${Formatters.formatDateTime(b.billedAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                billWithItems.items.forEach { line ->
                                    Text(
                                        "• ${line.quantity} × ${line.medicineName} (${Formatters.formatInr(line.lineTotal)})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { InvoicePrinter.printInvoice(context, billWithItems, settings) }
                                    ) {
                                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Print")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pendingPdfBill = billWithItems
                                            savePdfLauncher.launch("${b.billNumber}.pdf")
                                        }
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save PDF")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminOrdersScreen(
    staff: StaffAccountEntity,
    orders: List<OrderWithItems>,
    onAdvanceOrder: (CustomerOrderEntity, OrderStatus) -> Unit,
    onRejectOrder: (CustomerOrderEntity, String) -> Unit
) {
    val role = StaffRole.fromString(staff.role)
    var showOnlyPendingRx by remember { mutableStateOf(false) }
    var previewRxPath by remember { mutableStateOf<String?>(null) }
    var rejectingOrder by remember { mutableStateOf<CustomerOrderEntity?>(null) }

    val filtered = remember(orders, showOnlyPendingRx) {
        if (!showOnlyPendingRx) orders
        else orders.filter { it.order.status == OrderStatus.PENDING_PHARMACIST_REVIEW.name }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !showOnlyPendingRx,
                onClick = { showOnlyPendingRx = false },
                label = { Text("All Orders (${orders.size})") }
            )
            FilterChip(
                selected = showOnlyPendingRx,
                onClick = { showOnlyPendingRx = true },
                label = {
                    val pending = orders.count { it.order.status == OrderStatus.PENDING_PHARMACIST_REVIEW.name }
                    Text("Pending Rx ($pending)")
                }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyInventoryCard(
                        title = "No customer orders yet",
                        subtitle = "Customer orders and prescription uploads will appear here for pharmacist verification."
                    )
                }
            } else {
                items(filtered, key = { it.order.id }) { item ->
                    val order = item.order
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
                                    if (order.isDemo) StatusPill("DEMO", StatusDemoBg, StatusDemoFg)
                                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(
                                    status.labelEn,
                                    when (status) {
                                        OrderStatus.PENDING_PHARMACIST_REVIEW -> StatusLowStockBg
                                        OrderStatus.REJECTED -> StatusExpiredBg
                                        else -> StatusInStockBg
                                    },
                                    when (status) {
                                        OrderStatus.PENDING_PHARMACIST_REVIEW -> StatusLowStockFg
                                        OrderStatus.REJECTED -> StatusExpiredFg
                                        else -> StatusInStockFg
                                    }
                                )
                            }

                            Text(
                                "${order.customerName} • ${order.customerPhone}\n${order.deliveryAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            item.items.forEach { line ->
                                Text(
                                    "• ${line.quantity} × ${line.medicineName}" + if (line.requiresPrescription) " [Rx]" else "",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            if (!order.prescriptionImagePath.isNullOrBlank()) {
                                AsyncImage(
                                    model = File(order.prescriptionImagePath),
                                    contentDescription = "Customer uploaded prescription",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { previewRxPath = order.prescriptionImagePath }
                                )
                            } else if (order.hasPrescriptionItems) {
                                StatusPill("No Rx photo uploaded", StatusExpiredBg, StatusExpiredFg)
                            }

                            if (order.prescriptionNotes.isNotBlank()) {
                                Text(
                                    "Note: ${order.prescriptionNotes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Total: ${Formatters.formatInr(order.totalAmount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(order.paymentMode, style = MaterialTheme.typography.labelMedium)
                            }

                            when (status) {
                                OrderStatus.PENDING_PHARMACIST_REVIEW -> {
                                    if (!role.canApproveRx) {
                                        Surface(color = StatusRxBg, shape = RoundedCornerShape(10.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Filled.Lock, contentDescription = null, tint = StatusRxFg, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    "Requires Registered Pharmacist / Admin approval before dispensing.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = StatusRxFg
                                                )
                                            }
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onAdvanceOrder(order, OrderStatus.PHARMACIST_APPROVED) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Approve Rx")
                                            }
                                            OutlinedButton(
                                                onClick = { rejectingOrder = order },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                            ) {
                                                Text("Reject")
                                            }
                                        }
                                    }
                                }

                                OrderStatus.PHARMACIST_APPROVED, OrderStatus.PLACED -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onAdvanceOrder(order, OrderStatus.PACKED) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Mark Packed")
                                        }
                                        OutlinedButton(onClick = { rejectingOrder = order }) {
                                            Text("Cancel")
                                        }
                                    }
                                }

                                OrderStatus.PACKED -> {
                                    Button(
                                        onClick = { onAdvanceOrder(order, OrderStatus.OUT_FOR_DELIVERY) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Dispatch / Out for Delivery")
                                    }
                                }

                                OrderStatus.OUT_FOR_DELIVERY -> {
                                    Button(
                                        onClick = { onAdvanceOrder(order, OrderStatus.DELIVERED) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Mark Delivered")
                                    }
                                }

                                OrderStatus.DELIVERED, OrderStatus.REJECTED -> {}
                            }
                        }
                    }
                }
            }
        }
    }

    previewRxPath?.let { path ->
        AlertDialog(
            onDismissRequest = { previewRxPath = null },
            title = { Text("Prescription Preview") },
            text = {
                AsyncImage(
                    model = File(path),
                    contentDescription = "Full prescription image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = { previewRxPath = null }) { Text("Close") }
            }
        )
    }

    rejectingOrder?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectingOrder = null },
            title = { Text("Reject Order ${target.orderNumber}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (e.g. Unclear or invalid Rx)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectOrder(target, reason)
                        rejectingOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reject & Restore Stock")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectingOrder = null }) { Text("Cancel") }
            }
        )
    }
}
