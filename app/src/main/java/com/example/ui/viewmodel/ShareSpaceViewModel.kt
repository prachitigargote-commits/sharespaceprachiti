package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.ShareSpaceDatabase
import com.example.data.model.AuditLogEntity
import com.example.data.model.BookingEntity
import com.example.data.model.BookingStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.DeliveryMode
import com.example.data.model.DisputeCategory
import com.example.data.model.DisputeEntity
import com.example.data.model.DisputeStatus
import com.example.data.model.FaqArticleEntity
import com.example.data.model.HandoverRecordEntity
import com.example.data.model.ListingEntity
import com.example.data.model.ListingStatus
import com.example.data.model.MessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.PaymentStatus
import com.example.data.model.PlatformSettingEntity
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
import com.example.data.repository.ShareSpaceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Type-safe routes covering all Public, User, Support, and Super Admin screens. */
sealed interface AppRoute {
    // Public
    data object Home : AppRoute
    data class Discover(val initialCategoryId: Long? = null, val initialQuery: String = "", val freeOnly: Boolean = false) : AppRoute
    data object Categories : AppRoute
    data class ItemDetail(val listingId: Long) : AppRoute
    data object HowItWorks : AppRoute
    data object About : AppRoute
    data object Safety : AppRoute
    data class HelpCenter(val initialTab: Int = 0, val ticketId: Long? = null) : AppRoute
    data class Auth(val mode: String = "LOGIN") : AppRoute // LOGIN | REGISTER | CLAIM_ADMIN | RESET

    // User Workspace
    data object Dashboard : AppRoute
    data class Profile(val userId: Long? = null) : AppRoute
    data object EditProfile : AppRoute
    data class ListingForm(val editingListingId: Long? = null) : AppRoute
    data object MyListings : AppRoute
    data object Favorites : AppRoute
    data class Bookings(val initialTab: Int = 0) : AppRoute // 0=All/Borrowing, 1=Lending, 2=Requests, 3=History
    data class BookingDetail(val bookingId: Long) : AppRoute
    data class Negotiation(val bookingId: Long) : AppRoute
    data class Chat(val activeThreadKey: String? = null, val peerId: Long? = null, val listingId: Long? = null, val bookingId: Long? = null) : AppRoute
    data object Notifications : AppRoute
    data object Reviews : AppRoute
    data object Settings : AppRoute

    // Dedicated Admin & Super Admin Control Center
    data class Admin(val section: AdminSection = AdminSection.OVERVIEW) : AppRoute
}

enum class AdminSection(val label: String) {
    OVERVIEW("Overview"),
    USERS("Users"),
    LISTINGS("Listings"),
    BOOKINGS("Bookings"),
    PAYMENTS("Payments"),
    DISPUTES("Disputes"),
    SUPPORT("Support"),
    ANALYTICS("Analytics"),
    CATEGORIES("Categories"),
    FAQS("FAQs"),
    SETTINGS("Settings"),
    AUDIT_LOGS("Audit Logs")
}

data class ShareSpaceUiState(
    val isReady: Boolean = false,
    val currentUserId: Long? = null,
    val superAdminClaimed: Boolean = false,
    val darkMode: Boolean = false,
    val reducedMotion: Boolean = false,
    val static3DFallback: Boolean = false,
    val users: List<UserEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val listings: List<ListingEntity> = emptyList(),
    val favoriteIds: Set<Long> = emptySet(),
    val recentlyViewedIds: List<Long> = emptyList(),
    val bookings: List<BookingEntity> = emptyList(),
    val offers: List<RentalOfferEntity> = emptyList(),
    val handovers: List<HandoverRecordEntity> = emptyList(),
    val messages: List<MessageEntity> = emptyList(),
    val notifications: List<NotificationEntity> = emptyList(),
    val reviews: List<ReviewEntity> = emptyList(),
    val disputes: List<DisputeEntity> = emptyList(),
    val tickets: List<SupportTicketEntity> = emptyList(),
    val supportMessages: List<SupportMessageEntity> = emptyList(),
    val faqs: List<FaqArticleEntity> = emptyList(),
    val reports: List<ReportEntity> = emptyList(),
    val settings: List<PlatformSettingEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val backStack: List<AppRoute> = listOf(AppRoute.Home),
    val snackbarMessage: String? = null,
    val isBusy: Boolean = false
) {
    val currentRoute: AppRoute get() = backStack.lastOrNull() ?: AppRoute.Home
    val usersById: Map<Long, UserEntity> get() = users.associateBy { it.id }
    val categoriesById: Map<Long, CategoryEntity> get() = categories.associateBy { it.id }
    val listingsById: Map<Long, ListingEntity> get() = listings.associateBy { it.id }
    val currentUser: UserEntity? get() = currentUserId?.let { id -> users.firstOrNull { it.id == id } }
    val isAdmin: Boolean get() = currentUser?.let { UserRole.from(it.role).isAdminOrAbove() } == true
    val isSuperAdmin: Boolean get() = currentUser?.let { UserRole.from(it.role) == UserRole.SUPER_ADMIN } == true
    val activeListings: List<ListingEntity> get() = listings.filter { it.status == ListingStatus.ACTIVE.name }
    val unreadNotificationsCount: Int get() = notifications.count { !it.isRead }
    val unreadMessagesCount: Int
        get() = currentUserId?.let { uid -> messages.count { it.receiverId == uid && !it.isRead } } ?: 0

    fun setting(key: String, default: String = ""): String =
        settings.firstOrNull { it.settingKey == key }?.settingValue ?: default
}

@OptIn(ExperimentalCoroutinesApi::class)
class ShareSpaceViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ShareSpaceDatabase.getInstance(application)
    val repo = ShareSpaceRepository(db.dao())

    private val sessionUserId = MutableStateFlow<Long?>(null)
    private val _state = MutableStateFlow(ShareSpaceUiState())
    val state: StateFlow<ShareSpaceUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.initializeDatabase()
            _state.update { it.copy(isReady = true) }
        }
        viewModelScope.launch { repo.observeUsers().collect { v -> _state.update { it.copy(users = v) } } }
        viewModelScope.launch { repo.observeClaimedSuperAdminCount().collect { c -> _state.update { it.copy(superAdminClaimed = c > 0) } } }
        viewModelScope.launch { repo.observeCategories().collect { v -> _state.update { it.copy(categories = v) } } }
        viewModelScope.launch { repo.observeListings().collect { v -> _state.update { it.copy(listings = v) } } }
        viewModelScope.launch { repo.observeBookings().collect { v -> _state.update { it.copy(bookings = v) } } }
        viewModelScope.launch { repo.observeOffers().collect { v -> _state.update { it.copy(offers = v) } } }
        viewModelScope.launch { repo.observeHandovers().collect { v -> _state.update { it.copy(handovers = v) } } }
        viewModelScope.launch { repo.observeMessages().collect { v -> _state.update { it.copy(messages = v) } } }
        viewModelScope.launch { repo.observeReviews().collect { v -> _state.update { it.copy(reviews = v) } } }
        viewModelScope.launch { repo.observeDisputes().collect { v -> _state.update { it.copy(disputes = v) } } }
        viewModelScope.launch { repo.observeTickets().collect { v -> _state.update { it.copy(tickets = v) } } }
        viewModelScope.launch { repo.observeSupportMessages().collect { v -> _state.update { it.copy(supportMessages = v) } } }
        viewModelScope.launch { repo.observeFaqs().collect { v -> _state.update { it.copy(faqs = v) } } }
        viewModelScope.launch { repo.observeReports().collect { v -> _state.update { it.copy(reports = v) } } }
        viewModelScope.launch { repo.observeSettings().collect { v -> _state.update { it.copy(settings = v) } } }
        viewModelScope.launch { repo.observeAuditLogs().collect { v -> _state.update { it.copy(auditLogs = v) } } }

        viewModelScope.launch {
            sessionUserId.flatMapLatest { uid ->
                if (uid == null) flowOf(emptyList()) else repo.observeFavoriteIds(uid)
            }.collect { ids -> _state.update { it.copy(favoriteIds = ids.toSet()) } }
        }
        viewModelScope.launch {
            sessionUserId.flatMapLatest { uid ->
                if (uid == null) flowOf(emptyList()) else repo.observeRecentlyViewedIds(uid)
            }.collect { ids -> _state.update { it.copy(recentlyViewedIds = ids) } }
        }
        viewModelScope.launch {
            sessionUserId.flatMapLatest { uid ->
                if (uid == null) flowOf(emptyList()) else repo.observeNotifications(uid)
            }.collect { list -> _state.update { it.copy(notifications = list) } }
        }
    }

    // ── Navigation ─────────────────────────────────────────────────────────────

    fun navigate(route: AppRoute, clearStack: Boolean = false) {
        val current = _state.value
        // Protect private routes
        val requiresAuth = route is AppRoute.Dashboard ||
            route is AppRoute.EditProfile ||
            route is AppRoute.ListingForm ||
            route is AppRoute.MyListings ||
            route is AppRoute.Favorites ||
            route is AppRoute.Bookings ||
            route is AppRoute.BookingDetail ||
            route is AppRoute.Negotiation ||
            route is AppRoute.Chat ||
            route is AppRoute.Notifications ||
            route is AppRoute.Reviews ||
            route is AppRoute.Settings ||
            (route is AppRoute.Profile && route.userId == null)

        if (route is AppRoute.Admin) {
            if (!current.isAdmin) {
                showMessage(
                    if (current.currentUser == null) "Sign in with an administrator account to open the Admin Center."
                    else "Administrator access required."
                )
                if (current.currentUser == null) {
                    pushRoute(AppRoute.Auth(if (!current.superAdminClaimed) "CLAIM_ADMIN" else "LOGIN"), false)
                }
                return
            }
        } else if (requiresAuth && current.currentUserId == null) {
            showMessage("Sign in or create an account to continue.")
            pushRoute(AppRoute.Auth("LOGIN"), false)
            return
        }

        if (route is AppRoute.ItemDetail) {
            viewModelScope.launch { repo.recordListingView(route.listingId, _state.value.currentUserId) }
        }

        pushRoute(route, clearStack)
    }

    private fun pushRoute(route: AppRoute, clearStack: Boolean) {
        _state.update { st ->
            if (clearStack) {
                st.copy(backStack = listOf(route))
            } else if (st.backStack.lastOrNull() == route) {
                st
            } else {
                st.copy(backStack = (st.backStack + route).takeLast(24))
            }
        }
    }

    fun navigateBack(): Boolean {
        val stack = _state.value.backStack
        if (stack.size <= 1) return false
        _state.update { it.copy(backStack = stack.dropLast(1)) }
        return true
    }

    fun showMessage(msg: String) {
        _state.update { it.copy(snackbarMessage = msg) }
    }

    fun clearMessage() {
        _state.update { it.copy(snackbarMessage = null) }
    }

    fun setDarkMode(enabled: Boolean) = _state.update { it.copy(darkMode = enabled) }
    fun setReducedMotion(enabled: Boolean) = _state.update { it.copy(reducedMotion = enabled) }
    fun setStatic3DFallback(enabled: Boolean) = _state.update { it.copy(static3DFallback = enabled) }

    // ── Auth ───────────────────────────────────────────────────────────────────

    fun claimSuperAdmin(name: String, email: String, password: String, city: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val res = repo.claimSuperAdminBootstrap(name, email, password, city)
            res.onSuccess { user ->
                sessionUserId.value = user.id
                _state.update { it.copy(currentUserId = user.id) }
                showMessage("Super Admin initialized for ${user.name}. Bootstrap is now locked.")
                pushRoute(AppRoute.Admin(AdminSection.OVERVIEW), clearStack = true)
                onDone(null)
            }.onFailure { err -> onDone(err.message ?: "Unable to claim Super Admin.") }
        }
    }

    fun register(name: String, email: String, password: String, phone: String, city: String, area: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val res = repo.registerUser(name, email, password, phone, city, area)
            res.onSuccess { user ->
                sessionUserId.value = user.id
                _state.update { it.copy(currentUserId = user.id) }
                showMessage("Welcome to SHARESPACE, ${user.name}.")
                pushRoute(AppRoute.Dashboard, clearStack = true)
                onDone(null)
            }.onFailure { err -> onDone(err.message ?: "Registration failed.") }
        }
    }

    fun login(email: String, password: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            val res = repo.login(email, password)
            res.onSuccess { user ->
                sessionUserId.value = user.id
                _state.update { it.copy(currentUserId = user.id) }
                showMessage("Signed in as ${user.name}.")
                if (UserRole.from(user.role).isAdminOrAbove()) {
                    pushRoute(AppRoute.Dashboard, clearStack = true)
                } else {
                    pushRoute(AppRoute.Home, clearStack = true)
                }
                onDone(null)
            }.onFailure { err -> onDone(err.message ?: "Sign in failed.") }
        }
    }

    fun logout() {
        sessionUserId.value = null
        _state.update { it.copy(currentUserId = null, favoriteIds = emptySet(), notifications = emptyList()) }
        pushRoute(AppRoute.Home, clearStack = true)
        showMessage("Signed out safely.")
    }

    fun requestPasswordReset(email: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch { onResult(repo.requestPasswordReset(email)) }
    }

    fun completePasswordReset(email: String, code: String, newPassword: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch { onResult(repo.completePasswordReset(email, code, newPassword)) }
    }

    fun updateProfile(name: String, phone: String, city: String, area: String, bio: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.updateProfile(sessionUserId.value, name, phone, city, area, bio)
                .onSuccess { showMessage("Profile updated."); onDone() }
                .onFailure { showMessage(it.message ?: "Update failed.") }
        }
    }

    fun verifyEmailLocal() {
        viewModelScope.launch {
            repo.markEmailVerifiedLocal(sessionUserId.value)
                .onSuccess { showMessage("Email marked verified (local status).") }
                .onFailure { showMessage(it.message ?: "Action failed.") }
        }
    }

    fun changePassword(current: String, next: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            repo.changePassword(sessionUserId.value, current, next)
                .onSuccess { showMessage("Password updated."); onResult(null) }
                .onFailure { onResult(it.message ?: "Unable to update password.") }
        }
    }

    // ── Listings & Favorites ───────────────────────────────────────────────────

    fun toggleFavorite(listingId: Long) {
        if (sessionUserId.value == null) {
            showMessage("Sign in to save favorites.")
            pushRoute(AppRoute.Auth("LOGIN"), false)
            return
        }
        viewModelScope.launch {
            repo.toggleFavorite(sessionUserId.value, listingId)
                .onSuccess { added -> showMessage(if (added) "Saved to Favorites." else "Removed from Favorites.") }
                .onFailure { showMessage(it.message ?: "Could not update favorite.") }
        }
    }

    fun saveListing(draft: ListingEntity, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            repo.saveListing(sessionUserId.value, draft)
                .onSuccess { id ->
                    showMessage(if (draft.id == 0L) "Listing published." else "Listing updated.")
                    onSaved(id)
                }
                .onFailure { showMessage(it.message ?: "Could not save listing.") }
        }
    }

    fun setListingOwnerStatus(listingId: Long, status: ListingStatus) {
        viewModelScope.launch {
            repo.setListingOwnerStatus(sessionUserId.value, listingId, status)
                .onSuccess { showMessage("Listing marked ${status.label}.") }
                .onFailure { showMessage(it.message ?: "Status update failed.") }
        }
    }

    // ── Bookings, Smart Offers & Handover ──────────────────────────────────────

    fun submitRentalRequest(
        listingId: Long,
        unit: RentalUnit,
        quantity: Int,
        startMillis: Long,
        proposedPrice: Int?,
        deliveryMode: DeliveryMode,
        pickupLocation: String,
        returnLocation: String,
        specialRequirements: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            repo.submitRentalRequest(
                actorId = sessionUserId.value,
                listingId = listingId,
                unit = unit,
                quantity = quantity,
                startMillis = startMillis,
                proposedPrice = proposedPrice,
                deliveryMode = deliveryMode,
                pickupLocation = pickupLocation,
                returnLocation = returnLocation,
                specialRequirements = specialRequirements
            ).onSuccess { id ->
                showMessage("Rental request sent. Awaiting owner confirmation.")
                onCreated(id)
            }.onFailure { showMessage(it.message ?: "Request failed.") }
        }
    }

    fun submitCounterOffer(
        bookingId: Long,
        price: Int,
        deliveryCharge: Int,
        unit: RentalUnit,
        quantity: Int,
        startMillis: Long,
        deliveryMode: DeliveryMode,
        pickup: String,
        ret: String,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repo.submitCounterOffer(sessionUserId.value, bookingId, price, deliveryCharge, unit, quantity, startMillis, deliveryMode, pickup, ret, note)
                .onSuccess { showMessage("Counteroffer recorded and sent."); onSuccess() }
                .onFailure { showMessage(it.message ?: "Failed to submit counteroffer.") }
        }
    }

    fun acceptOffer(offerId: Long) {
        viewModelScope.launch {
            repo.acceptOffer(sessionUserId.value, offerId)
                .onSuccess { showMessage("Offer accepted! Booking confirmed & exact handover unlocked.") }
                .onFailure { showMessage(it.message ?: "Could not accept offer.") }
        }
    }

    fun rejectOffer(offerId: Long, reason: String) {
        viewModelScope.launch {
            repo.rejectOffer(sessionUserId.value, offerId, reason)
                .onSuccess { showMessage("Offer declined.") }
                .onFailure { showMessage(it.message ?: "Could not decline offer.") }
        }
    }

    fun advanceBookingStatus(bookingId: Long, status: BookingStatus, reason: String = "") {
        viewModelScope.launch {
            repo.advanceBookingStatus(sessionUserId.value, bookingId, status, reason)
                .onSuccess { showMessage("Booking updated to ${status.label}.") }
                .onFailure { showMessage(it.message ?: "Status change failed.") }
        }
    }

    fun updateDirectPayment(bookingId: Long, status: PaymentStatus, note: String, depositStatus: String) {
        viewModelScope.launch {
            repo.updateDirectPaymentStatus(sessionUserId.value, bookingId, status, note, depositStatus)
                .onSuccess { showMessage("Payment status recorded (${status.label}).") }
                .onFailure { showMessage(it.message ?: "Payment update failed.") }
        }
    }

    fun saveHandover(
        bookingId: Long,
        phase: String,
        powerOk: Boolean,
        exteriorOk: Boolean,
        accessoriesOk: Boolean,
        idVerified: Boolean,
        notes: String,
        photoEvidencePipe: String,
        confirmNow: Boolean
    ) {
        viewModelScope.launch {
            repo.saveHandoverChecklist(sessionUserId.value, bookingId, phase, powerOk, exteriorOk, accessoriesOk, idVerified, notes, photoEvidencePipe, confirmNow)
                .onSuccess { showMessage(if (confirmNow) "$phase checklist confirmed." else "$phase checklist saved.") }
                .onFailure { showMessage(it.message ?: "Could not save checklist.") }
        }
    }

    // ── Chat, Notifications, Reviews, Disputes, Support ────────────────────────

    fun sendMessage(receiverId: Long, body: String, listingId: Long? = null, bookingId: Long? = null, onSent: (String) -> Unit = {}) {
        viewModelScope.launch {
            repo.sendMessage(sessionUserId.value, receiverId, body, listingId, bookingId)
                .onSuccess { key -> onSent(key) }
                .onFailure { showMessage(it.message ?: "Message failed.") }
        }
    }

    fun markThreadRead(threadKey: String) {
        val uid = sessionUserId.value ?: return
        viewModelScope.launch { repo.markThreadRead(threadKey, uid) }
    }

    fun markNotificationRead(id: Long) {
        val uid = sessionUserId.value ?: return
        viewModelScope.launch { repo.markNotificationRead(id, uid) }
    }

    fun markAllNotificationsRead() {
        val uid = sessionUserId.value ?: return
        viewModelScope.launch { repo.markAllNotificationsRead(uid); showMessage("All notifications marked read.") }
    }

    fun submitReview(bookingId: Long, rating: Int, comment: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.submitReview(sessionUserId.value, bookingId, rating, comment)
                .onSuccess { showMessage("Review published."); onDone() }
                .onFailure { showMessage(it.message ?: "Review failed.") }
        }
    }

    fun reportEntity(targetType: String, targetId: Long, reason: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.reportEntity(sessionUserId.value, targetType, targetId, reason)
                .onSuccess { showMessage("Report logged for moderator review."); onDone() }
                .onFailure { showMessage(it.message ?: "Report failed.") }
        }
    }

    fun openDispute(bookingId: Long, category: DisputeCategory, description: String, evidence: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.openDispute(sessionUserId.value, bookingId, category, description, evidence)
                .onSuccess { showMessage("Dispute submitted for admin review."); onDone() }
                .onFailure { showMessage(it.message ?: "Could not submit dispute.") }
        }
    }

    fun createSupportTicket(
        subject: String,
        category: String,
        description: String,
        relatedBookingId: Long?,
        priority: TicketPriority,
        attachment: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            repo.createSupportTicket(sessionUserId.value, subject, category, description, relatedBookingId, priority, attachment)
                .onSuccess { id -> showMessage("Support ticket created."); onCreated(id) }
                .onFailure { showMessage(it.message ?: "Could not create ticket.") }
        }
    }

    fun replyToTicket(ticketId: Long, body: String, isInternal: Boolean = false, attachment: String = "", onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.replyToTicket(sessionUserId.value, ticketId, body, isInternal, attachment)
                .onSuccess { showMessage(if (isInternal) "Internal note added." else "Reply sent."); onDone() }
                .onFailure { showMessage(it.message ?: "Reply failed.") }
        }
    }

    // ── Admin / Super Admin Actions ────────────────────────────────────────────

    fun adminToggleSuspendUser(userId: Long, suspend: Boolean, reason: String) {
        viewModelScope.launch {
            repo.adminSetUserSuspended(sessionUserId.value, userId, suspend, reason)
                .onSuccess { showMessage(if (suspend) "User suspended." else "User reactivated.") }
                .onFailure { showMessage(it.message ?: "Action denied.") }
        }
    }

    fun superAdminChangeRole(userId: Long, role: UserRole) {
        viewModelScope.launch {
            repo.superAdminChangeRole(sessionUserId.value, userId, role)
                .onSuccess { showMessage("Role updated to ${role.label}.") }
                .onFailure { showMessage(it.message ?: "Action denied.") }
        }
    }

    fun adminModerateListing(listingId: Long, status: ListingStatus, note: String) {
        viewModelScope.launch {
            repo.adminModerateListing(sessionUserId.value, listingId, status, note)
                .onSuccess { showMessage("Listing updated to ${status.label}.") }
                .onFailure { showMessage(it.message ?: "Moderation failed.") }
        }
    }

    fun adminResolveDispute(disputeId: Long, status: DisputeStatus, decision: String) {
        viewModelScope.launch {
            repo.adminResolveDispute(sessionUserId.value, disputeId, status, decision)
                .onSuccess { showMessage("Dispute updated to ${status.label}.") }
                .onFailure { showMessage(it.message ?: "Failed to update dispute.") }
        }
    }

    fun adminUpdateTicket(ticketId: Long, status: TicketStatus, assignToSelf: Boolean, internalNote: String? = null) {
        viewModelScope.launch {
            repo.adminUpdateTicket(sessionUserId.value, ticketId, status, assignToSelf, internalNote)
                .onSuccess { showMessage("Ticket updated.") }
                .onFailure { showMessage(it.message ?: "Ticket update failed.") }
        }
    }

    fun adminSaveCategory(category: CategoryEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.adminSaveCategory(sessionUserId.value, category)
                .onSuccess { showMessage("Category saved."); onDone() }
                .onFailure { showMessage(it.message ?: "Save failed.") }
        }
    }

    fun superAdminSaveFaq(faq: FaqArticleEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.superAdminSaveFaq(sessionUserId.value, faq)
                .onSuccess { showMessage("FAQ saved."); onDone() }
                .onFailure { showMessage(it.message ?: "FAQ save failed.") }
        }
    }

    fun superAdminDeleteFaq(faqId: Long) {
        viewModelScope.launch {
            repo.superAdminDeleteFaq(sessionUserId.value, faqId)
                .onSuccess { showMessage("FAQ deleted.") }
                .onFailure { showMessage(it.message ?: "Delete failed.") }
        }
    }

    fun superAdminSaveSetting(key: String, value: String, label: String, description: String) {
        viewModelScope.launch {
            repo.superAdminSaveSetting(sessionUserId.value, key, value, label, description)
                .onSuccess { showMessage("Setting saved.") }
                .onFailure { showMessage(it.message ?: "Setting update failed.") }
        }
    }

    fun adminResolveReport(reportId: Long, status: String, note: String) {
        viewModelScope.launch {
            repo.adminResolveReport(sessionUserId.value, reportId, status, note)
                .onSuccess { showMessage("Report marked $status.") }
                .onFailure { showMessage(it.message ?: "Action failed.") }
        }
    }

    fun exportPaymentsCsv(): String {
        val st = _state.value
        return repo.buildPaymentsCsv(st.bookings, st.usersById, st.listingsById)
    }
}
