package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BookingEntity
import com.example.data.model.BookingStatus
import com.example.data.model.DeliveryMode
import com.example.data.model.DisputeCategory
import com.example.data.model.HandoverRecordEntity
import com.example.data.model.OfferStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.RentalOfferEntity
import com.example.data.model.RentalUnit
import com.example.data.model.formatDateFull
import com.example.data.model.formatDateShort
import com.example.data.model.formatDateTime
import com.example.data.model.formatInr
import com.example.data.model.formatRelativeTime
import com.example.data.service.SmartAssistantService
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.InlineStatusText
import com.example.ui.components.ListingMedia
import com.example.ui.components.NeighborhoodMapCanvas
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.SegmentedControl
import com.example.ui.components.StatusTone
import com.example.ui.theme.DataMonoFamily
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.MetricStyleSmall
import com.example.ui.theme.PriceStyleLarge
import com.example.ui.theme.PriceStyleMedium
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.theme.StageBrass
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ShareSpaceUiState
import java.util.Calendar

fun bookingStatusTone(status: BookingStatus): StatusTone = when (status) {
    BookingStatus.COMPLETED, BookingStatus.RETURNED, BookingStatus.CONFIRMED, BookingStatus.ACCEPTED -> StatusTone.SUCCESS
    BookingStatus.ACTIVE_RENTAL, BookingStatus.PICKED_UP, BookingStatus.READY_FOR_PICKUP -> StatusTone.INFO
    BookingStatus.REQUEST_SUBMITTED, BookingStatus.AWAITING_OWNER_RESPONSE, BookingStatus.NEGOTIATING, BookingStatus.RETURN_PENDING -> StatusTone.WARNING
    BookingStatus.CANCELLED, BookingStatus.DISPUTED -> StatusTone.DANGER
}

fun paymentStatusTone(status: PaymentStatus): StatusTone = when (status) {
    PaymentStatus.PAID_MANUALLY_CONFIRMED, PaymentStatus.NOT_REQUIRED -> StatusTone.SUCCESS
    PaymentStatus.PAYMENT_ARRANGED_DIRECTLY, PaymentStatus.REFUNDED -> StatusTone.INFO
    PaymentStatus.AWAITING_PAYMENT -> StatusTone.WARNING
    PaymentStatus.PAYMENT_DISPUTED -> StatusTone.DANGER
}

// ── Bookings Hub Screen ─────────────────────────────────────────────────────────────────────────

@Composable
fun BookingsScreen(
    initialTab: Int,
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val uid = state.currentUserId
    var tab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }

    val mine = remember(state.bookings, uid) {
        if (uid == null) emptyList()
        else state.bookings.filter { it.borrowerId == uid || it.ownerId == uid }
    }

    val pendingStatuses = setOf(
        BookingStatus.REQUEST_SUBMITTED.name,
        BookingStatus.AWAITING_OWNER_RESPONSE.name,
        BookingStatus.NEGOTIATING.name
    )
    val historyStatuses = setOf(
        BookingStatus.COMPLETED.name,
        BookingStatus.CANCELLED.name,
        BookingStatus.RETURNED.name
    )

    val filtered = remember(mine, tab, uid) {
        when (tab) {
            0 -> mine.filter { it.borrowerId == uid && it.status !in historyStatuses }
            1 -> mine.filter { it.ownerId == uid && it.status !in historyStatuses }
            2 -> mine.filter { it.status in pendingStatuses }
            else -> mine.filter { it.status in historyStatuses || it.status == BookingStatus.DISPUTED.name }
        }
    }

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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeading(
                title = "Bookings & Requests",
                subtitle = "Track borrowing, lending, offers, and handover checklists.",
                useSerif = true
            )
        }

        item {
            SegmentedControl(
                options = listOf("Borrowing", "Lending", "Requests", "History"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        if (filtered.isEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                EmptyStateBlock(
                    title = when (tab) {
                        0 -> "No active borrowings"
                        1 -> "No active lending bookings"
                        2 -> "No pending requests or offers"
                        else -> "No past bookings yet"
                    },
                    subtitle = "Browse nearby listings to send a request, or list an item to start sharing with neighbors.",
                    actionLabel = "Explore Discover",
                    onAction = { onNavigate(AppRoute.Discover()) }
                )
            }
        } else {
            items(filtered, key = { it.id }) { booking ->
                val listing = state.listingsById[booking.listingId]
                val isOwner = booking.ownerId == uid
                val peer = state.usersById[if (isOwner) booking.borrowerId else booking.ownerId]
                val status = BookingStatus.from(booking.status)
                val payment = PaymentStatus.from(booking.paymentStatus)
                val unit = RentalUnit.from(booking.rentalUnit)
                val pendingOfferCount = state.offers.count {
                    it.bookingId == booking.id && it.status == OfferStatus.PENDING.name
                }

                Surface(
                    onClick = { onNavigate(AppRoute.BookingDetail(booking.id)) },
                    color = colors.surface,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ListingMedia(
                                imageKey = listing?.imageKey ?: "photo_dslr",
                                contentDescription = listing?.itemName ?: "Listing",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(ShareSpaceTokens.RadiusSm))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${booking.bookingCode} · ${if (isOwner) "Lending" else "Borrowing"}",
                                    style = MetricStyleSmall,
                                    color = colors.inkMuted
                                )
                                Text(
                                    text = listing?.itemName ?: "Resource #${booking.listingId}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatDateShort(booking.startMillis)} – ${formatDateShort(booking.endMillis)} · ${booking.quantity} ${unit.shortLabel}${if (booking.quantity > 1) "s" else ""} · ${peer?.name ?: "Member"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                InlineStatusText(label = status.label, tone = bookingStatusTone(status))
                                Text(
                                    text = payment.label + if (payment.isSelfReported) " (self-reported)" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted
                                )
                            }
                            Text(
                                text = if (booking.isFreeSharing) "Free" else formatInr(booking.totalAgreedAmount),
                                style = PriceStyleMedium,
                                color = if (booking.isFreeSharing) colors.accent else colors.inkPrimary
                            )
                        }

                        if (pendingOfferCount > 0 || status == BookingStatus.NEGOTIATING) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ShareSpaceTokens.RadiusSm))
                                    .background(colors.accentTint)
                                    .clickable { onNavigate(AppRoute.Negotiation(booking.id)) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (pendingOfferCount > 0) "$pendingOfferCount active offer awaiting response" else "Open offer negotiation",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.accent
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Booking Detail Screen (13-stage lifecycle, direct payment, handover, dispute, review) ──────

@Composable
fun BookingDetailScreen(
    bookingId: Long,
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onAdvanceStatus: (Long, BookingStatus, String) -> Unit,
    onUpdatePayment: (Long, PaymentStatus, String, String) -> Unit,
    onSaveHandover: (Long, String, Boolean, Boolean, Boolean, Boolean, String, String, Boolean) -> Unit,
    onOpenDispute: (Long, DisputeCategory, String, String, () -> Unit) -> Unit,
    onSubmitReview: (Long, Int, String, () -> Unit) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val booking = state.bookings.firstOrNull { it.id == bookingId }
    val uid = state.currentUserId

    if (booking == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .padding(ShareSpaceTokens.PagePadding),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateBlock(
                title = "Booking not found",
                subtitle = "This booking record could not be located.",
                actionLabel = "Back to Bookings",
                onAction = { onNavigate(AppRoute.Bookings()) }
            )
        }
        return
    }

    val isOwner = booking.ownerId == uid
    val isBorrower = booking.borrowerId == uid
    val isParticipant = isOwner || isBorrower
    if (!isParticipant && !state.isAdmin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .padding(ShareSpaceTokens.PagePadding),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateBlock(
                title = "Private booking record",
                subtitle = "Only the listing owner, borrower, or authorized moderators can view this agreement."
            )
        }
        return
    }

    val listing = state.listingsById[booking.listingId]
    val owner = state.usersById[booking.ownerId]
    val borrower = state.usersById[booking.borrowerId]
    val peer = if (isOwner) borrower else owner
    val status = BookingStatus.from(booking.status)
    val payment = PaymentStatus.from(booking.paymentStatus)
    val unit = RentalUnit.from(booking.rentalUnit)
    val delivery = DeliveryMode.from(booking.deliveryMode)
    val revealExact = status.revealsExactLocation() && (isParticipant || state.isAdmin)

    val pickupRecord = state.handovers.firstOrNull { it.bookingId == booking.id && it.phase == "PICKUP" }
    val returnRecord = state.handovers.firstOrNull { it.bookingId == booking.id && it.phase == "RETURN" }
    val existingDispute = state.disputes.firstOrNull { it.bookingId == booking.id }
    val hasReviewed = state.reviews.any { it.bookingId == booking.id && it.reviewerId == uid }
    val offerCount = state.offers.count { it.bookingId == booking.id }

    var showLifecycleSteps by remember { mutableStateOf(false) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var handoverPhaseDialog by remember { mutableStateOf<String?>(null) }
    var showDisputeDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 36.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header card
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${booking.bookingCode} · v${booking.agreementVersion}",
                            style = MetricStyleSmall.copy(fontFamily = DataMonoFamily),
                            color = colors.inkMuted
                        )
                        InlineStatusText(label = status.label, tone = bookingStatusTone(status))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (listing != null) onNavigate(AppRoute.ItemDetail(listing.id)) },
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ListingMedia(
                            imageKey = listing?.imageKey ?: "photo_dslr",
                            contentDescription = listing?.itemName ?: "Listing",
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(ShareSpaceTokens.RadiusSm))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = listing?.itemName ?: "Resource #${booking.listingId}",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.inkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Owner: ${owner?.name ?: "Member"} · Borrower: ${borrower?.name ?: "Member"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                            Text(
                                text = "${formatDateTime(booking.startMillis)} → ${formatDateTime(booking.endMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                    }

                    if (booking.cancellationReason.isNotBlank() && status == BookingStatus.CANCELLED) {
                        Text(
                            text = "Cancellation note: ${booking.cancellationReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.danger
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryButton(
                            text = "Offers ($offerCount)",
                            onClick = { onNavigate(AppRoute.Negotiation(booking.id)) },
                            modifier = Modifier.weight(1f)
                        )
                        if (peer != null && isParticipant) {
                            SecondaryButton(
                                text = "Message",
                                onClick = {
                                    onNavigate(
                                        AppRoute.Chat(
                                            activeThreadKey = "booking_${booking.id}",
                                            peerId = peer.id,
                                            listingId = booking.listingId,
                                            bookingId = booking.id
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Next Lifecycle Actions (Participant only)
        if (isParticipant && status != BookingStatus.CANCELLED && status != BookingStatus.COMPLETED) {
            item {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Next step", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                        when (status) {
                            BookingStatus.REQUEST_SUBMITTED, BookingStatus.AWAITING_OWNER_RESPONSE -> {
                                if (isOwner) {
                                    Text(
                                        "Review the borrower's terms, accept directly, or propose a counteroffer.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        PrimaryButton(
                                            text = "Accept & Confirm",
                                            onClick = { onAdvanceStatus(booking.id, BookingStatus.CONFIRMED, "") },
                                            useAccent = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        SecondaryButton(
                                            text = "Counteroffer",
                                            onClick = { onNavigate(AppRoute.Negotiation(booking.id)) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                } else {
                                    Text(
                                        "Waiting for ${owner?.name ?: "the owner"} to respond. You can adjust terms via Offers anytime before confirmation.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted
                                    )
                                    SecondaryButton(
                                        text = "Review or Modify Offer",
                                        onClick = { onNavigate(AppRoute.Negotiation(booking.id)) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            BookingStatus.NEGOTIATING -> {
                                Text(
                                    "Negotiation is open. Accept the latest pending offer or send a structured counteroffer.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted
                                )
                                PrimaryButton(
                                    text = "Open Negotiation Room",
                                    onClick = { onNavigate(AppRoute.Negotiation(booking.id)) },
                                    useAccent = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            BookingStatus.ACCEPTED -> {
                                PrimaryButton(
                                    text = "Confirm Booking & Lock Dates",
                                    onClick = { onAdvanceStatus(booking.id, BookingStatus.CONFIRMED, "") },
                                    useAccent = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            BookingStatus.CONFIRMED -> {
                                if (isOwner) {
                                    PrimaryButton(
                                        text = "Mark Ready for Pickup",
                                        onClick = { onAdvanceStatus(booking.id, BookingStatus.READY_FOR_PICKUP, "") },
                                        useAccent = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(
                                        "Exact handover address is now unlocked below. Coordinate pickup and complete the pickup checklist together.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                            BookingStatus.READY_FOR_PICKUP -> {
                                PrimaryButton(
                                    text = "Confirm Item Picked Up",
                                    onClick = { onAdvanceStatus(booking.id, BookingStatus.PICKED_UP, "") },
                                    useAccent = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            BookingStatus.PICKED_UP -> {
                                PrimaryButton(
                                    text = "Start Active Rental",
                                    onClick = { onAdvanceStatus(booking.id, BookingStatus.ACTIVE_RENTAL, "") },
                                    useAccent = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            BookingStatus.ACTIVE_RENTAL -> {
                                PrimaryButton(
                                    text = "Mark Return Pending",
                                    onClick = { onAdvanceStatus(booking.id, BookingStatus.RETURN_PENDING, "") },
                                    useAccent = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            BookingStatus.RETURN_PENDING -> {
                                if (isOwner) {
                                    PrimaryButton(
                                        text = "Confirm Item Returned",
                                        onClick = { onAdvanceStatus(booking.id, BookingStatus.RETURNED, "") },
                                        useAccent = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(
                                        "Complete the return condition checklist below with the owner to close the rental.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                            BookingStatus.RETURNED -> {
                                if (isOwner) {
                                    PrimaryButton(
                                        text = "Mark Booking Completed",
                                        onClick = { onAdvanceStatus(booking.id, BookingStatus.COMPLETED, "") },
                                        useAccent = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(
                                        "Item return recorded. Waiting for owner's final completion tap to unlock reviews.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                            BookingStatus.DISPUTED -> {
                                Text(
                                    "This booking is under moderator review. No automatic penalties are applied until evidence is examined.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.danger
                                )
                            }
                            else -> Unit
                        }

                        if (status.stepOrder in 1..6) {
                            TextButton(
                                onClick = { showCancelDialog = true },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Cancel booking", color = colors.danger)
                            }
                        }
                    }
                }
            }
        }

        // Review prompt when Completed
        if (isParticipant && status == BookingStatus.COMPLETED) {
            item {
                Surface(
                    color = colors.accentTint,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (hasReviewed) "Review submitted" else "Share your experience",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = if (hasReviewed) "Thank you for leaving a transaction-linked review."
                                else "Rate ${peer?.name ?: "your peer"} based on this completed booking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                        if (!hasReviewed) {
                            Spacer(Modifier.width(12.dp))
                            PrimaryButton(
                                text = "Rate",
                                onClick = { showReviewDialog = true },
                                useAccent = true
                            )
                        }
                    }
                }
            }
        }

        // 13-stage Lifecycle Progress Accordion
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showLifecycleSteps = !showLifecycleSteps },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Booking lifecycle", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                            Text(
                                text = if (status.stepOrder > 0) "Stage ${status.stepOrder} of 11 · ${status.label}" else "Status: ${status.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }
                        Icon(
                            imageVector = if (showLifecycleSteps) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle lifecycle stages",
                            tint = colors.inkMuted
                        )
                    }

                    if (showLifecycleSteps) {
                        HorizontalDivider(color = colors.borderSubtle)
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            BookingStatus.linearLifecycle.forEach { step ->
                                val reached = status.stepOrder >= step.stepOrder && status.stepOrder > 0
                                val isCurrent = status == step
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (reached) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = when {
                                            isCurrent -> colors.accent
                                            reached -> colors.success
                                            else -> colors.border
                                        },
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${step.stepOrder.toString().padStart(2, '0')}. ${step.label}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (reached) colors.inkPrimary else colors.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Agreed Financial & Schedule Terms (Immutable Snapshot)
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Agreed terms snapshot", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                    Text(
                        "Locked record of confirmed pricing and schedule. Changes require an accepted counteroffer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                    Spacer(Modifier.height(2.dp))
                    KeyValueRow("Sharing mode", if (booking.isFreeSharing) "Free community share" else "Paid rental")
                    KeyValueRow("Duration", "${booking.quantity} ${unit.label.lowercase()} unit(s)")
                    KeyValueRow("Delivery mode", delivery.label)
                    KeyValueRow("Rental fee", if (booking.isFreeSharing) "₹0" else formatInr(booking.agreedRentalPrice))
                    KeyValueRow("Delivery charge", formatInr(booking.deliveryCharge))
                    KeyValueRow("Refundable deposit", formatInr(booking.securityDeposit))
                    HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total agreed (incl. deposit)", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                        Text(
                            text = if (booking.isFreeSharing && booking.securityDeposit == 0) "Free" else formatInr(booking.totalAgreedAmount),
                            style = PriceStyleLarge,
                            color = colors.inkPrimary
                        )
                    }
                    if (booking.specialConditions.isNotBlank()) {
                        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        Text("Special conditions", style = MaterialTheme.typography.labelMedium, color = colors.inkMuted)
                        Text(booking.specialConditions, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                }
            }
        }

        // Direct Payment Tracking (Strictly NO Online Card Collection)
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Direct payment status", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                        InlineStatusText(label = payment.label, tone = paymentStatusTone(payment))
                    }
                    Surface(
                        color = colors.warningBg,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                    ) {
                        Text(
                            text = "Self-reported — not independently verified. SHARESPACE does not collect online card or Razorpay payments at launch; settle directly via UPI or cash.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.warning,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    KeyValueRow("Deposit status", booking.depositStatus.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() })
                    KeyValueRow("Borrower marked paid", if (booking.borrowerMarkedPaid) "Yes" else "Not yet")
                    KeyValueRow("Owner confirmed receipt", if (booking.ownerConfirmedPayment) "Yes" else "Not yet")
                    if (booking.paymentNote.isNotBlank()) {
                        Text(booking.paymentNote, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                    }
                    if (isParticipant && !booking.isFreeSharing) {
                        SecondaryButton(
                            text = "Update Direct Payment Log",
                            onClick = { showPaymentDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Handover & Location Privacy Map
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pickup & return location", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                NeighborhoodMapCanvas(
                    approxLabel = listing?.approxLocation ?: "Pune neighborhood",
                    exactAddress = if (revealExact) booking.pickupLocation else null,
                    itemLat = listing?.latitude ?: 18.5204,
                    itemLng = listing?.longitude ?: 73.8567,
                    peerLat = if (revealExact) booking.borrowerLat else null,
                    peerLng = if (revealExact) booking.borrowerLng else null,
                    revealExact = revealExact
                )
                if (revealExact) {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Pickup: ${booking.pickupLocation}", style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary)
                            Text("Return: ${booking.returnLocation}", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        }
                    }
                }
            }
        }

        // Dual-Party Pickup & Return Handover Checklists
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Handover condition checklists", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                    Text(
                        "Inspect condition together at pickup and return. Both sides confirm with timestamped records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                    HandoverPhaseSummary(
                        title = "Pickup inspection",
                        record = pickupRecord,
                        canEdit = isParticipant && status != BookingStatus.CANCELLED,
                        onOpen = { handoverPhaseDialog = "PICKUP" }
                    )
                    HorizontalDivider(color = colors.borderSubtle)
                    HandoverPhaseSummary(
                        title = "Return inspection",
                        record = returnRecord,
                        canEdit = isParticipant && status != BookingStatus.CANCELLED,
                        onOpen = { handoverPhaseDialog = "RETURN" }
                    )
                }
            }
        }

        // Evidence-Based Dispute Section
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, if (existingDispute != null) colors.danger.copy(alpha = 0.4f) else colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null, tint = if (existingDispute != null) colors.danger else colors.inkMuted, modifier = Modifier.size(18.dp))
                        Text("Dispute & resolution", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                    }
                    if (existingDispute != null) {
                        InlineStatusText(
                            label = "${DisputeCategory.from(existingDispute.category).label} · ${existingDispute.status.replace('_', ' ')}",
                            tone = if (existingDispute.status == "RESOLVED") StatusTone.SUCCESS else StatusTone.DANGER
                        )
                        Text(existingDispute.description, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                        if (existingDispute.evidenceItems().isNotEmpty()) {
                            Text(
                                "Evidence: ${existingDispute.evidenceItems().joinToString(" · ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted
                            )
                        }
                        if (existingDispute.resolutionDecision.isNotBlank()) {
                            Surface(color = colors.surfaceSubtle, shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)) {
                                Text(
                                    text = "Admin resolution: ${existingDispute.resolutionDecision}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            "If an item is damaged, missing parts, late, or misrepresented, log an evidence-based dispute. Moderators review condition records before making any decision.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                        if (isParticipant) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SecondaryButton(
                                    text = "Report Issue / Dispute",
                                    onClick = { showDisputeDialog = true },
                                    modifier = Modifier.weight(1f)
                                )
                                SecondaryButton(
                                    text = "Support Ticket",
                                    onClick = { onNavigate(AppRoute.HelpCenter(initialTab = 1)) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showCancelDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel booking") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Provide a brief reason for cancelling ${booking.bookingCode}.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAdvanceStatus(booking.id, BookingStatus.CANCELLED, reason.ifBlank { "Cancelled by participant." })
                    showCancelDialog = false
                }) { Text("Confirm cancel", color = colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Keep booking") }
            }
        )
    }

    if (showPaymentDialog) {
        var selectedStatus by remember { mutableStateOf(payment) }
        var depositStatus by remember { mutableStateOf(booking.depositStatus) }
        var note by remember { mutableStateOf(booking.paymentNote) }
        val allowed = listOf(
            PaymentStatus.AWAITING_PAYMENT,
            PaymentStatus.PAYMENT_ARRANGED_DIRECTLY,
            PaymentStatus.PAID_MANUALLY_CONFIRMED,
            PaymentStatus.REFUNDED,
            PaymentStatus.PAYMENT_DISPUTED
        )
        val depositChoices = listOf("NONE", "HELD_DIRECTLY", "RETURNED", "DISPUTED")

        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Log direct payment") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "All statuses below are self-reported records between participants. No money is collected by SHARESPACE.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                    allowed.forEach { st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedStatus = st },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selectedStatus == st, onClick = { selectedStatus = st })
                            Text(st.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    HorizontalDivider(color = colors.borderSubtle)
                    Text("Security deposit status", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        depositChoices.forEach { dc ->
                            val active = depositStatus == dc
                            Surface(
                                onClick = { depositStatus = dc },
                                color = if (active) colors.inkPrimary else colors.surfaceSubtle,
                                shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                            ) {
                                Text(
                                    text = dc.replace('_', ' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) colors.canvas else colors.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Reference / note (e.g. UPI or cash)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdatePayment(booking.id, selectedStatus, note.trim(), depositStatus)
                    showPaymentDialog = false
                }) { Text("Save status") }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) { Text("Cancel") }
            }
        )
    }

    handoverPhaseDialog?.let { phase ->
        val existing = if (phase == "PICKUP") pickupRecord else returnRecord
        HandoverChecklistDialog(
            phase = phase,
            existing = existing,
            onDismiss = { handoverPhaseDialog = null },
            onSave = { power, ext, acc, idOk, notes, photosPipe, confirm ->
                onSaveHandover(booking.id, phase, power, ext, acc, idOk, notes, photosPipe, confirm)
                handoverPhaseDialog = null
            }
        )
    }

    if (showDisputeDialog) {
        var cat by remember { mutableStateOf(DisputeCategory.INCORRECT_CONDITION) }
        var desc by remember { mutableStateOf("") }
        var evidence by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDisputeDialog = false },
            title = { Text("Open evidence-based dispute") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Moderators inspect handover logs, agreed terms, and messages before deciding.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                    DisputeCategory.entries.forEach { dc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { cat = dc },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = cat == dc, onClick = { cat = dc })
                            Text(dc.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Describe what happened") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = evidence,
                        onValueChange = { evidence = it },
                        label = { Text("Evidence notes / photo refs (separate with |)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = desc.trim().length >= 10,
                    onClick = {
                        onOpenDispute(booking.id, cat, desc.trim(), evidence.trim()) {
                            showDisputeDialog = false
                        }
                    }
                ) { Text("Submit dispute", color = colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { showDisputeDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showReviewDialog) {
        var stars by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate ${peer?.name ?: "member"}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Transaction-linked review for ${booking.bookingCode}.", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { s ->
                            IconButton(onClick = { stars = s }, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "$s stars",
                                    tint = if (s <= stars) StageBrass else colors.border,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Written review") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = comment.trim().length >= 5,
                    onClick = {
                        onSubmitReview(booking.id, stars, comment.trim()) {
                            showReviewDialog = false
                        }
                    }
                ) { Text("Publish review") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun KeyValueRow(label: String, value: String) {
    val colors = SSTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
        Text(value, style = MetricStyleSmall, color = colors.inkPrimary)
    }
}

@Composable
private fun HandoverPhaseSummary(
    title: String,
    record: HandoverRecordEntity?,
    canEdit: Boolean,
    onOpen: () -> Unit
) {
    val colors = SSTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
            val bothConfirmed = record?.ownerConfirmed == true && record.borrowerConfirmed
            InlineStatusText(
                label = when {
                    bothConfirmed -> "Dual confirmed"
                    record != null && (record.ownerConfirmed || record.borrowerConfirmed) -> "1 of 2 confirmed"
                    record != null -> "Draft saved"
                    else -> "Not started"
                },
                tone = when {
                    bothConfirmed -> StatusTone.SUCCESS
                    record != null -> StatusTone.WARNING
                    else -> StatusTone.NEUTRAL
                }
            )
        }
        if (record != null) {
            val checks = listOf(
                record.powerAndFunctionOk to "Function",
                record.exteriorCleanOk to "Exterior",
                record.accessoriesCompleteOk to "Accessories",
                record.serialOrIdentityVerified to "ID/Serial"
            )
            Text(
                text = checks.joinToString(" · ") { (ok, name) -> "${if (ok) "Checked" else "Pending"}: $name" },
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary
            )
            if (record.conditionNotes.isNotBlank()) {
                Text(record.conditionNotes, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
            }
            if (record.photos().isNotEmpty()) {
                Text("${record.photos().size} photo/evidence item(s) attached", style = MaterialTheme.typography.bodySmall, color = colors.accent)
            }
            val ownerTs = record.ownerConfirmedAt?.let { "Owner ${formatDateTime(it)}" } ?: "Owner pending"
            val borrowerTs = record.borrowerConfirmedAt?.let { "Borrower ${formatDateTime(it)}" } ?: "Borrower pending"
            Text("$ownerTs · $borrowerTs", style = MetricStyleSmall, color = colors.inkMuted)
        }
        if (canEdit) {
            Text(
                text = if (record == null) "Start checklist" else "Inspect & confirm checklist",
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
                modifier = Modifier
                    .clickable(onClick = onOpen)
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun HandoverChecklistDialog(
    phase: String,
    existing: HandoverRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (Boolean, Boolean, Boolean, Boolean, String, String, Boolean) -> Unit
) {
    val colors = SSTheme.colors
    val context = LocalContext.current
    var powerOk by remember { mutableStateOf(existing?.powerAndFunctionOk ?: false) }
    var exteriorOk by remember { mutableStateOf(existing?.exteriorCleanOk ?: false) }
    var accessoriesOk by remember { mutableStateOf(existing?.accessoriesCompleteOk ?: false) }
    var idVerified by remember { mutableStateOf(existing?.serialOrIdentityVerified ?: false) }
    var notes by remember { mutableStateOf(existing?.conditionNotes ?: "") }
    var evidenceItems by remember { mutableStateOf(existing?.photos() ?: emptyList()) }
    var newTag by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val safe = uris.map { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                uri.toString()
            }
            evidenceItems = (evidenceItems + safe).distinct().take(6)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${phase.lowercase().replaceFirstChar { it.uppercase() }} checklist") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChecklistToggleRow("Power & working function verified", powerOk) { powerOk = it }
                ChecklistToggleRow("Exterior clean & undamaged", exteriorOk) { exteriorOk = it }
                ChecklistToggleRow("All listed accessories included", accessoriesOk) { accessoriesOk = it }
                ChecklistToggleRow("Serial number / member identity checked", idVerified) { idVerified = it }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Condition notes & observations") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Photo / evidence (${evidenceItems.size}/6)", style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Attach photos")
                    }
                }

                if (evidenceItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        evidenceItems.forEach { item ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ShareSpaceTokens.RadiusSm))
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(ShareSpaceTokens.RadiusSm))
                            ) {
                                if (item.startsWith("content://") || item.startsWith("file://")) {
                                    ListingMedia(
                                        imageKey = item,
                                        contentDescription = "Evidence photo",
                                        modifier = Modifier.size(56.dp)
                                    )
                                } else {
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove",
                                    tint = colors.danger,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                        .background(colors.surface.copy(alpha = 0.85f))
                                        .clickable { evidenceItems = evidenceItems - item }
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newTag,
                        onValueChange = { newTag = it },
                        label = { Text("Add descriptive tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = newTag.trim().isNotEmpty(),
                        onClick = {
                            evidenceItems = (evidenceItems + newTag.trim()).take(6)
                            newTag = ""
                        }
                    ) { Text("Add") }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                    onSave(powerOk, exteriorOk, accessoriesOk, idVerified, notes.trim(), evidenceItems.joinToString("|"), false)
                }) { Text("Save draft") }
                TextButton(onClick = {
                    onSave(powerOk, exteriorOk, accessoriesOk, idVerified, notes.trim(), evidenceItems.joinToString("|"), true)
                }) { Text("Confirm", fontWeight = FontWeight.Bold, color = colors.accent) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun ChecklistToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = SSTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(checkedColor = colors.accent)
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary)
    }
}

// ── Negotiation & Smart Offers Room ─────────────────────────────────────────────────────────────

@Composable
fun NegotiationScreen(
    bookingId: Long,
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onAcceptOffer: (Long) -> Unit,
    onRejectOffer: (Long, String) -> Unit,
    onSubmitCounterOffer: (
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
        onSuccess: () -> Unit
    ) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val booking = state.bookings.firstOrNull { it.id == bookingId }
    val uid = state.currentUserId

    if (booking == null) {
        Box(modifier = Modifier.fillMaxSize().background(colors.canvas).padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStateBlock("Negotiation unavailable", "Booking record not found.")
        }
        return
    }

    val listing = state.listingsById[booking.listingId]
    val isOwner = booking.ownerId == uid
    val isBorrower = booking.borrowerId == uid
    val isParticipant = isOwner || isBorrower
    val bookingOffers = remember(state.offers, booking.id) {
        state.offers.filter { it.bookingId == booking.id }.sortedBy { it.createdAt }
    }
    val latestOffer = bookingOffers.lastOrNull()
    val status = BookingStatus.from(booking.status)
    val canNegotiate = isParticipant && status in setOf(
        BookingStatus.REQUEST_SUBMITTED,
        BookingStatus.AWAITING_OWNER_RESPONSE,
        BookingStatus.NEGOTIATING
    )

    val supportedUnits = listing?.supportedUnits() ?: listOf(RentalUnit.from(booking.rentalUnit))
    var unit by remember(latestOffer?.id) { mutableStateOf(RentalUnit.from(latestOffer?.proposedUnit ?: booking.rentalUnit)) }
    var qty by remember(latestOffer?.id) { mutableIntStateOf(latestOffer?.proposedQuantity ?: booking.quantity) }
    var priceText by remember(latestOffer?.id) {
        mutableStateOf((latestOffer?.proposedPrice ?: booking.agreedRentalPrice).toString())
    }
    var deliveryChargeText by remember(latestOffer?.id) {
        mutableStateOf((latestOffer?.proposedDeliveryCharge ?: booking.deliveryCharge).toString())
    }
    var deliveryMode by remember(latestOffer?.id) {
        mutableStateOf(DeliveryMode.from(latestOffer?.deliveryMode ?: booking.deliveryMode))
    }
    var pickup by remember(latestOffer?.id) { mutableStateOf(latestOffer?.pickupLocation ?: booking.pickupLocation) }
    var returnLoc by remember(latestOffer?.id) { mutableStateOf(latestOffer?.returnLocation ?: booking.returnLocation) }
    var note by remember { mutableStateOf("") }
    var dayOffset by remember { mutableIntStateOf(0) }
    var startHour by remember { mutableIntStateOf(10) }
    var showSmartAssist by remember { mutableStateOf(true) }
    var rejectTargetId by remember { mutableStateOf<Long?>(null) }

    val baseListingTotal = remember(listing, unit, qty) {
        if (listing == null || booking.isFreeSharing) 0 else listing.priceFor(unit) * qty
    }
    val smartSuggestion = remember(baseListingTotal, latestOffer?.proposedPrice, isOwner, listing?.itemName) {
        SmartAssistantService.suggestNegotiation(
            listingBaseTotal = baseListingTotal,
            latestProposedPrice = latestOffer?.proposedPrice ?: booking.agreedRentalPrice,
            isOwnerResponding = isOwner,
            itemName = listing?.itemName ?: "this item"
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 36.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${booking.bookingCode} · Offer History",
                    style = MetricStyleSmall,
                    color = colors.inkMuted
                )
                Text(
                    text = listing?.itemName ?: "Resource #${booking.listingId}",
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = DisplaySerifFamily),
                    color = colors.inkPrimary
                )
                InlineStatusText(label = status.label, tone = bookingStatusTone(status))
            }
        }

        item {
            Surface(
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Text(
                    text = "Structured terms protect both sides. Chat messages never auto-confirm bookings; both owner and borrower must accept the same offer version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (bookingOffers.isEmpty()) {
            item {
                EmptyStateBlock(
                    title = "No formal offers logged yet",
                    subtitle = "Submit a structured proposal below to start negotiation."
                )
            }
        } else {
            items(bookingOffers, key = { it.id }) { offer ->
                val offerStatus = OfferStatus.from(offer.status)
                val isFromMe = offer.proposerId == uid
                val canRespond = isParticipant && !isFromMe && offerStatus == OfferStatus.PENDING && canNegotiate
                OfferCard(
                    offer = offer,
                    offerStatus = offerStatus,
                    isFromMe = isFromMe,
                    isFree = booking.isFreeSharing,
                    canRespond = canRespond,
                    onAccept = { onAcceptOffer(offer.id) },
                    onDecline = { rejectTargetId = offer.id }
                )
            }
        }

        if (canNegotiate) {
            // Optional Smart Negotiation Assistant (NEVER auto-sends)
            item {
                Surface(
                    color = colors.accentTint,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSmartAssist = !showSmartAssist },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                Text("Smart Negotiation Helper", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                            }
                            Icon(
                                if (showSmartAssist) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.accent
                            )
                        }
                        if (showSmartAssist) {
                            Text(smartSuggestion.summary, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                            Text(
                                "Draft reply: \"${smartSuggestion.draftMessage}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Local catalog calculation · Never auto-sent",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkMuted
                                )
                                TextButton(onClick = {
                                    priceText = smartSuggestion.suggestedPrice.toString()
                                    note = smartSuggestion.draftMessage
                                }) {
                                    Text("Prefill draft", color = colors.accent, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Counteroffer Composer
            item {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Submit counteroffer", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)

                        Text("Rental unit", style = MaterialTheme.typography.labelMedium, color = colors.inkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            supportedUnits.forEach { u ->
                                val active = unit == u
                                Surface(
                                    onClick = {
                                        unit = u
                                        if (listing != null && !booking.isFreeSharing) {
                                            priceText = (listing.priceFor(u) * qty).toString()
                                        }
                                    },
                                    color = if (active) colors.inkPrimary else colors.surfaceSubtle,
                                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                                ) {
                                    Text(
                                        u.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) colors.canvas else colors.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Duration (${unit.shortLabel}s)", style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(
                                    onClick = { if (qty > 1) qty -= 1 },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                                ) { Icon(Icons.Rounded.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp)) }
                                Text(qty.toString(), style = MetricStyleSmall)
                                IconButton(
                                    onClick = { if (qty < 60) qty += 1 },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                                ) { Icon(Icons.Rounded.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp)) }
                            }
                        }

                        if (!booking.isFreeSharing) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = priceText,
                                    onValueChange = { v -> priceText = v.filter { it.isDigit() } },
                                    label = { Text("Proposed rental (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = deliveryChargeText,
                                    onValueChange = { v -> deliveryChargeText = v.filter { it.isDigit() } },
                                    label = { Text("Delivery fee (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text("Shift start date", style = MaterialTheme.typography.labelMedium, color = colors.inkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            listOf(0 to "Keep date", 1 to "+1 day", 2 to "+2 days", 3 to "+3 days", 7 to "+1 wk").forEach { (off, label) ->
                                val active = dayOffset == off
                                Surface(
                                    onClick = { dayOffset = off },
                                    color = if (active) colors.accent else colors.surfaceSubtle,
                                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) colors.onAccent else colors.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        if (unit == RentalUnit.HOURLY) {
                            Text("Start hour", style = MaterialTheme.typography.labelMedium, color = colors.inkMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf(8, 9, 10, 12, 14, 16, 18, 20).forEach { hr ->
                                    val active = startHour == hr
                                    Surface(
                                        onClick = { startHour = hr },
                                        color = if (active) colors.inkPrimary else colors.surfaceSubtle,
                                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                                    ) {
                                        Text(
                                            "${if (hr > 12) hr - 12 else hr} ${if (hr >= 12) "PM" else "AM"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) colors.canvas else colors.inkSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text("Delivery mode", style = MaterialTheme.typography.labelMedium, color = colors.inkMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            DeliveryMode.entries.forEach { dm ->
                                val active = deliveryMode == dm
                                Surface(
                                    onClick = { deliveryMode = dm },
                                    color = if (active) colors.inkPrimary else colors.surfaceSubtle,
                                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                                ) {
                                    Text(
                                        dm.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) colors.canvas else colors.inkSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = pickup,
                            onValueChange = { pickup = it },
                            label = { Text("Pickup location") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = returnLoc,
                            onValueChange = { returnLoc = it },
                            label = { Text("Return location") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Message to ${if (isOwner) "borrower" else "owner"}") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        PrimaryButton(
                            text = "Send Counteroffer",
                            useAccent = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val baseStart = latestOffer?.startMillis ?: booking.startMillis
                                val cal = Calendar.getInstance().apply {
                                    timeInMillis = baseStart + dayOffset * 86_400_000L
                                    if (unit == RentalUnit.HOURLY) {
                                        set(Calendar.HOUR_OF_DAY, startHour)
                                        set(Calendar.MINUTE, 0)
                                    }
                                }
                                onSubmitCounterOffer(
                                    booking.id,
                                    if (booking.isFreeSharing) 0 else (priceText.toIntOrNull() ?: booking.agreedRentalPrice),
                                    deliveryChargeText.toIntOrNull() ?: 0,
                                    unit,
                                    qty,
                                    cal.timeInMillis,
                                    deliveryMode,
                                    pickup.trim().ifBlank { booking.pickupLocation },
                                    returnLoc.trim().ifBlank { booking.returnLocation },
                                    note.trim()
                                ) {
                                    note = ""
                                    dayOffset = 0
                                }
                            }
                        )
                    }
                }
            }
        } else {
            item {
                SecondaryButton(
                    text = "Back to Booking Details",
                    onClick = { onNavigate(AppRoute.BookingDetail(booking.id)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    rejectTargetId?.let { oid ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTargetId = null },
            title = { Text("Decline offer") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRejectOffer(oid, reason.trim())
                    rejectTargetId = null
                }) { Text("Decline", color = colors.danger) }
            },
            dismissButton = {
                TextButton(onClick = { rejectTargetId = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun OfferCard(
    offer: RentalOfferEntity,
    offerStatus: OfferStatus,
    isFromMe: Boolean,
    isFree: Boolean,
    canRespond: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val colors = SSTheme.colors
    val tone = when (offerStatus) {
        OfferStatus.ACCEPTED -> StatusTone.SUCCESS
        OfferStatus.PENDING -> StatusTone.WARNING
        OfferStatus.REJECTED -> StatusTone.DANGER
        OfferStatus.COUNTERED, OfferStatus.SUPERSEDED -> StatusTone.NEUTRAL
    }
    val unit = RentalUnit.from(offer.proposedUnit)
    val delivery = DeliveryMode.from(offer.deliveryMode)

    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
        border = BorderStroke(
            width = if (offerStatus == OfferStatus.PENDING) 1.5.dp else 1.dp,
            color = if (offerStatus == OfferStatus.PENDING) colors.accent else colors.borderSubtle
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${offer.proposerName} (${offer.proposerSide.lowercase().replaceFirstChar { it.uppercase() }})" + if (isFromMe) " · You" else "",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary
                )
                InlineStatusText(label = offerStatus.label, tone = tone)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${offer.proposedQuantity} ${unit.shortLabel}${if (offer.proposedQuantity > 1) "s" else ""} · ${delivery.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                Text(
                    text = if (isFree) "Free" else formatInr(offer.proposedPrice),
                    style = PriceStyleMedium,
                    color = if (isFree) colors.accent else colors.inkPrimary
                )
            }

            Text(
                text = "${formatDateFull(offer.startMillis)} → ${formatDateFull(offer.endMillis)}" +
                    if (offer.proposedDeliveryCharge > 0) " · Delivery ${formatInr(offer.proposedDeliveryCharge)}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )

            if (offer.note.isNotBlank()) {
                Text(
                    text = "\"${offer.note}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkPrimary
                )
            }

            Text(
                text = formatRelativeTime(offer.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted
            )

            if (canRespond) {
                HorizontalDivider(color = colors.borderSubtle)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    PrimaryButton(
                        text = "Accept & Confirm",
                        onClick = onAccept,
                        useAccent = true,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = "Decline",
                        onClick = onDecline,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
