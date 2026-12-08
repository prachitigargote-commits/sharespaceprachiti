package com.example.data.service

import com.example.data.model.CategoryEntity
import com.example.data.model.FaqArticleEntity
import com.example.data.model.ItemCondition
import com.example.data.model.ListingEntity
import com.example.data.model.RentalUnit
import com.example.data.model.SharingType
import com.example.data.model.formatInr
import kotlin.math.abs
import kotlin.math.roundToInt

data class ParsedSearchIntent(
    val keywords: String,
    val suggestedCategoryId: Long? = null,
    val sharingFilter: SharingType? = null,
    val unitFilter: RentalUnit? = null,
    val maxPrice: Int? = null,
    val locationHint: String? = null,
    val explanation: String
)

data class PriceRecommendation(
    val hourly: Int,
    val daily: Int,
    val weekly: Int,
    val monthly: Int,
    val deposit: Int,
    val sampleCount: Int,
    val rationale: String
)

data class NegotiationSuggestion(
    val suggestedPrice: Int,
    val variancePct: Int,
    val summary: String,
    val draftMessage: String
)

data class ListingRiskAssessment(
    val riskLevel: String, // LOW | MEDIUM | HIGH
    val flags: List<String>
)

/**
 * Transparent local marketplace assistant backed by real Room database catalog statistics.
 * Never auto-sends offers, never confirms bookings, and never pretends to call an unconfigured cloud LLM.
 */
object SmartAssistantService {

    private val areaKeywords = listOf(
        "koregaon park", "kothrud", "baner", "balewadi", "viman nagar", "hinjewadi",
        "shivajinagar", "wakad", "aundh", "kalyani nagar", "fc road", "kharadi",
        "hadapsar", "magarpatta", "deccan", "camp", "pune", "mumbai", "bengaluru", "delhi"
    )

    private val categoryKeywords = mapOf(
        "electronics" to listOf("laptop", "macbook", "headphone", "audio", "monitor", "tablet", "ipad", "charger", "pc", "speaker"),
        "cameras" to listOf("camera", "dslr", "mirrorless", "lens", "tripod", "gimbal", "nikon", "canon", "sony", "gopro", "photo"),
        "tools" to listOf("drill", "tool", "hammer", "wrench", "saw", "ladder", "laser", "screwdriver", "Bosch", "workshop"),
        "books" to listOf("book", "novel", "textbook", "design", "typography", "library", "study", "notes", "exam", "hardcover"),
        "sports" to listOf("badminton", "tennis", "racquet", "cricket", "football", "kettlebell", "yoga", "dumbbell", "fitness"),
        "music" to listOf("guitar", "piano", "keyboard", "midi", "drum", "violin", "ukulele", "amp", "mic", "instrument"),
        "appliances" to listOf("espresso", "coffee", "vacuum", "mixer", "blender", "iron", "purifier", "steamer", "kitchen"),
        "furniture" to listOf("table", "chair", "desk", "stool", "shelf", "folding", "oak", "furniture", "rack"),
        "travel" to listOf("tent", "camp", "backpack", "sleeping", "trek", "luggage", "suitcase", "hike"),
        "events" to listOf("projector", "screen", "canopy", "pa system", "stage", "party", "lighting", "event"),
        "mobility" to listOf("bike", "bicycle", "cycle", "scooter", "helmet", "carrier", "commuter"),
        "other" to listOf("sewing", "craft", "pet", "costume", "kit")
    )

    fun parseNaturalSearch(query: String, categories: List<CategoryEntity>): ParsedSearchIntent {
        val q = query.lowercase().trim()
        val notes = mutableListOf<String>()

        val sharing = when {
            q.contains("free") || q.contains("no cost") || q.contains("borrow free") -> {
                notes += "Free sharing only"; SharingType.FREE
            }
            q.contains("paid") || q.contains("rent for") -> {
                notes += "Paid rentals"; SharingType.PAID
            }
            else -> null
        }

        val unit = when {
            q.contains("hour") || q.contains("/hr") -> { notes += "Hourly rate"; RentalUnit.HOURLY }
            q.contains("week") || q.contains("/wk") -> { notes += "Weekly rate"; RentalUnit.WEEKLY }
            q.contains("month") || q.contains("/mo") -> { notes += "Monthly rate"; RentalUnit.MONTHLY }
            q.contains("day") || q.contains("daily") || q.contains("weekend") -> { notes += "Daily rate"; RentalUnit.DAILY }
            else -> null
        }

        val maxPriceRegex = Regex("(?:under|below|max|less than|<=?)\\s*₹?\\s*(\\d{2,6})")
        val maxPrice = maxPriceRegex.find(q)?.groupValues?.getOrNull(1)?.toIntOrNull()?.also {
            notes += "Max ${formatInr(it)}"
        }

        val location = areaKeywords.firstOrNull { q.contains(it) }?.also {
            notes += "Near ${it.replaceFirstChar { c -> c.uppercase() }}"
        }

        val catMatch = suggestCategory(q, categories)?.also {
            notes += "Category: ${it.name}"
        }

        // Remove filter filler words to preserve core item keyword
        val stripped = q
            .replace(maxPriceRegex, " ")
            .replace(Regex("\\b(free|paid|hourly|daily|weekly|monthly|near|in|around|under|below|for|a|an|the|borrow|rent|need|want|looking|weekend|day|days|hours)\\b"), " ")
            .replace(location ?: "___none___", " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val explanation = if (notes.isEmpty()) {
            "Searching catalog by keywords \"$query\"."
        } else {
            "Applied smart filters: ${notes.joinToString(" · ")}"
        }

        return ParsedSearchIntent(
            keywords = stripped,
            suggestedCategoryId = catMatch?.id,
            sharingFilter = sharing,
            unitFilter = unit,
            maxPrice = maxPrice,
            locationHint = location,
            explanation = explanation
        )
    }

    fun suggestCategory(text: String, categories: List<CategoryEntity>): CategoryEntity? {
        val lower = text.lowercase()
        var bestSlug: String? = null
        var bestScore = 0
        for ((slug, words) in categoryKeywords) {
            val score = words.count { lower.contains(it.lowercase()) }
            if (score > bestScore) {
                bestScore = score
                bestSlug = slug
            }
        }
        return if (bestSlug != null) categories.firstOrNull { it.slug == bestSlug } else null
    }

    fun draftDescription(
        itemName: String,
        brand: String,
        condition: ItemCondition,
        categoryName: String,
        sharingType: SharingType
    ): Pair<String, String> {
        val cleanName = itemName.ifBlank { "this resource" }.trim()
        val brandClause = if (brand.isNotBlank()) " by ${brand.trim()}" else ""
        val modeClause = if (sharingType == SharingType.FREE) {
            "Shared free with verified local community members so useful items stay in active circulation."
        } else {
            "Available for flexible short-term rental with transparent INR pricing and handover condition verification."
        }
        val desc = "${condition.label}-condition $cleanName$brandClause in $categoryName. Cleaned, inspected before every handover, and ready for immediate use. $modeClause"
        val rules = "Please handle with normal care, verify accessories together during the pickup checklist, and return on time in the same condition."
        return desc to rules
    }

    fun recommendPricing(
        categorySlug: String,
        condition: ItemCondition,
        activeListingsInCategory: List<ListingEntity>
    ): PriceRecommendation {
        val paidDaily = activeListingsInCategory
            .filter { it.sharingType == SharingType.PAID.name && it.priceDaily > 0 }
            .map { it.priceDaily }
            .sorted()

        val baselineDaily = if (paidDaily.isNotEmpty()) {
            paidDaily[paidDaily.size / 2]
        } else {
            when (categorySlug) {
                "cameras" -> 1200
                "electronics" -> 650
                "tools" -> 350
                "music" -> 300
                "travel" -> 400
                "events" -> 700
                "appliances" -> 350
                "furniture" -> 450
                "mobility" -> 400
                "sports" -> 200
                "books" -> 80
                else -> 250
            }
        }

        val conditionFactor = when (condition) {
            ItemCondition.LIKE_NEW -> 1.15
            ItemCondition.EXCELLENT -> 1.0
            ItemCondition.GOOD -> 0.85
            ItemCondition.FAIR -> 0.70
        }

        val daily = ((baselineDaily * conditionFactor) / 10.0).roundToInt().coerceAtLeast(5) * 10
        val hourly = ((daily * 0.30) / 10.0).roundToInt().coerceAtLeast(3) * 10
        val weekly = ((daily * 4.8) / 50.0).roundToInt().coerceAtLeast(2) * 50
        val monthly = ((daily * 15.0) / 100.0).roundToInt().coerceAtLeast(3) * 100
        val deposit = ((daily * 3.5) / 100.0).roundToInt().coerceAtLeast(2) * 100

        val rationale = if (paidDaily.isNotEmpty()) {
            "Based on the median of ${paidDaily.size} active paid listing(s) in this category (${formatInr(baselineDaily)}/day), adjusted for ${condition.label} condition."
        } else {
            "Suggested Pune baseline for this category adjusted for ${condition.label} condition."
        }
        return PriceRecommendation(hourly, daily, weekly, monthly, deposit, paidDaily.size, rationale)
    }

    fun suggestNegotiation(
        listingBaseTotal: Int,
        latestProposedPrice: Int,
        isOwnerResponding: Boolean,
        itemName: String
    ): NegotiationSuggestion {
        if (listingBaseTotal <= 0) {
            return NegotiationSuggestion(
                suggestedPrice = 0,
                variancePct = 0,
                summary = "This is a free community share. Confirm pickup dates and location directly.",
                draftMessage = "Happy to share $itemName for free on the requested dates. Please confirm the pickup window."
            )
        }
        val diff = latestProposedPrice - listingBaseTotal
        val variancePct = ((diff.toDouble() / listingBaseTotal.toDouble()) * 100.0).roundToInt()
        val midpoint = (((listingBaseTotal + latestProposedPrice) / 2.0) / 10.0).roundToInt() * 10

        val summary = when {
            abs(variancePct) <= 5 -> "Proposed price (${formatInr(latestProposedPrice)}) is closely aligned with the listed total (${formatInr(listingBaseTotal)})."
            variancePct < -25 -> "Proposed price is ${abs(variancePct)}% below listed rate (${formatInr(listingBaseTotal)}). Meeting near ${formatInr(midpoint)} balances value and care."
            variancePct < 0 -> "Proposed price is ${abs(variancePct)}% below listed rate (${formatInr(listingBaseTotal)}). A midpoint of ${formatInr(midpoint)} is typical for multi-unit bookings."
            else -> "Proposed price is $variancePct% above listed rate (${formatInr(listingBaseTotal)})."
        }

        val draft = if (isOwnerResponding) {
            if (abs(variancePct) <= 8) {
                "Thanks for reaching out about $itemName. ${formatInr(latestProposedPrice)} works for me — happy to proceed once pickup time is confirmed."
            } else {
                "Thanks for your offer on $itemName. Considering upkeep and accessories included, I can meet in the middle at ${formatInr(midpoint)}."
            }
        } else {
            val fairOffer = ((listingBaseTotal * 0.90) / 10.0).roundToInt() * 10
            "Hi! I'd love to borrow $itemName and will handle it carefully. Would you consider ${formatInr(fairOffer)} for this duration?"
        }

        return NegotiationSuggestion(
            suggestedPrice = if (isOwnerResponding) midpoint else ((listingBaseTotal * 0.90) / 10.0).roundToInt() * 10,
            variancePct = variancePct,
            summary = summary,
            draftMessage = draft
        )
    }

    fun matchFaqs(question: String, faqs: List<FaqArticleEntity>): List<FaqArticleEntity> {
        val tokens = question.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 }
        if (tokens.isEmpty()) return faqs.take(3)
        return faqs.filter { it.isPublished }
            .map { faq ->
                val hay = "${faq.category} ${faq.question} ${faq.answer}".lowercase()
                val score = tokens.sumOf { t ->
                    when {
                        faq.question.lowercase().contains(t) -> 3
                        hay.contains(t) -> 1
                        else -> 0
                    }
                }
                faq to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(3)
    }

    fun analyzeListingRisk(listing: ListingEntity): ListingRiskAssessment {
        val flags = mutableListOf<String>()
        val combined = "${listing.itemName} ${listing.description} ${listing.usageRules}".lowercase()

        if (listing.description.trim().length < 30) {
            flags += "Short description (< 30 characters)"
        }
        if (listing.sharingType == SharingType.PAID.name && listing.priceDaily > 0 && listing.securityDeposit > listing.priceDaily * 20) {
            flags += "Unusually high security deposit relative to daily rate"
        }
        if (listing.sharingType == SharingType.PAID.name && listing.priceDaily == 0 && listing.priceHourly == 0 && listing.priceWeekly == 0 && listing.priceMonthly == 0) {
            flags += "Marked as Paid Rental without any positive rate"
        }
        val suspiciousTerms = listOf("wire transfer", "advance before viewing", "whatsapp only", "crypto", "otp", "gift card")
        suspiciousTerms.forEach { term ->
            if (combined.contains(term)) flags += "Contains external/high-risk phrase: \"$term\""
        }
        if (listing.exactPickupAddress.trim().length < 8) {
            flags += "Incomplete pickup location details"
        }

        val level = when {
            flags.size >= 2 || flags.any { it.contains("high-risk") } -> "HIGH"
            flags.size == 1 -> "MEDIUM"
            else -> "LOW"
        }
        return ListingRiskAssessment(level, flags)
    }
}
