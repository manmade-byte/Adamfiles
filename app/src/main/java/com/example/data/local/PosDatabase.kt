package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BookingOrder
import com.example.data.model.CategoryItem
import com.example.data.model.Customer
import com.example.data.model.InventoryItem
import com.example.data.model.ServiceItem
import com.example.data.model.StoreLocation
import com.example.data.model.User

import com.example.data.local.dao.CustomerDao
import com.example.data.local.dao.InventoryDao
import com.example.data.local.dao.RentalContractDao

@Database(
    entities = [InventoryItem::class, Customer::class, BookingOrder::class, CategoryItem::class, ServiceItem::class, User::class, StoreLocation::class],
    version = 14,
    exportSchema = false
)
abstract class PosDatabase : RoomDatabase() {
    abstract fun posDao(): PosDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun rentalContractDao(): RentalContractDao
    abstract fun customerDao(): CustomerDao

    companion object {
        @Volatile
        private var INSTANCE: PosDatabase? = null

        fun getDatabase(context: Context): PosDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PosDatabase::class.java,
                    "elbe_pos_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
