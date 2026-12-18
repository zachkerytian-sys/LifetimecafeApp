package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.Booking
import com.example.data.BookingModification
import com.example.data.BookingStatus
import com.example.data.Branch
import com.example.data.CafeConstants
import com.example.data.CafeFormatters
import com.example.data.EventPackage
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
import com.example.data.ScheduleLock
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.CafeSectionCard
import com.example.ui.components.EditPolicyBanner
import com.example.ui.components.KeyValueRow
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.ReceiptImagePreview
import com.example.ui.theme.CafeAmber
import com.example.ui.theme.CafeGold
import com.example.ui.theme.CafeSageContainer
import com.example.ui.theme.CafeSageGreen
import com.example.ui.theme.CafeTerracotta
import com.example.viewmodel.AppPortal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyBookingsScreen(
    bookingsState: UiState<List<Booking>>,
    onOpenBooking: (Booking) -> Unit
) {
    val filters = listOf(
        "All",
        "Upcoming",
        BookingStatus.PENDING_PAYMENT.value,
        BookingStatus.PAYMENT_VERIFICATION.value,
        BookingStatus.CONFIRMED.value,
        BookingStatus.COMPLETED.value,
        BookingStatus.CANCELLED.value
    )
    var selectedFilter by remember { mutableStateOf("All") }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("My Bookings") })
        }
    ) { padding ->
        when (bookingsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(bookingsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val now = System.currentTimeMillis()
                val filtered = bookingsState.data.filter { bk ->
                    when (selectedFilter) {
                        "All" -> true
                        "Upcoming" -> bk.eventEpochMillis >= now &&
                            bk.bookingStatus != BookingStatus.CANCELLED.value &&
                            bk.bookingStatus != BookingStatus.COMPLETED.value
                        else -> bk.bookingStatus == selectedFilter
                    }
                }
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filters) { f ->
                            FilterChip(
                                selected = selectedFilter == f,
                                onClick = { selectedFilter = f },
                                label = { Text(f) }
                            )
                        }
                    }
                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "No bookings in \"$selectedFilter\"",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Explore our 6 branches to reserve your next celebration.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { booking ->
                                BookingHistoryCard(booking = booking, onClick = { onOpenBooking(booking) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookingHistoryCard(booking: Booking, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("booking_card_${booking.bookingReference}")
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = booking.bookingReference,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                BookingStatusPill(booking.bookingStatus)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = booking.packageName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${booking.branchName} • ${CafeFormatters.formatDateDisplay(booking.eventDate)} (${booking.eventTime})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaymentStatusPill(booking.paymentStatus)
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CafeFormatters.formatPeso(booking.totalAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (booking.canCustomerEdit()) "Editable (>48h)" else "Edit Locked",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (booking.canCustomerEdit()) CafeSageGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDetailsScreen(
    booking: Booking,
    branch: Branch?,
    payments: List<PaymentRecord>,
    modificationsState: UiState<List<BookingModification>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onPayNow: () -> Unit,
    onEditBooking: () -> Unit,
    onCancelBooking: () -> Unit
) {
    val context = LocalContext.current
    var showCancelConfirm by remember { mutableStateOf(false) }

    val canPay = booking.bookingStatus == BookingStatus.PENDING_PAYMENT.value ||
        booking.paymentStatus == PaymentStatus.REJECTED.value
    val canEdit = booking.canCustomerEdit()
    val canCancel = booking.bookingStatus == BookingStatus.PENDING_PAYMENT.value ||
        booking.bookingStatus == BookingStatus.PAYMENT_VERIFICATION.value
    val bookingPayments = payments.filter { it.bookingId == booking.id }
    val mods = (modificationsState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(booking.bookingReference) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (booking.bookingStatus == BookingStatus.CONFIRMED.value) {
                Surface(
                    color = CafeSageContainer,
                    contentColor = CafeSageGreen,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Booking Confirmed!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Your ₱500 downpayment is verified. We look forward to celebrating with you at ${booking.branchName}.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            EditPolicyBanner(booking = booking)

            CafeSectionCard(title = "Reservation Confirmation Summary", icon = Icons.Filled.Receipt) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BookingStatusPill(booking.bookingStatus)
                    PaymentStatusPill(booking.paymentStatus)
                }
                Spacer(Modifier.height(10.dp))
                KeyValueRow("Reference", booking.bookingReference, boldValue = true)
                KeyValueRow("Customer", booking.customerName)
                KeyValueRow("Contact", "${booking.contactNumber}\n${booking.email}")
                KeyValueRow("Branch", booking.branchName)
                KeyValueRow("Package", booking.packageName)
                KeyValueRow("Event Type", booking.eventType)
                KeyValueRow("Date & Time", "${CafeFormatters.formatDateDisplay(booking.eventDate)} • ${booking.eventTime}")
                KeyValueRow("Guests", "${booking.guestCount} guests")
                if (booking.selectedAddOns.isNotEmpty()) {
                    KeyValueRow("Add-Ons", booking.selectedAddOns.joinToString(", "))
                }
                if (booking.specialRequests.isNotBlank()) {
                    KeyValueRow("Special Requests", booking.specialRequests)
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                KeyValueRow("Total Amount", CafeFormatters.formatPeso(booking.totalAmount), boldValue = true)
                KeyValueRow("Downpayment Paid", CafeFormatters.formatPeso(booking.downpaymentPaid), boldValue = true)
                KeyValueRow("Remaining Balance", CafeFormatters.formatPeso(booking.remainingBalance), boldValue = true)
            }

            // Primary Action Buttons
            if (canPay) {
                Button(
                    onClick = onPayNow,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("booking_pay_downpayment_button")
                ) {
                    Icon(Icons.Filled.Payment, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pay Mandatory ₱500 Downpayment")
                }
            }

            // Strict 48-hour Edit Booking Button (always visible, disabled when <48h)
            Button(
                onClick = onEditBooking,
                enabled = canEdit && !isBusy,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("edit_booking_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (canEdit) "Edit Booking" else "Edit Booking (Closed < 48h)")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val slip = buildString {
                            appendLine("LIFETIME CAFE — BOOKING CONFIRMATION")
                            appendLine("Reference: ${booking.bookingReference}")
                            appendLine("Customer: ${booking.customerName}")
                            appendLine("Branch: ${booking.branchName}")
                            appendLine("Package: ${booking.packageName}")
                            appendLine("Event: ${booking.eventType} on ${booking.eventDate} at ${booking.eventTime}")
                            appendLine("Guests: ${booking.guestCount}")
                            appendLine("Total: ${CafeFormatters.formatPeso(booking.totalAmount)}")
                            appendLine("Downpayment Paid: ${CafeFormatters.formatPeso(booking.downpaymentPaid)}")
                            appendLine("Remaining Balance: ${CafeFormatters.formatPeso(booking.remainingBalance)}")
                            appendLine("Payment Status: ${booking.paymentStatus}")
                            appendLine("Booking Status: ${booking.bookingStatus}")
                        }
                        CafeFormatters.shareTextReport(
                            context,
                            "Save Booking Confirmation (${booking.bookingReference})",
                            slip,
                            "${booking.bookingReference}.txt"
                        )
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Slip")
                }

                OutlinedButton(
                    onClick = {
                        val phone = branch?.contactNumber ?: "+639175501100"
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Contact Branch")
                }
            }

            if (canCancel) {
                OutlinedButton(
                    onClick = { showCancelConfirm = true },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    border = BorderStroke(1.dp, CafeTerracotta)
                ) {
                    Icon(Icons.Filled.Cancel, contentDescription = null, tint = CafeTerracotta)
                    Spacer(Modifier.width(8.dp))
                    Text("Cancel Reservation", color = CafeTerracotta)
                }
            }

            if (bookingPayments.isNotEmpty()) {
                CafeSectionCard(title = "Payment Submissions", icon = Icons.Filled.Payment) {
                    bookingPayments.forEach { pay ->
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${pay.paymentMethod} • ${pay.transactionReference}", fontWeight = FontWeight.SemiBold)
                                PaymentStatusPill(pay.paymentStatus)
                            }
                            Text(
                                text = "Amount: ${CafeFormatters.formatPeso(pay.amount)} • ${CafeFormatters.formatTimestamp(pay.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (pay.rejectionReason.isNotBlank()) {
                                Text(
                                    text = "Rejection reason: ${pay.rejectionReason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CafeTerracotta
                                )
                            }
                            if (pay.receiptImageData.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                ReceiptImagePreview(pay.receiptImageData)
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    }
                }
            }

            if (mods.isNotEmpty()) {
                CafeSectionCard(title = "Modification History", icon = Icons.Filled.History) {
                    mods.forEach { mod ->
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = "Edited by ${mod.modifiedByName} • ${CafeFormatters.formatTimestamp(mod.modifiedAt)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("Before: ${mod.previousDetails}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("After: ${mod.newDetails}", style = MaterialTheme.typography.bodySmall)
                            if (mod.priceDifference != 0.0) {
                                val sign = if (mod.priceDifference > 0) "+" else ""
                                Text(
                                    text = "Price Difference: $sign${CafeFormatters.formatPeso(mod.priceDifference)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CafeAmber
                                )
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        }
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Cancel Reservation?") },
            text = { Text("Cancelling ${booking.bookingReference} will release your reserved time slot at ${booking.branchName}.") },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onCancelBooking()
                    }
                ) { Text("Yes, Cancel") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) { Text("Keep Booking") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditBookingScreen(
    booking: Booking,
    branch: Branch,
    branchPackages: List<EventPackage>,
    activeLocks: List<ScheduleLock>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveEdit: (
        newPackage: EventPackage,
        newDate: String,
        newTime: String,
        newGuestCount: Int,
        newSelectedAddOns: List<String>,
        newTotalAmount: Double,
        newSpecialRequests: String
    ) -> Unit
) {
    val upcomingDays = remember { buildUpcomingCalendarDays(45) }
    val availablePackages = remember(branchPackages) { branchPackages.filter { it.isAvailable || it.packageId == booking.packageId } }

    var selectedPkg by remember(booking.packageId, availablePackages) {
        mutableStateOf(availablePackages.firstOrNull { it.packageId == booking.packageId } ?: availablePackages.firstOrNull())
    }
    var selectedDate by remember { mutableStateOf(booking.eventDate) }
    var selectedTime by remember { mutableStateOf(booking.eventTime) }
    var guestCount by remember { mutableIntStateOf(booking.guestCount) }
    var selectedAddOns by remember { mutableStateOf(booking.selectedAddOns.toSet()) }
    var specialRequests by remember { mutableStateOf(booking.specialRequests) }
    var showConfirmDialog by remember { mutableStateOf(false) }

    val pkg = selectedPkg
    val extraGuests = if (pkg != null && pkg.flexibleGuests) (guestCount - pkg.guestCapacity).coerceAtLeast(0) else 0
    val addOnTotal = pkg?.addOns?.filter { selectedAddOns.contains(it.name) }?.sumOf { it.price } ?: 0.0
    val newTotal = if (pkg != null) pkg.price + extraGuests * pkg.extraGuestPrice + addOnTotal else booking.totalAmount
    val priceDiff = newTotal - booking.totalAmount
    val newRemaining = (newTotal - booking.downpaymentPaid).coerceAtLeast(0.0)

    val reservedOtherSlots = remember(activeLocks, selectedDate, booking.id) {
        activeLocks.filter {
            it.eventDate == selectedDate && it.status == "active" && it.bookingId != booking.id
        }.map { it.eventTime }.toSet()
    }
    val dateBlocked = branch.blockedDates.contains(selectedDate)
    val slotConflict = (pkg?.exclusiveSchedule == true) && reservedOtherSlots.contains(selectedTime)
    val canEdit = booking.canCustomerEdit()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit ${booking.bookingReference}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            EditPolicyBanner(booking = booking)

            if (availablePackages.isNotEmpty()) {
                CafeSectionCard(title = "Package (${branch.branchName})") {
                    availablePackages.forEach { p ->
                        val isPicked = pkg?.packageId == p.packageId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    selectedPkg = p
                                    if (guestCount < p.guestCapacity && !p.flexibleGuests) {
                                        guestCount = p.guestCapacity
                                    }
                                    selectedAddOns = selectedAddOns.intersect(p.addOns.map { it.name }.toSet())
                                },
                            shape = MaterialTheme.shapes.medium,
                            color = if (isPicked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.packageName, fontWeight = FontWeight.SemiBold)
                                    Text("Base ${p.guestCapacity} guests", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(CafeFormatters.formatPeso(p.price), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            CafeSectionCard(title = "Event Date & Time") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(upcomingDays, key = { it.isoDate }) { day ->
                        val blocked = branch.blockedDates.contains(day.isoDate)
                        val selected = selectedDate == day.isoDate
                        Surface(
                            modifier = Modifier
                                .width(64.dp)
                                .clickable(enabled = !blocked) { selectedDate = day.isoDate },
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                        ) {
                            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(day.monthLabel, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(day.dayNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                Text(if (blocked) "Blocked" else day.dayOfWeek, style = MaterialTheme.typography.labelSmall, color = if (blocked) CafeTerracotta else if (selected) CafeGold else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CafeConstants.TIME_SLOTS.forEach { slot ->
                        val taken = (pkg?.exclusiveSchedule == true) && reservedOtherSlots.contains(slot)
                        FilterChip(
                            selected = selectedTime == slot,
                            onClick = { if (!taken) selectedTime = slot },
                            enabled = !taken,
                            label = { Text(if (taken) "$slot (Taken)" else slot) }
                        )
                    }
                }
            }

            if (pkg != null) {
                CafeSectionCard(title = "Guests & Add-Ons") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Guests ($guestCount)", style = MaterialTheme.typography.titleSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (guestCount > 5) guestCount -= 5 }, enabled = pkg.flexibleGuests && guestCount > 5) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                            }
                            Text("$guestCount", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { if (guestCount < 300) guestCount += 5 }, enabled = pkg.flexibleGuests && guestCount < 300) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase")
                            }
                        }
                    }
                    pkg.addOns.forEach { addOn ->
                        val checked = selectedAddOns.contains(addOn.name)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedAddOns = if (checked) selectedAddOns - addOn.name else selectedAddOns + addOn.name
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { c ->
                                    selectedAddOns = if (c) selectedAddOns + addOn.name else selectedAddOns - addOn.name
                                }
                            )
                            Text(addOn.name, modifier = Modifier.weight(1f))
                            Text("+${CafeFormatters.formatPeso(addOn.price)}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = specialRequests,
                        onValueChange = { specialRequests = it },
                        label = { Text("Special Requests") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            CafeSectionCard(title = "Price Recalculation") {
                KeyValueRow("Original Total", CafeFormatters.formatPeso(booking.totalAmount))
                KeyValueRow("New Total", CafeFormatters.formatPeso(newTotal), boldValue = true)
                val diffStr = when {
                    priceDiff > 0 -> "+${CafeFormatters.formatPeso(priceDiff)} additional balance"
                    priceDiff < 0 -> "${CafeFormatters.formatPeso(priceDiff)} reduction"
                    else -> "No price change"
                }
                KeyValueRow("Price Difference", diffStr, boldValue = true)
                KeyValueRow("Downpayment Paid", CafeFormatters.formatPeso(booking.downpaymentPaid))
                KeyValueRow("New Remaining Balance", CafeFormatters.formatPeso(newRemaining), boldValue = true)
            }

            Button(
                onClick = { showConfirmDialog = true },
                enabled = canEdit && !isBusy && pkg != null && !dateBlocked && !slotConflict,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_booking_edit_button")
            ) {
                Text(if (canEdit) "Review & Save Changes" else "Editing Locked (< 48h)")
            }
        }
    }

    if (showConfirmDialog && pkg != null) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Booking Modification") },
            text = {
                Text(
                    "Update ${booking.bookingReference} to ${pkg.packageName} on $selectedDate ($selectedTime) for $guestCount guests?\n\n" +
                        "New Total: ${CafeFormatters.formatPeso(newTotal)}\n" +
                        "New Remaining Balance: ${CafeFormatters.formatPeso(newRemaining)}"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onSaveEdit(
                            pkg,
                            selectedDate,
                            selectedTime,
                            guestCount,
                            selectedAddOns.toList(),
                            newTotal,
                            specialRequests
                        )
                    }
                ) { Text("Confirm Update") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerNotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onMarkRead: (String) -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Notifications") }) }
    ) { padding ->
        when (notificationsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(notificationsState.message, color = MaterialTheme.colorScheme.error)
            }
            is UiState.Success -> {
                if (notificationsState.data.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            Text("No notifications yet", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notificationsState.data, key = { it.id }) { notif ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (!notif.isRead) onMarkRead(notif.id) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (!notif.isRead) {
                                            Text("NEW", style = MaterialTheme.typography.labelSmall, color = CafeGold, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(notif.message, style = MaterialTheme.typography.bodySmall)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        CafeFormatters.formatTimestamp(notif.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProfileScreen(
    userProfile: UserProfile?,
    activePortal: AppPortal,
    isBusy: Boolean,
    onSaveProfile: (String, String) -> Unit,
    onSwitchPortal: (AppPortal) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember(userProfile?.fullName) { mutableStateOf(userProfile?.fullName ?: "") }
    var phone by remember(userProfile?.phone) { mutableStateOf(userProfile?.phone ?: "") }
    val role = userProfile?.roleEnum() ?: UserRole.CUSTOMER

    Scaffold(
        topBar = { TopAppBar(title = { Text("Account & Portals") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CafeSectionCard(title = "Your Profile", icon = Icons.Filled.Person) {
                Text(
                    text = "Email: ${userProfile?.email ?: "Signed in"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Access Role: ${role.label}" +
                        if (userProfile?.branchId?.isNotBlank() == true) " (${userProfile.branchId})" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = CafeGold,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSaveProfile(fullName, phone) },
                    enabled = !isBusy && fullName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Profile")
                }
            }

            if (role != UserRole.CUSTOMER) {
                CafeSectionCard(title = "Switch Workspace Portal", icon = Icons.Filled.AdminPanelSettings) {
                    Text(
                        text = "Your account has elevated permissions. Switch between Customer, Branch Admin, and Owner Management dashboards:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onSwitchPortal(AppPortal.CUSTOMER) },
                        enabled = activePortal != AppPortal.CUSTOMER,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Customer App")
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onSwitchPortal(AppPortal.BRANCH_ADMIN) },
                        enabled = activePortal != AppPortal.BRANCH_ADMIN,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("switch_branch_admin_button")
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Branch Admin Dashboard")
                    }
                    if (role == UserRole.MANAGEMENT || role == UserRole.SUPER_ADMIN) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onSwitchPortal(AppPortal.MANAGEMENT) },
                            enabled = activePortal != AppPortal.MANAGEMENT,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("switch_management_button")
                        ) {
                            Icon(Icons.Filled.SupervisorAccount, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Owner / Management Dashboard")
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                border = BorderStroke(1.dp, CafeTerracotta)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CafeTerracotta)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = CafeTerracotta)
            }
        }
    }
}
