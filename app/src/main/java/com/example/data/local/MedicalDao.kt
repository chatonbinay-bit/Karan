package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.BillEntity
import com.example.data.model.BillItemEntity
import com.example.data.model.CustomerOrderEntity
import com.example.data.model.CustomerOrderItemEntity
import com.example.data.model.MedicineEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PurchaseEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.StaffAccountEntity
import com.example.data.model.SupplierEntity
import kotlinx.coroutines.flow.Flow

data class BillWithItems(
    @Embedded val bill: BillEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "billId"
    )
    val items: List<BillItemEntity>
)

data class OrderWithItems(
    @Embedded val order: CustomerOrderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val items: List<CustomerOrderItemEntity>
)

data class CartRequestLine(
    val medicineId: Long,
    val quantity: Int
)

@Dao
interface MedicalDao {

    // Medicines
    @Query("SELECT * FROM medicines ORDER BY name ASC")
    fun observeMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines ORDER BY name ASC")
    suspend fun getAllMedicinesOnce(): List<MedicineEntity>

    @Query("SELECT * FROM medicines WHERE id = :id")
    suspend fun getMedicineById(id: Long): MedicineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: MedicineEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicines(medicines: List<MedicineEntity>)

    @Update
    suspend fun updateMedicine(medicine: MedicineEntity)

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun deleteMedicineById(id: Long)

    // Suppliers
    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers ORDER BY name ASC")
    suspend fun getAllSuppliersOnce(): List<SupplierEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteSupplierById(id: Long)

    // Purchases
    @Query("SELECT * FROM purchases ORDER BY purchasedAtMillis DESC")
    fun observePurchases(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases ORDER BY purchasedAtMillis DESC")
    suspend fun getAllPurchasesOnce(): List<PurchaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(purchase: PurchaseEntity): Long

    @Transaction
    suspend fun recordPurchaseTransaction(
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
        isDemo: Boolean
    ) {
        val med = getMedicineById(medicineId)
            ?: throw IllegalArgumentException("Medicine not found")
        require(quantity > 0) { "Purchase quantity must be greater than zero" }
        val now = System.currentTimeMillis()
        val updatedMed = med.copy(
            batchNumber = batchNumber.ifBlank { med.batchNumber },
            expiryDateMillis = if (expiryDateMillis > 0) expiryDateMillis else med.expiryDateMillis,
            purchasePrice = purchasePrice,
            sellingPrice = sellingPrice ?: med.sellingPrice,
            mrp = mrp ?: med.mrp,
            totalQuantity = med.totalQuantity + quantity,
            availableStock = med.availableStock + quantity,
            updatedAtMillis = now
        )
        updateMedicine(updatedMed)
        insertPurchase(
            PurchaseEntity(
                supplierId = supplierId,
                supplierName = supplierName,
                medicineId = medicineId,
                medicineName = med.name,
                batchNumber = updatedMed.batchNumber,
                quantity = quantity,
                purchasePricePerUnit = purchasePrice,
                totalCost = purchasePrice * quantity,
                invoiceNumber = invoiceNumber,
                purchasedAtMillis = now,
                isDemo = isDemo
            )
        )
    }

    // Bills & Sales
    @Transaction
    @Query("SELECT * FROM bills ORDER BY billedAtMillis DESC")
    fun observeBillsWithItems(): Flow<List<BillWithItems>>

    @Query("SELECT * FROM bills ORDER BY billedAtMillis DESC")
    suspend fun getAllBillsOnce(): List<BillEntity>

    @Query("SELECT * FROM bill_items")
    suspend fun getAllBillItemsOnce(): List<BillItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillItems(items: List<BillItemEntity>)

    @Transaction
    suspend fun createBillTransaction(
        billNumber: String,
        customerName: String,
        customerPhone: String,
        discountPercent: Double,
        paymentMode: String,
        staffName: String,
        lines: List<CartRequestLine>,
        isDemo: Boolean
    ): Long {
        require(lines.isNotEmpty()) { "Bill must contain at least one medicine" }
        val now = System.currentTimeMillis()
        var subtotal = 0.0
        var totalPurchaseCost = 0.0
        val resolvedItems = mutableListOf<BillItemEntity>()

        for (line in lines) {
            require(line.quantity > 0) { "Quantity must be positive" }
            val med = getMedicineById(line.medicineId)
                ?: throw IllegalStateException("Medicine #${line.medicineId} no longer exists")
            if (med.expiryDateMillis <= now) {
                throw IllegalStateException("Blocked: ${med.name} (Batch ${med.batchNumber}) is EXPIRED and cannot be sold.")
            }
            if (med.availableStock < line.quantity) {
                throw IllegalStateException("Insufficient stock for ${med.name}. Available: ${med.availableStock}")
            }
            val lineTotal = med.sellingPrice * line.quantity
            subtotal += lineTotal
            totalPurchaseCost += med.purchasePrice * line.quantity
            updateMedicine(
                med.copy(
                    availableStock = med.availableStock - line.quantity,
                    updatedAtMillis = now
                )
            )
            resolvedItems.add(
                BillItemEntity(
                    billId = 0,
                    medicineId = med.id,
                    medicineName = med.name,
                    batchNumber = med.batchNumber,
                    quantity = line.quantity,
                    unitPrice = med.sellingPrice,
                    purchasePrice = med.purchasePrice,
                    lineTotal = lineTotal
                )
            )
        }

        val clampedDiscountPct = discountPercent.coerceIn(0.0, 50.0)
        val discountAmount = subtotal * (clampedDiscountPct / 100.0)
        val netTotal = (subtotal - discountAmount).coerceAtLeast(0.0)
        val estimatedProfit = netTotal - totalPurchaseCost

        val billId = insertBill(
            BillEntity(
                billNumber = billNumber,
                customerName = customerName.ifBlank { "Walk-in Customer" },
                customerPhone = customerPhone,
                subtotal = subtotal,
                discountPercent = clampedDiscountPct,
                discountAmount = discountAmount,
                netTotal = netTotal,
                estimatedProfit = estimatedProfit,
                paymentMode = paymentMode,
                staffName = staffName,
                billedAtMillis = now,
                isDemo = isDemo
            )
        )
        insertBillItems(resolvedItems.map { it.copy(billId = billId) })
        return billId
    }

    // Customer Orders
    @Transaction
    @Query("SELECT * FROM customer_orders ORDER BY placedAtMillis DESC")
    fun observeOrdersWithItems(): Flow<List<OrderWithItems>>

    @Query("SELECT * FROM customer_orders ORDER BY placedAtMillis DESC")
    suspend fun getAllOrdersOnce(): List<CustomerOrderEntity>

    @Query("SELECT * FROM customer_order_items")
    suspend fun getAllOrderItemsOnce(): List<CustomerOrderItemEntity>

    @Query("SELECT * FROM customer_orders WHERE id = :orderId")
    suspend fun getOrderById(orderId: Long): CustomerOrderEntity?

    @Query("SELECT * FROM customer_order_items WHERE orderId = :orderId")
    suspend fun getOrderItemsByOrderId(orderId: Long): List<CustomerOrderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: CustomerOrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItems(items: List<CustomerOrderItemEntity>)

    @Update
    suspend fun updateOrder(order: CustomerOrderEntity)

    @Transaction
    suspend fun placeCustomerOrderTransaction(
        orderNumber: String,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        paymentMode: String,
        prescriptionImagePath: String?,
        prescriptionNotes: String,
        lines: List<CartRequestLine>,
        isDemo: Boolean
    ): Long {
        require(lines.isNotEmpty()) { "Cart is empty" }
        val now = System.currentTimeMillis()
        var totalAmount = 0.0
        var hasRx = false
        val orderItems = mutableListOf<CustomerOrderItemEntity>()

        for (line in lines) {
            require(line.quantity > 0) { "Quantity must be positive" }
            val med = getMedicineById(line.medicineId)
                ?: throw IllegalStateException("Medicine #${line.medicineId} unavailable")
            if (med.expiryDateMillis <= now) {
                throw IllegalStateException("${med.name} is expired and cannot be ordered.")
            }
            if (med.availableStock < line.quantity) {
                throw IllegalStateException("${med.name} has only ${med.availableStock} left in stock.")
            }
            if (med.requiresPrescription) hasRx = true
            totalAmount += med.sellingPrice * line.quantity

            updateMedicine(
                med.copy(
                    availableStock = med.availableStock - line.quantity,
                    updatedAtMillis = now
                )
            )
            orderItems.add(
                CustomerOrderItemEntity(
                    orderId = 0,
                    medicineId = med.id,
                    medicineName = med.name,
                    quantity = line.quantity,
                    unitPrice = med.sellingPrice,
                    requiresPrescription = med.requiresPrescription
                )
            )
        }

        if (hasRx && prescriptionImagePath.isNullOrBlank()) {
            throw IllegalStateException("Prescription upload is mandatory for Rx medicines under Indian Pharmacy Law.")
        }

        val initialStatus = if (hasRx) {
            OrderStatus.PENDING_PHARMACIST_REVIEW.name
        } else {
            OrderStatus.PLACED.name
        }

        val orderId = insertOrder(
            CustomerOrderEntity(
                orderNumber = orderNumber,
                customerName = customerName.trim(),
                customerPhone = customerPhone.trim(),
                deliveryAddress = deliveryAddress.trim(),
                paymentMode = paymentMode,
                totalAmount = totalAmount,
                hasPrescriptionItems = hasRx,
                prescriptionImagePath = prescriptionImagePath,
                prescriptionNotes = prescriptionNotes.trim(),
                status = initialStatus,
                placedAtMillis = now,
                updatedAtMillis = now,
                isDemo = isDemo
            )
        )
        insertOrderItems(orderItems.map { it.copy(orderId = orderId) })
        return orderId
    }

    @Transaction
    suspend fun rejectOrderTransaction(
        orderId: Long,
        reviewerName: String,
        licenseNo: String,
        reason: String
    ) {
        val order = getOrderById(orderId) ?: return
        val now = System.currentTimeMillis()
        if (!order.stockRestoredOnCancel) {
            val items = getOrderItemsByOrderId(orderId)
            for (item in items) {
                val med = getMedicineById(item.medicineId)
                if (med != null) {
                    updateMedicine(
                        med.copy(
                            availableStock = med.availableStock + item.quantity,
                            updatedAtMillis = now
                        )
                    )
                }
            }
        }
        updateOrder(
            order.copy(
                status = OrderStatus.REJECTED.name,
                pharmacistReviewedBy = reviewerName,
                pharmacistLicenseNo = licenseNo,
                pharmacistReviewedAtMillis = now,
                rejectionReason = reason.ifBlank { "Rejected by Pharmacist" },
                stockRestoredOnCancel = true,
                updatedAtMillis = now
            )
        )
    }

    // Staff
    @Query("SELECT * FROM staff_accounts ORDER BY id ASC")
    fun observeStaff(): Flow<List<StaffAccountEntity>>

    @Query("SELECT * FROM staff_accounts ORDER BY id ASC")
    suspend fun getAllStaffOnce(): List<StaffAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(staff: StaffAccountEntity): Long

    @Update
    suspend fun updateStaff(staff: StaffAccountEntity)

    @Query("DELETE FROM staff_accounts WHERE id = :id")
    suspend fun deleteStaffById(id: Long)

    // Shop Settings
    @Query("SELECT * FROM shop_settings WHERE id = 1")
    fun observeShopSettings(): Flow<ShopSettingsEntity?>

    @Query("SELECT * FROM shop_settings WHERE id = 1")
    suspend fun getShopSettingsOnce(): ShopSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopSettings(settings: ShopSettingsEntity)

    // Demo Data Cleanup & Restore Helpers
    @Query("DELETE FROM medicines WHERE isDemo = 1")
    suspend fun deleteDemoMedicines()

    @Query("DELETE FROM suppliers WHERE isDemo = 1")
    suspend fun deleteDemoSuppliers()

    @Query("DELETE FROM purchases WHERE isDemo = 1")
    suspend fun deleteDemoPurchases()

    @Query("DELETE FROM bill_items WHERE billId IN (SELECT id FROM bills WHERE isDemo = 1)")
    suspend fun deleteDemoBillItems()

    @Query("DELETE FROM bills WHERE isDemo = 1")
    suspend fun deleteDemoBills()

    @Query("DELETE FROM customer_order_items WHERE orderId IN (SELECT id FROM customer_orders WHERE isDemo = 1)")
    suspend fun deleteDemoOrderItems()

    @Query("DELETE FROM customer_orders WHERE isDemo = 1")
    suspend fun deleteDemoOrders()

    @Transaction
    suspend fun clearAllDemoData() {
        deleteDemoOrderItems()
        deleteDemoOrders()
        deleteDemoBillItems()
        deleteDemoBills()
        deleteDemoPurchases()
        deleteDemoSuppliers()
        deleteDemoMedicines()
    }

    @Query("DELETE FROM bill_items")
    suspend fun clearBillItems()

    @Query("DELETE FROM bills")
    suspend fun clearBills()

    @Query("DELETE FROM customer_order_items")
    suspend fun clearOrderItems()

    @Query("DELETE FROM customer_orders")
    suspend fun clearOrders()

    @Query("DELETE FROM purchases")
    suspend fun clearPurchases()

    @Query("DELETE FROM suppliers")
    suspend fun clearSuppliers()

    @Query("DELETE FROM medicines")
    suspend fun clearMedicines()

    @Transaction
    suspend fun restoreSnapshot(
        settings: ShopSettingsEntity?,
        medicines: List<MedicineEntity>,
        suppliers: List<SupplierEntity>,
        purchases: List<PurchaseEntity>,
        bills: List<BillEntity>,
        billItems: List<BillItemEntity>,
        orders: List<CustomerOrderEntity>,
        orderItems: List<CustomerOrderItemEntity>
    ) {
        clearOrderItems()
        clearOrders()
        clearBillItems()
        clearBills()
        clearPurchases()
        clearSuppliers()
        clearMedicines()

        settings?.let { upsertShopSettings(it) }
        if (medicines.isNotEmpty()) insertMedicines(medicines)
        suppliers.forEach { insertSupplier(it) }
        purchases.forEach { insertPurchase(it) }
        bills.forEach { insertBill(it) }
        if (billItems.isNotEmpty()) insertBillItems(billItems)
        orders.forEach { insertOrder(it) }
        if (orderItems.isNotEmpty()) insertOrderItems(orderItems)
    }
}
