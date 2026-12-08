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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TicketPriority
import com.example.data.model.TicketStatus
import com.example.data.model.formatRelativeTime
import com.example.data.service.SmartAssistantService
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.InlineStatusText
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.SegmentedControl
import com.example.ui.components.StatusTone
import com.example.ui.theme.DataMonoFamily
import com.example.ui.theme.MetricStyleSmall
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ShareSpaceUiState

private val HelpTopics = listOf(
    "All",
    "Getting Started",
    "Listing Items",
    "Borrowing & Renting",
    "Pricing & Negotiation",
    "Pickup & Return",
    "Payments & Deposits",
    "Cancellations",
    "Disputes & Damages",
    "Safety & Trust",
    "Account & Technical"
)

fun ticketStatusTone(status: TicketStatus): StatusTone = when (status) {
    TicketStatus.RESOLVED, TicketStatus.CLOSED -> StatusTone.SUCCESS
    TicketStatus.IN_PROGRESS -> StatusTone.INFO
    TicketStatus.OPEN, TicketStatus.WAITING_FOR_USER -> StatusTone.WARNING
}

@Composable
fun HelpSupportScreen(
    initialTab: Int,
    initialTicketId: Long?,
    state: ShareSpaceUiState,
    onNavigate: (AppRoute) -> Unit,
    onCreateTicket: (String, String, String, Long?, TicketPriority, String, (Long) -> Unit) -> Unit,
    onReplyTicket: (Long, String, Boolean, String, () -> Unit) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    var tab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var search by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf("All") }
    var expandedFaqId by remember { mutableStateOf<Long?>(null) }
    var selectedTicketId by remember(initialTicketId) { mutableStateOf(initialTicketId) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val publishedFaqs = remember(state.faqs) { state.faqs.filter { it.isPublished } }
    val smartMatches = remember(search, publishedFaqs) {
        if (search.trim().length >= 3) SmartAssistantService.matchFaqs(search, publishedFaqs) else emptyList()
    }
    val filteredFaqs = remember(publishedFaqs, selectedTopic, search) {
        publishedFaqs.filter { faq ->
            val topicOk = selectedTopic == "All" || faq.category.equals(selectedTopic, ignoreCase = true)
            val q = search.trim().lowercase()
            val qOk = q.isEmpty() ||
                faq.question.lowercase().contains(q) ||
                faq.answer.lowercase().contains(q) ||
                faq.category.lowercase().contains(q)
            topicOk && qOk
        }
    }

    val uid = state.currentUserId
    val myTickets = remember(state.tickets, uid, state.isAdmin) {
        when {
            uid == null -> emptyList()
            state.isAdmin -> state.tickets
            else -> state.tickets.filter { it.userId == uid }
        }
    }

    val openTicket = selectedTicketId?.let { id -> myTickets.firstOrNull { it.id == id } }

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
            SectionHeading(
                title = "Help & Support",
                subtitle = "Guides across all 10 marketplace topics and personal ticket tracking.",
                useSerif = true
            )
        }

        item {
            SegmentedControl(
                options = listOf("FAQ & Guides", "Support Tickets"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        if (tab == 0) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Ask a question or search guides...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (smartMatches.isNotEmpty()) {
                item {
                    Surface(
                        color = colors.accentTint,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                Text("Quick matched answers", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                            }
                            smartMatches.forEach { m ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedFaqId = m.id },
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(m.question, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                                    Text(m.answer, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HelpTopics.forEach { topic ->
                        val active = selectedTopic == topic
                        Surface(
                            onClick = { selectedTopic = topic },
                            color = if (active) colors.inkPrimary else colors.surface,
                            border = BorderStroke(1.dp, if (active) colors.inkPrimary else colors.borderSubtle),
                            shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                        ) {
                            Text(
                                text = topic,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) colors.canvas else colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            if (filteredFaqs.isEmpty()) {
                item {
                    EmptyStateBlock(
                        title = "No matching guides",
                        subtitle = "Try another keyword or submit a support ticket directly.",
                        actionLabel = "Open a ticket",
                        onAction = {
                            tab = 1
                            if (uid != null) showCreateDialog = true
                        }
                    )
                }
            } else {
                items(filteredFaqs, key = { it.id }) { faq ->
                    val expanded = expandedFaqId == faq.id
                    Surface(
                        onClick = { expandedFaqId = if (expanded) null else faq.id },
                        color = colors.surface,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(faq.category, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                    Text(faq.question, style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                                }
                                Icon(
                                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.inkMuted
                                )
                            }
                            if (expanded) {
                                HorizontalDivider(color = colors.borderSubtle)
                                Text(faq.answer, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = colors.surfaceSubtle,
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Still need help?", style = MaterialTheme.typography.titleSmall, color = colors.inkPrimary)
                            Text("Create a tracked ticket and hear back from our support team.", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                        }
                        Spacer(Modifier.width(12.dp))
                        SecondaryButton(text = "Contact", onClick = {
                            tab = 1
                            if (uid != null) showCreateDialog = true
                        })
                    }
                }
            }
        } else {
            // Support Tickets Tab
            if (uid == null) {
                item {
                    EmptyStateBlock(
                        title = "Sign in to manage support tickets",
                        subtitle = "Track replies, attach booking references, and view ticket status.",
                        actionLabel = "Sign in",
                        onAction = { onNavigate(AppRoute.Auth("LOGIN")) }
                    )
                }
            } else if (openTicket != null) {
                // Ticket thread detail
                item {
                    val status = TicketStatus.from(openTicket.status)
                    val priority = TicketPriority.from(openTicket.priority)
                    val relatedBooking = openTicket.relatedBookingId?.let { bid -> state.bookings.firstOrNull { it.id == bid } }
                    var replyText by remember { mutableStateOf("") }
                    val msgs = state.supportMessages
                        .filter { it.ticketId == openTicket.id && (!it.isInternal || state.isAdmin) }
                        .sortedBy { it.createdAt }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = { selectedTicketId = null }) {
                            Text("← Back to all tickets")
                        }
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "${openTicket.ticketCode} · ${priority.label}",
                                        style = MetricStyleSmall.copy(fontFamily = DataMonoFamily),
                                        color = colors.inkMuted
                                    )
                                    InlineStatusText(label = status.label, tone = ticketStatusTone(status))
                                }
                                Text(openTicket.subject, style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
                                Text(
                                    openTicket.category + (relatedBooking?.let { " · Booking ${it.bookingCode}" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accent
                                )
                                Text(openTicket.description, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                if (openTicket.attachmentLabel.isNotBlank()) {
                                    Text("Attachment ref: ${openTicket.attachmentLabel}", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                }
                            }
                        }

                        msgs.forEach { m ->
                            Surface(
                                color = when {
                                    m.isInternal -> colors.warningBg
                                    m.isStaff -> colors.accentTint
                                    else -> colors.surface
                                },
                                shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                                border = BorderStroke(1.dp, colors.borderSubtle)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            m.senderName + when {
                                                m.isInternal -> " · Internal staff note"
                                                m.isStaff -> " · Support team"
                                                else -> ""
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.inkPrimary
                                        )
                                        Text(formatRelativeTime(m.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                    }
                                    Text(m.body, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                                }
                            }
                        }

                        if (status != TicketStatus.CLOSED) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it },
                                    placeholder = { Text("Write a reply...") },
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    enabled = replyText.trim().isNotEmpty(),
                                    onClick = {
                                        onReplyTicket(openTicket.id, replyText.trim(), false, "") {
                                            replyText = ""
                                        }
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply", tint = colors.accent)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    PrimaryButton(
                        text = "New Support Ticket",
                        useAccent = true,
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (myTickets.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            title = "No support tickets yet",
                            subtitle = "Need help with a booking, payment log, or account issue? Open a ticket above."
                        )
                    }
                } else {
                    items(myTickets, key = { it.id }) { ticket ->
                        val st = TicketStatus.from(ticket.status)
                        val pr = TicketPriority.from(ticket.priority)
                        Surface(
                            onClick = { selectedTicketId = ticket.id },
                            color = colors.surface,
                            shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        "${ticket.ticketCode} · ${pr.label}",
                                        style = MetricStyleSmall.copy(fontFamily = DataMonoFamily),
                                        color = colors.inkMuted
                                    )
                                    InlineStatusText(label = st.label, tone = ticketStatusTone(st))
                                }
                                Text(ticket.subject, style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${ticket.category} · Updated ${formatRelativeTime(ticket.updatedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && uid != null) {
        var subject by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Borrowing & Renting") }
        var description by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf(TicketPriority.MEDIUM) }
        var relatedBookingId by remember { mutableStateOf<Long?>(null) }
        var attachment by remember { mutableStateOf("") }
        val userBookings = state.bookings.filter { it.borrowerId == uid || it.ownerId == uid }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create support ticket") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Topic", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HelpTopics.drop(1).forEach { topic ->
                            val active = category == topic
                            Surface(
                                onClick = { category = topic },
                                color = if (active) colors.inkPrimary else colors.surfaceSubtle,
                                shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                            ) {
                                Text(
                                    topic,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) colors.canvas else colors.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Text("Priority", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TicketPriority.entries.forEach { p ->
                            val active = priority == p
                            Surface(
                                onClick = { priority = p },
                                color = if (active) colors.accent else colors.surfaceSubtle,
                                shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                            ) {
                                Text(
                                    p.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) colors.onAccent else colors.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    if (userBookings.isNotEmpty()) {
                        Text("Related booking (optional)", style = MaterialTheme.typography.labelLarge)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = { relatedBookingId = null },
                                color = if (relatedBookingId == null) colors.inkPrimary else colors.surfaceSubtle,
                                shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                            ) {
                                Text("None", style = MaterialTheme.typography.labelSmall, color = if (relatedBookingId == null) colors.canvas else colors.inkSecondary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                            }
                            userBookings.forEach { b ->
                                val active = relatedBookingId == b.id
                                Surface(
                                    onClick = { relatedBookingId = b.id },
                                    color = if (active) colors.inkPrimary else colors.surfaceSubtle,
                                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                                ) {
                                    Text(b.bookingCode, style = MaterialTheme.typography.labelSmall, color = if (active) colors.canvas else colors.inkSecondary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Describe the issue") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = attachment, onValueChange = { attachment = it }, label = { Text("Attachment / receipt label (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = subject.trim().length >= 3 && description.trim().length >= 10,
                    onClick = {
                        onCreateTicket(subject.trim(), category, description.trim(), relatedBookingId, priority, attachment.trim()) { tid ->
                            showCreateDialog = false
                            selectedTicketId = tid
                        }
                    }
                ) { Text("Submit ticket") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }
}
