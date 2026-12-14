package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "service_items")
data class ServiceItem(
    @PrimaryKey val id: String,
    val name: String,
    val category: String, // "ALTERATION" or "DRY_CLEANING"
    val subcategory: String = "General Services",
    val price: Double,
    val turnAroundDays: Int = 2,
    val description: String = "",
    val isExpressAvailable: Boolean = true
)
