package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.util.DateUtils

data class CartItem(
    val itemId: String,
    val name: String,
    val hirePrice: Double,
    val selectedSize: String,
    val imageResName: String,
    val itemType: String = "Hire", // "Retail" or "Hire"
    val customImageUri: String? = null
)

data class PaymentSplitItem(
    val method: String,
    val amount: Double
)

@Entity(tableName = "booking_orders")
data class BookingOrder(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String,
    val customerAddress: String = "14 Mayfair High St, London",
    val eventName: String,
    val dateRange: String,
    val location: String,
    val bookingFee: Double = 20.0,
    val securityDeposit: Double = 100.0,
    val fittingStatus: String = "Appt. Scheduled (Nov 10)",
    val hireStatus: String = "Active Hired", // Active Hired, Returned, Overdue, Upcoming Pickup
    val totalCost: Double,
    val amountPaid: Double = totalCost,
    val paymentBreakdownJson: String = "[]", // e.g. [{"method":"Card","amount":100.0},{"method":"Cash","amount":85.0}]
    val itemsJson: String, // Serialized list of CartItems
    val pickupDate: String = DateUtils.getTodayDateString(),
    val returnDate: String = DateUtils.getDefaultReturnDateString(),
    val isReturned: Boolean = false,
    val cashierName: String = "EMMA B. (Senior Stylist)",
    val storeLocation: String = "ELBE Weybridge",
    val vatRate: Double = 20.0,
    val vatAmount: Double = 0.0,
    val subtotalNet: Double = 0.0,
    val createdAtTimestamp: Long = System.currentTimeMillis(),
    val orderType: String = "Hire", // "Hire" or "Purchased"
    val isPickedUp: Boolean = false,
    val pickupStatus: String = "Pending Pickup" // "Pending Pickup" or "Picked Up"
)
