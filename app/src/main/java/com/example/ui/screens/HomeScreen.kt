package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingStatus
import com.example.data.model.ListingStatus
import com.example.data.model.SharingType
import com.example.ui.components.Hero3DShowcase
import com.example.ui.components.ListingCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.SegmentedControl
import com.example.ui.components.ShareSpaceLogoMark
import com.example.ui.theme.AdminRailBg
import com.example.ui.theme.AdminRailInk
import com.example.ui.theme.AdminRailMuted
import com.example.ui.theme.MetricStyleLarge
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.viewmodel.AdminSection
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ShareSpaceUiState
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onToggleStatic3D: () -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val activeListings = state.activeListings
    val featured = remember(activeListings) {
        activeListings.filter { it.isFeatured }.ifEmpty { activeListings.take(6) }
    }
    val publishedFaqs = remember(state.faqs) { state.faqs.filter { it.isPublished }.take(5) }
    var benefitTab by remember { mutableIntStateOf(0) }
    var expandedFaqId by remember { mutableStateOf<Long?>(null) }

    // Real database metrics for Community Impact section (zero fabricated stats)
    val totalShared = activeListings.size
    val completedBookings = state.bookings.count { it.status == BookingStatus.COMPLETED.name }
    val activeMembers = state.users.count { !it.isSuspended }
    val uniqueBookedListings = state.bookings.map { it.listingId }.distinct().size
    val utilizationPct = if (totalShared > 0) ((uniqueBookedListings.toDouble() / totalShared) * 100.0).roundToInt() else 0
    // Clearly labeled estimate: assumes ~8.5 kg CO2e avoided manufacturing per completed short-term share
    val estimatedCo2Kg = (completedBookings * 8.5).roundToInt()

    val announcement = state.setting("announcement_banner")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        )
    ) {
        // Optional Admin Announcement Banner (only shown if set in Platform Settings)
        if (announcement.isNotBlank()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.accentTint)
                        .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 9.dp)
                ) {
                    Text(
                        text = announcement,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.accent
                    )
                }
            }
        }

        // ── 1. Hero Section + Interactive 3D Showcase ───────────────────────────────────────────
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "${state.setting("primary_city", "Pune")} · Access more. Own less.",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent
                )

                Text(
                    text = "Why buy what you can borrow?",
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.inkPrimary
                )

                Text(
                    text = "Discover useful things around you. Share what you own. Save money, reduce waste and make better use of resources.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.inkSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrimaryButton(
                        text = "Explore Resources",
                        onClick = { onNavigate(AppRoute.Discover()) },
                        modifier = Modifier.weight(1f),
                        useAccent = true
                    )
                    SecondaryButton(
                        text = "Share Your Resource",
                        onClick = { onNavigate(AppRoute.ListingForm()) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Hero3DShowcase(
                    listings = activeListings,
                    reducedMotion = state.reducedMotion,
                    staticFallback = state.static3DFallback,
                    onToggleStatic = onToggleStatic3D,
                    onInspectObject = { listingId, slug ->
                        if (listingId != null) {
                            onNavigate(AppRoute.ItemDetail(listingId))
                        } else {
                            val catId = state.categories.firstOrNull { it.slug == slug }?.id
                            onNavigate(AppRoute.Discover(initialCategoryId = catId))
                        }
                    }
                )
            }
        }

        // Quick horizontal sub-navigation strip (mirrors desktop links cleanly on mobile)
        item {
            HorizontalDivider(color = colors.borderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "Categories" to AppRoute.Categories,
                    "How It Works" to AppRoute.HowItWorks,
                    "Safety" to AppRoute.Safety,
                    "Help Center" to AppRoute.HelpCenter()
                ).forEach { (label, route) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.inkSecondary,
                        maxLines = 1,
                        modifier = Modifier
                            .clickable { onNavigate(route) }
                            .padding(vertical = 4.dp)
                    )
                }
            }
            HorizontalDivider(color = colors.borderSubtle)
        }

        // ── 2. Featured Resources ───────────────────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(28.dp))
            SectionHeading(
                title = "Featured resources",
                subtitle = "Verified-condition items available nearby in INR.",
                actionText = "View all",
                onAction = { onNavigate(AppRoute.Discover()) },
                useSerif = true,
                modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding)
            )
            Spacer(Modifier.height(14.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = ShareSpaceTokens.PagePadding),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(featured, key = { it.id }) { item ->
                    ListingCard(
                        listing = item,
                        owner = state.usersById[item.ownerId],
                        categoryName = state.categoriesById[item.categoryId]?.name ?: "Resource",
                        isFavorite = item.id in state.favoriteIds,
                        onToggleFavorite = { onToggleFavorite(item.id) },
                        onClick = { onNavigate(AppRoute.ItemDetail(item.id)) },
                        modifier = Modifier.width(236.dp)
                    )
                }
            }
        }

        // ── 3. Popular Categories ───────────────────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(34.dp))
            SectionHeading(
                title = "Popular categories",
                subtitle = "Twelve hyperlocal categories from lenses to power tools.",
                actionText = "All 12",
                onAction = { onNavigate(AppRoute.Categories) },
                modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding)
            )
            Spacer(Modifier.height(14.dp))
            val popularCats = state.categories.filter { it.isActive }.take(6)
            Column(
                modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Column {
                        popularCats.forEachIndexed { idx, cat ->
                            val count = activeListings.count { it.categoryId == cat.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate(AppRoute.Discover(initialCategoryId = cat.id)) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(cat.name, style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                                    Text(
                                        cat.subcategories().take(3).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "$count live",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.inkMuted
                                    )
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (idx < popularCats.lastIndex) HorizontalDivider(color = colors.borderSubtle)
                        }
                    }
                }
            }
        }

        // ── 4. How SHARESPACE Works ─────────────────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(34.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceSubtle)
                    .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                SectionHeading(
                    title = "How SHARESPACE works",
                    actionText = "Full guide",
                    onAction = { onNavigate(AppRoute.HowItWorks) },
                    useSerif = true
                )
                val steps = listOf(
                    Triple("01", "Discover nearby resources", "Filter by hourly, daily, weekly, or monthly INR rates — or browse free community shares in your neighborhood."),
                    Triple("02", "Agree structured terms", "Send a rental request or negotiate price, dates, pickup, and delivery through versioned smart offers. Chat never auto-confirms."),
                    Triple("03", "Inspect, borrow & return", "Unlock exact handover addresses after confirmation, complete the dual pickup/return condition checklist, and leave a verified review.")
                )
                steps.forEachIndexed { idx, (num, heading, body) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                        Text(
                            text = num,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = colors.accent
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(heading, style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
                            Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                        }
                    }
                    if (idx < steps.lastIndex) HorizontalDivider(color = colors.border)
                }
            }
        }

        // ── 5. Benefits for Borrowers & Owners ──────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(32.dp))
            Column(
                modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeading(
                    title = "Built for both sides",
                    subtitle = "Every member can borrow and lend from a single profile."
                )
                SegmentedControl(
                    options = listOf("For Borrowers", "For Owners"),
                    selectedIndex = benefitTab,
                    onSelect = { benefitTab = it }
                )
                val points = if (benefitTab == 0) {
                    listOf(
                        "Pay for hours, not ownership" to "Borrow a ₹7,000 drill for ₹120/hr or a full-frame camera only for your weekend shoot.",
                        "Flexible negotiation" to "Propose student rates, custom durations, or delivery points with full offer history.",
                        "Transparent pricing" to "See rental rate, deposit, and delivery fee upfront before sending any request."
                    )
                } else {
                    listOf(
                        "Turn idle gear into value" to "List rarely used electronics, instruments, or tools for INR rental income or free community goodwill.",
                        "Full control & approval" to "Every booking requires your explicit approval. Exact street address stays private until confirmed.",
                        "Condition accountability" to "Log pickup and return checklists with dual timestamps before and after every handover."
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    points.forEach { (title, desc) ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                        }
                        HorizontalDivider(color = colors.borderSubtle)
                    }
                }
            }
        }

        // ── 6. Free Sharing vs Paid Rentals ─────────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(30.dp))
            Column(
                modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeading(title = "Free sharing vs paid rentals")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = colors.accentTint,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Free Sharing", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                            Text("Books, study kits, spare sports gear shared at ₹0. Payment status marked Not Required.", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                            Text(
                                text = "Browse free",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accent,
                                modifier = Modifier
                                    .clickable { onNavigate(AppRoute.Discover(freeOnly = true)) }
                                    .padding(top = 4.dp)
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = colors.surface,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Paid Rentals", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
                            Text("Flexible hourly, daily, weekly & monthly INR rates settled directly between members.", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                            Text(
                                text = "Browse paid",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.inkPrimary,
                                modifier = Modifier
                                    .clickable { onNavigate(AppRoute.Discover()) }
                                    .padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // ── 7. Safety & Trust ───────────────────────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(30.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ShareSpaceTokens.PagePadding),
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        Text("Safety, privacy & direct payments", style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
                    }
                    Text(
                        "Approximate neighborhood zones protect your address while browsing. Direct payments are transparently marked as self-reported — SHARESPACE never collects card details at launch. Every dispute is reviewed fairly with handover evidence.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                    Text(
                        text = "Read Safety Guidelines →",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent,
                        modifier = Modifier.clickable { onNavigate(AppRoute.Safety) }
                    )
                }
            }
        }

        // ── 8. Real Database Community Impact ───────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(32.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AdminRailBg)
                    .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Live community impact",
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 24.sp),
                    color = AdminRailInk
                )
                Text(
                    "Calculated directly from active records in the platform database.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminRailMuted
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ImpactMetricCell(totalShared.toString(), "Active resources", Modifier.weight(1f))
                    ImpactMetricCell(completedBookings.toString(), "Completed borrows", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ImpactMetricCell(activeMembers.toString(), "Active members", Modifier.weight(1f))
                    ImpactMetricCell("$utilizationPct%", "Catalog utilization", Modifier.weight(1f))
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Text(
                    "Estimated footprint avoided: ~$estimatedCo2Kg kg CO₂e (estimate based on 8.5 kg average embodied carbon deferred per completed share).",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminRailMuted
                )
            }
        }

        // ── 9. Frequently Asked Questions ───────────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(32.dp))
            SectionHeading(
                title = "Frequently asked questions",
                actionText = "Help Center",
                onAction = { onNavigate(AppRoute.HelpCenter()) },
                modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding)
            )
            Spacer(Modifier.height(12.dp))
            Column(modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding)) {
                publishedFaqs.forEach { faq ->
                    val open = expandedFaqId == faq.id
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedFaqId = if (open) null else faq.id }
                            .padding(vertical = 13.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = faq.question,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (open) "Collapse" else "Expand",
                                tint = colors.inkMuted
                            )
                        }
                        AnimatedVisibility(visible = open) {
                            Text(
                                text = faq.answer,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = colors.borderSubtle)
                }
            }
        }

        // ── 10. Editorial Footer ────────────────────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(32.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceSubtle)
                    .padding(horizontal = ShareSpaceTokens.PagePadding, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShareSpaceLogoMark(size = 28.dp)
                    Text(
                        "SHARESPACE",
                        style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold),
                        color = colors.inkPrimary
                    )
                }
                Text(
                    "Access more. Own less. Hyperlocal resource-sharing platform.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text("About", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary, modifier = Modifier.clickable { onNavigate(AppRoute.About) })
                    Text("How It Works", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary, modifier = Modifier.clickable { onNavigate(AppRoute.HowItWorks) })
                    Text("Safety", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary, modifier = Modifier.clickable { onNavigate(AppRoute.Safety) })
                    Text("Support", style = MaterialTheme.typography.labelMedium, color = colors.inkSecondary, modifier = Modifier.clickable { onNavigate(AppRoute.HelpCenter(initialTab = 1)) })
                }
                if (!state.superAdminClaimed) {
                    Row(
                        modifier = Modifier
                            .clickable { onNavigate(AppRoute.Auth("CLAIM_ADMIN")) }
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                        Text(
                            "Owner first-run setup: Initialize Super Admin",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                    }
                } else if (state.isAdmin) {
                    Row(
                        modifier = Modifier
                            .clickable { onNavigate(AppRoute.Admin(AdminSection.OVERVIEW)) }
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                        Text(
                            "Open Super Admin Control Center",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                    }
                }
                Text(
                    "© 2026 SHARESPACE · Initial currency INR (₹) · Local offline-first edition",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
            }
        }
    }
}

@Composable
private fun ImpactMetricCell(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(value, style = MetricStyleLarge, color = Color(0xFF6CD1BE))
        Text(label, style = MaterialTheme.typography.bodySmall, color = AdminRailMuted)
    }
}
