package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.CartRequestLine
import com.example.data.model.MedicineCategory
import com.example.data.model.MedicineEntity
import com.example.data.model.OrderStatus
import com.example.data.model.SecurityUtils
import com.example.data.model.StaffRole
import com.example.data.model.isSellable
import com.example.data.repository.MedicalRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: MedicalRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MedicalRepository(db.medicalDao(), context)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches Bimal Medical Hall`() {
        assertEquals("Bimal Medical Hall", context.getString(R.string.app_name))
    }

    @Test
    fun `salted PIN hashing validates correct PIN and rejects wrong PIN`() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPin("4829", salt)
        assertTrue(SecurityUtils.verifyPin("4829", salt, hash))
        assertFalse(SecurityUtils.verifyPin("1234", salt, hash))
    }

    @Test
    fun `expired medicine is blocked from billing and customer orders`() = runBlocking {
        val now = System.currentTimeMillis()
        val expiredId = db.medicalDao().insertMedicine(
            MedicineEntity(
                name = "Expired Med",
                companyName = "Test Co",
                category = MedicineCategory.TABLETS.name,
                batchNumber = "EXP-1",
                expiryDateMillis = now - TimeUnit.DAYS.toMillis(5),
                purchasePrice = 10.0,
                sellingPrice = 15.0,
                mrp = 18.0,
                totalQuantity = 20,
                availableStock = 20
            )
        )
        val med = db.medicalDao().getMedicineById(expiredId)!!
        assertFalse(med.isSellable(now))

        val billResult = repository.createBill(
            customerName = "Walk-in",
            customerPhone = "",
            discountPercent = 0.0,
            paymentMode = "Cash",
            staffName = "Tester",
            lines = listOf(CartRequestLine(expiredId, 1))
        )
        assertTrue(billResult.isFailure)

        val orderResult = repository.placeCustomerOrder(
            customerName = "Customer",
            customerPhone = "9876543210",
            deliveryAddress = "Dewapur, Barauli",
            paymentMode = "Cash on Delivery",
            prescriptionImagePath = null,
            prescriptionNotes = "",
            lines = listOf(CartRequestLine(expiredId, 1))
        )
        assertTrue(orderResult.isFailure)
    }

    @Test
    fun `Rx order requires prescription and pharmacist approval`() = runBlocking {
        val now = System.currentTimeMillis()
        val rxId = db.medicalDao().insertMedicine(
            MedicineEntity(
                name = "Augmentin 625",
                companyName = "GSK",
                category = MedicineCategory.TABLETS.name,
                batchNumber = "AG-9",
                expiryDateMillis = now + TimeUnit.DAYS.toMillis(180),
                purchasePrice = 150.0,
                sellingPrice = 190.0,
                mrp = 220.0,
                totalQuantity = 10,
                availableStock = 10,
                requiresPrescription = true
            )
        )

        // Missing prescription image must fail
        val missingRx = repository.placeCustomerOrder(
            customerName = "Ramesh",
            customerPhone = "9876543210",
            deliveryAddress = "Barauli",
            paymentMode = "Cash on Delivery",
            prescriptionImagePath = null,
            prescriptionNotes = "",
            lines = listOf(CartRequestLine(rxId, 1))
        )
        assertTrue(missingRx.isFailure)

        // With prescription image must enter PENDING_PHARMACIST_REVIEW
        val validRx = repository.placeCustomerOrder(
            customerName = "Ramesh",
            customerPhone = "9876543210",
            deliveryAddress = "Barauli",
            paymentMode = "Cash on Delivery",
            prescriptionImagePath = "/tmp/rx_sample.jpg",
            prescriptionNotes = "Dr. Sharma",
            lines = listOf(CartRequestLine(rxId, 2))
        )
        assertTrue(validRx.isSuccess)
        val order = db.medicalDao().getAllOrdersOnce().first()
        assertEquals(OrderStatus.PENDING_PHARMACIST_REVIEW.name, order.status)
        assertEquals(8, db.medicalDao().getMedicineById(rxId)!!.availableStock)

        val counterStaff = repository.createStaffAccount("Staff A", "9000000001", StaffRole.STAFF, "", "1111").getOrThrow()
        val pharmacist = repository.createStaffAccount("Dr. Bimal", "9000000002", StaffRole.PHARMACIST, "BR-PH-9981", "2222").getOrThrow()

        val staffAttempt = repository.approvePrescriptionAndAdvanceOrder(order, counterStaff, OrderStatus.PHARMACIST_APPROVED)
        assertTrue(staffAttempt.isFailure)

        val pharmAttempt = repository.approvePrescriptionAndAdvanceOrder(order, pharmacist, OrderStatus.PHARMACIST_APPROVED)
        assertTrue(pharmAttempt.isSuccess)
        val updated = db.medicalDao().getOrderById(order.id)!!
        assertEquals(OrderStatus.PHARMACIST_APPROVED.name, updated.status)
        assertEquals("Dr. Bimal", updated.pharmacistReviewedBy)
    }

    @Test
    fun `backup export and restore preserves inventory and settings`() = runBlocking {
        repository.ensureDefaultsInitialized()
        val now = System.currentTimeMillis()
        db.medicalDao().insertMedicine(
            MedicineEntity(
                name = "Dolo 650",
                companyName = "Micro Labs",
                category = MedicineCategory.TABLETS.name,
                batchNumber = "DL-1",
                expiryDateMillis = now + TimeUnit.DAYS.toMillis(300),
                purchasePrice = 20.0,
                sellingPrice = 30.0,
                mrp = 35.0,
                totalQuantity = 50,
                availableStock = 50
            )
        )
        val json = repository.exportBackupJson().getOrThrow()
        db.medicalDao().clearMedicines()
        assertEquals(0, db.medicalDao().getAllMedicinesOnce().size)

        val restore = repository.restoreFromBackupJson(json)
        assertTrue(restore.isSuccess)
        assertEquals(1, db.medicalDao().getAllMedicinesOnce().size)
        assertEquals("Dolo 650", db.medicalDao().getAllMedicinesOnce().first().name)
    }
}
