package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BookingStatus
import com.example.data.model.SharingType
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.ShareSpaceLogoMark
import com.example.ui.theme.MetricStyleLarge
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ShareSpaceUiState

@Composable
fun CategoriesScreen(
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val activeListings = state.activeListings
    val categories = state.categories.filter { it.isActive }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeading(
                title = "All categories",
                subtitle = "Explore ${categories.size} curated categories with ${activeListings.size} live local listings.",
                useSerif = true
            )
            Spacer(Modifier.height(4.dp))
        }

        items(categories, key = { it.id }) { cat ->
            val catItems = activeListings.filter { it.categoryId == cat.id }
            val freeCount = catItems.count { it.sharingType == SharingType.FREE.name }
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(AppRoute.Discover(initialCategoryId = cat.id)) }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(cat.name, style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
                            Text(
                                text = buildString {
                                    append("${catItems.size} active")
                                    if (freeCount > 0) append(" · $freeCount free")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (freeCount > 0) colors.accent else colors.inkMuted
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                    }
                    Text(cat.description, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cat.subcategories().forEach { sub ->
                            Surface(
                                onClick = { onNavigate(AppRoute.Discover(initialCategoryId = cat.id, initialQuery = sub)) },
                                color = colors.surfaceSubtle,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HowItWorksScreen(
    onNavigate: (AppRoute) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val steps = listOf(
        Triple("01. Discover or List", "Find tools, cameras, books, laptops, instruments, and outdoor gear within your neighborhood — or list idle belongings in minutes with hourly, daily, weekly, or monthly INR rates.", "Browse for free or paid rentals"),
        Triple("02. Propose Structured Terms", "Send a booking request at listed pricing, or open a Smart Offer counterproposal adjusting rate, start/end times, delivery mode, pickup point, or return location.", "Chat messages never auto-confirm bookings"),
        Triple("03. Confirm & Prevent Overlaps", "Once both owner and borrower explicitly accept the same offer version, the booking becomes Confirmed. Confirmed date/hour windows automatically block conflicting requests.", "Exact street address unlocks privately"),
        Triple("04. Arrange Payment Directly", "At launch, SHARESPACE collects zero online card payments. Members settle agreed INR fees & refundable deposits directly via UPI or cash, and log self-reported confirmation inside the app.", "Transparent self-reported tracking"),
        Triple("05. Handover & Return Checklists", "Verify working function, exterior condition, accessories, and photo notes together at both pickup and return. Both sides tap Confirm with recorded timestamps.", "Protects both owners and borrowers"),
        Triple("06. Complete & Review", "When returned and completed, both owner and borrower leave transaction-linked star ratings and written reviews to strengthen neighborhood trust.", "Real reviews tied to real bookings")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 20.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeading(
                title = "How SHARESPACE works",
                subtitle = "A clear, documented lifecycle from discovery to safe return.",
                useSerif = true
            )
        }
        items(steps) { (title, body, footnote) ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                Text(footnote, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = colors.borderSubtle)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                PrimaryButton("Explore Resources", { onNavigate(AppRoute.Discover()) }, Modifier.weight(1f), useAccent = true)
                SecondaryButton("List an Item", { onNavigate(AppRoute.ListingForm()) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun AboutScreen(
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 20.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            ShareSpaceLogoMark(size = 64.dp, cornerRadius = 14.dp)
            Spacer(Modifier.height(14.dp))
            Text("About SHARESPACE", style = MaterialTheme.typography.labelMedium, color = colors.accent)
            Spacer(Modifier.height(6.dp))
            Text("Access more. Own less.", style = MaterialTheme.typography.displayLarge, color = colors.inkPrimary)
            Spacer(Modifier.height(10.dp))
            Text(
                "People own countless high-quality items they use twice a year — a full-frame camera, a cordless drill, a camping tent, reference hardcovers — while neighbors down the street buy duplicates for a single weekend.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.inkSecondary
            )
        }
        item {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(state.activeListings.size.toString(), style = MetricStyleLarge, color = colors.inkPrimary)
                        Text("Live listings", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                    }
                    Column {
                        Text(state.bookings.count { it.status == BookingStatus.COMPLETED.name }.toString(), style = MetricStyleLarge, color = colors.accent)
                        Text("Completed shares", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                    }
                    Column {
                        Text(state.categories.count { it.isActive }.toString(), style = MetricStyleLarge, color = colors.inkPrimary)
                        Text("Categories", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Designed for single-city depth, architected for scale", style = MaterialTheme.typography.headlineSmall, color = colors.inkPrimary)
                Text(
                    "Launching first in ${state.setting("primary_city", "Pune")} with INR (₹) pricing, SHARESPACE supports multi-city catalogs, both free community sharing and paid flexible rentals, structured offer negotiations, handover condition evidence, and full Super Admin governance.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkSecondary
                )
                HorizontalDivider(color = colors.borderSubtle)
                Text("Core principles", style = MaterialTheme.typography.headlineSmall, color = colors.inkPrimary)
                listOf(
                    "Dual-role equality — every member can both lend and borrow.",
                    "Honest payments — direct settlements are clearly marked self-reported; no fake online verification.",
                    "Explicit consent — neither chat messages nor AI helpers can commit a booking without approval.",
                    "Fair dispute review — decisions are made from handover evidence, never automated accusations."
                ).forEach { line ->
                    Text("· $line", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                }
            }
        }
        item {
            PrimaryButton("Help & Support Center", { onNavigate(AppRoute.HelpCenter()) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun SafetyScreen(
    onNavigate: (AppRoute) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val pillars = listOf(
        "Approximate Location Privacy" to "Public browse cards and maps reveal only a ~600m neighborhood zone. Your exact street address and apartment number unlock strictly for authorized participants after booking confirmation.",
        "Dual-Party Handover Checklists" to "At pickup and return, inspect power/function, exterior condition, included accessories, and ID together. Record notes and photo references, and have both owner and borrower tap Confirm.",
        "Direct Payment Transparency" to "SHARESPACE does not collect card information or process online Razorpay payments at launch. Agreed INR fees and security deposits are exchanged directly and logged with explicit self-reported badges.",
        "Transaction-Linked Reviews" to "Ratings and reviews can only be submitted after a booking reaches Completed status, preventing fabricated anonymous feedback. Unverified accounts are always displayed honestly as unverified.",
        "Evidence-Based Dispute Resolution" to "Report damaged items, missing parts, late returns, or misleading listings directly from Booking Details. Administrators inspect the locked agreement, condition logs, and chat history before deciding — zero automatic punishment on unverified allegations."
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 20.dp,
            bottom = contentPadding.calculateBottomPadding() + 32.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeading(
                title = "Safety & trust",
                subtitle = "Practical safeguards built into every handover and agreement.",
                useSerif = true
            )
        }
        items(pillars) { (title, body) ->
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                }
            }
        }
        item {
            SecondaryButton("Open a Support Ticket", { onNavigate(AppRoute.HelpCenter(initialTab = 1)) }, Modifier.fillMaxWidth())
        }
    }
}
