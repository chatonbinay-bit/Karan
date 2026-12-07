package com.example.data.model

import java.util.concurrent.TimeUnit

enum class MedicineCategory(val displayEn: String, val displayHi: String) {
    TABLETS("Tablets", "टैबलेट"),
    SYRUPS("Syrups", "सिरप"),
    CAPSULES("Capsules", "कैप्सूल"),
    INJECTIONS("Injections", "इंजेक्शन"),
    OINTMENTS("Ointments", "मरहम"),
    VITAMINS("Vitamins", "विटामिन"),
    BABY_CARE("Baby Care", "शिशु देखभाल"),
    FIRST_AID("First Aid", "प्राथमिक उपचार"),
    AYURVEDIC("Ayurvedic", "आयुर्वेदिक"),
    PERSONAL_CARE("Personal Care", "व्यक्तिगत देखभाल");

    companion object {
        fun fromString(raw: String): MedicineCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.displayEn.equals(raw, ignoreCase = true) }
                ?: TABLETS
    }
}

enum class StaffRole(
    val titleEn: String,
    val titleHi: String,
    val canManageStaff: Boolean,
    val canDeleteMedicines: Boolean,
    val canApproveRx: Boolean,
    val canEditSettings: Boolean,
    val canViewProfitReports: Boolean,
    val maxDiscountPercent: Double
) {
    ADMIN(
        titleEn = "Admin (Owner)",
        titleHi = "प्रमुख एडमिन",
        canManageStaff = true,
        canDeleteMedicines = true,
        canApproveRx = true,
        canEditSettings = true,
        canViewProfitReports = true,
        maxDiscountPercent = 25.0
    ),
    PHARMACIST(
        titleEn = "Registered Pharmacist",
        titleHi = "पंजीकृत फार्मासिस्ट",
        canManageStaff = false,
        canDeleteMedicines = true,
        canApproveRx = true,
        canEditSettings = false,
        canViewProfitReports = true,
        maxDiscountPercent = 15.0
    ),
    STAFF(
        titleEn = "Counter Staff",
        titleHi = "काउंटर स्टाफ",
        canManageStaff = false,
        canDeleteMedicines = false,
        canApproveRx = false,
        canEditSettings = false,
        canViewProfitReports = false,
        maxDiscountPercent = 10.0
    );

    companion object {
        fun fromString(raw: String): StaffRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STAFF
    }
}

enum class OrderStatus(val labelEn: String, val labelHi: String) {
    PENDING_PHARMACIST_REVIEW("Pending Pharmacist Review", "फार्मासिस्ट जांच बाकी"),
    PHARMACIST_APPROVED("Pharmacist Approved", "फार्मासिस्ट द्वारा स्वीकृत"),
    PLACED("Order Placed", "ऑर्डर दर्ज"),
    PACKED("Packed & Ready", "पैक और तैयार"),
    OUT_FOR_DELIVERY("Out for Delivery", "डिलीवरी के लिए निकला"),
    DELIVERED("Delivered", "डिलीवर हो गया"),
    REJECTED("Rejected / Cancelled", "अस्वीकृत / रद्द");

    companion object {
        fun fromString(raw: String): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLACED
    }
}

enum class ExpiryStatus {
    EXPIRED,
    EXPIRING_SOON,
    VALID
}

enum class StockStatus {
    OUT_OF_STOCK,
    LOW_STOCK,
    IN_STOCK
}

fun MedicineEntity.expiryStatus(nowMillis: Long = System.currentTimeMillis(), alertDays: Int = 60): ExpiryStatus {
    if (expiryDateMillis <= nowMillis) return ExpiryStatus.EXPIRED
    val thresholdMillis = nowMillis + TimeUnit.DAYS.toMillis(alertDays.toLong())
    return if (expiryDateMillis <= thresholdMillis) ExpiryStatus.EXPIRING_SOON else ExpiryStatus.VALID
}

fun MedicineEntity.stockStatus(): StockStatus {
    return when {
        availableStock <= 0 -> StockStatus.OUT_OF_STOCK
        availableStock <= lowStockThreshold -> StockStatus.LOW_STOCK
        else -> StockStatus.IN_STOCK
    }
}

fun MedicineEntity.isSellable(nowMillis: Long = System.currentTimeMillis()): Boolean {
    return availableStock > 0 && expiryStatus(nowMillis) != ExpiryStatus.EXPIRED
}
