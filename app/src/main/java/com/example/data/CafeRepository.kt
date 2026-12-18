package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CafeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun currentActorName(): String {
        return auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.email?.substringBefore("@")
            ?: "Guest"
    }

    private fun <T> Flow<T>.guardFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> {
        return this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }
    }

    // --- BOOTSTRAP PROFILE & INITIAL BRANCH/PACKAGE CATALOG ---
    suspend fun ensureUserProfileAndCatalog(): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val email = auth.currentUser?.email ?: ""
        val displayName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").ifBlank { "Lifetime Guest" }
        val userDocPath = "users/$uid"

        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val profile = if (!snap.exists()) {
                val initialRole = if (email.equals(CafeConstants.BOOTSTRAPPED_OWNER_EMAIL, ignoreCase = true) &&
                    auth.currentUser?.isEmailVerified == true
                ) {
                    UserRole.SUPER_ADMIN.key
                } else {
                    UserRole.CUSTOMER.key
                }
                val payload = mapOf(
                    "uid" to uid,
                    "fullName" to displayName,
                    "email" to email,
                    "phone" to "",
                    "role" to initialRole,
                    "branchId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
                UserProfile(
                    uid = uid,
                    fullName = displayName,
                    email = email,
                    phone = "",
                    role = initialRole,
                    branchId = ""
                )
            } else {
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(uid = uid, fullName = displayName, email = email)
            }

            // Seed the 6 branches & starter packages idempotently if missing
            seedMissingBranchesAndPackages()
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocPath)
            Result.failure(e)
        }
    }

    private suspend fun seedMissingBranchesAndPackages() {
        try {
            val existingBranches = db.collection("branches").get().await().documents.map { it.id }.toSet()
            val missingBranches = CafeConstants.CANONICAL_BRANCHES.filter { !existingBranches.contains(it.branchId) }
            if (missingBranches.isNotEmpty()) {
                db.runBatch { batch ->
                    for (branch in missingBranches) {
                        val payload = mapOf(
                            "branchId" to branch.branchId,
                            "branchName" to branch.branchName,
                            "address" to branch.address,
                            "contactNumber" to branch.contactNumber,
                            "imageKey" to branch.imageKey,
                            "operatingHours" to branch.operatingHours,
                            "isActive" to branch.isActive,
                            "blockedDates" to emptyList<String>(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        batch.set(db.collection("branches").document(branch.branchId), payload)
                    }
                }.await()
            }

            val existingPackages = db.collection("packages").get().await().documents.map { it.id }.toSet()
            for (branch in CafeConstants.CANONICAL_BRANCHES) {
                val missingForBranch = CafeConstants.starterPackagesForBranch(branch)
                    .filter { !existingPackages.contains(it.packageId) }
                if (missingForBranch.isNotEmpty()) {
                    db.runBatch { batch ->
                        for (pkg in missingForBranch) {
                            val addOnMaps = pkg.addOns.map { mapOf("name" to it.name, "price" to it.price) }
                            val pkgPayload = mapOf(
                                "packageId" to pkg.packageId,
                                "branchId" to pkg.branchId,
                                "packageName" to pkg.packageName,
                                "description" to pkg.description,
                                "price" to pkg.price,
                                "guestCapacity" to pkg.guestCapacity,
                                "flexibleGuests" to pkg.flexibleGuests,
                                "extraGuestPrice" to pkg.extraGuestPrice,
                                "inclusions" to pkg.inclusions,
                                "venueInclusions" to pkg.venueInclusions,
                                "amenities" to pkg.amenities,
                                "addOns" to addOnMaps,
                                "termsAndConditions" to pkg.termsAndConditions,
                                "imageKey" to pkg.imageKey,
                                "isAvailable" to pkg.isAvailable,
                                "exclusiveSchedule" to pkg.exclusiveSchedule,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                            batch.set(db.collection("packages").document(pkg.packageId), pkgPayload)
                        }
                    }.await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("CafeRepo", "Non-fatal catalog seed check: ${e.message}")
        }
    }

    // --- USER OBSERVATION & MANAGEMENT ---
    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardFirestoreErrors(OperationType.GET, "users/$uid", uid)

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emit(
            db.collection("users")
                .snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(OperationType.LIST, "users", uid)
        )
    }.let { outer ->
        flow {
            outer.collect { inner -> inner.collect { emit(it) } }
        }
    }

    suspend fun updateOwnProfile(fullName: String, phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(fullName.trim().length in 1..100) { "Full name must be 1 to 100 characters." }
            require(phone.trim().length <= 30) { "Phone number is too long." }
            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to fullName.trim(),
                    "phone" to phone.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleAndBranch(
        targetUid: String,
        newRole: UserRole,
        branchId: String,
        actor: UserProfile
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val uid = requireUserId()
            val cleanBranch = if (newRole == UserRole.BRANCH_ADMIN) branchId else ""
            if (newRole == UserRole.BRANCH_ADMIN) {
                require(CafeConstants.CANONICAL_BRANCHES.any { it.branchId == cleanBranch }) {
                    "Select a valid branch for Branch Admin."
                }
            }
            db.collection("users").document(targetUid).update(
                mapOf(
                    "role" to newRole.key,
                    "branchId" to cleanBranch,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                actorId = uid,
                actorName = actor.fullName.ifBlank { currentActorName() },
                actorRole = actor.role,
                branchId = cleanBranch.ifBlank { "all" },
                action = "Updated User Role",
                targetType = "user",
                targetId = targetUid,
                details = "Assigned role=${newRole.label}, branch=${cleanBranch.ifBlank { "All" }}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- BRANCHES ---
    fun observeBranches(): Flow<List<Branch>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("branches")
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(Branch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val byId = remote.associateBy { it.branchId }
                CafeConstants.CANONICAL_BRANCHES.map { canonical -> byId[canonical.branchId] ?: canonical }
            }
            .guardFirestoreErrors(OperationType.LIST, "branches", uid)
    }

    suspend fun updateBranchSettings(
        branch: Branch,
        isActive: Boolean,
        operatingHours: String,
        blockedDates: List<String>,
        actor: UserProfile
    ): Result<Unit> {
        val path = "branches/${branch.branchId}"
        return try {
            val uid = requireUserId()
            db.collection("branches").document(branch.branchId).update(
                mapOf(
                    "isActive" to isActive,
                    "operatingHours" to operatingHours.trim().take(60),
                    "blockedDates" to blockedDates.distinct().sorted().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                actorId = uid,
                actorName = actor.fullName.ifBlank { currentActorName() },
                actorRole = actor.role,
                branchId = branch.branchId,
                action = "Updated Branch Availability",
                targetType = "branch",
                targetId = branch.branchId,
                details = "Active=$isActive, Hours=$operatingHours, BlockedDates=${blockedDates.size}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PACKAGES ---
    fun observePackagesForBranch(branchId: String): Flow<List<EventPackage>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("packages")
            .whereEqualTo("branchId", branchId)
            .snapshots()
            .map { snap ->
                snap.toObjects(EventPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.price }
            }
            .guardFirestoreErrors(OperationType.LIST, "packages", uid)
    }

    fun observeAllPackages(): Flow<List<EventPackage>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("packages")
            .snapshots()
            .map { snap ->
                snap.toObjects(EventPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.branchId }
            }
            .guardFirestoreErrors(OperationType.LIST, "packages", uid)
    }

    suspend fun savePackage(pkg: EventPackage, isNew: Boolean, actor: UserProfile): Result<Unit> {
        val pkgId = if (isNew) {
            "pkg_${pkg.branchId}_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        } else {
            pkg.packageId
        }
        val path = "packages/$pkgId"
        return try {
            val uid = requireUserId()
            require(pkg.packageName.trim().length in 2..100) { "Package name must be 2–100 characters." }
            require(pkg.price >= 500.0) { "Package price must be at least ₱500." }
            require(pkg.guestCapacity in 1..1000) { "Guest capacity must be between 1 and 1000." }
            val addOnMaps = pkg.addOns.take(20).map { mapOf("name" to it.name.trim(), "price" to it.price) }

            if (isNew) {
                val payload = mapOf(
                    "packageId" to pkgId,
                    "branchId" to pkg.branchId,
                    "packageName" to pkg.packageName.trim(),
                    "description" to pkg.description.trim().take(600),
                    "price" to pkg.price,
                    "guestCapacity" to pkg.guestCapacity,
                    "flexibleGuests" to pkg.flexibleGuests,
                    "extraGuestPrice" to pkg.extraGuestPrice.coerceAtLeast(0.0),
                    "inclusions" to pkg.inclusions.take(30),
                    "venueInclusions" to pkg.venueInclusions.take(30),
                    "amenities" to pkg.amenities.take(30),
                    "addOns" to addOnMaps,
                    "termsAndConditions" to pkg.termsAndConditions.trim().take(1200),
                    "imageKey" to pkg.imageKey.ifBlank { "event_package" },
                    "isAvailable" to pkg.isAvailable,
                    "exclusiveSchedule" to pkg.exclusiveSchedule,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("packages").document(pkgId).set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "packageName" to pkg.packageName.trim(),
                    "description" to pkg.description.trim().take(600),
                    "price" to pkg.price,
                    "guestCapacity" to pkg.guestCapacity,
                    "flexibleGuests" to pkg.flexibleGuests,
                    "extraGuestPrice" to pkg.extraGuestPrice.coerceAtLeast(0.0),
                    "inclusions" to pkg.inclusions.take(30),
                    "venueInclusions" to pkg.venueInclusions.take(30),
                    "amenities" to pkg.amenities.take(30),
                    "addOns" to addOnMaps,
                    "termsAndConditions" to pkg.termsAndConditions.trim().take(1200),
                    "imageKey" to pkg.imageKey.ifBlank { "event_package" },
                    "isAvailable" to pkg.isAvailable,
                    "exclusiveSchedule" to pkg.exclusiveSchedule,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("packages").document(pkgId).update(updatePayload).await()
            }

            writeAuditLog(
                actorId = uid,
                actorName = actor.fullName.ifBlank { currentActorName() },
                actorRole = actor.role,
                branchId = pkg.branchId,
                action = if (isNew) "Created Package" else "Updated Package",
                targetType = "package",
                targetId = pkgId,
                details = "${pkg.packageName} (${CafeFormatters.formatPeso(pkg.price)})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePackage(pkg: EventPackage, actor: UserProfile): Result<Unit> {
        val path = "packages/${pkg.packageId}"
        return try {
            val uid = requireUserId()
            db.collection("packages").document(pkg.packageId).delete().await()
            writeAuditLog(
                actorId = uid,
                actorName = actor.fullName.ifBlank { currentActorName() },
                actorRole = actor.role,
                branchId = pkg.branchId,
                action = "Deleted Package",
                targetType = "package",
                targetId = pkg.packageId,
                details = pkg.packageName
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SCHEDULE LOCKS ---
    fun observeScheduleLocksForBranch(branchId: String): Flow<List<ScheduleLock>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("schedule_locks")
            .whereEqualTo("branchId", branchId)
            .whereEqualTo("status", "active")
            .snapshots()
            .map { snap -> snap.toObjects(ScheduleLock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .guardFirestoreErrors(OperationType.LIST, "schedule_locks", uid)
    }

    // --- BOOKINGS ---
    fun observeCustomerBookings(customerId: String): Flow<List<Booking>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("bookings")
            .whereEqualTo("customerId", customerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "bookings", uid)
    }

    fun observeBranchBookings(branchId: String): Flow<List<Booking>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("bookings")
            .whereEqualTo("branchId", branchId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "bookings", uid)
    }

    fun observeAllBookings(): Flow<List<Booking>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("bookings")
            .snapshots()
            .map { snap ->
                snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "bookings", uid)
    }

    suspend fun createBookingAtomic(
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
        specialRequests: String
    ): Result<Booking> {
        val bookingId = "bk_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "bookings/$bookingId"
        return try {
            val uid = requireUserId()
            require(customerName.trim().length in 1..100) { "Customer name is required." }
            require(contactNumber.trim().length in 5..30) { "Valid contact number is required." }
            require(email.trim().length in 3..150) { "Valid email address is required." }
            require(totalAmount >= 500.0) { "Total amount must be at least ₱500." }
            require(!branch.blockedDates.contains(eventDate)) { "Selected date is unavailable at ${branch.branchName}." }

            val eventEpochMillis = CafeFormatters.computeEventEpochMillis(eventDate, eventTime)
            require(eventEpochMillis > System.currentTimeMillis()) { "Event date and time must be in the future." }
            val modDeadline = eventEpochMillis - CafeConstants.EDIT_WINDOW_MILLIS

            val branchPrefix = branch.branchId.take(3).uppercase()
            val refSuffix = (100000..999999).random()
            val bookingRef = "LC-$branchPrefix-$refSuffix"
            val lockId = if (pkg.exclusiveSchedule) {
                CafeFormatters.computeLockId(branch.branchId, eventDate, eventTime)
            } else {
                ""
            }

            db.runTransaction { tx ->
                if (lockId.isNotBlank()) {
                    val lockRef = db.collection("schedule_locks").document(lockId)
                    val existingLock = tx.get(lockRef)
                    if (existingLock.exists() && existingLock.getString("status") == "active") {
                        throw IllegalStateException("This date and time slot is already reserved at ${branch.branchName}.")
                    }
                    val lockData = mapOf(
                        "branchId" to branch.branchId,
                        "eventDate" to eventDate,
                        "eventTime" to eventTime,
                        "bookingId" to bookingId,
                        "customerId" to uid,
                        "status" to "active",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    tx.set(lockRef, lockData)
                }

                val bookingPayload = mapOf(
                    "bookingReference" to bookingRef,
                    "customerId" to uid,
                    "customerName" to customerName.trim(),
                    "contactNumber" to contactNumber.trim(),
                    "email" to email.trim(),
                    "branchId" to branch.branchId,
                    "branchName" to branch.branchName,
                    "packageId" to pkg.packageId,
                    "packageName" to pkg.packageName,
                    "eventType" to eventType,
                    "eventDate" to eventDate,
                    "eventTime" to eventTime,
                    "eventEpochMillis" to eventEpochMillis,
                    "guestCount" to guestCount,
                    "selectedAddOns" to selectedAddOns.take(20),
                    "totalAmount" to totalAmount,
                    "requiredDownpayment" to CafeConstants.REQUIRED_DOWNPAYMENT,
                    "downpaymentPaid" to 0.0,
                    "remainingBalance" to totalAmount,
                    "paymentStatus" to PaymentStatus.UNPAID.value,
                    "bookingStatus" to BookingStatus.PENDING_PAYMENT.value,
                    "specialRequests" to specialRequests.trim().take(600),
                    "modificationDeadlineMillis" to modDeadline,
                    "lockId" to lockId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(db.collection("bookings").document(bookingId), bookingPayload)
            }.await()

            // Emit notifications for both customer and branch admin
            sendNotification(
                userId = uid,
                branchId = branch.branchId,
                audience = "customer",
                title = "Booking Reserved ($bookingRef)",
                message = "Complete the mandatory ₱500 downpayment to confirm your ${pkg.packageName} reservation at ${branch.branchName}."
            )
            sendNotification(
                userId = uid,
                branchId = branch.branchId,
                audience = "branch_admin",
                title = "New Booking at ${branch.branchName}",
                message = "$customerName booked ${pkg.packageName} for $eventDate ($eventTime). Ref: $bookingRef."
            )

            Result.success(
                Booking(
                    id = bookingId,
                    bookingReference = bookingRef,
                    customerId = uid,
                    customerName = customerName.trim(),
                    contactNumber = contactNumber.trim(),
                    email = email.trim(),
                    branchId = branch.branchId,
                    branchName = branch.branchName,
                    packageId = pkg.packageId,
                    packageName = pkg.packageName,
                    eventType = eventType,
                    eventDate = eventDate,
                    eventTime = eventTime,
                    eventEpochMillis = eventEpochMillis,
                    guestCount = guestCount,
                    selectedAddOns = selectedAddOns,
                    totalAmount = totalAmount,
                    requiredDownpayment = CafeConstants.REQUIRED_DOWNPAYMENT,
                    downpaymentPaid = 0.0,
                    remainingBalance = totalAmount,
                    paymentStatus = PaymentStatus.UNPAID.value,
                    bookingStatus = BookingStatus.PENDING_PAYMENT.value,
                    specialRequests = specialRequests.trim(),
                    modificationDeadlineMillis = modDeadline,
                    lockId = lockId
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editBookingAtomic(
        original: Booking,
        branch: Branch,
        newPackage: EventPackage,
        newDate: String,
        newTime: String,
        newGuestCount: Int,
        newSelectedAddOns: List<String>,
        newTotalAmount: Double,
        newSpecialRequests: String
    ): Result<Unit> {
        val path = "bookings/${original.id}"
        return try {
            val uid = requireUserId()
            val now = System.currentTimeMillis()
            require(original.canCustomerEdit(now)) {
                "Editing window closed. Bookings can only be edited at least 48 hours before the scheduled event."
            }
            require(!branch.blockedDates.contains(newDate)) {
                "Selected date $newDate is blocked at ${branch.branchName}."
            }
            val newEpoch = CafeFormatters.computeEventEpochMillis(newDate, newTime)
            require(newEpoch > now) { "New event date and time must be in the future." }
            val newDeadline = newEpoch - CafeConstants.EDIT_WINDOW_MILLIS
            val newRemaining = (newTotalAmount - original.downpaymentPaid).coerceAtLeast(0.0)
            val newLockId = if (newPackage.exclusiveSchedule) {
                CafeFormatters.computeLockId(original.branchId, newDate, newTime)
            } else {
                ""
            }

            db.runTransaction { tx ->
                val bookingRef = db.collection("bookings").document(original.id)
                if (newLockId != original.lockId) {
                    if (newLockId.isNotBlank()) {
                        val newLockRef = db.collection("schedule_locks").document(newLockId)
                        val existingNewLock = tx.get(newLockRef)
                        if (existingNewLock.exists() &&
                            existingNewLock.getString("status") == "active" &&
                            existingNewLock.getString("bookingId") != original.id
                        ) {
                            throw IllegalStateException("The new date and time slot is already reserved.")
                        }
                        tx.set(
                            newLockRef,
                            mapOf(
                                "branchId" to original.branchId,
                                "eventDate" to newDate,
                                "eventTime" to newTime,
                                "bookingId" to original.id,
                                "customerId" to uid,
                                "status" to "active",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    if (original.lockId.isNotBlank()) {
                        val oldLockRef = db.collection("schedule_locks").document(original.lockId)
                        val oldSnap = tx.get(oldLockRef)
                        if (oldSnap.exists() && oldSnap.getString("bookingId") == original.id) {
                            tx.update(oldLockRef, mapOf("status" to "released"))
                        }
                    }
                }

                tx.update(
                    bookingRef,
                    mapOf(
                        "eventDate" to newDate,
                        "eventTime" to newTime,
                        "eventEpochMillis" to newEpoch,
                        "modificationDeadlineMillis" to newDeadline,
                        "guestCount" to newGuestCount,
                        "packageId" to newPackage.packageId,
                        "packageName" to newPackage.packageName,
                        "selectedAddOns" to newSelectedAddOns.take(20),
                        "totalAmount" to newTotalAmount,
                        "remainingBalance" to newRemaining,
                        "specialRequests" to newSpecialRequests.trim().take(600),
                        "lockId" to newLockId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            val prevSummary = "${original.packageName} • ${original.eventDate} ${original.eventTime} • ${original.guestCount} guests • ${CafeFormatters.formatPeso(original.totalAmount)}"
            val newSummary = "${newPackage.packageName} • $newDate $newTime • $newGuestCount guests • ${CafeFormatters.formatPeso(newTotalAmount)}"
            val diff = newTotalAmount - original.totalAmount

            val modId = "mod_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("booking_modifications").document(modId).set(
                mapOf(
                    "bookingId" to original.id,
                    "bookingReference" to original.bookingReference,
                    "branchId" to original.branchId,
                    "customerId" to original.customerId,
                    "previousDetails" to prevSummary.take(600),
                    "newDetails" to newSummary.take(600),
                    "modifiedBy" to uid,
                    "modifiedByName" to original.customerName,
                    "priceDifference" to diff,
                    "modifiedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendNotification(
                userId = original.customerId,
                branchId = original.branchId,
                audience = "branch_admin",
                title = "Booking Modified (${original.bookingReference})",
                message = "${original.customerName} updated booking to $newDate $newTime (${newPackage.packageName})."
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelBookingByCustomer(booking: Booking): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            requireUserId()
            db.runTransaction { tx ->
                tx.update(
                    db.collection("bookings").document(booking.id),
                    mapOf(
                        "bookingStatus" to BookingStatus.CANCELLED.value,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (booking.lockId.isNotBlank()) {
                    val lockRef = db.collection("schedule_locks").document(booking.lockId)
                    val snap = tx.get(lockRef)
                    if (snap.exists() && snap.getString("bookingId") == booking.id) {
                        tx.update(lockRef, mapOf("status" to "released"))
                    }
                }
            }.await()
            sendNotification(
                userId = booking.customerId,
                branchId = booking.branchId,
                audience = "branch_admin",
                title = "Booking Cancelled (${booking.bookingReference})",
                message = "${booking.customerName} cancelled reservation for ${booking.eventDate}."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- PAYMENTS & VERIFICATION ---
    suspend fun submitDownpaymentProof(
        booking: Booking,
        paymentMethod: String,
        transactionReference: String,
        receiptImageData: String
    ): Result<Unit> {
        val paymentId = "pay_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "payments/$paymentId"
        return try {
            val uid = requireUserId()
            require(transactionReference.trim().length in 3..80) { "Enter a valid transaction reference (3–80 chars)." }
            require(receiptImageData.length <= 350_000) { "Receipt image is too large." }

            // Create payment record (ALWAYS pending_verification, NEVER auto-verified!)
            db.collection("payments").document(paymentId).set(
                mapOf(
                    "bookingId" to booking.id,
                    "bookingReference" to booking.bookingReference,
                    "customerId" to uid,
                    "customerName" to booking.customerName,
                    "branchId" to booking.branchId,
                    "branchName" to booking.branchName,
                    "amount" to CafeConstants.REQUIRED_DOWNPAYMENT,
                    "paymentMethod" to paymentMethod,
                    "receiptImageData" to receiptImageData,
                    "transactionReference" to transactionReference.trim(),
                    "paymentStatus" to PaymentStatus.PENDING_VERIFICATION.value,
                    "rejectionReason" to "",
                    "verifiedBy" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Move booking into Payment Verification (NOT Confirmed!)
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "paymentStatus" to PaymentStatus.PENDING_VERIFICATION.value,
                    "bookingStatus" to BookingStatus.PAYMENT_VERIFICATION.value,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendNotification(
                userId = uid,
                branchId = booking.branchId,
                audience = "branch_admin",
                title = "Payment Proof Submitted (${booking.bookingReference})",
                message = "${booking.customerName} submitted ₱500 $paymentMethod proof (Ref: $transactionReference) for verification."
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyOrRejectPayment(
        payment: PaymentRecord,
        booking: Booking,
        approve: Boolean,
        rejectionReason: String,
        actor: UserProfile
    ): Result<Unit> {
        val path = "payments/${payment.id}"
        return try {
            val uid = requireUserId()
            val newPayStatus = if (approve) PaymentStatus.VERIFIED.value else PaymentStatus.REJECTED.value
            val newBookStatus = if (approve) BookingStatus.CONFIRMED.value else BookingStatus.PENDING_PAYMENT.value
            val downpaymentPaid = if (approve) CafeConstants.REQUIRED_DOWNPAYMENT else 0.0
            val newRemaining = (booking.totalAmount - downpaymentPaid).coerceAtLeast(0.0)

            db.runBatch { batch ->
                batch.update(
                    db.collection("payments").document(payment.id),
                    mapOf(
                        "paymentStatus" to newPayStatus,
                        "rejectionReason" to if (approve) "" else rejectionReason.trim().take(300),
                        "verifiedBy" to uid,
                        "verifiedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("bookings").document(booking.id),
                    mapOf(
                        "downpaymentPaid" to downpaymentPaid,
                        "remainingBalance" to newRemaining,
                        "paymentStatus" to newPayStatus,
                        "bookingStatus" to newBookStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            sendNotification(
                userId = booking.customerId,
                branchId = booking.branchId,
                audience = "customer",
                title = if (approve) "Booking Confirmed! (${booking.bookingReference})" else "Payment Rejected (${booking.bookingReference})",
                message = if (approve) {
                    "Your ₱500 downpayment for ${booking.packageName} at ${booking.branchName} (${booking.eventDate}) is verified!"
                } else {
                    "Your payment proof was rejected: ${rejectionReason.ifBlank { "Invalid reference/receipt" }}. Please resubmit."
                }
            )

            writeAuditLog(
                actorId = uid,
                actorName = actor.fullName.ifBlank { currentActorName() },
                actorRole = actor.role,
                branchId = booking.branchId,
                action = if (approve) "Verified Downpayment" else "Rejected Downpayment",
                targetType = "payment",
                targetId = payment.id,
                details = "Booking ${booking.bookingReference}: ${if (approve) "Confirmed ₱500" else rejectionReason}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatusByAdmin(
        booking: Booking,
        newStatus: BookingStatus,
        actor: UserProfile
    ): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            db.runTransaction { tx ->
                tx.update(
                    db.collection("bookings").document(booking.id),
                    mapOf(
                        "bookingStatus" to newStatus.value,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (newStatus == BookingStatus.CANCELLED && booking.lockId.isNotBlank()) {
                    val lockRef = db.collection("schedule_locks").document(booking.lockId)
                    val snap = tx.get(lockRef)
                    if (snap.exists() && snap.getString("bookingId") == booking.id) {
                        tx.update(lockRef, mapOf("status" to "released"))
                    }
                }
            }.await()

            sendNotification(
                userId = booking.customerId,
                branchId = booking.branchId,
                audience = "customer",
                title = "Booking Update (${booking.bookingReference})",
                message = "Your reservation at ${booking.branchName} is now ${newStatus.value}."
            )
            writeAuditLog(
                actorId = uid,
                actorName = actor.fullName.ifBlank { currentActorName() },
                actorRole = actor.role,
                branchId = booking.branchId,
                action = "Updated Booking Status",
                targetType = "booking",
                targetId = booking.id,
                details = "${booking.bookingReference} -> ${newStatus.value}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeCustomerPayments(customerId: String): Flow<List<PaymentRecord>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("payments")
            .whereEqualTo("customerId", customerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "payments", uid)
    }

    fun observeBranchPayments(branchId: String): Flow<List<PaymentRecord>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("payments")
            .whereEqualTo("branchId", branchId)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "payments", uid)
    }

    fun observeAllPayments(): Flow<List<PaymentRecord>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("payments")
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "payments", uid)
    }

    // --- MODIFICATION HISTORY ---
    fun observeBookingModifications(
        bookingId: String,
        roleScope: UserRole,
        uid: String,
        branchId: String
    ): Flow<List<BookingModification>> {
        val baseQuery = when (roleScope) {
            UserRole.MANAGEMENT, UserRole.SUPER_ADMIN ->
                db.collection("booking_modifications").whereEqualTo("bookingId", bookingId)
            UserRole.BRANCH_ADMIN ->
                db.collection("booking_modifications")
                    .whereEqualTo("bookingId", bookingId)
                    .whereEqualTo("branchId", branchId)
            UserRole.CUSTOMER ->
                db.collection("booking_modifications")
                    .whereEqualTo("bookingId", bookingId)
                    .whereEqualTo("customerId", uid)
        }
        return baseQuery.snapshots()
            .map { snap ->
                snap.toObjects(BookingModification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.modifiedAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "booking_modifications", uid)
    }

    // --- NOTIFICATIONS ---
    fun observeCustomerNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.audience == "customer" }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "notifications", uid)

    fun observeBranchNotifications(branchId: String): Flow<List<AppNotification>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("notifications")
            .whereEqualTo("branchId", branchId)
            .whereEqualTo("audience", "branch_admin")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "notifications", uid)
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("isRead" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun sendNotification(
        userId: String,
        branchId: String,
        audience: String,
        title: String,
        message: String
    ) {
        try {
            val notifId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("notifications").document(notifId).set(
                mapOf(
                    "userId" to userId,
                    "branchId" to branchId,
                    "audience" to audience,
                    "title" to title.take(120),
                    "message" to message.take(500),
                    "isRead" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    // --- AUDIT LOGS ---
    fun observeAllAuditLogs(): Flow<List<AuditLog>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "audit_logs", uid)
    }

    fun observeBranchAuditLogs(branchId: String): Flow<List<AuditLog>> {
        val uid = auth.currentUser?.uid ?: ""
        return db.collection("audit_logs")
            .whereEqualTo("branchId", branchId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .guardFirestoreErrors(OperationType.LIST, "audit_logs", uid)
    }

    private suspend fun writeAuditLog(
        actorId: String,
        actorName: String,
        actorRole: String,
        branchId: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        try {
            val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("audit_logs").document(logId).set(
                mapOf(
                    "actorId" to actorId,
                    "actorName" to actorName.take(100),
                    "actorRole" to actorRole,
                    "branchId" to branchId,
                    "action" to action.take(100),
                    "targetType" to targetType.take(60),
                    "targetId" to targetId.take(128),
                    "details" to details.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "audit_logs")
        }
    }
}
