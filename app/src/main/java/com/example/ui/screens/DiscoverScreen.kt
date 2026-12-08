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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ItemCondition
import com.example.data.model.ListingEntity
import com.example.data.model.RentalUnit
import com.example.data.model.SharingType
import com.example.data.model.formatInr
import com.example.data.service.SmartAssistantService
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.ListingCard
import com.example.ui.components.NeighborhoodMapCanvas
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeading
import com.example.ui.components.SegmentedControl
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.ShareSpaceUiState
import kotlin.math.roundToInt

private enum class SortOption(val label: String) {
    RELEVANCE("Relevance"),
    PRICE_LOW("Price: Low"),
    PRICE_HIGH("Price: High"),
    NEWEST("Newest")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    state: ShareSpaceUiState,
    initialCategoryId: Long?,
    initialQuery: String,
    initialFreeOnly: Boolean,
    onNavigate: (AppRoute) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedCategoryId by remember(initialCategoryId) { mutableStateOf(initialCategoryId) }
    var sharingFilter by remember(initialFreeOnly) {
        mutableStateOf(if (initialFreeOnly) SharingType.FREE else null)
    }
    var unitFilter by remember { mutableStateOf<RentalUnit?>(null) }
    var conditionFilter by remember { mutableStateOf<ItemCondition?>(null) }
    var locationFilter by remember { mutableStateOf("") }
    var maxDailyPrice by remember { mutableFloatStateOf(2500f) }
    var priceCapActive by remember { mutableStateOf(false) }
    var availableOnly by remember { mutableStateOf(true) }
    var sortOption by remember { mutableStateOf(SortOption.RELEVANCE) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showMapPreview by remember { mutableStateOf(false) }
    var smartNote by remember { mutableStateOf<String?>(null) }

    val activeListings = state.activeListings

    // Live search suggestions
    val suggestions = remember(query, activeListings) {
        if (query.trim().length < 2) emptyList()
        else activeListings
            .filter {
                it.itemName.contains(query, ignoreCase = true) ||
                    it.brand.contains(query, ignoreCase = true) ||
                    it.approxLocation.contains(query, ignoreCase = true) ||
                    it.subcategory.contains(query, ignoreCase = true)
            }
            .take(4)
    }

    val filtered = remember(
        activeListings, query, selectedCategoryId, sharingFilter, unitFilter,
        conditionFilter, locationFilter, maxDailyPrice, priceCapActive, availableOnly, sortOption
    ) {
        val q = query.trim().lowercase()
        val loc = locationFilter.trim().lowercase()

        activeListings.filter { item ->
            val catName = state.categoriesById[item.categoryId]?.name?.lowercase() ?: ""
            val matchesQuery = q.isEmpty() ||
                item.itemName.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.brand.lowercase().contains(q) ||
                item.subcategory.lowercase().contains(q) ||
                item.approxLocation.lowercase().contains(q) ||
                item.city.lowercase().contains(q) ||
                catName.contains(q)
            val matchesCat = selectedCategoryId == null || item.categoryId == selectedCategoryId
            val matchesSharing = sharingFilter == null || item.sharingType == sharingFilter!!.name
            val matchesUnit = unitFilter == null || when (unitFilter!!) {
                RentalUnit.HOURLY -> item.supportsHourly
                RentalUnit.DAILY -> item.supportsDaily
                RentalUnit.WEEKLY -> item.supportsWeekly
                RentalUnit.MONTHLY -> item.supportsMonthly
            }
            val matchesCond = conditionFilter == null || item.condition == conditionFilter!!.name
            val matchesLoc = loc.isEmpty() || item.approxLocation.lowercase().contains(loc) || item.city.lowercase().contains(loc)
            val effectivePrice = when {
                item.sharingType == SharingType.FREE.name -> 0
                unitFilter != null -> item.priceFor(unitFilter!!)
                item.priceDaily > 0 -> item.priceDaily
                item.priceHourly > 0 -> item.priceHourly
                else -> item.priceWeekly
            }
            val matchesPrice = !priceCapActive || effectivePrice <= maxDailyPrice.roundToInt()
            val matchesAvail = !availableOnly || item.isAvailableNow

            matchesQuery && matchesCat && matchesSharing && matchesUnit && matchesCond && matchesLoc && matchesPrice && matchesAvail
        }.let { list ->
            when (sortOption) {
                SortOption.RELEVANCE -> list.sortedByDescending { (if (it.isFeatured) 200 else 0) + (if (it.isTrending) 100 else 0) + it.viewCount }
                SortOption.PRICE_LOW -> list.sortedBy { if (it.sharingType == SharingType.FREE.name) 0 else it.priceDaily.takeIf { p -> p > 0 } ?: it.priceHourly }
                SortOption.PRICE_HIGH -> list.sortedByDescending { if (it.sharingType == SharingType.FREE.name) 0 else it.priceDaily.takeIf { p -> p > 0 } ?: it.priceWeekly }
                SortOption.NEWEST -> list.sortedByDescending { it.createdAt }
            }
        }
    }

    val isDefaultBrowse = query.isBlank() && selectedCategoryId == null && sharingFilter == null && unitFilter == null && conditionFilter == null && locationFilter.isBlank() && !priceCapActive
    val trending = remember(activeListings) { activeListings.filter { it.isTrending }.take(5) }
    val recentlyViewed = remember(state.recentlyViewedIds, activeListings) {
        state.recentlyViewedIds.mapNotNull { id -> activeListings.firstOrNull { it.id == id } }.take(5)
    }

    fun resetFilters() {
        query = ""
        selectedCategoryId = null
        sharingFilter = null
        unitFilter = null
        conditionFilter = null
        locationFilter = ""
        priceCapActive = false
        availableOnly = true
        sortOption = SortOption.RELEVANCE
        smartNote = null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Search Bar + Smart Natural Language Parse
        item {
            Column(
                modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; smartNote = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            "Try \"free books\" or \"drill under 400 near kothrud\"",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.inkMuted) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (query.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        val parsed = SmartAssistantService.parseNaturalSearch(query, state.categories)
                                        query = parsed.keywords
                                        selectedCategoryId = parsed.suggestedCategoryId
                                        sharingFilter = parsed.sharingFilter
                                        unitFilter = parsed.unitFilter
                                        if (parsed.maxPrice != null) {
                                            maxDailyPrice = parsed.maxPrice.toFloat().coerceIn(100f, 10000f)
                                            priceCapActive = true
                                        }
                                        if (parsed.locationHint != null) locationFilter = parsed.locationHint
                                        smartNote = parsed.explanation
                                    }
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Smart parse filters", tint = colors.accent, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { query = ""; smartNote = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border
                    )
                )

                if (smartNote != null) {
                    Text(
                        text = smartNote!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.accent
                    )
                }

                // Inline live suggestions
                if (suggestions.isNotEmpty() && query.length in 2..28) {
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
                        border = BorderStroke(1.dp, colors.borderSubtle)
                    ) {
                        Column {
                            suggestions.forEachIndexed { idx, s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigate(AppRoute.ItemDetail(s.id)) }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(s.itemName, style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(s.primaryPriceLabel(), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                }
                                if (idx < suggestions.lastIndex) HorizontalDivider(color = colors.borderSubtle)
                            }
                        }
                    }
                }

                // Interactive filter button row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterActionButton(
                        label = "Filters",
                        active = conditionFilter != null || priceCapActive || locationFilter.isNotBlank() || unitFilter != null,
                        onClick = { showFilterSheet = true },
                        leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                    FilterActionButton(
                        label = if (showMapPreview) "Hide Map" else "Map",
                        active = showMapPreview,
                        onClick = { showMapPreview = !showMapPreview },
                        leadingIcon = { Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                    FilterActionButton(
                        label = "Free only",
                        active = sharingFilter == SharingType.FREE,
                        onClick = { sharingFilter = if (sharingFilter == SharingType.FREE) null else SharingType.FREE }
                    )
                    FilterActionButton(
                        label = "Paid",
                        active = sharingFilter == SharingType.PAID,
                        onClick = { sharingFilter = if (sharingFilter == SharingType.PAID) null else SharingType.PAID }
                    )
                    RentalUnit.entries.forEach { u ->
                        FilterActionButton(
                            label = u.label,
                            active = unitFilter == u,
                            onClick = { unitFilter = if (unitFilter == u) null else u }
                        )
                    }
                }

                // Category tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterActionButton(
                        label = "All Categories",
                        active = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null }
                    )
                    state.categories.filter { it.isActive }.forEach { cat ->
                        FilterActionButton(
                            label = cat.name,
                            active = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id }
                        )
                    }
                }
            }
        }

        // Optional Approximate Neighborhood Map Preview
        if (showMapPreview) {
            item {
                val lead = filtered.firstOrNull()
                if (lead != null) {
                    NeighborhoodMapCanvas(
                        approxLabel = "${filtered.size} resource(s) near ${lead.approxLocation}, ${lead.city}",
                        exactAddress = null,
                        itemLat = lead.latitude,
                        itemLng = lead.longitude,
                        revealExact = false,
                        height = 148.dp,
                        modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding)
                    )
                }
            }
        }

        // Recently Viewed (if signed in & viewed items exist)
        if (isDefaultBrowse && recentlyViewed.isNotEmpty()) {
            item {
                SectionHeading(
                    title = "Recently viewed",
                    modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ShareSpaceTokens.PagePadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(recentlyViewed, key = { "rv_${it.id}" }) { item ->
                        ListingCard(
                            listing = item,
                            owner = state.usersById[item.ownerId],
                            categoryName = state.categoriesById[item.categoryId]?.name ?: "",
                            isFavorite = item.id in state.favoriteIds,
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            onClick = { onNavigate(AppRoute.ItemDetail(item.id)) },
                            compact = true,
                            modifier = Modifier.width(196.dp)
                        )
                    }
                }
            }
        }

        // Trending rail when unfiltered
        if (isDefaultBrowse && trending.isNotEmpty()) {
            item {
                SectionHeading(
                    title = "Trending in ${state.setting("primary_city", "Pune")}",
                    modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = ShareSpaceTokens.PagePadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(trending, key = { "tr_${it.id}" }) { item ->
                        ListingCard(
                            listing = item,
                            owner = state.usersById[item.ownerId],
                            categoryName = state.categoriesById[item.categoryId]?.name ?: "",
                            isFavorite = item.id in state.favoriteIds,
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            onClick = { onNavigate(AppRoute.ItemDetail(item.id)) },
                            compact = true,
                            modifier = Modifier.width(196.dp)
                        )
                    }
                }
            }
        }

        // Results header + Reset / Sort indicator
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ShareSpaceTokens.PagePadding),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filtered.size} resource${if (filtered.size == 1) "" else "s"} · Sorted by ${sortOption.label}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.inkMuted
                )
                if (!isDefaultBrowse || sortOption != SortOption.RELEVANCE) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accent,
                        modifier = Modifier.clickable { resetFilters() }
                    )
                }
            }
        }

        // 2-Column Editorial Product Grid
        if (filtered.isEmpty()) {
            item {
                EmptyStateBlock(
                    title = "No matching resources",
                    subtitle = "Try widening your price ceiling, clearing a duration filter, or searching another neighborhood.",
                    actionLabel = "Reset filters",
                    onAction = { resetFilters() },
                    modifier = Modifier.padding(horizontal = ShareSpaceTokens.PagePadding)
                )
            }
        } else {
            val rows = filtered.chunked(2)
            items(rows, key = { pair -> pair.joinToString("_") { it.id.toString() } }) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ShareSpaceTokens.PagePadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        ListingCard(
                            listing = item,
                            owner = state.usersById[item.ownerId],
                            categoryName = state.categoriesById[item.categoryId]?.name ?: "Resource",
                            isFavorite = item.id in state.favoriteIds,
                            onToggleFavorite = { onToggleFavorite(item.id) },
                            onClick = { onNavigate(AppRoute.ItemDetail(item.id)) },
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Filter & sort", style = MaterialTheme.typography.headlineSmall, color = colors.inkPrimary)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Sort order", style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                    SegmentedControl(
                        options = SortOption.entries.map { it.label },
                        selectedIndex = SortOption.entries.indexOf(sortOption),
                        onSelect = { sortOption = SortOption.entries[it] }
                    )
                }

                OutlinedTextField(
                    value = locationFilter,
                    onValueChange = { locationFilter = it },
                    label = { Text("Neighborhood or City") },
                    placeholder = { Text("Koregaon Park, Kothrud, Baner, Viman Nagar...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Condition", style = MaterialTheme.typography.labelLarge, color = colors.inkPrimary)
                        if (conditionFilter != null) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall, color = colors.accent, modifier = Modifier.clickable { conditionFilter = null })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        ItemCondition.entries.forEach { cond ->
                            FilterActionButton(
                                label = cond.label,
                                active = conditionFilter == cond,
                                onClick = { conditionFilter = if (conditionFilter == cond) null else cond }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (priceCapActive) "Max rate: ${formatInr(maxDailyPrice.roundToInt())}" else "Max rate: Any",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = colors.inkPrimary
                        )
                        Switch(checked = priceCapActive, onCheckedChange = { priceCapActive = it })
                    }
                    if (priceCapActive) {
                        Slider(
                            value = maxDailyPrice,
                            onValueChange = { maxDailyPrice = it },
                            valueRange = 100f..10000f,
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Available now only", style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary)
                    Switch(checked = availableOnly, onCheckedChange = { availableOnly = it })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("Reset", { resetFilters(); showFilterSheet = false }, modifier = Modifier.weight(1f))
                    PrimaryButton("Apply", { showFilterSheet = false }, modifier = Modifier.weight(1f), useAccent = true)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FilterActionButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val colors = SSTheme.colors
    Surface(
        onClick = onClick,
        color = if (active) colors.inkPrimary else colors.surface,
        contentColor = if (active) colors.canvas else colors.inkSecondary,
        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
        border = BorderStroke(1.dp, if (active) colors.inkPrimary else colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) leadingIcon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}
