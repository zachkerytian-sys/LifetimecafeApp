package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.Branch
import com.example.data.CafeConstants
import com.example.data.CafeFormatters
import com.example.data.EventPackage
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.BranchCard
import com.example.ui.components.CafeSectionCard
import com.example.ui.components.PackageCard
import com.example.ui.components.PaymentStatusPill
import com.example.ui.components.StatusPill
import com.example.ui.theme.CafeEspressoDeep
import com.example.ui.theme.CafeGold
import com.example.ui.theme.CafeSageContainer
import com.example.ui.theme.CafeSageGreen

@Composable
fun CustomerHomeScreen(
    userProfile: UserProfile?,
    branchesState: UiState<List<Branch>>,
    bookingsState: UiState<List<Booking>>,
    onExploreBranches: () -> Unit,
    onSelectBranch: (Branch) -> Unit,
    onOpenBooking: (Booking) -> Unit,
    onOpenMyBookings: () -> Unit
) {
    val branches = (branchesState as? UiState.Success)?.data ?: CafeConstants.CANONICAL_BRANCHES
    val bookings = (bookingsState as? UiState.Success)?.data ?: emptyList()
    val activeBooking = bookings.firstOrNull {
        it.bookingStatus != BookingStatus.CANCELLED.value && it.bookingStatus != BookingStatus.COMPLETED.value
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            // Editorial Cafe Hero
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_welcome_cafe),
                    contentDescription = "Lifetime Cafe celebration table",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.20f),
                                    CafeEspressoDeep.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Welcome back, ${userProfile?.fullName?.ifBlank { "Guest" } ?: "Guest"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CafeGold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Lifetime Cafe Events",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Make Every Celebration a Lifetime Memory.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                // Quick CTA Banner
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reserve Your Event",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choose one of our 6 Agusan & Davao branches. Mandatory ₱500 downpayment secures your slot.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = onExploreBranches,
                            modifier = Modifier.testTag("home_book_now_button")
                        ) {
                            Text("Book Now")
                        }
                    }
                }
            }
        }

        if (activeBooking != null) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your Active Reservation",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedButton(onClick = onOpenMyBookings) {
                            Text("All (${bookings.size})")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenBooking(activeBooking) },
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = activeBooking.bookingReference,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                BookingStatusPill(activeBooking.bookingStatus)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${activeBooking.packageName} • ${activeBooking.branchName}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${CafeFormatters.formatDateDisplay(activeBooking.eventDate)} at ${activeBooking.eventTime}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PaymentStatusPill(activeBooking.paymentStatus)
                                Text(
                                    text = "Total: ${CafeFormatters.formatPeso(activeBooking.totalAmount)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }

        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Our 6 Branches",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(onClick = onExploreBranches) {
                        Text("See All")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(branches, key = { it.branchId }) { branch ->
                    Card(
                        modifier = Modifier
                            .width(240.dp)
                            .clickable { onSelectBranch(branch) },
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column {
                            Image(
                                painter = painterResource(id = CafeFormatters.drawableForKey(branch.imageKey)),
                                contentDescription = branch.branchName,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = branch.branchName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusPill(
                                        text = if (branch.isActive) "Open" else "Closed",
                                        containerColor = if (branch.isActive) CafeSageContainer else MaterialTheme.colorScheme.errorContainer,
                                        contentColor = if (branch.isActive) CafeSageGreen else MaterialTheme.colorScheme.error
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = branch.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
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
fun BranchSelectionScreen(
    branchesState: UiState<List<Branch>>,
    onSelectBranch: (Branch) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Select a Lifetime Cafe Branch") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        when (branchesState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(branchesState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text(
                            text = "Choose your preferred branch to view branch-specific event packages, pricing, and calendar availability.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(branchesState.data, key = { it.branchId }) { branch ->
                        BranchCard(
                            branch = branch,
                            onViewPackages = { onSelectBranch(branch) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BranchPackagesScreen(
    branch: Branch,
    packagesState: UiState<List<EventPackage>>,
    onBack: () -> Unit,
    onSelectPackage: (EventPackage) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(branch.branchName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            branch.address,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        when (packagesState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(packagesState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        CafeSectionCard(title = "Branch Info", icon = Icons.Filled.Storefront) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(branch.address, style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${branch.contactNumber} • ${branch.operatingHours}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (packagesState.data.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Filled.Coffee, contentDescription = null, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("No packages configured for ${branch.branchName} yet.")
                                }
                            }
                        }
                    } else {
                        items(packagesState.data, key = { it.packageId }) { pkg ->
                            PackageCard(pkg = pkg, onSelect = { onSelectPackage(pkg) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PackageDetailScreen(
    branch: Branch,
    pkg: EventPackage,
    onBack: () -> Unit,
    onProceedToBook: (guestCount: Int, selectedAddOns: List<String>, estimatedTotal: Double) -> Unit
) {
    var guestCount by remember(pkg.packageId) { mutableIntStateOf(pkg.guestCapacity) }
    var selectedAddOns by remember(pkg.packageId) { mutableStateOf(setOf<String>()) }

    val extraGuests = (guestCount - pkg.guestCapacity).coerceAtLeast(0)
    val extraGuestTotal = if (pkg.flexibleGuests) extraGuests * pkg.extraGuestPrice else 0.0
    val addOnsTotal = pkg.addOns.filter { selectedAddOns.contains(it.name) }.sumOf { it.price }
    val estimatedTotal = pkg.price + extraGuestTotal + addOnsTotal

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Package Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Estimated Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = CafeFormatters.formatPeso(estimatedTotal),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("₱500 downpayment required", style = MaterialTheme.typography.labelSmall, color = CafeGold)
                    }
                    Button(
                        onClick = { onProceedToBook(guestCount, selectedAddOns.toList(), estimatedTotal) },
                        enabled = pkg.isAvailable && branch.isActive,
                        modifier = Modifier.height(48.dp).testTag("proceed_book_package_button")
                    ) {
                        Text("Select Date & Book")
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            val isFlyer = pkg.imageKey.startsWith("pkg_")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isFlyer) 400.dp else 210.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            ) {
                Image(
                    painter = painterResource(id = CafeFormatters.drawableForKey(pkg.imageKey)),
                    contentDescription = pkg.packageName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = if (isFlyer) ContentScale.Fit else ContentScale.Crop
                )
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column {
                    Text(
                        text = branch.branchName.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = CafeGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = pkg.packageName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = pkg.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Guest Count Configurator
                CafeSectionCard(title = "Guest Count", icon = Icons.Filled.Groups) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Base capacity: ${pkg.guestCapacity} guests",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (pkg.flexibleGuests) {
                                    "Extra guests: ${CafeFormatters.formatPeso(pkg.extraGuestPrice)} / head"
                                } else {
                                    "Fixed capacity package"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (guestCount > 5) guestCount -= 5 },
                                enabled = pkg.flexibleGuests && guestCount > 5
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease guests")
                            }
                            Text(
                                text = "$guestCount",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = { if (guestCount < 300) guestCount += 5 },
                                enabled = pkg.flexibleGuests && guestCount < 300
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase guests")
                            }
                        }
                    }
                }

                if (pkg.inclusions.isNotEmpty()) {
                    CafeSectionCard(title = "Food & Beverage Inclusions", icon = Icons.Filled.Restaurant) {
                        pkg.inclusions.forEach { item ->
                            BulletLine(item)
                        }
                    }
                }

                if (pkg.venueInclusions.isNotEmpty()) {
                    CafeSectionCard(title = "Venue Inclusions", icon = Icons.Filled.Celebration) {
                        pkg.venueInclusions.forEach { item ->
                            BulletLine(item)
                        }
                    }
                }

                if (pkg.amenities.isNotEmpty()) {
                    CafeSectionCard(title = "Event Amenities", icon = Icons.Filled.Event) {
                        pkg.amenities.forEach { item ->
                            BulletLine(item)
                        }
                    }
                }

                if (pkg.addOns.isNotEmpty()) {
                    CafeSectionCard(title = "Optional Add-Ons", icon = Icons.Filled.Add) {
                        pkg.addOns.forEach { addOn ->
                            val checked = selectedAddOns.contains(addOn.name)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedAddOns = if (checked) selectedAddOns - addOn.name else selectedAddOns + addOn.name
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedAddOns = if (isChecked) selectedAddOns + addOn.name else selectedAddOns - addOn.name
                                    }
                                )
                                Text(
                                    text = addOn.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "+${CafeFormatters.formatPeso(addOn.price)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (pkg.termsAndConditions.isNotBlank()) {
                    CafeSectionCard(title = "Terms & Modification Policy") {
                        Text(
                            text = pkg.termsAndConditions,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun BulletLine(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = CafeSageGreen,
            modifier = Modifier.size(16.dp).padding(top = 2.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}
