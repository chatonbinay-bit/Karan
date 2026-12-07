package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val genericName: String = "",
    val companyName: String,
    val category: String,
    val batchNumber: String,
    val expiryDateMillis: Long,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val mrp: Double,
    val totalQuantity: Int,
    val availableStock: Int,
    val lowStockThreshold: Int = 10,
    val barcode: String = "",
    val requiresPrescription: Boolean = false,
    val isDemo: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val contactPhone: String,
    val email: String = "",
    val address: String = "",
    val gstin: String = "",
    val isDemo: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "purchases")
data class PurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val supplierId: Long,
    val supplierName: String,
    val medicineId: Long,
    val medicineName: String,
    val batchNumber: String,
    val quantity: Int,
    val purchasePricePerUnit: Double,
    val totalCost: Double,
    val invoiceNumber: String = "",
    val purchasedAtMillis: Long = System.currentTimeMillis(),
    val isDemo: Boolean = false
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billNumber: String,
    val customerName: String,
    val customerPhone: String = "",
    val subtotal: Double,
    val discountPercent: Double,
    val discountAmount: Double,
    val netTotal: Double,
    val estimatedProfit: Double,
    val paymentMode: String = "Cash",
    val staffName: String,
    val billedAtMillis: Long = System.currentTimeMillis(),
    val isDemo: Boolean = false
)

@Entity(tableName = "bill_items")
data class BillItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val medicineId: Long,
    val medicineName: String,
    val batchNumber: String,
    val quantity: Int,
    val unitPrice: Double,
    val purchasePrice: Double,
    val lineTotal: Double
)

@Entity(tableName = "customer_orders")
data class CustomerOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String,
    val paymentMode: String = "Cash on Delivery",
    val totalAmount: Double,
    val hasPrescriptionItems: Boolean = false,
    val prescriptionImagePath: String? = null,
    val prescriptionNotes: String = "",
    val status: String,
    val pharmacistReviewedBy: String? = null,
    val pharmacistLicenseNo: String? = null,
    val pharmacistReviewedAtMillis: Long? = null,
    val rejectionReason: String? = null,
    val stockRestoredOnCancel: Boolean = false,
    val placedAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isDemo: Boolean = false
)

@Entity(tableName = "customer_order_items")
data class CustomerOrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val medicineId: Long,
    val medicineName: String,
    val quantity: Int,
    val unitPrice: Double,
    val requiresPrescription: Boolean
)

@Entity(tableName = "staff_accounts")
data class StaffAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String,
    val role: String,
    val licenseNumber: String = "",
    val pinSalt: String,
    val pinHash: String,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val shopName: String = "Bimal Medical Hall",
    val address: String = "Dewapur, Barauli, Gopalganj, Bihar, India",
    val phone: String = "+91 98765 43210",
    val whatsappPhone: String = "+91 98765 43210",
    val drugLicenseNo: String = "BR-GOP-20B/21B-00142",
    val gstin: String = "10AABCB1234F1Z5",
    val maxStaffDiscountPercent: Double = 10.0,
    val lowStockDefaultThreshold: Int = 10,
    val expiryAlertDays: Int = 60
)
