package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inventory_items")
data class InventoryItem(
    @PrimaryKey val id: String,
    val name: String,
    val category: String, // "Suits", "Tuxedos", "Shoes", "Accessories", "Rental Suits", "Morning Suits", etc.
    val subcategory: String, // "Two Piece Suits", "Three Piece Suits", "Overcoats", "Double Breasted Suits", "Check Suits", "Plain Suits", "Tweed Suits", "Masonic Suits", "Velvet Tuxedos", "Dinner Suits", "White Tuxedos", "Black Tie", "Trainers", "Boots", "Casual Shoes", "Lacuzzo Shoes", "Oxford Shoes", "Derby Shoes", "Loafers", "Bow Ties", "Wallets", "Harris Tweed Bags", "Bags", "Premium Leather Bags", "Belts", "Caps", "Gloves", "Armbands", "Ties & Pocket Squares", "Braces", "Top Hats", "Cufflinks"
    val hirePrice: Double,
    val retailPrice: Double = hirePrice * 2.5,
    val stockLevel: Int = 12,
    val imageResName: String, // e.g. "img_suit_ink_blue_1785379104461"
    val customImageUri: String? = null,
    val availableSizes: String, // "40R, 42R, 44R"
    val sku: String,
    val status: String = "AVAILABLE", // AVAILABLE, RENTED, CLEANING, ALTERATION
    val isFeaturedPackage: Boolean = false,
    val isAccessory: Boolean = false,
    val isBestSeller: Boolean = false,
    val isMostHired: Boolean = false,
    val tags: String = "",
    val color: String = "",
    val description: String = "",
    val originalPrice: Double = 0.0,
    val isOnSale: Boolean = false
)

fun InventoryItem.getEffectiveColor(): String {
    if (color.isNotBlank()) return color
    val lower = (name + " " + tags).lowercase()
    return when {
        lower.contains("anthracite") -> "Anthracite"
        lower.contains("royal blue") -> "Royal Blue"
        lower.contains("ink blue") -> "Ink Blue"
        lower.contains("airforce") -> "Airforce Blue"
        lower.contains("navy") -> "Navy"
        lower.contains("black") -> "Black"
        lower.contains("beige") -> "Beige"
        lower.contains("charcoal") -> "Charcoal"
        lower.contains("grey") || lower.contains("gray") -> "Grey"
        lower.contains("green") -> "Green"
        lower.contains("white") -> "White"
        lower.contains("teal") -> "Teal"
        lower.contains("tan") -> "Tan"
        lower.contains("burgundy") || lower.contains("wine") -> "Burgundy"
        lower.contains("blue") -> "Blue"
        else -> "Classic"
    }
}
