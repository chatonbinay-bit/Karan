package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BillEntity
import com.example.data.model.BillItemEntity
import com.example.data.model.CustomerOrderEntity
import com.example.data.model.CustomerOrderItemEntity
import com.example.data.model.MedicineEntity
import com.example.data.model.PurchaseEntity
import com.example.data.model.ShopSettingsEntity
import com.example.data.model.StaffAccountEntity
import com.example.data.model.SupplierEntity

@Database(
    entities = [
        MedicineEntity::class,
        SupplierEntity::class,
        PurchaseEntity::class,
        BillEntity::class,
        BillItemEntity::class,
        CustomerOrderEntity::class,
        CustomerOrderItemEntity::class,
        StaffAccountEntity::class,
        ShopSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun medicalDao(): MedicalDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bimal_medical_hall.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
