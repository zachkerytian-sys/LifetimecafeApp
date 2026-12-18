package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.Booking
import com.example.data.Branch
import com.example.data.CafeConstants
import com.example.data.CafeFormatters
import com.example.data.EventPackage
import com.example.data.ScheduleLock
import com.example.data.UserProfile
import com.example.ui.components.CafeSectionCard
import com.example.ui.components.KeyValueRow
import com.example.ui.theme.CafeAmber
import com.example.ui.theme.CafeAmberContainer
import com.example.ui.theme.CafeGold
import com.example.ui.theme.CafeSageContainer
import com.example.ui.theme.CafeSageGreen
import com.example.ui.theme.CafeTerracotta
import com.example.ui.theme.CafeTerracottaContainer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class CalendarDayChoice(
    val isoDate: String,
    val dayOfWeek: String,
    val dayNumber: String,
    val monthLabel: String
)

fun buildUpcomingCalendarDays(daysCount: Int = 35): List<CalendarDayChoice> {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val dowFmt = SimpleDateFormat("EEE", Locale.US)
    val dayFmt = SimpleDateFormat("dd", Locale.US)
    val monFmt = SimpleDateFormat("MMM", Locale.US)
    val cal = Calendar.getInstance()
    return (1..daysCount).map { offset ->
        val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
        val d = c.time
        CalendarDayChoice(
            isoDate = isoFmt.format(d),
            dayOfWeek = dowFmt.format(d),
            dayNumber = dayFmt.format(d),
            monthLabel = monFmt.format(d)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventBookingFormScreen(
    branch: Branch,
    pkg: EventPackage,
    userProfile: UserProfile?,
    initialGuestCount: Int,
    initialSelectedAddOns: List<String>,
    initialTotal: Double,
    activeLocks: List<ScheduleLock>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCreateBooking: (
        customerName: String,
        contactNumber: String,
        email: String,
        eventType: String,
        eventDate: String,
        eventTime: String,
        guestCount: Int,
        selectedAddOns: List<String>,
        totalAmount: Double,
        specialRequests: String
    ) -> Unit
) {
    val upcomingDays = remember { buildUpcomingCalendarDays(45) }
    val firstOpenDay = remember(upcomingDays, branch.blockedDates) {
        upcomingDays.firstOrNull { !branch.blockedDates.contains(it.isoDate) }?.isoDate
            ?: upcomingDays.first().isoDate
    }

    var selectedDate by remember { mutableStateOf(firstOpenDay) }
    var selectedTime by remember { mutableStateOf(CafeConstants.TIME_SLOTS.first()) }
    var eventType by remember { mutableStateOf(CafeConstants.EVENT_TYPES.first()) }
    var customerName by remember { mutableStateOf(userProfile?.fullName ?: "") }
    var contactNumber by remember { mutableStateOf(userProfile?.phone ?: "") }
    var email by remember { mutableStateOf(userProfile?.email ?: "") }
    var guestCount by remember { mutableIntStateOf(initialGuestCount) }
    var specialRequests by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val reservedSlotsOnDate = remember(activeLocks, selectedDate) {
        activeLocks.filter { it.eventDate == selectedDate && it.status == "active" }
            .map { it.eventTime }
            .toSet()
    }
    val isSelectedDateBlocked = branch.blockedDates.contains(selectedDate)
    val isSelectedSlotTaken = pkg.exclusiveSchedule && reservedSlotsOnDate.contains(selectedTime)

    val eventEpoch = CafeFormatters.computeEventEpochMillis(selectedDate, selectedTime)
    val deadlineEpoch = eventEpoch - CafeConstants.EDIT_WINDOW_MILLIS
    val remainingBalance = (initialTotal - CafeConstants.REQUIRED_DOWNPAYMENT).coerceAtLeast(0.0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Event & Schedule Details") },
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
            // Calendar Date Selection
            CafeSectionCard(title = "1. Event Date (${branch.branchName})", icon = Icons.Filled.CalendarMonth) {
                Text(
                    text = "Blocked branch dates cannot be booked. Select an available date below:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(upcomingDays, key = { it.isoDate }) { day ->
                        val isBlocked = branch.blockedDates.contains(day.isoDate)
                        val isSelected = selectedDate == day.isoDate
                        val dayReservations = activeLocks.count { it.eventDate == day.isoDate && it.status == "active" }
                        val allSlotsBooked = pkg.exclusiveSchedule && dayReservations >= CafeConstants.TIME_SLOTS.size
                        val disabled = isBlocked || allSlotsBooked

                        Surface(
                            modifier = Modifier
                                .width(66.dp)
                                .clickable(enabled = !disabled) { selectedDate = day.isoDate },
                            shape = MaterialTheme.shapes.medium,
                            color = when {
                                disabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                isSelected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.background
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = day.monthLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = day.dayNumber,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        disabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = if (isBlocked) "Blocked" else if (allSlotsBooked) "Full" else day.dayOfWeek,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        isBlocked || allSlotsBooked -> CafeTerracotta
                                        isSelected -> CafeGold
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Event Time Slot Selection
            CafeSectionCard(title = "2. Event Time Slot", icon = Icons.Filled.Schedule) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CafeConstants.TIME_SLOTS.forEach { slot ->
                        val taken = pkg.exclusiveSchedule && reservedSlotsOnDate.contains(slot)
                        val selected = selectedTime == slot
                        FilterChip(
                            selected = selected,
                            onClick = { if (!taken) selectedTime = slot },
                            enabled = !taken,
                            label = {
                                Text(if (taken) "$slot (Reserved)" else slot)
                            }
                        )
                    }
                }
                if (isSelectedSlotTaken || isSelectedDateBlocked) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "This date or time slot is unavailable. Please choose another open slot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CafeTerracotta
                    )
                }
            }

            // Event Type & Customer Details
            CafeSectionCard(title = "3. Celebration & Contact Details", icon = Icons.Filled.Person) {
                Text("Event Type", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CafeConstants.EVENT_TYPES.forEach { type ->
                        FilterChip(
                            selected = eventType == type,
                            onClick = { eventType = type },
                            label = { Text(type) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("booking_name_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = contactNumber,
                    onValueChange = { contactNumber = it },
                    label = { Text("Contact Number *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("booking_phone_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("booking_email_input")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = specialRequests,
                    onValueChange = { specialRequests = it },
                    label = { Text("Special Requests (dietary, theme, seating)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("booking_requests_input")
                )
            }

            // Booking Summary & Mandatory ₱500 Downpayment Preview
            CafeSectionCard(title = "4. Booking & Downpayment Summary", icon = Icons.Filled.AccountBalanceWallet) {
                KeyValueRow("Branch", branch.branchName)
                KeyValueRow("Package", pkg.packageName)
                KeyValueRow("Date & Time", "${CafeFormatters.formatDateDisplay(selectedDate)} • $selectedTime")
                KeyValueRow("Guests", "$guestCount guests")
                if (initialSelectedAddOns.isNotEmpty()) {
                    KeyValueRow("Add-Ons", initialSelectedAddOns.joinToString(", "))
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                KeyValueRow("Total Package Price", CafeFormatters.formatPeso(initialTotal), boldValue = true)
                KeyValueRow("Mandatory Downpayment", CafeFormatters.formatPeso(CafeConstants.REQUIRED_DOWNPAYMENT), boldValue = true)
                KeyValueRow("Remaining Balance", CafeFormatters.formatPeso(remainingBalance))

                Spacer(Modifier.height(10.dp))
                Surface(
                    color = CafeAmberContainer,
                    contentColor = CafeAmber,
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "48-Hour Edit Policy: Modifications close on ${CafeFormatters.formatEpochDateTime(deadlineEpoch)}. A ₱500 downpayment is required next to submit for confirmation.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (localError != null) {
                Text(
                    text = localError!!,
                    color = CafeTerracotta,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    when {
                        customerName.trim().isBlank() -> localError = "Please enter customer full name."
                        contactNumber.trim().length < 5 -> localError = "Please enter a valid contact number."
                        !email.contains("@") -> localError = "Please enter a valid email address."
                        isSelectedDateBlocked || isSelectedSlotTaken -> localError = "Please choose an available date and time slot."
                        else -> {
                            localError = null
                            onCreateBooking(
                                customerName,
                                contactNumber,
                                email,
                                eventType,
                                selectedDate,
                                selectedTime,
                                guestCount,
                                initialSelectedAddOns,
                                initialTotal,
                                specialRequests
                            )
                        }
                    }
                },
                enabled = !isBusy && !isSelectedDateBlocked && !isSelectedSlotTaken,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_reserve_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Reserving slot...")
                } else {
                    Text("Reserve & Proceed to ₱500 Downpayment")
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentSubmissionScreen(
    booking: Booking,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitPayment: (method: String, reference: String, receiptBase64: String) -> Unit
) {
    val context = LocalContext.current
    var paymentMethod by remember { mutableStateOf(CafeConstants.PAYMENT_METHODS.first()) }
    var transactionReference by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var receiptBase64 by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                pickedUri = uri
                val encoded = CafeFormatters.encodeReceiptUriToBase64(context, uri)
                if (encoded != null) {
                    receiptBase64 = encoded
                    localError = null
                } else {
                    localError = "Unable to process selected receipt image. Try another image."
                }
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("₱500 Downpayment") },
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
            CafeSectionCard(title = "Payment Breakdown", icon = Icons.Filled.AccountBalanceWallet) {
                KeyValueRow("Booking Reference", booking.bookingReference, boldValue = true)
                KeyValueRow("Branch", booking.branchName)
                KeyValueRow("Package", booking.packageName)
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                KeyValueRow("Total Package Price", CafeFormatters.formatPeso(booking.totalAmount))
                KeyValueRow("Mandatory Downpayment", CafeFormatters.formatPeso(CafeConstants.REQUIRED_DOWNPAYMENT), boldValue = true)
                KeyValueRow("Remaining Balance", CafeFormatters.formatPeso((booking.totalAmount - CafeConstants.REQUIRED_DOWNPAYMENT).coerceAtLeast(0.0)))
            }

            CafeSectionCard(title = "Select Payment Channel") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CafeConstants.PAYMENT_METHODS.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            text = when (paymentMethod) {
                                "GCash" -> "Send ₱500.00 to Lifetime Cafe ${booking.branchName} GCash: 0917-550-1100"
                                "Maya" -> "Send ₱500.00 to Lifetime Cafe ${booking.branchName} Maya: 0918-550-2200"
                                else -> "BDO / Landbank Lifetime Cafe Hospitality Corp. Acct #0045-8821-9012"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Note: Uploaded receipts are NEVER auto-confirmed. Your ${booking.branchName} Branch Administrator verifies your payment before confirming your booking.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            CafeSectionCard(title = "Payment Proof & Reference", icon = Icons.Filled.PhotoLibrary) {
                OutlinedTextField(
                    value = transactionReference,
                    onValueChange = { transactionReference = it },
                    label = { Text("$paymentMethod Reference Number *") },
                    placeholder = { Text("e.g. GC-902817421") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payment_reference_input")
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_receipt_button")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (pickedUri == null) "Upload Receipt Screenshot" else "Change Receipt Screenshot")
                }

                if (pickedUri != null) {
                    Spacer(Modifier.height(10.dp))
                    AsyncImage(
                        model = pickedUri,
                        contentDescription = "Selected payment receipt",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            if (localError != null) {
                Text(localError!!, color = CafeTerracotta, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (transactionReference.trim().length < 3) {
                        localError = "Enter a valid transaction reference number (at least 3 characters)."
                    } else {
                        localError = null
                        onSubmitPayment(paymentMethod, transactionReference.trim(), receiptBase64)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_payment_proof_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Submitting proof...")
                } else {
                    Text("Submit ₱500 Proof for Verification")
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
