package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.AppDatabase
import com.example.data.local.BillWithItems
import com.example.data.local.CartRequestLine
import com.example.data.local.MedicalDao
import com.example.data.local.OrderWithItems
import com.example.data.model.BillEntity
import com.example.data.model.BillItemEntity
import com.example.data.model.CustomerOrderEntity
import com.example.data.model.CustomerOrderItemEntity
import com.example.data.model.MedicineCategory
import com.example.data.model.MedicineEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PurchaseEntity
import com.example.data.model.SecurityUtils
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.StaffAccountEntity
import com.example.data.model.StaffRole
import com.example.data.model.SupplierEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class MedicalRepository(
    private val dao: MedicalDao,
    private val appContext: Context
) {
    constructor(context: Context) : this(
        AppDatabase.getInstance(context).medicalDao(),
        context.applicationContext
    )

    val medicines: Flow<List<MedicineEntity>> = dao.observeMedicines()
    val suppliers: Flow<List<SupplierEntity>> = dao.observeSuppliers()
    val purchases: Flow<List<PurchaseEntity>> = dao.observePurchases()
    val billsWithItems: Flow<List<BillWithItems>> = dao.observeBillsWithItems()
    val ordersWithItems: Flow<List<OrderWithItems>> = dao.observeOrdersWithItems()
    val staffAccounts: Flow<List<StaffAccountEntity>> = dao.observeStaff()
    val shopSettings: Flow<ShopSettingsEntity> = dao.observeShopSettings().map {
        it ?: ShopSettingsEntity()
    }

    suspend fun ensureDefaultsInitialized() = withContext(Dispatchers.IO) {
        if (dao.getShopSettingsOnce() == null) {
            dao.upsertShopSettings(ShopSettingsEntity())
        }
    }

    // Medicine CRUD
    suspend fun saveMedicine(medicine: MedicineEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(medicine.name.isNotBlank()) { "Medicine name is required" }
            require(medicine.companyName.isNotBlank()) { "Company name is required" }
            require(medicine.batchNumber.isNotBlank()) { "Batch number is required" }
            require(medicine.sellingPrice >= 0 && medicine.mrp >= 0 && medicine.purchasePrice >= 0) {
                "Prices cannot be negative"
            }
            require(medicine.availableStock >= 0 && medicine.totalQuantity >= 0) {
                "Stock quantities cannot be negative"
            }
            val now = System.currentTimeMillis()
            if (medicine.id == 0L) {
                dao.insertMedicine(medicine.copy(createdAtMillis = now, updatedAtMillis = now))
            } else {
                dao.updateMedicine(medicine.copy(updatedAtMillis = now))
            }
            Unit
        }
    }

    suspend fun deleteMedicine(medicineId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.deleteMedicineById(medicineId)
        }
    }

    // Supplier & Purchase
    suspend fun saveSupplier(supplier: SupplierEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(supplier.name.isNotBlank()) { "Supplier name is required" }
            require(supplier.contactPhone.isNotBlank()) { "Contact phone is required" }
            if (supplier.id == 0L) {
                dao.insertSupplier(supplier)
            } else {
                dao.updateSupplier(supplier)
            }
            Unit
        }
    }

    suspend fun recordPurchase(
        supplierId: Long,
        supplierName: String,
        medicineId: Long,
        batchNumber: String,
        expiryDateMillis: Long,
        quantity: Int,
        purchasePrice: Double,
        sellingPrice: Double?,
        mrp: Double?,
        invoiceNumber: String,
        isDemo: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.recordPurchaseTransaction(
                supplierId = supplierId,
                supplierName = supplierName,
                medicineId = medicineId,
                batchNumber = batchNumber,
                expiryDateMillis = expiryDateMillis,
                quantity = quantity,
                purchasePrice = purchasePrice,
                sellingPrice = sellingPrice,
                mrp = mrp,
                invoiceNumber = invoiceNumber,
                isDemo = isDemo
            )
        }
    }

    // Billing
    suspend fun createBill(
        customerName: String,
        customerPhone: String,
        discountPercent: Double,
        paymentMode: String,
        staffName: String,
        lines: List<CartRequestLine>
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val billNum = "BMH-${System.currentTimeMillis().toString().takeLast(6)}"
            dao.createBillTransaction(
                billNumber = billNum,
                customerName = customerName,
                customerPhone = customerPhone,
                discountPercent = discountPercent,
                paymentMode = paymentMode,
                staffName = staffName,
                lines = lines,
                isDemo = false
            )
        }
    }

    // Customer Prescription Image Copy (Photo Picker URI -> Internal Files Dir)
    suspend fun savePrescriptionImage(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(appContext.filesDir, "prescriptions").apply { mkdirs() }
            val destFile = File(dir, "rx_${System.currentTimeMillis()}.jpg")
            appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected prescription image")
            destFile.absolutePath
        }
    }

    // Customer Order
    suspend fun placeCustomerOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        paymentMode: String,
        prescriptionImagePath: String?,
        prescriptionNotes: String,
        lines: List<CartRequestLine>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(customerName.isNotBlank()) { "Please enter your name" }
            require(customerPhone.trim().length >= 10) { "Please enter a valid 10-digit mobile number" }
            require(deliveryAddress.isNotBlank()) { "Please enter delivery or pickup address" }
            val orderNum = "ORD-${System.currentTimeMillis().toString().takeLast(6)}"
            dao.placeCustomerOrderTransaction(
                orderNumber = orderNum,
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                paymentMode = paymentMode,
                prescriptionImagePath = prescriptionImagePath,
                prescriptionNotes = prescriptionNotes,
                lines = lines,
                isDemo = false
            )
            orderNum
        }
    }

    suspend fun approvePrescriptionAndAdvanceOrder(
        order: CustomerOrderEntity,
        reviewer: StaffAccountEntity,
        nextStatus: OrderStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val role = StaffRole.fromString(reviewer.role)
            if (order.hasPrescriptionItems && !role.canApproveRx) {
                throw SecurityException("Only a qualified Registered Pharmacist or Admin can approve prescription orders under Indian Pharmacy Law.")
            }
            val now = System.currentTimeMillis()
            val updated = order.copy(
                status = nextStatus.name,
                pharmacistReviewedBy = if (order.hasPrescriptionItems && order.pharmacistReviewedBy == null) {
                    reviewer.fullName
                } else {
                    order.pharmacistReviewedBy
                },
                pharmacistLicenseNo = if (order.hasPrescriptionItems && order.pharmacistLicenseNo == null) {
                    reviewer.licenseNumber.ifBlank { "REG-PHARM-BIHAR" }
                } else {
                    order.pharmacistLicenseNo
                },
                pharmacistReviewedAtMillis = if (order.hasPrescriptionItems && order.pharmacistReviewedAtMillis == null) {
                    now
                } else {
                    order.pharmacistReviewedAtMillis
                },
                updatedAtMillis = now
            )
            dao.updateOrder(updated)
        }
    }

    suspend fun rejectOrder(
        orderId: Long,
        reviewer: StaffAccountEntity,
        reason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val role = StaffRole.fromString(reviewer.role)
            if (!role.canApproveRx && !role.canManageStaff) {
                // Staff can still cancel non-Rx or escalate, but only pharmacist/admin rejects Rx
                val order = dao.getOrderById(orderId)
                if (order?.hasPrescriptionItems == true && !role.canApproveRx) {
                    throw SecurityException("Pharmacist review required for prescription orders.")
                }
            }
            dao.rejectOrderTransaction(
                orderId = orderId,
                reviewerName = reviewer.fullName,
                licenseNo = reviewer.licenseNumber,
                reason = reason
            )
        }
    }

    // Staff & Auth
    suspend fun createStaffAccount(
        fullName: String,
        phone: String,
        role: StaffRole,
        licenseNumber: String,
        pin: String
    ): Result<StaffAccountEntity> = withContext(Dispatchers.IO) {
        runCatching {
            require(fullName.isNotBlank()) { "Full name is required" }
            require(phone.isNotBlank()) { "Phone number is required" }
            require(SecurityUtils.isValidPinFormat(pin)) { "PIN must be 4 to 6 digits" }
            if (role == StaffRole.PHARMACIST) {
                require(licenseNumber.isNotBlank()) { "Pharmacist Registration / License No. is required" }
            }
            val salt = SecurityUtils.generateSalt()
            val hash = SecurityUtils.hashPin(pin, salt)
            val entity = StaffAccountEntity(
                fullName = fullName.trim(),
                phone = phone.trim(),
                role = role.name,
                licenseNumber = licenseNumber.trim(),
                pinSalt = salt,
                pinHash = hash,
                isActive = true
            )
            val id = dao.insertStaff(entity)
            entity.copy(id = id)
        }
    }

    suspend fun verifyStaffPin(staff: StaffAccountEntity, pin: String): Boolean =
        withContext(Dispatchers.Default) {
            staff.isActive && SecurityUtils.verifyPin(pin, staff.pinSalt, staff.pinHash)
        }

    suspend fun updateStaffStatus(staff: StaffAccountEntity, isActive: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                dao.updateStaff(staff.copy(isActive = isActive))
            }
        }

    suspend fun updateStaffPin(staff: StaffAccountEntity, newPin: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(SecurityUtils.isValidPinFormat(newPin)) { "PIN must be 4 to 6 digits" }
                val salt = SecurityUtils.generateSalt()
                val hash = SecurityUtils.hashPin(newPin, salt)
                dao.updateStaff(staff.copy(pinSalt = salt, pinHash = hash))
            }
        }

    // Settings
    suspend fun saveShopSettings(settings: ShopSettingsEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(settings.shopName.isNotBlank()) { "Shop name cannot be empty" }
                require(settings.address.isNotBlank()) { "Address cannot be empty" }
                require(settings.phone.isNotBlank()) { "Phone number cannot be empty" }
                dao.upsertShopSettings(settings)
            }
        }

    // Clearly-Labeled DEMO Data Loader & Cleaner
    suspend fun loadClearlyLabeledDemoData(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.clearAllDemoData()
            val now = System.currentTimeMillis()
            val dayMs = TimeUnit.DAYS.toMillis(1)

            val sup1Id = dao.insertSupplier(
                SupplierEntity(
                    name = "[DEMO] Patna Pharma Distributors",
                    contactPhone = "+91 94310 11223",
                    email = "patna.dist@example.com",
                    address = "Govind Mitra Road, Patna, Bihar",
                    gstin = "10DEMOGST001Z1",
                    isDemo = true
                )
            )
            val sup2Id = dao.insertSupplier(
                SupplierEntity(
                    name = "[DEMO] Gopalganj Medico Agency",
                    contactPhone = "+91 99340 88776",
                    address = "Station Road, Gopalganj, Bihar",
                    gstin = "10DEMOGST002Z2",
                    isDemo = true
                )
            )

            val med1Id = dao.insertMedicine(
                MedicineEntity(
                    name = "Dolo 650mg Tablet (15s)",
                    genericName = "Paracetamol 650mg",
                    companyName = "Micro Labs",
                    category = MedicineCategory.TABLETS.name,
                    batchNumber = "DL-2604",
                    expiryDateMillis = now + 365 * dayMs,
                    purchasePrice = 24.0,
                    sellingPrice = 32.0,
                    mrp = 35.0,
                    totalQuantity = 120,
                    availableStock = 85,
                    lowStockThreshold = 15,
                    barcode = "8901234500011",
                    requiresPrescription = false,
                    isDemo = true
                )
            )
            val med2Id = dao.insertMedicine(
                MedicineEntity(
                    name = "Augmentin 625 Duo Tablet (10s)",
                    genericName = "Amoxycillin + Clavulanic Acid",
                    companyName = "GSK Pharma",
                    category = MedicineCategory.TABLETS.name,
                    batchNumber = "AG-2611",
                    expiryDateMillis = now + 240 * dayMs,
                    purchasePrice = 158.0,
                    sellingPrice = 198.0,
                    mrp = 223.0,
                    totalQuantity = 50,
                    availableStock = 32,
                    lowStockThreshold = 10,
                    barcode = "8901234500028",
                    requiresPrescription = true,
                    isDemo = true
                )
            )
            val med3Id = dao.insertMedicine(
                MedicineEntity(
                    name = "Benadryl Cough Syrup 150ml",
                    genericName = "Diphenhydramine + Ammonium Chloride",
                    companyName = "Kenvue",
                    category = MedicineCategory.SYRUPS.name,
                    batchNumber = "BN-2509",
                    expiryDateMillis = now + 25 * dayMs, // Expiring soon alert!
                    purchasePrice = 98.0,
                    sellingPrice = 128.0,
                    mrp = 142.0,
                    totalQuantity = 30,
                    availableStock = 7, // Low stock alert!
                    lowStockThreshold = 10,
                    barcode = "8901234500035",
                    requiresPrescription = false,
                    isDemo = true
                )
            )
            dao.insertMedicine(
                MedicineEntity(
                    name = "Azithral 500mg Tablet (5s)",
                    genericName = "Azithromycin 500mg",
                    companyName = "Alembic",
                    category = MedicineCategory.TABLETS.name,
                    batchNumber = "AZ-2401",
                    expiryDateMillis = now - 15 * dayMs, // EXPIRED: blocked from sale!
                    purchasePrice = 92.0,
                    sellingPrice = 115.0,
                    mrp = 131.0,
                    totalQuantity = 20,
                    availableStock = 12,
                    lowStockThreshold = 5,
                    barcode = "8901234500042",
                    requiresPrescription = true,
                    isDemo = true
                )
            )
            val med5Id = dao.insertMedicine(
                MedicineEntity(
                    name = "Electral ORS Powder 21.8g",
                    genericName = "Oral Rehydration Salts",
                    companyName = "FDC Ltd",
                    category = MedicineCategory.FIRST_AID.name,
                    batchNumber = "EL-2701",
                    expiryDateMillis = now + 400 * dayMs,
                    purchasePrice = 15.0,
                    sellingPrice = 21.0,
                    mrp = 22.0,
                    totalQuantity = 100,
                    availableStock = 64,
                    lowStockThreshold = 20,
                    barcode = "8901234500059",
                    requiresPrescription = false,
                    isDemo = true
                )
            )
            dao.insertMedicine(
                MedicineEntity(
                    name = "Becosules Capsules (20s)",
                    genericName = "B-Complex + Vitamin C",
                    companyName = "Pfizer",
                    category = MedicineCategory.VITAMINS.name,
                    batchNumber = "BC-2608",
                    expiryDateMillis = now + 300 * dayMs,
                    purchasePrice = 41.0,
                    sellingPrice = 52.0,
                    mrp = 56.0,
                    totalQuantity = 40,
                    availableStock = 0, // Out of stock!
                    lowStockThreshold = 10,
                    barcode = "8901234500066",
                    requiresPrescription = false,
                    isDemo = true
                )
            )

            dao.insertPurchase(
                PurchaseEntity(
                    supplierId = sup1Id,
                    supplierName = "[DEMO] Patna Pharma Distributors",
                    medicineId = med1Id,
                    medicineName = "Dolo 650mg Tablet (15s)",
                    batchNumber = "DL-2604",
                    quantity = 120,
                    purchasePricePerUnit = 24.0,
                    totalCost = 2880.0,
                    invoiceNumber = "DEMO-INV-101",
                    purchasedAtMillis = now - 2 * TimeUnit.HOURS.toMillis(1),
                    isDemo = true
                )
            )
            dao.insertPurchase(
                PurchaseEntity(
                    supplierId = sup2Id,
                    supplierName = "[DEMO] Gopalganj Medico Agency",
                    medicineId = med2Id,
                    medicineName = "Augmentin 625 Duo Tablet (10s)",
                    batchNumber = "AG-2611",
                    quantity = 50,
                    purchasePricePerUnit = 158.0,
                    totalCost = 7900.0,
                    invoiceNumber = "DEMO-INV-102",
                    purchasedAtMillis = now - 1 * TimeUnit.HOURS.toMillis(1),
                    isDemo = true
                )
            )

            val demoBillId = dao.insertBill(
                BillEntity(
                    billNumber = "DEMO-BMH-001",
                    customerName = "[DEMO] Ramesh Prasad",
                    customerPhone = "9876500001",
                    subtotal = 106.0,
                    discountPercent = 5.0,
                    discountAmount = 5.3,
                    netTotal = 100.7,
                    estimatedProfit = 22.7,
                    paymentMode = "UPI",
                    staffName = "Demo Counter",
                    billedAtMillis = now - TimeUnit.MINUTES.toMillis(45),
                    isDemo = true
                )
            )
            dao.insertBillItems(
                listOf(
                    BillItemEntity(
                        billId = demoBillId,
                        medicineId = med1Id,
                        medicineName = "Dolo 650mg Tablet (15s)",
                        batchNumber = "DL-2604",
                        quantity = 2,
                        unitPrice = 32.0,
                        purchasePrice = 24.0,
                        lineTotal = 64.0
                    ),
                    BillItemEntity(
                        billId = demoBillId,
                        medicineId = med5Id,
                        medicineName = "Electral ORS Powder 21.8g",
                        batchNumber = "EL-2701",
                        quantity = 2,
                        unitPrice = 21.0,
                        purchasePrice = 15.0,
                        lineTotal = 42.0
                    )
                )
            )

            val demoOrderId = dao.insertOrder(
                CustomerOrderEntity(
                    orderNumber = "DEMO-ORD-201",
                    customerName = "[DEMO] Sunita Devi",
                    customerPhone = "9123456780",
                    deliveryAddress = "Near Barauli Chowk, Gopalganj, Bihar",
                    paymentMode = "Cash on Delivery",
                    totalAmount = 230.0,
                    hasPrescriptionItems = true,
                    prescriptionImagePath = null,
                    prescriptionNotes = "Demo Rx order awaiting pharmacist approval",
                    status = OrderStatus.PENDING_PHARMACIST_REVIEW.name,
                    placedAtMillis = now - TimeUnit.MINUTES.toMillis(20),
                    updatedAtMillis = now - TimeUnit.MINUTES.toMillis(20),
                    isDemo = true
                )
            )
            dao.insertOrderItems(
                listOf(
                    CustomerOrderItemEntity(
                        orderId = demoOrderId,
                        medicineId = med2Id,
                        medicineName = "Augmentin 625 Duo Tablet (10s)",
                        quantity = 1,
                        unitPrice = 198.0,
                        requiresPrescription = true
                    ),
                    CustomerOrderItemEntity(
                        orderId = demoOrderId,
                        medicineId = med1Id,
                        medicineName = "Dolo 650mg Tablet (15s)",
                        quantity = 1,
                        unitPrice = 32.0,
                        requiresPrescription = false
                    )
                )
            )
            Unit
        }
    }

    suspend fun clearAllDemoData(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            dao.clearAllDemoData()
        }
    }

    // JSON Backup & Restore
    suspend fun exportBackupJson(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = dao.getShopSettingsOnce() ?: ShopSettingsEntity()
            val meds = dao.getAllMedicinesOnce()
            val suppliers = dao.getAllSuppliersOnce()
            val purchases = dao.getAllPurchasesOnce()
            val bills = dao.getAllBillsOnce()
            val billItems = dao.getAllBillItemsOnce()
            val orders = dao.getAllOrdersOnce()
            val orderItems = dao.getAllOrderItemsOnce()

            val root = JSONObject().apply {
                put("version", 1)
                put("exportedAtMillis", System.currentTimeMillis())
                put("settings", JSONObject().apply {
                    put("shopName", settings.shopName)
                    put("address", settings.address)
                    put("phone", settings.phone)
                    put("whatsappPhone", settings.whatsappPhone)
                    put("drugLicenseNo", settings.drugLicenseNo)
                    put("gstin", settings.gstin)
                    put("maxStaffDiscountPercent", settings.maxStaffDiscountPercent)
                    put("lowStockDefaultThreshold", settings.lowStockDefaultThreshold)
                    put("expiryAlertDays", settings.expiryAlertDays)
                })
                put("medicines", JSONArray().apply {
                    meds.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("name", m.name)
                            put("genericName", m.genericName)
                            put("companyName", m.companyName)
                            put("category", m.category)
                            put("batchNumber", m.batchNumber)
                            put("expiryDateMillis", m.expiryDateMillis)
                            put("purchasePrice", m.purchasePrice)
                            put("sellingPrice", m.sellingPrice)
                            put("mrp", m.mrp)
                            put("totalQuantity", m.totalQuantity)
                            put("availableStock", m.availableStock)
                            put("lowStockThreshold", m.lowStockThreshold)
                            put("barcode", m.barcode)
                            put("requiresPrescription", m.requiresPrescription)
                            put("isDemo", m.isDemo)
                            put("createdAtMillis", m.createdAtMillis)
                            put("updatedAtMillis", m.updatedAtMillis)
                        })
                    }
                })
                put("suppliers", JSONArray().apply {
                    suppliers.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("name", s.name)
                            put("contactPhone", s.contactPhone)
                            put("email", s.email)
                            put("address", s.address)
                            put("gstin", s.gstin)
                            put("isDemo", s.isDemo)
                            put("createdAtMillis", s.createdAtMillis)
                        })
                    }
                })
                put("purchases", JSONArray().apply {
                    purchases.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("supplierId", p.supplierId)
                            put("supplierName", p.supplierName)
                            put("medicineId", p.medicineId)
                            put("medicineName", p.medicineName)
                            put("batchNumber", p.batchNumber)
                            put("quantity", p.quantity)
                            put("purchasePricePerUnit", p.purchasePricePerUnit)
                            put("totalCost", p.totalCost)
                            put("invoiceNumber", p.invoiceNumber)
                            put("purchasedAtMillis", p.purchasedAtMillis)
                            put("isDemo", p.isDemo)
                        })
                    }
                })
                put("bills", JSONArray().apply {
                    bills.forEach { b ->
                        put(JSONObject().apply {
                            put("id", b.id)
                            put("billNumber", b.billNumber)
                            put("customerName", b.customerName)
                            put("customerPhone", b.customerPhone)
                            put("subtotal", b.subtotal)
                            put("discountPercent", b.discountPercent)
                            put("discountAmount", b.discountAmount)
                            put("netTotal", b.netTotal)
                            put("estimatedProfit", b.estimatedProfit)
                            put("paymentMode", b.paymentMode)
                            put("staffName", b.staffName)
                            put("billedAtMillis", b.billedAtMillis)
                            put("isDemo", b.isDemo)
                        })
                    }
                })
                put("billItems", JSONArray().apply {
                    billItems.forEach { bi ->
                        put(JSONObject().apply {
                            put("id", bi.id)
                            put("billId", bi.billId)
                            put("medicineId", bi.medicineId)
                            put("medicineName", bi.medicineName)
                            put("batchNumber", bi.batchNumber)
                            put("quantity", bi.quantity)
                            put("unitPrice", bi.unitPrice)
                            put("purchasePrice", bi.purchasePrice)
                            put("lineTotal", bi.lineTotal)
                        })
                    }
                })
                put("orders", JSONArray().apply {
                    orders.forEach { o ->
                        put(JSONObject().apply {
                            put("id", o.id)
                            put("orderNumber", o.orderNumber)
                            put("customerName", o.customerName)
                            put("customerPhone", o.customerPhone)
                            put("deliveryAddress", o.deliveryAddress)
                            put("paymentMode", o.paymentMode)
                            put("totalAmount", o.totalAmount)
                            put("hasPrescriptionItems", o.hasPrescriptionItems)
                            put("prescriptionNotes", o.prescriptionNotes)
                            put("status", o.status)
                            put("pharmacistReviewedBy", o.pharmacistReviewedBy ?: "")
                            put("pharmacistLicenseNo", o.pharmacistLicenseNo ?: "")
                            put("rejectionReason", o.rejectionReason ?: "")
                            put("stockRestoredOnCancel", o.stockRestoredOnCancel)
                            put("placedAtMillis", o.placedAtMillis)
                            put("updatedAtMillis", o.updatedAtMillis)
                            put("isDemo", o.isDemo)
                        })
                    }
                })
                put("orderItems", JSONArray().apply {
                    orderItems.forEach { oi ->
                        put(JSONObject().apply {
                            put("id", oi.id)
                            put("orderId", oi.orderId)
                            put("medicineId", oi.medicineId)
                            put("medicineName", oi.medicineName)
                            put("quantity", oi.quantity)
                            put("unitPrice", oi.unitPrice)
                            put("requiresPrescription", oi.requiresPrescription)
                        })
                    }
                })
            }
            root.toString(2)
        }
    }

    suspend fun restoreFromBackupJson(rawJson: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson)
            val sObj = root.optJSONObject("settings")
            val settings = sObj?.let {
                ShopSettingsEntity(
                    id = 1,
                    shopName = it.optString("shopName", "Bimal Medical Hall"),
                    address = it.optString("address", "Dewapur, Barauli, Gopalganj, Bihar, India"),
                    phone = it.optString("phone", "+91 98765 43210"),
                    whatsappPhone = it.optString("whatsappPhone", "+91 98765 43210"),
                    drugLicenseNo = it.optString("drugLicenseNo", ""),
                    gstin = it.optString("gstin", ""),
                    maxStaffDiscountPercent = it.optDouble("maxStaffDiscountPercent", 10.0),
                    lowStockDefaultThreshold = it.optInt("lowStockDefaultThreshold", 10),
                    expiryAlertDays = it.optInt("expiryAlertDays", 60)
                )
            }

            val medsArr = root.optJSONArray("medicines") ?: JSONArray()
            val meds = (0 until medsArr.length()).map { i ->
                val o = medsArr.getJSONObject(i)
                MedicineEntity(
                    id = o.optLong("id", 0),
                    name = o.getString("name"),
                    genericName = o.optString("genericName", ""),
                    companyName = o.optString("companyName", ""),
                    category = o.optString("category", MedicineCategory.TABLETS.name),
                    batchNumber = o.optString("batchNumber", ""),
                    expiryDateMillis = o.getLong("expiryDateMillis"),
                    purchasePrice = o.optDouble("purchasePrice", 0.0),
                    sellingPrice = o.optDouble("sellingPrice", 0.0),
                    mrp = o.optDouble("mrp", 0.0),
                    totalQuantity = o.optInt("totalQuantity", 0),
                    availableStock = o.optInt("availableStock", 0),
                    lowStockThreshold = o.optInt("lowStockThreshold", 10),
                    barcode = o.optString("barcode", ""),
                    requiresPrescription = o.optBoolean("requiresPrescription", false),
                    isDemo = o.optBoolean("isDemo", false),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            }

            val supArr = root.optJSONArray("suppliers") ?: JSONArray()
            val suppliers = (0 until supArr.length()).map { i ->
                val o = supArr.getJSONObject(i)
                SupplierEntity(
                    id = o.optLong("id", 0),
                    name = o.getString("name"),
                    contactPhone = o.optString("contactPhone", ""),
                    email = o.optString("email", ""),
                    address = o.optString("address", ""),
                    gstin = o.optString("gstin", ""),
                    isDemo = o.optBoolean("isDemo", false),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
            }

            val purArr = root.optJSONArray("purchases") ?: JSONArray()
            val purchases = (0 until purArr.length()).map { i ->
                val o = purArr.getJSONObject(i)
                PurchaseEntity(
                    id = o.optLong("id", 0),
                    supplierId = o.optLong("supplierId", 0),
                    supplierName = o.optString("supplierName", ""),
                    medicineId = o.optLong("medicineId", 0),
                    medicineName = o.optString("medicineName", ""),
                    batchNumber = o.optString("batchNumber", ""),
                    quantity = o.optInt("quantity", 0),
                    purchasePricePerUnit = o.optDouble("purchasePricePerUnit", 0.0),
                    totalCost = o.optDouble("totalCost", 0.0),
                    invoiceNumber = o.optString("invoiceNumber", ""),
                    purchasedAtMillis = o.optLong("purchasedAtMillis", System.currentTimeMillis()),
                    isDemo = o.optBoolean("isDemo", false)
                )
            }

            val billsArr = root.optJSONArray("bills") ?: JSONArray()
            val bills = (0 until billsArr.length()).map { i ->
                val o = billsArr.getJSONObject(i)
                BillEntity(
                    id = o.optLong("id", 0),
                    billNumber = o.getString("billNumber"),
                    customerName = o.optString("customerName", "Customer"),
                    customerPhone = o.optString("customerPhone", ""),
                    subtotal = o.optDouble("subtotal", 0.0),
                    discountPercent = o.optDouble("discountPercent", 0.0),
                    discountAmount = o.optDouble("discountAmount", 0.0),
                    netTotal = o.optDouble("netTotal", 0.0),
                    estimatedProfit = o.optDouble("estimatedProfit", 0.0),
                    paymentMode = o.optString("paymentMode", "Cash"),
                    staffName = o.optString("staffName", ""),
                    billedAtMillis = o.optLong("billedAtMillis", System.currentTimeMillis()),
                    isDemo = o.optBoolean("isDemo", false)
                )
            }

            val biArr = root.optJSONArray("billItems") ?: JSONArray()
            val billItems = (0 until biArr.length()).map { i ->
                val o = biArr.getJSONObject(i)
                BillItemEntity(
                    id = o.optLong("id", 0),
                    billId = o.optLong("billId", 0),
                    medicineId = o.optLong("medicineId", 0),
                    medicineName = o.optString("medicineName", ""),
                    batchNumber = o.optString("batchNumber", ""),
                    quantity = o.optInt("quantity", 0),
                    unitPrice = o.optDouble("unitPrice", 0.0),
                    purchasePrice = o.optDouble("purchasePrice", 0.0),
                    lineTotal = o.optDouble("lineTotal", 0.0)
                )
            }

            val ordArr = root.optJSONArray("orders") ?: JSONArray()
            val orders = (0 until ordArr.length()).map { i ->
                val o = ordArr.getJSONObject(i)
                CustomerOrderEntity(
                    id = o.optLong("id", 0),
                    orderNumber = o.getString("orderNumber"),
                    customerName = o.optString("customerName", ""),
                    customerPhone = o.optString("customerPhone", ""),
                    deliveryAddress = o.optString("deliveryAddress", ""),
                    paymentMode = o.optString("paymentMode", "Cash on Delivery"),
                    totalAmount = o.optDouble("totalAmount", 0.0),
                    hasPrescriptionItems = o.optBoolean("hasPrescriptionItems", false),
                    prescriptionImagePath = null,
                    prescriptionNotes = o.optString("prescriptionNotes", ""),
                    status = o.optString("status", OrderStatus.PLACED.name),
                    pharmacistReviewedBy = o.optString("pharmacistReviewedBy", "").ifBlank { null },
                    pharmacistLicenseNo = o.optString("pharmacistLicenseNo", "").ifBlank { null },
                    rejectionReason = o.optString("rejectionReason", "").ifBlank { null },
                    stockRestoredOnCancel = o.optBoolean("stockRestoredOnCancel", false),
                    placedAtMillis = o.optLong("placedAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()),
                    isDemo = o.optBoolean("isDemo", false)
                )
            }

            val oiArr = root.optJSONArray("orderItems") ?: JSONArray()
            val orderItems = (0 until oiArr.length()).map { i ->
                val o = oiArr.getJSONObject(i)
                CustomerOrderItemEntity(
                    id = o.optLong("id", 0),
                    orderId = o.optLong("orderId", 0),
                    medicineId = o.optLong("medicineId", 0),
                    medicineName = o.optString("medicineName", ""),
                    quantity = o.optInt("quantity", 0),
                    unitPrice = o.optDouble("unitPrice", 0.0),
                    requiresPrescription = o.optBoolean("requiresPrescription", false)
                )
            }

            dao.restoreSnapshot(
                settings = settings,
                medicines = meds,
                suppliers = suppliers,
                purchases = purchases,
                bills = bills,
                billItems = billItems,
                orders = orders,
                orderItems = orderItems
            )
        }
    }
}
