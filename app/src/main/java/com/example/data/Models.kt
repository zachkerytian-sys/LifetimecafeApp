package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

enum class UserRole(val key: String, val label: String) {
    CUSTOMER("customer", "Customer"),
    BRANCH_ADMIN("branch_admin", "Branch Admin"),
    MANAGEMENT("management", "Management"),
    SUPER_ADMIN("super_admin", "Owner / Super Admin");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key == raw } ?: CUSTOMER
    }
}

enum class BookingStatus(val value: String) {
    PENDING_PAYMENT("Pending Payment"),
    PAYMENT_VERIFICATION("Payment Verification"),
    CONFIRMED("Confirmed"),
    CANCELLED("Cancelled"),
    COMPLETED("Completed");

    companion object {
        fun fromValue(raw: String?): BookingStatus =
            entries.firstOrNull { it.value == raw } ?: PENDING_PAYMENT
    }
}

enum class PaymentStatus(val value: String, val label: String) {
    UNPAID("unpaid", "Unpaid"),
    PENDING_VERIFICATION("pending_verification", "Pending Verification"),
    VERIFIED("verified", "Verified"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun fromValue(raw: String?): PaymentStatus =
            entries.firstOrNull { it.value == raw } ?: UNPAID
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.CUSTOMER.key,
    val branchId: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.fromKey(role)
}

@Keep
@IgnoreExtraProperties
data class Branch(
    val branchId: String = "",
    val branchName: String = "",
    val address: String = "",
    val contactNumber: String = "",
    val imageKey: String = "branch_venue",
    val operatingHours: String = "8:00 AM - 10:00 PM",
    @get:PropertyName("isActive")
    @PropertyName("isActive")
    val isActive: Boolean = true,
    val blockedDates: List<String> = emptyList(),
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AddOnItem(
    val name: String = "",
    val price: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class EventPackage(
    val packageId: String = "",
    val branchId: String = "",
    val packageName: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val guestCapacity: Int = 20,
    val flexibleGuests: Boolean = true,
    val extraGuestPrice: Double = 250.0,
    val inclusions: List<String> = emptyList(),
    val venueInclusions: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val addOns: List<AddOnItem> = emptyList(),
    val termsAndConditions: String = "",
    val imageKey: String = "event_package",
    @get:PropertyName("isAvailable")
    @PropertyName("isAvailable")
    val isAvailable: Boolean = true,
    val exclusiveSchedule: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduleLock(
    @DocumentId val id: String = "",
    val branchId: String = "",
    val eventDate: String = "",
    val eventTime: String = "",
    val bookingId: String = "",
    val customerId: String = "",
    val status: String = "active",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val bookingReference: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val contactNumber: String = "",
    val email: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val packageId: String = "",
    val packageName: String = "",
    val eventType: String = "Birthday",
    val eventDate: String = "",
    val eventTime: String = "",
    val eventEpochMillis: Long = 0L,
    val guestCount: Int = 10,
    val selectedAddOns: List<String> = emptyList(),
    val totalAmount: Double = 0.0,
    val requiredDownpayment: Double = 500.0,
    val downpaymentPaid: Double = 0.0,
    val remainingBalance: Double = 0.0,
    val paymentStatus: String = PaymentStatus.UNPAID.value,
    val bookingStatus: String = BookingStatus.PENDING_PAYMENT.value,
    val specialRequests: String = "",
    val modificationDeadlineMillis: Long = 0L,
    val lockId: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun canCustomerEdit(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val status = BookingStatus.fromValue(bookingStatus)
        val allowedStatus = status == BookingStatus.PENDING_PAYMENT ||
            status == BookingStatus.PAYMENT_VERIFICATION ||
            status == BookingStatus.CONFIRMED
        return allowedStatus && modificationDeadlineMillis > 0L && nowMillis <= modificationDeadlineMillis
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val bookingReference: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val amount: Double = 500.0,
    val paymentMethod: String = "GCash",
    val receiptImageData: String = "",
    val transactionReference: String = "",
    val paymentStatus: String = PaymentStatus.PENDING_VERIFICATION.value,
    val rejectionReason: String = "",
    val verifiedBy: String = "",
    val verifiedAt: Timestamp? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookingModification(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val bookingReference: String = "",
    val branchId: String = "",
    val customerId: String = "",
    val previousDetails: String = "",
    val newDetails: String = "",
    val modifiedBy: String = "",
    val modifiedByName: String = "",
    val priceDifference: Double = 0.0,
    val modifiedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val audience: String = "customer",
    val title: String = "",
    val message: String = "",
    @get:PropertyName("isRead")
    @PropertyName("isRead")
    val isRead: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val branchId: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
