package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BillWithItems
import com.example.data.local.CartRequestLine
import com.example.data.local.OrderWithItems
import com.example.data.model.CustomerOrderEntity
import com.example.data.model.ExpiryStatus
import com.example.data.model.MedicineEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PurchaseEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.StaffAccountEntity
import com.example.data.model.StaffRole
import com.example.data.model.StockStatus
import com.example.data.model.SupplierEntity
import com.example.data.model.expiryStatus
import com.example.data.model.isSellable
import com.example.data.model.stockStatus
import com.example.data.repository.MedicalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class AppPortal {
    CUSTOMER,
    ADMIN
}

enum class CustomerTab(val labelEn: String, val labelHi: String) {
    HOME("Home", "होम"),
    CATALOG("Medicines", "दवाइयां"),
    CART("Cart", "कार्ट"),
    ORDERS("Orders", "ऑर्डर"),
    CONTACT("Shop", "दुकान")
}

enum class AdminTab(val labelEn: String, val labelHi: String) {
    DASHBOARD("Dashboard", "डैशबोर्ड"),
    INVENTORY("Inventory", "स्टॉक"),
    BILLING("Billing", "बिलिंग"),
    ORDERS("Rx Orders", "ऑर्डर"),
    REPORTS("Reports", "रिपोर्ट"),
    SUPPLIERS("Suppliers", "सप्लायर"),
    STAFF("Staff", "स्टाफ"),
    SETTINGS("Settings", "सेटिंग्स")
}

data class DashboardMetrics(
    val totalMedicines: Int = 0,
    val totalStockValue: Double = 0.0,
    val todaysSales: Double = 0.0,
    val todaysPurchases: Double = 0.0,
    val lowStockCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val expiredCount: Int = 0,
    val pendingRxOrdersCount: Int = 0,
    val hasDemoData: Boolean = false
)

data class FeedbackBanner(
    val message: String,
    val isError: Boolean = false
)

class MedicalViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: MedicalRepository = MedicalRepository(application)
) : AndroidViewModel(application) {

    val medicines: StateFlow<List<MedicineEntity>> = repository.medicines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suppliers: StateFlow<List<SupplierEntity>> = repository.suppliers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchases: StateFlow<List<PurchaseEntity>> = repository.purchases
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bills: StateFlow<List<BillWithItems>> = repository.billsWithItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderWithItems>> = repository.ordersWithItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val staffAccounts: StateFlow<List<StaffAccountEntity>> = repository.staffAccounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shopSettings: StateFlow<ShopSettingsEntity> = repository.shopSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettingsEntity())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        medicines,
        bills,
        purchases,
        orders,
        shopSettings
    ) { meds, billList, purchaseList, orderList, settings ->
        val now = System.currentTimeMillis()
        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        DashboardMetrics(
            totalMedicines = meds.size,
            totalStockValue = meds.sumOf { it.availableStock * it.purchasePrice },
            todaysSales = billList.filter { it.bill.billedAtMillis >= startOfDay }
                .sumOf { it.bill.netTotal },
            todaysPurchases = purchaseList.filter { it.purchasedAtMillis >= startOfDay }
                .sumOf { it.totalCost },
            lowStockCount = meds.count { it.stockStatus() == StockStatus.LOW_STOCK },
            expiringSoonCount = meds.count {
                it.expiryStatus(now, settings.expiryAlertDays) == ExpiryStatus.EXPIRING_SOON
            },
            expiredCount = meds.count {
                it.expiryStatus(now, settings.expiryAlertDays) == ExpiryStatus.EXPIRED
            },
            pendingRxOrdersCount = orderList.count {
                it.order.status == OrderStatus.PENDING_PHARMACIST_REVIEW.name
            },
            hasDemoData = meds.any { it.isDemo } ||
                billList.any { it.bill.isDemo } ||
                orderList.any { it.order.isDemo }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    private val _portal = MutableStateFlow(AppPortal.CUSTOMER)
    val portal: StateFlow<AppPortal> = _portal.asStateFlow()

    private val _customerTab = MutableStateFlow(CustomerTab.HOME)
    val customerTab: StateFlow<CustomerTab> = _customerTab.asStateFlow()

    private val _adminTab = MutableStateFlow(AdminTab.DASHBOARD)
    val adminTab: StateFlow<AdminTab> = _adminTab.asStateFlow()

    private val _activeStaff = MutableStateFlow<StaffAccountEntity?>(null)
    val activeStaff: StateFlow<StaffAccountEntity?> = _activeStaff.asStateFlow()

    private val _selectedCustomerMedicineId = MutableStateFlow<Long?>(null)
    val selectedCustomerMedicineId: StateFlow<Long?> = _selectedCustomerMedicineId.asStateFlow()

    private val _customerCart = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val customerCart: StateFlow<Map<Long, Int>> = _customerCart.asStateFlow()

    private val _uploadedPrescriptionPath = MutableStateFlow<String?>(null)
    val uploadedPrescriptionPath: StateFlow<String?> = _uploadedPrescriptionPath.asStateFlow()

    private val _billCart = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val billCart: StateFlow<Map<Long, Int>> = _billCart.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultsInitialized()
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun postMessage(msg: String, isError: Boolean = false) {
        _feedback.value = FeedbackBanner(msg, isError)
    }

    fun showMessage(msg: String, isError: Boolean = false) {
        postMessage(msg, isError)
    }

    fun switchPortal(target: AppPortal) {
        _portal.value = target
    }

    fun selectCustomerTab(tab: CustomerTab) {
        _selectedCustomerMedicineId.value = null
        _customerTab.value = tab
    }

    fun openCustomerMedicineDetail(medicineId: Long) {
        _selectedCustomerMedicineId.value = medicineId
    }

    fun closeCustomerMedicineDetail() {
        _selectedCustomerMedicineId.value = null
    }

    fun selectAdminTab(tab: AdminTab) {
        val currentRole = _activeStaff.value?.let { StaffRole.fromString(it.role) }
        if (tab == AdminTab.STAFF && currentRole?.canManageStaff != true) {
            postMessage("Only Admin can manage staff accounts.", isError = true)
            return
        }
        if (tab == AdminTab.SETTINGS && currentRole?.canEditSettings != true) {
            postMessage("Only Admin can modify store settings & backup.", isError = true)
            return
        }
        _adminTab.value = tab
    }

    // Staff Authentication
    fun createInitialAdmin(fullName: String, phone: String, licenseNo: String, pin: String) {
        viewModelScope.launch {
            repository.createStaffAccount(fullName, phone, StaffRole.ADMIN, licenseNo, pin)
                .onSuccess { admin ->
                    _activeStaff.value = admin
                    postMessage("Admin account created. Welcome, ${admin.fullName}!")
                }
                .onFailure { err ->
                    postMessage(err.message ?: "Failed to create admin account", isError = true)
                }
        }
    }

    fun loginStaff(staff: StaffAccountEntity, pin: String) {
        viewModelScope.launch {
            val ok = repository.verifyStaffPin(staff, pin)
            if (ok) {
                _activeStaff.value = staff
                _adminTab.value = AdminTab.DASHBOARD
                postMessage("Signed in as ${staff.fullName} (${StaffRole.fromString(staff.role).titleEn})")
            } else {
                postMessage("Incorrect PIN or inactive account.", isError = true)
            }
        }
    }

    fun logoutStaff() {
        _activeStaff.value = null
        _adminTab.value = AdminTab.DASHBOARD
    }

    fun addStaffAccount(fullName: String, phone: String, role: StaffRole, licenseNo: String, pin: String) {
        val current = _activeStaff.value ?: return
        if (!StaffRole.fromString(current.role).canManageStaff) {
            postMessage("Permission denied: Admin only.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.createStaffAccount(fullName, phone, role, licenseNo, pin)
                .onSuccess { postMessage("Staff member added: ${it.fullName}") }
                .onFailure { postMessage(it.message ?: "Failed to add staff", isError = true) }
        }
    }

    fun toggleStaffActive(target: StaffAccountEntity) {
        val current = _activeStaff.value ?: return
        if (!StaffRole.fromString(current.role).canManageStaff) return
        if (target.id == current.id) {
            postMessage("Cannot deactivate your own active Admin account.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.updateStaffStatus(target, !target.isActive)
                .onSuccess { postMessage("Updated ${target.fullName} status.") }
                .onFailure { postMessage(it.message ?: "Update failed", isError = true) }
        }
    }

    fun changeOwnPin(newPin: String) {
        val current = _activeStaff.value ?: return
        viewModelScope.launch {
            repository.updateStaffPin(current, newPin)
                .onSuccess { postMessage("Your PIN has been updated.") }
                .onFailure { postMessage(it.message ?: "Invalid PIN", isError = true) }
        }
    }

    // Customer Cart & Prescription
    fun addToCustomerCart(medicine: MedicineEntity) {
        if (!medicine.isSellable()) {
            val reason = if (medicine.expiryStatus() == ExpiryStatus.EXPIRED) {
                "Blocked: ${medicine.name} is expired and cannot be sold."
            } else {
                "${medicine.name} is currently out of stock."
            }
            postMessage(reason, isError = true)
            return
        }
        val currentQty = _customerCart.value[medicine.id] ?: 0
        if (currentQty >= medicine.availableStock) {
            postMessage("Only ${medicine.availableStock} units available in stock.", isError = true)
            return
        }
        _customerCart.update { it + (medicine.id to (currentQty + 1)) }
        postMessage("Added ${medicine.name} to cart")
    }

    fun updateCustomerCartQty(medicineId: Long, delta: Int) {
        val med = medicines.value.firstOrNull { it.id == medicineId }
        val currentQty = _customerCart.value[medicineId] ?: 0
        val next = currentQty + delta
        if (next <= 0) {
            _customerCart.update { it - medicineId }
            return
        }
        if (med != null && !med.isSellable()) {
            _customerCart.update { it - medicineId }
            postMessage("Removed ${med.name} (expired or unavailable).", isError = true)
            return
        }
        if (med != null && next > med.availableStock) {
            postMessage("Maximum available stock is ${med.availableStock}.", isError = true)
            return
        }
        _customerCart.update { it + (medicineId to next) }
    }

    fun attachPrescriptionUri(uri: Uri) {
        viewModelScope.launch {
            repository.savePrescriptionImage(uri)
                .onSuccess { path ->
                    _uploadedPrescriptionPath.value = path
                    postMessage("Prescription photo attached for pharmacist review.")
                }
                .onFailure { err ->
                    postMessage(err.message ?: "Could not attach prescription", isError = true)
                }
        }
    }

    fun clearPrescriptionAttachment() {
        _uploadedPrescriptionPath.value = null
    }

    fun placeCustomerOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        paymentMode: String,
        prescriptionNotes: String,
        onSuccess: (String) -> Unit
    ) {
        val lines = _customerCart.value.entries.map { CartRequestLine(it.key, it.value) }
        if (lines.isEmpty()) {
            postMessage("Your cart is empty.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.placeCustomerOrder(
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                paymentMode = paymentMode,
                prescriptionImagePath = _uploadedPrescriptionPath.value,
                prescriptionNotes = prescriptionNotes,
                lines = lines
            ).onSuccess { orderNumber ->
                _customerCart.value = emptyMap()
                _uploadedPrescriptionPath.value = null
                _customerTab.value = CustomerTab.ORDERS
                postMessage("Order $orderNumber placed successfully!")
                onSuccess(orderNumber)
            }.onFailure { err ->
                postMessage(err.message ?: "Failed to place order", isError = true)
            }
        }
    }

    // Admin Medicine & Purchase
    fun saveMedicine(medicine: MedicineEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveMedicine(medicine)
                .onSuccess {
                    postMessage("Saved ${medicine.name}")
                    onDone()
                }
                .onFailure { postMessage(it.message ?: "Could not save medicine", isError = true) }
        }
    }

    fun deleteMedicine(medicine: MedicineEntity) {
        val role = _activeStaff.value?.let { StaffRole.fromString(it.role) }
        if (role?.canDeleteMedicines != true) {
            postMessage("Permission denied: only Pharmacist or Admin can delete medicines.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.deleteMedicine(medicine.id)
                .onSuccess { postMessage("Deleted ${medicine.name}") }
                .onFailure { postMessage(it.message ?: "Delete failed", isError = true) }
        }
    }

    fun saveSupplier(supplier: SupplierEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveSupplier(supplier)
                .onSuccess {
                    postMessage("Supplier ${supplier.name} saved")
                    onDone()
                }
                .onFailure { postMessage(it.message ?: "Failed to save supplier", isError = true) }
        }
    }

    fun recordPurchase(
        supplier: SupplierEntity,
        medicine: MedicineEntity,
        batchNumber: String,
        expiryDateMillis: Long,
        quantity: Int,
        purchasePrice: Double,
        sellingPrice: Double?,
        mrp: Double?,
        invoiceNumber: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordPurchase(
                supplierId = supplier.id,
                supplierName = supplier.name,
                medicineId = medicine.id,
                batchNumber = batchNumber,
                expiryDateMillis = expiryDateMillis,
                quantity = quantity,
                purchasePrice = purchasePrice,
                sellingPrice = sellingPrice,
                mrp = mrp,
                invoiceNumber = invoiceNumber
            ).onSuccess {
                postMessage("Recorded purchase of $quantity x ${medicine.name}")
                onDone()
            }.onFailure {
                postMessage(it.message ?: "Failed to record purchase", isError = true)
            }
        }
    }

    // Admin Billing / POS
    fun addToBill(medicine: MedicineEntity) {
        if (medicine.expiryStatus() == ExpiryStatus.EXPIRED) {
            postMessage("BLOCKED: ${medicine.name} (Batch ${medicine.batchNumber}) is EXPIRED!", isError = true)
            return
        }
        if (medicine.availableStock <= 0) {
            postMessage("${medicine.name} is out of stock.", isError = true)
            return
        }
        val current = _billCart.value[medicine.id] ?: 0
        if (current >= medicine.availableStock) {
            postMessage("Cannot exceed available stock (${medicine.availableStock}).", isError = true)
            return
        }
        _billCart.update { it + (medicine.id to (current + 1)) }
    }

    fun updateBillQty(medicineId: Long, delta: Int) {
        val med = medicines.value.firstOrNull { it.id == medicineId }
        val current = _billCart.value[medicineId] ?: 0
        val next = current + delta
        if (next <= 0) {
            _billCart.update { it - medicineId }
            return
        }
        if (med != null && next > med.availableStock) {
            postMessage("Only ${med.availableStock} units in stock.", isError = true)
            return
        }
        _billCart.update { it + (medicineId to next) }
    }

    fun clearBillCart() {
        _billCart.value = emptyMap()
    }

    fun completeBill(
        customerName: String,
        customerPhone: String,
        discountPercent: Double,
        paymentMode: String,
        onCreated: (Long) -> Unit
    ) {
        val staff = _activeStaff.value ?: return
        val role = StaffRole.fromString(staff.role)
        val settingsLimit = shopSettings.value.maxStaffDiscountPercent
        val maxAllowed = if (role == StaffRole.ADMIN) 50.0 else minOf(role.maxDiscountPercent, settingsLimit)
        if (discountPercent > maxAllowed) {
            postMessage("Permitted discount limit for ${role.titleEn} is ${maxAllowed.toInt()}%.", isError = true)
            return
        }
        val lines = _billCart.value.entries.map { CartRequestLine(it.key, it.value) }
        if (lines.isEmpty()) {
            postMessage("Add at least one medicine to generate a bill.", isError = true)
            return
        }
        viewModelScope.launch {
            repository.createBill(
                customerName = customerName,
                customerPhone = customerPhone,
                discountPercent = discountPercent,
                paymentMode = paymentMode,
                staffName = staff.fullName,
                lines = lines
            ).onSuccess { billId ->
                _billCart.value = emptyMap()
                postMessage("Invoice created successfully!")
                onCreated(billId)
            }.onFailure { err ->
                postMessage(err.message ?: "Billing failed", isError = true)
            }
        }
    }

    // Order / Prescription Review
    fun advanceOrderStatus(order: CustomerOrderEntity, nextStatus: OrderStatus) {
        val staff = _activeStaff.value ?: return
        viewModelScope.launch {
            repository.approvePrescriptionAndAdvanceOrder(order, staff, nextStatus)
                .onSuccess { postMessage("Order ${order.orderNumber} updated to ${nextStatus.labelEn}") }
                .onFailure { postMessage(it.message ?: "Action blocked", isError = true) }
        }
    }

    fun rejectOrder(order: CustomerOrderEntity, reason: String) {
        val staff = _activeStaff.value ?: return
        viewModelScope.launch {
            repository.rejectOrder(order.id, staff, reason)
                .onSuccess { postMessage("Order ${order.orderNumber} rejected & stock restored.") }
                .onFailure { postMessage(it.message ?: "Rejection failed", isError = true) }
        }
    }

    // Settings, Demo & Backup
    fun saveShopSettings(settings: ShopSettingsEntity) {
        viewModelScope.launch {
            repository.saveShopSettings(settings)
                .onSuccess { postMessage("Shop settings saved.") }
                .onFailure { postMessage(it.message ?: "Failed to save settings", isError = true) }
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            repository.loadClearlyLabeledDemoData()
                .onSuccess { postMessage("Clearly-labeled DEMO data loaded for preview.") }
                .onFailure { postMessage(it.message ?: "Failed to load demo data", isError = true) }
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            repository.clearAllDemoData()
                .onSuccess { postMessage("All DEMO data cleared.") }
                .onFailure { postMessage(it.message ?: "Failed to clear demo data", isError = true) }
        }
    }

    fun exportBackup(onJsonReady: (String) -> Unit) {
        viewModelScope.launch {
            repository.exportBackupJson()
                .onSuccess { json -> onJsonReady(json) }
                .onFailure { postMessage(it.message ?: "Backup export failed", isError = true) }
        }
    }

    fun restoreBackup(rawJson: String) {
        viewModelScope.launch {
            repository.restoreFromBackupJson(rawJson)
                .onSuccess { postMessage("Backup restored successfully!") }
                .onFailure { postMessage(it.message ?: "Invalid backup file", isError = true) }
        }
    }
}
