package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.DisputeCategory
import com.example.data.model.DisputeStatus
import com.example.data.model.FaqArticleEntity
import com.example.data.model.ListingStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.RentalUnit
import com.example.data.model.SharingType
import com.example.data.model.TicketPriority
import com.example.data.model.TicketStatus
import com.example.data.model.UserRole
import com.example.data.model.formatDateFull
import com.example.data.model.formatDateShort
import com.example.data.model.formatDateTime
import com.example.data.model.formatInr
import com.example.data.model.formatInrLong
import com.example.data.service.SmartAssistantService
import com.example.ui.components.ChartDatum
import com.example.ui.components.DonutSplitChart
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.HorizontalBarChart
import com.example.ui.components.InlineStatusText
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SegmentedControl
import com.example.ui.components.ShareSpaceLogoMark
import com.example.ui.components.StatusTone
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.DataMonoFamily
import com.example.ui.theme.MetricStyleLarge
import com.example.ui.theme.MetricStyleSmall
import com.example.ui.theme.PriceStyleMedium
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.theme.StageBrass
import com.example.ui.viewmodel.AdminSection
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ShareSpaceUiState
import kotlinx.coroutines.launch

private val AdminNavy = Color(0xFF0C1218)
private val AdminNavyElevated = Color(0xFF151E28)
private val AdminNavyBorder = Color(0xFF23303E)
private val AdminInkLight = Color(0xFFF3F5F7)
private val AdminInkMuted = Color(0xFF9AA6B2)

@Composable
fun AdminControlCenterScreen(
    section: AdminSection,
    state: ShareSpaceUiState,
    onSelectSection: (AdminSection) -> Unit,
    onExitAdmin: () -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onToggleSuspendUser: (Long, Boolean, String) -> Unit,
    onChangeRole: (Long, UserRole) -> Unit,
    onModerateListing: (Long, ListingStatus, String) -> Unit,
    onResolveReport: (Long, String, String) -> Unit,
    onResolveDispute: (Long, DisputeStatus, String) -> Unit,
    onUpdateTicket: (Long, TicketStatus, Boolean, String?) -> Unit,
    onReplyTicket: (Long, String, Boolean, String, () -> Unit) -> Unit,
    onSaveCategory: (CategoryEntity, () -> Unit) -> Unit,
    onSaveFaq: (FaqArticleEntity, () -> Unit) -> Unit,
    onDeleteFaq: (Long) -> Unit,
    onSaveSetting: (String, String, String, String) -> Unit,
    onExportCsv: () -> String,
    onNotify: (String) -> Unit
) {
    val colors = SSTheme.colors
    if (!state.isAdmin) {
        Box(modifier = Modifier.fillMaxSize().background(colors.canvas).padding(24.dp), contentAlignment = Alignment.Center) {
            EmptyStateBlock(
                title = "Administrator access required",
                subtitle = "Sign in with a verified Admin or Super Admin account to open this Control Center.",
                actionLabel = "Return to app",
                onAction = onExitAdmin
            )
        }
        return
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val role = state.currentUser?.let { UserRole.from(it.role) } ?: UserRole.ADMIN

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = AdminNavy,
                modifier = Modifier.width(272.dp).fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        ShareSpaceLogoMark(size = 30.dp)
                        Column {
                            Text("SHARESPACE", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.4.sp), color = AdminInkLight)
                            Text("${role.label} Console", style = MaterialTheme.typography.labelSmall, color = AdminInkMuted)
                        }
                    }
                    HorizontalDivider(color = AdminNavyBorder, modifier = Modifier.padding(vertical = 8.dp))
                    AdminSection.entries.forEach { sec ->
                        val active = sec == section
                        val badgeCount = when (sec) {
                            AdminSection.LISTINGS -> state.listings.count { it.status == ListingStatus.PENDING_REVIEW.name } + state.reports.count { it.status == "OPEN" }
                            AdminSection.DISPUTES -> state.disputes.count { it.status in setOf("OPEN", "UNDER_REVIEW") }
                            AdminSection.SUPPORT -> state.tickets.count { it.status in setOf("OPEN", "IN_PROGRESS", "WAITING_FOR_USER") }
                            else -> 0
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ShareSpaceTokens.RadiusSm))
                                .background(if (active) AdminNavyElevated else Color.Transparent)
                                .clickable {
                                    onSelectSection(sec)
                                    scope.launch { drawerState.close() }
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = sec.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (active) Color(0xFF43B39F) else AdminInkLight
                            )
                            if (badgeCount > 0) {
                                Text(
                                    text = badgeCount.toString(),
                                    style = MetricStyleSmall,
                                    color = AdminInkLight,
                                    modifier = Modifier
                                        .background(AccentEmerald, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = AdminNavyBorder)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = state.currentUser?.email ?: "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = DataMonoFamily),
                        color = AdminInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = {
                        scope.launch { drawerState.close() }
                        onExitAdmin()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = AdminInkLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Back to marketplace", color = AdminInkLight)
                    }
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .navigationBarsPadding()
        ) {
            // Distinct Dark Midnight Navy Admin Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AdminNavy)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "Open admin menu", tint = AdminInkLight)
                        }
                        Column {
                            Text(
                                text = section.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AdminInkLight
                            )
                            Text(
                                text = "SHARESPACE · ${role.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminInkMuted
                            )
                        }
                    }
                    TextButton(onClick = onExitAdmin) {
                        Text("Exit", color = Color(0xFF43B39F))
                    }
                }

                // Compact horizontal quick-switch rail for mobile efficiency
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AdminSection.entries.forEach { sec ->
                        val active = sec == section
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) AccentEmerald else AdminNavyElevated)
                                .clickable { onSelectSection(sec) }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = sec.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (active) Color.White else AdminInkMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Active Admin Section Content
            when (section) {
                AdminSection.OVERVIEW -> AdminOverviewTab(state, onSelectSection)
                AdminSection.USERS -> AdminUsersTab(state, onToggleSuspendUser, onChangeRole)
                AdminSection.LISTINGS -> AdminListingsTab(state, onModerateListing, onResolveReport, onNavigate)
                AdminSection.BOOKINGS -> AdminBookingsTab(state, onNavigate)
                AdminSection.PAYMENTS -> AdminPaymentsTab(state, onExportCsv, onNotify)
                AdminSection.DISPUTES -> AdminDisputesTab(state, onResolveDispute, onNavigate)
                AdminSection.SUPPORT -> AdminSupportTab(state, onUpdateTicket, onReplyTicket)
                AdminSection.ANALYTICS -> AdminAnalyticsTab(state)
                AdminSection.CATEGORIES -> AdminCategoriesTab(state, onSaveCategory)
                AdminSection.FAQS -> AdminFaqsTab(state, onSaveFaq, onDeleteFaq)
                AdminSection.SETTINGS -> AdminSettingsTab(state, onSaveSetting)
                AdminSection.AUDIT_LOGS -> AdminAuditLogsTab(state)
            }
        }
    }
}

// ── 1. Overview (17 Real Room DB KPIs — Zero Hardcoded Metrics) ─────────────────────────────────

@Composable
private fun AdminOverviewTab(state: ShareSpaceUiState, onSelectSection: (AdminSection) -> Unit) {
    val colors = SSTheme.colors
    val sevenDaysAgo = System.currentTimeMillis() - 7L * 86_400_000L

    val totalUsers = state.users.size
    val activeUsers = state.users.count { !it.isSuspended }
    val newUsers7d = state.users.count { it.memberSince >= sevenDaysAgo }

    val nonDeletedListings = state.listings.filter { it.status != ListingStatus.DELETED.name }
    val activeListings = nonDeletedListings.count { it.status == ListingStatus.ACTIVE.name }
    val freeListings = nonDeletedListings.count { it.sharingType == SharingType.FREE.name }
    val paidListings = nonDeletedListings.count { it.sharingType == SharingType.PAID.name }
    val pendingListings = nonDeletedListings.count { it.status == ListingStatus.PENDING_REVIEW.name }

    val totalBookings = state.bookings.size
    val pendingBookings = state.bookings.count {
        it.status in setOf(BookingStatus.REQUEST_SUBMITTED.name, BookingStatus.AWAITING_OWNER_RESPONSE.name, BookingStatus.NEGOTIATING.name)
    }
    val activeBookings = state.bookings.count {
        it.status in setOf(BookingStatus.CONFIRMED.name, BookingStatus.READY_FOR_PICKUP.name, BookingStatus.PICKED_UP.name, BookingStatus.ACTIVE_RENTAL.name, BookingStatus.RETURN_PENDING.name)
    }
    val completedBookings = state.bookings.count { it.status == BookingStatus.COMPLETED.name }
    val cancelledBookings = state.bookings.count { it.status == BookingStatus.CANCELLED.name }

    val recordedVolume: Long = state.bookings
        .filter { !it.isFreeSharing && it.status != BookingStatus.CANCELLED.name }
        .sumOf { it.agreedRentalPrice.toLong() + it.deliveryCharge.toLong() }
    val openDisputes = state.disputes.count { it.status in setOf("OPEN", "UNDER_REVIEW") }
    val openTickets = state.tickets.count { it.status !in setOf("RESOLVED", "CLOSED") }
    val openReports = state.reports.count { it.status == "OPEN" }

    val kpis = listOf(
        Triple("Total users", totalUsers.toString(), AdminSection.USERS),
        Triple("Active users", activeUsers.toString(), AdminSection.USERS),
        Triple("New users (7d)", newUsers7d.toString(), AdminSection.USERS),
        Triple("Total listings", nonDeletedListings.size.toString(), AdminSection.LISTINGS),
        Triple("Active listings", activeListings.toString(), AdminSection.LISTINGS),
        Triple("Free listings", freeListings.toString(), AdminSection.LISTINGS),
        Triple("Paid listings", paidListings.toString(), AdminSection.LISTINGS),
        Triple("Pending review", pendingListings.toString(), AdminSection.LISTINGS),
        Triple("Total bookings", totalBookings.toString(), AdminSection.BOOKINGS),
        Triple("Pending requests", pendingBookings.toString(), AdminSection.BOOKINGS),
        Triple("Active rentals", activeBookings.toString(), AdminSection.BOOKINGS),
        Triple("Completed", completedBookings.toString(), AdminSection.BOOKINGS),
        Triple("Cancelled", cancelledBookings.toString(), AdminSection.BOOKINGS),
        Triple("Recorded volume", formatInrLong(recordedVolume), AdminSection.PAYMENTS),
        Triple("Platform fee rev.", "₹0", AdminSection.PAYMENTS),
        Triple("Open disputes", openDisputes.toString(), AdminSection.DISPUTES),
        Triple("Open tickets", openTickets.toString(), AdminSection.SUPPORT),
        Triple("Open reports", openReports.toString(), AdminSection.LISTINGS)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Live Room database metrics · Online payment collection is off at launch (₹0 platform revenue).",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        }
        items(kpis.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (label, value, target) ->
                    Surface(
                        onClick = { onSelectSection(target) },
                        modifier = Modifier.weight(1f),
                        color = colors.surface,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(value, style = MetricStyleLarge, color = colors.inkPrimary)
                            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        if (pendingListings > 0 || openDisputes > 0 || openTickets > 0 || openReports > 0) {
            item {
                Surface(
                    color = colors.warningBg,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Attention queue", style = MaterialTheme.typography.titleSmall, color = colors.warning)
                        Text(
                            "$pendingListings pending listing(s) · $openReports report(s) · $openDisputes dispute(s) · $openTickets open support ticket(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary
                        )
                    }
                }
            }
        }
    }
}

// ── 2. Users & Role Management ──────────────────────────────────────────────────────────────────

@Composable
private fun AdminUsersTab(
    state: ShareSpaceUiState,
    onToggleSuspend: (Long, Boolean, String) -> Unit,
    onChangeRole: (Long, UserRole) -> Unit
) {
    val colors = SSTheme.colors
    var query by remember { mutableStateOf("") }
    var suspendTarget by remember { mutableStateOf<Pair<Long, Boolean>?>(null) }
    var roleTarget by remember { mutableStateOf<Pair<Long, UserRole>?>(null) }

    val filtered = remember(state.users, query) {
        val q = query.trim().lowercase()
        state.users.filter {
            q.isEmpty() || it.name.lowercase().contains(q) || it.email.lowercase().contains(q) || it.role.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search users by name, email, role...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.id }) { u ->
            val role = UserRole.from(u.role)
            val lCount = state.listings.count { it.ownerId == u.id && it.status != ListingStatus.DELETED.name }
            val bCount = state.bookings.count { it.ownerId == u.id || it.borrowerId == u.id }
            val isSelf = u.id == state.currentUserId

            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.name + if (isSelf) " (You)" else "", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                            Text(u.email, style = MaterialTheme.typography.bodySmall.copy(fontFamily = DataMonoFamily), color = colors.inkMuted)
                        }
                        InlineStatusText(
                            label = if (u.isSuspended) "Suspended" else role.label,
                            tone = if (u.isSuspended) StatusTone.DANGER else if (role.isAdminOrAbove()) StatusTone.INFO else StatusTone.SUCCESS
                        )
                    }
                    Text(
                        "${u.approxLocation}, ${u.city} · $lCount listing(s) · $bCount booking(s) · Joined ${formatDateShort(u.memberSince)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    if (u.isSuspended && u.suspensionReason.isNotBlank()) {
                        Text("Reason: ${u.suspensionReason}", style = MaterialTheme.typography.bodySmall, color = colors.danger)
                    }
                    if (!isSelf) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { suspendTarget = u.id to !u.isSuspended }) {
                                Text(if (u.isSuspended) "Reactivate" else "Suspend", color = if (u.isSuspended) colors.success else colors.danger)
                            }
                            if (state.isSuperAdmin) {
                                TextButton(onClick = { roleTarget = u.id to role }) {
                                    Text("Change role", color = colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    suspendTarget?.let { (uid, shouldSuspend) ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { suspendTarget = null },
            title = { Text(if (shouldSuspend) "Suspend account" else "Reactivate account") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Audit log reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onToggleSuspend(uid, shouldSuspend, reason.ifBlank { if (shouldSuspend) "Policy review" else "Reinstated by admin" })
                    suspendTarget = null
                }) { Text("Confirm", color = if (shouldSuspend) colors.danger else colors.success) }
            },
            dismissButton = { TextButton(onClick = { suspendTarget = null }) { Text("Cancel") } }
        )
    }

    roleTarget?.let { (uid, currentRole) ->
        var chosen by remember { mutableStateOf(currentRole) }
        AlertDialog(
            onDismissRequest = { roleTarget = null },
            title = { Text("Assign role (Super Admin)") },
            text = {
                Column {
                    UserRole.entries.forEach { r ->
                        Row(modifier = Modifier.fillMaxWidth().clickable { chosen = r }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = chosen == r, onClick = { chosen = r })
                            Text(r.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onChangeRole(uid, chosen)
                    roleTarget = null
                }) { Text("Save role") }
            },
            dismissButton = { TextButton(onClick = { roleTarget = null }) { Text("Cancel") } }
        )
    }
}

// ── 3. Listings Moderation + Reports Queue ──────────────────────────────────────────────────────

@Composable
private fun AdminListingsTab(
    state: ShareSpaceUiState,
    onModerate: (Long, ListingStatus, String) -> Unit,
    onResolveReport: (Long, String, String) -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val colors = SSTheme.colors
    var subTab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var modTarget by remember { mutableStateOf<Pair<Long, ListingStatus>?>(null) }

    val filtered = remember(state.listings, query) {
        val q = query.trim().lowercase()
        state.listings.filter {
            q.isEmpty() || it.itemName.lowercase().contains(q) || it.status.lowercase().contains(q)
        }.sortedByDescending { it.status == ListingStatus.PENDING_REVIEW.name }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SegmentedControl(
                options = listOf("Listings (${state.listings.size})", "Reports (${state.reports.count { it.status == "OPEN" }})"),
                selectedIndex = subTab,
                onSelect = { subTab = it }
            )
        }

        if (subTab == 0) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter listings or status...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(filtered, key = { it.id }) { l ->
                val st = ListingStatus.from(l.status)
                val owner = state.usersById[l.ownerId]
                val risk = remember(l.id, l.description, l.priceDaily, l.securityDeposit) {
                    SmartAssistantService.analyzeListingRisk(l)
                }
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, if (st == ListingStatus.PENDING_REVIEW) colors.warning else colors.borderSubtle)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                l.itemName,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).clickable { onNavigate(AppRoute.ItemDetail(l.id)) }
                            )
                            InlineStatusText(
                                label = st.label,
                                tone = when (st) {
                                    ListingStatus.ACTIVE -> StatusTone.SUCCESS
                                    ListingStatus.PENDING_REVIEW, ListingStatus.PAUSED -> StatusTone.WARNING
                                    else -> StatusTone.DANGER
                                }
                            )
                        }
                        Text(
                            "${owner?.name ?: "Owner"} · ${l.approxLocation} · ${l.primaryPriceLabel()} · Risk: ${risk.riskLevel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        if (risk.flags.isNotEmpty()) {
                            Text(
                                "Auto-check flags: ${risk.flags.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.warning
                            )
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { modTarget = l.id to ListingStatus.ACTIVE }) { Text("Approve", color = colors.success) }
                            TextButton(onClick = { modTarget = l.id to ListingStatus.REJECTED }) { Text("Reject", color = colors.warning) }
                            TextButton(onClick = { modTarget = l.id to ListingStatus.SUSPENDED }) { Text("Suspend", color = colors.danger) }
                            TextButton(onClick = { modTarget = l.id to ListingStatus.DELETED }) { Text("Remove", color = colors.inkMuted) }
                        }
                    }
                }
            }
        } else {
            if (state.reports.isEmpty()) {
                item { EmptyStateBlock("No reports", "User-submitted listing, user, and review flags appear here.") }
            } else {
                items(state.reports, key = { it.id }) { rep ->
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${rep.targetType} #${rep.targetId}", style = MetricStyleSmall.copy(fontFamily = DataMonoFamily), color = colors.inkPrimary)
                                InlineStatusText(
                                    label = rep.status,
                                    tone = if (rep.status == "OPEN") StatusTone.WARNING else StatusTone.SUCCESS
                                )
                            }
                            Text(rep.reason, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                            Text("Reported by ${state.usersById[rep.reporterId]?.name ?: "Member"} · ${formatDateTime(rep.createdAt)}", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                            if (rep.status == "OPEN") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onResolveReport(rep.id, "ACTIONED", "Reviewed & actioned by moderator.") }) { Text("Mark actioned", color = colors.accent) }
                                    TextButton(onClick = { onResolveReport(rep.id, "DISMISSED", "No policy violation found.") }) { Text("Dismiss") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    modTarget?.let { (lid, newStatus) ->
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { modTarget = null },
            title = { Text("Set listing to ${newStatus.label}") },
            text = {
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Moderation note (logged to audit)") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(onClick = {
                    onModerate(lid, newStatus, note.trim())
                    modTarget = null
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { modTarget = null }) { Text("Cancel") } }
        )
    }
}

// ── 4. Bookings Audit View (Read-Only Immutable Financial Terms) ────────────────────────────────

@Composable
private fun AdminBookingsTab(state: ShareSpaceUiState, onNavigate: (AppRoute) -> Unit) {
    val colors = SSTheme.colors
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(state.bookings, query, statusFilter) {
        val q = query.trim().lowercase()
        state.bookings.filter { b ->
            val stOk = statusFilter == "ALL" || b.status == statusFilter
            val qOk = q.isEmpty() || b.bookingCode.lowercase().contains(q) ||
                (state.listingsById[b.listingId]?.itemName?.lowercase()?.contains(q) == true)
            stOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search booking code or listing...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("ALL") + listOf("NEGOTIATING", "CONFIRMED", "ACTIVE_RENTAL", "COMPLETED", "DISPUTED", "CANCELLED")).forEach { st ->
                    val active = statusFilter == st
                    Surface(
                        onClick = { statusFilter = st },
                        color = if (active) colors.inkPrimary else colors.surface,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                    ) {
                        Text(
                            st.replace('_', ' '),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) colors.canvas else colors.inkSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        items(filtered, key = { it.id }) { b ->
            val st = BookingStatus.from(b.status)
            val l = state.listingsById[b.listingId]
            val owner = state.usersById[b.ownerId]
            val borrower = state.usersById[b.borrowerId]
            Surface(
                onClick = { onNavigate(AppRoute.BookingDetail(b.id)) },
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${b.bookingCode} · v${b.agreementVersion}", style = MetricStyleSmall.copy(fontFamily = DataMonoFamily), color = colors.inkMuted)
                        InlineStatusText(label = st.label, tone = bookingStatusTone(st))
                    }
                    Text(l?.itemName ?: "Listing #${b.listingId}", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                    Text("Owner: ${owner?.name ?: "?"} · Borrower: ${borrower?.name ?: "?"}", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${formatDateShort(b.startMillis)} – ${formatDateShort(b.endMillis)}", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                        Text(if (b.isFreeSharing) "Free" else "${formatInr(b.totalAgreedAmount)} locked", style = PriceStyleMedium, color = colors.inkPrimary)
                    }
                }
            }
        }
    }
}

// ── 5. Payments Ledger & CSV Export ─────────────────────────────────────────────────────────────

@Composable
private fun AdminPaymentsTab(
    state: ShareSpaceUiState,
    onExportCsv: () -> String,
    onNotify: (String) -> Unit
) {
    val colors = SSTheme.colors
    val clipboard = LocalClipboardManager.current
    var csvPreview by remember { mutableStateOf<String?>(null) }

    val paidConfirmed = state.bookings.filter { it.paymentStatus == PaymentStatus.PAID_MANUALLY_CONFIRMED.name }.sumOf { it.totalAgreedAmount.toLong() }
    val arrangedDirect = state.bookings.filter { it.paymentStatus == PaymentStatus.PAYMENT_ARRANGED_DIRECTLY.name }.sumOf { it.totalAgreedAmount.toLong() }
    val depositsHeld = state.bookings.filter { it.depositStatus == "HELD_DIRECTLY" }.sumOf { it.securityDeposit.toLong() }
    val disputedPay = state.bookings.count { it.paymentStatus == PaymentStatus.PAYMENT_DISPUTED.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(color = colors.warningBg, shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)) {
                Text(
                    "All figures below reflect self-reported direct peer payments (cash / UPI). SHARESPACE holds ₹0 client funds and does not process Razorpay or card charges at launch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.warning,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("Manually confirmed", formatInrLong(paidConfirmed), Modifier.weight(1f))
                MetricBox("Arranged directly", formatInrLong(arrangedDirect), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("Deposits held (direct)", formatInrLong(depositsHeld), Modifier.weight(1f))
                MetricBox("Payment disputes", disputedPay.toString(), Modifier.weight(1f))
            }
        }
        item {
            PrimaryButton(
                text = "Export Payments CSV",
                useAccent = true,
                onClick = { csvPreview = onExportCsv() },
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(state.bookings.filter { !it.isFreeSharing }, key = { it.id }) { b ->
            val ps = PaymentStatus.from(b.paymentStatus)
            Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(b.bookingCode, style = MetricStyleSmall.copy(fontFamily = DataMonoFamily), color = colors.inkPrimary)
                        Text(formatInr(b.totalAgreedAmount), style = PriceStyleMedium, color = colors.inkPrimary)
                    }
                    InlineStatusText(label = ps.label, tone = paymentStatusTone(ps))
                    Text("Rental ${formatInr(b.agreedRentalPrice)} · Delivery ${formatInr(b.deliveryCharge)} · Deposit ${formatInr(b.securityDeposit)} (${b.depositStatus})", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                }
            }
        }
    }

    csvPreview?.let { csv ->
        AlertDialog(
            onDismissRequest = { csvPreview = null },
            title = { Text("Payments Ledger CSV") },
            text = {
                Text(
                    csv,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = DataMonoFamily, fontSize = 10.sp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(csv))
                    onNotify("CSV copied to clipboard.")
                    csvPreview = null
                }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy CSV")
                }
            },
            dismissButton = { TextButton(onClick = { csvPreview = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = SSTheme.colors
    Surface(modifier = modifier, color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MetricStyleLarge, color = colors.inkPrimary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
        }
    }
}

// ── 6. Evidence-Based Disputes Center ───────────────────────────────────────────────────────────

@Composable
private fun AdminDisputesTab(
    state: ShareSpaceUiState,
    onResolveDispute: (Long, DisputeStatus, String) -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val colors = SSTheme.colors
    var decisionTarget by remember { mutableStateOf<Pair<Long, DisputeStatus>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.disputes.isEmpty()) {
            item { EmptyStateBlock("No disputes", "Submitted booking disputes will appear here for evidence-based review.") }
        } else {
            items(state.disputes, key = { it.id }) { d ->
                val booking = state.bookings.firstOrNull { it.id == d.bookingId }
                val st = DisputeStatus.from(d.status)
                val pickup = state.handovers.firstOrNull { it.bookingId == d.bookingId && it.phase == "PICKUP" }
                val ret = state.handovers.firstOrNull { it.bookingId == d.bookingId && it.phase == "RETURN" }
                val chatCount = state.messages.count { it.bookingId == d.bookingId }

                Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${booking?.bookingCode ?: "Booking #${d.bookingId}"} · ${DisputeCategory.from(d.category).label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary
                            )
                            InlineStatusText(
                                label = st.label,
                                tone = when (st) {
                                    DisputeStatus.RESOLVED, DisputeStatus.DISMISSED -> StatusTone.SUCCESS
                                    DisputeStatus.UNDER_REVIEW -> StatusTone.INFO
                                    DisputeStatus.OPEN -> StatusTone.DANGER
                                }
                            )
                        }
                        Text(
                            "Filed by ${state.usersById[d.reporterId]?.name ?: "?"} against ${state.usersById[d.reportedUserId]?.name ?: "?"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                        Text(d.description, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        if (d.evidenceItems().isNotEmpty()) {
                            Text("Evidence: ${d.evidenceItems().joinToString(" · ")}", style = MaterialTheme.typography.bodySmall, color = colors.accent)
                        }
                        Text(
                            "Pickup checklist: ${if (pickup != null) "Saved (${pickup.ownerConfirmed && pickup.borrowerConfirmed})" else "None"} · Return checklist: ${if (ret != null) "Saved (${ret.ownerConfirmed && ret.borrowerConfirmed})" else "None"} · $chatCount booking msg(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted
                        )
                        if (d.resolutionDecision.isNotBlank()) {
                            Surface(color = colors.surfaceSubtle, shape = RoundedCornerShape(4.dp)) {
                                Text("Decision: ${d.resolutionDecision}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onNavigate(AppRoute.BookingDetail(d.bookingId)) }) { Text("Inspect booking") }
                            TextButton(onClick = { decisionTarget = d.id to DisputeStatus.UNDER_REVIEW }) { Text("Under review", color = colors.info) }
                            TextButton(onClick = { decisionTarget = d.id to DisputeStatus.RESOLVED }) { Text("Resolve", color = colors.success) }
                            TextButton(onClick = { decisionTarget = d.id to DisputeStatus.DISMISSED }) { Text("Dismiss", color = colors.inkMuted) }
                        }
                    }
                }
            }
        }
    }

    decisionTarget?.let { (did, newStatus) ->
        var decision by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { decisionTarget = null },
            title = { Text("Record decision (${newStatus.label})") },
            text = {
                OutlinedTextField(
                    value = decision,
                    onValueChange = { decision = it },
                    label = { Text("Evidence-based resolution rationale") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(enabled = decision.trim().length >= 5, onClick = {
                    onResolveDispute(did, newStatus, decision.trim())
                    decisionTarget = null
                }) { Text("Save decision") }
            },
            dismissButton = { TextButton(onClick = { decisionTarget = null }) { Text("Cancel") } }
        )
    }
}

// ── 7. Support Tickets Desk (with Internal Staff Notes) ─────────────────────────────────────────

@Composable
private fun AdminSupportTab(
    state: ShareSpaceUiState,
    onUpdateTicket: (Long, TicketStatus, Boolean, String?) -> Unit,
    onReplyTicket: (Long, String, Boolean, String, () -> Unit) -> Unit
) {
    val colors = SSTheme.colors
    var activeId by remember { mutableStateOf<Long?>(null) }
    val active = activeId?.let { id -> state.tickets.firstOrNull { it.id == id } }

    if (active != null) {
        var reply by remember { mutableStateOf("") }
        var isInternal by remember { mutableStateOf(false) }
        val msgs = state.supportMessages.filter { it.ticketId == active.id }.sortedBy { it.createdAt }
        val st = TicketStatus.from(active.status)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                TextButton(onClick = { activeId = null }) { Text("← All tickets") }
                Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${active.ticketCode} · ${TicketPriority.from(active.priority).label}", style = MetricStyleSmall.copy(fontFamily = DataMonoFamily))
                            InlineStatusText(label = st.label, tone = ticketStatusTone(st))
                        }
                        Text(active.subject, style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                        Text("User: ${state.usersById[active.userId]?.name ?: "?"} · ${active.category}", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                        Text(active.description, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        HorizontalDivider(color = colors.borderSubtle)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TicketStatus.entries.forEach { target ->
                                val selected = target == st
                                Surface(
                                    onClick = { onUpdateTicket(active.id, target, true, null) },
                                    color = if (selected) colors.accent else colors.surfaceSubtle,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(target.label, style = MaterialTheme.typography.labelSmall, color = if (selected) colors.onAccent else colors.inkSecondary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                                }
                            }
                        }
                    }
                }
            }
            items(msgs, key = { it.id }) { m ->
                Surface(
                    color = when {
                        m.isInternal -> colors.warningBg
                        m.isStaff -> colors.accentTint
                        else -> colors.surface
                    },
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            m.senderName + if (m.isInternal) " · INTERNAL STAFF NOTE (hidden from user)" else if (m.isStaff) " · Staff" else "",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.inkPrimary
                        )
                        Text(m.body, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isInternal,
                        onCheckedChange = { isInternal = it },
                        colors = CheckboxDefaults.colors(checkedColor = colors.warning)
                    )
                    Text("Internal staff note (private — not visible to member)", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reply,
                        onValueChange = { reply = it },
                        placeholder = { Text(if (isInternal) "Add private staff note..." else "Reply to member...") },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = reply.trim().isNotEmpty(),
                        onClick = {
                            onReplyTicket(active.id, reply.trim(), isInternal, "") { reply = "" }
                        }
                    ) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = colors.accent) }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.tickets.isEmpty()) {
                item { EmptyStateBlock("No support tickets", "Member help tickets will appear here.") }
            } else {
                items(state.tickets, key = { it.id }) { t ->
                    val st = TicketStatus.from(t.status)
                    Surface(
                        onClick = { activeId = t.id },
                        color = colors.surface,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${t.ticketCode} · ${TicketPriority.from(t.priority).label}", style = MetricStyleSmall.copy(fontFamily = DataMonoFamily))
                                InlineStatusText(label = st.label, tone = ticketStatusTone(st))
                            }
                            Text(t.subject, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                            Text("${state.usersById[t.userId]?.name ?: "?"} · ${t.category}", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                        }
                    }
                }
            }
        }
    }
}

// ── 8. Real Database Analytics & Charts ─────────────────────────────────────────────────────────

@Composable
private fun AdminAnalyticsTab(state: ShareSpaceUiState) {
    val colors = SSTheme.colors
    var rangeIdx by remember { mutableIntStateOf(2) } // 0=7d, 1=30d, 2=All
    val cutoff = remember(rangeIdx) {
        when (rangeIdx) {
            0 -> System.currentTimeMillis() - 7L * 86_400_000L
            1 -> System.currentTimeMillis() - 30L * 86_400_000L
            else -> 0L
        }
    }

    val scopedBookings = state.bookings.filter { it.createdAt >= cutoff }
    val scopedListings = state.listings.filter { it.createdAt >= cutoff && it.status != ListingStatus.DELETED.name }

    val categoryData = state.categories.map { cat ->
        val count = scopedListings.count { it.categoryId == cat.id }
        ChartDatum(cat.name, count.toFloat(), "$count")
    }.filter { it.value > 0f }.sortedByDescending { it.value }.take(7)

    val areaData = scopedListings.groupBy { it.approxLocation.substringBefore(',') }
        .map { (area, list) -> ChartDatum(area, list.size.toFloat(), "${list.size}") }
        .sortedByDescending { it.value }
        .take(6)

    val freeCount = scopedListings.count { it.sharingType == SharingType.FREE.name }
    val paidCount = scopedListings.count { it.sharingType == SharingType.PAID.name }

    val durationData = RentalUnit.entries.map { u ->
        val count = scopedBookings.count { it.rentalUnit == u.name }
        ChartDatum(u.label, count.toFloat(), "$count")
    }

    val completedCount = scopedBookings.count { it.status == BookingStatus.COMPLETED.name }
    val cancelledCount = scopedBookings.count { it.status == BookingStatus.CANCELLED.name }
    val compRate = if (scopedBookings.isNotEmpty()) (completedCount * 100 / scopedBookings.size) else 0
    val cancRate = if (scopedBookings.isNotEmpty()) (cancelledCount * 100 / scopedBookings.size) else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SegmentedControl(
                options = listOf("Last 7 days", "Last 30 days", "All time"),
                selectedIndex = rangeIdx,
                onSelect = { rangeIdx = it }
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricBox("Completion rate", "$compRate%", Modifier.weight(1f))
                MetricBox("Cancellation rate", "$cancRate%", Modifier.weight(1f))
            }
        }
        item {
            ChartCard("Free vs Paid sharing") {
                DonutSplitChart(
                    segments = listOf(
                        ChartDatum("Paid rentals", paidCount.toFloat(), "$paidCount", colors.inkPrimary),
                        ChartDatum("Free shares", freeCount.toFloat(), "$freeCount", colors.accent)
                    ),
                    centerLabel = "items",
                    centerValue = scopedListings.size.toString()
                )
            }
        }
        item {
            ChartCard("Popular categories") {
                if (categoryData.isEmpty()) Text("No listings in this period.", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                else HorizontalBarChart(categoryData)
            }
        }
        item {
            ChartCard("Popular neighborhoods") {
                if (areaData.isEmpty()) Text("No location data in this period.", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                else HorizontalBarChart(areaData)
            }
        }
        item {
            ChartCard("Rental duration distribution") {
                HorizontalBarChart(durationData)
            }
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    val colors = SSTheme.colors
    Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
            content()
        }
    }
}

// ── 9. Category Manager ─────────────────────────────────────────────────────────────────────────

@Composable
private fun AdminCategoriesTab(
    state: ShareSpaceUiState,
    onSaveCategory: (CategoryEntity, () -> Unit) -> Unit
) {
    val colors = SSTheme.colors
    var editing by remember { mutableStateOf<CategoryEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            PrimaryButton(
                text = "Add Category",
                useAccent = true,
                onClick = {
                    editing = CategoryEntity(slug = "", name = "", subcategoriesCsv = "", description = "", sortOrder = state.categories.size + 1)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(state.categories, key = { it.id }) { cat ->
            Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(cat.name, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                        Text(cat.subcategoriesCsv, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        InlineStatusText(if (cat.isActive) "Active" else "Hidden", if (cat.isActive) StatusTone.SUCCESS else StatusTone.NEUTRAL)
                    }
                    IconButton(onClick = { editing = cat }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit category", tint = colors.inkPrimary)
                    }
                }
            }
        }
    }

    editing?.let { cat ->
        var name by remember(cat.id) { mutableStateOf(cat.name) }
        var slug by remember(cat.id) { mutableStateOf(cat.slug) }
        var subs by remember(cat.id) { mutableStateOf(cat.subcategoriesCsv) }
        var desc by remember(cat.id) { mutableStateOf(cat.description) }
        var active by remember(cat.id) { mutableStateOf(cat.isActive) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (cat.id == 0L) "New category" else "Edit category") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = slug, onValueChange = { slug = it.lowercase().replace(' ', '-') }, label = { Text("Slug") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subs, onValueChange = { subs = it }, label = { Text("Subcategories (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Visible in marketplace")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    val safeSlug = slug.ifBlank { name.lowercase().replace(Regex("[^a-z0-9]+"), "-") }
                    onSaveCategory(cat.copy(name = name.trim(), slug = safeSlug.trim(), subcategoriesCsv = subs.trim(), description = desc.trim(), isActive = active)) {
                        editing = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

// ── 10. Help Center FAQ Manager (Super Admin) ───────────────────────────────────────────────────

@Composable
private fun AdminFaqsTab(
    state: ShareSpaceUiState,
    onSaveFaq: (FaqArticleEntity, () -> Unit) -> Unit,
    onDeleteFaq: (Long) -> Unit
) {
    val colors = SSTheme.colors
    var editing by remember { mutableStateOf<FaqArticleEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.isSuperAdmin) {
            item {
                PrimaryButton(
                    text = "Add FAQ Article",
                    useAccent = true,
                    onClick = {
                        editing = FaqArticleEntity(category = "Getting Started", question = "", answer = "", sortOrder = state.faqs.size + 1)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            item {
                Text("Read-only view. Super Admin role is required to create or edit FAQ articles.", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
            }
        }

        items(state.faqs, key = { it.id }) { faq ->
            Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(faq.category, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        if (state.isSuperAdmin) {
                            Row {
                                IconButton(onClick = { editing = faq }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit FAQ", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDeleteFaq(faq.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete FAQ", tint = colors.danger, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    Text(faq.question, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                    Text(faq.answer, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    editing?.let { faq ->
        var cat by remember(faq.id) { mutableStateOf(faq.category) }
        var q by remember(faq.id) { mutableStateOf(faq.question) }
        var a by remember(faq.id) { mutableStateOf(faq.answer) }
        var pub by remember(faq.id) { mutableStateOf(faq.isPublished) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (faq.id == 0L) "New FAQ" else "Edit FAQ") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = a, onValueChange = { a = it }, label = { Text("Answer") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Published")
                        Switch(checked = pub, onCheckedChange = { pub = it })
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = q.isNotBlank() && a.isNotBlank(), onClick = {
                    onSaveFaq(faq.copy(category = cat.trim(), question = q.trim(), answer = a.trim(), isPublished = pub)) {
                        editing = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

// ── 11. Platform Settings (Super Admin) ─────────────────────────────────────────────────────────

@Composable
private fun AdminSettingsTab(
    state: ShareSpaceUiState,
    onSaveSetting: (String, String, String, String) -> Unit
) {
    val colors = SSTheme.colors
    var editingKey by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!state.isSuperAdmin) {
            item {
                Text("Read-only view. Super Admin role is required to modify platform settings.", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
            }
        }
        items(state.settings, key = { it.settingKey }) { s ->
            Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.label, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                        if (state.isSuperAdmin) {
                            TextButton(onClick = { editingKey = s.settingKey }) { Text("Edit", color = colors.accent) }
                        }
                    }
                    Text(s.settingValue.ifBlank { "(empty)" }, style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary)
                    Text("${s.description} · Updated by ${s.updatedBy}", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                }
            }
        }
    }

    editingKey?.let { key ->
        val s = state.settings.firstOrNull { it.settingKey == key } ?: return@let
        var value by remember(key) { mutableStateOf(s.settingValue) }
        AlertDialog(
            onDismissRequest = { editingKey = null },
            title = { Text(s.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.description, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                    OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Value") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveSetting(s.settingKey, value.trim(), s.label, s.description)
                    editingKey = null
                }) { Text("Save setting") }
            },
            dismissButton = { TextButton(onClick = { editingKey = null }) { Text("Cancel") } }
        )
    }
}

// ── 12. Immutable Admin Audit Logs ──────────────────────────────────────────────────────────────

@Composable
private fun AdminAuditLogsTab(state: ShareSpaceUiState) {
    val colors = SSTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Append-only audit trail (${state.auditLogs.size} events). Entries cannot be modified or deleted.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        }
        items(state.auditLogs, key = { it.id }) { log ->
            Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MetricStyleSmall.copy(fontFamily = DataMonoFamily, fontWeight = FontWeight.SemiBold), color = colors.accent)
                        Text(formatDateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                    }
                    Text("${log.affectedResource} #${log.resourceId} · by ${log.adminEmail}", style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary)
                    if (log.previousValue.isNotBlank() || log.updatedValue.isNotBlank()) {
                        Text(
                            "${log.previousValue.ifBlank { "∅" }} → ${log.updatedValue.ifBlank { "∅" }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = DataMonoFamily),
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        }
    }
}
