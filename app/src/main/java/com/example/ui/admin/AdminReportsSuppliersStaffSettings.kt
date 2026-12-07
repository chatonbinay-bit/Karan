package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.BillWithItems
import com.example.data.model.MedicineEntity
import com.example.data.model.PurchaseEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.StaffAccountEntity
import com.example.data.model.StaffRole
import com.example.data.model.SupplierEntity
import com.example.data.model.expiryStatus
import com.example.ui.components.EmptyInventoryCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusDemoBg
import com.example.ui.theme.StatusDemoFg
import com.example.ui.theme.StatusInStockBg
import com.example.ui.theme.StatusInStockFg
import com.example.utils.Formatters
import java.util.Calendar
import java.util.concurrent.TimeUnit

@Composable
fun AdminReportsScreen(
    staff: StaffAccountEntity,
    medicines: List<MedicineEntity>,
    bills: List<BillWithItems>,
    purchases: List<PurchaseEntity>,
    settings: ShopSettingsEntity
) {
    val role = StaffRole.fromString(staff.role)
    val now = System.currentTimeMillis()
    val startOfDay = remember(now) {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val thirtyDaysAgo = now - TimeUnit.DAYS.toMillis(30)

    val dailySales = bills.filter { it.bill.billedAtMillis >= startOfDay }.sumOf { it.bill.netTotal }
    val monthlySales = bills.filter { it.bill.billedAtMillis >= thirtyDaysAgo }.sumOf { it.bill.netTotal }
    val monthlyProfit = bills.filter { it.bill.billedAtMillis >= thirtyDaysAgo }.sumOf { it.bill.estimatedProfit }
    val totalPurchaseSpend = purchases.filter { it.purchasedAtMillis >= thirtyDaysAgo }.sumOf { it.totalCost }
    val stockCostValue = medicines.sumOf { it.availableStock * it.purchasePrice }
    val stockRetailValue = medicines.sumOf { it.availableStock * it.sellingPrice }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Business Reports • व्यापार रिपोर्ट",
                hindiSubtitle = "Daily, monthly, purchase, stock & profit insights"
            )
        }

        // Visual Comparison Bar Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("30-Day Financial Overview", style = MaterialTheme.typography.titleMedium)
                    val chartMax = maxOf(monthlySales, totalPurchaseSpend, if (role.canViewProfitReports) monthlyProfit else 0.0, 1.0)
                    val primaryBar = MaterialTheme.colorScheme.primary
                    val secondaryBar = MaterialTheme.colorScheme.secondary
                    val tertiaryBar = MaterialTheme.colorScheme.tertiary

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val barWidth = size.width / 7f
                        val heights = listOf(
                            (monthlySales / chartMax).toFloat(),
                            (totalPurchaseSpend / chartMax).toFloat(),
                            if (role.canViewProfitReports) (monthlyProfit.coerceAtLeast(0.0) / chartMax).toFloat() else 0f
                        )
                        val colors = listOf(primaryBar, secondaryBar, tertiaryBar)
                        heights.forEachIndexed { idx, ratio ->
                            val x = barWidth * (1f + idx * 2f)
                            val h = (size.height * 0.85f) * ratio
                            drawRect(
                                color = colors[idx],
                                topLeft = Offset(x, size.height - h),
                                size = Size(barWidth, h)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        LegendMetric("Sales (30d)", Formatters.formatInr(monthlySales), MaterialTheme.colorScheme.primary)
                        LegendMetric("Purchases (30d)", Formatters.formatInr(totalPurchaseSpend), MaterialTheme.colorScheme.secondary)
                        if (role.canViewProfitReports) {
                            LegendMetric("Est. Profit", Formatters.formatInr(monthlyProfit), MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }
        }

        item {
            ReportCard("Sales Summary • बिक्री रिपोर्ट") {
                ReportLine("Today's Sales", Formatters.formatInr(dailySales))
                ReportLine("30-Day Monthly Sales", Formatters.formatInr(monthlySales))
                ReportLine("Total Invoices", bills.size.toString())
                if (role.canViewProfitReports) {
                    ReportLine("30-Day Estimated Profit", Formatters.formatInr(monthlyProfit))
                } else {
                    Text(
                        "Profit margins are restricted to Pharmacist / Admin roles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            ReportCard("Stock Valuation • स्टॉक रिपोर्ट") {
                ReportLine("Total Medicine SKUs", medicines.size.toString())
                ReportLine("Total Units in Stock", medicines.sumOf { it.availableStock }.toString())
                ReportLine("Inventory Purchase Value", Formatters.formatInr(stockCostValue))
                ReportLine("Inventory Retail Value", Formatters.formatInr(stockRetailValue))
                ReportLine("Expired Items Blocked", medicines.count { it.expiryStatus(alertDays = settings.expiryAlertDays) == com.example.data.model.ExpiryStatus.EXPIRED }.toString())
            }
        }

        item {
            ReportCard("Recent Purchases • खरीद रिपोर्ट (${purchases.size})") {
                if (purchases.isEmpty()) {
                    Text("No purchases recorded yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    purchases.take(8).forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${p.medicineName} (×${p.quantity})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(Formatters.formatInr(p.totalCost), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReportCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider()
            content()
        }
    }
}

@Composable
private fun ReportLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AdminSuppliersScreen(
    suppliers: List<SupplierEntity>,
    purchases: List<PurchaseEntity>,
    onSaveSupplier: (SupplierEntity, () -> Unit) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add Supplier")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Suppliers • सप्लायर प्रबंधन",
                    hindiSubtitle = "${suppliers.size} distributors registered"
                )
            }
            if (suppliers.isEmpty()) {
                item {
                    EmptyInventoryCard(
                        title = "No suppliers yet",
                        subtitle = "Tap + to add wholesale distributors and view their purchase history."
                    )
                }
            } else {
                items(suppliers, key = { it.id }) { sup ->
                    val supPurchases = purchases.filter { it.supplierId == sup.id }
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
                                Text(sup.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                if (sup.isDemo) StatusPill("DEMO", StatusDemoBg, StatusDemoFg)
                            }
                            Text("Phone: ${sup.contactPhone}", style = MaterialTheme.typography.bodySmall)
                            if (sup.address.isNotBlank()) Text("Address: ${sup.address}", style = MaterialTheme.typography.bodySmall)
                            if (sup.gstin.isNotBlank()) Text("GSTIN: ${sup.gstin}", style = MaterialTheme.typography.labelSmall)
                            HorizontalDivider()
                            Text(
                                "Purchases: ${supPurchases.size} • Total Spend: ${Formatters.formatInr(supPurchases.sumOf { it.totalCost })}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var gstin by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Supplier • नया सप्लायर") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Supplier Name *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone *") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") })
                    OutlinedTextField(value = gstin, onValueChange = { gstin = it }, label = { Text("GSTIN") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSupplier(
                        SupplierEntity(
                            name = name.trim(),
                            contactPhone = phone.trim(),
                            email = email.trim(),
                            address = address.trim(),
                            gstin = gstin.trim()
                        )
                    ) { showAddDialog = false }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminStaffScreen(
    currentStaff: StaffAccountEntity,
    staffList: List<StaffAccountEntity>,
    onAddStaff: (name: String, phone: String, role: StaffRole, license: String, pin: String) -> Unit,
    onToggleActive: (StaffAccountEntity) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add Staff")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeader(
                    title = "Staff & Role Permissions • स्टाफ प्रबंधन",
                    hindiSubtitle = "Admin, Registered Pharmacist, and Counter Staff access"
                )
            }

            items(staffList, key = { it.id }) { member ->
                val role = StaffRole.fromString(member.role)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.fullName, style = MaterialTheme.typography.titleMedium)
                            Text("${role.titleEn} • ${member.phone}", style = MaterialTheme.typography.bodySmall)
                            if (member.licenseNumber.isNotBlank()) {
                                Text("Reg/License: ${member.licenseNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(4.dp))
                            StatusPill(
                                if (member.isActive) "Active" else "Disabled",
                                if (member.isActive) StatusInStockBg else StatusDemoBg,
                                if (member.isActive) StatusInStockFg else StatusDemoFg
                            )
                        }
                        if (member.id != currentStaff.id) {
                            Switch(
                                checked = member.isActive,
                                onCheckedChange = { onToggleActive(member) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(StaffRole.PHARMACIST) }
        var license by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Staff Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile *") }, singleLine = true)
                    Text("Role", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StaffRole.entries.forEach { r ->
                            FilterChip(
                                selected = role == r,
                                onClick = { role = r },
                                label = { Text(r.titleEn) }
                            )
                        }
                    }
                    if (role == StaffRole.PHARMACIST) {
                        OutlinedTextField(value = license, onValueChange = { license = it }, label = { Text("Pharmacist Reg. No. *") }, singleLine = true)
                    }
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                        label = { Text("4-6 Digit PIN *") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddStaff(name, phone, role, license, pin)
                    showAdd = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminSettingsScreen(
    settings: ShopSettingsEntity,
    hasDemoData: Boolean,
    onSaveSettings: (ShopSettingsEntity) -> Unit,
    onChangePin: (String) -> Unit,
    onLoadDemo: () -> Unit,
    onClearDemo: () -> Unit,
    onExportBackup: ((String) -> Unit) -> Unit,
    onRestoreBackup: (String) -> Unit
) {
    val context = LocalContext.current
    var shopName by remember(settings) { mutableStateOf(settings.shopName) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var phone by remember(settings) { mutableStateOf(settings.phone) }
    var whatsapp by remember(settings) { mutableStateOf(settings.whatsappPhone) }
    var licenseNo by remember(settings) { mutableStateOf(settings.drugLicenseNo) }
    var gstin by remember(settings) { mutableStateOf(settings.gstin) }
    var maxDisc by remember(settings) { mutableStateOf(settings.maxStaffDiscountPercent.toString()) }
    var newPin by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup { json ->
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!content.isNullOrBlank()) {
                onRestoreBackup(content)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Store Settings • सेटिंग्स",
                hindiSubtitle = "Shop details, backup & restore, and account security"
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Shop Identity & Editable Contact", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Business Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Primary Phone Number (Editable)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp / Support Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = licenseNo, onValueChange = { licenseNo = it }, label = { Text("Drug License No.") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = gstin, onValueChange = { gstin = it }, label = { Text("GSTIN") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(
                        value = maxDisc,
                        onValueChange = { maxDisc = it },
                        label = { Text("Max Staff Discount %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    shopName = shopName.trim(),
                                    address = address.trim(),
                                    phone = phone.trim(),
                                    whatsappPhone = whatsapp.trim(),
                                    drugLicenseNo = licenseNo.trim(),
                                    gstin = gstin.trim(),
                                    maxStaffDiscountPercent = maxDisc.toDoubleOrNull() ?: settings.maxStaffDiscountPercent
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Store Settings")
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Local Backup & Restore • बैकअप", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Export your complete inventory, bills, suppliers, and orders to a JSON backup file, or restore from a previous backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("bimal_medical_backup.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json", "text/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore JSON")
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("DEMO Preview Data", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Demo items are strictly tagged DEMO and never treated as real inventory.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onLoadDemo, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Load DEMO")
                        }
                        if (hasDemoData) {
                            Button(onClick = onClearDemo, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Clear DEMO")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Account Security • पिन बदलें", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("New 4-6 Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            onChangePin(newPin)
                            newPin = ""
                        },
                        enabled = newPin.length in 4..6,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Update My PIN")
                    }
                }
            }
        }
    }
}
