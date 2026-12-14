package com.example.data.model

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Typealias linking BookingOrder to RentalContract for the menswear hire domain model.
 */
typealias RentalContract = BookingOrder

/**
 * Common Rental Contract Status lifecycle constants.
 */
object RentalContractStatus {
    const val ACTIVE_HIRED = "Active Hired"
    const val PENDING_PICKUP = "Pending Pickup"
    const val RETURNED = "Returned"
    const val OVERDUE = "Overdue"
    const val CANCELLED = "Cancelled"
    const val DEPOSIT_PAID = "Deposit Paid"
}

/**
 * Room 1-to-many relation model linking a customer profile with all their rental contracts.
 */
data class CustomerWithRentalContracts(
    @Embedded val customer: Customer,
    @Relation(
        parentColumn = "id",
        entityColumn = "customerId"
    )
    val contracts: List<BookingOrder>
)

/**
 * Room relation model linking a rental contract back to its customer profile.
 */
data class RentalContractWithCustomer(
    @Embedded val contract: BookingOrder,
    @Relation(
        parentColumn = "customerId",
        entityColumn = "id"
    )
    val customer: Customer?
)
