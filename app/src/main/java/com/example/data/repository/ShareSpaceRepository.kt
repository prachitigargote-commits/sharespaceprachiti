package com.example.data.repository

import com.example.data.db.ShareSpaceDao
import com.example.data.db.ShareSpaceSeeder
import com.example.data.model.AuditLogEntity
import com.example.data.model.BookingEntity
import com.example.data.model.BookingStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.DeliveryMode
import com.example.data.model.DisputeCategory
import com.example.data.model.DisputeEntity
import com.example.data.model.DisputeStatus
import com.example.data.model.FaqArticleEntity
import com.example.data.model.FavoriteEntity
import com.example.data.model.HandoverRecordEntity
import com.example.data.model.ListingEntity
import com.example.data.model.ListingStatus
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OfferStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.PlatformSettingEntity
import com.example.data.model.RecentlyViewedEntity
import com.example.data.model.RentalOfferEntity
import com.example.data.model.RentalUnit
import com.example.data.model.ReportEntity
import com.example.data.model.ReviewEntity
import com.example.data.model.SharingType
import com.example.data.model.SupportMessageEntity
import com.example.data.model.SupportTicketEntity
import com.example.data.model.TicketPriority
import com.example.data.model.TicketStatus
import com.example.data.model.UserEntity
import com.example.data.model.UserRole
import com.example.data.model.formatDateShort
import com.example.data.model.formatInr
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

/**
 * Authoritative business logic and security boundary for SHARESPACE.
 * Enforces role-based authorization, ownership validation, booking overlap conflict prevention,
 * dual-party agreement confirmations, self-reported payment transparency, and immutable audit logs.
 */
class ShareSpaceRepository(private val dao: ShareSpaceDao) {

    companion object {
        const val DESIGNATED_OWNER_EMAIL = "nishaantwayal@gmail.com"
    }

    // Reactive streams
    fun observeUsers(): Flow<List<UserEntity>> = dao.observeAllUsers()
    fun observeClaimedSuperAdminCount(): Flow<Int> = dao.observeClaimedSuperAdminCount()
    fun observeCategories(): Flow<List<CategoryEntity>> = dao.observeCategories()
    fun observeListings(): Flow<List<ListingEntity>> = dao.observeAllListings()
    fun observeFavoriteIds(userId: Long): Flow<List<Long>> = dao.observeFavoriteIds(userId)
    fun observeRecentlyViewedIds(userId: Long): Flow<List<Long>> = dao.observeRecentlyViewedIds(userId)
    fun observeBookings(): Flow<List<BookingEntity>> = dao.observeAllBookings()
    fun observeOffers(): Flow<List<RentalOfferEntity>> = dao.observeAllOffers()
    fun observeHandovers(): Flow<List<HandoverRecordEntity>> = dao.observeAllHandovers()
    fun observeMessages(): Flow<List<MessageEntity>> = dao.observeAllMessages()
    fun observeNotifications(userId: Long): Flow<List<NotificationEntity>> = dao.observeNotificationsForUser(userId)
    fun observeReviews(): Flow<List<ReviewEntity>> = dao.observeAllReviews()
    fun observeDisputes(): Flow<List<DisputeEntity>> = dao.observeAllDisputes()
    fun observeTickets(): Flow<List<SupportTicketEntity>> = dao.observeAllTickets()
    fun observeSupportMessages(): Flow<List<SupportMessageEntity>> = dao.observeAllSupportMessages()
    fun observeFaqs(): Flow<List<FaqArticleEntity>> = dao.observeAllFaqs()
    fun observeReports(): Flow<List<ReportEntity>> = dao.observeAllReports()
    fun observeSettings(): Flow<List<PlatformSettingEntity>> = dao.observeSettings()
    fun observeAuditLogs(): Flow<List<AuditLogEntity>> = dao.observeAuditLogs()

    suspend fun initializeDatabase() {
        ShareSpaceSeeder.seedIfEmpty(dao)
    }

    // ── Authorization Guards (Never trust UI hiding alone) ─────────────────────

    private suspend fun requireActiveUser(userId: Long?): UserEntity {
        val id = userId ?: throw SecurityException("Please sign in to perform this action.")
        val user = dao.getUserById(id) ?: throw SecurityException("Account not found.")
        if (user.isSuspended) throw SecurityException("Your account is suspended. Contact Help & Support.")
        return user
    }

    private suspend fun requireAdmin(userId: Long?): UserEntity {
        val user = requireActiveUser(userId)
        if (!UserRole.from(user.role).isAdminOrAbove()) {
            throw SecurityException("Administrator privileges required.")
        }
        return user
    }

    private suspend fun requireSuperAdmin(userId: Long?): UserEntity {
        val user = requireActiveUser(userId)
        if (UserRole.from(user.role) != UserRole.SUPER_ADMIN) {
            throw SecurityException("Super Admin privileges required.")
        }
        return user
    }

    private suspend fun logAdmin(
        admin: UserEntity,
        action: String,
        resource: String,
        resourceId: String,
        prev: String = "",
        next: String = ""
    ) {
        dao.insertAuditLog(
            AuditLogEntity(
                adminId = admin.id,
                adminEmail = admin.email,
                action = action,
                affectedResource = resource,
                resourceId = resourceId,
                previousValue = prev,
                updatedValue = next
            )
        )
    }

    private fun computeInitials(name: String): String =
        name.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifEmpty { "SS" }

    // ── Authentication & One-Time Super Admin Bootstrap ────────────────────────

    /**
     * One-time secure Super Admin bootstrap claim.
     * Permanently locks once a Super Admin account exists with a valid PBKDF2 password hash.
     * Zero hardcoded passwords anywhere in source code.
     */
    suspend fun claimSuperAdminBootstrap(
        name: String,
        email: String,
        password: String,
        city: String
    ): Result<UserEntity> = runCatching {
        if (dao.countClaimedSuperAdmins() > 0) {
            throw SecurityException("Super Admin bootstrap is already claimed and locked.")
        }
        val cleanName = PasswordHasher.sanitizeInput(name, 80)
        val cleanEmail = PasswordHasher.sanitizeInput(email, 120).lowercase()
        if (cleanName.length < 2) error("Please enter your full name.")
        if (!PasswordHasher.isValidEmail(cleanEmail)) error("Please enter a valid email address.")
        if (cleanEmail != DESIGNATED_OWNER_EMAIL) {
            throw SecurityException("Super Admin ownership is restricted to $DESIGNATED_OWNER_EMAIL.")
        }
        PasswordHasher.validatePasswordStrength(password)?.let { error(it) }

        val existing = dao.getUserByEmail(cleanEmail)
        if (existing != null) error("An account with this email already exists.")

        val hash = PasswordHasher.hashPassword(password.toCharArray())
        val id = dao.insertUser(
            UserEntity(
                name = cleanName,
                email = cleanEmail,
                passwordHash = hash,
                city = city.ifBlank { "Pune" },
                approxLocation = "Koregaon Park",
                bio = "Platform Founder & Super Admin",
                role = UserRole.SUPER_ADMIN.name,
                emailVerified = true,
                avatarInitials = computeInitials(cleanName)
            )
        )
        val created = dao.getUserById(id)!!
        logAdmin(created, "SUPER_ADMIN_BOOTSTRAPPED", "profiles", id.toString(), "unclaimed", "role=SUPER_ADMIN")
        dao.insertNotification(
            NotificationEntity(
                userId = id,
                type = "SYSTEM",
                title = "Super Admin Access Initialized",
                body = "Your creator account is active. Open the Admin Control Center anytime from Profile.",
                targetRoute = "ADMIN"
            )
        )
        created
    }

    /** Public registration strictly creates a standard Member (USER) role. */
    suspend fun registerUser(
        name: String,
        email: String,
        password: String,
        phone: String,
        city: String,
        approxLocation: String
    ): Result<UserEntity> = runCatching {
        val cleanName = PasswordHasher.sanitizeInput(name, 80)
        val cleanEmail = PasswordHasher.sanitizeInput(email, 120).lowercase()
        if (cleanName.length < 2) error("Please enter your full name.")
        if (!PasswordHasher.isValidEmail(cleanEmail)) error("Please enter a valid email address.")
        PasswordHasher.validatePasswordStrength(password)?.let { error(it) }
        if (dao.countClaimedSuperAdmins() == 0 && cleanEmail == DESIGNATED_OWNER_EMAIL) {
            error("This email is reserved for the platform owner. Use Owner setup to initialize Super Admin.")
        }
        if (dao.getUserByEmail(cleanEmail) != null) error("An account with this email is already registered.")

        val hash = PasswordHasher.hashPassword(password.toCharArray())
        val id = dao.insertUser(
            UserEntity(
                name = cleanName,
                email = cleanEmail,
                passwordHash = hash,
                phone = PasswordHasher.sanitizeInput(phone, 24),
                city = PasswordHasher.sanitizeInput(city.ifBlank { "Pune" }, 50),
                approxLocation = PasswordHasher.sanitizeInput(approxLocation.ifBlank { "Koregaon Park" }, 80),
                role = UserRole.USER.name, // Strictly immutable on signup
                emailVerified = false,
                avatarInitials = computeInitials(cleanName)
            )
        )
        dao.insertNotification(
            NotificationEntity(
                userId = id,
                type = "SYSTEM",
                title = "Welcome to SHARESPACE",
                body = "Explore nearby resources, verify your email in Account Settings, or list something you own.",
                targetRoute = "HOME"
            )
        )
        dao.getUserById(id)!!
    }

    suspend fun login(email: String, password: String): Result<UserEntity> = runCatching {
        val cleanEmail = email.trim().lowercase()
        val user = dao.getUserByEmail(cleanEmail)
            ?: error("Invalid email or password.")
        if (!PasswordHasher.verifyPassword(password.toCharArray(), user.passwordHash)) {
            error("Invalid email or password.")
        }
        if (user.isSuspended) {
            error("Account suspended: ${user.suspensionReason.ifBlank { "Contact support." }}")
        }
        user
    }

    suspend fun requestPasswordReset(email: String): Result<String> = runCatching {
        val user = dao.getUserByEmail(email.trim().lowercase())
            ?: error("No registered account matches this email.")
        if (user.passwordHash == PasswordHasher.LOCKED_ACCOUNT_HASH) {
            error("This showcase profile cannot be reset. Please register a new account.")
        }
        val code = PasswordHasher.generateResetCode()
        dao.updateUser(user.copy(resetCode = code))
        code
    }

    suspend fun completePasswordReset(email: String, code: String, newPassword: String): Result<Unit> = runCatching {
        val user = dao.getUserByEmail(email.trim().lowercase()) ?: error("Account not found.")
        if (user.resetCode.isNullOrBlank() || user.resetCode != code.trim()) {
            error("Invalid or expired verification code.")
        }
        PasswordHasher.validatePasswordStrength(newPassword)?.let { error(it) }
        val hash = PasswordHasher.hashPassword(newPassword.toCharArray())
        dao.updateUser(user.copy(passwordHash = hash, resetCode = null))
    }

    suspend fun updateProfile(
        actorId: Long?,
        name: String,
        phone: String,
        city: String,
        approxLocation: String,
        bio: String
    ): Result<UserEntity> = runCatching {
        val user = requireActiveUser(actorId)
        val cleanName = PasswordHasher.sanitizeInput(name, 80)
        if (cleanName.length < 2) error("Name must be at least 2 characters.")
        val updated = user.copy(
            name = cleanName,
            phone = PasswordHasher.sanitizeInput(phone, 24),
            city = PasswordHasher.sanitizeInput(city.ifBlank { "Pune" }, 50),
            approxLocation = PasswordHasher.sanitizeInput(approxLocation, 80),
            bio = PasswordHasher.sanitizeInput(bio, 320),
            avatarInitials = computeInitials(cleanName)
        )
        dao.updateUser(updated)
        updated
    }

    suspend fun markEmailVerifiedLocal(actorId: Long?): Result<UserEntity> = runCatching {
        val user = requireActiveUser(actorId)
        val updated = user.copy(emailVerified = true)
        dao.updateUser(updated)
        updated
    }

    suspend fun changePassword(actorId: Long?, currentPassword: String, newPassword: String): Result<Unit> = runCatching {
        val user = requireActiveUser(actorId)
        if (!PasswordHasher.verifyPassword(currentPassword.toCharArray(), user.passwordHash)) {
            error("Current password is incorrect.")
        }
        PasswordHasher.validatePasswordStrength(newPassword)?.let { error(it) }
        dao.updateUser(user.copy(passwordHash = PasswordHasher.hashPassword(newPassword.toCharArray())))
    }

    // ── Listings, Favorites & Views ────────────────────────────────────────────

    suspend fun recordListingView(listingId: Long, userId: Long?) {
        dao.incrementListingViews(listingId)
        if (userId != null) {
            dao.upsertRecentlyViewed(RecentlyViewedEntity(userId, listingId, System.currentTimeMillis()))
        }
    }

    suspend fun toggleFavorite(actorId: Long?, listingId: Long): Result<Boolean> = runCatching {
        val user = requireActiveUser(actorId)
        val exists = dao.isFavorite(user.id, listingId)
        if (exists) {
            dao.removeFavorite(user.id, listingId)
            false
        } else {
            dao.addFavorite(FavoriteEntity(user.id, listingId))
            true
        }
    }

    suspend fun saveListing(actorId: Long?, draft: ListingEntity): Result<Long> = runCatching {
        val user = requireActiveUser(actorId)
        val cleanName = PasswordHasher.sanitizeInput(draft.itemName, 120)
        val cleanDesc = PasswordHasher.sanitizeInput(draft.description, 1500)
        if (cleanName.length < 3) error("Item name must be at least 3 characters.")
        if (cleanDesc.length < 15) error("Please provide a helpful description (at least 15 characters).")
        if (!draft.supportsHourly && !draft.supportsDaily && !draft.supportsWeekly && !draft.supportsMonthly) {
            error("Select at least one supported rental duration.")
        }
        if (draft.sharingType == SharingType.PAID.name) {
            val hasRate = (draft.supportsHourly && draft.priceHourly > 0) ||
                (draft.supportsDaily && draft.priceDaily > 0) ||
                (draft.supportsWeekly && draft.priceWeekly > 0) ||
                (draft.supportsMonthly && draft.priceMonthly > 0)
            if (!hasRate) error("Enter an INR rate greater than 0 for at least one enabled duration, or switch to Free Sharing.")
        }

        val now = System.currentTimeMillis()
        if (draft.id == 0L) {
            val preMod = dao.getSettingValue("require_listing_moderation") == "true"
            val initialStatus = if (preMod && !UserRole.from(user.role).isAdminOrAbove()) {
                ListingStatus.PENDING_REVIEW.name
            } else {
                ListingStatus.ACTIVE.name
            }
            val isFree = draft.sharingType == SharingType.FREE.name
            val toInsert = draft.copy(
                ownerId = user.id,
                itemName = cleanName,
                description = cleanDesc,
                brand = PasswordHasher.sanitizeInput(draft.brand, 60),
                approxLocation = PasswordHasher.sanitizeInput(draft.approxLocation.ifBlank { user.approxLocation }, 100),
                exactPickupAddress = PasswordHasher.sanitizeInput(draft.exactPickupAddress.ifBlank { draft.approxLocation }, 200),
                exactReturnAddress = PasswordHasher.sanitizeInput(draft.exactReturnAddress.ifBlank { draft.exactPickupAddress }, 200),
                priceHourly = if (isFree) 0 else draft.priceHourly.coerceAtLeast(0),
                priceDaily = if (isFree) 0 else draft.priceDaily.coerceAtLeast(0),
                priceWeekly = if (isFree) 0 else draft.priceWeekly.coerceAtLeast(0),
                priceMonthly = if (isFree) 0 else draft.priceMonthly.coerceAtLeast(0),
                securityDeposit = draft.securityDeposit.coerceAtLeast(0),
                deliveryCharge = if (draft.deliveryAvailable) draft.deliveryCharge.coerceAtLeast(0) else 0,
                status = initialStatus,
                createdAt = now,
                updatedAt = now
            )
            dao.insertListing(toInsert)
        } else {
            val existing = dao.getListingById(draft.id) ?: error("Listing not found.")
            if (existing.ownerId != user.id && !UserRole.from(user.role).isAdminOrAbove()) {
                throw SecurityException("You can only edit your own listings.")
            }
            val isFree = draft.sharingType == SharingType.FREE.name
            dao.updateListing(
                existing.copy(
                    categoryId = draft.categoryId,
                    subcategory = draft.subcategory,
                    itemName = cleanName,
                    description = cleanDesc,
                    brand = PasswordHasher.sanitizeInput(draft.brand, 60),
                    condition = draft.condition,
                    city = draft.city,
                    approxLocation = PasswordHasher.sanitizeInput(draft.approxLocation, 100),
                    exactPickupAddress = PasswordHasher.sanitizeInput(draft.exactPickupAddress, 200),
                    exactReturnAddress = PasswordHasher.sanitizeInput(draft.exactReturnAddress, 200),
                    sharingType = draft.sharingType,
                    supportsHourly = draft.supportsHourly,
                    supportsDaily = draft.supportsDaily,
                    supportsWeekly = draft.supportsWeekly,
                    supportsMonthly = draft.supportsMonthly,
                    priceHourly = if (isFree) 0 else draft.priceHourly.coerceAtLeast(0),
                    priceDaily = if (isFree) 0 else draft.priceDaily.coerceAtLeast(0),
                    priceWeekly = if (isFree) 0 else draft.priceWeekly.coerceAtLeast(0),
                    priceMonthly = if (isFree) 0 else draft.priceMonthly.coerceAtLeast(0),
                    securityDeposit = draft.securityDeposit.coerceAtLeast(0),
                    deliveryAvailable = draft.deliveryAvailable,
                    deliveryCharge = if (draft.deliveryAvailable) draft.deliveryCharge.coerceAtLeast(0) else 0,
                    usageRules = PasswordHasher.sanitizeInput(draft.usageRules, 600),
                    additionalInstructions = PasswordHasher.sanitizeInput(draft.additionalInstructions, 600),
                    imageKey = draft.imageKey,
                    extraImageUrisPipe = draft.extraImageUrisPipe,
                    isAvailableNow = draft.isAvailableNow,
                    updatedAt = now
                )
            )
            existing.id
        }
    }

    suspend fun setListingOwnerStatus(actorId: Long?, listingId: Long, newStatus: ListingStatus): Result<Unit> = runCatching {
        val user = requireActiveUser(actorId)
        val listing = dao.getListingById(listingId) ?: error("Listing not found.")
        if (listing.ownerId != user.id && !UserRole.from(user.role).isAdminOrAbove()) {
            throw SecurityException("You can only manage your own listings.")
        }
        if (newStatus !in setOf(ListingStatus.ACTIVE, ListingStatus.PAUSED, ListingStatus.DELETED)) {
            throw SecurityException("Status transition not allowed for listing owner.")
        }
        if (listing.status == ListingStatus.SUSPENDED.name && !UserRole.from(user.role).isAdminOrAbove()) {
            throw SecurityException("Suspended listings can only be restored by an administrator.")
        }
        dao.updateListing(listing.copy(status = newStatus.name, updatedAt = System.currentTimeMillis()))
    }

    suspend fun getActiveListingsInCategory(categoryId: Long): List<ListingEntity> =
        dao.getActiveListingsByCategory(categoryId)

    suspend fun checkSlotConflict(listingId: Long, startMillis: Long, endMillis: Long, excludeBookingId: Long = -1L): Boolean =
        dao.countOverlappingBookings(listingId, startMillis, endMillis, excludeBookingId) > 0

    // ── Rental Requests, Smart Offers & Booking Lifecycle ──────────────────────

    suspend fun submitRentalRequest(
        actorId: Long?,
        listingId: Long,
        unit: RentalUnit,
        quantity: Int,
        startMillis: Long,
        proposedPrice: Int?,
        deliveryMode: DeliveryMode,
        pickupLocation: String,
        returnLocation: String,
        specialRequirements: String
    ): Result<Long> = runCatching {
        val borrower = requireActiveUser(actorId)
        val listing = dao.getListingById(listingId) ?: error("Listing not found.")
        if (listing.status != ListingStatus.ACTIVE.name || !listing.isAvailableNow) {
            error("This item is currently unavailable for booking.")
        }
        if (listing.ownerId == borrower.id) {
            error("You cannot request your own listing.")
        }
        val safeQty = quantity.coerceIn(1, 365)
        val endMillis = startMillis + unit.unitMillis * safeQty
        if (endMillis <= startMillis) error("End time must be after start time.")

        // Conflict prevention against confirmed/active bookings
        val overlaps = dao.countOverlappingBookings(listingId, startMillis, endMillis)
        if (overlaps > 0) {
            error("These dates overlap with an already confirmed booking. Please pick another time window.")
        }

        val isFree = listing.sharingType == SharingType.FREE.name
        val basePrice = if (isFree) 0 else listing.priceFor(unit) * safeQty
        val offerPrice = if (isFree) 0 else (proposedPrice ?: basePrice).coerceAtLeast(0)
        val delCharge = if (deliveryMode == DeliveryMode.OWNER_DELIVERY && listing.deliveryAvailable) {
            listing.deliveryCharge
        } else 0
        val total = offerPrice + delCharge
        val isCustomOffer = !isFree && offerPrice != basePrice
        val initialStatus = if (isCustomOffer) BookingStatus.NEGOTIATING else BookingStatus.AWAITING_OWNER_RESPONSE
        val code = "SS-2026-${1050 + (System.currentTimeMillis() % 8900).toInt()}"

        val resolvedPickup = pickupLocation.ifBlank { listing.approxLocation }
        val resolvedReturn = returnLocation.ifBlank { resolvedPickup }

        val bookingId = dao.insertBooking(
            BookingEntity(
                bookingCode = code,
                listingId = listing.id,
                ownerId = listing.ownerId,
                borrowerId = borrower.id,
                rentalUnit = unit.name,
                quantity = safeQty,
                startMillis = startMillis,
                endMillis = endMillis,
                agreedRentalPrice = offerPrice,
                securityDeposit = listing.securityDeposit,
                deliveryCharge = delCharge,
                totalAgreedAmount = total,
                isFreeSharing = isFree,
                deliveryMode = deliveryMode.name,
                pickupLocation = resolvedPickup,
                returnLocation = resolvedReturn,
                specialConditions = PasswordHasher.sanitizeInput(specialRequirements, 400),
                status = initialStatus.name,
                paymentStatus = if (isFree && listing.securityDeposit == 0) PaymentStatus.NOT_REQUIRED.name else PaymentStatus.AWAITING_PAYMENT.name,
                ownerConfirmedTerms = false,
                borrowerConfirmedTerms = true
            )
        )

        dao.insertOffer(
            RentalOfferEntity(
                bookingId = bookingId,
                proposerId = borrower.id,
                proposerName = borrower.name,
                proposerSide = "BORROWER",
                proposedUnit = unit.name,
                proposedQuantity = safeQty,
                proposedPrice = offerPrice,
                proposedDeliveryCharge = delCharge,
                proposedDeposit = listing.securityDeposit,
                startMillis = startMillis,
                endMillis = endMillis,
                deliveryMode = deliveryMode.name,
                pickupLocation = resolvedPickup,
                returnLocation = resolvedReturn,
                note = specialRequirements.ifBlank {
                    if (isCustomOffer) "Proposed ${formatInr(offerPrice)} instead of listed ${formatInr(basePrice)}." else "Requested at standard listed terms."
                },
                status = OfferStatus.PENDING.name
            )
        )

        val threadKey = "booking_$bookingId"
        dao.insertMessage(
            MessageEntity(
                threadKey = threadKey,
                listingId = listing.id,
                bookingId = bookingId,
                senderId = borrower.id,
                receiverId = listing.ownerId,
                body = "Rental request $code submitted for ${listing.itemName} ($safeQty ${unit.shortLabel}, ${formatDateShort(startMillis)} – ${formatDateShort(endMillis)}) at ${if (isFree) "Free" else formatInr(offerPrice)}. Note: Chat does not auto-confirm bookings.",
                messageType = "OFFER_UPDATE"
            )
        )

        dao.insertNotification(
            NotificationEntity(
                userId = listing.ownerId,
                type = "RENTAL_REQUEST",
                title = "New rental request ($code)",
                body = "${borrower.name} requested ${listing.itemName} (${if (isFree) "Free" else formatInr(offerPrice)}).",
                targetRoute = "BOOKING_DETAIL",
                targetId = bookingId
            )
        )
        bookingId
    }

    suspend fun submitCounterOffer(
        actorId: Long?,
        bookingId: Long,
        proposedPrice: Int,
        proposedDeliveryCharge: Int,
        unit: RentalUnit,
        quantity: Int,
        startMillis: Long,
        deliveryMode: DeliveryMode,
        pickupLocation: String,
        returnLocation: String,
        note: String
    ): Result<Unit> = runCatching {
        val actor = requireActiveUser(actorId)
        val booking = dao.getBookingById(bookingId) ?: error("Booking not found.")
        if (actor.id != booking.ownerId && actor.id != booking.borrowerId) {
            throw SecurityException("Only booking participants can negotiate terms.")
        }
        val currentStatus = BookingStatus.from(booking.status)
        if (currentStatus in setOf(BookingStatus.COMPLETED, BookingStatus.CANCELLED, BookingStatus.ACTIVE_RENTAL, BookingStatus.RETURNED)) {
            error("Cannot submit counteroffers for a booking in ${currentStatus.label} state.")
        }

        val safeQty = quantity.coerceIn(1, 365)
        val endMillis = startMillis + unit.unitMillis * safeQty
        if (dao.countOverlappingBookings(booking.listingId, startMillis, endMillis, booking.id) > 0) {
            error("Proposed window overlaps another confirmed booking.")
        }

        val isOwner = actor.id == booking.ownerId
        val safePrice = if (booking.isFreeSharing) 0 else proposedPrice.coerceAtLeast(0)
        val safeDelivery = proposedDeliveryCharge.coerceAtLeast(0)

        dao.markPendingOffersStatus(booking.id, OfferStatus.COUNTERED.name)
        dao.insertOffer(
            RentalOfferEntity(
                bookingId = booking.id,
                proposerId = actor.id,
                proposerName = actor.name,
                proposerSide = if (isOwner) "OWNER" else "BORROWER",
                proposedUnit = unit.name,
                proposedQuantity = safeQty,
                proposedPrice = safePrice,
                proposedDeliveryCharge = safeDelivery,
                proposedDeposit = booking.securityDeposit,
                startMillis = startMillis,
                endMillis = endMillis,
                deliveryMode = deliveryMode.name,
                pickupLocation = pickupLocation.ifBlank { booking.pickupLocation },
                returnLocation = returnLocation.ifBlank { booking.returnLocation },
                note = PasswordHasher.sanitizeInput(note, 400),
                status = OfferStatus.PENDING.name
            )
        )

        // Requires explicit approval from the other party — never silently confirmed!
        dao.updateBooking(
            booking.copy(
                status = BookingStatus.NEGOTIATING.name,
                ownerConfirmedTerms = isOwner,
                borrowerConfirmedTerms = !isOwner,
                updatedAt = System.currentTimeMillis()
            )
        )

        val otherId = if (isOwner) booking.borrowerId else booking.ownerId
        dao.insertMessage(
            MessageEntity(
                threadKey = "booking_${booking.id}",
                listingId = booking.listingId,
                bookingId = booking.id,
                senderId = actor.id,
                receiverId = otherId,
                body = "${actor.name} sent a counteroffer: ${if (booking.isFreeSharing) "Free" else formatInr(safePrice)} + ${formatInr(safeDelivery)} delivery ($safeQty ${unit.shortLabel}, ${deliveryMode.label}). ${note.trim()}",
                messageType = "OFFER_UPDATE"
            )
        )
        dao.insertNotification(
            NotificationEntity(
                userId = otherId,
                type = "COUNTEROFFER",
                title = "Counteroffer on ${booking.bookingCode}",
                body = "${actor.name} proposed ${if (booking.isFreeSharing) "Free" else formatInr(safePrice)} (${deliveryMode.label}).",
                targetRoute = "NEGOTIATION",
                targetId = booking.id
            )
        )
    }

    suspend fun acceptOffer(actorId: Long?, offerId: Long): Result<Unit> = runCatching {
        val actor = requireActiveUser(actorId)
        val offer = dao.getOfferById(offerId) ?: error("Offer not found.")
        val booking = dao.getBookingById(offer.bookingId) ?: error("Booking not found.")
        if (actor.id != booking.ownerId && actor.id != booking.borrowerId) {
            throw SecurityException("Only booking participants can accept an offer.")
        }
        if (offer.proposerId == actor.id) {
            error("Wait for the other party to respond to your own offer.")
        }
        if (offer.status != OfferStatus.PENDING.name) {
            error("This offer is no longer pending.")
        }
        // Re-verify calendar availability atomically before confirming!
        if (dao.countOverlappingBookings(booking.listingId, offer.startMillis, offer.endMillis, booking.id) > 0) {
            error("Cannot confirm: another booking already locked these dates.")
        }
        val listing = dao.getListingById(booking.listingId)
        dao.updateOffer(offer.copy(status = OfferStatus.ACCEPTED.name))

        val total = offer.proposedPrice + offer.proposedDeliveryCharge
        val exactPickup = if (offer.deliveryMode == DeliveryMode.SELF_PICKUP.name && listing != null) {
            listing.exactPickupAddress
        } else offer.pickupLocation
        val exactReturn = if (offer.deliveryMode == DeliveryMode.SELF_PICKUP.name && listing != null) {
            listing.exactReturnAddress
        } else offer.returnLocation

        dao.updateBooking(
            booking.copy(
                rentalUnit = offer.proposedUnit,
                quantity = offer.proposedQuantity,
                startMillis = offer.startMillis,
                endMillis = offer.endMillis,
                agreedRentalPrice = offer.proposedPrice,
                deliveryCharge = offer.proposedDeliveryCharge,
                securityDeposit = offer.proposedDeposit,
                totalAgreedAmount = total,
                deliveryMode = offer.deliveryMode,
                pickupLocation = exactPickup,
                returnLocation = exactReturn,
                status = BookingStatus.CONFIRMED.name,
                ownerConfirmedTerms = true,
                borrowerConfirmedTerms = true,
                agreementVersion = booking.agreementVersion + 1,
                paymentStatus = if (total == 0 && offer.proposedDeposit == 0) PaymentStatus.NOT_REQUIRED.name else booking.paymentStatus,
                updatedAt = System.currentTimeMillis()
            )
        )

        val otherId = if (actor.id == booking.ownerId) booking.borrowerId else booking.ownerId
        dao.insertMessage(
            MessageEntity(
                threadKey = "booking_${booking.id}",
                listingId = booking.listingId,
                bookingId = booking.id,
                senderId = actor.id,
                receiverId = otherId,
                body = "Agreement confirmed by both parties. Final total: ${if (total == 0) "Free" else formatInr(total)} (Deposit: ${formatInr(offer.proposedDeposit)}). Exact handover locations are now visible in Booking Details.",
                messageType = "SYSTEM"
            )
        )
        dao.insertNotification(
            NotificationEntity(
                userId = otherId,
                type = "BOOKING_CONFIRMED",
                title = "Booking ${booking.bookingCode} confirmed",
                body = "${actor.name} accepted the agreed terms. Handover location is now unlocked.",
                targetRoute = "BOOKING_DETAIL",
                targetId = booking.id
            )
        )
    }

    suspend fun rejectOffer(actorId: Long?, offerId: Long, reason: String): Result<Unit> = runCatching {
        val actor = requireActiveUser(actorId)
        val offer = dao.getOfferById(offerId) ?: error("Offer not found.")
        val booking = dao.getBookingById(offer.bookingId) ?: error("Booking not found.")
        if (actor.id != booking.ownerId && actor.id != booking.borrowerId) {
            throw SecurityException("Only booking participants can reject an offer.")
        }
        dao.updateOffer(offer.copy(status = OfferStatus.REJECTED.name))
        dao.updateBooking(
            booking.copy(
                status = BookingStatus.CANCELLED.name,
                cancellationReason = reason.ifBlank { "Offer declined by ${actor.name}" },
                updatedAt = System.currentTimeMillis()
            )
        )
        val otherId = if (actor.id == booking.ownerId) booking.borrowerId else booking.ownerId
        dao.insertNotification(
            NotificationEntity(
                userId = otherId,
                type = "CANCELLATION",
                title = "Offer declined (${booking.bookingCode})",
                body = reason.ifBlank { "${actor.name} declined the request." },
                targetRoute = "BOOKING_DETAIL",
                targetId = booking.id
            )
        )
    }

    suspend fun advanceBookingStatus(
        actorId: Long?,
        bookingId: Long,
        targetStatus: BookingStatus,
        reason: String = ""
    ): Result<Unit> = runCatching {
        val actor = requireActiveUser(actorId)
        val booking = dao.getBookingById(bookingId) ?: error("Booking not found.")
        val isParticipant = actor.id == booking.ownerId || actor.id == booking.borrowerId
        if (!isParticipant && !UserRole.from(actor.role).isAdminOrAbove()) {
            throw SecurityException("Unauthorized booking status change.")
        }
        if (targetStatus == BookingStatus.CONFIRMED) {
            if (dao.countOverlappingBookings(booking.listingId, booking.startMillis, booking.endMillis, booking.id) > 0) {
                error("Cannot confirm: dates overlap another confirmed booking.")
            }
        }
        dao.updateBooking(
            booking.copy(
                status = targetStatus.name,
                cancellationReason = if (targetStatus == BookingStatus.CANCELLED) reason.ifBlank { "Cancelled by ${actor.name}" } else booking.cancellationReason,
                ownerConfirmedTerms = if (targetStatus == BookingStatus.CONFIRMED) true else booking.ownerConfirmedTerms,
                borrowerConfirmedTerms = if (targetStatus == BookingStatus.CONFIRMED) true else booking.borrowerConfirmedTerms,
                depositStatus = if (targetStatus == BookingStatus.COMPLETED && booking.securityDeposit > 0) "RETURNED" else booking.depositStatus,
                updatedAt = System.currentTimeMillis()
            )
        )
        if (targetStatus == BookingStatus.COMPLETED) {
            dao.getUserById(booking.ownerId)?.let { dao.updateUser(it.copy(completedRentals = it.completedRentals + 1)) }
            dao.getUserById(booking.borrowerId)?.let { dao.updateUser(it.copy(completedRentals = it.completedRentals + 1)) }
        }
        val otherId = if (actor.id == booking.ownerId) booking.borrowerId else booking.ownerId
        if (otherId != actor.id) {
            dao.insertNotification(
                NotificationEntity(
                    userId = otherId,
                    type = if (targetStatus == BookingStatus.CANCELLED) "CANCELLATION" else "PICKUP_REMINDER",
                    title = "${booking.bookingCode}: ${targetStatus.label}",
                    body = "${actor.name} updated booking status to ${targetStatus.label}.",
                    targetRoute = "BOOKING_DETAIL",
                    targetId = booking.id
                )
            )
        }
    }

    /** Records direct/self-reported payment status — never claims independent verification or collects cards. */
    suspend fun updateDirectPaymentStatus(
        actorId: Long?,
        bookingId: Long,
        newStatus: PaymentStatus,
        note: String,
        depositStatus: String
    ): Result<Unit> = runCatching {
        val actor = requireActiveUser(actorId)
        val booking = dao.getBookingById(bookingId) ?: error("Booking not found.")
        if (actor.id != booking.ownerId && actor.id != booking.borrowerId && !UserRole.from(actor.role).isAdminOrAbove()) {
            throw SecurityException("Not authorized to update payment tracking on this booking.")
        }
        if (newStatus == PaymentStatus.PAID_MANUALLY_CONFIRMED && actor.id != booking.ownerId && !UserRole.from(actor.role).isAdminOrAbove()) {
            error("Only the owner can manually confirm receipt of direct payment. Use 'Payment Arranged Directly' instead.")
        }
        dao.updateBooking(
            booking.copy(
                paymentStatus = newStatus.name,
                paymentNote = PasswordHasher.sanitizeInput(note.ifBlank { booking.paymentNote }, 300),
                depositStatus = depositStatus,
                borrowerMarkedPaid = if (actor.id == booking.borrowerId && newStatus == PaymentStatus.PAYMENT_ARRANGED_DIRECTLY) true else booking.borrowerMarkedPaid,
                ownerConfirmedPayment = if (actor.id == booking.ownerId && newStatus == PaymentStatus.PAID_MANUALLY_CONFIRMED) true else booking.ownerConfirmedPayment,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    // ── Handover & Return Condition Checklists ─────────────────────────────────

    suspend fun saveHandoverChecklist(
        actorId: Long?,
        bookingId: Long,
        phase: String, // PICKUP | RETURN
        powerOk: Boolean,
        exteriorOk: Boolean,
        accessoriesOk: Boolean,
        idVerified: Boolean,
        notes: String,
        photoEvidencePipe: String,
        confirmNow: Boolean
    ): Result<Unit> = runCatching {
        val actor = requireActiveUser(actorId)
        val booking = dao.getBookingById(bookingId) ?: error("Booking not found.")
        if (actor.id != booking.ownerId && actor.id != booking.borrowerId) {
            throw SecurityException("Only booking participants can record condition checklists.")
        }
        val now = System.currentTimeMillis()
        val existing = dao.getHandover(bookingId, phase)
        val isOwner = actor.id == booking.ownerId
        val ownerConf = (existing?.ownerConfirmed ?: false) || (confirmNow && isOwner)
        val borrowerConf = (existing?.borrowerConfirmed ?: false) || (confirmNow && !isOwner)

        dao.upsertHandover(
            HandoverRecordEntity(
                id = existing?.id ?: 0L,
                bookingId = bookingId,
                phase = phase,
                powerAndFunctionOk = powerOk,
                exteriorCleanOk = exteriorOk,
                accessoriesCompleteOk = accessoriesOk,
                serialOrIdentityVerified = idVerified,
                conditionNotes = PasswordHasher.sanitizeInput(notes, 500),
                photoEvidencePipe = photoEvidencePipe,
                ownerConfirmed = ownerConf,
                borrowerConfirmed = borrowerConf,
                ownerConfirmedAt = if (confirmNow && isOwner) now else existing?.ownerConfirmedAt,
                borrowerConfirmedAt = if (confirmNow && !isOwner) now else existing?.borrowerConfirmedAt,
                updatedAt = now
            )
        )

        // Advance status smoothly when both confirm
        if (ownerConf && borrowerConf) {
            val next = if (phase == "PICKUP") BookingStatus.ACTIVE_RENTAL else BookingStatus.RETURNED
            dao.updateBooking(booking.copy(status = next.name, updatedAt = now))
        }
    }

    // ── Messaging & Notifications ──────────────────────────────────────────────

    suspend fun sendMessage(
        actorId: Long?,
        receiverId: Long,
        body: String,
        listingId: Long? = null,
        bookingId: Long? = null
    ): Result<String> = runCatching {
        val sender = requireActiveUser(actorId)
        val clean = PasswordHasher.sanitizeInput(body, 1200)
        if (clean.isEmpty()) error("Message cannot be empty.")
        if (sender.id == receiverId) error("Cannot message yourself.")

        val threadKey = if (bookingId != null) {
            "booking_$bookingId"
        } else {
            val low = minOf(sender.id, receiverId)
            val high = maxOf(sender.id, receiverId)
            "listing_${listingId ?: 0}_u${low}_u${high}"
        }

        dao.insertMessage(
            MessageEntity(
                threadKey = threadKey,
                listingId = listingId,
                bookingId = bookingId,
                senderId = sender.id,
                receiverId = receiverId,
                body = clean,
                messageType = "TEXT"
            )
        )
        dao.insertNotification(
            NotificationEntity(
                userId = receiverId,
                type = "MESSAGE",
                title = "Message from ${sender.name}",
                body = clean.take(90),
                targetRoute = "CHAT",
                targetId = bookingId ?: listingId
            )
        )
        threadKey
    }

    suspend fun markThreadRead(threadKey: String, userId: Long) = dao.markThreadRead(threadKey, userId)
    suspend fun markNotificationRead(id: Long, userId: Long) = dao.markNotificationRead(id, userId)
    suspend fun markAllNotificationsRead(userId: Long) = dao.markAllNotificationsRead(userId)

    // ── Reviews & Reports ──────────────────────────────────────────────────────

    suspend fun submitReview(
        actorId: Long?,
        bookingId: Long,
        rating: Int,
        comment: String
    ): Result<Unit> = runCatching {
        val reviewer = requireActiveUser(actorId)
        val booking = dao.getBookingById(bookingId) ?: error("Booking not found.")
        if (reviewer.id != booking.ownerId && reviewer.id != booking.borrowerId) {
            throw SecurityException("Only booking participants can leave a transaction review.")
        }
        if (BookingStatus.from(booking.status) != BookingStatus.COMPLETED) {
            error("Reviews unlock after a booking is marked Completed.")
        }
        if (dao.hasReviewedBooking(bookingId, reviewer.id)) {
            error("You have already reviewed this booking.")
        }
        val cleanComment = PasswordHasher.sanitizeInput(comment, 600)
        if (cleanComment.length < 5) error("Please write a short review comment.")
        val revieweeId = if (reviewer.id == booking.ownerId) booking.borrowerId else booking.ownerId
        val clampedRating = rating.coerceIn(1, 5)

        dao.insertReview(
            ReviewEntity(
                bookingId = bookingId,
                listingId = booking.listingId,
                reviewerId = reviewer.id,
                revieweeId = revieweeId,
                reviewerName = reviewer.name,
                rating = clampedRating,
                comment = cleanComment
            )
        )

        // Recalculate reviewee average rating from real DB records
        val allForUser = dao.getReviewsForUser(revieweeId)
        val avg = if (allForUser.isNotEmpty()) {
            (allForUser.map { it.rating }.average() * 10.0).roundToInt() / 10.0
        } else 0.0
        dao.getUserById(revieweeId)?.let {
            dao.updateUser(it.copy(rating = avg, reviewCount = allForUser.size))
        }
    }

    suspend fun reportEntity(actorId: Long?, targetType: String, targetId: Long, reason: String): Result<Unit> = runCatching {
        val actor = requireActiveUser(actorId)
        val clean = PasswordHasher.sanitizeInput(reason, 400)
        if (clean.length < 5) error("Please provide a brief reason for your report.")
        dao.insertReport(
            ReportEntity(
                targetType = targetType,
                targetId = targetId,
                reporterId = actor.id,
                reason = clean
            )
        )
        if (targetType == "REVIEW") {
            dao.getReviewById(targetId)?.let {
                dao.updateReview(it.copy(isReported = true, reportReason = clean))
            }
        }
    }

    // ── Disputes ───────────────────────────────────────────────────────────────

    suspend fun openDispute(
        actorId: Long?,
        bookingId: Long,
        category: DisputeCategory,
        description: String,
        evidenceNotes: String
    ): Result<Long> = runCatching {
        val actor = requireActiveUser(actorId)
        val booking = dao.getBookingById(bookingId) ?: error("Booking not found.")
        if (actor.id != booking.ownerId && actor.id != booking.borrowerId) {
            throw SecurityException("Only booking participants can open a dispute.")
        }
        val cleanDesc = PasswordHasher.sanitizeInput(description, 1000)
        if (cleanDesc.length < 10) error("Please describe the issue clearly (at least 10 characters).")
        val reportedId = if (actor.id == booking.ownerId) booking.borrowerId else booking.ownerId

        val id = dao.insertDispute(
            DisputeEntity(
                bookingId = bookingId,
                reporterId = actor.id,
                reportedUserId = reportedId,
                category = category.name,
                description = cleanDesc,
                evidencePipe = PasswordHasher.sanitizeInput(evidenceNotes, 600),
                status = DisputeStatus.OPEN.name
            )
        )
        dao.updateBooking(
            booking.copy(
                status = BookingStatus.DISPUTED.name,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.insertNotification(
            NotificationEntity(
                userId = reportedId,
                type = "SYSTEM",
                title = "Dispute opened on ${booking.bookingCode}",
                body = "${category.label} logged for admin review. No automated penalties applied.",
                targetRoute = "BOOKING_DETAIL",
                targetId = bookingId
            )
        )
        id
    }

    // ── Support Tickets ────────────────────────────────────────────────────────

    suspend fun createSupportTicket(
        actorId: Long?,
        subject: String,
        category: String,
        description: String,
        relatedBookingId: Long?,
        priority: TicketPriority,
        attachmentLabel: String
    ): Result<Long> = runCatching {
        val user = requireActiveUser(actorId)
        val cleanSub = PasswordHasher.sanitizeInput(subject, 140)
        val cleanDesc = PasswordHasher.sanitizeInput(description, 1500)
        if (cleanSub.length < 4) error("Please enter a concise ticket subject.")
        if (cleanDesc.length < 10) error("Please describe how we can help.")
        val code = "SUP-${4100 + (System.currentTimeMillis() % 5800).toInt()}"
        val now = System.currentTimeMillis()
        val id = dao.insertTicket(
            SupportTicketEntity(
                ticketCode = code,
                userId = user.id,
                subject = cleanSub,
                category = category,
                description = cleanDesc,
                relatedBookingId = relatedBookingId,
                attachmentLabel = PasswordHasher.sanitizeInput(attachmentLabel, 120),
                priority = priority.name,
                status = TicketStatus.OPEN.name,
                createdAt = now,
                updatedAt = now
            )
        )
        dao.insertSupportMessage(
            SupportMessageEntity(
                ticketId = id,
                senderId = user.id,
                senderName = user.name,
                isStaff = false,
                body = cleanDesc,
                attachmentLabel = attachmentLabel,
                createdAt = now
            )
        )
        id
    }

    suspend fun replyToTicket(
        actorId: Long?,
        ticketId: Long,
        body: String,
        isInternalNote: Boolean = false,
        attachmentLabel: String = ""
    ): Result<Unit> = runCatching {
        val actor = requireActiveUser(actorId)
        val ticket = dao.getTicketById(ticketId) ?: error("Ticket not found.")
        val isAdmin = UserRole.from(actor.role).isAdminOrAbove()
        if (ticket.userId != actor.id && !isAdmin) {
            throw SecurityException("You can only view and reply to your own support tickets.")
        }
        if (isInternalNote && !isAdmin) {
            throw SecurityException("Only support administrators can add internal notes.")
        }
        val clean = PasswordHasher.sanitizeInput(body, 1500)
        if (clean.isEmpty()) error("Reply cannot be empty.")

        dao.insertSupportMessage(
            SupportMessageEntity(
                ticketId = ticketId,
                senderId = actor.id,
                senderName = actor.name,
                isStaff = isAdmin,
                isInternal = isInternalNote,
                body = clean,
                attachmentLabel = PasswordHasher.sanitizeInput(attachmentLabel, 120)
            )
        )
        val nextStatus = when {
            isInternalNote -> ticket.status
            isAdmin -> TicketStatus.WAITING_FOR_USER.name
            else -> TicketStatus.IN_PROGRESS.name
        }
        dao.updateTicket(ticket.copy(status = nextStatus, updatedAt = System.currentTimeMillis()))

        if (isAdmin && !isInternalNote) {
            dao.insertNotification(
                NotificationEntity(
                    userId = ticket.userId,
                    type = "SUPPORT_RESPONSE",
                    title = "Support reply on ${ticket.ticketCode}",
                    body = clean.take(90),
                    targetRoute = "SUPPORT",
                    targetId = ticket.id
                )
            )
            logAdmin(actor, "SUPPORT_TICKET_REPLIED", "support_tickets", ticket.ticketCode, ticket.status, nextStatus)
        }
    }

    // ── Admin & Super Admin Control Center Operations ──────────────────────────

    suspend fun adminSetUserSuspended(actorId: Long?, targetUserId: Long, suspend: Boolean, reason: String): Result<Unit> = runCatching {
        val admin = requireAdmin(actorId)
        val target = dao.getUserById(targetUserId) ?: error("User not found.")
        if (target.id == admin.id) error("You cannot suspend your own account.")
        if (UserRole.from(target.role) == UserRole.SUPER_ADMIN) {
            throw SecurityException("A Super Admin account cannot be suspended.")
        }
        dao.updateUser(target.copy(isSuspended = suspend, suspensionReason = if (suspend) reason.ifBlank { "Suspended by administrator" } else ""))
        logAdmin(
            admin,
            if (suspend) "USER_SUSPENDED" else "USER_REACTIVATED",
            "profiles",
            target.id.toString(),
            "suspended=${target.isSuspended}",
            "suspended=$suspend (${reason.trim()})"
        )
    }

    suspend fun superAdminChangeRole(actorId: Long?, targetUserId: Long, newRole: UserRole): Result<Unit> = runCatching {
        val superAdmin = requireSuperAdmin(actorId)
        val target = dao.getUserById(targetUserId) ?: error("User not found.")
        if (target.id == superAdmin.id && newRole != UserRole.SUPER_ADMIN) {
            error("You cannot demote yourself as the active Super Admin.")
        }
        val prev = target.role
        dao.updateUser(target.copy(role = newRole.name))
        logAdmin(superAdmin, "ROLE_UPDATED", "user_roles", target.id.toString(), prev, newRole.name)
    }

    suspend fun adminModerateListing(actorId: Long?, listingId: Long, newStatus: ListingStatus, note: String): Result<Unit> = runCatching {
        val admin = requireAdmin(actorId)
        val listing = dao.getListingById(listingId) ?: error("Listing not found.")
        val prev = listing.status
        dao.updateListing(
            listing.copy(
                status = newStatus.name,
                moderationNote = PasswordHasher.sanitizeInput(note, 300),
                updatedAt = System.currentTimeMillis()
            )
        )
        logAdmin(admin, "LISTING_MODERATED", "listings", listing.id.toString(), prev, "${newStatus.name} ${note.trim()}")
        dao.insertNotification(
            NotificationEntity(
                userId = listing.ownerId,
                type = "SYSTEM",
                title = "Listing status updated: ${newStatus.label}",
                body = "${listing.itemName} is now ${newStatus.label}. ${note.trim()}",
                targetRoute = "ITEM_DETAIL",
                targetId = listing.id
            )
        )
    }

    suspend fun adminResolveDispute(actorId: Long?, disputeId: Long, newStatus: DisputeStatus, decision: String): Result<Unit> = runCatching {
        val admin = requireAdmin(actorId)
        val dispute = dao.getDisputeById(disputeId) ?: error("Dispute not found.")
        val cleanDecision = PasswordHasher.sanitizeInput(decision, 800)
        if (cleanDecision.length < 5) error("Please record a clear resolution decision.")
        val prev = dispute.status
        dao.updateDispute(
            dispute.copy(
                status = newStatus.name,
                resolutionDecision = cleanDecision,
                resolvedByAdminId = admin.id,
                resolvedAt = if (newStatus in setOf(DisputeStatus.RESOLVED, DisputeStatus.DISMISSED)) System.currentTimeMillis() else null
            )
        )
        if (newStatus in setOf(DisputeStatus.RESOLVED, DisputeStatus.DISMISSED)) {
            dao.getBookingById(dispute.bookingId)?.let { b ->
                dao.updateBooking(b.copy(status = BookingStatus.COMPLETED.name, updatedAt = System.currentTimeMillis()))
            }
        }
        logAdmin(admin, "DISPUTE_UPDATED", "disputes", dispute.id.toString(), prev, "${newStatus.name}: $cleanDecision")
    }

    suspend fun adminUpdateTicket(
        actorId: Long?,
        ticketId: Long,
        status: TicketStatus,
        assignToSelf: Boolean,
        internalNote: String?
    ): Result<Unit> = runCatching {
        val admin = requireAdmin(actorId)
        val ticket = dao.getTicketById(ticketId) ?: error("Ticket not found.")
        val prev = ticket.status
        dao.updateTicket(
            ticket.copy(
                status = status.name,
                assignedAdminId = if (assignToSelf) admin.id else ticket.assignedAdminId,
                internalNotes = internalNote?.let { PasswordHasher.sanitizeInput(it, 600) } ?: ticket.internalNotes,
                updatedAt = System.currentTimeMillis()
            )
        )
        logAdmin(admin, "TICKET_UPDATED", "support_tickets", ticket.ticketCode, prev, status.name)
    }

    suspend fun adminSaveCategory(actorId: Long?, category: CategoryEntity): Result<Unit> = runCatching {
        val admin = requireAdmin(actorId)
        if (category.name.isBlank()) error("Category name cannot be empty.")
        if (category.id == 0L) {
            val slug = category.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
            val id = dao.insertCategory(category.copy(slug = slug))
            logAdmin(admin, "CATEGORY_CREATED", "categories", id.toString(), "", category.name)
        } else {
            dao.updateCategory(category)
            logAdmin(admin, "CATEGORY_UPDATED", "categories", category.id.toString(), "", "${category.name} (active=${category.isActive})")
        }
    }

    suspend fun superAdminSaveFaq(actorId: Long?, faq: FaqArticleEntity): Result<Unit> = runCatching {
        val admin = requireSuperAdmin(actorId)
        if (faq.question.isBlank() || faq.answer.isBlank()) error("Question and answer are required.")
        if (faq.id == 0L) {
            val id = dao.insertFaq(faq.copy(updatedAt = System.currentTimeMillis()))
            logAdmin(admin, "FAQ_CREATED", "faq_articles", id.toString(), "", faq.question.take(60))
        } else {
            dao.updateFaq(faq.copy(updatedAt = System.currentTimeMillis()))
            logAdmin(admin, "FAQ_UPDATED", "faq_articles", faq.id.toString(), "", faq.question.take(60))
        }
    }

    suspend fun superAdminDeleteFaq(actorId: Long?, faqId: Long): Result<Unit> = runCatching {
        val admin = requireSuperAdmin(actorId)
        dao.deleteFaq(faqId)
        logAdmin(admin, "FAQ_DELETED", "faq_articles", faqId.toString(), "present", "deleted")
    }

    suspend fun superAdminSaveSetting(actorId: Long?, key: String, value: String, label: String, description: String): Result<Unit> = runCatching {
        val admin = requireSuperAdmin(actorId)
        val prev = dao.getSettingValue(key) ?: ""
        dao.upsertSetting(
            PlatformSettingEntity(
                settingKey = key,
                settingValue = PasswordHasher.sanitizeInput(value, 500),
                label = label,
                description = description,
                updatedAt = System.currentTimeMillis(),
                updatedBy = admin.email
            )
        )
        logAdmin(admin, "SETTING_UPDATED", "platform_settings", key, prev, value.take(120))
    }

    suspend fun adminResolveReport(actorId: Long?, reportId: Long, status: String, note: String): Result<Unit> = runCatching {
        val admin = requireAdmin(actorId)
        dao.updateReportStatus(reportId, status, PasswordHasher.sanitizeInput(note, 300))
        logAdmin(admin, "REPORT_UPDATED", "reports", reportId.toString(), "OPEN", "$status: $note")
    }

    fun buildPaymentsCsv(bookings: List<BookingEntity>, usersById: Map<Long, UserEntity>, listingsById: Map<Long, ListingEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("booking_code,listing,owner,borrower,unit,qty,agreed_inr,delivery_inr,deposit_inr,total_inr,booking_status,payment_status,self_reported,deposit_status")
        bookings.forEach { b ->
            val pStatus = PaymentStatus.from(b.paymentStatus)
            val lName = (listingsById[b.listingId]?.itemName ?: "Listing #${b.listingId}").replace(",", " ")
            val owner = (usersById[b.ownerId]?.name ?: "#${b.ownerId}").replace(",", " ")
            val borrower = (usersById[b.borrowerId]?.name ?: "#${b.borrowerId}").replace(",", " ")
            sb.appendLine("${b.bookingCode},\"$lName\",\"$owner\",\"$borrower\",${b.rentalUnit},${b.quantity},${b.agreedRentalPrice},${b.deliveryCharge},${b.securityDeposit},${b.totalAgreedAmount},${b.status},${b.paymentStatus},${pStatus.isSelfReported},${b.depositStatus}")
        }
        return sb.toString()
    }
}
