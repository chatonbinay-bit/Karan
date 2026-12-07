package com.example.ui.admin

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.StaffAccountEntity
import com.example.data.model.StaffRole
import com.example.ui.AdminTab
import com.example.ui.DashboardMetrics
import com.example.ui.components.BimalOfficialLogo
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusExpiredBg
import com.example.ui.theme.StatusExpiredFg
import com.example.ui.theme.StatusInStockBg
import com.example.ui.theme.StatusInStockFg
import com.example.ui.theme.StatusLowStockBg
import com.example.ui.theme.StatusLowStockFg
import com.example.ui.theme.StatusRxBg
import com.example.ui.theme.StatusRxFg
import com.example.utils.Formatters

@Composable
fun AdminAuthScreen(
    staffAccounts: List<StaffAccountEntity>,
    onCreateInitialAdmin: (name: String, phone: String, license: String, pin: String) -> Unit,
    onLoginStaff: (StaffAccountEntity, String) -> Unit,
    onBackToCustomer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BimalOfficialLogo(
            size = 112.dp,
            modifier = Modifier.testTag("login_official_logo")
        )

        Text(
            text = if (staffAccounts.isEmpty()) "First-Time Admin Setup • एडमिन सेटअप" else "Staff & Admin Login • स्टाफ लॉगिन",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = "Bimal Medical Hall • Dewapur, Barauli, Gopalganj, Bihar",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            if (staffAccounts.isEmpty()) {
                var fullName by remember { mutableStateOf("") }
                var phone by remember { mutableStateOf("") }
                var licenseNo by remember { mutableStateOf("") }
                var pin by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Create the primary Owner / Admin account with a secure 4–6 digit PIN.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Owner / Admin Full Name *") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_setup_name"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Mobile Number *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_setup_phone"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = licenseNo,
                        onValueChange = { licenseNo = it },
                        label = { Text("Pharmacist / Drug License No. (Recommended)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                        label = { Text("Create 4-6 Digit PIN *") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_setup_pin"),
                        singleLine = true
                    )
                    Button(
                        onClick = { onCreateInitialAdmin(fullName, phone, licenseNo, pin) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_setup_submit")
                    ) {
                        Text("Create Admin & Open Panel")
                    }
                }
            } else {
                var selectedStaff by remember(staffAccounts) {
                    mutableStateOf(staffAccounts.firstOrNull { it.isActive } ?: staffAccounts.first())
                }
                var pin by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Select Account • खाता चुनें", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        staffAccounts.forEach { staff ->
                            val role = StaffRole.fromString(staff.role)
                            FilterChip(
                                selected = selectedStaff.id == staff.id,
                                onClick = { selectedStaff = staff },
                                label = { Text("${staff.fullName} (${role.name})") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                        label = { Text("Enter Staff PIN • पिन दर्ज करें") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_pin"),
                        singleLine = true
                    )

                    Button(
                        onClick = { onLoginStaff(selectedStaff, pin) },
                        enabled = selectedStaff.isActive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_login_submit")
                    ) {
                        Text(if (selectedStaff.isActive) "Unlock Admin Panel" else "Account Disabled")
                    }
                }
            }
        }

        OutlinedButton(onClick = onBackToCustomer) {
            Text("Back to Customer Store • ग्राहक स्टोर पर जाएं")
        }
    }
}

@Composable
fun AdminDashboardScreen(
    staff: StaffAccountEntity,
    metrics: DashboardMetrics,
    onNavigateTab: (AdminTab) -> Unit,
    onLoadDemo: () -> Unit,
    onClearDemo: () -> Unit,
    onLogout: () -> Unit
) {
    val role = StaffRole.fromString(staff.role)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (metrics.hasDemoData) {
            item { DemoModeBanner(onClearDemo = onClearDemo) }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BimalOfficialLogo(
                            size = 56.dp,
                            modifier = Modifier.testTag("admin_dashboard_header_logo")
                        )
                        Column {
                            Text(
                                text = "Welcome, ${staff.fullName}",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${role.titleEn} • ${role.titleHi}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD1F2E4)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lock")
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Store Overview • दुकान का सारांश",
                hindiSubtitle = "Real-time stock, billing & compliance alerts"
            )
        }

        // KPI Grid Rows
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardKpiCard(
                    title = "Total Medicines\nकुल दवाइयां",
                    value = metrics.totalMedicines.toString(),
                    icon = Icons.Filled.Medication,
                    bg = MaterialTheme.colorScheme.surface,
                    fg = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(AdminTab.INVENTORY) }
                )
                DashboardKpiCard(
                    title = "Stock Value\nकुल स्टॉक मूल्य",
                    value = Formatters.formatInr(metrics.totalStockValue),
                    icon = Icons.Filled.Inventory2,
                    bg = MaterialTheme.colorScheme.surface,
                    fg = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(AdminTab.REPORTS) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardKpiCard(
                    title = "Today's Sales\nआज की बिक्री",
                    value = Formatters.formatInr(metrics.todaysSales),
                    icon = Icons.Filled.PointOfSale,
                    bg = StatusInStockBg,
                    fg = StatusInStockFg,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(AdminTab.BILLING) }
                )
                DashboardKpiCard(
                    title = "Today's Purchases\nआज की खरीद",
                    value = Formatters.formatInr(metrics.todaysPurchases),
                    icon = Icons.Filled.ShoppingBag,
                    bg = MaterialTheme.colorScheme.secondaryContainer,
                    fg = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(AdminTab.SUPPLIERS) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DashboardKpiCard(
                    title = "Low Stock\nकम स्टॉक",
                    value = metrics.lowStockCount.toString(),
                    icon = Icons.Filled.WarningAmber,
                    bg = StatusLowStockBg,
                    fg = StatusLowStockFg,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(AdminTab.INVENTORY) }
                )
                DashboardKpiCard(
                    title = "Expiring Soon\nजल्द एक्सपायर",
                    value = metrics.expiringSoonCount.toString(),
                    icon = Icons.Filled.Schedule,
                    bg = StatusLowStockBg,
                    fg = StatusLowStockFg,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(AdminTab.INVENTORY) }
                )
                DashboardKpiCard(
                    title = "Expired\nएक्सपायर्ड",
                    value = metrics.expiredCount.toString(),
                    icon = Icons.Filled.ErrorOutline,
                    bg = StatusExpiredBg,
                    fg = StatusExpiredFg,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateTab(AdminTab.INVENTORY) }
                )
            }
        }

        // Pending Rx Approvals Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateTab(AdminTab.ORDERS) },
                colors = CardDefaults.cardColors(containerColor = StatusRxBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = StatusRxFg)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Pending Rx Approvals: ${metrics.pendingRxOrdersCount}",
                                style = MaterialTheme.typography.titleMedium,
                                color = StatusRxFg
                            )
                            Text(
                                text = "Pharmacist verification required before dispensing Rx orders",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusRxFg
                            )
                        }
                    }
                    StatusPill("Review", Color.White, StatusRxFg)
                }
            }
        }

        // Quick Actions
        item {
            SectionHeader(title = "Quick Actions • त्वरित कार्य")
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onNavigateTab(AdminTab.BILLING) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CurrencyRupee, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Bill / POS")
                }
                OutlinedButton(
                    onClick = { onNavigateTab(AdminTab.INVENTORY) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Add / Purchase")
                }
            }
            if (!metrics.hasDemoData && metrics.totalMedicines == 0) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onLoadDemo,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Load Clearly-Labeled DEMO Dataset for Preview")
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = bg)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = fg
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.85f)
            )
        }
    }
}
