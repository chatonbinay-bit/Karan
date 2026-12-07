package com.example.ui.admin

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpiryStatus
import com.example.data.model.MedicineCategory
import com.example.data.model.MedicineEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.StaffAccountEntity
import com.example.data.model.StaffRole
import com.example.data.model.StockStatus
import com.example.data.model.SupplierEntity
import com.example.data.model.expiryStatus
import com.example.data.model.stockStatus
import com.example.ui.components.EmptyInventoryCard
import com.example.ui.components.MedicineStatusBadges
import com.example.utils.Formatters

private enum class InventoryFilter(val label: String) {
    ALL("All"),
    LOW_STOCK("Low Stock"),
    EXPIRING("Expiring Soon"),
    EXPIRED("Expired"),
    RX_ONLY("Rx Only"),
    OUT_OF_STOCK("Out of Stock")
}

@Composable
fun AdminInventoryScreen(
    staff: StaffAccountEntity,
    medicines: List<MedicineEntity>,
    suppliers: List<SupplierEntity>,
    settings: ShopSettingsEntity,
    onSaveMedicine: (MedicineEntity, () -> Unit) -> Unit,
    onDeleteMedicine: (MedicineEntity) -> Unit,
    onRecordPurchase: (
        supplier: SupplierEntity,
        medicine: MedicineEntity,
        batch: String,
        expiryMillis: Long,
        qty: Int,
        purchasePrice: Double,
        sellingPrice: Double?,
        mrp: Double?,
        invoiceNo: String,
        onDone: () -> Unit
    ) -> Unit
) {
    val role = StaffRole.fromString(staff.role)
    var search by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(InventoryFilter.ALL) }
    var editingMedicine by remember { mutableStateOf<MedicineEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var purchaseTarget by remember { mutableStateOf<MedicineEntity?>(null) }

    val filtered = remember(medicines, search, activeFilter, settings.expiryAlertDays) {
        medicines.filter { med ->
            val matchesSearch = search.isBlank() ||
                med.name.contains(search, ignoreCase = true) ||
                med.companyName.contains(search, ignoreCase = true) ||
                med.batchNumber.contains(search, ignoreCase = true) ||
                med.barcode.contains(search, ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                InventoryFilter.ALL -> true
                InventoryFilter.LOW_STOCK -> med.stockStatus() == StockStatus.LOW_STOCK
                InventoryFilter.EXPIRING -> med.expiryStatus(alertDays = settings.expiryAlertDays) == ExpiryStatus.EXPIRING_SOON
                InventoryFilter.EXPIRED -> med.expiryStatus(alertDays = settings.expiryAlertDays) == ExpiryStatus.EXPIRED
                InventoryFilter.RX_ONLY -> med.requiresPrescription
                InventoryFilter.OUT_OF_STOCK -> med.availableStock <= 0
            }
            matchesSearch && matchesFilter
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_medicine_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Medicine")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search name, batch, company, or barcode") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InventoryFilter.entries.forEach { f ->
                        FilterChip(
                            selected = activeFilter == f,
                            onClick = { activeFilter = f },
                            label = { Text(f.label) }
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        EmptyInventoryCard(
                            title = "No medicines in this view",
                            subtitle = "Tap + to add a medicine to your real inventory.",
                            icon = Icons.Filled.Inventory
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { med ->
                        AdminMedicineRowCard(
                            medicine = med,
                            alertDays = settings.expiryAlertDays,
                            canDelete = role.canDeleteMedicines,
                            onEdit = { editingMedicine = med },
                            onDelete = { onDeleteMedicine(med) },
                            onPurchaseEntry = { purchaseTarget = med }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog || editingMedicine != null) {
        MedicineEditorDialog(
            initial = editingMedicine,
            defaultThreshold = settings.lowStockDefaultThreshold,
            onDismiss = {
                showAddDialog = false
                editingMedicine = null
            },
            onSave = { med ->
                onSaveMedicine(med) {
                    showAddDialog = false
                    editingMedicine = null
                }
            }
        )
    }

    purchaseTarget?.let { targetMed ->
        PurchaseEntryDialog(
            medicine = targetMed,
            suppliers = suppliers,
            onDismiss = { purchaseTarget = null },
            onConfirm = { supplier, batch, expiryMillis, qty, pPrice, sPrice, mrp, inv ->
                onRecordPurchase(supplier, targetMed, batch, expiryMillis, qty, pPrice, sPrice, mrp, inv) {
                    purchaseTarget = null
                }
            }
        )
    }
}

@Composable
private fun AdminMedicineRowCard(
    medicine: MedicineEntity,
    alertDays: Int,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPurchaseEntry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                    Text(medicine.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${medicine.companyName} • Batch ${medicine.batchNumber} • Exp ${Formatters.formatExpiry(medicine.expiryDateMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (medicine.barcode.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(medicine.barcode, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Sell ${Formatters.formatInr(medicine.sellingPrice)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Buy ${Formatters.formatInr(medicine.purchasePrice)} | MRP ${Formatters.formatInr(medicine.mrp)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            MedicineStatusBadges(medicine = medicine, alertDays = alertDays)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Avail: ${medicine.availableStock} / Total: ${medicine.totalQuantity}",
                    style = MaterialTheme.typography.labelMedium
                )
                Row {
                    OutlinedButton(
                        onClick = onPurchaseEntry,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Purchase +", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit medicine")
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete medicine", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MedicineEditorDialog(
    initial: MedicineEntity?,
    defaultThreshold: Int,
    onDismiss: () -> Unit,
    onSave: (MedicineEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var generic by remember { mutableStateOf(initial?.genericName ?: "") }
    var company by remember { mutableStateOf(initial?.companyName ?: "") }
    var category by remember {
        mutableStateOf(
            initial?.let { MedicineCategory.fromString(it.category) } ?: MedicineCategory.TABLETS
        )
    }
    var batch by remember { mutableStateOf(initial?.batchNumber ?: "") }
    var expiryText by remember {
        mutableStateOf(
            initial?.let { Formatters.formatExpiry(it.expiryDateMillis) } ?: "12/2027"
        )
    }
    var purchasePrice by remember { mutableStateOf(initial?.purchasePrice?.toString() ?: "") }
    var sellingPrice by remember { mutableStateOf(initial?.sellingPrice?.toString() ?: "") }
    var mrp by remember { mutableStateOf(initial?.mrp?.toString() ?: "") }
    var totalQty by remember { mutableStateOf(initial?.totalQuantity?.toString() ?: "") }
    var availStock by remember { mutableStateOf(initial?.availableStock?.toString() ?: "") }
    var threshold by remember { mutableStateOf((initial?.lowStockThreshold ?: defaultThreshold).toString()) }
    var barcode by remember { mutableStateOf(initial?.barcode ?: "") }
    var requiresRx by remember { mutableStateOf(initial?.requiresPrescription ?: false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Medicine • नई दवा जोड़ें" else "Edit Medicine") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Medicine Name *") }, singleLine = true)
                OutlinedTextField(value = generic, onValueChange = { generic = it }, label = { Text("Salt / Generic Name") }, singleLine = true)
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company Name *") }, singleLine = true)

                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MedicineCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayEn) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = batch,
                        onValueChange = { batch = it },
                        label = { Text("Batch # *") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = expiryText,
                        onValueChange = { expiryText = it },
                        label = { Text("Expiry MM/YYYY *") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchasePrice,
                        onValueChange = { purchasePrice = it },
                        label = { Text("Buy ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = sellingPrice,
                        onValueChange = { sellingPrice = it },
                        label = { Text("Sell ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = mrp,
                        onValueChange = { mrp = it },
                        label = { Text("MRP ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalQty,
                        onValueChange = {
                            totalQty = it
                            if (initial == null && availStock.isBlank()) availStock = it
                        },
                        label = { Text("Total Qty *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = availStock,
                        onValueChange = { availStock = it },
                        label = { Text("Available *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = threshold,
                        onValueChange = { threshold = it },
                        label = { Text("Low Alert Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it },
                        label = { Text("Barcode") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Requires Prescription (Rx)", style = MaterialTheme.typography.bodyMedium)
                        Text("Schedule H / Pharmacist approval mandatory", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = requiresRx, onCheckedChange = { requiresRx = it })
                }

                localError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val expMillis = Formatters.parseExpiryInput(expiryText)
                val pPrice = purchasePrice.toDoubleOrNull()
                val sPrice = sellingPrice.toDoubleOrNull()
                val mPrice = mrp.toDoubleOrNull()
                val tQty = totalQty.toIntOrNull()
                val aQty = availStock.toIntOrNull() ?: tQty
                val thr = threshold.toIntOrNull() ?: defaultThreshold
                when {
                    name.isBlank() || company.isBlank() || batch.isBlank() ->
                        localError = "Fill name, company, and batch number."
                    expMillis == null ->
                        localError = "Enter expiry as MM/YYYY (e.g. 08/2027)."
                    pPrice == null || sPrice == null || mPrice == null ->
                        localError = "Enter valid purchase, selling, and MRP prices."
                    tQty == null || aQty == null ->
                        localError = "Enter valid numeric stock quantities."
                    else -> {
                        onSave(
                            MedicineEntity(
                                id = initial?.id ?: 0L,
                                name = name.trim(),
                                genericName = generic.trim(),
                                companyName = company.trim(),
                                category = category.name,
                                batchNumber = batch.trim(),
                                expiryDateMillis = expMillis,
                                purchasePrice = pPrice,
                                sellingPrice = sPrice,
                                mrp = mPrice,
                                totalQuantity = tQty,
                                availableStock = aQty,
                                lowStockThreshold = thr,
                                barcode = barcode.trim(),
                                requiresPrescription = requiresRx,
                                isDemo = false,
                                createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PurchaseEntryDialog(
    medicine: MedicineEntity,
    suppliers: List<SupplierEntity>,
    onDismiss: () -> Unit,
    onConfirm: (SupplierEntity, String, Long, Int, Double, Double?, Double?, String) -> Unit
) {
    var selectedSupplier by remember(suppliers) { mutableStateOf(suppliers.firstOrNull()) }
    var batch by remember { mutableStateOf(medicine.batchNumber) }
    var expiry by remember { mutableStateOf(Formatters.formatExpiry(medicine.expiryDateMillis)) }
    var qty by remember { mutableStateOf("") }
    var pPrice by remember { mutableStateOf(medicine.purchasePrice.toString()) }
    var sPrice by remember { mutableStateOf(medicine.sellingPrice.toString()) }
    var mrp by remember { mutableStateOf(medicine.mrp.toString()) }
    var invoiceNo by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Purchase Entry: ${medicine.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (suppliers.isEmpty()) {
                    Text(
                        "No suppliers added yet. Add a supplier in the Suppliers tab first.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text("Select Supplier", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suppliers.forEach { sup ->
                            FilterChip(
                                selected = selectedSupplier?.id == sup.id,
                                onClick = { selectedSupplier = sup },
                                label = { Text(sup.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Purchased Quantity *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(value = batch, onValueChange = { batch = it }, label = { Text("Batch Number") }, singleLine = true)
                OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry MM/YYYY") }, singleLine = true)
                OutlinedTextField(value = pPrice, onValueChange = { pPrice = it }, label = { Text("Purchase Price ₹ *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = sPrice, onValueChange = { sPrice = it }, label = { Text("Selling Price ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = mrp, onValueChange = { mrp = it }, label = { Text("MRP ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(value = invoiceNo, onValueChange = { invoiceNo = it }, label = { Text("Supplier Invoice #") }, singleLine = true)
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedSupplier != null,
                onClick = {
                    val sup = selectedSupplier ?: return@Button
                    val q = qty.toIntOrNull()
                    val pp = pPrice.toDoubleOrNull()
                    val exp = Formatters.parseExpiryInput(expiry) ?: medicine.expiryDateMillis
                    if (q == null || q <= 0 || pp == null || pp < 0) {
                        err = "Enter valid positive quantity and purchase price."
                    } else {
                        onConfirm(sup, batch, exp, q, pp, sPrice.toDoubleOrNull(), mrp.toDoubleOrNull(), invoiceNo)
                    }
                }
            ) {
                Text("Add Stock")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
