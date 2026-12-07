package com.example

import com.example.data.model.ExpiryStatus
import com.example.data.model.MedicineCategory
import com.example.data.model.MedicineEntity
import com.example.data.model.SecurityUtils
import com.example.data.model.StaffRole
import com.example.data.model.StockStatus
import com.example.data.model.expiryStatus
import com.example.data.model.isSellable
import com.example.data.model.stockStatus
import com.example.utils.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class ExampleUnitTest {

    @Test
    fun expired_medicine_is_marked_expired_and_not_sellable() {
        val now = 1_750_000_000_000L
        val med = MedicineEntity(
            name = "Azithral 500",
            companyName = "Alembic",
            category = MedicineCategory.TABLETS.name,
            batchNumber = "AZ-1",
            expiryDateMillis = now - TimeUnit.DAYS.toMillis(2),
            purchasePrice = 90.0,
            sellingPrice = 115.0,
            mrp = 130.0,
            totalQuantity = 20,
            availableStock = 20
        )
        assertEquals(ExpiryStatus.EXPIRED, med.expiryStatus(now))
        assertFalse(med.isSellable(now))
    }

    @Test
    fun out_of_stock_medicine_is_not_sellable() {
        val now = 1_750_000_000_000L
        val med = MedicineEntity(
            name = "Becosules",
            companyName = "Pfizer",
            category = MedicineCategory.VITAMINS.name,
            batchNumber = "BC-1",
            expiryDateMillis = now + TimeUnit.DAYS.toMillis(200),
            purchasePrice = 40.0,
            sellingPrice = 50.0,
            mrp = 55.0,
            totalQuantity = 40,
            availableStock = 0
        )
        assertEquals(StockStatus.OUT_OF_STOCK, med.stockStatus())
        assertFalse(med.isSellable(now))
    }

    @Test
    fun low_stock_and_expiring_soon_flags_work_accurately() {
        val now = 1_750_000_000_000L
        val med = MedicineEntity(
            name = "Benadryl",
            companyName = "Kenvue",
            category = MedicineCategory.SYRUPS.name,
            batchNumber = "BN-1",
            expiryDateMillis = now + TimeUnit.DAYS.toMillis(20),
            purchasePrice = 95.0,
            sellingPrice = 125.0,
            mrp = 140.0,
            totalQuantity = 30,
            availableStock = 8,
            lowStockThreshold = 10
        )
        assertEquals(ExpiryStatus.EXPIRING_SOON, med.expiryStatus(now, alertDays = 60))
        assertEquals(StockStatus.LOW_STOCK, med.stockStatus())
        assertTrue(med.isSellable(now))
    }

    @Test
    fun role_permissions_restrict_rx_approval_and_staff_management() {
        assertTrue(StaffRole.ADMIN.canManageStaff)
        assertTrue(StaffRole.ADMIN.canApproveRx)
        assertFalse(StaffRole.PHARMACIST.canManageStaff)
        assertTrue(StaffRole.PHARMACIST.canApproveRx)
        assertFalse(StaffRole.STAFF.canApproveRx)
        assertFalse(StaffRole.STAFF.canDeleteMedicines)
    }

    @Test
    fun pin_format_and_expiry_parser_validate_inputs() {
        assertTrue(SecurityUtils.isValidPinFormat("4829"))
        assertFalse(SecurityUtils.isValidPinFormat("12"))
        assertFalse(SecurityUtils.isValidPinFormat("12a4"))
        assertNotNull(Formatters.parseExpiryInput("12/2027"))
    }
}
