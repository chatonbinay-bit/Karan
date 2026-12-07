package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.MedicineCategory
import com.example.data.model.StaffRole
import com.example.ui.AdminTab
import com.example.ui.AppPortal
import com.example.ui.CustomerTab
import com.example.ui.MedicalViewModel
import com.example.ui.admin.AdminAuthScreen
import com.example.ui.admin.AdminBillingScreen
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.admin.AdminInventoryScreen
import com.example.ui.admin.AdminOrdersScreen
import com.example.ui.admin.AdminReportsScreen
import com.example.ui.admin.AdminSettingsScreen
import com.example.ui.admin.AdminStaffScreen
import com.example.ui.admin.AdminSuppliersScreen
import com.example.ui.components.BimalOfficialLogo
import com.example.ui.components.BimalSplashScreen
import com.example.ui.customer.CustomerCartScreen
import com.example.ui.customer.CustomerCatalogScreen
import com.example.ui.customer.CustomerContactShopScreen
import com.example.ui.customer.CustomerHomeScreen
import com.example.ui.customer.CustomerMedicineDetailScreen
import com.example.ui.customer.CustomerOrdersScreen
import com.example.ui.theme.BimalMedicalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BimalMedicalTheme {
                BimalMedicalApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BimalMedicalApp(viewModel: MedicalViewModel = viewModel()) {
    val portal by viewModel.portal.collectAsStateWithLifecycle()
    val customerTab by viewModel.customerTab.collectAsStateWithLifecycle()
    val adminTab by viewModel.adminTab.collectAsStateWithLifecycle()
    val activeStaff by viewModel.activeStaff.collectAsStateWithLifecycle()
    val selectedMedId by viewModel.selectedCustomerMedicineId.collectAsStateWithLifecycle()
    val medicines by viewModel.medicines.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val bills by viewModel.bills.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val staffAccounts by viewModel.staffAccounts.collectAsStateWithLifecycle()
    val shopSettings by viewModel.shopSettings.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val customerCart by viewModel.customerCart.collectAsStateWithLifecycle()
    val billCart by viewModel.billCart.collectAsStateWithLifecycle()
    val uploadedRxPath by viewModel.uploadedPrescriptionPath.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()

    var catalogCategoryFilter by remember { mutableStateOf<MedicineCategory?>(null) }
    var showSplash by remember { mutableStateOf(true) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1100)
        showSplash = false
    }

    LaunchedEffect(feedback) {
        feedback?.let { banner ->
            snackbarHostState.showSnackbar(banner.message)
            viewModel.clearFeedback()
        }
    }

    if (showSplash) {
        BimalSplashScreen(
            shopName = shopSettings.shopName,
            shopAddress = shopSettings.address,
            onSkip = { showSplash = false }
        )
        return
    }

    if (portal == AppPortal.ADMIN) {
        BackHandler {
            viewModel.switchPortal(AppPortal.CUSTOMER)
        }
    }

    val cartTotalCount = customerCart.values.sum()

    val availableAdminTabs = remember(activeStaff) {
        val role = activeStaff?.let { StaffRole.fromString(it.role) }
        AdminTab.entries.filter { tab ->
            when (tab) {
                AdminTab.STAFF -> role?.canManageStaff == true
                AdminTab.SETTINGS -> role?.canEditSettings == true
                else -> true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BimalOfficialLogo(
                                size = 38.dp,
                                modifier = Modifier.testTag("topbar_official_logo")
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = shopSettings.shopName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (portal == AppPortal.CUSTOMER) {
                                        "Customer Store • ग्राहक सेवा"
                                    } else {
                                        "Admin Panel • प्रबंधन पैनल"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    actions = {
                        Row(
                            modifier = Modifier.padding(end = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PortalSwitchButton(
                                label = "Store",
                                icon = Icons.Filled.Storefront,
                                selected = portal == AppPortal.CUSTOMER,
                                tag = "switch_customer_portal",
                                onClick = { viewModel.switchPortal(AppPortal.CUSTOMER) }
                            )
                            PortalSwitchButton(
                                label = "Admin",
                                icon = Icons.Filled.AdminPanelSettings,
                                selected = portal == AppPortal.ADMIN,
                                tag = "switch_admin_portal",
                                onClick = { viewModel.switchPortal(AppPortal.ADMIN) }
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!isWideScreen && portal == AppPortal.CUSTOMER && selectedMedId == null) {
                    NavigationBar {
                        CustomerTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = customerTab == tab,
                                onClick = { viewModel.selectCustomerTab(tab) },
                                icon = {
                                    CustomerTabIcon(tab = tab, cartCount = cartTotalCount)
                                },
                                label = {
                                    Text(tab.labelEn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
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
                if (isWideScreen) {
                    if (portal == AppPortal.CUSTOMER) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            header = {
                                BimalOfficialLogo(
                                    size = 44.dp,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        ) {
                            CustomerTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = customerTab == tab,
                                    onClick = { viewModel.selectCustomerTab(tab) },
                                    icon = { CustomerTabIcon(tab = tab, cartCount = cartTotalCount) },
                                    label = { Text(tab.labelEn) }
                                )
                            }
                        }
                    } else if (activeStaff != null) {
                        NavigationRail(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            header = {
                                BimalOfficialLogo(
                                    size = 44.dp,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        ) {
                            availableAdminTabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = adminTab == tab,
                                    onClick = { viewModel.selectAdminTab(tab) },
                                    icon = { Icon(adminTabIcon(tab), contentDescription = tab.labelEn) },
                                    label = { Text(tab.labelEn) }
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 960.dp)
                    ) {
                        if (portal == AppPortal.CUSTOMER) {
                            val detailMed = selectedMedId?.let { id -> medicines.firstOrNull { it.id == id } }
                            if (detailMed != null) {
                                CustomerMedicineDetailScreen(
                                    medicine = detailMed,
                                    alertDays = shopSettings.expiryAlertDays,
                                    inCartQty = customerCart[detailMed.id] ?: 0,
                                    onBack = { viewModel.closeCustomerMedicineDetail() },
                                    onAddToCart = { viewModel.addToCustomerCart(detailMed) }
                                )
                            } else {
                                when (customerTab) {
                                    CustomerTab.HOME -> CustomerHomeScreen(
                                        settings = shopSettings,
                                        medicines = medicines,
                                        hasDemoData = metrics.hasDemoData,
                                        cartCounts = customerCart,
                                        onNavigateTab = { viewModel.selectCustomerTab(it) },
                                        onSelectCategory = { cat ->
                                            catalogCategoryFilter = cat
                                            viewModel.selectCustomerTab(CustomerTab.CATALOG)
                                        },
                                        onOpenMedicine = { viewModel.openCustomerMedicineDetail(it) },
                                        onAddToCart = { viewModel.addToCustomerCart(it) },
                                        onOpenAdmin = { viewModel.switchPortal(AppPortal.ADMIN) },
                                        onLoadDemo = { viewModel.loadDemoData() }
                                    )

                                    CustomerTab.CATALOG -> CustomerCatalogScreen(
                                        medicines = medicines,
                                        settings = shopSettings,
                                        hasDemoData = metrics.hasDemoData,
                                        initialCategory = catalogCategoryFilter,
                                        cartCounts = customerCart,
                                        onOpenMedicine = { viewModel.openCustomerMedicineDetail(it) },
                                        onAddToCart = { viewModel.addToCustomerCart(it) }
                                    )

                                    CustomerTab.CART -> CustomerCartScreen(
                                        medicines = medicines,
                                        cart = customerCart,
                                        uploadedPrescriptionPath = uploadedRxPath,
                                        onUpdateQty = { id, delta -> viewModel.updateCustomerCartQty(id, delta) },
                                        onAttachPrescription = { uri -> viewModel.attachPrescriptionUri(uri) },
                                        onClearPrescription = { viewModel.clearPrescriptionAttachment() },
                                        onPlaceOrder = { name, phone, addr, pay, notes ->
                                            viewModel.placeCustomerOrder(name, phone, addr, pay, notes) {}
                                        },
                                        onBrowseMedicines = { viewModel.selectCustomerTab(CustomerTab.CATALOG) }
                                    )

                                    CustomerTab.ORDERS -> CustomerOrdersScreen(
                                        orders = orders,
                                        hasDemoData = metrics.hasDemoData
                                    )

                                    CustomerTab.CONTACT -> CustomerContactShopScreen(
                                        settings = shopSettings,
                                        onShowMessage = { msg -> viewModel.showMessage(msg) }
                                    )
                                }
                            }
                        } else {
                            // ADMIN PORTAL
                            val signedInStaff = activeStaff
                            if (signedInStaff == null) {
                                AdminAuthScreen(
                                    staffAccounts = staffAccounts,
                                    onCreateInitialAdmin = { name, phone, lic, pin ->
                                        viewModel.createInitialAdmin(name, phone, lic, pin)
                                    },
                                    onLoginStaff = { staff, pin -> viewModel.loginStaff(staff, pin) },
                                    onBackToCustomer = { viewModel.switchPortal(AppPortal.CUSTOMER) }
                                )
                            } else {
                                if (!isWideScreen) {
                                    val selectedIdx = availableAdminTabs.indexOf(adminTab).coerceAtLeast(0)
                                    ScrollableTabRow(
                                        selectedTabIndex = selectedIdx,
                                        edgePadding = 8.dp
                                    ) {
                                        availableAdminTabs.forEach { tab ->
                                            Tab(
                                                selected = adminTab == tab,
                                                onClick = { viewModel.selectAdminTab(tab) },
                                                text = { Text(tab.labelEn) },
                                                icon = {
                                                    Icon(
                                                        adminTabIcon(tab),
                                                        contentDescription = null,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }

                                when (adminTab) {
                                    AdminTab.DASHBOARD -> AdminDashboardScreen(
                                        staff = signedInStaff,
                                        metrics = metrics,
                                        onNavigateTab = { viewModel.selectAdminTab(it) },
                                        onLoadDemo = { viewModel.loadDemoData() },
                                        onClearDemo = { viewModel.clearDemoData() },
                                        onLogout = { viewModel.logoutStaff() }
                                    )

                                    AdminTab.INVENTORY -> AdminInventoryScreen(
                                        staff = signedInStaff,
                                        medicines = medicines,
                                        suppliers = suppliers,
                                        settings = shopSettings,
                                        onSaveMedicine = { med, done -> viewModel.saveMedicine(med, done) },
                                        onDeleteMedicine = { viewModel.deleteMedicine(it) },
                                        onRecordPurchase = { sup, med, batch, exp, qty, pp, sp, mrp, inv, done ->
                                            viewModel.recordPurchase(sup, med, batch, exp, qty, pp, sp, mrp, inv, done)
                                        }
                                    )

                                    AdminTab.BILLING -> AdminBillingScreen(
                                        staff = signedInStaff,
                                        medicines = medicines,
                                        billCart = billCart,
                                        bills = bills,
                                        settings = shopSettings,
                                        onAddToBill = { viewModel.addToBill(it) },
                                        onUpdateBillQty = { id, d -> viewModel.updateBillQty(id, d) },
                                        onClearBill = { viewModel.clearBillCart() },
                                        onCompleteBill = { n, p, disc, pay, cb ->
                                            viewModel.completeBill(n, p, disc, pay, cb)
                                        },
                                        onShowMessage = { msg -> viewModel.showMessage(msg) }
                                    )

                                    AdminTab.ORDERS -> AdminOrdersScreen(
                                        staff = signedInStaff,
                                        orders = orders,
                                        onAdvanceOrder = { ord, next -> viewModel.advanceOrderStatus(ord, next) },
                                        onRejectOrder = { ord, reason -> viewModel.rejectOrder(ord, reason) }
                                    )

                                    AdminTab.REPORTS -> AdminReportsScreen(
                                        staff = signedInStaff,
                                        medicines = medicines,
                                        bills = bills,
                                        purchases = purchases,
                                        settings = shopSettings
                                    )

                                    AdminTab.SUPPLIERS -> AdminSuppliersScreen(
                                        suppliers = suppliers,
                                        purchases = purchases,
                                        onSaveSupplier = { sup, done -> viewModel.saveSupplier(sup, done) }
                                    )

                                    AdminTab.STAFF -> AdminStaffScreen(
                                        currentStaff = signedInStaff,
                                        staffList = staffAccounts,
                                        onAddStaff = { n, p, r, l, pin -> viewModel.addStaffAccount(n, p, r, l, pin) },
                                        onToggleActive = { viewModel.toggleStaffActive(it) }
                                    )

                                    AdminTab.SETTINGS -> AdminSettingsScreen(
                                        settings = shopSettings,
                                        hasDemoData = metrics.hasDemoData,
                                        onSaveSettings = { viewModel.saveShopSettings(it) },
                                        onChangePin = { viewModel.changeOwnPin(it) },
                                        onLoadDemo = { viewModel.loadDemoData() },
                                        onClearDemo = { viewModel.clearDemoData() },
                                        onExportBackup = { cb -> viewModel.exportBackup(cb) },
                                        onRestoreBackup = { json -> viewModel.restoreBackup(json) }
                                    )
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
private fun PortalSwitchButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CustomerTabIcon(tab: CustomerTab, cartCount: Int) {
    val icon = when (tab) {
        CustomerTab.HOME -> Icons.Filled.Home
        CustomerTab.CATALOG -> Icons.Filled.Medication
        CustomerTab.CART -> Icons.Filled.ShoppingCart
        CustomerTab.ORDERS -> Icons.Filled.ReceiptLong
        CustomerTab.CONTACT -> Icons.Filled.Phone
    }
    if (tab == CustomerTab.CART && cartCount > 0) {
        BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) {
            Icon(icon, contentDescription = tab.labelEn)
        }
    } else {
        Icon(icon, contentDescription = tab.labelEn)
    }
}

private fun adminTabIcon(tab: AdminTab): ImageVector = when (tab) {
    AdminTab.DASHBOARD -> Icons.Filled.Dashboard
    AdminTab.INVENTORY -> Icons.Filled.Inventory
    AdminTab.BILLING -> Icons.Filled.PointOfSale
    AdminTab.ORDERS -> Icons.Filled.ReceiptLong
    AdminTab.REPORTS -> Icons.Filled.Assessment
    AdminTab.SUPPLIERS -> Icons.Filled.LocalShipping
    AdminTab.STAFF -> Icons.Filled.Groups
    AdminTab.SETTINGS -> Icons.Filled.Settings
}
