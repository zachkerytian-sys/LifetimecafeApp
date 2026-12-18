package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.CafeConstants
import com.example.data.CafeRepository
import com.example.data.UiState
import com.example.ui.screens.BookingDetailsScreen
import com.example.ui.screens.BranchAdminPortalScreen
import com.example.ui.screens.BranchPackagesScreen
import com.example.ui.screens.BranchSelectionScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.CustomerNotificationsScreen
import com.example.ui.screens.CustomerProfileScreen
import com.example.ui.screens.EditBookingScreen
import com.example.ui.screens.EventBookingFormScreen
import com.example.ui.screens.ManagementPortalScreen
import com.example.ui.screens.MyBookingsScreen
import com.example.ui.screens.PackageDetailScreen
import com.example.ui.screens.PaymentSubmissionScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.LifetimeCafeTheme
import com.example.viewmodel.AppPortal
import com.example.viewmodel.LifetimeCafeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object CustomerRoutes {
    const val HOME = "customer_home"
    const val BRANCHES = "customer_branches"
    const val MY_BOOKINGS = "customer_my_bookings"
    const val NOTIFICATIONS = "customer_notifications"
    const val PROFILE = "customer_profile"
    const val BRANCH_PACKAGES = "customer_branch_packages"
    const val PACKAGE_DETAIL = "customer_package_detail"
    const val BOOKING_FORM = "customer_booking_form"
    const val PAYMENT = "customer_payment"
    const val BOOKING_DETAIL = "customer_booking_detail"
    const val EDIT_BOOKING = "customer_edit_booking"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LifetimeCafeTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        WelcomeAuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser */ })
    } else {
        key(user.uid) {
            AuthenticatedLifetimeCafeApp(currentUserId = user.uid)
        }
    }
}

@Composable
fun AuthenticatedLifetimeCafeApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LifetimeCafeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LifetimeCafeViewModel(CafeRepository(db), currentUserId)
            }
        }
    )

    val activePortal by viewModel.activePortal.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val branchesState by viewModel.branches.collectAsStateWithLifecycle()
    val selectedBranchId by viewModel.selectedBranchId.collectAsStateWithLifecycle()
    val adminSelectedBranchId by viewModel.adminSelectedBranchId.collectAsStateWithLifecycle()
    val selectedPackageId by viewModel.selectedPackageId.collectAsStateWithLifecycle()
    val selectedBookingId by viewModel.selectedBookingId.collectAsStateWithLifecycle()
    val branchPackagesState by viewModel.selectedBranchPackages.collectAsStateWithLifecycle()
    val branchLocksState by viewModel.selectedBranchLocks.collectAsStateWithLifecycle()
    val customerBookingsState by viewModel.customerBookings.collectAsStateWithLifecycle()
    val customerPaymentsState by viewModel.customerPayments.collectAsStateWithLifecycle()
    val customerNotificationsState by viewModel.customerNotifications.collectAsStateWithLifecycle()
    val bookingModsState by viewModel.selectedBookingModifications.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val userProfile = (userProfileState as? UiState.Success)?.data
    val branches = (branchesState as? UiState.Success)?.data ?: CafeConstants.CANONICAL_BRANCHES

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { rootPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(rootPadding)
        ) {
            when (activePortal) {
                AppPortal.CUSTOMER -> {
                    CustomerPortalNavHost(
                        viewModel = viewModel,
                        userProfile = userProfile,
                        branchesState = branchesState,
                        branches = branches,
                        selectedBranchId = selectedBranchId,
                        selectedPackageId = selectedPackageId,
                        selectedBookingId = selectedBookingId,
                        branchPackagesState = branchPackagesState,
                        branchLocksState = branchLocksState,
                        customerBookingsState = customerBookingsState,
                        customerPaymentsState = customerPaymentsState,
                        customerNotificationsState = customerNotificationsState,
                        bookingModsState = bookingModsState,
                        isBusy = isBusy,
                        onSignOut = {
                            signOut(credentialManager, scope)
                        }
                    )
                }

                AppPortal.BRANCH_ADMIN -> {
                    BackHandler { viewModel.selectPortal(AppPortal.CUSTOMER) }
                    val adminBookings by viewModel.adminBranchBookings.collectAsStateWithLifecycle()
                    val adminPayments by viewModel.adminBranchPayments.collectAsStateWithLifecycle()
                    val adminPackages by viewModel.adminBranchPackages.collectAsStateWithLifecycle()
                    val adminLocks by viewModel.adminBranchLocks.collectAsStateWithLifecycle()
                    val adminNotifications by viewModel.adminBranchNotifications.collectAsStateWithLifecycle()
                    val adminAuditLogs by viewModel.adminBranchAuditLogs.collectAsStateWithLifecycle()

                    BranchAdminPortalScreen(
                        userProfile = userProfile,
                        branches = branches,
                        selectedAdminBranchId = adminSelectedBranchId,
                        bookingsState = adminBookings,
                        paymentsState = adminPayments,
                        packagesState = adminPackages,
                        locksState = adminLocks,
                        notificationsState = adminNotifications,
                        auditLogsState = adminAuditLogs,
                        isBusy = isBusy,
                        onSelectBranch = { viewModel.selectAdminBranch(it) },
                        onVerifyPayment = { p, b, ok, reason -> viewModel.verifyPayment(p, b, ok, reason) },
                        onUpdateBookingStatus = { b, status -> viewModel.updateBookingStatusByAdmin(b, status) },
                        onSavePackage = { pkg, isNew, done -> viewModel.savePackage(pkg, isNew, done) },
                        onDeletePackage = { pkg -> viewModel.deletePackage(pkg) },
                        onUpdateBranchSettings = { br, active, hrs, blocked ->
                            viewModel.updateBranchSettings(br, active, hrs, blocked)
                        },
                        onMarkNotificationRead = { viewModel.markNotificationRead(it) },
                        onSwitchPortal = { viewModel.selectPortal(it) }
                    )
                }

                AppPortal.MANAGEMENT -> {
                    BackHandler { viewModel.selectPortal(AppPortal.CUSTOMER) }
                    val allBookings by viewModel.allBookingsManagement.collectAsStateWithLifecycle()
                    val allPayments by viewModel.allPaymentsManagement.collectAsStateWithLifecycle()
                    val allUsers by viewModel.allUsersManagement.collectAsStateWithLifecycle()
                    val allAuditLogs by viewModel.allAuditLogsManagement.collectAsStateWithLifecycle()

                    ManagementPortalScreen(
                        branches = branches,
                        allBookingsState = allBookings,
                        allPaymentsState = allPayments,
                        allUsersState = allUsers,
                        allAuditLogsState = allAuditLogs,
                        isBusy = isBusy,
                        onInspectBranchAdmin = { branchId ->
                            viewModel.selectAdminBranch(branchId)
                            viewModel.selectPortal(AppPortal.BRANCH_ADMIN)
                        },
                        onVerifyPayment = { p, b, ok, reason -> viewModel.verifyPayment(p, b, ok, reason) },
                        onUpdateUserRole = { uid, role, branchId ->
                            viewModel.updateUserRoleAndBranch(uid, role, branchId)
                        },
                        onSwitchPortal = { viewModel.selectPortal(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerPortalNavHost(
    viewModel: LifetimeCafeViewModel,
    userProfile: com.example.data.UserProfile?,
    branchesState: UiState<List<com.example.data.Branch>>,
    branches: List<com.example.data.Branch>,
    selectedBranchId: String,
    selectedPackageId: String?,
    selectedBookingId: String?,
    branchPackagesState: UiState<List<com.example.data.EventPackage>>,
    branchLocksState: UiState<List<com.example.data.ScheduleLock>>,
    customerBookingsState: UiState<List<com.example.data.Booking>>,
    customerPaymentsState: UiState<List<com.example.data.PaymentRecord>>,
    customerNotificationsState: UiState<List<com.example.data.AppNotification>>,
    bookingModsState: UiState<List<com.example.data.BookingModification>>,
    isBusy: Boolean,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Draft selections passed cleanly from PackageDetailScreen -> EventBookingFormScreen
    var draftGuestCount by remember { mutableIntStateOf(20) }
    var draftAddOns by remember { mutableStateOf<List<String>>(emptyList()) }
    var draftTotalAmount by remember { mutableDoubleStateOf(5000.0) }

    val topLevelRoutes = setOf(
        CustomerRoutes.HOME,
        CustomerRoutes.BRANCHES,
        CustomerRoutes.MY_BOOKINGS,
        CustomerRoutes.NOTIFICATIONS,
        CustomerRoutes.PROFILE
    )

    val unreadCount = ((customerNotificationsState as? UiState.Success)?.data ?: emptyList())
        .count { !it.isRead }

    val selectedBranch = branches.firstOrNull { it.branchId == selectedBranchId } ?: branches.first()
    val branchPackages = (branchPackagesState as? UiState.Success)?.data ?: emptyList()
    val selectedPackage = branchPackages.firstOrNull { it.packageId == selectedPackageId } ?: branchPackages.firstOrNull()
    val bookings = (customerBookingsState as? UiState.Success)?.data ?: emptyList()
    val payments = (customerPaymentsState as? UiState.Success)?.data ?: emptyList()
    val selectedBooking = bookings.firstOrNull { it.id == selectedBookingId }

    Scaffold(
        bottomBar = {
            if (currentRoute in topLevelRoutes) {
                NavigationBar {
                    val items = listOf(
                        Triple(CustomerRoutes.HOME, "Home", Icons.Filled.Home),
                        Triple(CustomerRoutes.BRANCHES, "Branches", Icons.Filled.Storefront),
                        Triple(CustomerRoutes.MY_BOOKINGS, "Bookings", Icons.Filled.CalendarMonth),
                        Triple(CustomerRoutes.NOTIFICATIONS, "Alerts", Icons.Filled.Notifications),
                        Triple(CustomerRoutes.PROFILE, "Profile", Icons.Filled.Person)
                    )
                    items.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (route == CustomerRoutes.NOTIFICATIONS && unreadCount > 0) {
                                    BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                        Icon(icon, contentDescription = label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = label)
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = CustomerRoutes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(CustomerRoutes.HOME) {
                CustomerHomeScreen(
                    userProfile = userProfile,
                    branchesState = branchesState,
                    bookingsState = customerBookingsState,
                    onExploreBranches = {
                        navController.navigate(CustomerRoutes.BRANCHES)
                    },
                    onSelectBranch = { branch ->
                        viewModel.selectBranch(branch.branchId)
                        navController.navigate(CustomerRoutes.BRANCH_PACKAGES)
                    },
                    onOpenBooking = { booking ->
                        viewModel.selectBranch(booking.branchId)
                        viewModel.selectBooking(booking.id)
                        navController.navigate(CustomerRoutes.BOOKING_DETAIL)
                    },
                    onOpenMyBookings = {
                        navController.navigate(CustomerRoutes.MY_BOOKINGS)
                    }
                )
            }

            composable(CustomerRoutes.BRANCHES) {
                BranchSelectionScreen(
                    branchesState = branchesState,
                    onSelectBranch = { branch ->
                        viewModel.selectBranch(branch.branchId)
                        navController.navigate(CustomerRoutes.BRANCH_PACKAGES)
                    }
                )
            }

            composable(CustomerRoutes.BRANCH_PACKAGES) {
                BranchPackagesScreen(
                    branch = selectedBranch,
                    packagesState = branchPackagesState,
                    onBack = { navController.popBackStack() },
                    onSelectPackage = { pkg ->
                        viewModel.selectPackage(pkg.packageId)
                        navController.navigate(CustomerRoutes.PACKAGE_DETAIL)
                    }
                )
            }

            composable(CustomerRoutes.PACKAGE_DETAIL) {
                if (selectedPackage != null) {
                    PackageDetailScreen(
                        branch = selectedBranch,
                        pkg = selectedPackage,
                        onBack = { navController.popBackStack() },
                        onProceedToBook = { guests, addOns, total ->
                            draftGuestCount = guests
                            draftAddOns = addOns
                            draftTotalAmount = total
                            navController.navigate(CustomerRoutes.BOOKING_FORM)
                        }
                    )
                }
            }

            composable(CustomerRoutes.BOOKING_FORM) {
                if (selectedPackage != null) {
                    val activeLocks = (branchLocksState as? UiState.Success)?.data ?: emptyList()
                    EventBookingFormScreen(
                        branch = selectedBranch,
                        pkg = selectedPackage,
                        userProfile = userProfile,
                        initialGuestCount = draftGuestCount,
                        initialSelectedAddOns = draftAddOns,
                        initialTotal = draftTotalAmount,
                        activeLocks = activeLocks,
                        isBusy = isBusy,
                        onBack = { navController.popBackStack() },
                        onCreateBooking = { cName, cPhone, cEmail, eType, eDate, eTime, gCount, addOns, total, req ->
                            viewModel.createBooking(
                                branch = selectedBranch,
                                pkg = selectedPackage,
                                customerName = cName,
                                contactNumber = cPhone,
                                email = cEmail,
                                eventType = eType,
                                eventDate = eDate,
                                eventTime = eTime,
                                guestCount = gCount,
                                selectedAddOns = addOns,
                                totalAmount = total,
                                specialRequests = req,
                                onCreated = {
                                    navController.navigate(CustomerRoutes.PAYMENT) {
                                        popUpTo(CustomerRoutes.HOME)
                                    }
                                }
                            )
                        }
                    )
                }
            }

            composable(CustomerRoutes.PAYMENT) {
                if (selectedBooking != null) {
                    PaymentSubmissionScreen(
                        booking = selectedBooking,
                        isBusy = isBusy,
                        onBack = { navController.popBackStack() },
                        onSubmitPayment = { method, ref, img ->
                            viewModel.submitDownpayment(
                                booking = selectedBooking,
                                paymentMethod = method,
                                transactionReference = ref,
                                receiptImageData = img,
                                onSubmitted = {
                                    navController.navigate(CustomerRoutes.BOOKING_DETAIL) {
                                        popUpTo(CustomerRoutes.MY_BOOKINGS)
                                    }
                                }
                            )
                        }
                    )
                }
            }

            composable(CustomerRoutes.MY_BOOKINGS) {
                MyBookingsScreen(
                    bookingsState = customerBookingsState,
                    onOpenBooking = { booking ->
                        viewModel.selectBranch(booking.branchId)
                        viewModel.selectBooking(booking.id)
                        navController.navigate(CustomerRoutes.BOOKING_DETAIL)
                    }
                )
            }

            composable(CustomerRoutes.BOOKING_DETAIL) {
                if (selectedBooking != null) {
                    val bookingBranch = branches.firstOrNull { it.branchId == selectedBooking.branchId }
                    BookingDetailsScreen(
                        booking = selectedBooking,
                        branch = bookingBranch,
                        payments = payments,
                        modificationsState = bookingModsState,
                        isBusy = isBusy,
                        onBack = { navController.popBackStack() },
                        onPayNow = { navController.navigate(CustomerRoutes.PAYMENT) },
                        onEditBooking = {
                            viewModel.selectBranch(selectedBooking.branchId)
                            navController.navigate(CustomerRoutes.EDIT_BOOKING)
                        },
                        onCancelBooking = {
                            viewModel.cancelBooking(selectedBooking) {
                                navController.popBackStack()
                            }
                        }
                    )
                }
            }

            composable(CustomerRoutes.EDIT_BOOKING) {
                if (selectedBooking != null) {
                    val bookingBranch = branches.firstOrNull { it.branchId == selectedBooking.branchId } ?: selectedBranch
                    val activeLocks = (branchLocksState as? UiState.Success)?.data ?: emptyList()
                    EditBookingScreen(
                        booking = selectedBooking,
                        branch = bookingBranch,
                        branchPackages = branchPackages,
                        activeLocks = activeLocks,
                        isBusy = isBusy,
                        onBack = { navController.popBackStack() },
                        onSaveEdit = { newPkg, newDate, newTime, newGuests, newAddOns, newTotal, newReq ->
                            viewModel.editBooking(
                                original = selectedBooking,
                                branch = bookingBranch,
                                newPackage = newPkg,
                                newDate = newDate,
                                newTime = newTime,
                                newGuestCount = newGuests,
                                newSelectedAddOns = newAddOns,
                                newTotalAmount = newTotal,
                                newSpecialRequests = newReq,
                                onSuccess = { navController.popBackStack() }
                            )
                        }
                    )
                }
            }

            composable(CustomerRoutes.NOTIFICATIONS) {
                CustomerNotificationsScreen(
                    notificationsState = customerNotificationsState,
                    onMarkRead = { viewModel.markNotificationRead(it) }
                )
            }

            composable(CustomerRoutes.PROFILE) {
                CustomerProfileScreen(
                    userProfile = userProfile,
                    activePortal = AppPortal.CUSTOMER,
                    isBusy = isBusy,
                    onSaveProfile = { name, phone -> viewModel.updateOwnProfile(name, phone) },
                    onSwitchPortal = { viewModel.selectPortal(it) },
                    onSignOut = onSignOut
                )
            }
        }
    }
}
