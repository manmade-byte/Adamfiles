package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryItem(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val customImageUri: String? = null,
    val isCustom: Boolean = false,
    val displayOrder: Int = 0
)
