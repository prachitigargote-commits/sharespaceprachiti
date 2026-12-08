package com.example.ui.screens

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryMode
import com.example.data.model.ItemCondition
import com.example.data.model.ListingStatus
import com.example.data.model.RentalUnit
import com.example.data.model.SharingType
import com.example.data.model.formatDateFull
import com.example.data.model.formatDateTime
import com.example.data.model.formatInr
import com.example.data.model.formatRelativeTime
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.InlineStatusText
import com.example.ui.components.ListingCard
import com.example.ui.components.ListingMedia
import com.example.ui.components.NeighborhoodMapCanvas
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SegmentedControl
import com.example.ui.components.StatusTone
import com.example.ui.theme.MetricStyleSmall
import com.example.ui.theme.PriceStyleLarge
import com.example.ui.theme.PriceStyleMedium
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.theme.StageBrass
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ShareSpaceUiState
import java.util.Calendar

@Composable
fun ItemDetailScreen(
    listingId: Long,
    state: ShareSpaceUiState,
    checkConflict: suspend (Long, Long, Long) -> Boolean,
    onNavigate: (AppRoute) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onSubmitRequest: (
        listingId: Long,
        unit: RentalUnit,
        qty: Int,
        startMillis: Long,
        proposedPrice: Int?,
        deliveryMode: DeliveryMode,
        pickup: String,
        ret: String,
        notes: String
    ) -> Unit,
    onReport: (targetType: String, targetId: Long, reason: String) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val listing = state.listingsById[listingId]

    if (listing == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .padding(contentPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateBlock(
                title = "Listing not found",
                subtitle = "This resource may have been removed or paused by its owner.",
                actionLabel = "Back to Discover",
                onAction = { onNavigate(AppRoute.Discover()) }
            )
        }
        return
    }

    val owner = state.usersById[listing.ownerId]
    val category = state.categoriesById[listing.categoryId]
    val isFree = listing.sharingType == SharingType.FREE.name
    val isOwnListing = state.currentUserId == listing.ownerId
    val supportedUnits = remember(listing) { listing.supportedUnits() }
    val galleryKeys = remember(listing) {
        (listOf(listing.imageKey) + listing.extraGalleryItems()).distinct()
    }

    var selectedPhotoIdx by remember { mutableIntStateOf(0) }
    var selectedUnit by remember(listing.id) { mutableStateOf(supportedUnits.first()) }
    var quantity by remember(listing.id) { mutableIntStateOf(1) }
    var startDayOffset by remember(listing.id) { mutableIntStateOf(1) } // tomorrow default
    var startHour by remember(listing.id) { mutableIntStateOf(10) }     // 10:00 AM for hourly rentals
    var deliveryMode by remember(listing.id) { mutableStateOf(DeliveryMode.SELF_PICKUP) }
    var customOfferText by remember(listing.id) { mutableStateOf("") }
    var customPickup by remember(listing.id) { mutableStateOf("") }
    var customReturn by remember(listing.id) { mutableStateOf("") }
    var specialNotes by remember(listing.id) { mutableStateOf("") }
    var showRequestDialog by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var reportReason by remember { mutableStateOf("") }
    var hasOverlapConflict by remember { mutableStateOf(false) }

    val startMillis = remember(startDayOffset, startHour, selectedUnit) {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, startDayOffset)
            set(Calendar.HOUR_OF_DAY, if (selectedUnit == RentalUnit.HOURLY) startHour else 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val endMillis = startMillis + selectedUnit.unitMillis * quantity

    LaunchedEffect(listing.id, startMillis, endMillis) {
        hasOverlapConflict = checkConflict(listing.id, startMillis, endMillis)
    }

    val unitRate = listing.priceFor(selectedUnit)
    val baseRental = if (isFree) 0 else unitRate * quantity
    val proposedRental = customOfferText.toIntOrNull()?.takeIf { !isFree && it >= 0 } ?: baseRental
    val deliveryFee = if (deliveryMode == DeliveryMode.OWNER_DELIVERY && listing.deliveryAvailable) listing.deliveryCharge else 0
    val totalPayable = proposedRental + deliveryFee

    val itemReviews = remember(state.reviews, listing.id) {
        state.reviews.filter { it.listingId == listing.id }
    }
    val related = remember(state.activeListings, listing.id) {
        state.activeListings.filter { it.id != listing.id && (it.categoryId == listing.categoryId || it.city == listing.city) }.take(4)
    }
    val isFavorite = listing.id in state.favoriteIds
    val isAvailable = listing.status == ListingStatus.ACTIVE.name && listing.isAvailableNow

    Box(modifier = Modifier.fillMaxSize().background(colors.canvas)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding(),
                bottom = 104.dp
            )
        ) {
            // ── Primary Photo Gallery ───────────────────────────────────────────────────────────
            item {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                    ) {
                        ListingMedia(
                            imageKey = galleryKeys.getOrElse(selectedPhotoIdx) { listing.imageKey },
                            contentDescription = listing.itemName,
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { onToggleFavorite(listing.id) },
                                shape = CircleShape,
                                color = Color(0xFF10151A).copy(alpha = 0.62f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isFavorite) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Favorite",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            if (!isOwnListing) {
                                Surface(
                                    onClick = { reportTarget = "LISTING" to listing.id },
                                    shape = CircleShape,
                                    color = Color(0xFF10151A).copy(alpha = 0.62f),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Flag, contentDescription = "Report listing", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (galleryKeys.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            galleryKeys.forEachIndexed { idx, key ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 72.dp, height = 54.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(
                                            width = if (idx == selectedPhotoIdx) 2.dp else 1.dp,
                                            color = if (idx == selectedPhotoIdx) colors.accent else colors.borderSubtle,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .clickable { selectedPhotoIdx = idx }
                                ) {
                                    ListingMedia(key, "Photo ${idx + 1}", Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                }
            }

            // ── Core Title, Metadata & Description ──────────────────────────────────────────────
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${category?.name ?: "Resource"} · ${listing.subcategory} · ${ItemCondition.from(listing.condition).label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                    Text(
                        text = listing.itemName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.inkPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isFree) "Free Community Share" else "${formatInr(unitRate)} / ${selectedUnit.shortLabel}",
                            style = PriceStyleLarge,
                            color = if (isFree) colors.accent else colors.inkPrimary
                        )
                        InlineStatusText(
                            label = if (isAvailable) "Available" else ListingStatus.from(listing.status).label,
                            tone = if (isAvailable) StatusTone.SUCCESS else StatusTone.WARNING
                        )
                    }
                    Text(
                        text = "Brand: ${listing.brand.ifBlank { "Unspecified" }} · ${listing.viewCount} views · Listed ${formatRelativeTime(listing.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                    HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    Text(listing.description, style = MaterialTheme.typography.bodyLarge, color = colors.inkSecondary)
                }
            }

            // ── Contiguous Duration, Schedule & Transparent Pricing Module ──────────────────────
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ShareSpaceTokens.PagePadding),
                    color = colors.surface,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Duration & price breakdown", style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)

                        // Supported duration selector
                        SegmentedControl(
                            options = supportedUnits.map { u ->
                                if (isFree) u.label else "${u.label} (${formatInr(listing.priceFor(u))})"
                            },
                            selectedIndex = supportedUnits.indexOf(selectedUnit).coerceAtLeast(0),
                            onSelect = {
                                selectedUnit = supportedUnits[it]
                                quantity = 1
                                customOfferText = ""
                            }
                        )

                        // Start Day & Quantity Stepper
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Start day", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { if (startDayOffset > 0) startDayOffset-- }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Earlier day", modifier = Modifier.size(16.dp))
                                    }
                                    Text(formatDateFull(startMillis).dropLast(5), style = MetricStyleSmall, color = colors.inkPrimary)
                                    IconButton(onClick = { if (startDayOffset < 60) startDayOffset++ }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Later day", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Duration (${selectedUnit.shortLabel})", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { if (quantity > 1) quantity-- }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(16.dp))
                                    }
                                    Text("$quantity ${selectedUnit.shortLabel}", style = MetricStyleSmall, color = colors.inkPrimary)
                                    IconButton(onClick = { if (quantity < 24) quantity++ }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        // Precise start time selector for Hourly rentals
                        if (selectedUnit == RentalUnit.HOURLY) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Start time (precise hourly slot)", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(7, 8, 9, 10, 12, 14, 16, 18, 20).forEach { hr ->
                                        val active = startHour == hr
                                        Surface(
                                            onClick = { startHour = hr },
                                            color = if (active) colors.inkPrimary else colors.surfaceSubtle,
                                            shape = RoundedCornerShape(5.dp)
                                        ) {
                                            Text(
                                                text = if (hr < 12) "$hr:00 AM" else if (hr == 12) "12:00 PM" else "${hr - 12}:00 PM",
                                                style = MetricStyleSmall,
                                                color = if (active) colors.canvas else colors.inkSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Window summary + live overlap check
                        Text(
                            text = "Window: ${formatDateTime(startMillis)} → ${formatDateTime(endMillis)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = colors.inkSecondary
                        )
                        if (hasOverlapConflict) {
                            InlineStatusText(
                                label = "Selected window overlaps a confirmed booking. Pick different dates.",
                                tone = StatusTone.DANGER
                            )
                        } else {
                            InlineStatusText(label = "Slot open for request", tone = StatusTone.SUCCESS)
                        }

                        // Delivery option
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Pickup & delivery preference", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                            val modes = buildList {
                                add(DeliveryMode.SELF_PICKUP)
                                if (listing.deliveryAvailable) add(DeliveryMode.OWNER_DELIVERY)
                                add(DeliveryMode.ALT_PICKUP)
                                add(DeliveryMode.ALT_RETURN)
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                modes.forEach { m ->
                                    val active = deliveryMode == m
                                    Surface(
                                        onClick = { deliveryMode = m },
                                        color = if (active) colors.accentTint else colors.surfaceSubtle,
                                        border = BorderStroke(1.dp, if (active) colors.accent else colors.borderSubtle),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (m == DeliveryMode.OWNER_DELIVERY) "${m.label} (+${formatInr(listing.deliveryCharge)})" else m.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) colors.accent else colors.inkSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle)

                        // Itemized INR Breakdown
                        PriceRow(
                            label = if (isFree) "Sharing fee" else "${formatInr(unitRate)} × $quantity ${selectedUnit.shortLabel}",
                            value = if (isFree) "₹0 (Free)" else formatInr(baseRental)
                        )
                        if (deliveryFee > 0) {
                            PriceRow("Owner delivery", formatInr(deliveryFee))
                        }
                        if (listing.securityDeposit > 0) {
                            PriceRow("Refundable deposit (arranged directly)", formatInr(listing.securityDeposit), muted = true)
                        }
                        HorizontalDivider(color = colors.borderSubtle)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total rental agreement", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                            Text(if (totalPayable == 0) "Free" else formatInr(totalPayable), style = PriceStyleMedium, color = colors.accent)
                        }
                        Text(
                            "No online payment is collected in-app at launch. Payment is arranged directly with the owner after both parties confirm terms.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                    }
                }
            }

            // ── Approximate Location Map ────────────────────────────────────────────────────────
            item {
                Spacer(Modifier.height(18.dp))
                Column(modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Approximate location", style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
                    NeighborhoodMapCanvas(
                        approxLabel = "${listing.approxLocation}, ${listing.city}",
                        exactAddress = if (isOwnListing) listing.exactPickupAddress else null,
                        itemLat = listing.latitude,
                        itemLng = listing.longitude,
                        revealExact = isOwnListing
                    )
                }
            }

            // ── Owner Trust Profile ─────────────────────────────────────────────────────────────
            if (owner != null) {
                item {
                    Spacer(Modifier.height(18.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ShareSpaceTokens.PagePadding),
                        color = colors.surface,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate(AppRoute.Profile(owner.id)) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(colors.inkPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(owner.avatarInitials, style = MaterialTheme.typography.titleMedium, color = colors.canvas)
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(owner.name, style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (owner.rating > 0) {
                                            Icon(Icons.Rounded.Star, contentDescription = null, tint = StageBrass, modifier = Modifier.size(13.dp))
                                            Text("${owner.rating} (${owner.reviewCount})", style = MetricStyleSmall, color = colors.inkSecondary)
                                            Text("·", color = colors.inkMuted)
                                        }
                                        Text("${owner.completedRentals} rentals", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                                    }
                                    Text(
                                        text = if (owner.emailVerified) "Email verified · ID verification pending future rollout" else "Unverified email · Inspect ID at handover",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (owner.emailVerified) colors.success else colors.inkMuted
                                    )
                                }
                            }
                            if (!isOwnListing) {
                                SecondaryButton(
                                    text = "Ask owner a question",
                                    onClick = {
                                        onNavigate(AppRoute.Chat(peerId = owner.id, listingId = listing.id))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // ── Usage Rules & Instructions ──────────────────────────────────────────────────────
            if (listing.usageRules.isNotBlank() || listing.additionalInstructions.isNotBlank()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    Column(
                        modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Usage rules & handover notes", style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
                        if (listing.usageRules.isNotBlank()) {
                            Text(listing.usageRules, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                        }
                        if (listing.additionalInstructions.isNotBlank()) {
                            Text(listing.additionalInstructions, style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                        }
                    }
                }
            }

            // ── Transaction-Linked Reviews ──────────────────────────────────────────────────────
            item {
                Spacer(Modifier.height(22.dp))
                Column(
                    modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Transaction-linked reviews (${itemReviews.size})", style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
                    if (itemReviews.isEmpty()) {
                        Text("No completed-booking reviews for this listing yet.", style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
                    } else {
                        itemReviews.forEach { rev ->
                            Surface(
                                color = colors.surface,
                                shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
                                border = BorderStroke(1.dp, colors.borderSubtle)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${rev.reviewerName} · ${rev.rating}/5", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                                        Text(
                                            "Report",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkMuted,
                                            modifier = Modifier.clickable { reportTarget = "REVIEW" to rev.id }
                                        )
                                    }
                                    Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                    Text(formatDateFull(rev.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                }
                            }
                        }
                    }
                }
            }

            // ── Similar / Recommended Resources ─────────────────────────────────────────────────
            if (related.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "Similar nearby resources",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary,
                        modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding)
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = ShareSpaceTokens.PagePadding),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(related, key = { it.id }) { item ->
                            ListingCard(
                                listing = item,
                                owner = state.usersById[item.ownerId],
                                categoryName = state.categoriesById[item.categoryId]?.name ?: "",
                                isFavorite = item.id in state.favoriteIds,
                                onToggleFavorite = { onToggleFavorite(item.id) },
                                onClick = { onNavigate(AppRoute.ItemDetail(item.id)) },
                                compact = true,
                                modifier = Modifier.width(188.dp)
                            )
                        }
                    }
                }
            }
        }

        // ── Sticky Bottom Thumb-Zone CTA Bar ────────────────────────────────────────────────────
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.borderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFree) "Free share" else formatInr(totalPayable),
                        style = PriceStyleMedium,
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "$quantity ${selectedUnit.shortLabel} · ${deliveryMode.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                if (isOwnListing) {
                    PrimaryButton(
                        text = "Edit Listing",
                        onClick = { onNavigate(AppRoute.ListingForm(listing.id)) }
                    )
                } else {
                    PrimaryButton(
                        text = if (isFree) "Request to Borrow" else "Request / Make Offer",
                        onClick = {
                            if (state.currentUserId == null) {
                                onNavigate(AppRoute.Auth("LOGIN"))
                            } else {
                                showRequestDialog = true
                            }
                        },
                        enabled = isAvailable && !hasOverlapConflict,
                        useAccent = true
                    )
                }
            }
        }
    }

    // ── Smart Rental Request / Offer Dialog ─────────────────────────────────────────────────────
    if (showRequestDialog) {
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            containerColor = colors.surface,
            title = { Text(if (isFree) "Confirm borrow request" else "Send rental request / smart offer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${listing.itemName}\n${formatDateTime(startMillis)} → ${formatDateTime(endMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary
                    )
                    if (!isFree) {
                        OutlinedTextField(
                            value = customOfferText,
                            onValueChange = { customOfferText = it.filter(Char::isDigit) },
                            label = { Text("Proposed rental price (INR)") },
                            placeholder = { Text("Listed total: ${formatInr(baseRental)}") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (deliveryMode != DeliveryMode.SELF_PICKUP) {
                        OutlinedTextField(
                            value = customPickup,
                            onValueChange = { customPickup = it },
                            label = { Text("Preferred pickup / delivery point") },
                            placeholder = { Text(listing.approxLocation) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = customReturn,
                            onValueChange = { customReturn = it },
                            label = { Text("Preferred return location") },
                            placeholder = { Text("Same as pickup") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = specialNotes,
                        onValueChange = { specialNotes = it },
                        label = { Text("Note or special requirements") },
                        placeholder = { Text("Briefly share how you'll use the item...") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Sending a request does not lock payment. Both parties must agree to final terms to confirm.",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRequestDialog = false
                        onSubmitRequest(
                            listing.id,
                            selectedUnit,
                            quantity,
                            startMillis,
                            if (isFree) 0 else customOfferText.toIntOrNull(),
                            deliveryMode,
                            customPickup.ifBlank { listing.approxLocation },
                            customReturn.ifBlank { customPickup.ifBlank { listing.approxLocation } },
                            specialNotes
                        )
                    }
                ) {
                    Text("Submit Request", color = colors.accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) { Text("Cancel") }
            }
        )
    }

    // ── Report Dialog ───────────────────────────────────────────────────────────────────────────
    if (reportTarget != null) {
        val (type, tid) = reportTarget!!
        AlertDialog(
            onDismissRequest = { reportTarget = null; reportReason = "" },
            containerColor = colors.surface,
            title = { Text("Report ${type.lowercase()}") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it },
                    label = { Text("Reason for report") },
                    placeholder = { Text("Misleading details, prohibited item, or inappropriate text...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onReport(type, tid, reportReason)
                        reportTarget = null
                        reportReason = ""
                    }
                ) {
                    Text("Submit Report", color = colors.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null; reportReason = "" }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PriceRow(label: String, value: String, muted: Boolean = false) {
    val colors = SSTheme.colors
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = if (muted) colors.inkMuted else colors.inkSecondary)
        Text(value, style = MetricStyleSmall, color = if (muted) colors.inkMuted else colors.inkPrimary)
    }
}
