package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "store_locations")
data class StoreLocation(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val phone: String = "",
    val isActive: Boolean = true
)
