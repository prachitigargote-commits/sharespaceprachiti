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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryEntity
import com.example.data.model.ItemCondition
import com.example.data.model.ListingEntity
import com.example.data.model.SharingType
import com.example.data.service.SmartAssistantService
import com.example.ui.components.ListingMedia
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SegmentedControl
import com.example.ui.components.StudioMediaPresets
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.viewmodel.ShareSpaceUiState
import kotlinx.coroutines.launch

@Stable
private class ListingFormState(
    existing: ListingEntity?,
    defaultCat: CategoryEntity?,
    defaultCity: String,
    defaultArea: String
) {
    var itemName by mutableStateOf(existing?.itemName ?: "")
    var description by mutableStateOf(existing?.description ?: "")
    var categoryId by mutableLongStateOf(existing?.categoryId ?: (defaultCat?.id ?: 1L))
    var subcategory by mutableStateOf(existing?.subcategory ?: (defaultCat?.subcategories()?.firstOrNull() ?: "General"))
    var brand by mutableStateOf(existing?.brand ?: "")
    var condition by mutableStateOf(ItemCondition.from(existing?.condition ?: ItemCondition.EXCELLENT.name))
    var city by mutableStateOf(existing?.city ?: defaultCity)
    var approxLocation by mutableStateOf(existing?.approxLocation ?: defaultArea)
    var pickupAddress by mutableStateOf(existing?.exactPickupAddress ?: "")
    var returnAddress by mutableStateOf(existing?.exactReturnAddress ?: "")
    var sharingType by mutableStateOf(SharingType.from(existing?.sharingType ?: SharingType.PAID.name))

    var supportsHourly by mutableStateOf(existing?.supportsHourly ?: false)
    var supportsDaily by mutableStateOf(existing?.supportsDaily ?: true)
    var supportsWeekly by mutableStateOf(existing?.supportsWeekly ?: true)
    var supportsMonthly by mutableStateOf(existing?.supportsMonthly ?: false)

    var priceHourly by mutableStateOf(existing?.priceHourly?.takeIf { it > 0 }?.toString() ?: "")
    var priceDaily by mutableStateOf(existing?.priceDaily?.takeIf { it > 0 }?.toString() ?: "")
    var priceWeekly by mutableStateOf(existing?.priceWeekly?.takeIf { it > 0 }?.toString() ?: "")
    var priceMonthly by mutableStateOf(existing?.priceMonthly?.takeIf { it > 0 }?.toString() ?: "")
    var deposit by mutableStateOf(existing?.securityDeposit?.takeIf { it > 0 }?.toString() ?: "")

    var deliveryAvailable by mutableStateOf(existing?.deliveryAvailable ?: false)
    var deliveryCharge by mutableStateOf(existing?.deliveryCharge?.takeIf { it > 0 }?.toString() ?: "")
    var usageRules by mutableStateOf(existing?.usageRules ?: "")
    var instructions by mutableStateOf(existing?.additionalInstructions ?: "")
    var isAvailableNow by mutableStateOf(existing?.isAvailableNow ?: true)

    var primaryImageKey by mutableStateOf(existing?.imageKey ?: "photo_dslr")
    var extraImages by mutableStateOf(existing?.extraGalleryItems() ?: emptyList())
    var helperHint by mutableStateOf<String?>(null)

    fun toEntity(existing: ListingEntity?, fallbackOwnerId: Long): ListingEntity = ListingEntity(
        id = existing?.id ?: 0L,
        ownerId = existing?.ownerId ?: fallbackOwnerId,
        categoryId = categoryId,
        subcategory = subcategory,
        itemName = itemName,
        description = description,
        brand = brand,
        condition = condition.name,
        city = city.ifBlank { "Pune" },
        approxLocation = approxLocation,
        exactPickupAddress = pickupAddress.ifBlank { "$approxLocation, $city" },
        exactReturnAddress = returnAddress.ifBlank { pickupAddress.ifBlank { "$approxLocation, $city" } },
        latitude = existing?.latitude ?: 18.5204,
        longitude = existing?.longitude ?: 73.8567,
        sharingType = sharingType.name,
        supportsHourly = supportsHourly,
        supportsDaily = supportsDaily,
        supportsWeekly = supportsWeekly,
        supportsMonthly = supportsMonthly,
        priceHourly = priceHourly.toIntOrNull() ?: 0,
        priceDaily = priceDaily.toIntOrNull() ?: 0,
        priceWeekly = priceWeekly.toIntOrNull() ?: 0,
        priceMonthly = priceMonthly.toIntOrNull() ?: 0,
        securityDeposit = deposit.toIntOrNull() ?: 0,
        deliveryAvailable = deliveryAvailable,
        deliveryCharge = deliveryCharge.toIntOrNull() ?: 0,
        usageRules = usageRules,
        additionalInstructions = instructions,
        imageKey = primaryImageKey,
        extraImageUrisPipe = extraImages.joinToString("|"),
        isAvailableNow = isAvailableNow
    )
}

@Composable
fun ListingFormScreen(
    editingListingId: Long?,
    state: ShareSpaceUiState,
    onFetchCategoryListings: suspend (Long) -> List<ListingEntity>,
    onSave: (ListingEntity) -> Unit,
    onCancel: () -> Unit,
    contentPadding: PaddingValues
) {
    val colors = SSTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val existing = editingListingId?.let { state.listingsById[it] }
    val activeCategories = state.categories.filter { it.isActive }
    val defaultCat = activeCategories.firstOrNull()

    val form = remember(existing?.id) {
        ListingFormState(
            existing = existing,
            defaultCat = defaultCat,
            defaultCity = state.currentUser?.city ?: "Pune",
            defaultArea = state.currentUser?.approxLocation ?: "Koregaon Park"
        )
    }
    val currentCat = activeCategories.firstOrNull { it.id == form.categoryId } ?: defaultCat

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val saved = uris.map { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) { /* temporary URI valid for current session */ }
                uri.toString()
            }
            form.primaryImageKey = saved.first()
            form.extraImages = (form.extraImages + saved.drop(1)).distinct().take(4)
            form.helperHint = "Added ${saved.size} photo(s) from your device gallery."
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 36.dp,
            start = ShareSpaceTokens.PagePadding,
            end = ShareSpaceTokens.PagePadding
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (existing == null) "List a resource" else "Edit listing",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.inkPrimary
                )
                Text(
                    "Share unused items for free or set flexible INR rental rates.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
            }
        }

        item {
            SmartListingHelperBar(
                form = form,
                currentCat = currentCat,
                activeCategories = activeCategories,
                onRecommendPricing = {
                    scope.launch {
                        val peers = onFetchCategoryListings(form.categoryId)
                        val rec = SmartAssistantService.recommendPricing(currentCat?.slug ?: "other", form.condition, peers)
                        form.priceHourly = rec.hourly.toString()
                        form.priceDaily = rec.daily.toString()
                        form.priceWeekly = rec.weekly.toString()
                        form.priceMonthly = rec.monthly.toString()
                        form.deposit = rec.deposit.toString()
                        form.helperHint = rec.rationale
                    }
                }
            )
        }

        item {
            PhotosSection(
                form = form,
                onLaunchPicker = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            )
        }

        item {
            CoreItemDetailsSection(
                form = form,
                activeCategories = activeCategories,
                currentCat = currentCat
            )
        }

        item {
            PricingAndDurationSection(form = form)
        }

        item {
            PickupDeliverySection(form = form)
        }

        item {
            RulesAvailabilitySection(form = form)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Cancel", onCancel, Modifier.weight(0.8f))
                PrimaryButton(
                    text = if (existing == null) "Publish Listing" else "Save Changes",
                    onClick = { onSave(form.toEntity(existing, state.currentUserId ?: 0L)) },
                    modifier = Modifier.weight(1.2f),
                    useAccent = true
                )
            }
        }
    }
}

@Composable
private fun SmartListingHelperBar(
    form: ListingFormState,
    currentCat: CategoryEntity?,
    activeCategories: List<CategoryEntity>,
    onRecommendPricing: () -> Unit
) {
    val colors = SSTheme.colors
    Surface(
        color = colors.accentTint,
        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                Text("Smart listing helper (local catalog data)", style = MaterialTheme.typography.titleSmall, color = colors.accent)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                HelperChip("Suggest category") {
                    val suggested = SmartAssistantService.suggestCategory("${form.itemName} ${form.description} ${form.brand}", activeCategories)
                    if (suggested != null) {
                        form.categoryId = suggested.id
                        form.subcategory = suggested.subcategories().firstOrNull() ?: "General"
                        form.helperHint = "Suggested category: ${suggested.name}"
                    } else {
                        form.helperHint = "Type an item name first (e.g. DSLR, Drill, Guitar, Tent) to auto-match a category."
                    }
                }
                HelperChip("Draft description") {
                    val (d, r) = SmartAssistantService.draftDescription(form.itemName, form.brand, form.condition, currentCat?.name ?: "Resources", form.sharingType)
                    form.description = d
                    if (form.usageRules.isBlank()) form.usageRules = r
                    form.helperHint = "Drafted description and standard handover rules. Feel free to edit before publishing."
                }
                if (form.sharingType == SharingType.PAID) {
                    HelperChip("Recommend INR rates", onClick = onRecommendPricing)
                }
            }
            form.helperHint?.let { hint ->
                Text(hint, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
            }
        }
    }
}

@Composable
private fun PhotosSection(form: ListingFormState, onLaunchPicker: () -> Unit) {
    val colors = SSTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Photographs", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(width = 112.dp, height = 84.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, colors.border, RoundedCornerShape(8.dp))
            ) {
                ListingMedia(form.primaryImageKey, "Primary listing photo", Modifier.fillMaxSize())
            }
            Surface(
                onClick = onLaunchPicker,
                color = colors.surface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.weight(1f).height(84.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(10.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = colors.accent)
                    Spacer(Modifier.height(4.dp))
                    Text("Upload photos from device", style = MaterialTheme.typography.labelMedium, color = colors.inkPrimary)
                    Text("Up to 5 genuine photos", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                }
            }
        }
        if (form.extraImages.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                form.extraImages.forEach { uri ->
                    Box(modifier = Modifier.size(64.dp, 48.dp).clip(RoundedCornerShape(6.dp))) {
                        ListingMedia(uri, "Extra photo", Modifier.fillMaxSize())
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .clickable { form.extraImages = form.extraImages - uri },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
        Text("Or choose a reference studio visual:", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            StudioMediaPresets.forEach { (key, label) ->
                val active = form.primaryImageKey == key
                Surface(
                    onClick = { form.primaryImageKey = key },
                    color = if (active) colors.inkPrimary else colors.surface,
                    border = BorderStroke(1.dp, if (active) colors.inkPrimary else colors.borderSubtle),
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) colors.canvas else colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CoreItemDetailsSection(
    form: ListingFormState,
    activeCategories: List<CategoryEntity>,
    currentCat: CategoryEntity?
) {
    val colors = SSTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Item details", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
        OutlinedTextField(
            value = form.itemName,
            onValueChange = { form.itemName = it },
            label = { Text("Item name *") },
            placeholder = { Text("e.g. Sony A7 III Mirrorless Camera + 50mm Lens") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.brand,
            onValueChange = { form.brand = it },
            label = { Text("Brand / Model") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.description,
            onValueChange = { form.description = it },
            label = { Text("Description *") },
            placeholder = { Text("Included accessories, specs, and ideal use cases...") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Category", style = MaterialTheme.typography.labelMedium, color = colors.inkMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            activeCategories.forEach { cat ->
                val active = cat.id == form.categoryId
                Surface(
                    onClick = {
                        form.categoryId = cat.id
                        form.subcategory = cat.subcategories().firstOrNull() ?: "General"
                    },
                    color = if (active) colors.inkPrimary else colors.surface,
                    border = BorderStroke(1.dp, if (active) colors.inkPrimary else colors.borderSubtle),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        cat.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) colors.canvas else colors.inkSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }

        if (currentCat != null && currentCat.subcategories().isNotEmpty()) {
            Text("Subcategory", style = MaterialTheme.typography.labelMedium, color = colors.inkMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                currentCat.subcategories().forEach { sub ->
                    val active = sub == form.subcategory
                    Surface(
                        onClick = { form.subcategory = sub },
                        color = if (active) colors.accentTint else colors.surfaceSubtle,
                        border = BorderStroke(1.dp, if (active) colors.accent else colors.borderSubtle),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) colors.accent else colors.inkSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Text("Condition", style = MaterialTheme.typography.labelMedium, color = colors.inkMuted)
        SegmentedControl(
            options = ItemCondition.entries.map { it.label },
            selectedIndex = ItemCondition.entries.indexOf(form.condition),
            onSelect = { form.condition = ItemCondition.entries[it] }
        )
    }
}

@Composable
private fun PricingAndDurationSection(form: ListingFormState) {
    val colors = SSTheme.colors
    HorizontalDivider(color = colors.borderSubtle)
    Spacer(Modifier.height(6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Sharing type & durations (INR ₹)", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
        SegmentedControl(
            options = listOf("Paid Rental", "Free Sharing"),
            selectedIndex = if (form.sharingType == SharingType.PAID) 0 else 1,
            onSelect = { form.sharingType = if (it == 0) SharingType.PAID else SharingType.FREE }
        )

        val isPaid = form.sharingType == SharingType.PAID
        DurationRateRow("Hourly", form.supportsHourly, { form.supportsHourly = it }, form.priceHourly, { form.priceHourly = it }, isPaid)
        DurationRateRow("Daily", form.supportsDaily, { form.supportsDaily = it }, form.priceDaily, { form.priceDaily = it }, isPaid)
        DurationRateRow("Weekly", form.supportsWeekly, { form.supportsWeekly = it }, form.priceWeekly, { form.priceWeekly = it }, isPaid)
        DurationRateRow("Monthly", form.supportsMonthly, { form.supportsMonthly = it }, form.priceMonthly, { form.priceMonthly = it }, isPaid)

        OutlinedTextField(
            value = form.deposit,
            onValueChange = { form.deposit = it.filter(Char::isDigit) },
            label = { Text("Refundable security deposit (INR, optional)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PickupDeliverySection(form: ListingFormState) {
    val colors = SSTheme.colors
    HorizontalDivider(color = colors.borderSubtle)
    Spacer(Modifier.height(6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Pickup, delivery & return", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = form.city, onValueChange = { form.city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = form.approxLocation, onValueChange = { form.approxLocation = it }, label = { Text("Approx. area *") }, singleLine = true, modifier = Modifier.weight(1.3f))
        }
        OutlinedTextField(
            value = form.pickupAddress,
            onValueChange = { form.pickupAddress = it },
            label = { Text("Default pickup location (private until confirmed)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.returnAddress,
            onValueChange = { form.returnAddress = it },
            label = { Text("Default return location (leave blank if same)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Offer owner delivery", style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary)
            Switch(checked = form.deliveryAvailable, onCheckedChange = { form.deliveryAvailable = it })
        }
        if (form.deliveryAvailable) {
            OutlinedTextField(
                value = form.deliveryCharge,
                onValueChange = { form.deliveryCharge = it.filter(Char::isDigit) },
                label = { Text("Delivery charge (INR)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun RulesAvailabilitySection(form: ListingFormState) {
    val colors = SSTheme.colors
    HorizontalDivider(color = colors.borderSubtle)
    Spacer(Modifier.height(6.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Rules & instructions", style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary)
        OutlinedTextField(
            value = form.usageRules,
            onValueChange = { form.usageRules = it },
            label = { Text("Usage rules") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.instructions,
            onValueChange = { form.instructions = it },
            label = { Text("Additional handover instructions") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Available for immediate requests", style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary)
            Switch(checked = form.isAvailableNow, onCheckedChange = { form.isAvailableNow = it })
        }
    }
}

@Composable
private fun DurationRateRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    showPrice: Boolean
) {
    val colors = SSTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.inkPrimary, modifier = Modifier.weight(1f))
        if (showPrice) {
            OutlinedTextField(
                value = price,
                onValueChange = { onPriceChange(it.filter(Char::isDigit)) },
                enabled = checked,
                prefix = { Text("₹") },
                placeholder = { Text("0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.size(width = 132.dp, height = 52.dp)
            )
        } else if (checked) {
            Text("Free", style = MaterialTheme.typography.labelMedium, color = colors.accent)
        }
    }
}

@Composable
private fun HelperChip(label: String, onClick: () -> Unit) {
    val colors = SSTheme.colors
    Surface(
        onClick = onClick,
        color = colors.surface,
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
