package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String,
    val username: String,
    val pin: String,
    val fullName: String,
    val role: String, // "Admin", "Cashier", "Staff"
    val storeLocation: String,
    val isActive: Boolean = true,
    val createdAtTimestamp: Long = System.currentTimeMillis()
)
