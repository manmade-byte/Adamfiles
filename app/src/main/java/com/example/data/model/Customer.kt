package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val email: String,
    val address: String = "",
    val eventType: String = "",
    val chestSize: String = "40R",
    val waistSize: String = "34R",
    val sleeveLength: String = "33",
    val insideLeg: String = "32R",
    val collarSize: String = "15.5",
    val shoeSize: String = "10",
    val fittingNotes: String = "",
    val personalPreferences: String = "",
    val rentalHistoryNotes: String = "",
    val status: String = "Active",
    val hasUnreturnedSuit: Boolean = false,
    val orderType: String = "",
    val loyaltyPoints: Int = 0,
    val loyaltyTier: String = "Standard Tier",
    val lastLoyaltySync: String = "",
    val lastPurchaseTimestamp: Long = 0L,
    val lastPurchaseDate: String = "",
    val winBackSent: Boolean = false,
    val lastEmailSentTimestamp: Long = 0L
)
