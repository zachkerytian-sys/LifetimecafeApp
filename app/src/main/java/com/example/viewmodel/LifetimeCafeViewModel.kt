package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.AuditLog
import com.example.data.Booking
import com.example.data.BookingModification
import com.example.data.BookingStatus
import com.example.data.Branch
import com.example.data.CafeConstants
import com.example.data.CafeRepository
import com.example.data.EventPackage
import com.example.data.PaymentRecord
import com.example.data.ScheduleLock
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.toFriendlyMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppPortal(val label: String) {
    CUSTOMER("Customer"),
    BRANCH_ADMIN("Branch Admin"),
    MANAGEMENT("Management")
}

@OptIn(ExperimentalCoroutinesApi::class)
class LifetimeCafeViewModel(
    private val repository: CafeRepository,
    val currentUserId: String
) : ViewModel() {

    private val _activePortal = MutableStateFlow(AppPortal.CUSTOMER)
    val activePortal: StateFlow<AppPortal> = _activePortal.asStateFlow()

    private val _selectedBranchId = MutableStateFlow(CafeConstants.CANONICAL_BRANCHES.first().branchId)
    val selectedBranchId: StateFlow<String> = _selectedBranchId.asStateFlow()

    private val _adminSelectedBranchId = MutableStateFlow(CafeConstants.CANONICAL_BRANCHES.first().branchId)
    val adminSelectedBranchId: StateFlow<String> = _adminSelectedBranchId.asStateFlow()

    private val _selectedPackageId = MutableStateFlow<String?>(null)
    val selectedPackageId: StateFlow<String?> = _selectedPackageId.asStateFlow()

    private val _selectedBookingId = MutableStateFlow<String?>(null)
    val selectedBookingId: StateFlow<String?> = _selectedBookingId.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfileAndCatalog().onFailure { err ->
                Log.w(TAG, "Profile bootstrap warning: ${err.message}")
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading, label: String): StateFlow<UiState<T>> {
        return this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.toFriendlyMessage("Unable to load $label")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = initial
            )
    }

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow(label = "user profile")

    val branches: StateFlow<UiState<List<Branch>>> =
        repository.observeBranches()
            .toUiStateFlow(label = "branches")

    val selectedBranchPackages: StateFlow<UiState<List<EventPackage>>> =
        _selectedBranchId.flatMapLatest { branchId ->
            repository.observePackagesForBranch(branchId)
        }.toUiStateFlow(label = "branch packages")

    val selectedBranchLocks: StateFlow<UiState<List<ScheduleLock>>> =
        _selectedBranchId.flatMapLatest { branchId ->
            repository.observeScheduleLocksForBranch(branchId)
        }.toUiStateFlow(label = "branch schedule")

    val customerBookings: StateFlow<UiState<List<Booking>>> =
        repository.observeCustomerBookings(currentUserId)
            .toUiStateFlow(label = "your bookings")

    val customerPayments: StateFlow<UiState<List<PaymentRecord>>> =
        repository.observeCustomerPayments(currentUserId)
            .toUiStateFlow(label = "your payments")

    val customerNotifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeCustomerNotifications(currentUserId)
            .toUiStateFlow(label = "notifications")

    // Role-gated Branch Admin streams
    private val effectiveAdminBranchId: Flow<String?> = combine(userProfile, _adminSelectedBranchId) { profState, picked ->
        val profile = (profState as? UiState.Success)?.data ?: return@combine null
        when (profile.roleEnum()) {
            UserRole.BRANCH_ADMIN -> profile.branchId.takeIf { it.isNotBlank() }
            UserRole.MANAGEMENT, UserRole.SUPER_ADMIN -> picked
            UserRole.CUSTOMER -> null
        }
    }

    val adminBranchPackages: StateFlow<UiState<List<EventPackage>>> =
        effectiveAdminBranchId.flatMapLatest { branchId ->
            if (branchId == null) flowOf(emptyList())
            else repository.observePackagesForBranch(branchId)
        }.toUiStateFlow(label = "admin packages")

    val adminBranchBookings: StateFlow<UiState<List<Booking>>> =
        effectiveAdminBranchId.flatMapLatest { branchId ->
            if (branchId == null) flowOf(emptyList())
            else repository.observeBranchBookings(branchId)
        }.toUiStateFlow(label = "branch bookings")

    val adminBranchPayments: StateFlow<UiState<List<PaymentRecord>>> =
        effectiveAdminBranchId.flatMapLatest { branchId ->
            if (branchId == null) flowOf(emptyList())
            else repository.observeBranchPayments(branchId)
        }.toUiStateFlow(label = "branch payments")

    val adminBranchLocks: StateFlow<UiState<List<ScheduleLock>>> =
        effectiveAdminBranchId.flatMapLatest { branchId ->
            if (branchId == null) flowOf(emptyList())
            else repository.observeScheduleLocksForBranch(branchId)
        }.toUiStateFlow(label = "branch calendar locks")

    val adminBranchNotifications: StateFlow<UiState<List<AppNotification>>> =
        effectiveAdminBranchId.flatMapLatest { branchId ->
            if (branchId == null) flowOf(emptyList())
            else repository.observeBranchNotifications(branchId)
        }.toUiStateFlow(label = "branch notifications")

    val adminBranchAuditLogs: StateFlow<UiState<List<AuditLog>>> =
        effectiveAdminBranchId.flatMapLatest { branchId ->
            if (branchId == null) flowOf(emptyList())
            else repository.observeBranchAuditLogs(branchId)
        }.toUiStateFlow(label = "branch audit logs")

    // Role-gated Management / Owner streams
    private val isManagementFlow: Flow<Boolean> = userProfile.map { state ->
        val role = (state as? UiState.Success)?.data?.roleEnum()
        role == UserRole.MANAGEMENT || role == UserRole.SUPER_ADMIN
    }

    val allBookingsManagement: StateFlow<UiState<List<Booking>>> =
        isManagementFlow.flatMapLatest { isMgmt ->
            if (!isMgmt) flowOf(emptyList())
            else repository.observeAllBookings()
        }.toUiStateFlow(label = "all bookings")

    val allPaymentsManagement: StateFlow<UiState<List<PaymentRecord>>> =
        isManagementFlow.flatMapLatest { isMgmt ->
            if (!isMgmt) flowOf(emptyList())
            else repository.observeAllPayments()
        }.toUiStateFlow(label = "all payments")

    val allPackagesManagement: StateFlow<UiState<List<EventPackage>>> =
        isManagementFlow.flatMapLatest { isMgmt ->
            if (!isMgmt) flowOf(emptyList())
            else repository.observeAllPackages()
        }.toUiStateFlow(label = "all packages")

    val allUsersManagement: StateFlow<UiState<List<UserProfile>>> =
        isManagementFlow.flatMapLatest { isMgmt ->
            if (!isMgmt) flowOf(emptyList())
            else repository.observeAllUsers()
        }.toUiStateFlow(label = "users")

    val allAuditLogsManagement: StateFlow<UiState<List<AuditLog>>> =
        isManagementFlow.flatMapLatest { isMgmt ->
            if (!isMgmt) flowOf(emptyList())
            else repository.observeAllAuditLogs()
        }.toUiStateFlow(label = "audit logs")

    val selectedBookingModifications: StateFlow<UiState<List<BookingModification>>> =
        combine(_selectedBookingId, userProfile, _activePortal) { bookingId, profState, portal ->
            Triple(bookingId, (profState as? UiState.Success)?.data, portal)
        }.flatMapLatest { (bookingId, profile, portal) ->
            if (bookingId.isNullOrBlank() || profile == null) {
                flowOf(emptyList())
            } else {
                val scopeRole = when {
                    portal == AppPortal.MANAGEMENT && (profile.roleEnum() == UserRole.MANAGEMENT || profile.roleEnum() == UserRole.SUPER_ADMIN) ->
                        UserRole.MANAGEMENT
                    portal == AppPortal.BRANCH_ADMIN && profile.roleEnum() != UserRole.CUSTOMER ->
                        if (profile.roleEnum() == UserRole.BRANCH_ADMIN) UserRole.BRANCH_ADMIN else UserRole.MANAGEMENT
                    else -> UserRole.CUSTOMER
                }
                repository.observeBookingModifications(
                    bookingId = bookingId,
                    roleScope = scopeRole,
                    uid = currentUserId,
                    branchId = profile.branchId
                )
            }
        }.toUiStateFlow(label = "modification history")

    // --- UI SELECTION ACTIONS ---
    fun selectPortal(portal: AppPortal) {
        val profile = (userProfile.value as? UiState.Success)?.data
        val role = profile?.roleEnum() ?: UserRole.CUSTOMER
        if (portal == AppPortal.BRANCH_ADMIN && role == UserRole.CUSTOMER) return
        if (portal == AppPortal.MANAGEMENT && role != UserRole.MANAGEMENT && role != UserRole.SUPER_ADMIN) return
        if (portal == AppPortal.BRANCH_ADMIN && role == UserRole.BRANCH_ADMIN && profile?.branchId?.isNotBlank() == true) {
            _adminSelectedBranchId.value = profile.branchId
        }
        _activePortal.value = portal
    }

    fun selectBranch(branchId: String) {
        _selectedBranchId.value = branchId
        _selectedPackageId.value = null
    }

    fun selectAdminBranch(branchId: String) {
        val profile = (userProfile.value as? UiState.Success)?.data
        if (profile?.roleEnum() == UserRole.BRANCH_ADMIN) {
            _adminSelectedBranchId.value = profile.branchId
        } else {
            _adminSelectedBranchId.value = branchId
        }
    }

    fun selectPackage(packageId: String) {
        _selectedPackageId.value = packageId
    }

    fun selectBooking(bookingId: String) {
        _selectedBookingId.value = bookingId
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    // --- MUTATIONS ---
    fun updateOwnProfile(fullName: String, phone: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateOwnProfile(fullName, phone)
            _isBusy.value = false
            res.onSuccess { _bannerMessage.value = "Profile updated." }
                .onFailure { _bannerMessage.value = it.toFriendlyMessage() }
        }
    }

    fun createBooking(
        branch: Branch,
        pkg: EventPackage,
        customerName: String,
        contactNumber: String,
        email: String,
        eventType: String,
        eventDate: String,
        eventTime: String,
        guestCount: Int,
        selectedAddOns: List<String>,
        totalAmount: Double,
        specialRequests: String,
        onCreated: (Booking) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createBookingAtomic(
                branch = branch,
                pkg = pkg,
                customerName = customerName,
                contactNumber = contactNumber,
                email = email,
                eventType = eventType,
                eventDate = eventDate,
                eventTime = eventTime,
                guestCount = guestCount,
                selectedAddOns = selectedAddOns,
                totalAmount = totalAmount,
                specialRequests = specialRequests
            )
            _isBusy.value = false
            res.onSuccess { booking ->
                _selectedBookingId.value = booking.id
                _bannerMessage.value = "Reservation ${booking.bookingReference} created. Please complete ₱500 downpayment."
                onCreated(booking)
            }.onFailure { err ->
                _bannerMessage.value = err.toFriendlyMessage("Could not create booking.")
            }
        }
    }

    fun submitDownpayment(
        booking: Booking,
        paymentMethod: String,
        transactionReference: String,
        receiptImageData: String,
        onSubmitted: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitDownpaymentProof(
                booking = booking,
                paymentMethod = paymentMethod,
                transactionReference = transactionReference,
                receiptImageData = receiptImageData
            )
            _isBusy.value = false
            res.onSuccess {
                _bannerMessage.value = "Payment proof submitted! Awaiting branch admin verification."
                onSubmitted()
            }.onFailure {
                _bannerMessage.value = it.toFriendlyMessage("Could not submit payment proof.")
            }
        }
    }

    fun editBooking(
        original: Booking,
        branch: Branch,
        newPackage: EventPackage,
        newDate: String,
        newTime: String,
        newGuestCount: Int,
        newSelectedAddOns: List<String>,
        newTotalAmount: Double,
        newSpecialRequests: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.editBookingAtomic(
                original = original,
                branch = branch,
                newPackage = newPackage,
                newDate = newDate,
                newTime = newTime,
                newGuestCount = newGuestCount,
                newSelectedAddOns = newSelectedAddOns,
                newTotalAmount = newTotalAmount,
                newSpecialRequests = newSpecialRequests
            )
            _isBusy.value = false
            res.onSuccess {
                _bannerMessage.value = "Booking ${original.bookingReference} updated and branch notified."
                onSuccess()
            }.onFailure {
                _bannerMessage.value = it.toFriendlyMessage("Unable to update booking.")
            }
        }
    }

    fun cancelBooking(booking: Booking, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelBookingByCustomer(booking)
            _isBusy.value = false
            res.onSuccess {
                _bannerMessage.value = "Booking ${booking.bookingReference} cancelled."
                onSuccess()
            }.onFailure {
                _bannerMessage.value = it.toFriendlyMessage()
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    // --- ADMIN & MANAGEMENT MUTATIONS ---
    private fun currentActor(): UserProfile {
        return (userProfile.value as? UiState.Success)?.data ?: UserProfile(uid = currentUserId)
    }

    fun verifyPayment(payment: PaymentRecord, booking: Booking, approve: Boolean, reason: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.verifyOrRejectPayment(payment, booking, approve, reason, currentActor())
            _isBusy.value = false
            res.onSuccess {
                _bannerMessage.value = if (approve) {
                    "Payment verified! ${booking.bookingReference} is now Confirmed."
                } else {
                    "Payment proof rejected and customer notified."
                }
            }.onFailure {
                _bannerMessage.value = it.toFriendlyMessage()
            }
        }
    }

    fun updateBookingStatusByAdmin(booking: Booking, newStatus: BookingStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateBookingStatusByAdmin(booking, newStatus, currentActor())
            _isBusy.value = false
            res.onSuccess {
                _bannerMessage.value = "${booking.bookingReference} updated to ${newStatus.value}."
            }.onFailure {
                _bannerMessage.value = it.toFriendlyMessage()
            }
        }
    }

    fun savePackage(pkg: EventPackage, isNew: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.savePackage(pkg, isNew, currentActor())
            _isBusy.value = false
            res.onSuccess {
                _bannerMessage.value = if (isNew) "Package added." else "Package updated."
                onDone()
            }.onFailure {
                _bannerMessage.value = it.toFriendlyMessage()
            }
        }
    }

    fun deletePackage(pkg: EventPackage) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deletePackage(pkg, currentActor())
            _isBusy.value = false
            res.onSuccess { _bannerMessage.value = "Package removed." }
                .onFailure { _bannerMessage.value = it.toFriendlyMessage() }
        }
    }

    fun updateBranchSettings(
        branch: Branch,
        isActive: Boolean,
        operatingHours: String,
        blockedDates: List<String>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateBranchSettings(branch, isActive, operatingHours, blockedDates, currentActor())
            _isBusy.value = false
            res.onSuccess { _bannerMessage.value = "${branch.branchName} availability saved." }
                .onFailure { _bannerMessage.value = it.toFriendlyMessage() }
        }
    }

    fun updateUserRoleAndBranch(targetUid: String, newRole: UserRole, branchId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateUserRoleAndBranch(targetUid, newRole, branchId, currentActor())
            _isBusy.value = false
            res.onSuccess { _bannerMessage.value = "User access updated." }
                .onFailure { _bannerMessage.value = it.toFriendlyMessage() }
        }
    }

    private companion object {
        const val TAG = "LifetimeCafeVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
