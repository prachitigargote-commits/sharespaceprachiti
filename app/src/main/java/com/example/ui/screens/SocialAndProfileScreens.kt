package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingStatus
import com.example.data.model.ListingStatus
import com.example.data.model.UserRole
import com.example.data.model.formatDateFull
import com.example.data.model.formatInr
import com.example.data.model.formatRelativeTime
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.InlineStatusText
import com.example.ui.components.ListingCard
import com.example.ui.components.ListingMedia
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.SegmentedControl
import com.example.ui.components.ShareSpaceLogoMark
import com.example.ui.components.StatusTone
import com.example.ui.theme.DataMonoFamily
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.MetricStyleLarge
import com.example.ui.theme.MetricStyleSmall
import com.example.ui.theme.PriceStyleMedium
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.theme.StageBrass
import com.example.ui.viewmodel.AdminSection
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ShareSpaceUiState

// ── Authentication & One-Time Super Admin Bootstrap ─────────────────────────────────────────────

@Composable
fun AuthScreen(
    initialMode: String,
    state: ShareSpaceUiState,
    onBack: () -> Unit,
    onLogin: (String, String, (String?) -> Unit) -> Unit,
    onRegister: (String, String, String, String, String, String, (String?) -> Unit) -> Unit,
    onClaimSuperAdmin: (String, String, String, String, (String?) -> Unit) -> Unit,
    onRequestReset: (String, (Result<String>) -> Unit) -> Unit,
    onCompleteReset: (String, String, String, (Result<Unit>) -> Unit) -> Unit
) {
    val colors = SSTheme.colors
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var name by remember { mutableStateOf("") }
    var email by remember(mode) {
        mutableStateOf(if (mode == "CLAIM_ADMIN") "nishaantwayal@gmail.com" else "")
    }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Pune") }
    var area by remember { mutableStateOf("Koregaon Park") }
    var resetCodeInput by remember { mutableStateOf("") }
    var issuedResetCode by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.inkPrimary)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShareSpaceLogoMark(size = 26.dp)
                Text(
                    "SHARESPACE",
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold),
                    color = colors.inkPrimary
                )
            }
            Spacer(Modifier.size(44.dp))
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = when (mode) {
                    "REGISTER" -> "Create your account"
                    "RESET" -> "Reset password"
                    "CLAIM_ADMIN" -> "Initialize Super Admin"
                    else -> "Welcome back"
                },
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = DisplaySerifFamily),
                color = colors.inkPrimary
            )
            Text(
                text = when (mode) {
                    "REGISTER" -> "Public accounts start as Member. Borrow, lend, negotiate, and track handovers locally."
                    "RESET" -> "Generate a one-time local verification code to set a new password."
                    "CLAIM_ADMIN" -> "One-time first-run owner setup. Permanently locks after the first Super Admin account is created."
                    else -> "Sign in with your SHARESPACE email and password."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted
            )
        }

        if (mode == "LOGIN" || mode == "REGISTER") {
            SegmentedControl(
                options = listOf("Sign in", "Create account"),
                selectedIndex = if (mode == "LOGIN") 0 else 1,
                onSelect = { idx ->
                    errorMsg = null
                    infoMsg = null
                    mode = if (idx == 0) "LOGIN" else "REGISTER"
                }
            )
        }

        if (mode == "CLAIM_ADMIN" && state.superAdminClaimed) {
            Surface(
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.inkPrimary)
                        Text("Bootstrap locked", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                    }
                    Text(
                        "A Super Admin account has already been claimed on this database. Sign in with that account to access the Control Center or assign roles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    PrimaryButton(
                        text = "Go to Sign in",
                        onClick = { mode = "LOGIN" },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            return@Column
        }

        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
            border = BorderStroke(1.dp, colors.borderSubtle)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (errorMsg != null) {
                    Surface(color = colors.dangerBg, shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)) {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = colors.danger, modifier = Modifier.padding(10.dp))
                    }
                }
                if (infoMsg != null) {
                    Surface(color = colors.successBg, shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)) {
                        Text(infoMsg!!, style = MaterialTheme.typography.bodySmall, color = colors.success, modifier = Modifier.padding(10.dp))
                    }
                }

                if (mode == "REGISTER" || mode == "CLAIM_ADMIN") {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { if (mode != "CLAIM_ADMIN") email = it },
                    label = { Text(if (mode == "CLAIM_ADMIN") "Assigned owner email" else "Email address") },
                    supportingText = if (mode == "CLAIM_ADMIN") {
                        { Text("Super Admin control is reserved exclusively for this address.") }
                    } else null,
                    readOnly = mode == "CLAIM_ADMIN",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (mode == "RESET") {
                    if (issuedResetCode == null) {
                        PrimaryButton(
                            text = "Generate local reset code",
                            enabled = !submitting && email.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                errorMsg = null
                                submitting = true
                                onRequestReset(email.trim()) { res ->
                                    submitting = false
                                    res.onSuccess { code ->
                                        issuedResetCode = code
                                        infoMsg = "Offline local reset code: $code (valid for this account only)."
                                    }.onFailure { errorMsg = it.message ?: "Could not generate code." }
                                }
                            }
                        )
                    } else {
                        OutlinedTextField(
                            value = resetCodeInput,
                            onValueChange = { resetCodeInput = it.uppercase() },
                            label = { Text("Enter 6-character reset code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("New password (8+ chars, letters & number)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PrimaryButton(
                            text = "Update password",
                            useAccent = true,
                            enabled = !submitting,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                errorMsg = null
                                submitting = true
                                onCompleteReset(email.trim(), resetCodeInput.trim(), password) { res ->
                                    submitting = false
                                    res.onSuccess {
                                        issuedResetCode = null
                                        password = ""
                                        resetCodeInput = ""
                                        infoMsg = "Password updated. Sign in with your new password."
                                        mode = "LOGIN"
                                    }.onFailure { errorMsg = it.message ?: "Reset failed." }
                                }
                            }
                        )
                    }
                    TextButton(onClick = { mode = "LOGIN"; errorMsg = null; infoMsg = null }) {
                        Text("Back to Sign in")
                    }
                } else {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = {
                            Text(
                                if (mode == "LOGIN") "Password"
                                else "Password (8+ chars, letters & number)"
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (mode == "REGISTER" || mode == "CLAIM_ADMIN") {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text("Confirm password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (mode == "REGISTER") {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone (optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text("City") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = area,
                                onValueChange = { area = it },
                                label = { Text("Neighborhood") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (mode == "CLAIM_ADMIN") {
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("Primary city") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "No default admin password exists. Choose a strong personal password; it is hashed on-device using PBKDF2-HMAC-SHA256 with a unique salt.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                    }

                    PrimaryButton(
                        text = when (mode) {
                            "REGISTER" -> "Create Member Account"
                            "CLAIM_ADMIN" -> "Claim Super Admin & Lock Setup"
                            else -> "Sign in"
                        },
                        useAccent = mode == "CLAIM_ADMIN",
                        enabled = !submitting,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            errorMsg = null
                            if ((mode == "REGISTER" || mode == "CLAIM_ADMIN") && password != confirmPassword) {
                                errorMsg = "Passwords do not match."
                                return@PrimaryButton
                            }
                            submitting = true
                            when (mode) {
                                "LOGIN" -> onLogin(email.trim(), password) { err ->
                                    submitting = false
                                    errorMsg = err
                                }
                                "REGISTER" -> onRegister(name.trim(), email.trim(), password, phone.trim(), city.trim(), area.trim()) { err ->
                                    submitting = false
                                    errorMsg = err
                                }
                                "CLAIM_ADMIN" -> onClaimSuperAdmin(name.trim(), email.trim(), password, city.trim()) { err ->
                                    submitting = false
                                    errorMsg = err
                                }
                            }
                        }
                    )

                    if (mode == "LOGIN") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { mode = "RESET"; errorMsg = null; issuedResetCode = null }) {
                                Text("Forgot password?")
                            }
                            if (!state.superAdminClaimed) {
                                TextButton(onClick = { mode = "CLAIM_ADMIN"; errorMsg = null }) {
                                    Text("Owner setup", color = colors.accent)
                                }
                            }
                        }
                    } else if (mode == "CLAIM_ADMIN") {
                        TextButton(onClick = { mode = "LOGIN"; errorMsg = null }) {
                            Text("Back to Sign in")
                        }
                    }
                }
            }
        }

        Text(
            text = "All account credentials are stored locally in the encrypted-hash SQLite database. Sample community profiles shown in the catalog are locked and cannot be logged into.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkMuted
        )
    }
}

// ── User Dashboard Screen ───────────────────────────────────────────────────────────────────────

@Composable
fun UserDashboardScreen(
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onLogout: () -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val user = state.currentUser ?: return
    val uid = user.id
    val role = UserRole.from(user.role)

    val myListings = state.listings.filter { it.ownerId == uid && it.status != ListingStatus.DELETED.name }
    val activeBorrowing = state.bookings.count {
        it.borrowerId == uid && it.status !in setOf(BookingStatus.COMPLETED.name, BookingStatus.CANCELLED.name)
    }
    val pendingIncoming = state.bookings.count {
        it.ownerId == uid && it.status in setOf(
            BookingStatus.REQUEST_SUBMITTED.name,
            BookingStatus.AWAITING_OWNER_RESPONSE.name,
            BookingStatus.NEGOTIATING.name
        )
    }
    val myOpenTickets = state.tickets.count { it.userId == uid && it.status !in setOf("RESOLVED", "CLOSED") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile summary header
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(AppRoute.Profile(uid)) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(colors.inkPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.avatarInitials.ifBlank { user.name.take(2).uppercase() },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.canvas
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(user.name, style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
                        Text(
                            "${role.label} · ${user.approxLocation}, ${user.city}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                        Text(
                            if (user.reviewCount > 0) String.format("%.1f rating · %d reviews · %d completed", user.rating, user.reviewCount, user.completedRentals)
                            else "Member since ${formatDateFull(user.memberSince)}",
                            style = MetricStyleSmall,
                            color = colors.inkSecondary
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.inkMuted)
                }
            }
        }

        // Dedicated Admin Control Center Entry (for Admin / Super Admin only)
        if (state.isAdmin) {
            item {
                Surface(
                    onClick = { onNavigate(AppRoute.Admin(AdminSection.OVERVIEW)) },
                    color = colors.inkPrimary,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = colors.canvas, modifier = Modifier.size(24.dp))
                            Column {
                                Text(
                                    "${role.label} Control Center",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.canvas
                                )
                                Text(
                                    "Users, moderation, disputes, support, analytics & audit logs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.canvas.copy(alpha = 0.72f)
                                )
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.canvas)
                    }
                }
            }
        } else if (!state.superAdminClaimed) {
            item {
                Surface(
                    onClick = { onNavigate(AppRoute.Auth("CLAIM_ADMIN")) },
                    color = colors.accentTint,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Owner first-run setup", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                            Text("Claim the one-time Super Admin account before sharing this device.", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.accent)
                    }
                }
            }
        }

        // Live personal KPIs
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashboardStatCard("Listings", myListings.size.toString(), Modifier.weight(1f)) { onNavigate(AppRoute.MyListings) }
                DashboardStatCard("Borrowing", activeBorrowing.toString(), Modifier.weight(1f)) { onNavigate(AppRoute.Bookings(0)) }
                DashboardStatCard("Requests", pendingIncoming.toString(), Modifier.weight(1f)) { onNavigate(AppRoute.Bookings(2)) }
            }
        }

        // Primary Quick Actions
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = "List an Item",
                    useAccent = true,
                    onClick = { onNavigate(AppRoute.ListingForm()) },
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = "Edit Profile",
                    onClick = { onNavigate(AppRoute.EditProfile) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Workspace navigation list
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column {
                    DashboardNavRow(Icons.Rounded.Inventory2, "My Listings", "${myListings.size} items") { onNavigate(AppRoute.MyListings) }
                    HorizontalDivider(color = colors.borderSubtle)
                    DashboardNavRow(Icons.Outlined.BookmarkBorder, "Saved Favorites", "${state.favoriteIds.size} saved") { onNavigate(AppRoute.Favorites) }
                    HorizontalDivider(color = colors.borderSubtle)
                    DashboardNavRow(
                        Icons.Outlined.ChatBubbleOutline,
                        "Messages",
                        if (state.unreadMessagesCount > 0) "${state.unreadMessagesCount} unread" else "View threads"
                    ) { onNavigate(AppRoute.Chat()) }
                    HorizontalDivider(color = colors.borderSubtle)
                    DashboardNavRow(
                        Icons.Outlined.Notifications,
                        "Notifications",
                        if (state.unreadNotificationsCount > 0) "${state.unreadNotificationsCount} unread" else "All caught up"
                    ) { onNavigate(AppRoute.Notifications) }
                    HorizontalDivider(color = colors.borderSubtle)
                    DashboardNavRow(Icons.Rounded.Star, "Ratings & Reviews", "${user.reviewCount} received") { onNavigate(AppRoute.Reviews) }
                    HorizontalDivider(color = colors.borderSubtle)
                    DashboardNavRow(
                        Icons.Outlined.SupportAgent,
                        "Help & Support Tickets",
                        if (myOpenTickets > 0) "$myOpenTickets open" else "FAQs & tickets"
                    ) { onNavigate(AppRoute.HelpCenter(initialTab = 1)) }
                    HorizontalDivider(color = colors.borderSubtle)
                    DashboardNavRow(Icons.Outlined.Person, "Public Profile", "How neighbors see you") { onNavigate(AppRoute.Profile(uid)) }
                    HorizontalDivider(color = colors.borderSubtle)
                    DashboardNavRow(Icons.Outlined.Settings, "Account Settings", "Theme, security & password") { onNavigate(AppRoute.Settings) }
                }
            }
        }

        item {
            SecondaryButton(
                text = "Sign out",
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DashboardStatCard(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = SSTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = colors.surface,
        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MetricStyleLarge, color = colors.inkPrimary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
        }
    }
}

@Composable
private fun DashboardNavRow(icon: ImageVector, title: String, trailing: String, onClick: () -> Unit) {
    val colors = SSTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = colors.inkSecondary, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.inkPrimary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(trailing, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
        }
    }
}

// ── Public & Own Profile Screen ─────────────────────────────────────────────────────────────────

@Composable
fun ProfileScreen(
    userId: Long?,
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onReportUser: (Long, String, () -> Unit) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val targetId = userId ?: state.currentUserId
    val profile = targetId?.let { state.usersById[it] }
    if (profile == null) {
        Box(modifier = Modifier.fillMaxSize().background(colors.canvas).padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStateBlock("Profile unavailable", "Member account could not be found.")
        }
        return
    }

    val isOwn = profile.id == state.currentUserId
    val userListings = state.activeListings.filter { it.ownerId == profile.id }
    val userReviews = state.reviews.filter { it.revieweeId == profile.id }
    var showReport by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier.size(62.dp).clip(CircleShape).background(colors.inkPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                profile.avatarInitials.ifBlank { profile.name.take(2).uppercase() },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.canvas
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(profile.name, style = MaterialTheme.typography.headlineMedium, color = colors.inkPrimary)
                            Text(
                                "${profile.approxLocation}, ${profile.city} · Member since ${formatDateFull(profile.memberSince)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                            InlineStatusText(
                                label = if (profile.emailVerified) "Email verified (local)" else "Email unverified",
                                tone = if (profile.emailVerified) StatusTone.SUCCESS else StatusTone.NEUTRAL
                            )
                        }
                    }

                    if (profile.bio.isNotBlank()) {
                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                    }

                    Text(
                        text = "Identity verification: ${if (profile.identityVerificationStatus == "UNVERIFIED") "Unverified (KYC not active at launch)" else profile.identityVerificationStatus}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )

                    HorizontalDivider(color = colors.borderSubtle)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(
                                if (profile.reviewCount > 0) String.format("%.1f / 5", profile.rating) else "—",
                                style = MetricStyleLarge,
                                color = colors.inkPrimary
                            )
                            Text("${profile.reviewCount} reviews", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                        }
                        Column {
                            Text(profile.completedRentals.toString(), style = MetricStyleLarge, color = colors.inkPrimary)
                            Text("Completed", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                        }
                        Column {
                            Text(userListings.size.toString(), style = MetricStyleLarge, color = colors.inkPrimary)
                            Text("Active items", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                        }
                    }

                    if (isOwn) {
                        SecondaryButton(
                            text = "Edit Profile",
                            onClick = { onNavigate(AppRoute.EditProfile) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            PrimaryButton(
                                text = "Message",
                                useAccent = true,
                                onClick = {
                                    onNavigate(AppRoute.Chat(peerId = profile.id))
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryButton(
                                text = "Report",
                                onClick = { showReport = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeading(title = "Active listings (${userListings.size})")
        }
        if (userListings.isEmpty()) {
            item {
                EmptyStateBlock("No active listings", "${profile.name} has not published any active resources yet.")
            }
        } else {
            items(userListings.chunked(2)) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { item ->
                        ListingCard(
                            listing = item,
                            owner = profile,
                            categoryName = state.categoriesById[item.categoryId]?.name ?: "Resource",
                            isFavorite = item.id in state.favoriteIds,
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            onClick = { onNavigate(AppRoute.ItemDetail(item.id)) },
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            SectionHeading(title = "Verified rental reviews (${userReviews.size})")
        }
        if (userReviews.isEmpty()) {
            item {
                EmptyStateBlock("No reviews yet", "Reviews appear once bookings with ${profile.name} are completed.")
            }
        } else {
            items(userReviews, key = { it.id }) { rev ->
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(rev.reviewerName, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = StageBrass, modifier = Modifier.size(14.dp))
                                Text("${rev.rating}.0", style = MetricStyleSmall, color = colors.inkPrimary)
                            }
                        }
                        Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        Text(formatDateFull(rev.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                    }
                }
            }
        }
    }

    if (showReport) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReport = false },
            title = { Text("Report ${profile.name}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason for moderator review") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = reason.trim().length >= 5,
                    onClick = {
                        onReportUser(profile.id, reason.trim()) { showReport = false }
                    }
                ) { Text("Submit", color = colors.danger) }
            },
            dismissButton = { TextButton(onClick = { showReport = false }) { Text("Cancel") } }
        )
    }
}

// ── Edit Profile Screen ─────────────────────────────────────────────────────────────────────────

@Composable
fun EditProfileScreen(
    state: ShareSpaceUiState,
    onSave: (String, String, String, String, String, () -> Unit) -> Unit,
    onCancel: () -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val user = state.currentUser ?: return
    var name by remember(user.id) { mutableStateOf(user.name) }
    var phone by remember(user.id) { mutableStateOf(user.phone) }
    var city by remember(user.id) { mutableStateOf(user.city) }
    var area by remember(user.id) { mutableStateOf(user.approxLocation) }
    var bio by remember(user.id) { mutableStateOf(user.bio) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .verticalScroll(rememberScrollState())
            .padding(
                top = contentPadding.calculateTopPadding() + 18.dp,
                bottom = contentPadding.calculateBottomPadding() + 32.dp,
                start = ShareSpaceTokens.PagePadding,
                end = ShareSpaceTokens.PagePadding
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeading(title = "Edit Profile", subtitle = "Keep your neighborhood details accurate for smooth handovers.")
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Approximate neighborhood") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Short bio") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            SecondaryButton(text = "Cancel", onClick = onCancel, modifier = Modifier.weight(1f))
            PrimaryButton(
                text = "Save changes",
                useAccent = true,
                enabled = name.trim().isNotEmpty(),
                onClick = { onSave(name.trim(), phone.trim(), city.trim(), area.trim(), bio.trim(), onCancel) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ── My Listings Screen ──────────────────────────────────────────────────────────────────────────

@Composable
fun MyListingsScreen(
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onSetStatus: (Long, ListingStatus) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val uid = state.currentUserId
    val mine = remember(state.listings, uid) {
        state.listings.filter { it.ownerId == uid && it.status != ListingStatus.DELETED.name }
    }
    var deleteTargetId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeading(
                title = "My Listings",
                subtitle = "${mine.size} resource(s) owned by you.",
                actionText = "+ New item",
                onAction = { onNavigate(AppRoute.ListingForm()) }
            )
        }
        if (mine.isEmpty()) {
            item {
                EmptyStateBlock(
                    title = "No listings yet",
                    subtitle = "Share idle tools, cameras, books, or electronics free or for rent.",
                    actionLabel = "Create first listing",
                    onAction = { onNavigate(AppRoute.ListingForm()) }
                )
            }
        } else {
            items(mine, key = { it.id }) { listing ->
                val status = ListingStatus.from(listing.status)
                val tone = when (status) {
                    ListingStatus.ACTIVE -> StatusTone.SUCCESS
                    ListingStatus.PAUSED, ListingStatus.PENDING_REVIEW -> StatusTone.WARNING
                    else -> StatusTone.DANGER
                }
                val reqCount = state.bookings.count { it.listingId == listing.id }
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(AppRoute.ItemDetail(listing.id)) },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ListingMedia(
                                imageKey = listing.imageKey,
                                contentDescription = listing.itemName,
                                modifier = Modifier.size(68.dp).clip(RoundedCornerShape(ShareSpaceTokens.RadiusSm))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(listing.itemName, style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(listing.primaryPriceLabel(), style = PriceStyleMedium, color = colors.inkPrimary)
                                Text("${listing.viewCount} views · $reqCount booking(s)", style = MetricStyleSmall, color = colors.inkMuted)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            InlineStatusText(label = status.label, tone = tone)
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(onClick = { onNavigate(AppRoute.ListingForm(listing.id)) }, modifier = Modifier.size(38.dp)) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = colors.inkPrimary, modifier = Modifier.size(18.dp))
                                }
                                if (status == ListingStatus.ACTIVE || status == ListingStatus.PAUSED) {
                                    IconButton(
                                        onClick = {
                                            onSetStatus(listing.id, if (status == ListingStatus.ACTIVE) ListingStatus.PAUSED else ListingStatus.ACTIVE)
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            if (status == ListingStatus.ACTIVE) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (status == ListingStatus.ACTIVE) "Pause" else "Activate",
                                            tint = colors.inkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { deleteTargetId = listing.id }, modifier = Modifier.size(38.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = colors.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (listing.moderationNote.isNotBlank()) {
                            Text("Moderator note: ${listing.moderationNote}", style = MaterialTheme.typography.bodySmall, color = colors.warning)
                        }
                    }
                }
            }
        }
    }

    deleteTargetId?.let { lid ->
        AlertDialog(
            onDismissRequest = { deleteTargetId = null },
            title = { Text("Remove listing") },
            text = { Text("Hide this listing from Discover? Existing booking history remains preserved.") },
            confirmButton = {
                TextButton(onClick = {
                    onSetStatus(lid, ListingStatus.DELETED)
                    deleteTargetId = null
                }) { Text("Remove", color = colors.danger) }
            },
            dismissButton = { TextButton(onClick = { deleteTargetId = null }) { Text("Cancel") } }
        )
    }
}

// ── Saved Favorites Screen ──────────────────────────────────────────────────────────────────────

@Composable
fun FavoritesScreen(
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val favs = state.listings.filter { it.id in state.favoriteIds && it.status != ListingStatus.DELETED.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeading(title = "Saved Favorites", subtitle = "${favs.size} bookmarked resource(s).")
        }
        if (favs.isEmpty()) {
            item {
                EmptyStateBlock(
                    title = "No saved favorites yet",
                    subtitle = "Tap the bookmark icon on any listing to keep it handy.",
                    actionLabel = "Browse Discover",
                    onAction = { onNavigate(AppRoute.Discover()) }
                )
            }
        } else {
            items(favs.chunked(2)) { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { listing ->
                        ListingCard(
                            listing = listing,
                            owner = state.usersById[listing.ownerId],
                            categoryName = state.categoriesById[listing.categoryId]?.name ?: "Resource",
                            isFavorite = true,
                            onToggleFavorite = { onToggleFavorite(listing.id) },
                            onClick = { onNavigate(AppRoute.ItemDetail(listing.id)) },
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// ── Messaging & Conversations Screen ────────────────────────────────────────────────────────────

@Composable
fun ChatScreen(
    initialThreadKey: String?,
    initialPeerId: Long?,
    initialListingId: Long?,
    initialBookingId: Long?,
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onSendMessage: (Long, String, Long?, Long?, (String) -> Unit) -> Unit,
    onMarkThreadRead: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val uid = state.currentUserId ?: return

    val computedInitialKey = remember(initialThreadKey, initialPeerId, initialListingId, initialBookingId, uid) {
        when {
            initialThreadKey != null -> initialThreadKey
            initialBookingId != null -> "booking_$initialBookingId"
            initialPeerId != null && initialListingId != null -> {
                val lo = minOf(uid, initialPeerId)
                val hi = maxOf(uid, initialPeerId)
                "listing_${initialListingId}_u${lo}_u${hi}"
            }
            initialPeerId != null -> {
                val lo = minOf(uid, initialPeerId)
                val hi = maxOf(uid, initialPeerId)
                "direct_u${lo}_u${hi}"
            }
            else -> null
        }
    }

    var activeKey by remember(computedInitialKey) { mutableStateOf(computedInitialKey) }
    var draftPeerId by remember(initialPeerId) { mutableStateOf(initialPeerId) }
    var draftListingId by remember(initialListingId) { mutableStateOf(initialListingId) }
    var draftBookingId by remember(initialBookingId) { mutableStateOf(initialBookingId) }
    var composer by remember { mutableStateOf("") }

    val myMessages = remember(state.messages, uid) {
        state.messages.filter { it.senderId == uid || it.receiverId == uid }
    }
    val threads = remember(myMessages) {
        myMessages.groupBy { it.threadKey }
            .map { (key, list) -> key to list.sortedBy { it.createdAt } }
            .sortedByDescending { it.second.last().createdAt }
    }

    LaunchedEffect(activeKey) {
        activeKey?.let { onMarkThreadRead(it) }
    }

    if (activeKey == null) {
        // Conversation thread list
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(colors.canvas),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 18.dp,
                bottom = contentPadding.calculateBottomPadding() + 32.dp,
                start = ShareSpaceTokens.PagePadding,
                end = ShareSpaceTokens.PagePadding
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeading(
                    title = "Messages",
                    subtitle = "Chat coordinates logistics; use Booking & Offers to confirm terms."
                )
            }
            if (threads.isEmpty()) {
                item {
                    EmptyStateBlock(
                        title = "No conversations yet",
                        subtitle = "Message an owner from any listing detail page or booking record.",
                        actionLabel = "Explore Discover",
                        onAction = { onNavigate(AppRoute.Discover()) }
                    )
                }
            } else {
                items(threads, key = { it.first }) { (key, msgs) ->
                    val last = msgs.last()
                    val peerId = if (last.senderId == uid) last.receiverId else last.senderId
                    val peer = state.usersById[peerId]
                    val listing = last.listingId?.let { state.listingsById[it] }
                    val unread = msgs.count { it.receiverId == uid && !it.isRead }

                    Surface(
                        onClick = {
                            activeKey = key
                            draftPeerId = peerId
                            draftListingId = last.listingId
                            draftBookingId = last.bookingId
                        },
                        color = colors.surface,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                        border = BorderStroke(1.dp, if (unread > 0) colors.accent else colors.borderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(colors.surfaceMuted),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    peer?.avatarInitials?.ifBlank { peer.name.take(2).uppercase() } ?: "M",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.inkPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(peer?.name ?: "Member #$peerId", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                                    Text(formatRelativeTime(last.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                }
                                if (listing != null) {
                                    Text(listing.itemName, style = MaterialTheme.typography.labelSmall, color = colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    last.body,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (unread > 0) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (unread > 0) colors.inkPrimary else colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (unread > 0) {
                                Text(
                                    unread.toString(),
                                    style = MetricStyleSmall,
                                    color = colors.onAccent,
                                    modifier = Modifier
                                        .background(colors.accent, CircleShape)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Active chat thread
        val threadMsgs = remember(myMessages, activeKey) {
            myMessages.filter { it.threadKey == activeKey }.sortedBy { it.createdAt }
        }
        val resolvedPeerId = draftPeerId ?: threadMsgs.firstOrNull()?.let {
            if (it.senderId == uid) it.receiverId else it.senderId
        }
        val resolvedListingId = draftListingId ?: threadMsgs.firstOrNull { it.listingId != null }?.listingId
        val resolvedBookingId = draftBookingId ?: threadMsgs.firstOrNull { it.bookingId != null }?.bookingId
        val peer = resolvedPeerId?.let { state.usersById[it] }
        val listing = resolvedListingId?.let { state.listingsById[it] }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding())
                .imePadding()
        ) {
            // Thread context strip
            Surface(color = colors.surface, border = BorderStroke(1.dp, colors.borderSubtle)) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(peer?.name ?: "Conversation", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                            if (listing != null) {
                                Text(listing.itemName, style = MaterialTheme.typography.bodySmall, color = colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (resolvedBookingId != null) {
                                TextButton(onClick = { onNavigate(AppRoute.BookingDetail(resolvedBookingId)) }) {
                                    Text("View booking")
                                }
                            }
                            TextButton(onClick = { activeKey = null }) {
                                Text("All threads")
                            }
                        }
                    }
                    Text(
                        "Reminder: Chat messages never auto-confirm bookings or modify locked terms. Use Offers to finalize changes.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (threadMsgs.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            title = "Start the conversation",
                            subtitle = "Ask about pickup timing, accessories included, or care instructions."
                        )
                    }
                } else {
                    items(threadMsgs, key = { it.id }) { msg ->
                        val isMine = msg.senderId == uid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                color = if (isMine) colors.inkPrimary else colors.surface,
                                border = if (isMine) null else BorderStroke(1.dp, colors.borderSubtle),
                                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                                modifier = Modifier.fillMaxWidth(0.80f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = msg.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isMine) colors.canvas else colors.inkPrimary
                                    )
                                    Text(
                                        text = formatRelativeTime(msg.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMine) colors.canvas.copy(alpha = 0.65f) else colors.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.borderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = composer,
                    onValueChange = { composer = it },
                    placeholder = { Text("Write a message...") },
                    maxLines = 3,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = composer.trim().isNotEmpty() && resolvedPeerId != null,
                    onClick = {
                        val pid = resolvedPeerId ?: return@IconButton
                        val text = composer.trim()
                        composer = ""
                        onSendMessage(pid, text, resolvedListingId, resolvedBookingId) { newKey ->
                            activeKey = newKey
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(ShareSpaceTokens.RadiusSm))
                        .background(if (composer.trim().isNotEmpty()) colors.accent else colors.surfaceMuted)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = if (composer.trim().isNotEmpty()) colors.onAccent else colors.inkMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

// ── Notifications Screen ────────────────────────────────────────────────────────────────────────

@Composable
fun NotificationsScreen(
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeading(
                title = "Notifications",
                subtitle = "${state.unreadNotificationsCount} unread",
                actionText = if (state.unreadNotificationsCount > 0) "Mark all read" else null,
                onAction = onMarkAllRead
            )
        }
        if (state.notifications.isEmpty()) {
            item {
                EmptyStateBlock("All caught up", "Updates for booking requests, offers, handovers, and support replies appear here.")
            }
        } else {
            items(state.notifications, key = { it.id }) { notif ->
                Surface(
                    onClick = {
                        onMarkRead(notif.id)
                        when (notif.targetRoute) {
                            "BOOKING_DETAIL" -> notif.targetId?.let { onNavigate(AppRoute.BookingDetail(it)) } ?: onNavigate(AppRoute.Bookings())
                            "NEGOTIATION" -> notif.targetId?.let { onNavigate(AppRoute.Negotiation(it)) } ?: onNavigate(AppRoute.Bookings())
                            "CHAT" -> onNavigate(AppRoute.Chat())
                            "SUPPORT" -> onNavigate(AppRoute.HelpCenter(initialTab = 1, ticketId = notif.targetId))
                            "ADMIN" -> if (state.isAdmin) onNavigate(AppRoute.Admin(AdminSection.OVERVIEW))
                            else -> onNavigate(AppRoute.Bookings())
                        }
                    },
                    color = if (notif.isRead) colors.surface else colors.accentTint,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, if (notif.isRead) colors.borderSubtle else colors.accent.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                notif.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (notif.isRead) FontWeight.Medium else FontWeight.SemiBold),
                                color = colors.inkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(formatRelativeTime(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                        }
                        Text(notif.body, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                }
            }
        }
    }
}

// ── Reviews & Ratings Screen ────────────────────────────────────────────────────────────────────

@Composable
fun ReviewsScreen(
    state: ShareSpaceUiState,
    onReportReview: (Long, String, () -> Unit) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val uid = state.currentUserId ?: return
    var tab by remember { mutableIntStateOf(0) }
    val received = state.reviews.filter { it.revieweeId == uid }
    val given = state.reviews.filter { it.reviewerId == uid }
    val list = if (tab == 0) received else given
    var reportId by remember { mutableStateOf<Long?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeading(
                title = "Ratings & Reviews",
                subtitle = "Every review is tied to a real completed booking."
            )
        }
        item {
            SegmentedControl(
                options = listOf("Received (${received.size})", "Given (${given.size})"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }
        if (list.isEmpty()) {
            item {
                EmptyStateBlock(
                    title = if (tab == 0) "No reviews received yet" else "No reviews given yet",
                    subtitle = "Complete a rental booking to exchange ratings and written feedback."
                )
            }
        } else {
            items(list, key = { it.id }) { rev ->
                val listing = state.listingsById[rev.listingId]
                val booking = state.bookings.firstOrNull { it.id == rev.bookingId }
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (tab == 0) rev.reviewerName else "For ${state.usersById[rev.revieweeId]?.name ?: "Member"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = StageBrass, modifier = Modifier.size(14.dp))
                                Text("${rev.rating}.0", style = MetricStyleSmall, color = colors.inkPrimary)
                            }
                        }
                        if (listing != null) {
                            Text(
                                "${listing.itemName} · ${booking?.bookingCode ?: "Booking #${rev.bookingId}"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.inkMuted
                            )
                        }
                        Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(formatDateFull(rev.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                            if (tab == 0 && !rev.isReported) {
                                Text(
                                    "Report",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.danger,
                                    modifier = Modifier.clickable { reportId = rev.id }.padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    reportId?.let { rid ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportId = null },
            title = { Text("Report review") },
            text = {
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(enabled = reason.trim().length >= 4, onClick = {
                    onReportReview(rid, reason.trim()) { reportId = null }
                }) { Text("Report", color = colors.danger) }
            },
            dismissButton = { TextButton(onClick = { reportId = null }) { Text("Cancel") } }
        )
    }
}

// ── Account Settings Screen ─────────────────────────────────────────────────────────────────────

@Composable
fun AccountSettingsScreen(
    state: ShareSpaceUiState,
    onToggleDark: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onToggleStatic3D: (Boolean) -> Unit,
    onVerifyEmailLocal: () -> Unit,
    onChangePassword: (String, String, (String?) -> Unit) -> Unit,
    onLogout: () -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val user = state.currentUser ?: return
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var pwError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .verticalScroll(rememberScrollState())
            .padding(
                top = contentPadding.calculateTopPadding() + 18.dp,
                bottom = contentPadding.calculateBottomPadding() + 36.dp,
                start = ShareSpaceTokens.PagePadding,
                end = ShareSpaceTokens.PagePadding
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionHeading(title = "Account Settings", subtitle = "Appearance, accessibility, verification & password.")

        Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Account identity", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                Text("${user.email} · Role: ${UserRole.from(user.role).label}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = DataMonoFamily), color = colors.inkSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    InlineStatusText(
                        label = if (user.emailVerified) "Email verified (local)" else "Email unverified",
                        tone = if (user.emailVerified) StatusTone.SUCCESS else StatusTone.WARNING
                    )
                    if (!user.emailVerified) {
                        TextButton(onClick = onVerifyEmailLocal) { Text("Verify locally") }
                    }
                }
                Text(
                    "Government ID KYC is not active at launch; your profile displays verification status honestly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )
            }
        }

        Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Display & motion", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                SettingSwitchRow("Dark mode", "Deep charcoal surfaces for low-light browsing", state.darkMode, onToggleDark)
                HorizontalDivider(color = colors.borderSubtle)
                SettingSwitchRow("Reduced motion", "Disable ambient breathing in the 3D hero stage", state.reducedMotion, onToggleReducedMotion)
                HorizontalDivider(color = colors.borderSubtle)
                SettingSwitchRow("Static 2D hero preview", "Use a lightweight flat image preview on Home", state.static3DFallback, onToggleStatic3D)
            }
        }

        Surface(color = colors.surface, shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd), border = BorderStroke(1.dp, colors.borderSubtle)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Change password", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                if (pwError != null) {
                    Text(pwError!!, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                }
                OutlinedTextField(
                    value = currentPw,
                    onValueChange = { currentPw = it },
                    label = { Text("Current password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it },
                    label = { Text("New password (8+ chars, letters & number)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PrimaryButton(
                    text = "Update password",
                    enabled = currentPw.isNotEmpty() && newPw.isNotEmpty(),
                    onClick = {
                        pwError = null
                        onChangePassword(currentPw, newPw) { err ->
                            pwError = err
                            if (err == null) {
                                currentPw = ""
                                newPw = ""
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SecondaryButton(text = "Sign out", onClick = onLogout, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val colors = SSTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = colors.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(checkedThumbColor = colors.onAccent, checkedTrackColor = colors.accent)
        )
    }
}
