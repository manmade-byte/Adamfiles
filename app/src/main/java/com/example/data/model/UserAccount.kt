package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserAccount(
    @PrimaryKey val id: String,
    val username: String,
    val fullName: String,
    val role: String, // "Admin", "Cashier", "Staff"
    val storeLocation: String, // e.g. "Mayfair Square Store", "Savile Row Flagship", "Kingston Store"
    val pinCode: String = "1234",
    val isActive: Boolean = true,
    val createdAtTimestamp: Long = System.currentTimeMillis()
)
