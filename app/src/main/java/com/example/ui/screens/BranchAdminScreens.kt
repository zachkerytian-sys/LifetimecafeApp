package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AddOnItem
import com.example.data.AppNotification
import com.example.data.AuditLog
import com.example.data.Booking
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
import com.example.ui.components.KeyValueRow
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.ReceiptImagePreview
import com.example.ui.theme.CafeAmber
import com.example.ui.theme.CafeGold
import com.example.ui.theme.CafeSageContainer
import com.example.ui.theme.CafeSageGreen
import com.example.ui.theme.CafeTerracotta
import com.example.ui.theme.CafeTerracottaContainer
import com.example.viewmodel.AppPortal

enum class BranchAdminTab(val label: String) {
    OVERVIEW("Overview"),
    BOOKINGS("Bookings"),
    PAYMENTS("Payments"),
    PACKAGES("Packages"),
    CALENDAR("Calendar"),
    REPORTS("More")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BranchAdminPortalScreen(
    userProfile: UserProfile?,
    branches: List<Branch>,
    selectedAdminBranchId: String,
    bookingsState: UiState<List<Booking>>,
    paymentsState: UiState<List<PaymentRecord>>,
    packagesState: UiState<List<EventPackage>>,
    locksState: UiState<List<ScheduleLock>>,
    notificationsState: UiState<List<AppNotification>>,
    auditLogsState: UiState<List<AuditLog>>,
    isBusy: Boolean,
    onSelectBranch: (String) -> Unit,
    onVerifyPayment: (PaymentRecord, Booking, Boolean, String) -> Unit,
    onUpdateBookingStatus: (Booking, BookingStatus) -> Unit,
    onSavePackage: (EventPackage, Boolean, () -> Unit) -> Unit,
    onDeletePackage: (EventPackage) -> Unit,
    onUpdateBranchSettings: (Branch, Boolean, String, List<String>) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onSwitchPortal: (AppPortal) -> Unit
) {
    var activeTab by remember { mutableStateOf(BranchAdminTab.OVERVIEW) }
    var inspectedBooking by remember { mutableStateOf<Booking?>(null) }
    var editingPackage by remember { mutableStateOf<EventPackage?>(null) }
    var isCreatingPackage by remember { mutableStateOf(false) }

    val role = userProfile?.roleEnum() ?: UserRole.CUSTOMER
    val activeBranch = branches.firstOrNull { it.branchId == selectedAdminBranchId }
        ?: branches.firstOrNull()
        ?: CafeConstants.CANONICAL_BRANCHES.first()

    val bookings = (bookingsState as? UiState.Success)?.data ?: emptyList()
    val payments = (paymentsState as? UiState.Success)?.data ?: emptyList()
    val packages = (packagesState as? UiState.Success)?.data ?: emptyList()
    val locks = (locksState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val auditLogs = (auditLogsState as? UiState.Success)?.data ?: emptyList()

    val pendingVerifyCount = payments.count { it.paymentStatus == PaymentStatus.PENDING_VERIFICATION.value }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("${activeBranch.branchName} Admin", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (role == UserRole.BRANCH_ADMIN) "Branch-Isolated Workspace" else "Super Admin Branch View",
                            style = MaterialTheme.typography.labelSmall,
                            color = CafeGold
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { onSwitchPortal(AppPortal.CUSTOMER) }) {
                        Text("Customer View")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                BranchAdminTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        BranchAdminTab.OVERVIEW -> Icons.Filled.Dashboard
                        BranchAdminTab.BOOKINGS -> Icons.Filled.EventNote
                        BranchAdminTab.PAYMENTS -> Icons.Filled.Payment
                        BranchAdminTab.PACKAGES -> Icons.Filled.Inventory2
                        BranchAdminTab.CALENDAR -> Icons.Filled.CalendarMonth
                        BranchAdminTab.REPORTS -> Icons.Filled.Assessment
                    }
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                if (tab == BranchAdminTab.PAYMENTS && pendingVerifyCount > 0) "${tab.label}($pendingVerifyCount)"
                                else tab.label
                            )
                        }
                    )
                }
            }
        },
        floatingActionButton = {
            if (activeTab == BranchAdminTab.PACKAGES) {
                FloatingActionButton(
                    onClick = {
                        isCreatingPackage = true
                        editingPackage = EventPackage(
                            branchId = activeBranch.branchId,
                            packageName = "",
                            description = "",
                            price = 5000.0,
                            guestCapacity = 20,
                            inclusions = listOf("Specialty Cafe Beverages", "Celebration Cake"),
                            venueInclusions = listOf("3-Hour Venue Access"),
                            amenities = listOf("Sound System & Wi-Fi"),
                            addOns = listOf(AddOnItem("Extra Hour", 1000.0)),
                            termsAndConditions = "Mandatory ₱500 downpayment. Edits allowed up to 48 hours before event."
                        )
                    },
                    modifier = Modifier.testTag("admin_add_package_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Package")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Super Admin can switch which of the 6 branches they are managing
            if (role == UserRole.MANAGEMENT || role == UserRole.SUPER_ADMIN) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(branches, key = { it.branchId }) { b ->
                        FilterChip(
                            selected = b.branchId == activeBranch.branchId,
                            onClick = { onSelectBranch(b.branchId) },
                            label = { Text(b.branchName) }
                        )
                    }
                }
            }

            when (activeTab) {
                BranchAdminTab.OVERVIEW -> BranchOverviewTab(
                    branch = activeBranch,
                    bookings = bookings,
                    payments = payments,
                    notifications = notifications,
                    onMarkNotificationRead = onMarkNotificationRead,
                    onOpenPayments = { activeTab = BranchAdminTab.PAYMENTS },
                    onOpenBookings = { activeTab = BranchAdminTab.BOOKINGS }
                )
                BranchAdminTab.BOOKINGS -> BranchBookingsTab(
                    bookings = bookings,
                    onInspectBooking = { inspectedBooking = it }
                )
                BranchAdminTab.PAYMENTS -> BranchPaymentsTab(
                    payments = payments,
                    bookings = bookings,
                    isBusy = isBusy,
                    onVerifyPayment = onVerifyPayment
                )
                BranchAdminTab.PACKAGES -> BranchPackagesTab(
                    packages = packages,
                    onEdit = {
                        isCreatingPackage = false
                        editingPackage = it
                    },
                    onToggleAvailable = { pkg ->
                        onSavePackage(pkg.copy(isAvailable = !pkg.isAvailable), false) {}
                    },
                    onDelete = onDeletePackage
                )
                BranchAdminTab.CALENDAR -> BranchCalendarTab(
                    branch = activeBranch,
                    bookings = bookings,
                    locks = locks,
                    isBusy = isBusy,
                    onToggleBlockedDate = { isoDate ->
                        val updated = if (activeBranch.blockedDates.contains(isoDate)) {
                            activeBranch.blockedDates - isoDate
                        } else {
                            activeBranch.blockedDates + isoDate
                        }
                        onUpdateBranchSettings(activeBranch, activeBranch.isActive, activeBranch.operatingHours, updated)
                    }
                )
                BranchAdminTab.REPORTS -> BranchReportsAndSettingsTab(
                    branch = activeBranch,
                    bookings = bookings,
                    payments = payments,
                    auditLogs = auditLogs,
                    role = role,
                    isBusy = isBusy,
                    onUpdateBranchSettings = onUpdateBranchSettings,
                    onSwitchPortal = onSwitchPortal
                )
            }
        }
    }

    if (inspectedBooking != null) {
        AdminBookingDetailDialog(
            booking = bookings.firstOrNull { it.id == inspectedBooking!!.id } ?: inspectedBooking!!,
            isBusy = isBusy,
            onDismiss = { inspectedBooking = null },
            onUpdateStatus = { newStatus ->
                onUpdateBookingStatus(inspectedBooking!!, newStatus)
                inspectedBooking = null
            }
        )
    }

    if (editingPackage != null) {
        PackageEditorDialog(
            initial = editingPackage!!,
            isNew = isCreatingPackage,
            isBusy = isBusy,
            onDismiss = { editingPackage = null },
            onSave = { saved ->
                onSavePackage(saved, isCreatingPackage) { editingPackage = null }
            }
        )
    }
}

@Composable
private fun BranchOverviewTab(
    branch: Branch,
    bookings: List<Booking>,
    payments: List<PaymentRecord>,
    notifications: List<AppNotification>,
    onMarkNotificationRead: (String) -> Unit,
    onOpenPayments: () -> Unit,
    onOpenBookings: () -> Unit
) {
    val now = System.currentTimeMillis()
    val pendingPay = bookings.count { it.bookingStatus == BookingStatus.PENDING_PAYMENT.value }
    val pendingVerify = payments.count { it.paymentStatus == PaymentStatus.PENDING_VERIFICATION.value }
    val confirmed = bookings.count { it.bookingStatus == BookingStatus.CONFIRMED.value }
    val upcoming = bookings.count { it.eventEpochMillis >= now && it.bookingStatus == BookingStatus.CONFIRMED.value }
    val completed = bookings.count { it.bookingStatus == BookingStatus.COMPLETED.value }
    val activeSales = bookings.filter {
        it.bookingStatus == BookingStatus.CONFIRMED.value || it.bookingStatus == BookingStatus.COMPLETED.value
    }
    val totalSales = activeSales.sumOf { it.totalAmount }
    val outstanding = activeSales.sumOf { it.remainingBalance }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Total Bookings", "${bookings.size}", branch.branchName, modifier = Modifier.weight(1f))
                KpiMetricCard("To Verify", "$pendingVerify", "₱500 Receipts", CafeAmber, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Confirmed", "$confirmed", "$upcoming upcoming", CafeSageGreen, modifier = Modifier.weight(1f))
                KpiMetricCard("Pending Pay", "$pendingPay", "$completed completed", CafeGold, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Total Sales", CafeFormatters.formatPeso(totalSales), "Confirmed + Done", CafeSageGreen, modifier = Modifier.weight(1f))
                KpiMetricCard("Balances Due", CafeFormatters.formatPeso(outstanding), "Remaining", CafeTerracotta, modifier = Modifier.weight(1f))
            }
        }

        if (pendingVerify > 0) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenPayments),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Payment, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("$pendingVerify Downpayment Proof(s) Waiting", fontWeight = FontWeight.Bold)
                            Text("Tap to inspect receipts and confirm bookings.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Branch Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenBookings) { Text("View Bookings") }
            }
        }

        if (notifications.isEmpty()) {
            item {
                Text("No branch alerts yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(notifications.take(8), key = { it.id }) { notif ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { if (!notif.isRead) onMarkNotificationRead(notif.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    )
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(notif.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchBookingsTab(
    bookings: List<Booking>,
    onInspectBooking: (Booking) -> Unit
) {
    val filters = listOf("All", "Pending Payment", "Payment Verification", "Confirmed", "Completed", "Cancelled")
    var selected by remember { mutableStateOf("All") }
    val filtered = if (selected == "All") bookings else bookings.filter { it.bookingStatus == selected }

    Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { f ->
                FilterChip(selected = selected == f, onClick = { selected = f }, label = { Text(f) })
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text("No bookings in $selected.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(filtered, key = { it.id }) { bk ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onInspectBooking(bk) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(bk.bookingReference, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                BookingStatusPill(bk.bookingStatus)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("${bk.customerName} • ${bk.contactNumber}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("${bk.packageName} • ${bk.eventDate} (${bk.eventTime})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                PaymentStatusPill(bk.paymentStatus)
                                Text("Bal: ${CafeFormatters.formatPeso(bk.remainingBalance)}", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchPaymentsTab(
    payments: List<PaymentRecord>,
    bookings: List<Booking>,
    isBusy: Boolean,
    onVerifyPayment: (PaymentRecord, Booking, Boolean, String) -> Unit
) {
    var rejectingPayment by remember { mutableStateOf<Pair<PaymentRecord, Booking>?>(null) }
    var rejectionReason by remember { mutableStateOf("") }

    val sorted = payments.sortedBy {
        when (it.paymentStatus) {
            PaymentStatus.PENDING_VERIFICATION.value -> 0
            PaymentStatus.REJECTED.value -> 1
            else -> 2
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (sorted.isEmpty()) {
            item { Text("No downpayment submissions for this branch yet.") }
        } else {
            items(sorted, key = { it.id }) { pay ->
                val booking = bookings.firstOrNull { it.id == pay.bookingId }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(pay.bookingReference, fontWeight = FontWeight.Bold)
                            PaymentStatusPill(pay.paymentStatus)
                        }
                        Text("${pay.customerName} • ${pay.paymentMethod} • Ref: ${pay.transactionReference}", style = MaterialTheme.typography.bodyMedium)
                        Text("Amount: ${CafeFormatters.formatPeso(pay.amount)} • ${CafeFormatters.formatTimestamp(pay.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (pay.receiptImageData.isNotBlank()) {
                            ReceiptImagePreview(pay.receiptImageData)
                        }
                        if (pay.paymentStatus == PaymentStatus.PENDING_VERIFICATION.value && booking != null) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onVerifyPayment(pay, booking, true, "") },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("verify_payment_${pay.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = CafeSageGreen)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Verify & Confirm")
                                }
                                OutlinedButton(
                                    onClick = {
                                        rejectionReason = ""
                                        rejectingPayment = pay to booking
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    border = BorderStroke(1.dp, CafeTerracotta)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, tint = CafeTerracotta, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reject", color = CafeTerracotta)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (rejectingPayment != null) {
        AlertDialog(
            onDismissRequest = { rejectingPayment = null },
            title = { Text("Reject Payment Proof") },
            text = {
                OutlinedTextField(
                    value = rejectionReason,
                    onValueChange = { rejectionReason = it },
                    label = { Text("Reason for rejection") },
                    placeholder = { Text("e.g. Reference number not found in GCash") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val (p, b) = rejectingPayment!!
                    rejectingPayment = null
                    onVerifyPayment(p, b, false, rejectionReason.ifBlank { "Invalid or unverified payment proof." })
                }) { Text("Reject Payment") }
            },
            dismissButton = {
                TextButton(onClick = { rejectingPayment = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BranchPackagesTab(
    packages: List<EventPackage>,
    onEdit: (EventPackage) -> Unit,
    onToggleAvailable: (EventPackage) -> Unit,
    onDelete: (EventPackage) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(packages, key = { it.packageId }) { pkg ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(pkg.packageName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${CafeFormatters.formatPeso(pkg.price)} • ${pkg.guestCapacity} guests", style = MaterialTheme.typography.bodySmall, color = CafeGold)
                        }
                        Switch(checked = pkg.isAvailable, onCheckedChange = { onToggleAvailable(pkg) })
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(pkg.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onEdit(pkg) }, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = { onDelete(pkg) },
                            modifier = Modifier.height(48.dp),
                            border = BorderStroke(1.dp, CafeTerracotta)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = CafeTerracotta, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", color = CafeTerracotta)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchCalendarTab(
    branch: Branch,
    bookings: List<Booking>,
    locks: List<ScheduleLock>,
    isBusy: Boolean,
    onToggleBlockedDate: (String) -> Unit
) {
    val upcomingDays = remember { buildUpcomingCalendarDays(35) }
    var selectedDate by remember { mutableStateOf(upcomingDays.first().isoDate) }
    val dayBookings = bookings.filter { it.eventDate == selectedDate && it.bookingStatus != BookingStatus.CANCELLED.value }
    val isSelectedBlocked = branch.blockedDates.contains(selectedDate)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CafeSectionCard(title = "Branch Schedule Calendar", icon = Icons.Filled.CalendarMonth) {
                Text(
                    text = "Select a date to inspect bookings or block/unblock availability for ${branch.branchName}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(upcomingDays, key = { it.isoDate }) { day ->
                        val blocked = branch.blockedDates.contains(day.isoDate)
                        val count = bookings.count { it.eventDate == day.isoDate && it.bookingStatus != BookingStatus.CANCELLED.value }
                        val selected = selectedDate == day.isoDate
                        Surface(
                            modifier = Modifier.width(68.dp).clickable { selectedDate = day.isoDate },
                            shape = MaterialTheme.shapes.medium,
                            color = when {
                                selected -> MaterialTheme.colorScheme.primary
                                blocked -> CafeTerracottaContainer
                                count > 0 -> CafeSageContainer
                                else -> MaterialTheme.colorScheme.background
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(day.monthLabel, style = MaterialTheme.typography.labelSmall, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(day.dayNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = if (blocked) "Blocked" else if (count > 0) "$count ev" else "Open",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) CafeGold else if (blocked) CafeTerracotta else CafeSageGreen
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onToggleBlockedDate(selectedDate) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelectedBlocked) CafeSageGreen else CafeTerracotta
                    )
                ) {
                    Text(if (isSelectedBlocked) "Unblock $selectedDate" else "Block Date $selectedDate")
                }
            }
        }

        item {
            Text(
                text = "Events on ${CafeFormatters.formatDateDisplay(selectedDate)} (${dayBookings.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (dayBookings.isEmpty()) {
            item {
                Text("No bookings scheduled for this date.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(dayBookings, key = { it.id }) { bk ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${bk.eventTime} • ${bk.bookingReference}", fontWeight = FontWeight.Bold)
                            BookingStatusPill(bk.bookingStatus)
                        }
                        Text("${bk.customerName} — ${bk.packageName} (${bk.guestCount} guests)", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun BranchReportsAndSettingsTab(
    branch: Branch,
    bookings: List<Booking>,
    payments: List<PaymentRecord>,
    auditLogs: List<AuditLog>,
    role: UserRole,
    isBusy: Boolean,
    onUpdateBranchSettings: (Branch, Boolean, String, List<String>) -> Unit,
    onSwitchPortal: (AppPortal) -> Unit
) {
    val context = LocalContext.current
    var isActive by remember(branch.branchId, branch.isActive) { mutableStateOf(branch.isActive) }
    var hours by remember(branch.branchId, branch.operatingHours) { mutableStateOf(branch.operatingHours) }

    val verifiedDownpayments = payments.filter { it.paymentStatus == PaymentStatus.VERIFIED.value }.sumOf { it.amount }
    val confirmedBookings = bookings.filter { it.bookingStatus == BookingStatus.CONFIRMED.value || it.bookingStatus == BookingStatus.COMPLETED.value }
    val grossConfirmed = confirmedBookings.sumOf { it.totalAmount }
    val remaining = confirmedBookings.sumOf { it.remainingBalance }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CafeSectionCard(title = "${branch.branchName} Sales Report", icon = Icons.Filled.Assessment) {
                KeyValueRow("Confirmed & Completed Bookings", "${confirmedBookings.size}")
                KeyValueRow("Gross Confirmed Sales", CafeFormatters.formatPeso(grossConfirmed), boldValue = true)
                KeyValueRow("Downpayments Verified", CafeFormatters.formatPeso(verifiedDownpayments))
                KeyValueRow("Remaining Collectibles", CafeFormatters.formatPeso(remaining))
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("Reference,Customer,Package,EventDate,Total,Downpayment,Balance,PaymentStatus,BookingStatus")
                            bookings.forEach { b ->
                                appendLine("${b.bookingReference},\"${b.customerName}\",\"${b.packageName}\",${b.eventDate},${b.totalAmount},${b.downpaymentPaid},${b.remainingBalance},${b.paymentStatus},${b.bookingStatus}")
                            }
                        }
                        CafeFormatters.shareTextReport(context, "${branch.branchName} Branch Report", csv, "${branch.branchId}_report.csv")
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export Branch Report (CSV)")
                }
            }
        }

        item {
            CafeSectionCard(title = "Branch Availability & Hours", icon = Icons.Filled.Settings) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Branch Accepting Bookings", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it },
                    label = { Text("Operating Hours") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onUpdateBranchSettings(branch, isActive, hours, branch.blockedDates) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Branch Settings")
                }
                if (role == UserRole.MANAGEMENT || role == UserRole.SUPER_ADMIN) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onSwitchPortal(AppPortal.MANAGEMENT) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Open Owner Management Dashboard")
                    }
                }
            }
        }

        if (auditLogs.isNotEmpty()) {
            item {
                CafeSectionCard(title = "Recent Branch Activity Logs") {
                    auditLogs.take(10).forEach { log ->
                        Text("${log.action} • ${log.actorName}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text("${log.details} (${CafeFormatters.formatTimestamp(log.createdAt)})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBookingDetailDialog(
    booking: Booking,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onUpdateStatus: (BookingStatus) -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${booking.bookingReference} (${booking.branchName})") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KeyValueRow("Customer", booking.customerName)
                KeyValueRow("Phone", booking.contactNumber)
                KeyValueRow("Email", booking.email)
                KeyValueRow("Package", booking.packageName)
                KeyValueRow("Event", "${booking.eventType} • ${booking.eventDate} ${booking.eventTime}")
                KeyValueRow("Guests", "${booking.guestCount}")
                KeyValueRow("Total", CafeFormatters.formatPeso(booking.totalAmount))
                KeyValueRow("Downpayment", CafeFormatters.formatPeso(booking.downpaymentPaid))
                KeyValueRow("Balance", CafeFormatters.formatPeso(booking.remainingBalance))
                KeyValueRow("Status", booking.bookingStatus)
                if (booking.specialRequests.isNotBlank()) {
                    KeyValueRow("Requests", booking.specialRequests)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${booking.contactNumber}")))
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Phone, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Call Customer")
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (booking.bookingStatus == BookingStatus.CONFIRMED.value) {
                    Button(onClick = { onUpdateStatus(BookingStatus.COMPLETED) }, enabled = !isBusy) {
                        Text("Mark Completed")
                    }
                } else if (booking.bookingStatus != BookingStatus.CANCELLED.value && booking.bookingStatus != BookingStatus.COMPLETED.value) {
                    OutlinedButton(onClick = { onUpdateStatus(BookingStatus.CANCELLED) }, enabled = !isBusy) {
                        Text("Cancel", color = CafeTerracotta)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PackageEditorDialog(
    initial: EventPackage,
    isNew: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (EventPackage) -> Unit
) {
    var name by remember { mutableStateOf(initial.packageName) }
    var description by remember { mutableStateOf(initial.description) }
    var priceText by remember { mutableStateOf(initial.price.toInt().toString()) }
    var capacityText by remember { mutableStateOf(initial.guestCapacity.toString()) }
    var extraPriceText by remember { mutableStateOf(initial.extraGuestPrice.toInt().toString()) }
    var inclusionsText by remember { mutableStateOf(initial.inclusions.joinToString("\n")) }
    var venueText by remember { mutableStateOf(initial.venueInclusions.joinToString("\n")) }
    var amenitiesText by remember { mutableStateOf(initial.amenities.joinToString("\n")) }
    var termsText by remember { mutableStateOf(initial.termsAndConditions) }
    var imageKey by remember { mutableStateOf(initial.imageKey) }
    var exclusiveSchedule by remember { mutableStateOf(initial.exclusiveSchedule) }
    var localErr by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "New Branch Package" else "Edit Package") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Package Name *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price (₱) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = capacityText,
                        onValueChange = { capacityText = it },
                        label = { Text("Guests *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = extraPriceText,
                    onValueChange = { extraPriceText = it },
                    label = { Text("Extra Guest Price (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = inclusionsText, onValueChange = { inclusionsText = it }, label = { Text("Food Inclusions (1 per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = venueText, onValueChange = { venueText = it }, label = { Text("Venue Inclusions (1 per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amenitiesText, onValueChange = { amenitiesText = it }, label = { Text("Amenities (1 per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = termsText, onValueChange = { termsText = it }, label = { Text("Terms & Conditions") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Text("Photo Theme", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val photoOptions = listOf(
                        "event_package" to "Event",
                        "branch_venue" to "Venue",
                        "welcome_cafe" to "Cafe",
                        "corporate_event" to "Corporate",
                        "pkg_bilao_3_999" to "3 Bilao",
                        "pkg_trays_5_1799" to "5 Trays",
                        "pkg_trays_6_2199" to "6 Trays",
                        "pkg_trays_7_2699" to "7 Trays",
                        "pkg_trays_8_2999" to "8 Trays",
                        "pkg_trays_10_2999" to "10 Trays (₱2999)",
                        "pkg_bilao_6_3499" to "6 Bilao",
                        "pkg_trays_10_3500" to "10 Trays (₱3500)",
                        "pkg_letchon_belly_3999" to "Letchon Belly + 5",
                        "pkg_bilao_8_4499" to "8 Bilao",
                        "pkg_xl_trays_5799" to "XL Trays (50p)",
                        "pkg_trays_15_cake_6500" to "15 Trays + Cake",
                        "pkg_food_trays_6_7199" to "6 Food Trays",
                        "pkg_bilao_12_8500" to "12 Bilao",
                        "pkg_xl_letchon_9999" to "8kg Letchon + XL",
                        "pkg_letchon_buo_16_14999" to "Letchon Buo + 16",
                        "pkg_letchon_buo_32_24999" to "Letchon Buo + 32"
                    )
                    items(photoOptions) { (key, label) ->
                        FilterChip(selected = imageKey == key, onClick = { imageKey = key }, label = { Text(label) })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Exclusive Schedule Lock", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = exclusiveSchedule, onCheckedChange = { exclusiveSchedule = it })
                }
                if (localErr != null) {
                    Text(localErr!!, color = CafeTerracotta, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    val cap = capacityText.toIntOrNull() ?: 0
                    val extra = extraPriceText.toDoubleOrNull() ?: 0.0
                    if (name.trim().length < 2) {
                        localErr = "Enter a valid package name."
                    } else if (price < 500.0) {
                        localErr = "Minimum package price is ₱500."
                    } else if (cap < 1) {
                        localErr = "Guest capacity must be at least 1."
                    } else {
                        onSave(
                            initial.copy(
                                packageName = name.trim(),
                                description = description.trim(),
                                price = price,
                                guestCapacity = cap,
                                extraGuestPrice = extra,
                                inclusions = inclusionsText.lines().map { it.trim() }.filter { it.isNotBlank() },
                                venueInclusions = venueText.lines().map { it.trim() }.filter { it.isNotBlank() },
                                amenities = amenitiesText.lines().map { it.trim() }.filter { it.isNotBlank() },
                                termsAndConditions = termsText.trim(),
                                imageKey = imageKey,
                                exclusiveSchedule = exclusiveSchedule
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
