package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.ListingStatus
import com.example.ui.components.ShareSpaceBottomBar
import com.example.ui.components.ShareSpaceTopBar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AccountSettingsScreen
import com.example.ui.screens.AdminControlCenterScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookingDetailScreen
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HowItWorksScreen
import com.example.ui.screens.ItemDetailScreen
import com.example.ui.screens.ListingFormScreen
import com.example.ui.screens.MyListingsScreen
import com.example.ui.screens.NegotiationScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReviewsScreen
import com.example.ui.screens.SafetyScreen
import com.example.ui.screens.UserDashboardScreen
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ShareSpaceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShareSpaceAppRoot()
        }
    }
}

@Composable
private fun ShareSpaceAppRoot(vm: ShareSpaceViewModel = viewModel()) {
    val state by vm.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            vm.clearMessage()
        }
    }

    ShareSpaceTheme(darkTheme = state.darkMode) {
        val colors = SSTheme.colors
        val route = state.currentRoute

        BackHandler(enabled = state.backStack.size > 1) {
            vm.navigateBack()
        }

        if (!state.isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvas),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colors.accent, strokeWidth = 2.5.dp)
            }
            return@ShareSpaceTheme
        }

        val isFullChromeRoute = route is AppRoute.Admin || route is AppRoute.Auth
        val hideBottomBar = isFullChromeRoute || route is AppRoute.ItemDetail || route is AppRoute.ListingForm || route is AppRoute.Chat

        val topBarTitle = when (route) {
            is AppRoute.Home -> null
            is AppRoute.Discover -> "Discover"
            is AppRoute.Categories -> "Categories"
            is AppRoute.ItemDetail -> "Listing Details"
            is AppRoute.HowItWorks -> "How It Works"
            is AppRoute.About -> "About SHARESPACE"
            is AppRoute.Safety -> "Safety & Trust"
            is AppRoute.HelpCenter -> "Help & Support"
            is AppRoute.Dashboard -> "Workspace"
            is AppRoute.Profile -> "Profile"
            is AppRoute.EditProfile -> "Edit Profile"
            is AppRoute.ListingForm -> if (route.editingListingId == null) "List an Item" else "Edit Listing"
            is AppRoute.MyListings -> "My Listings"
            is AppRoute.Favorites -> "Favorites"
            is AppRoute.Bookings -> "Bookings"
            is AppRoute.BookingDetail -> "Booking Details"
            is AppRoute.Negotiation -> "Negotiation"
            is AppRoute.Chat -> "Messages"
            is AppRoute.Notifications -> "Notifications"
            is AppRoute.Reviews -> "Reviews"
            is AppRoute.Settings -> "Settings"
            is AppRoute.Auth, is AppRoute.Admin -> null
        }

        val isTopLevelTab = route is AppRoute.Home ||
            (route is AppRoute.Discover && state.backStack.size == 1) ||
            (route is AppRoute.Bookings && state.backStack.size == 1) ||
            (route is AppRoute.Dashboard && state.backStack.size == 1)

        Scaffold(
            containerColor = colors.canvas,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = colors.inkPrimary,
                        contentColor = colors.canvas,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            },
            topBar = {
                if (!isFullChromeRoute) {
                    ShareSpaceTopBar(
                        title = topBarTitle,
                        isBrandHome = route is AppRoute.Home,
                        showBack = !isTopLevelTab && state.backStack.size > 1,
                        onBack = { vm.navigateBack() },
                        unreadNotifications = state.unreadNotificationsCount,
                        onOpenNotifications = if (state.currentUser != null && route !is AppRoute.Notifications) {
                            { vm.navigate(AppRoute.Notifications) }
                        } else null,
                        actionLabel = when {
                            route is AppRoute.Home && state.currentUser == null -> "Sign in"
                            route is AppRoute.Home && state.isAdmin -> "Admin"
                            route is AppRoute.Home && state.currentUser != null -> "List item"
                            else -> null
                        },
                        onAction = when {
                            route is AppRoute.Home && state.currentUser == null -> {
                                { vm.navigate(AppRoute.Auth("LOGIN")) }
                            }
                            route is AppRoute.Home && state.isAdmin -> {
                                { vm.navigate(AppRoute.Admin()) }
                            }
                            route is AppRoute.Home && state.currentUser != null -> {
                                { vm.navigate(AppRoute.ListingForm()) }
                            }
                            else -> null
                        }
                    )
                }
            },
            bottomBar = {
                if (!hideBottomBar) {
                    ShareSpaceBottomBar(
                        currentRoute = route,
                        unreadBookingsOrMessages = state.unreadMessagesCount,
                        onNavigate = { target ->
                            val clear = target is AppRoute.Home
                            vm.navigate(target, clearStack = clear)
                        }
                    )
                }
            }
        ) { innerPadding ->
            when (route) {
                is AppRoute.Home -> HomeScreen(
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onToggleFavorite = { vm.toggleFavorite(it) },
                    onToggleStatic3D = { vm.setStatic3DFallback(!state.static3DFallback) },
                    contentPadding = innerPadding
                )

                is AppRoute.Discover -> DiscoverScreen(
                    state = state,
                    initialCategoryId = route.initialCategoryId,
                    initialQuery = route.initialQuery,
                    initialFreeOnly = route.freeOnly,
                    onNavigate = { vm.navigate(it) },
                    onToggleFavorite = { vm.toggleFavorite(it) },
                    contentPadding = innerPadding
                )

                is AppRoute.Categories -> CategoriesScreen(
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    contentPadding = innerPadding
                )

                is AppRoute.ItemDetail -> ItemDetailScreen(
                    listingId = route.listingId,
                    state = state,
                    checkConflict = { lid, s, e -> vm.repo.checkSlotConflict(lid, s, e) },
                    onNavigate = { vm.navigate(it) },
                    onToggleFavorite = { vm.toggleFavorite(it) },
                    onSubmitRequest = { lid, unit, qty, startMillis, proposedPrice, deliveryMode, pickup, ret, notes ->
                        vm.submitRentalRequest(
                            listingId = lid,
                            unit = unit,
                            quantity = qty,
                            startMillis = startMillis,
                            proposedPrice = proposedPrice,
                            deliveryMode = deliveryMode,
                            pickupLocation = pickup,
                            returnLocation = ret,
                            specialRequirements = notes
                        ) { bookingId ->
                            vm.navigate(AppRoute.BookingDetail(bookingId))
                        }
                    },
                    onReport = { targetType, targetId, reason ->
                        vm.reportEntity(targetType, targetId, reason)
                    },
                    contentPadding = innerPadding
                )

                is AppRoute.HowItWorks -> HowItWorksScreen(
                    onNavigate = { vm.navigate(it) },
                    contentPadding = innerPadding
                )

                is AppRoute.About -> AboutScreen(
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    contentPadding = innerPadding
                )

                is AppRoute.Safety -> SafetyScreen(
                    onNavigate = { vm.navigate(it) },
                    contentPadding = innerPadding
                )

                is AppRoute.HelpCenter -> HelpSupportScreen(
                    initialTab = route.initialTab,
                    initialTicketId = route.ticketId,
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onCreateTicket = { subj, cat, desc, bid, pr, att, onCreated ->
                        vm.createSupportTicket(subj, cat, desc, bid, pr, att, onCreated)
                    },
                    onReplyTicket = { tid, body, isInternal, att, onDone ->
                        vm.replyToTicket(tid, body, isInternal, att, onDone)
                    },
                    contentPadding = innerPadding
                )

                is AppRoute.Auth -> AuthScreen(
                    initialMode = route.mode,
                    state = state,
                    onBack = {
                        if (!vm.navigateBack()) vm.navigate(AppRoute.Home, clearStack = true)
                    },
                    onLogin = { email, pw, cb -> vm.login(email, pw, cb) },
                    onRegister = { name, email, pw, phone, city, area, cb ->
                        vm.register(name, email, pw, phone, city, area, cb)
                    },
                    onClaimSuperAdmin = { name, email, pw, city, cb ->
                        vm.claimSuperAdmin(name, email, pw, city, cb)
                    },
                    onRequestReset = { email, cb -> vm.requestPasswordReset(email, cb) },
                    onCompleteReset = { email, code, pw, cb -> vm.completePasswordReset(email, code, pw, cb) }
                )

                is AppRoute.Dashboard -> UserDashboardScreen(
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onLogout = { vm.logout() },
                    contentPadding = innerPadding
                )

                is AppRoute.Profile -> ProfileScreen(
                    userId = route.userId,
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onToggleFavorite = { vm.toggleFavorite(it) },
                    onReportUser = { uid, reason, done -> vm.reportEntity("USER", uid, reason, done) },
                    contentPadding = innerPadding
                )

                is AppRoute.EditProfile -> EditProfileScreen(
                    state = state,
                    onSave = { name, phone, city, area, bio, done ->
                        vm.updateProfile(name, phone, city, area, bio, done)
                    },
                    onCancel = { vm.navigateBack() },
                    contentPadding = innerPadding
                )

                is AppRoute.ListingForm -> ListingFormScreen(
                    editingListingId = route.editingListingId,
                    state = state,
                    onFetchCategoryListings = { catId ->
                        state.listings.filter { it.categoryId == catId && it.status == ListingStatus.ACTIVE.name }
                    },
                    onSave = { draft ->
                        vm.saveListing(draft) { savedId ->
                            vm.navigateBack()
                            vm.navigate(AppRoute.ItemDetail(savedId))
                        }
                    },
                    onCancel = { vm.navigateBack() },
                    contentPadding = innerPadding
                )

                is AppRoute.MyListings -> MyListingsScreen(
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onSetStatus = { lid, st -> vm.setListingOwnerStatus(lid, st) },
                    contentPadding = innerPadding
                )

                is AppRoute.Favorites -> FavoritesScreen(
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onToggleFavorite = { vm.toggleFavorite(it) },
                    contentPadding = innerPadding
                )

                is AppRoute.Bookings -> BookingsScreen(
                    initialTab = route.initialTab,
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    contentPadding = innerPadding
                )

                is AppRoute.BookingDetail -> BookingDetailScreen(
                    bookingId = route.bookingId,
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onAdvanceStatus = { bid, st, reason -> vm.advanceBookingStatus(bid, st, reason) },
                    onUpdatePayment = { bid, ps, note, dep -> vm.updateDirectPayment(bid, ps, note, dep) },
                    onSaveHandover = { bid, phase, p, e, a, i, notes, photos, confirm ->
                        vm.saveHandover(bid, phase, p, e, a, i, notes, photos, confirm)
                    },
                    onOpenDispute = { bid, cat, desc, ev, done -> vm.openDispute(bid, cat, desc, ev, done) },
                    onSubmitReview = { bid, stars, comment, done -> vm.submitReview(bid, stars, comment, done) },
                    contentPadding = innerPadding
                )

                is AppRoute.Negotiation -> NegotiationScreen(
                    bookingId = route.bookingId,
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onAcceptOffer = { vm.acceptOffer(it) },
                    onRejectOffer = { oid, reason -> vm.rejectOffer(oid, reason) },
                    onSubmitCounterOffer = { bid, price, del, unit, qty, start, dm, pick, ret, note, ok ->
                        vm.submitCounterOffer(bid, price, del, unit, qty, start, dm, pick, ret, note, ok)
                    },
                    contentPadding = innerPadding
                )

                is AppRoute.Chat -> ChatScreen(
                    initialThreadKey = route.activeThreadKey,
                    initialPeerId = route.peerId,
                    initialListingId = route.listingId,
                    initialBookingId = route.bookingId,
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onSendMessage = { rid, body, lid, bid, sent -> vm.sendMessage(rid, body, lid, bid, sent) },
                    onMarkThreadRead = { vm.markThreadRead(it) },
                    contentPadding = innerPadding
                )

                is AppRoute.Notifications -> NotificationsScreen(
                    state = state,
                    onNavigate = { vm.navigate(it) },
                    onMarkRead = { vm.markNotificationRead(it) },
                    onMarkAllRead = { vm.markAllNotificationsRead() },
                    contentPadding = innerPadding
                )

                is AppRoute.Reviews -> ReviewsScreen(
                    state = state,
                    onReportReview = { rid, reason, done -> vm.reportEntity("REVIEW", rid, reason, done) },
                    contentPadding = innerPadding
                )

                is AppRoute.Settings -> AccountSettingsScreen(
                    state = state,
                    onToggleDark = { vm.setDarkMode(it) },
                    onToggleReducedMotion = { vm.setReducedMotion(it) },
                    onToggleStatic3D = { vm.setStatic3DFallback(it) },
                    onVerifyEmailLocal = { vm.verifyEmailLocal() },
                    onChangePassword = { cur, next, cb -> vm.changePassword(cur, next, cb) },
                    onLogout = { vm.logout() },
                    contentPadding = innerPadding
                )

                is AppRoute.Admin -> AdminControlCenterScreen(
                    section = route.section,
                    state = state,
                    onSelectSection = { sec -> vm.navigate(AppRoute.Admin(sec)) },
                    onExitAdmin = { vm.navigate(AppRoute.Dashboard, clearStack = true) },
                    onNavigate = { vm.navigate(it) },
                    onToggleSuspendUser = { uid, susp, reason -> vm.adminToggleSuspendUser(uid, susp, reason) },
                    onChangeRole = { uid, role -> vm.superAdminChangeRole(uid, role) },
                    onModerateListing = { lid, st, note -> vm.adminModerateListing(lid, st, note) },
                    onResolveReport = { rid, st, note -> vm.adminResolveReport(rid, st, note) },
                    onResolveDispute = { did, st, dec -> vm.adminResolveDispute(did, st, dec) },
                    onUpdateTicket = { tid, st, assign, note -> vm.adminUpdateTicket(tid, st, assign, note) },
                    onReplyTicket = { tid, body, isInt, att, done -> vm.replyToTicket(tid, body, isInt, att, done) },
                    onSaveCategory = { cat, done -> vm.adminSaveCategory(cat, done) },
                    onSaveFaq = { faq, done -> vm.superAdminSaveFaq(faq, done) },
                    onDeleteFaq = { fid -> vm.superAdminDeleteFaq(fid) },
                    onSaveSetting = { k, v, l, d -> vm.superAdminSaveSetting(k, v, l, d) },
                    onExportCsv = { vm.exportPaymentsCsv() },
                    onNotify = { vm.showMessage(it) }
                )
            }
        }
    }
}
