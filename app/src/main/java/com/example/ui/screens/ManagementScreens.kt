package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.Branch
import com.example.data.CafeConstants
import com.example.data.CafeFormatters
import com.example.data.PaymentRecord
import com.example.data.PaymentStatus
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
import com.example.ui.theme.CafeSageGreen
import com.example.ui.theme.CafeTerracotta
import com.example.viewmodel.AppPortal
import java.util.Calendar

enum class ManagementTab(val label: String) {
    OVERVIEW("Overview"),
    BOOKINGS("All Orders"),
    PAYMENTS("Payments"),
    REPORTS("Reports"),
    GOVERNANCE("Admins")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagementPortalScreen(
    branches: List<Branch>,
    allBookingsState: UiState<List<Booking>>,
    allPaymentsState: UiState<List<PaymentRecord>>,
    allUsersState: UiState<List<UserProfile>>,
    allAuditLogsState: UiState<List<AuditLog>>,
    isBusy: Boolean,
    onInspectBranchAdmin: (String) -> Unit,
    onVerifyPayment: (PaymentRecord, Booking, Boolean, String) -> Unit,
    onUpdateUserRole: (String, UserRole, String) -> Unit,
    onSwitchPortal: (AppPortal) -> Unit
) {
    var activeTab by remember { mutableStateOf(ManagementTab.OVERVIEW) }

    val allBookings = (allBookingsState as? UiState.Success)?.data ?: emptyList()
    val allPayments = (allPaymentsState as? UiState.Success)?.data ?: emptyList()
    val allUsers = (allUsersState as? UiState.Success)?.data ?: emptyList()
    val allLogs = (allAuditLogsState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Owner & Management", style = MaterialTheme.typography.titleLarge)
                        Text("All 6 Lifetime Cafe Branches", style = MaterialTheme.typography.labelSmall, color = CafeGold)
                    }
                },
                actions = {
                    TextButton(onClick = { onSwitchPortal(AppPortal.CUSTOMER) }) {
                        Text("Customer App")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                ManagementTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        ManagementTab.OVERVIEW -> Icons.Filled.Dashboard
                        ManagementTab.BOOKINGS -> Icons.Filled.EventNote
                        ManagementTab.PAYMENTS -> Icons.Filled.Payment
                        ManagementTab.REPORTS -> Icons.Filled.Assessment
                        ManagementTab.GOVERNANCE -> Icons.Filled.ManageAccounts
                    }
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (activeTab) {
                ManagementTab.OVERVIEW -> ManagementOverviewTab(
                    branches = branches,
                    bookings = allBookings,
                    payments = allPayments,
                    onOpenBranch = onInspectBranchAdmin
                )
                ManagementTab.BOOKINGS -> ManagementAllBookingsTab(
                    branches = branches,
                    bookings = allBookings
                )
                ManagementTab.PAYMENTS -> ManagementPaymentsTab(
                    payments = allPayments,
                    bookings = allBookings,
                    isBusy = isBusy,
                    onVerifyPayment = onVerifyPayment
                )
                ManagementTab.REPORTS -> ManagementFinancialReportsTab(
                    branches = branches,
                    bookings = allBookings,
                    payments = allPayments
                )
                ManagementTab.GOVERNANCE -> ManagementGovernanceTab(
                    branches = branches,
                    users = allUsers,
                    auditLogs = allLogs,
                    isBusy = isBusy,
                    onUpdateUserRole = onUpdateUserRole
                )
            }
        }
    }
}

@Composable
private fun ManagementOverviewTab(
    branches: List<Branch>,
    bookings: List<Booking>,
    payments: List<PaymentRecord>,
    onOpenBranch: (String) -> Unit
) {
    val now = System.currentTimeMillis()
    val confirmedOrDone = bookings.filter {
        it.bookingStatus == BookingStatus.CONFIRMED.value || it.bookingStatus == BookingStatus.COMPLETED.value
    }
    val totalSales = confirmedOrDone.sumOf { it.totalAmount }
    val downpaymentsCollected = payments.filter { it.paymentStatus == PaymentStatus.VERIFIED.value }.sumOf { it.amount }
    val pendingVerifications = payments.count { it.paymentStatus == PaymentStatus.PENDING_VERIFICATION.value }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("All Bookings", "${bookings.size}", "Across 6 branches", modifier = Modifier.weight(1f))
                KpiMetricCard("Total Sales", CafeFormatters.formatPeso(totalSales), "Confirmed + Done", CafeSageGreen, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard("Downpayments", CafeFormatters.formatPeso(downpaymentsCollected), "Verified ₱500s", CafeGold, modifier = Modifier.weight(1f))
                KpiMetricCard("Pending Verify", "$pendingVerifications", "Awaiting admin", CafeAmber, modifier = Modifier.weight(1f))
            }
        }

        item {
            Text(
                text = "Six Branch Performance Cards",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(branches, key = { it.branchId }) { branch ->
            val bBookings = bookings.filter { it.branchId == branch.branchId }
            val bPending = bBookings.count {
                it.bookingStatus == BookingStatus.PENDING_PAYMENT.value ||
                    it.bookingStatus == BookingStatus.PAYMENT_VERIFICATION.value
            }
            val bConfirmed = bBookings.count { it.bookingStatus == BookingStatus.CONFIRMED.value }
            val bUpcoming = bBookings.count { it.eventEpochMillis >= now && it.bookingStatus == BookingStatus.CONFIRMED.value }
            val bSales = bBookings.filter {
                it.bookingStatus == BookingStatus.CONFIRMED.value || it.bookingStatus == BookingStatus.COMPLETED.value
            }.sumOf { it.totalAmount }
            val bPendingPay = bBookings.count { it.paymentStatus == PaymentStatus.UNPAID.value || it.paymentStatus == PaymentStatus.PENDING_VERIFICATION.value }

            Card(
                modifier = Modifier.fillMaxWidth().clickable { onOpenBranch(branch.branchId) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(branch.branchName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(CafeFormatters.formatPeso(bSales), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CafeSageGreen)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total: ${bBookings.size}", style = MaterialTheme.typography.bodySmall)
                        Text("Pending: $bPending", style = MaterialTheme.typography.bodySmall, color = CafeAmber)
                        Text("Confirmed: $bConfirmed", style = MaterialTheme.typography.bodySmall, color = CafeSageGreen)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Pending Pay: $bPendingPay", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Upcoming: $bUpcoming", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Text("Tap to inspect →", style = MaterialTheme.typography.labelSmall, color = CafeGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManagementAllBookingsTab(
    branches: List<Branch>,
    bookings: List<Booking>
) {
    var searchQuery by remember { mutableStateOf("") }
    var branchFilter by remember { mutableStateOf("all") }
    var statusFilter by remember { mutableStateOf("All") }
    var paymentFilter by remember { mutableStateOf("all") }

    val filtered = bookings.filter { b ->
        val matchesSearch = searchQuery.isBlank() ||
            b.customerName.contains(searchQuery, ignoreCase = true) ||
            b.bookingReference.contains(searchQuery, ignoreCase = true)
        val matchesBranch = branchFilter == "all" || b.branchId == branchFilter
        val matchesStatus = statusFilter == "All" || b.bookingStatus == statusFilter
        val matchesPay = paymentFilter == "all" || b.paymentStatus == paymentFilter
        matchesSearch && matchesBranch && matchesStatus && matchesPay
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("Search customer name or reference...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(selected = branchFilter == "all", onClick = { branchFilter = "all" }, label = { Text("All Branches") })
            }
            items(branches, key = { it.branchId }) { b ->
                FilterChip(selected = branchFilter == b.branchId, onClick = { branchFilter = b.branchId }, label = { Text(b.branchName) })
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("All", "Pending Payment", "Payment Verification", "Confirmed", "Completed", "Cancelled")) { s ->
                FilterChip(selected = statusFilter == s, onClick = { statusFilter = s }, label = { Text(s) })
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("${filtered.size} centralized booking(s)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(filtered, key = { it.id }) { b ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${b.bookingReference} • ${b.branchName}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            BookingStatusPill(b.bookingStatus)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${b.customerName} (${b.contactNumber})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("${b.packageName} • Event: ${b.eventDate} ${b.eventTime}", style = MaterialTheme.typography.bodySmall)
                        Text("Booked: ${CafeFormatters.formatTimestamp(b.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total: ${CafeFormatters.formatPeso(b.totalAmount)}", style = MaterialTheme.typography.labelMedium)
                            Text("Down: ${CafeFormatters.formatPeso(b.downpaymentPaid)}", style = MaterialTheme.typography.labelMedium, color = CafeSageGreen)
                            Text("Bal: ${CafeFormatters.formatPeso(b.remainingBalance)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(4.dp))
                        PaymentStatusPill(b.paymentStatus)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManagementPaymentsTab(
    payments: List<PaymentRecord>,
    bookings: List<Booking>,
    isBusy: Boolean,
    onVerifyPayment: (PaymentRecord, Booking, Boolean, String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (payments.isEmpty()) {
            item { Text("No payment transactions recorded yet.") }
        } else {
            items(payments, key = { it.id }) { pay ->
                val booking = bookings.firstOrNull { it.id == pay.bookingId }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${pay.bookingReference} • ${pay.branchName}", fontWeight = FontWeight.Bold)
                            PaymentStatusPill(pay.paymentStatus)
                        }
                        Text("${pay.customerName} • ${pay.paymentMethod} (${pay.transactionReference})", style = MaterialTheme.typography.bodyMedium)
                        Text("Amount: ${CafeFormatters.formatPeso(pay.amount)}", style = MaterialTheme.typography.bodySmall)
                        if (pay.receiptImageData.isNotBlank()) {
                            ReceiptImagePreview(pay.receiptImageData)
                        }
                        if (pay.paymentStatus == PaymentStatus.PENDING_VERIFICATION.value && booking != null) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onVerifyPayment(pay, booking, true, "") },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Approve ₱500") }
                                OutlinedButton(
                                    onClick = { onVerifyPayment(pay, booking, false, "Rejected by Management") },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Reject", color = CafeTerracotta) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ManagementFinancialReportsTab(
    branches: List<Branch>,
    bookings: List<Booking>,
    payments: List<PaymentRecord>
) {
    val context = LocalContext.current
    var period by remember { mutableStateOf("Monthly") }
    val periods = listOf("Daily", "Weekly", "Monthly", "Annual")

    val cutoffMillis = remember(period) {
        val cal = Calendar.getInstance()
        when (period) {
            "Daily" -> cal.add(Calendar.DAY_OF_YEAR, -1)
            "Weekly" -> cal.add(Calendar.DAY_OF_YEAR, -7)
            "Monthly" -> cal.add(Calendar.MONTH, -1)
            else -> cal.add(Calendar.YEAR, -1)
        }
        cal.timeInMillis
    }

    val activeBookings = bookings.filter {
        (it.bookingStatus == BookingStatus.CONFIRMED.value || it.bookingStatus == BookingStatus.COMPLETED.value) &&
            (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoffMillis
    }
    val periodSales = activeBookings.sumOf { it.totalAmount }
    val downpayments = payments.filter {
        it.paymentStatus == PaymentStatus.VERIFIED.value &&
            (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoffMillis
    }.sumOf { it.amount }
    val remaining = activeBookings.sumOf { it.remainingBalance }

    val branchTotals = branches.map { branch ->
        branch to activeBookings.filter { it.branchId == branch.branchId }.sumOf { it.totalAmount }
    }
    val maxBranchSale = branchTotals.maxOfOrNull { it.second }.takeIf { (it ?: 0.0) > 0 } ?: 1.0

    val topPackages = activeBookings.groupBy { it.packageName }
        .mapValues { (_, list) -> list.size to list.sumOf { it.totalAmount } }
        .entries.sortedByDescending { it.value.second }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(periods) { p ->
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p) })
                }
            }
        }

        item {
            CafeSectionCard(title = "$period Financial Summary", icon = Icons.Filled.Assessment) {
                KeyValueRow("Confirmed Bookings", "${activeBookings.size}")
                KeyValueRow("$period Gross Sales", CafeFormatters.formatPeso(periodSales), boldValue = true)
                KeyValueRow("Downpayments Collected", CafeFormatters.formatPeso(downpayments), boldValue = true)
                KeyValueRow("Remaining Balances", CafeFormatters.formatPeso(remaining))
            }
        }

        item {
            CafeSectionCard(title = "Sales per Branch") {
                branchTotals.forEach { (branch, amount) ->
                    val fraction = (amount / maxBranchSale).toFloat().coerceIn(0.02f, 1f)
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(branch.branchName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(CafeFormatters.formatPeso(amount), style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (amount == 0.0) 0f else fraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                        }
                    }
                }
            }
        }

        item {
            CafeSectionCard(title = "Package Performance") {
                if (topPackages.isEmpty()) {
                    Text("No confirmed package revenue in this period.", style = MaterialTheme.typography.bodySmall)
                } else {
                    topPackages.take(6).forEach { (pkgName, stats) ->
                        KeyValueRow("$pkgName (${stats.first}x)", CafeFormatters.formatPeso(stats.second))
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("BookingRef,Branch,Customer,Package,EventDate,Total,Downpayment,Balance,PaymentStatus,BookingStatus")
                            bookings.forEach { b ->
                                appendLine("${b.bookingReference},${b.branchName},\"${b.customerName}\",\"${b.packageName}\",${b.eventDate},${b.totalAmount},${b.downpaymentPaid},${b.remainingBalance},${b.paymentStatus},${b.bookingStatus}")
                            }
                        }
                        CafeFormatters.shareTextReport(context, "Lifetime Cafe Excel/CSV Report", csv, "lifetime_cafe_sales.csv")
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Excel (CSV)")
                }
                Button(
                    onClick = {
                        val summary = buildString {
                            appendLine("LIFETIME CAFE — $period MANAGEMENT REPORT")
                            appendLine("Gross Confirmed Sales: ${CafeFormatters.formatPeso(periodSales)}")
                            appendLine("Total Downpayments Collected: ${CafeFormatters.formatPeso(downpayments)}")
                            appendLine("Remaining Collectibles: ${CafeFormatters.formatPeso(remaining)}")
                            appendLine("\nBranch Breakdown:")
                            branchTotals.forEach { (br, amt) ->
                                appendLine("- ${br.branchName}: ${CafeFormatters.formatPeso(amt)}")
                            }
                        }
                        CafeFormatters.shareTextReport(context, "Lifetime Cafe $period PDF Summary", summary, "lifetime_cafe_summary.txt")
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Share PDF Summary")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManagementGovernanceTab(
    branches: List<Branch>,
    users: List<UserProfile>,
    auditLogs: List<AuditLog>,
    isBusy: Boolean,
    onUpdateUserRole: (String, UserRole, String) -> Unit
) {
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Admin Account Management (${users.size} users)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "Assign branch_admin accounts to a specific branch or promote management users.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(users, key = { it.uid }) { user ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { editingUser = user },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(user.fullName.ifBlank { user.email }, fontWeight = FontWeight.Bold)
                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = user.roleEnum().label + if (user.branchId.isNotBlank()) " • ${user.branchId}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = CafeGold
                        )
                    }
                    TextButton(onClick = { editingUser = user }) { Text("Manage") }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text("Centralized Audit Logs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        if (auditLogs.isEmpty()) {
            item { Text("No administrative audit logs yet.", style = MaterialTheme.typography.bodySmall) }
        } else {
            items(auditLogs.take(20), key = { it.id }) { log ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${log.action} (${log.branchId})", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text(log.details, style = MaterialTheme.typography.bodySmall)
                        Text("${log.actorName} • ${CafeFormatters.formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (editingUser != null) {
        var pickedRole by remember(editingUser) { mutableStateOf(editingUser!!.roleEnum()) }
        var pickedBranch by remember(editingUser) {
            mutableStateOf(editingUser!!.branchId.ifBlank { branches.first().branchId })
        }

        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text("Manage Access: ${editingUser!!.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Role", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(UserRole.CUSTOMER, UserRole.BRANCH_ADMIN, UserRole.MANAGEMENT).forEach { r ->
                            FilterChip(
                                selected = pickedRole == r,
                                onClick = { pickedRole = r },
                                label = { Text(r.label) }
                            )
                        }
                    }
                    if (pickedRole == UserRole.BRANCH_ADMIN) {
                        Text("Assigned Branch", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            branches.forEach { b ->
                                FilterChip(
                                    selected = pickedBranch == b.branchId,
                                    onClick = { pickedBranch = b.branchId },
                                    label = { Text(b.branchName) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        val target = editingUser!!
                        editingUser = null
                        onUpdateUserRole(target.uid, pickedRole, if (pickedRole == UserRole.BRANCH_ADMIN) pickedBranch else "")
                    }
                ) { Text("Save Role") }
            },
            dismissButton = {
                TextButton(onClick = { editingUser = null }) { Text("Cancel") }
            }
        )
    }
}
